package com.dhextras.app.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class WorkDatePolicyTest {

    private val today = LocalDate.of(2026, 12, 15)

    @Test
    fun monthNavigationBlocksFutureMonthsAndHidesNextOnCurrentMonth() {
        val currentMonth = YearMonth.of(2026, 12)
        val pastMonth = YearMonth.of(2026, 11)
        val futureMonth = YearMonth.of(2027, 1)

        assertTrue(WorkDatePolicy.isMonthAllowed(currentMonth, today))
        assertTrue(WorkDatePolicy.isMonthAllowed(pastMonth, today))
        assertFalse(WorkDatePolicy.isMonthAllowed(futureMonth, today))

        assertFalse(WorkDatePolicy.canNavigateNextMonth(currentMonth, today))
        assertTrue(WorkDatePolicy.canNavigateNextMonth(pastMonth, today))
        assertFalse(WorkDatePolicy.canNavigateNextMonth(futureMonth, today))
    }

    @Test
    fun workerCanMutateCurrentMonthUpToTodayOnly() {
        assertNull(WorkDatePolicy.validateMutableDate(LocalDate.of(2026, 12, 1), UserRole.WORKER, today))
        assertNull(WorkDatePolicy.validateMutableDate(today, UserRole.WORKER, today))

        assertEquals(
            AppError.FutureDateNotAllowed,
            WorkDatePolicy.validateMutableDate(LocalDate.of(2026, 12, 16), UserRole.WORKER, today),
        )
        assertEquals(
            AppError.PastMonthLocked,
            WorkDatePolicy.validateMutableDate(LocalDate.of(2026, 11, 30), UserRole.WORKER, today),
        )
    }

    @Test
    fun workerCannotMutateYesterdayAcrossMonthBoundary() {
        val firstOfDecember = LocalDate.of(2026, 12, 1)
        val novemberLastDay = LocalDate.of(2026, 11, 30)

        assertEquals(
            AppError.PastMonthLocked,
            WorkDatePolicy.validateMutableDate(novemberLastDay, UserRole.WORKER, firstOfDecember),
        )
        assertFalse(WorkDatePolicy.canMutateDate(novemberLastDay, UserRole.WORKER, firstOfDecember))
    }

    @Test
    fun superadminCanMutatePastMonthsButNeverFutureDates() {
        assertNull(WorkDatePolicy.validateMutableDate(LocalDate.of(2025, 1, 10), UserRole.SUPERADMIN, today))
        assertNull(WorkDatePolicy.validateMutableDate(LocalDate.of(2026, 11, 30), UserRole.SUPERADMIN, today))
        assertNull(WorkDatePolicy.validateMutableDate(today, UserRole.SUPERADMIN, today))

        assertEquals(
            AppError.FutureDateNotAllowed,
            WorkDatePolicy.validateMutableDate(LocalDate.of(2026, 12, 16), UserRole.SUPERADMIN, today),
        )
    }
}
