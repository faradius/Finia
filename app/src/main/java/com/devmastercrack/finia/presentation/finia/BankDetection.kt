package com.devmastercrack.finia.presentation.finia

import com.devmastercrack.finia.presentation.finia.model.Account
import com.devmastercrack.finia.presentation.finia.model.AccountType
import java.math.BigDecimal
import java.util.UUID
import kotlin.math.abs

/** Datos mínimos para revisar un aviso. Nunca conserva el cuerpo original. */
data class BankDetection(
    val id: String = UUID.randomUUID().toString(),
    val time: Long,
    val bank: String,
    val cents: Long,
    val merchant: String,
    val lastFour: String,
    val incoming: Boolean,
    val transferHint: Boolean,
    val source: String,
) {
    val amount: String get() = BigDecimal.valueOf(cents, 2).stripTrailingZeros().toPlainString()
    val label: String get() = bank + if (lastFour.isEmpty()) "" else " ••$lastFour"
    val summary: String get() = buildString {
        append(if (incoming) "Detecté un ingreso de $" else "Detecté $")
        append(amount)
        if (merchant.isNotBlank()) append(" en $merchant")
        append(" con $label")
    }

    fun account(accounts: List<Account>): Account? {
        val candidates = accounts.filter { account ->
            if (account.tipo == AccountType.CASH) return@filter false
            val issuer = BankParser.issuer(account.banco.orEmpty() + " " + account.nombre)
            val matchesBank = issuer == bank
            if (lastFour.isEmpty()) matchesBank
            else account.digitos == lastFour && lastFour != "0000" &&
                (issuer == null || matchesBank || bank == "Google Wallet")
        }
        return candidates.singleOrNull()
    }

    fun isCounterpart(other: BankDetection, accounts: List<Account>): Boolean {
        if (incoming == other.incoming || cents != other.cents || abs(time - other.time) > 300_000L) return false
        val outgoing = if (incoming) other else this
        if (!outgoing.transferHint && outgoing.merchant.isNotBlank()) return false
        val first = account(accounts) ?: return false
        val second = other.account(accounts) ?: return false
        return first.id != second.id
    }

    fun duplicateOf(other: BankDetection): Boolean {
        if (incoming != other.incoming || cents != other.cents || abs(time - other.time) > 90_000L) return false
        if (bank != other.bank && bank != "Google Wallet" && other.bank != "Google Wallet") return false
        if (lastFour.isNotBlank() && other.lastFour.isNotBlank() && lastFour != other.lastFour) return false
        val sameMerchant = merchant.isNotBlank() && merchant.equals(other.merchant, true)
        return if (source == other.source) time == other.time && merchant == other.merchant
        else sameMerchant || (lastFour.isNotBlank() && lastFour == other.lastFour && (merchant.isBlank() || other.merchant.isBlank()))
    }
}

object BankParser {
    const val WALLET = "com.google.android.apps.walletnfcrel"
    private data class Template(val bank: String, val names: Regex, val outgoing: Regex)
    private fun rule(bank: String, names: String, outgoing: String) = Template(
        bank, Regex("\\b(?:$names)\\b", RegexOption.IGNORE_CASE), Regex(outgoing, RegexOption.IGNORE_CASE),
    )
    private val santander = rule("Santander", "santander|superm[oó]vil", "consumo|compra|cargo|retiro")
    private val bbva = rule("BBVA", "bbva|bancomer", "compraste|compra|pagaste|cargo|retiro")
    private val banorte = rule("Banorte", "banorte", "compra|cargo|retiro|pago realizado")
    private val nu = rule("Nu", "nu|nubank", "compra|pagaste|gastaste|retiro")
    private val mercado = rule("Mercado Pago", "mercado\\s*pago", "pagaste|compra|enviaste|pago aprobado")
    private val wallet = rule("Google Wallet", "google wallet|google pay", "pago|compra|paid|purchase")
    private val packages = mapOf(
        "mx.bancosantander.supermovil" to santander,
        "com.bancomer.mbanking" to bbva,
        "org.microemu.android.model.common.VTUserApplicationBNMIDlet" to banorte,
        "com.nu.production" to nu,
        "com.mercadopago.wallet" to mercado,
        WALLET to wallet,
    )
    private val banks = listOf(santander, bbva, banorte, nu, mercado)
    fun issuer(text: String): String? = banks.firstOrNull { it.names.containsMatchIn(text) }?.bank
    fun supported(packageName: String) = packageName in packages
    private val reject = Regex("(?i)\\b(?:otp|nip|cvv|token|c[oó]digo|contrase[nñ]a|clave|rechazad[oa]|declinad[oa]|cancelad[oa]|fallid[oa]|pendiente|intento|promoci[oó]n|descuento|oferta|cashback|vence|pagar antes|no reconoces este dispositivo|usd|eur|d[oó]lares)\\b")
    private val amount = Regex("""(?i)(?:MXN\s*\$?|\$\s*(?:MXN)?|MX\$)\s*([0-9]{1,3}(?:,[0-9]{3})+|[0-9]+)(\.\d{1,2})?(?!\d|[.,]\d)""")
    private val suffixAmount = Regex("""(?i)(?<![\d.,])([0-9]{1,3}(?:,[0-9]{3})+|[0-9]+)(\.\d{1,2})?\s*(?:MXN|pesos)\b""")
    private val card = Regex("""(?i)(?:[*•x]{2,}\s*|(?:tarjeta|cuenta|tdc|tdd|terminaci[oó]n|terminada en|visa|mastercard)\s*(?:[.:#-]|[*•x])*\s*)(\d{4})\b""")
    private val incoming = Regex("(?i)\\b(?:recibiste|recibido|recibida|abono|dep[oó]sito recibido|te depositaron|te transfirieron|se abon[oó]|ingreso recibido|acreditamos)\\b")
    private val transfer = Regex("(?i)\\b(?:spei|transferencia|traspaso|transferiste|enviaste|env[ií]o de dinero|te transfirieron)\\b")
    private val outgoing = Regex("(?i)\\b(?:compra|compraste|pago realizado|pagaste|cargo|retiro|transferiste|enviaste|transferencia enviada|transferencia realizada|spei enviado|traspaso realizado)\\b")
    private val store = Regex("""(?i)(?:\b(?:en|at|comercio|establecimiento)\s*:?\s+)(?!tu\b|su\b|la cuenta\b|cuenta\b|tarjeta\b|\d{4}\b)([\p{L}\d][\p{L}\d '&*._-]{0,63}?)(?=\s+(?:por|con|el|a las|desde|tarjeta|cuenta|saldo|mxn|terminaci[oó]n)\b|[,;:|$\n]|$)""")

    fun parse(packageName: String, title: String, body: String, time: Long, sms: Boolean = false): BankDetection? {
        val text = (title.take(160) + "\n" + body.take(1200)).replace('\u00a0', ' ').trim()
        val template = if (sms) banks.firstOrNull { it.names.containsMatchIn(title) || it.names.containsMatchIn(body.take(40)) }
            else packages[packageName]
        template ?: return null
        if (reject.containsMatchIn(text)) return null
        val credit = incoming.containsMatchIn(text)
        val debit = outgoing.containsMatchIn(text) || template.outgoing.containsMatchIn(text)
        if (!credit && !debit && template != wallet) return null
        val match = amount.find(text) ?: suffixAmount.find(text) ?: return null
        if (text.substring(0, match.range.first).takeLast(30).contains(Regex("(?i)saldo(?: disponible)?\\s*:?\\s*$"))) return null
        val cents = runCatching {
            BigDecimal(match.groupValues[1].replace(",", "") + match.groupValues[2]).movePointRight(2).longValueExact()
        }.getOrNull() ?: return null
        if (cents <= 0L) return null
        val digits = card.find(text)?.groupValues?.get(1).orEmpty()
        val hint = transfer.containsMatchIn(text)
        val merchant = if (hint || credit) "" else store.find(text)?.groupValues?.get(1)?.trim()?.trimEnd('.')
            ?: if (template == wallet && !wallet.names.containsMatchIn(title) && !amount.containsMatchIn(title)) title.trim().take(60) else ""
        if (template == wallet && !debit && merchant.isBlank() && digits.isBlank()) return null
        return BankDetection(
            time = time, bank = if (template == wallet) issuer(text) ?: template.bank else template.bank,
            cents = cents, merchant = merchant.replace(Regex("\\d{5,}"), "••••"), lastFour = digits,
            incoming = credit, transferHint = hint, source = if (sms) "sms" else packageName,
        )
    }
}
