package com.dhextras.app.core.domain

import java.time.LocalDate
import java.time.YearMonth

object WorkDatePolicy {
    fun isMonthAllowed(yearMonth: YearMonth, today: LocalDate): Boolean =
        !yearMonth.isAfter(YearMonth.from(today))

    fun canNavigateNextMonth(yearMonth: YearMonth, today: LocalDate): Boolean =
        yearMonth.isBefore(YearMonth.from(today))

    fun isCurrentMonth(yearMonth: YearMonth, today: LocalDate): Boolean =
        yearMonth == YearMonth.from(today)

    fun isPastMonth(yearMonth: YearMonth, today: LocalDate): Boolean =
        yearMonth.isBefore(YearMonth.from(today))

    fun validateMutableDate(
        workDate: LocalDate,
        role: UserRole,
        today: LocalDate,
    ): AppError? {
        if (workDate.isAfter(today)) {
            return AppError.FutureDateNotAllowed
        }
        if (role == UserRole.WORKER && YearMonth.from(workDate) != YearMonth.from(today)) {
            return AppError.PastMonthLocked
        }
        return null
    }

    fun canMutateDate(
        workDate: LocalDate,
        role: UserRole,
        today: LocalDate,
    ): Boolean = validateMutableDate(workDate, role, today) == null
}
