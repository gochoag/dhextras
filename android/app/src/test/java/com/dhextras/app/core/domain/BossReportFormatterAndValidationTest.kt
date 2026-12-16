package com.dhextras.app.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class BossReportFormatterAndValidationTest {

    private fun entry(date: LocalDate, type: EntryType, lots: List<String>): WorkEntry {
        val parsed = (LotCode.parseList(lots) as AppResult.Success).value
        return WorkEntry(
            localId = date.toString(),
            remoteId = date.toString(),
            userId = "u1",
            workerFullName = "Carlos Mendez",
            workerUsername = "cmendez",
            entryType = type,
            workDate = date,
            lots = parsed,
            syncState = SyncState.SYNCED,
            updatedAtMillis = 1000L,
        )
    }

    @Test
    fun notebookReportBuildsHoursChronologicallyWithYJoinAndNumericTotal() {
        val entries = listOf(
            entry(LocalDate.of(2026, 12, 14), EntryType.HOURS, listOf("A10", "B20", "C2")),
            entry(LocalDate.of(2026, 12, 3), EntryType.HOURS, listOf("D12")),
        )
        val report = BossReportFormatter.buildNotebookData(
            entryType = EntryType.HOURS,
            yearMonth = YearMonth.of(2026, 12),
            workerFullName = "  Carlos Mendez  ",
            entries = entries,
        )
        assertEquals(EntryType.HOURS, report.entryType)
        assertEquals("CARLOS MENDEZ", report.workerNameUpper)
        assertEquals("HORAS EXTRAS - DICIEMBRE 2026", report.sectionMonthUpper)
        assertEquals(
            listOf(
                NotebookReportRow("03/12/2026", "D12"),
                NotebookReportRow("14/12/2026", "A10 y B20 y C2"),
            ),
            report.rows,
        )
        assertEquals("Total: 2", report.totalLabel)
    }

    @Test
    fun notebookReportBuildsDaysAndEmptyListsWithExactTotalLabel() {
        val singleDay = BossReportFormatter.buildNotebookData(
            entryType = EntryType.DAYS,
            yearMonth = YearMonth.of(2026, 11),
            workerFullName = "Rosa Vargas",
            entries = listOf(entry(LocalDate.of(2026, 11, 20), EntryType.DAYS, listOf("B4", "C15"))),
        )
        assertEquals("ROSA VARGAS", singleDay.workerNameUpper)
        assertEquals("DÍAS EXTRAS - NOVIEMBRE 2026", singleDay.sectionMonthUpper)
        assertEquals(listOf(NotebookReportRow("20/11/2026", "B4 y C15")), singleDay.rows)
        assertEquals("Total: 1", singleDay.totalLabel)

        val empty = BossReportFormatter.buildNotebookData(
            entryType = EntryType.HOURS,
            yearMonth = YearMonth.of(2026, 12),
            workerFullName = "Rosa Vargas",
            entries = emptyList(),
        )
        assertTrue(empty.rows.isEmpty())
        assertEquals("Total: 0", empty.totalLabel)
    }

    @Test
    fun notebookReportDefensivelyFiltersOutOtherSectionsAndOtherMonths() {
        val mixedEntries = listOf(
            entry(LocalDate.of(2026, 12, 10), EntryType.HOURS, listOf("A4")),
            entry(LocalDate.of(2026, 12, 12), EntryType.DAYS, listOf("B9")),
            entry(LocalDate.of(2026, 11, 28), EntryType.HOURS, listOf("C1")),
            entry(LocalDate.of(2026, 12, 4), EntryType.HOURS, listOf("D15", "E2")),
        )
        val report = BossReportFormatter.buildNotebookData(
            entryType = EntryType.HOURS,
            yearMonth = YearMonth.of(2026, 12),
            workerFullName = "Carlos Mendez",
            entries = mixedEntries,
        )
        assertEquals(
            listOf(
                NotebookReportRow("04/12/2026", "D15 y E2"),
                NotebookReportRow("10/12/2026", "A4"),
            ),
            report.rows,
        )
        assertEquals("Total: 2", report.totalLabel)
    }

    @Test
    fun workerValidationEnforcesStrictTopToBottomPriority() {
        assertEquals(
            AppResult.Failure(AppError.InvalidFullName),
            WorkerValidation.validateNewWorkerTopToBottom("Al", "bad user", "123"),
        )
        assertEquals(
            AppResult.Failure(AppError.InvalidUsername),
            WorkerValidation.validateNewWorkerTopToBottom("Pedro Silva", "bad user", "123"),
        )
        assertEquals(
            AppResult.Failure(AppError.InvalidPassword),
            WorkerValidation.validateNewWorkerTopToBottom("Pedro Silva", "psilva", "12345"),
        )

        val valid = WorkerValidation.validateNewWorkerTopToBottom(
            fullName = "  Pedro   Silva  ",
            username = "  PSilva.01 ",
            password = "secret99",
        )
        assertTrue(valid is AppResult.Success)
        val data = (valid as AppResult.Success).value
        assertEquals("Pedro Silva", data.fullName)
        assertEquals("psilva.01", data.username)
        assertEquals("secret99", data.password)
    }
}
