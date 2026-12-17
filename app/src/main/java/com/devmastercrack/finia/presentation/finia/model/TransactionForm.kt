package com.devmastercrack.finia.presentation.finia.model

import com.devmastercrack.finia.presentation.finia.util.todayIso

enum class TxFlow { GASTO, INGRESO, TRANSFERENCIA }

data class TransactionForm(
    val monto: String = "",
    val tipo: TxFlow = TxFlow.GASTO,
    val categoria: String = "Comida",
    val cuenta: String = "",
    val nota: String = "",
    val notaLarga: String = "",
    val cuotas: Int = 3,
    val fecha: String = todayIso(),
    val hora: String = "12:00",
    val etiquetas: String = "",
    val ubicacion: String = "",
    val persona: String = "",
    val proyecto: String = "",
    val metodoPago: String = "Tarjeta",
    val cuentaDestino: String = "",
)
