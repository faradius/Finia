package com.devmastercrack.finia.presentation.finia.model

import com.devmastercrack.finia.presentation.finia.util.shortDateLabel

/** [id] is the Firestore document id (blank until saved); [fecha] is an ISO `yyyy-MM-dd` date. */
data class Transaction(
    val id: String,
    val concepto: String,
    val categoria: String,
    val cuentaId: String,
    val monto: Double,
    val emoji: String,
    val fecha: String,
) {
    val isGasto: Boolean get() = monto < 0
    val fechaLabel: String get() = shortDateLabel(fecha)
}
