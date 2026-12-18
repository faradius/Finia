package com.devmastercrack.finia.data

import androidx.compose.ui.graphics.Color
import com.devmastercrack.finia.data.finance.toAccount
import com.devmastercrack.finia.data.finance.toCampos
import com.devmastercrack.finia.data.finance.toNotifPrefs
import com.devmastercrack.finia.data.finance.toTransaction
import com.devmastercrack.finia.presentation.auth.AuthUiState
import com.devmastercrack.finia.presentation.auth.validar
import com.devmastercrack.finia.presentation.finia.groupByFecha
import com.devmastercrack.finia.presentation.finia.inMonth
import com.devmastercrack.finia.presentation.finia.model.Account
import com.devmastercrack.finia.presentation.finia.model.AccountType
import com.devmastercrack.finia.presentation.finia.model.CardBackground
import com.devmastercrack.finia.presentation.finia.model.CardNetwork
import com.devmastercrack.finia.presentation.finia.model.NotifPrefs
import com.devmastercrack.finia.presentation.finia.model.Transaction
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FinanceMappersTest {

    private val tarjeta = Account(
        id = "a1", nombre = "Oro", tipo = AccountType.CREDIT, emoji = "🪙",
        iconBg = Color(0xFFE0EAF2), cardBg = CardBackground.Solid(Color(0xFF1B6C4B)), cardFg = Color(0xFFF7F4EC),
        digitos = "4821", network = CardNetwork.MASTERCARD, banco = "Banco",
        capacidad = 20000.0, deudaTarjeta = 8600.5, limite = 7000.0, gastadoCorte = 4200.0, corte = "28", pago = "15",
    )

    private fun tx(id: String, fecha: String, monto: Double = -10.0) =
        Transaction(id, "Café", "Comida", "a1", monto, "☕", fecha)

    @Test
    fun `una cuenta sobrevive el viaje de ida y vuelta`() {
        assertEquals(tarjeta, tarjeta.toCampos().toAccount("a1"))
    }

    @Test
    fun `una cuenta sin color de icono conserva la transparencia y el fondo de tarjeta`() {
        val original = tarjeta.copy(iconBg = Color.Transparent)
        val campos = original.toCampos()
        assertEquals(0, campos["colorIcono"])
        val recuperada = (campos + ("colorIcono" to 0L)).toAccount(original.id)
        assertEquals(original, recuperada)
    }

    @Test
    fun `una cuenta leida con los tipos numericos de Firestore es la misma`() {
        // Firestore devuelve Long para todo entero, también para los colores y montos cerrados.
        val campos = tarjeta.toCampos().mapValues { (_, v) ->
            when {
                v is Int -> v.toLong()
                v is Double && v % 1.0 == 0.0 -> v.toLong()
                else -> v
            }
        }
        assertEquals(tarjeta, campos.toAccount("a1"))
    }

    @Test
    fun `un documento incompleto no truena`() {
        assertEquals(AccountType.CASH, mapOf<String, Any?>("tipo" to "OTRO").toAccount("x").tipo)
        assertEquals(0.0, emptyMap<String, Any?>().toTransaction("x").monto, 0.0)
        assertEquals(NotifPrefs(), emptyMap<String, Any?>().toNotifPrefs())
    }

    @Test
    fun `un movimiento sobrevive el viaje de ida y vuelta`() {
        val original = tx("t1", "2026-12-16")
        assertEquals(original, original.toCampos().toTransaction("t1"))
    }

    @Test
    fun `filtra por mes y agrupa por dia`() {
        val hoy = LocalDate.now()
        val mesPasado = hoy.withDayOfMonth(1).minusDays(1)
        val todos = listOf(tx("1", "$hoy"), tx("2", "$hoy"), tx("3", "$mesPasado"))
        assertEquals(listOf("1", "2"), inMonth(todos, YearMonth.now()).map { it.id })
        assertEquals("Hoy", groupByFecha(todos).first().fecha)
        assertEquals(2, groupByFecha(todos).first().items.size)
    }

    @Test
    fun `valida el formulario de acceso`() {
        val valido = AuthUiState(email = " ana@correo.com ", password = "x")
        assertNull(validar(valido))
        assertNotNull(validar(valido.copy(email = "ana@correo")))
        assertNotNull(validar(valido.copy(password = "")))
        assertNotNull(validar(valido.copy(registrando = true, nombre = "Ana", password = "corta")))
        assertNotNull(validar(valido.copy(registrando = true, password = "suficiente")))
        assertNull(validar(valido.copy(registrando = true, nombre = "Ana", password = "suficiente")))
    }
}
