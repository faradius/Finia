package com.devmastercrack.finia.data.finance

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.presentation.finia.model.Account
import com.devmastercrack.finia.presentation.finia.model.AccountType
import com.devmastercrack.finia.presentation.finia.model.CardBackground
import com.devmastercrack.finia.presentation.finia.model.CardNetwork
import com.devmastercrack.finia.presentation.finia.model.FiniaCategory
import com.devmastercrack.finia.presentation.finia.model.NotifPrefs
import com.devmastercrack.finia.presentation.finia.model.Transaction
import com.devmastercrack.finia.presentation.finia.model.defaultEmojiFor
import com.devmastercrack.finia.presentation.finia.model.solidOrFallback

// Mapas explícitos en lugar de toObject(): no dependen de reflexión, así que R8 no los rompe en
// release, y un documento incompleto cae en valores por defecto en vez de tirar la app.

typealias Campos = Map<String, Any?>

/**
 * Versión de la forma de los documentos. Cada documento guardado la lleva en el campo `esquema`
 * (los anteriores a ella no lo tienen y cuentan como versión 0, que se lee igual).
 *
 * Reglas para no perder datos reales al cambiar la app:
 * - Agregar un campo nuevo: opcional al leer (valor por defecto); no hace falta subir la versión.
 * - Renombrar, cambiar el tipo o el significado de un campo: subir la versión y seguir leyendo la
 *   forma anterior en el `toXxx()` correspondiente (según `esquema`). Nunca borrar campos viejos
 *   desde la app sin haberlos copiado antes a la forma nueva.
 */
const val ESQUEMA_VERSION = 1

private fun Campos.texto(campo: String): String? = this[campo] as? String
private fun Campos.numero(campo: String): Double? = (this[campo] as? Number)?.toDouble()
private fun Campos.color(campo: String): Color? = (this[campo] as? Number)?.let { Color(it.toInt()) }
private fun Campos.siNo(campo: String, porDefecto: Boolean): Boolean = this[campo] as? Boolean ?: porDefecto
private inline fun <reified T : Enum<T>> Campos.enumeracion(campo: String): T? =
    texto(campo)?.let { valor -> enumValues<T>().find { it.name == valor } }

fun Account.toCampos(): Campos = mapOf(
    "nombre" to nombre,
    "tipo" to tipo.name,
    "emoji" to emoji,
    "colorIcono" to iconBg.toArgb(),
    "colorTarjeta" to cardBg.solidOrFallback().toArgb(),
    "colorTexto" to cardFg.toArgb(),
    "saldo" to saldo,
    "saldoInicial" to saldoInicial,
    "digitos" to digitos,
    "red" to network?.name,
    "banco" to banco,
    "capacidad" to capacidad,
    "deudaTarjeta" to deudaTarjeta,
    "limite" to limite,
    "gastadoCorte" to gastadoCorte,
    "corte" to corte,
    "pago" to pago,
    "esquema" to ESQUEMA_VERSION,
)

fun Campos.toAccount(id: String): Account {
    val tipo = enumeracion<AccountType>("tipo") ?: AccountType.CASH
    // Accounts saved with the old pale "Sin color" card come back as the current one.
    val legacyNoColor = color("colorTarjeta") == FiniaColors.LegacyNoColorCardBg
    return Account(
        id = id,
        nombre = texto("nombre").orEmpty(),
        tipo = tipo,
        emoji = texto("emoji") ?: defaultEmojiFor(tipo),
        iconBg = color("colorIcono") ?: FiniaColors.PastelBlue,
        cardBg = CardBackground.Solid(
            if (legacyNoColor) FiniaColors.NoColorCardBg else color("colorTarjeta") ?: FiniaColors.Accent,
        ),
        cardFg = if (legacyNoColor) FiniaColors.NoColorCardFg else color("colorTexto") ?: FiniaColors.DebitCardFg,
        saldo = numero("saldo") ?: 0.0,
        saldoInicial = numero("saldoInicial") ?: 0.0,
        digitos = texto("digitos"),
        network = enumeracion<CardNetwork>("red"),
        banco = texto("banco"),
        capacidad = numero("capacidad"),
        deudaTarjeta = numero("deudaTarjeta"),
        limite = numero("limite"),
        gastadoCorte = numero("gastadoCorte"),
        corte = texto("corte"),
        pago = texto("pago"),
    )
}

fun Transaction.toCampos(): Campos = mapOf(
    "concepto" to concepto,
    "categoria" to categoria,
    "cuentaId" to cuentaId,
    "monto" to monto,
    "emoji" to emoji,
    "fecha" to fecha,
    "esquema" to ESQUEMA_VERSION,
)

fun Campos.toTransaction(id: String) = Transaction(
    id = id,
    concepto = texto("concepto").orEmpty(),
    categoria = texto("categoria").orEmpty(),
    cuentaId = texto("cuentaId").orEmpty(),
    monto = numero("monto") ?: 0.0,
    emoji = texto("emoji") ?: "💳",
    fecha = texto("fecha").orEmpty(),
)

fun FiniaCategory.toCampos(): Campos = mapOf("nombre" to nombre, "emoji" to emoji, "esquema" to ESQUEMA_VERSION)

fun Campos.toCategory() = FiniaCategory(nombre = texto("nombre").orEmpty(), emoji = texto("emoji") ?: "🏷️")

fun NotifPrefs.toCampos(): Campos =
    mapOf("pago" to pago, "cobrar" to cobrar, "limite" to limite, "resumen" to resumen)

fun Campos.toNotifPrefs(): NotifPrefs {
    val base = NotifPrefs()
    return NotifPrefs(
        pago = siNo("pago", base.pago),
        cobrar = siNo("cobrar", base.cobrar),
        limite = siNo("limite", base.limite),
        resumen = siNo("resumen", base.resumen),
    )
}
