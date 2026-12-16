package com.dhextras.app.core.domain

import java.time.ZonedDateTime

enum class ReminderPresentationMode {
    FULL_SCREEN_LOCKED,
    OVERLAY_MODAL,
    HEADS_UP_NOTIFICATION_FALLBACK,
}

object ReminderSchedulePolicy {

    const val MIN_DELAY_MILLIS: Long = 60_000L

    fun computeNextTriggerEpochMillis(
        targetHour: Int,
        now: ZonedDateTime,
        minLeadMillis: Long = 0L,
    ): Long {
        val clampedHour = targetHour.coerceIn(0, 23)
        val nowEpoch = now.toInstant().toEpochMilli()
        val effectiveLead = minLeadMillis.coerceAtLeast(0L)
        var nextRun = now.withHour(clampedHour).withMinute(0).withSecond(0).withNano(0)
        val delta = nextRun.toInstant().toEpochMilli() - nowEpoch
        if (delta <= 0L || delta < effectiveLead) {
            nextRun = nextRun.plusDays(1)
        }
        return nextRun.toInstant().toEpochMilli()
    }

    fun computeDelayUntilNextHourMillis(
        targetHour: Int,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Long {
        val triggerMillis = computeNextTriggerEpochMillis(targetHour, now)
        val nowMillis = now.toInstant().toEpochMilli()
        return (triggerMillis - nowMillis).coerceAtLeast(MIN_DELAY_MILLIS)
    }

    fun shouldFireReminder(
        settingsEnabled: Boolean,
        userRole: UserRole?,
        alreadyLoggedToday: Boolean,
    ): Boolean = settingsEnabled && userRole == UserRole.WORKER && !alreadyLoggedToday

    fun resolvePresentationMode(
        isScreenLockedOrOff: Boolean,
        canDrawOverlays: Boolean,
        canUseFullScreenIntent: Boolean = true,
    ): ReminderPresentationMode = when {
        isScreenLockedOrOff && canUseFullScreenIntent -> ReminderPresentationMode.FULL_SCREEN_LOCKED
        canDrawOverlays -> ReminderPresentationMode.OVERLAY_MODAL
        else -> ReminderPresentationMode.HEADS_UP_NOTIFICATION_FALLBACK
    }
}
