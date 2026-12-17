package com.dhextras.app.core.domain

import java.net.URI
import java.util.Locale

data class AvailableAppUpdate(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val sha256Url: String,
    val expectedSizeBytes: Long?,
)

object AppUpdatePolicy {

    const val AUTO_CHECK_COOLDOWN_MILLIS: Long = 5L * 60L * 1000L
    const val MAX_APK_BYTES: Long = 80L * 1024L * 1024L

    private val BUILD_TAG_REGEX = Regex("^build-([1-9][0-9]*)$")
    private val SHA256_REGEX = Regex("^[0-9a-f]{64}$")

    private val ALLOWED_HOSTS = setOf(
        "github.com",
        "api.github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com",
    )

    fun parseBuildTagVersionCode(tagName: String): Int? {
        val match = BUILD_TAG_REGEX.matchEntire(tagName.trim()) ?: return null
        return match.groupValues[1].toIntOrNull()?.takeIf { it > 0 }
    }

    fun formatVersionName(releaseTitle: String, versionCode: Int): String {
        val cleaned = releaseTitle.trim()
        val versionMatch = Regex("v?([0-9]+\\.[0-9]+\\.[0-9]+)").find(cleaned)
        return versionMatch?.groupValues?.get(1) ?: "1.0.$versionCode"
    }

    fun isAllowedUpdateUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        return host in ALLOWED_HOSTS
    }

    fun parseSha256File(rawText: String): String? {
        val firstToken = rawText.trim()
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.split(Regex("\\s+"))
            ?.firstOrNull()
            ?.lowercase(Locale.ROOT)
            ?: return null
        return if (SHA256_REGEX.matches(firstToken)) firstToken else null
    }

    fun shouldPerformAutomaticCheck(
        nowMillis: Long,
        lastCheckMillis: Long,
        isBusy: Boolean,
        minIntervalMillis: Long = AUTO_CHECK_COOLDOWN_MILLIS,
    ): Boolean {
        if (isBusy) return false
        if (lastCheckMillis <= 0L) return true
        return (nowMillis - lastCheckMillis) >= minIntervalMillis
    }

    fun shouldPromptUpdate(
        remoteVersionCode: Int,
        currentVersionCode: Int,
        dismissedVersionCode: Int?,
        manualCheck: Boolean,
    ): Boolean {
        if (remoteVersionCode <= currentVersionCode) return false
        if (manualCheck) return true
        return dismissedVersionCode != remoteVersionCode
    }
}
