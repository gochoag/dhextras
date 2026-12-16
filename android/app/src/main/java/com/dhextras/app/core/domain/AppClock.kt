package com.dhextras.app.core.domain

import java.time.LocalDate
import java.time.ZoneId

interface AppClock {
    fun today(): LocalDate
    fun nowEpochMillis(): Long
}

class SystemAppClock(
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : AppClock {
    override fun today(): LocalDate = LocalDate.now(zoneId)
    override fun nowEpochMillis(): Long = System.currentTimeMillis()
}
