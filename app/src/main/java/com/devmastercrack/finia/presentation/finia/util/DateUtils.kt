package com.devmastercrack.finia.presentation.finia.util

import java.time.LocalDate
import java.time.YearMonth

fun todayIso(): String = LocalDate.now().toString()

/** Null when [iso] isn't a real `yyyy-MM-dd` date (the advanced sheet lets users type it). */
fun parseIso(iso: String): LocalDate? = runCatching { LocalDate.parse(iso) }.getOrNull()

/** The month [offset] months away from the current one (0 = this month, -1 = last month). */
fun monthAt(offset: Int): YearMonth = YearMonth.now().plusMonths(offset.toLong())

val MESES = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")
val MESES_FULL = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
)
fun formatDateLabel(fechaIso: String): String {
    val date = parseIso(fechaIso) ?: return fechaIso
    return relativeLabel(date) ?: "${date.dayOfMonth} ${MESES_FULL[date.monthValue - 1]} ${date.year}"
}

/** Compact label for transaction rows: "Hoy", "Ayer", "20 jul" or, for other years, "20 jul 2025". */
fun shortDateLabel(fechaIso: String): String {
    val date = parseIso(fechaIso) ?: return fechaIso
    val year = if (date.year == LocalDate.now().year) "" else " ${date.year}"
    return relativeLabel(date) ?: "${date.dayOfMonth} ${MESES[date.monthValue - 1]}$year"
}

private fun relativeLabel(date: LocalDate): String? {
    val today = LocalDate.now()
    return when (date) {
        today -> "Hoy"
        today.minusDays(1) -> "Ayer"
        else -> null
    }
}

fun calShortLabel(selectedIso: String): String {
    val (_, m, d) = selectedIso.split("-").map { it.toInt() }
    return "$d ${MESES[m - 1]}"
}
