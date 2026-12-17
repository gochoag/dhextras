package com.dhextras.app.core.data.update

import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.AppUpdatePolicy
import com.dhextras.app.core.domain.AvailableAppUpdate
import com.dhextras.app.core.ui.components.AppUpdateController
import com.dhextras.app.core.ui.components.AppUpdateDialogState
import com.dhextras.app.core.ui.components.ManualCheckFeedback
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class GitHubAppUpdateRepositoryAndControllerTest {

    private lateinit var server: MockWebServer
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        tempDir = Files.createTempDirectory("dhextras-update-test").toFile()
    }

    @After
    fun tearDown() {
        server.shutdown()
        tempDir.deleteRecursively()
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(Locale.ROOT, it) }

    @Test
    fun repositoryParsesLatestReleaseDownloadsVerifiesSha256AndCleansStaleFiles() = runTest {
        val apkBytes = "FAKE-SIGNED-APK-CONTENT-1234567890".repeat(200).toByteArray()
        val expectedHash = sha256Hex(apkBytes)
        val apkUrl = server.url("/download/dhextras.apk").toString()
        val shaUrl = server.url("/download/dhextras.apk.sha256").toString()

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "tag_name": "build-5",
                  "name": "DH Extras v1.0.5",
                  "draft": false,
                  "prerelease": false,
                  "assets": [
                    {"name": "dhextras.apk", "browser_download_url": "$apkUrl", "size": ${apkBytes.size}},
                    {"name": "dhextras.apk.sha256", "browser_download_url": "$shaUrl", "size": 78}
                  ]
                }
                """.trimIndent(),
            ),
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody("$expectedHash  dhextras.apk\n"))
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(apkBytes)))

        val repo = GitHubAppUpdateRepository(
            updatesDir = tempDir,
            releaseApiUrl = server.url("/repos/gochoag/dhextras/releases/latest").toString(),
            urlValidator = { true },
        )

        // Pre-populate an old stale file to verify cleanup prevents cache accumulation
        File(tempDir, "old-version.apk").writeText("stale")

        val checkResult = repo.checkLatestRelease()
        assertTrue(checkResult is AppResult.Success)
        val update = (checkResult as AppResult.Success).value!!
        assertEquals(5, update.versionCode)
        assertEquals("1.0.5", update.versionName)

        val progressValues = mutableListOf<Int>()
        val downloadResult = repo.downloadAndVerifyApk(update) { pct -> progressValues.add(pct) }
        assertTrue(downloadResult is AppResult.Success)
        val downloadedFile = (downloadResult as AppResult.Success).value
        assertTrue(downloadedFile.isFile)
        assertEquals(apkBytes.size.toLong(), downloadedFile.length())
        assertEquals(100, progressValues.last())
        assertFalse("Old stale APK must be removed", File(tempDir, "old-version.apk").exists())
        assertEquals(1, tempDir.listFiles()?.size)

        // cleanupStaleApks removes everything (0 bytes left on device after install)
        repo.cleanupStaleApks()
        assertEquals(0, tempDir.listFiles()?.size ?: 0)
    }

    @Test
    fun repositoryFailsClosedOnMissingSha256OrCorruptedChecksumOrMaxApkBytesOverflow() = runTest {
        val apkUrl = server.url("/download/dhextras.apk").toString()
        val shaUrl = server.url("/download/dhextras.apk.sha256").toString()

        // 1. Release missing .sha256 asset fails closed with Unexpected
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "tag_name": "build-6",
                  "name": "DH Extras v1.0.6",
                  "draft": false,
                  "prerelease": false,
                  "assets": [
                    {"name": "dhextras.apk", "browser_download_url": "$apkUrl", "size": 100}
                  ]
                }
                """.trimIndent(),
            ),
        )
        val repo = GitHubAppUpdateRepository(
            updatesDir = tempDir,
            releaseApiUrl = server.url("/latest").toString(),
            urlValidator = { true },
            maxApkBytes = 512L,
        )
        assertEquals(AppResult.Failure(AppError.Unexpected), repo.checkLatestRelease())

        // 2. HTTP 500 fetching .sha256 fails closed without downloading APK
        server.enqueue(MockResponse().setResponseCode(500))
        val update = AvailableAppUpdate(2, "1.0.2", apkUrl, shaUrl, 200L)
        assertEquals(AppResult.Failure(AppError.ServerUnavailable), repo.downloadAndVerifyApk(update) {})
        assertEquals(0, tempDir.listFiles()?.size ?: 0)

        // 3. Corrupted SHA-256 mismatch fails and leaves 0 bytes on disk
        val apkBytes = "CORRUPTED-APK-BYTES".toByteArray()
        server.enqueue(MockResponse().setResponseCode(200).setBody("${"0".repeat(64)}  dhextras.apk\n"))
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(apkBytes)))
        assertEquals(AppResult.Failure(AppError.Unexpected), repo.downloadAndVerifyApk(update) {})
        assertEquals(0, tempDir.listFiles()?.size ?: 0)

        // 4. APK exceeding maxApkBytes (512 bytes) is rejected and leaves 0 bytes on disk
        val oversizedBytes = ByteArray(1024) { 0x41 }
        val oversizedHash = sha256Hex(oversizedBytes)
        server.enqueue(MockResponse().setResponseCode(200).setBody("$oversizedHash  dhextras.apk\n"))
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(oversizedBytes)))
        assertEquals(AppResult.Failure(AppError.Unexpected), repo.downloadAndVerifyApk(update) {})
        assertEquals(0, tempDir.listFiles()?.size ?: 0)
    }

    @Test
    fun repositoryBlocksDisallowedRedirectHopBeforeConnectingAndRejectsDisallowedAssets() = runTest {
        val allowedPath = server.url("/allowed/latest").toString()
        val blockedTarget = server.url("/blocked/evil").toString()

        // Redirect from allowed path -> disallowed path must be blocked BEFORE hitting /blocked/evil
        server.enqueue(MockResponse().setResponseCode(302).addHeader("Location", blockedTarget))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"should":"never_be_reached"}"""))

        val repo = GitHubAppUpdateRepository(
            updatesDir = tempDir,
            releaseApiUrl = allowedPath,
            urlValidator = { url -> !url.contains("/blocked/") },
        )
        val result = repo.checkLatestRelease()
        assertEquals(AppResult.Failure(AppError.Unexpected), result)
        // Server must have received ONLY the first request (302), NEVER the redirected /blocked/evil request
        assertEquals(1, server.requestCount)

        // Disallowed asset URL in release JSON is also rejected
        val badAssetServer = MockWebServer()
        badAssetServer.start()
        try {
            badAssetServer.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """
                    {
                      "tag_name": "build-7",
                      "name": "v1.0.7",
                      "assets": [
                        {"name": "dhextras.apk", "browser_download_url": "http://evil.example/a.apk", "size": 100},
                        {"name": "dhextras.apk.sha256", "browser_download_url": "https://github.com/a.sha256", "size": 64}
                      ]
                    }
                    """.trimIndent(),
                ),
            )
            val assetRepo = GitHubAppUpdateRepository(
                updatesDir = tempDir,
                releaseApiUrl = badAssetServer.url("/latest").toString(),
                urlValidator = { url -> url.contains(badAssetServer.hostName) || AppUpdatePolicy.isAllowedUpdateUrl(url) },
            )
            assertEquals(AppResult.Failure(AppError.Unexpected), assetRepo.checkLatestRelease())
        } finally {
            badAssetServer.shutdown()
        }
    }

    @Test
    fun repositoryHandles404AndDraftReleasesAsNoUpdateAndEnforcesDefaultAllowlist() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"tag_name":"build-9","name":"v1.0.9","draft":true,"prerelease":false,"assets":[]}""",
            ),
        )
        val repo = GitHubAppUpdateRepository(
            updatesDir = tempDir,
            releaseApiUrl = server.url("/latest").toString(),
            urlValidator = { true },
        )
        assertEquals(AppResult.Success(null), repo.checkLatestRelease())
        assertEquals(AppResult.Success(null), repo.checkLatestRelease())

        // Default production validator rejects cleartext/non-GitHub URL immediately
        val strictRepo = GitHubAppUpdateRepository(
            updatesDir = tempDir,
            releaseApiUrl = "http://evil.example/latest",
        )
        assertEquals(AppResult.Failure(AppError.Unexpected), strictRepo.checkLatestRelease())
    }

    @Test
    fun controllerCoversReconnectRecoveryForegroundResumeCleanupSafetyCancelAndRetry() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeRepo = FakeAppUpdateRepository(tempDir)
        var fakeNow = 1_700_000_000_000L

        val controller = AppUpdateController(
            repository = fakeRepo,
            currentVersionCode = 1,
            nowMillisProvider = { fakeNow },
            scope = TestScope(dispatcher),
        )

        // 1. Offline cold start fails -> does NOT stamp 5-minute cooldown -> immediate reconnect succeeds!
        fakeRepo.nextCheckFailure = AppError.NoInternet
        controller.checkAutomatically()
        runCurrent()
        assertEquals(AppUpdateDialogState.Hidden, controller.uiState.value.dialogState)

        fakeRepo.nextCheckFailure = null
        fakeRepo.latestRelease = AvailableAppUpdate(1, "1.0.1", "https://github.com/a.apk", "https://github.com/a.sha256", 100L)
        fakeNow += 2_000L // only 2 seconds later (well inside 5-min cooldown)
        controller.checkAutomatically()
        runCurrent()
        assertEquals(2, fakeRepo.checkCalls)
        assertEquals(AppUpdateDialogState.Hidden, controller.uiState.value.dialogState)

        // 2. While app stays open in background, build-2 is published.
        // Returning on ON_RESUME after cooldown detects build-2 WITHOUT closing the app!
        fakeRepo.latestRelease = AvailableAppUpdate(2, "1.0.2", "https://github.com/a2.apk", "https://github.com/a2.sha256", 100L)
        fakeNow += AppUpdatePolicy.AUTO_CHECK_COOLDOWN_MILLIS + 1000L
        controller.checkAutomatically()
        runCurrent()
        assertTrue(controller.uiState.value.dialogState is AppUpdateDialogState.Available)

        // 3. Cancel in-flight download returns cleanly to Available
        val downloadGate = CompletableDeferred<Unit>()
        fakeRepo.downloadGate = downloadGate
        controller.startDownload(canInstallPackages = true)
        runCurrent()
        assertTrue(controller.uiState.value.dialogState is AppUpdateDialogState.Downloading)
        controller.cancelDownload()
        runCurrent()
        assertTrue(controller.uiState.value.dialogState is AppUpdateDialogState.Available)
        fakeRepo.downloadGate = null

        // 4. Download failure -> Failed state -> retry succeeds into NeedsInstallPermission
        fakeRepo.nextDownloadFailure = AppError.NoInternet
        controller.startDownload(canInstallPackages = false)
        runCurrent()
        assertEquals(
            AppUpdateDialogState.Failed(fakeRepo.latestRelease!!, AppError.NoInternet),
            controller.uiState.value.dialogState,
        )

        fakeRepo.nextDownloadFailure = null
        controller.startDownload(canInstallPackages = false)
        runCurrent()
        assertTrue(controller.uiState.value.dialogState is AppUpdateDialogState.NeedsInstallPermission)

        // 5. Activity recreation calling cleanupStaleApksAsync() while NeedsInstallPermission or ReadyToInstall
        // MUST NOT delete the downloaded APK!
        val cleanupsBefore = fakeRepo.cleanupCalls
        controller.cleanupStaleApksAsync()
        runCurrent()
        assertEquals(cleanupsBefore, fakeRepo.cleanupCalls)

        controller.onPermissionScreenReturned(canInstallPackages = true)
        assertTrue(controller.uiState.value.dialogState is AppUpdateDialogState.ReadyToInstall)
        controller.cleanupStaleApksAsync()
        runCurrent()
        assertEquals(cleanupsBefore, fakeRepo.cleanupCalls)

        controller.onInstallerLaunched(launched = true)
        assertEquals(AppUpdateDialogState.Hidden, controller.uiState.value.dialogState)

        // Now that dialog is Hidden, cleanup runs safely
        controller.cleanupStaleApksAsync()
        runCurrent()
        assertEquals(cleanupsBefore + 1, fakeRepo.cleanupCalls)

        // 6. Manual check when already up-to-date reports UP_TO_DATE
        fakeRepo.latestRelease = AvailableAppUpdate(1, "1.0.1", "https://github.com/a.apk", "https://github.com/a.sha256", 100L)
        controller.checkManually()
        runCurrent()
        assertEquals(ManualCheckFeedback.UP_TO_DATE, controller.uiState.value.manualFeedback)
        controller.consumeManualFeedback()
        assertNull(controller.uiState.value.manualFeedback)
    }

    private class FakeAppUpdateRepository(private val dir: File) : AppUpdateRepository {
        var latestRelease: AvailableAppUpdate? = null
        var nextCheckFailure: AppError? = null
        var nextDownloadFailure: AppError? = null
        var downloadGate: CompletableDeferred<Unit>? = null
        var checkCalls: Int = 0
        var cleanupCalls: Int = 0

        override suspend fun checkLatestRelease(): AppResult<AvailableAppUpdate?> {
            checkCalls++
            nextCheckFailure?.let { return AppResult.Failure(it) }
            return AppResult.Success(latestRelease)
        }

        override suspend fun downloadAndVerifyApk(
            update: AvailableAppUpdate,
            onProgress: (Int) -> Unit,
        ): AppResult<File> {
            downloadGate?.await()
            nextDownloadFailure?.let { return AppResult.Failure(it) }
            onProgress(50)
            onProgress(100)
            val file = File(dir, "fake.apk").apply { writeText("apk") }
            return AppResult.Success(file)
        }

        override suspend fun cleanupStaleApks() {
            cleanupCalls++
        }
    }
}
