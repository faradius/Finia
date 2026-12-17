package com.devmastercrack.finia

import com.devmastercrack.finia.presentation.finia.BankParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BankParserTest {
    @Test fun compraConCentavos() {
        val item = requireNotNull(BankParser.parse("com.bancomer.mbanking", "BBVA", "Compra por $1,350.45 en OXXO con tarjeta *1234", 1L))
        assertEquals(135045L, item.cents)
        assertEquals("OXXO", item.merchant)
        assertEquals("BBVA", item.bank)
    }

    @Test fun ignoraAvisosNoFinancieros() {
        assertNull(BankParser.parse("otra.app", "BBVA", "Compra por $300", 1L))
        assertNull(BankParser.parse("com.nu.production", "Nu", "Código para compra de $300", 1L))
        assertNull(BankParser.parse("com.nu.production", "Nu", "Compra rechazada por $300", 1L))
        assertNull(BankParser.parse("com.nu.production", "Nu", "Compra por $1.234,56", 1L))
    }

    @Test fun walletYBanco() {
        val wallet = requireNotNull(BankParser.parse(BankParser.WALLET, "OXXO", "$350.00 • Visa ••1234", 1000L))
        val bank = requireNotNull(BankParser.parse("mx.bancosantander.supermovil", "Santander", "Compra $350 en OXXO con tarjeta **1234", 2000L))
        assertEquals("1234", wallet.lastFour)
        assertTrue(wallet.duplicateOf(bank))
    }

    @Test fun ingresoSms() {
        val item = requireNotNull(BankParser.parse("sms", "Banorte", "Recibiste una transferencia de 500 MXN", 1L, sms = true))
        assertTrue(item.incoming)
        assertTrue(item.transferHint)
    }
}
