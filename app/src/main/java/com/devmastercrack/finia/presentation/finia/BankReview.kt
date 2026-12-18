package com.devmastercrack.finia.presentation.finia

import com.devmastercrack.finia.presentation.finia.model.Account
import com.devmastercrack.finia.presentation.finia.model.DefaultCategories
import com.devmastercrack.finia.presentation.finia.model.Transaction
import com.devmastercrack.finia.presentation.finia.util.detectCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Fecha ISO `yyyy-MM-dd` del aviso, en la zona del teléfono (sin java.time: minSdk 24). */
val BankDetection.isoDate: String get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(time))

/**
 * Una tarjeta de la bandeja "Por revisar". Si [counterpart] existe, es un traspaso entre dos
 * cuentas propias (sale de una y entra a otra con el mismo monto en minutos): se guarda como
 * transferencia y no cuenta como gasto.
 */
data class ReviewItem(val main: BankDetection, val counterpart: BankDetection? = null) {
    val id: String get() = main.id
    val ids: List<String> get() = listOfNotNull(main.id, counterpart?.id)
    val isTransfer: Boolean get() = counterpart != null
    val outgoing: BankDetection get() = if (counterpart != null && main.incoming) counterpart else main
    val incoming: BankDetection? get() = counterpart?.let { if (main.incoming) main else it }

    fun summary(accounts: List<Account>): String {
        val to = incoming ?: return main.summary
        val from = outgoing.account(accounts)?.nombre ?: outgoing.label
        val dest = to.account(accounts)?.nombre ?: to.label
        return "Detecté un traspaso de $${main.amount} de $from a $dest"
    }

    /** Movimientos listos para guardar, o null si no se sabe a qué cuenta va (hay que revisarlo). */
    fun toTransactions(accounts: List<Account>): List<Transaction>? {
        val fecha = main.isoDate
        val inDetection = incoming
        if (inDetection != null) {
            val from = outgoing.account(accounts) ?: return null
            val to = inDetection.account(accounts) ?: return null
            val monto = main.cents / 100.0
            return listOf(
                Transaction("", "Traspaso a ${to.nombre}", "Transferencia", from.id, -monto, "🔁", fecha),
                Transaction("", "Traspaso de ${from.nombre}", "Transferencia", to.id, monto, "🔁", fecha),
            )
        }
        val account = main.account(accounts) ?: return null
        val (categoria, emoji) = main.category()
        val concepto = main.merchant.ifBlank { (if (main.incoming) "Ingreso en " else "Gasto con ") + main.label }
        val monto = main.cents / 100.0
        return listOf(Transaction("", concepto, categoria, account.id, if (main.incoming) monto else -monto, emoji, fecha))
    }
}

fun BankDetection.category(): Pair<String, String> = when {
    transferHint -> "Transferencia" to "🔁"
    incoming -> "Ingreso" to "💰"
    else -> {
        val name = detectCategory(merchant)?.category
        val match = DefaultCategories.find { it.nombre == name }
        if (match != null) match.nombre to match.emoji else "Sin categoría" to "💳"
    }
}

/** Agrupa los pendientes: cada salida que tiene su entrada espejo en otra cuenta propia se vuelve un traspaso. */
fun reviewItems(pending: List<BankDetection>, accounts: List<Account>): List<ReviewItem> {
    val used = mutableSetOf<String>()
    val items = mutableListOf<ReviewItem>()
    for (item in pending.sortedByDescending { it.time }) {
        if (item.id in used) continue
        used += item.id
        val pair = pending.firstOrNull { it.id !in used && item.isCounterpart(it, accounts) }
        if (pair != null) used += pair.id
        items += ReviewItem(item, pair)
    }
    return items
}
