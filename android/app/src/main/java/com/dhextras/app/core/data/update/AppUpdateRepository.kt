package com.dhextras.app.core.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.dhextras.app.BuildConfig
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.AppUpdatePolicy
import com.dhextras.app.core.domain.AvailableAppUpdate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

interface AppUpdateRepository {
    suspend fun checkLatestRelease(): AppResult<AvailableAppUpdate?>
    suspend fun downloadAndVerifyApk(
        update: AvailableAppUpdate,
        onProgress: (Int) -> Unit,
    ): AppResult<File>
    suspend fun cleanupStaleApks()
}

private class DisallowedUpdateUrlException(url: String) : IOException("Disallowed update URL: $url")

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
)

class GitHubAppUpdateRepository(
    private val updatesDir: File,
    private val releaseApiUrl: String = BuildConfig.GITHUB_RELEASE_API_URL,
    baseHttpClient: OkHttpClient = defaultHttpClient(),
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val urlValidator: (String) -> Boolean = AppUpdatePolicy::isAllowedUpdateUrl,
    private val maxApkBytes: Long = AppUpdatePolicy.MAX_APK_BYTES,
) : AppUpdateRepository {

    constructor(context: Context) : this(
        updatesDir = File(context.cacheDir, UPDATES_DIR_NAME),
    )

    // Network interceptor validates EVERY initial request and redirect hop BEFORE any network I/O occurs
    private val httpClient: OkHttpClient = baseHttpClient.newBuilder()
        .addNetworkInterceptor { chain ->
            val requestUrl = chain.request().url.toString()
            if (!urlValidator(requestUrl)) {
                throw DisallowedUpdateUrlException(requestUrl)
            }
            chain.proceed(chain.request())
        }
        .build()

    // Serializes disk operations so cleanupStaleApks() never races with downloadAndVerifyApk()
    private val diskMutex = Mutex()

    override suspend fun checkLatestRelease(): AppResult<AvailableAppUpdate?> = withContext(Dispatchers.IO) {
        if (!urlValidator(releaseApiUrl)) {
            return@withContext AppResult.Failure(AppError.Unexpected)
        }
        val request = Request.Builder()
            .url(releaseApiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@withContext AppResult.Success(null)
                }
                if (!response.isSuccessful) {
                    return@withContext AppResult.Failure(AppError.ServerUnavailable)
                }
                val body = readBoundedUtf8(response.body, MAX_RELEASE_JSON_BYTES)
                    ?: return@withContext AppResult.Failure(AppError.ServerUnavailable)
                if (body.isBlank()) {
                    return@withContext AppResult.Success(null)
                }
                val release = runCatching { json.decodeFromString<GitHubReleaseDto>(body) }.getOrNull()
                    ?: return@withContext AppResult.Failure(AppError.ServerUnavailable)

                if (release.draft || release.prerelease) {
                    return@withContext AppResult.Success(null)
                }

                val versionCode = AppUpdatePolicy.parseBuildTagVersionCode(release.tagName)
                    ?: return@withContext AppResult.Success(null)

                val apkAsset = release.assets.firstOrNull {
                    it.name.endsWith(".apk", ignoreCase = true)
                } ?: return@withContext AppResult.Success(null)

                // Fail closed: require both APK and .sha256 assets with allowlisted HTTPS URLs
                val shaAsset = release.assets.firstOrNull {
                    it.name.endsWith(".sha256", ignoreCase = true)
                } ?: return@withContext AppResult.Failure(AppError.Unexpected)

                if (!urlValidator(apkAsset.browserDownloadUrl) || !urlValidator(shaAsset.browserDownloadUrl)) {
                    return@withContext AppResult.Failure(AppError.Unexpected)
                }

                val versionName = AppUpdatePolicy.formatVersionName(release.name, versionCode)
                AppResult.Success(
                    AvailableAppUpdate(
                        versionCode = versionCode,
                        versionName = versionName,
                        downloadUrl = apkAsset.browserDownloadUrl,
                        sha256Url = shaAsset.browserDownloadUrl,
                        expectedSizeBytes = apkAsset.size.takeIf { it > 0L },
                    ),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: DisallowedUpdateUrlException) {
            AppResult.Failure(AppError.Unexpected)
        } catch (_: IOException) {
            AppResult.Failure(AppError.NoInternet)
        } catch (_: Throwable) {
            AppResult.Failure(AppError.Unexpected)
        }
    }

    override suspend fun downloadAndVerifyApk(
        update: AvailableAppUpdate,
        onProgress: (Int) -> Unit,
    ): AppResult<File> = withContext(Dispatchers.IO) {
        if (!urlValidator(update.downloadUrl) || !urlValidator(update.sha256Url)) {
            return@withContext AppResult.Failure(AppError.Unexpected)
        }

        diskMutex.withLock {
            deleteAllFilesInUpdatesDir()
            if (!updatesDir.exists() && !updatesDir.mkdirs()) {
                return@withLock AppResult.Failure(AppError.Unexpected)
            }

            val partFile = File(updatesDir, PART_APK_NAME)
            val finalFile = File(updatesDir, FINAL_APK_NAME)
            var succeeded = false

            try {
                // Fail closed: always fetch and validate SHA-256 checksum before accepting APK
                val expectedSha256 = fetchExpectedSha256(update.sha256Url)
                    ?: return@withLock AppResult.Failure(AppError.ServerUnavailable)

                val request = Request.Builder()
                    .url(update.downloadUrl)
                    .header("User-Agent", USER_AGENT)
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withLock AppResult.Failure(AppError.ServerUnavailable)
                    }
                    val body = response.body ?: return@withLock AppResult.Failure(AppError.ServerUnavailable)
                    val totalBytes = body.contentLength().takeIf { it > 0L } ?: update.expectedSizeBytes ?: -1L
                    if (totalBytes > maxApkBytes) {
                        return@withLock AppResult.Failure(AppError.Unexpected)
                    }

                    val digest = MessageDigest.getInstance("SHA-256")
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var lastReportedPercent = -1

                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            while (true) {
                                coroutineContext.ensureActive()
                                val read = input.read(buffer)
                                if (read < 0) break
                                downloaded += read
                                if (downloaded > maxApkBytes) {
                                    return@withLock AppResult.Failure(AppError.Unexpected)
                                }
                                digest.update(buffer, 0, read)
                                output.write(buffer, 0, read)
                                if (totalBytes > 0L) {
                                    val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                    if (pct != lastReportedPercent) {
                                        lastReportedPercent = pct
                                        onProgress(pct)
                                    }
                                }
                            }
                            output.flush()
                        }
                    }

                    if (downloaded <= 0L) {
                        return@withLock AppResult.Failure(AppError.ServerUnavailable)
                    }

                    val actualHex = digest.digest().joinToString("") { "%02x".format(Locale.ROOT, it) }
                    if (!MessageDigest.isEqual(
                            actualHex.toByteArray(Charsets.US_ASCII),
                            expectedSha256.toByteArray(Charsets.US_ASCII),
                        )
                    ) {
                        return@withLock AppResult.Failure(AppError.Unexpected)
                    }

                    if (finalFile.exists()) {
                        finalFile.delete()
                    }
                    if (!partFile.renameTo(finalFile)) {
                        partFile.copyTo(finalFile, overwrite = true)
                        partFile.delete()
                    }
                    onProgress(100)
                    succeeded = true
                    AppResult.Success(finalFile)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: DisallowedUpdateUrlException) {
                AppResult.Failure(AppError.Unexpected)
            } catch (_: IOException) {
                AppResult.Failure(AppError.NoInternet)
            } catch (_: Throwable) {
                AppResult.Failure(AppError.Unexpected)
            } finally {
                if (!succeeded) {
                    runCatching { partFile.delete() }
                    runCatching { finalFile.delete() }
                }
            }
        }
    }

    private suspend fun fetchExpectedSha256(url: String): String? {
        coroutineContext.ensureActive()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        return try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val text = readBoundedUtf8(response.body, MAX_SHA256_BYTES) ?: return null
                AppUpdatePolicy.parseSha256File(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: DisallowedUpdateUrlException) {
            throw e
        } catch (_: IOException) {
            null
        }
    }

    private fun readBoundedUtf8(body: ResponseBody?, maxBytes: Int): String? {
        if (body == null) return null
        val declared = body.contentLength()
        if (declared > maxBytes) return null
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var total = 0
        body.byteStream().use { input ->
            while (true) {
                val read = input.read(buf)
                if (read < 0) break
                total += read
                if (total > maxBytes) return null
                out.write(buf, 0, read)
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }

    override suspend fun cleanupStaleApks() = withContext(Dispatchers.IO) {
        diskMutex.withLock {
            deleteAllFilesInUpdatesDir()
        }
    }

    private fun deleteAllFilesInUpdatesDir() {
        runCatching {
            if (!updatesDir.exists()) return
            updatesDir.listFiles()?.forEach { file ->
                runCatching { file.delete() }
            }
        }
    }

    companion object {
        const val UPDATES_DIR_NAME = "updates"
        const val PART_APK_NAME = "dhextras-update.apk.part"
        const val FINAL_APK_NAME = "dhextras-update.apk"
        private const val USER_AGENT = "DHExtras-Android"
        private const val MAX_RELEASE_JSON_BYTES = 1024 * 1024 // 1 MB
        private const val MAX_SHA256_BYTES = 4096 // 4 KB

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }
}

object AppUpdateInstaller {

    fun canInstallPackages(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun buildUnknownSourcesSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        )

    fun buildAppDetailsFallbackIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        )

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.isFile) return false
        return runCatching {
            val authority = "${BuildConfig.APPLICATION_ID}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
    }
}
