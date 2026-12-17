package com.devmastercrack.finia.data.capture

import android.content.Context
import androidx.core.content.edit
import androidx.compose.ui.graphics.Color
import com.devmastercrack.finia.presentation.finia.BankDetection
import com.devmastercrack.finia.presentation.finia.ReviewItem
import com.devmastercrack.finia.presentation.finia.model.Account
import com.devmastercrack.finia.presentation.finia.model.AccountType
import com.devmastercrack.finia.presentation.finia.model.CardBackground
import com.devmastercrack.finia.presentation.finia.reviewItems
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Registro automático, solo en este teléfono: los interruptores (apagados por defecto), los
 * movimientos detectados que esperan revisión y una copia mínima de las cuentas para que el
 * lector pueda reconocer traspasos propios con la app cerrada. Nunca guarda el texto del aviso.
 */
@Singleton
class CaptureStore @Inject constructor(@ApplicationContext context: Context) {
    private val appContext = context.applicationContext
    private val prefs = context.getSharedPreferences("finia_captura", Context.MODE_PRIVATE)

    private val _notifEnabled = MutableStateFlow(prefs.getBoolean(KEY_NOTIF, false))
    val notifEnabled: StateFlow<Boolean> = _notifEnabled.asStateFlow()
    private val _smsEnabled = MutableStateFlow(prefs.getBoolean(KEY_SMS, false))
    val smsEnabled: StateFlow<Boolean> = _smsEnabled.asStateFlow()
    private val _pending = MutableStateFlow(readDetections(KEY_PENDING))
    val pending: StateFlow<List<BankDetection>> = _pending.asStateFlow()
    /** Se enciende al tocar [Revisar] en la notificación; la pantalla lo consume. */
    val reviewRequested = MutableStateFlow(false)

    fun setNotifEnabled(on: Boolean) { prefs.edit { putBoolean(KEY_NOTIF, on) }; _notifEnabled.value = on }
    fun setSmsEnabled(on: Boolean) { prefs.edit { putBoolean(KEY_SMS, on) }; _smsEnabled.value = on }

    var accounts: List<Account> = readAccounts()
        private set

    fun cacheAccounts(list: List<Account>) {
        if (list == accounts) return
        accounts = list
        val json = JSONArray()
        list.forEach {
            json.put(JSONObject().put("id", it.id).put("nombre", it.nombre).put("tipo", it.tipo.name)
                .put("banco", it.banco.orEmpty()).put("digitos", it.digitos.orEmpty()))
        }
        prefs.edit { putString(KEY_ACCOUNTS, json.toString()) }
    }

    /** Agrega lo detectado si no repite un aviso reciente (por ejemplo Wallet + banco del mismo pago). */
    @Synchronized
    fun add(detection: BankDetection): Boolean {
        val now = detection.time
        val recent = readDetections(KEY_RECENT).filter { now - it.time < RECENT_WINDOW }
        if ((_pending.value + recent).any { detection.duplicateOf(it) || it.duplicateOf(detection) }) return false
        writeDetections(KEY_RECENT, (recent + detection).takeLast(30))
        update((_pending.value + detection).sortedByDescending { it.time }.take(MAX_PENDING))
        return true
    }

    @Synchronized
    fun remove(ids: Collection<String>) {
        update(_pending.value.filterNot { it.id in ids })
        BankCapture.cancel(appContext, ids)
    }

    fun reviewItem(id: String): ReviewItem? = reviewItems(_pending.value, accounts).firstOrNull { id in it.ids }

    private fun update(list: List<BankDetection>) {
        writeDetections(KEY_PENDING, list)
        _pending.value = list
    }

    private fun writeDetections(key: String, list: List<BankDetection>) {
        val json = JSONArray()
        list.forEach {
            json.put(JSONObject().put("id", it.id).put("time", it.time).put("bank", it.bank).put("cents", it.cents)
                .put("merchant", it.merchant).put("lastFour", it.lastFour).put("incoming", it.incoming)
                .put("transferHint", it.transferHint).put("source", it.source))
        }
        prefs.edit { putString(key, json.toString()) }
    }

    private fun readDetections(key: String): List<BankDetection> = runCatching {
        val json = JSONArray(prefs.getString(key, "[]"))
        (0 until json.length()).map { i ->
            val o = json.getJSONObject(i)
            BankDetection(
                id = o.getString("id"), time = o.getLong("time"), bank = o.getString("bank"), cents = o.getLong("cents"),
                merchant = o.optString("merchant"), lastFour = o.optString("lastFour"), incoming = o.optBoolean("incoming"),
                transferHint = o.optBoolean("transferHint"), source = o.optString("source"),
            )
        }
    }.getOrDefault(emptyList())

    private fun readAccounts(): List<Account> = runCatching {
        val json = JSONArray(prefs.getString(KEY_ACCOUNTS, "[]"))
        (0 until json.length()).map { i ->
            val o = json.getJSONObject(i)
            Account(
                id = o.getString("id"), nombre = o.getString("nombre"), tipo = AccountType.valueOf(o.getString("tipo")),
                emoji = "", iconBg = Color.Unspecified, cardBg = CardBackground.Solid(Color.Unspecified), cardFg = Color.Unspecified,
                banco = o.optString("banco").ifBlank { null }, digitos = o.optString("digitos").ifBlank { null },
            )
        }
    }.getOrDefault(emptyList())

    private companion object {
        const val KEY_NOTIF = "notif"
        const val KEY_SMS = "sms"
        const val KEY_PENDING = "pendientes"
        const val KEY_RECENT = "recientes"
        const val KEY_ACCOUNTS = "cuentas"
        const val RECENT_WINDOW = 10 * 60_000L
        const val MAX_PENDING = 100
    }
}
