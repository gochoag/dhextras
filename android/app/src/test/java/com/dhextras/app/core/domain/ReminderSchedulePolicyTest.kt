package com.dhextras.app.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderSchedulePolicyTest {

    private val zone = ZoneId.of("America/Guayaquil")

    @Test
    fun computeNextTriggerSchedulesTodayBeforeTargetHourAndTomorrowAtOrAfter() {
        val beforeTarget = ZonedDateTime.of(2026, 12, 16, 18, 45, 0, 0, zone)
        val triggerToday = ReminderSchedulePolicy.computeNextTriggerEpochMillis(19, beforeTarget)
        assertEquals(
            ZonedDateTime.of(2026, 12, 16, 19, 0, 0, 0, zone).toInstant().toEpochMilli(),
            triggerToday,
        )

        val exactTarget = ZonedDateTime.of(2026, 12, 16, 19, 0, 0, 0, zone)
        val triggerTomorrow = ReminderSchedulePolicy.computeNextTriggerEpochMillis(19, exactTarget)
        assertEquals(
            ZonedDateTime.of(2026, 12, 17, 19, 0, 0, 0, zone).toInstant().toEpochMilli(),
            triggerTomorrow,
        )

        val afterTargetYearRollover = ZonedDateTime.of(2026, 12, 31, 21, 5, 0, 0, zone)
        val triggerNextYear = ReminderSchedulePolicy.computeNextTriggerEpochMillis(21, afterTargetYearRollover)
        assertEquals(
            ZonedDateTime.of(2027, 1, 1, 21, 0, 0, 0, zone).toInstant().toEpochMilli(),
            triggerNextYear,
        )
    }

    @Test
    fun computeNextTriggerClampsOutOfRangeHoursAndDelayEnforcesOneMinuteFloor() {
        val now = ZonedDateTime.of(2026, 12, 16, 18, 59, 45, 0, zone)
        // 15 seconds until 19:00 -> delay floors at 60_000ms
        assertEquals(60_000L, ReminderSchedulePolicy.computeDelayUntilNextHourMillis(19, now))

        // Out-of-range hour (99 -> 23, -5 -> 0) never throws DateTimeException
        val clampedHigh = ReminderSchedulePolicy.computeNextTriggerEpochMillis(99, now)
        assertEquals(23, Instant.ofEpochMilli(clampedHigh).atZone(zone).hour)

        val clampedLow = ReminderSchedulePolicy.computeNextTriggerEpochMillis(-5, now)
        assertEquals(0, Instant.ofEpochMilli(clampedLow).atZone(zone).hour)

        // Post-fire early RTC alarm delivery (e.g. 200ms before 19:00) advances to tomorrow instead of double-firing
        val earlyRtcFire = ZonedDateTime.of(2026, 12, 16, 18, 59, 59, 800_000_000, zone)
        val reArmedNextDay = ReminderSchedulePolicy.computeNextTriggerEpochMillis(
            targetHour = 19,
            now = earlyRtcFire,
            minLeadMillis = ReminderSchedulePolicy.MIN_DELAY_MILLIS,
        )
        assertEquals(
            ZonedDateTime.of(2026, 12, 17, 19, 0, 0, 0, zone).toInstant().toEpochMilli(),
            reArmedNextDay,
        )
    }

    @Test
    fun shouldFireReminderRequiresEnabledWorkerAndNoEntryToday() {
        assertTrue(
            ReminderSchedulePolicy.shouldFireReminder(
                settingsEnabled = true,
                userRole = UserRole.WORKER,
                alreadyLoggedToday = false,
            ),
        )
        assertFalse(
            ReminderSchedulePolicy.shouldFireReminder(
                settingsEnabled = false,
                userRole = UserRole.WORKER,
                alreadyLoggedToday = false,
            ),
        )
        assertFalse(
            ReminderSchedulePolicy.shouldFireReminder(
                settingsEnabled = true,
                userRole = UserRole.WORKER,
                alreadyLoggedToday = true,
            ),
        )
        assertFalse(
            ReminderSchedulePolicy.shouldFireReminder(
                settingsEnabled = true,
                userRole = UserRole.SUPERADMIN,
                alreadyLoggedToday = false,
            ),
        )
        assertFalse(
            ReminderSchedulePolicy.shouldFireReminder(
                settingsEnabled = true,
                userRole = null,
                alreadyLoggedToday = false,
            ),
        )
    }

    @Test
    fun resolvePresentationModeSelectsLockedFullScreenOverlayModalOrHeadsUpFallback() {
        assertEquals(
            ReminderPresentationMode.FULL_SCREEN_LOCKED,
            ReminderSchedulePolicy.resolvePresentationMode(
                isScreenLockedOrOff = true,
                canDrawOverlays = false,
            ),
        )
        assertEquals(
            ReminderPresentationMode.FULL_SCREEN_LOCKED,
            ReminderSchedulePolicy.resolvePresentationMode(
                isScreenLockedOrOff = true,
                canDrawOverlays = true,
            ),
        )
        assertEquals(
            ReminderPresentationMode.OVERLAY_MODAL,
            ReminderSchedulePolicy.resolvePresentationMode(
                isScreenLockedOrOff = false,
                canDrawOverlays = true,
            ),
        )
        assertEquals(
            ReminderPresentationMode.HEADS_UP_NOTIFICATION_FALLBACK,
            ReminderSchedulePolicy.resolvePresentationMode(
                isScreenLockedOrOff = false,
                canDrawOverlays = false,
            ),
        )
        // Android 14+ when canUseFullScreenIntent() is denied: falls back to overlay or sound notification
        assertEquals(
            ReminderPresentationMode.OVERLAY_MODAL,
            ReminderSchedulePolicy.resolvePresentationMode(
                isScreenLockedOrOff = true,
                canDrawOverlays = true,
                canUseFullScreenIntent = false,
            ),
        )
        assertEquals(
            ReminderPresentationMode.HEADS_UP_NOTIFICATION_FALLBACK,
            ReminderSchedulePolicy.resolvePresentationMode(
                isScreenLockedOrOff = true,
                canDrawOverlays = false,
                canUseFullScreenIntent = false,
            ),
        )
    }
}
