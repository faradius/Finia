package com.devmastercrack.finia.data.finance

import com.devmastercrack.finia.presentation.finia.model.Account
import com.devmastercrack.finia.presentation.finia.model.FiniaCategory
import com.devmastercrack.finia.presentation.finia.model.NotifPrefs
import com.devmastercrack.finia.presentation.finia.model.Transaction
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.WriteBatch
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.map

data class FinanceData(
    val accounts: List<Account>,
    val transactions: List<Transaction>,
    val categories: List<FiniaCategory>,
    val notifPrefs: NotifPrefs,
)

/**
 * Datos del usuario en Firestore, todos bajo `users/{uid}` (ver firestore.rules):
 * `accounts`, `transactions`, `categories` y las preferencias en el propio documento.
 *
 * Las escrituras no se esperan a propósito: Firestore las aplica de inmediato en su caché local
 * (los listeners de [observe] emiten al instante) y las sincroniza al recuperar la conexión, así
 * que la app funciona sin internet. Si el servidor rechaza una, la revierte y avisa en
 * [writeErrors].
 */
@Singleton
class FinanceRepository @Inject constructor(private val db: FirebaseFirestore) {

    private val _writeErrors = MutableSharedFlow<Exception>(extraBufferCapacity = 8)
    val writeErrors: SharedFlow<Exception> = _writeErrors.asSharedFlow()

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun accounts(uid: String) = userDoc(uid).collection("accounts")
    private fun transactions(uid: String) = userDoc(uid).collection("transactions")
    private fun categories(uid: String) = userDoc(uid).collection("categories")

    fun observe(uid: String): Flow<FinanceData> = combine(
        accounts(uid).documentos().map { docs -> docs.sortedBy { it.creado() }.map { it.campos().toAccount(it.id) } },
        transactions(uid).documentos().map { docs ->
            docs.sortedWith(compareByDescending<DocumentSnapshot> { it.getString("fecha").orEmpty() }.thenByDescending { it.creado() })
                .map { it.campos().toTransaction(it.id) }
        },
        categories(uid).documentos().map { docs -> docs.sortedBy { it.creado() }.map { it.campos().toCategory() } },
        notifPrefs(uid),
        ::FinanceData,
    )

    private fun notifPrefs(uid: String): Flow<NotifPrefs> = callbackFlow {
        val registro = userDoc(uid).addSnapshotListener { doc, error ->
            if (error != null) {
                close(error)
            } else if (doc != null) {
                // Marca el documento del usuario con la versión del esquema (una sola vez, ya
                // confirmado por el servidor) para saber con qué forma se guardaron sus datos. Sin
                // aviso si falla (p. ej. reglas aún sin publicar): no es un cambio del usuario.
                if (!doc.metadata.isFromCache && doc.getLong("esquema") != ESQUEMA_VERSION.toLong()) {
                    userDoc(uid).set(mapOf("esquema" to ESQUEMA_VERSION), SetOptions.merge())
                }
                @Suppress("UNCHECKED_CAST")
                val campos = doc.get("notificaciones") as? Campos ?: emptyMap()
                trySend(campos.toNotifPrefs())
            }
        }
        awaitClose { registro.remove() }
    }.conflate()

    fun addAccount(uid: String, account: Account) = crear(accounts(uid), account.toCampos())

    fun updateAccount(uid: String, account: Account) =
        accounts(uid).document(account.id).set(account.toCampos(), SetOptions.merge()).avisarSiFalla()

    /** Borra la cuenta junto con sus movimientos en un mismo lote (no queda a medias). */
    fun deleteAccount(uid: String, id: String, txIds: List<String>) {
        txIds.chunked(450).forEachIndexed { i, ids ->
            val lote = db.batch()
            ids.forEach { lote.delete(transactions(uid).document(it)) }
            if (i == 0) lote.delete(accounts(uid).document(id))
            lote.commit().avisarSiFalla()
        }
        if (txIds.isEmpty()) accounts(uid).document(id).delete().avisarSiFalla()
    }

    /**
     * Todos en un mismo lote, junto con el ajuste del saldo de cada cuenta: una transferencia
     * nunca queda a medias y un movimiento nunca queda guardado sin mover su cuenta.
     */
    fun addTransactions(uid: String, nuevas: List<Transaction>, cuentas: List<Account>) {
        val ahora = System.currentTimeMillis()
        val lote = db.batch()
        nuevas.forEach {
            lote.set(transactions(uid).document(), it.toCampos() + ("creado" to ahora))
            lote.moverSaldo(uid, cuentas, it.cuentaId, it.monto)
        }
        lote.commit().avisarSiFalla()
    }

    /** Deshace el efecto de [anterior] en su cuenta y aplica el de [tx] (puede ser otra cuenta). */
    fun updateTransaction(uid: String, anterior: Transaction?, tx: Transaction, cuentas: List<Account>) {
        val lote = db.batch()
        lote.set(transactions(uid).document(tx.id), tx.toCampos(), SetOptions.merge())
        if (anterior != null) lote.moverSaldo(uid, cuentas, anterior.cuentaId, -anterior.monto)
        lote.moverSaldo(uid, cuentas, tx.cuentaId, tx.monto)
        lote.commit().avisarSiFalla()
    }

    /** Borra el movimiento y le devuelve su monto a la cuenta. */
    fun deleteTransaction(uid: String, tx: Transaction, cuentas: List<Account>) {
        val lote = db.batch()
        lote.delete(transactions(uid).document(tx.id))
        lote.moverSaldo(uid, cuentas, tx.cuentaId, -tx.monto)
        lote.commit().avisarSiFalla()
    }

    /**
     * [monto] con signo (negativo = gasto). Efectivo/ahorro/débito: suma al saldo. Crédito: un
     * gasto aumenta lo usado del corte y la deuda de la tarjeta; un ingreso (pago o reembolso)
     * los baja. Con incrementos atómicos para no pisar otros cambios hechos al mismo tiempo.
     */
    private fun WriteBatch.moverSaldo(uid: String, cuentas: List<Account>, cuentaId: String, monto: Double) {
        val cuenta = cuentas.find { it.id == cuentaId } ?: return
        if (monto == 0.0) return
        val ref = accounts(uid).document(cuentaId)
        if (cuenta.isCredit) {
            update(ref, mapOf("gastadoCorte" to FieldValue.increment(-monto), "deudaTarjeta" to FieldValue.increment(-monto)))
        } else {
            update(ref, "saldo", FieldValue.increment(monto))
        }
    }

    fun addCategory(uid: String, category: FiniaCategory) = crear(categories(uid), category.toCampos())

    fun updateNotifPrefs(uid: String, prefs: NotifPrefs) =
        userDoc(uid).set(mapOf("notificaciones" to prefs.toCampos()), SetOptions.merge()).avisarSiFalla()

    private fun crear(coleccion: CollectionReference, campos: Campos) =
        coleccion.document().set(campos + ("creado" to System.currentTimeMillis())).avisarSiFalla()

    private fun Task<Void>.avisarSiFalla() {
        addOnFailureListener { _writeErrors.tryEmit(it) }
    }
}

private fun DocumentSnapshot.campos(): Campos = data.orEmpty()
private fun DocumentSnapshot.creado(): Long = getLong("creado") ?: 0L

private fun CollectionReference.documentos(): Flow<List<DocumentSnapshot>> = callbackFlow {
    val registro = addSnapshotListener { snapshot, error ->
        if (error != null) close(error) else if (snapshot != null) trySend(snapshot.documents)
    }
    awaitClose { registro.remove() }
}.conflate()
