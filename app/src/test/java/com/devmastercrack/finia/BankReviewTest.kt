package com.devmastercrack.finia

import androidx.compose.ui.graphics.Color
import com.devmastercrack.finia.presentation.finia.BankParser
import com.devmastercrack.finia.presentation.finia.model.Account
import com.devmastercrack.finia.presentation.finia.model.AccountType
import com.devmastercrack.finia.presentation.finia.model.CardBackground
import com.devmastercrack.finia.presentation.finia.reviewItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Solo datos ficticios: ninguna notificación ni SMS real. */
class BankReviewTest {
    private fun account(id: String, nombre: String, banco: String, digitos: String, tipo: AccountType = AccountType.DEBIT) = Account(
        id = id, nombre = nombre, tipo = tipo, emoji = "", iconBg = Color.Unspecified,
        cardBg = CardBackground.Solid(Color.Unspecified), cardFg = Color.Unspecified, banco = banco, digitos = digitos,
    )

    private val accounts = listOf(
        account("a1", "BBVA Débito", "BBVA", "1234"),
        account("a2", "Ahorro", "Santander", "5678", AccountType.SAVINGS),
    )

    @Test fun traspasoPropioNoEsGasto() {
        val out = requireNotNull(BankParser.parse("com.bancomer.mbanking", "BBVA", "Transferiste $2,000.00 por SPEI desde tu cuenta *1234", 1_000L))
        val inc = requireNotNull(BankParser.parse("mx.bancosantander.supermovil", "Santander", "Recibiste una transferencia de $2,000.00 en tu cuenta *5678", 61_000L))
        val items = reviewItems(listOf(out, inc), accounts)
        assertEquals(1, items.size)
        assertTrue(items.single().isTransfer)
        val txs = requireNotNull(items.single().toTransactions(accounts))
        assertEquals(listOf("a1" to -2000.0, "a2" to 2000.0), txs.map { it.cuentaId to it.monto })
        assertTrue(txs.all { it.categoria == "Transferencia" })
        assertEquals("Detecté un traspaso de $2000 de BBVA Débito a Ahorro", items.single().summary(accounts))
    }

    @Test fun traspasoFueraDeTiempoNoSeJunta() {
        val out = requireNotNull(BankParser.parse("com.bancomer.mbanking", "BBVA", "Transferiste $2,000.00 por SPEI desde tu cuenta *1234", 1_000L))
        val inc = requireNotNull(BankParser.parse("mx.bancosantander.supermovil", "Santander", "Recibiste una transferencia de $2,000.00 en tu cuenta *5678", 3_600_000L))
        assertEquals(2, reviewItems(listOf(out, inc), accounts).size)
    }

    @Test fun compraSeGuardaEnSuCuenta() {
        val item = requireNotNull(BankParser.parse("com.bancomer.mbanking", "BBVA", "Compra por $350.00 en OXXO con tarjeta *1234", 1L))
        assertEquals("Detecté $350 en OXXO con BBVA ••1234", item.summary)
        val review = reviewItems(listOf(item), accounts).single()
        assertFalse(review.isTransfer)
        val tx = requireNotNull(review.toTransactions(accounts)).single()
        assertEquals("a1", tx.cuentaId)
        assertEquals(-350.0, tx.monto, 0.0)
        assertEquals("OXXO", tx.concepto)
    }

    @Test fun cuentaDesconocidaPideRevisar() {
        val item = requireNotNull(BankParser.parse("org.microemu.android.model.common.VTUserApplicationBNMIDlet", "Banorte", "Compra por $120 en FARMACIA con tarjeta *9999", 1L))
        assertNull(reviewItems(listOf(item), accounts).single().toTransactions(accounts))
    }
}
