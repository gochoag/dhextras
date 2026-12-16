package com.dhextras.app.core.domain

import java.time.Month
import java.time.YearMonth
import java.util.Locale

data class NotebookReportRow(
    val dateDisplay: String,
    val lotsDisplay: String,
)

data class NotebookReportData(
    val entryType: EntryType,
    val workerNameUpper: String,
    val sectionMonthUpper: String,
    val rows: List<NotebookReportRow>,
    val totalLabel: String,
)

object BossReportFormatter {

    fun buildNotebookData(
        entryType: EntryType,
        yearMonth: YearMonth,
        workerFullName: String,
        entries: List<WorkEntry>,
    ): NotebookReportData {
        val sectionHeader = when (entryType) {
            EntryType.HOURS -> "HORAS EXTRAS"
            EntryType.DAYS -> "DÍAS EXTRAS"
        }
        val monthUpper = spanishMonthName(yearMonth.month).uppercase(Locale.ROOT)
        val sortedEntries = entries
            .filter { it.entryType == entryType && YearMonth.from(it.workDate) == yearMonth }
            .sortedBy { it.workDate }
        val rows = sortedEntries.map { entry ->
            NotebookReportRow(
                dateDisplay = LotCode.formatDateDisplay(entry.workDate),
                lotsDisplay = LotCode.formatLotsJoined(entry.lots),
            )
        }
        return NotebookReportData(
            entryType = entryType,
            workerNameUpper = workerFullName.trim().uppercase(Locale.ROOT),
            sectionMonthUpper = "$sectionHeader - $monthUpper ${yearMonth.year}",
            rows = rows,
            totalLabel = "Total: ${sortedEntries.size}",
        )
    }

    fun spanishMonthName(month: Month): String = when (month) {
        Month.JANUARY -> "Enero"
        Month.FEBRUARY -> "Febrero"
        Month.MARCH -> "Marzo"
        Month.APRIL -> "Abril"
        Month.MAY -> "Mayo"
        Month.JUNE -> "Junio"
        Month.JULY -> "Julio"
        Month.AUGUST -> "Agosto"
        Month.SEPTEMBER -> "Septiembre"
        Month.OCTOBER -> "Octubre"
        Month.NOVEMBER -> "Noviembre"
        Month.DECEMBER -> "Diciembre"
    }
}
