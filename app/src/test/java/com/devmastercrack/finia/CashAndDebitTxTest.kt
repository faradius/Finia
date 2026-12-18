package com.devmastercrack.finia

import androidx.compose.ui.graphics.Color
import com.devmastercrack.finia.presentation.finia.cashAndDebitTx
import com.devmastercrack.finia.presentation.finia.model.Account
import com.devmastercrack.finia.presentation.finia.model.AccountType
import com.devmastercrack.finia.presentation.finia.model.CardBackground
import com.devmastercrack.finia.presentation.finia.model.Transaction
import com.devmastercrack.finia.presentation.finia.totalGastos
import com.devmastercrack.finia.presentation.finia.totalIngresos
import org.junit.Assert.assertEquals
import org.junit.Test

class CashAndDebitTxTest {
    private fun account(id: String, tipo: AccountType) = Account(
        id = id, nombre = id, tipo = tipo, emoji = "", iconBg = Color.Unspecified,
        cardBg = CardBackground.Solid(Color.Unspecified), cardFg = Color.Unspecified, saldo = 0.0,
    )

    private fun tx(cuenta: String, monto: Double, fecha: String, categoria: String = "Comida") =
        Transaction(id = "", concepto = "", categoria = categoria, cuentaId = cuenta, monto = monto, emoji = "", fecha = fecha)

    private val accounts = listOf(
        account("efectivo", AccountType.CASH),
        account("debito", AccountType.DEBIT),
        account("credito", AccountType.CREDIT),
    )

    @Test fun cuentaTodoElHistorialSoloDeEfectivoYDebito() {
        val txs = listOf(
            tx("efectivo", 1000.0, "2025-01-10"),
            tx("debito", -200.0, "2026-12-01"),
            tx("debito", 500.0, "2026-06-15"),
            tx("efectivo", -50.0, "2024-03-02"),
            tx("credito", -900.0, "2026-12-05"),
            tx("credito", 100.0, "2026-12-06"),
            tx("efectivo", -300.0, "2026-12-07", categoria = "Transferencia"),
            tx("borrada", -70.0, "2026-12-08"),
        )
        val home = cashAndDebitTx(txs, accounts)
        assertEquals(1500.0, totalIngresos(home), 0.001)
        assertEquals(250.0, totalGastos(home), 0.001)
    }

    @Test fun sinCuentasEsVacio() = assertEquals(0, cashAndDebitTx(listOf(tx("x", 5.0, "2026-01-01")), emptyList()).size)
}
