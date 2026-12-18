package com.devmastercrack.finia

import androidx.compose.ui.graphics.Color
import com.devmastercrack.finia.presentation.finia.accountsBalance
import com.devmastercrack.finia.presentation.finia.model.Account
import com.devmastercrack.finia.presentation.finia.model.AccountType
import com.devmastercrack.finia.presentation.finia.model.CardBackground
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountsBalanceTest {
    private fun account(id: String, tipo: AccountType, saldo: Double, gastadoCorte: Double? = null) = Account(
        id = id, nombre = id, tipo = tipo, emoji = "", iconBg = Color.Unspecified,
        cardBg = CardBackground.Solid(Color.Unspecified), cardFg = Color.Unspecified,
        saldo = saldo, gastadoCorte = gastadoCorte,
    )

    @Test fun sumaSoloEfectivoYDebito() {
        val accounts = listOf(
            account("efectivo", AccountType.CASH, 500.0),
            account("debito", AccountType.DEBIT, 1200.5),
            account("credito", AccountType.CREDIT, 0.0, gastadoCorte = 3000.0),
            account("ahorro", AccountType.SAVINGS, 10_000.0),
        )
        assertEquals(1700.5, accountsBalance(accounts), 0.001)
    }

    @Test fun saldoNegativoTambienCuenta() {
        val accounts = listOf(account("efectivo", AccountType.CASH, -50.0), account("debito", AccountType.DEBIT, 100.0))
        assertEquals(50.0, accountsBalance(accounts), 0.001)
    }

    @Test fun sinCuentasEsCero() = assertEquals(0.0, accountsBalance(emptyList()), 0.0)
}
