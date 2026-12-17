package com.dhextras.app.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdatePolicyTest {

    @Test
    fun parseBuildTagVersionCodeAcceptsPositiveBuildTagsAndRejectsMalformed() {
        assertEquals(1, AppUpdatePolicy.parseBuildTagVersionCode("build-1"))
        assertEquals(42, AppUpdatePolicy.parseBuildTagVersionCode(" build-42 "))
        assertNull(AppUpdatePolicy.parseBuildTagVersionCode("build-0"))
        assertNull(AppUpdatePolicy.parseBuildTagVersionCode("build-01"))
        assertNull(AppUpdatePolicy.parseBuildTagVersionCode("build--3"))
        assertNull(AppUpdatePolicy.parseBuildTagVersionCode("v1.0.5"))
        assertNull(AppUpdatePolicy.parseBuildTagVersionCode("build-999999999999999"))
        assertNull(AppUpdatePolicy.parseBuildTagVersionCode(""))
    }

    @Test
    fun isAllowedUpdateUrlEnforcesHttpsAndStrictGitHubHostAllowlist() {
        assertTrue(AppUpdatePolicy.isAllowedUpdateUrl("https://api.github.com/repos/gochoag/dhextras/releases/latest"))
        assertTrue(AppUpdatePolicy.isAllowedUpdateUrl("https://github.com/gochoag/dhextras/releases/download/build-2/dhextras.apk"))
        assertTrue(AppUpdatePolicy.isAllowedUpdateUrl("https://objects.githubusercontent.com/github-production-release-asset/foo.apk"))
        assertTrue(AppUpdatePolicy.isAllowedUpdateUrl("https://release-assets.githubusercontent.com/foo.apk"))

        // Reject cleartext HTTP, spoofing subdomains, and third-party hosts
        assertFalse(AppUpdatePolicy.isAllowedUpdateUrl("http://github.com/gochoag/dhextras/releases/download/build-2/dhextras.apk"))
        assertFalse(AppUpdatePolicy.isAllowedUpdateUrl("https://github.com.evil.example/dhextras.apk"))
        assertFalse(AppUpdatePolicy.isAllowedUpdateUrl("https://evil.example/github.com/dhextras.apk"))
        assertFalse(AppUpdatePolicy.isAllowedUpdateUrl("file:///sdcard/dhextras.apk"))
        assertFalse(AppUpdatePolicy.isAllowedUpdateUrl("not a url"))
    }

    @Test
    fun parseSha256FileExtractsValidHexAndRejectsInvalidContent() {
        val validHex = "a".repeat(64)
        assertEquals(validHex, AppUpdatePolicy.parseSha256File("${validHex.uppercase()}  dhextras.apk\n"))
        assertEquals(validHex, AppUpdatePolicy.parseSha256File("  $validHex  "))
        assertNull(AppUpdatePolicy.parseSha256File("shorthex dhextras.apk"))
        assertNull(AppUpdatePolicy.parseSha256File("${"g".repeat(64)} dhextras.apk"))
        assertNull(AppUpdatePolicy.parseSha256File("   "))
    }

    @Test
    fun automaticCheckCooldownAllowsResumeChecksAfterIntervalAndRespectsBusyFlag() {
        val t0 = 1_700_000_000_000L
        assertTrue(AppUpdatePolicy.shouldPerformAutomaticCheck(nowMillis = t0, lastCheckMillis = 0L, isBusy = false))
        assertFalse(AppUpdatePolicy.shouldPerformAutomaticCheck(nowMillis = t0, lastCheckMillis = 0L, isBusy = true))

        // Within 5-minute cooldown -> skipped
        assertFalse(
            AppUpdatePolicy.shouldPerformAutomaticCheck(
                nowMillis = t0 + 4L * 60L * 1000L,
                lastCheckMillis = t0,
                isBusy = false,
            ),
        )
        // At/after 5-minute cooldown -> allowed on foreground ON_RESUME
        assertTrue(
            AppUpdatePolicy.shouldPerformAutomaticCheck(
                nowMillis = t0 + AppUpdatePolicy.AUTO_CHECK_COOLDOWN_MILLIS,
                lastCheckMillis = t0,
                isBusy = false,
            ),
        )
    }

    @Test
    fun shouldPromptUpdateHandlesDismissalNewerReleasesAndManualChecks() {
        assertFalse(AppUpdatePolicy.shouldPromptUpdate(remoteVersionCode = 5, currentVersionCode = 5, dismissedVersionCode = null, manualCheck = false))
        assertFalse(AppUpdatePolicy.shouldPromptUpdate(remoteVersionCode = 4, currentVersionCode = 5, dismissedVersionCode = null, manualCheck = true))
        assertTrue(AppUpdatePolicy.shouldPromptUpdate(remoteVersionCode = 6, currentVersionCode = 5, dismissedVersionCode = null, manualCheck = false))
        assertFalse(AppUpdatePolicy.shouldPromptUpdate(remoteVersionCode = 6, currentVersionCode = 5, dismissedVersionCode = 6, manualCheck = false))
        assertTrue(AppUpdatePolicy.shouldPromptUpdate(remoteVersionCode = 6, currentVersionCode = 5, dismissedVersionCode = 6, manualCheck = true))
        assertTrue(AppUpdatePolicy.shouldPromptUpdate(remoteVersionCode = 7, currentVersionCode = 5, dismissedVersionCode = 6, manualCheck = false))
    }
}
