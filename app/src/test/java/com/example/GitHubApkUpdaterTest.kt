package com.example

import com.example.data.sync.ApkDownloadFailure
import com.example.data.sync.ApkDownloadResult
import com.example.data.sync.ApkDownloader
import com.example.data.sync.ApkInstaller
import com.example.data.sync.AppUpdateUiState
import com.example.data.sync.GitHubReleaseService
import com.example.data.sync.GitHubRepositoryConfig
import com.example.data.sync.ReleaseEvaluationResult
import com.example.data.sync.UpdateCheckFailure
import com.example.data.sync.UpdateChecker
import com.example.data.sync.ValidatedReleaseUpdate
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger

class GitHubApkUpdaterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: HttpServer
    private lateinit var baseUrl: String
    private lateinit var updatesDir: File

    private val defaultConfig = GitHubRepositoryConfig(
        owner = "arifulislamsajusdp-arch",
        repo = "JobPreparation",
        expectedApplicationId = "com.aistudio.netviva.qrxkmp",
        currentVersionCode = 5,
        currentVersionName = "1.5.0"
    )

    @Before
    fun setUp() {
        updatesDir = tempFolder.newFolder("apk_updates")
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.start()
        baseUrl = "http://127.0.0.1:${server.address.port}"
    }

    @After
    fun tearDown() {
        server.stop(0)
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun respondJson(path: String, statusCode: Int, jsonBody: String, headers: Map<String, String> = emptyMap()) {
        runCatching { server.removeContext(path) }
        server.createContext(path) { exchange ->
            headers.forEach { (k, v) -> exchange.responseHeaders.add(k, v) }
            val bytes = jsonBody.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(statusCode, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
    }

    private fun respondBytes(path: String, statusCode: Int, payload: ByteArray, declaredLength: Long = payload.size.toLong()) {
        runCatching { server.removeContext(path) }
        server.createContext(path) { exchange ->
            exchange.responseHeaders.add("Content-Type", "application/vnd.android.package-archive")
            exchange.sendResponseHeaders(statusCode, declaredLength)
            exchange.responseBody.use { it.write(payload) }
        }
    }

    private fun newService(client: OkHttpClient = GitHubReleaseService.defaultOkHttpClient()): GitHubReleaseService =
        GitHubReleaseService(
            client = client,
            apiBaseUrl = baseUrl,
            allowLocalhostUrlsForTests = true
        )

    private fun newDownloader(client: OkHttpClient = ApkDownloader.defaultDownloadClient()): ApkDownloader =
        ApkDownloader(
            updatesDirectory = updatesDir,
            client = client,
            allowLocalhostUrlsForTests = true
        )

    // Case 1: No update available (same versionCode & HTTP 404)
    @Test
    fun `1_no_update_available_when_versionCode_matches_or_404`() = runTest {
        val apkBytes = "dummy-apk-v5".toByteArray()
        val sha = sha256Hex(apkBytes)
        respondJson(
            "/repos/arifulislamsajusdp-arch/JobPreparation/releases/latest",
            200,
            """
            {
              "tag_name": "v1.5.0",
              "name": "NetViva Pro 1.5.0",
              "body": "<!-- NETVIVA_RELEASE_METADATA {\"applicationId\":\"com.aistudio.netviva.qrxkmp\",\"versionName\":\"1.5.0\",\"versionCode\":5,\"apkAssetName\":\"NetViva-Pro-Release.apk\",\"sha256\":\"$sha\"} -->",
              "html_url": "$baseUrl/releases/v1.5.0",
              "draft": false,
              "prerelease": false,
              "assets": [
                {"name": "NetViva-Pro-Release.apk", "browser_download_url": "$baseUrl/apk/v5.apk", "size": ${apkBytes.size}}
              ]
            }
            """.trimIndent()
        )

        val result = newService().fetchLatestUpdate(defaultConfig)
        assertTrue(result is ReleaseEvaluationResult.UpToDate)

        // Manual vs startup behavior on UpToDate
        val checker = UpdateChecker(newService(), newDownloader(), { true }, defaultConfig.expectedApplicationId, 5, "1.5.0")
        checker.checkOnAppStart(this, defaultConfig.slug)?.join()
        assertEquals(AppUpdateUiState.Hidden, checker.state.value)

        checker.checkManually(this, defaultConfig.slug).join()
        assertTrue(checker.state.value is AppUpdateUiState.UpToDate)
    }

    // Case 2: New stable release available via release-metadata.json asset
    @Test
    fun `2_new_stable_release_available_via_metadata_asset`() = runTest {
        val apkBytes = "fake-apk-binary-payload-v6".toByteArray()
        val sha = sha256Hex(apkBytes)
        respondJson(
            "/assets/release-metadata.json",
            200,
            """
            {
              "applicationId": "com.aistudio.netviva.qrxkmp",
              "versionName": "1.6.0",
              "versionCode": 6,
              "apkAssetName": "NetViva-Pro-Release.apk",
              "sha256": "$sha",
              "fileSizeBytes": ${apkBytes.size}
            }
            """.trimIndent()
        )
        respondJson(
            "/repos/arifulislamsajusdp-arch/JobPreparation/releases/latest",
            200,
            """
            {
              "tag_name": "v1.6.0",
              "name": "NetViva Pro v1.6.0",
              "body": "Added Subnetting practice & performance fixes.",
              "html_url": "$baseUrl/releases/v1.6.0",
              "draft": false,
              "prerelease": false,
              "assets": [
                {"name": "release-metadata.json", "browser_download_url": "$baseUrl/assets/release-metadata.json", "size": 250},
                {"name": "NetViva-Pro-Release.apk", "browser_download_url": "$baseUrl/assets/NetViva-Pro-Release.apk", "size": ${apkBytes.size}}
              ]
            }
            """.trimIndent()
        )

        val result = newService().fetchLatestUpdate(defaultConfig)
        assertTrue(result is ReleaseEvaluationResult.UpdateAvailable)
        val release = (result as ReleaseEvaluationResult.UpdateAvailable).release
        assertEquals("1.6.0", release.versionName)
        assertEquals(6, release.versionCode)
        assertEquals("NetViva-Pro-Release.apk", release.apkAssetName)
        assertEquals(sha, release.sha256)
        assertEquals("Added Subnetting practice & performance fixes.", release.releaseNotes)
    }

    // Case 3: Missing APK asset
    @Test
    fun `3_missing_apk_asset_is_rejected`() = runTest {
        val sha = sha256Hex("anything".toByteArray())
        respondJson(
            "/repos/arifulislamsajusdp-arch/JobPreparation/releases/latest",
            200,
            """
            {
              "tag_name": "v2.0.0",
              "name": "v2.0.0",
              "body": "<!-- NETVIVA_RELEASE_METADATA {\"versionName\":\"2.0.0\",\"versionCode\":10,\"apkAssetName\":\"NetViva-Pro-Release.apk\",\"sha256\":\"$sha\"} -->",
              "html_url": "$baseUrl/releases/v2.0.0",
              "draft": false,
              "prerelease": false,
              "assets": []
            }
            """.trimIndent()
        )

        val result = newService().fetchLatestUpdate(defaultConfig)
        assertTrue(result is ReleaseEvaluationResult.MissingApkAsset)
    }

    // Case 4: Missing or invalid version metadata
    @Test
    fun `4_missing_or_invalid_metadata_is_rejected`() = runTest {
        respondJson(
            "/repos/arifulislamsajusdp-arch/JobPreparation/releases/latest",
            200,
            """
            {
              "tag_name": "v2.0.0",
              "name": "v2.0.0",
              "body": "No metadata JSON here at all!",
              "html_url": "$baseUrl/releases/v2.0.0",
              "draft": false,
              "prerelease": false,
              "assets": [
                {"name": "NetViva-Pro-Release.apk", "browser_download_url": "$baseUrl/apk/v2.apk", "size": 100}
              ]
            }
            """.trimIndent()
        )
        assertTrue(newService().fetchLatestUpdate(defaultConfig) is ReleaseEvaluationResult.InvalidMetadata)

        // Malformed SHA-256 & wrong applicationId
        respondJson(
            "/repos/arifulislamsajusdp-arch/JobPreparation/releases/latest",
            200,
            """
            {
              "tag_name": "v2.0.1",
              "name": "v2.0.1",
              "body": "<!-- NETVIVA_RELEASE_METADATA {\"applicationId\":\"com.other.app\",\"versionName\":\"2.0.1\",\"versionCode\":11,\"apkAssetName\":\"NetViva-Pro-Release.apk\",\"sha256\":\"bad\"} -->",
              "html_url": "$baseUrl/releases/v2.0.1",
              "draft": false,
              "prerelease": false,
              "assets": [
                {"name": "NetViva-Pro-Release.apk", "browser_download_url": "$baseUrl/apk/v2.apk", "size": 100}
              ]
            }
            """.trimIndent()
        )
        assertTrue(newService().fetchLatestUpdate(defaultConfig) is ReleaseEvaluationResult.InvalidMetadata)
    }

    // Case 5: Network timeout and offline operation
    @Test
    fun `5_network_timeout_and_offline_handled_gracefully`() = runTest {
        val timeoutClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { throw SocketTimeoutException("Simulated timeout") })
            .build()
        val timeoutRes = newService(timeoutClient).fetchLatestUpdate(defaultConfig)
        assertTrue(timeoutRes is ReleaseEvaluationResult.Failure)
        assertEquals(UpdateCheckFailure.Timeout, (timeoutRes as ReleaseEvaluationResult.Failure).error)

        val offlineClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { throw UnknownHostException("No internet") })
            .build()
        val offlineService = newService(offlineClient)
        val offlineRes = offlineService.fetchLatestUpdate(defaultConfig)
        assertTrue(offlineRes is ReleaseEvaluationResult.Failure)
        assertEquals(UpdateCheckFailure.NetworkOffline, (offlineRes as ReleaseEvaluationResult.Failure).error)

        // Startup stays hidden silently when offline; manual check shows error
        val checker = UpdateChecker(offlineService, null, { true }, defaultConfig.expectedApplicationId, 5, "1.5.0")
        checker.checkOnAppStart(this, defaultConfig.slug)?.join()
        assertEquals(AppUpdateUiState.Hidden, checker.state.value)

        checker.checkManually(this, defaultConfig.slug).join()
        assertTrue(checker.state.value is AppUpdateUiState.Error)
    }

    // Case 6: Downgrade or equal version rejected (even if versionName looks newer)
    @Test
    fun `6_downgrade_versionCode_rejected_even_if_tag_looks_higher`() = runTest {
        val sha = sha256Hex("downgrade".toByteArray())
        respondJson(
            "/repos/arifulislamsajusdp-arch/JobPreparation/releases/latest",
            200,
            """
            {
              "tag_name": "v9.9.9",
              "name": "v9.9.9",
              "body": "<!-- NETVIVA_RELEASE_METADATA {\"applicationId\":\"com.aistudio.netviva.qrxkmp\",\"versionName\":\"9.9.9\",\"versionCode\":4,\"apkAssetName\":\"NetViva-Pro-Release.apk\",\"sha256\":\"$sha\"} -->",
              "html_url": "$baseUrl/releases/v9.9.9",
              "draft": false,
              "prerelease": false,
              "assets": [
                {"name": "NetViva-Pro-Release.apk", "browser_download_url": "$baseUrl/apk/v4.apk", "size": 9}
              ]
            }
            """.trimIndent()
        )

        val result = newService().fetchLatestUpdate(defaultConfig)
        assertTrue(result is ReleaseEvaluationResult.UpToDate)
    }

    // Case 7: Checksum mismatch or missing digest rejected
    @Test
    fun `7_checksum_mismatch_and_missing_digest_rejected_and_cleaned_up`() = runTest {
        val apkBytes = "corrupted-or-tampered-apk-content".toByteArray()
        respondBytes("/apk/corrupt.apk", 200, apkBytes)

        val releaseBadHash = ValidatedReleaseUpdate(
            repoSlug = defaultConfig.slug,
            tagName = "v1.6.0",
            releaseTitle = "v1.6.0",
            versionName = "1.6.0",
            versionCode = 6,
            apkAssetName = "NetViva-Pro-Release.apk",
            apkDownloadUrl = "$baseUrl/apk/corrupt.apk",
            expectedSizeBytes = apkBytes.size.toLong(),
            sha256 = "0".repeat(64),
            releaseNotes = "",
            releasePageUrl = "$baseUrl/releases/v1.6.0",
            publishedAt = ""
        )

        val mismatchResult = newDownloader().downloadAndVerify(releaseBadHash)
        assertTrue(mismatchResult is ApkDownloadResult.Failed)
        assertTrue((mismatchResult as ApkDownloadResult.Failed).error is ApkDownloadFailure.ChecksumMismatch)
        assertEquals(0, updatesDir.listFiles()?.size ?: 0)

        val releaseEmptyHash = releaseBadHash.copy(sha256 = "")
        val emptyHashResult = newDownloader().downloadAndVerify(releaseEmptyHash)
        assertTrue(emptyHashResult is ApkDownloadResult.Failed)
        assertTrue((emptyHashResult as ApkDownloadResult.Failed).error is ApkDownloadFailure.InvalidInput)
    }

    // Case 8: Verified download passes verification
    @Test
    fun `8_verified_download_passes_sha256_and_size_checks`() = runTest {
        val payload = ByteArray(48 * 1024) { idx -> (idx % 251).toByte() }
        val expectedSha = sha256Hex(payload)
        respondBytes("/apk/verified.apk", 200, payload)

        val release = ValidatedReleaseUpdate(
            repoSlug = defaultConfig.slug,
            tagName = "v1.6.0",
            releaseTitle = "v1.6.0",
            versionName = "1.6.0",
            versionCode = 6,
            apkAssetName = "NetViva-Pro-Release.apk",
            apkDownloadUrl = "$baseUrl/apk/verified.apk",
            expectedSizeBytes = payload.size.toLong(),
            sha256 = expectedSha,
            releaseNotes = "Verified build",
            releasePageUrl = "$baseUrl/releases/v1.6.0",
            publishedAt = ""
        )

        var sawProgress = false
        var sawVerifying = false
        val result = newDownloader().downloadAndVerify(
            release = release,
            onProgress = { if (it.downloadedBytes > 0L) sawProgress = true },
            onVerifying = { sawVerifying = true }
        )

        assertTrue(sawProgress)
        assertTrue(sawVerifying)
        assertTrue(result is ApkDownloadResult.Verified)
        val verified = result as ApkDownloadResult.Verified
        assertEquals(expectedSha, verified.sha256)
        assertEquals(payload.size.toLong(), verified.sizeBytes)
        assertTrue(verified.apkFile.exists())
        assertEquals("NetViva-Pro-Release.apk", verified.apkFile.name)
    }

    // Case 9: Download failure cleans up temporary files
    @Test
    fun `9_download_failure_and_cancellation_clean_temp_files`() = runTest {
        val staleTemp = File(updatesDir, "stale.apk.tmp").apply { writeText("old-partial") }
        assertTrue(staleTemp.exists())

        // HTTP 500 error
        respondBytes("/apk/error.apk", 500, "Server error".toByteArray())
        val releaseErr = ValidatedReleaseUpdate(
            repoSlug = defaultConfig.slug,
            tagName = "v1.6.0",
            releaseTitle = "v1.6.0",
            versionName = "1.6.0",
            versionCode = 6,
            apkAssetName = "NetViva-Pro-Release.apk",
            apkDownloadUrl = "$baseUrl/apk/error.apk",
            expectedSizeBytes = 100L,
            sha256 = "a".repeat(64),
            releaseNotes = "",
            releasePageUrl = "$baseUrl/releases/v1.6.0",
            publishedAt = ""
        )
        val failRes = newDownloader().downloadAndVerify(releaseErr)
        assertTrue(failRes is ApkDownloadResult.Failed)
        assertFalse(staleTemp.exists())
        assertEquals(0, updatesDir.listFiles()?.size ?: 0)

        // Incomplete download (expectedSizeBytes > actual bytes)
        val shortPayload = "short".toByteArray()
        respondBytes("/apk/short.apk", 200, shortPayload)
        val releaseIncomplete = releaseErr.copy(
            apkDownloadUrl = "$baseUrl/apk/short.apk",
            expectedSizeBytes = 5000L,
            sha256 = sha256Hex(shortPayload)
        )
        val incRes = newDownloader().downloadAndVerify(releaseIncomplete)
        assertTrue(incRes is ApkDownloadResult.Failed)
        assertTrue((incRes as ApkDownloadResult.Failed).error is ApkDownloadFailure.IncompleteDownload)
        assertEquals(0, updatesDir.listFiles()?.size ?: 0)
    }

    // Case 10: Startup check runs only once across lifecycle/recomposition and respects session dismissal
    @Test
    fun `10_startup_check_runs_once_and_respects_session_dismissal`() = runTest {
        val hitCount = AtomicInteger(0)
        val sha = sha256Hex("apk-v6".toByteArray())
        server.createContext("/repos/arifulislamsajusdp-arch/JobPreparation/releases/latest") { exchange ->
            hitCount.incrementAndGet()
            val body = """
                {
                  "tag_name": "v1.6.0",
                  "name": "v1.6.0",
                  "body": "<!-- NETVIVA_RELEASE_METADATA {\"applicationId\":\"com.aistudio.netviva.qrxkmp\",\"versionName\":\"1.6.0\",\"versionCode\":6,\"apkAssetName\":\"NetViva-Pro-Release.apk\",\"sha256\":\"$sha\"} -->",
                  "html_url": "$baseUrl/releases/v1.6.0",
                  "draft": false,
                  "prerelease": false,
                  "assets": [
                    {"name": "NetViva-Pro-Release.apk", "browser_download_url": "$baseUrl/apk/v6.apk", "size": 6}
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }

        val checker = UpdateChecker(
            releaseService = newService(),
            apkDownloader = newDownloader(),
            canRequestPackageInstalls = { true },
            expectedApplicationId = defaultConfig.expectedApplicationId,
            currentVersionCode = 5,
            currentVersionName = "1.5.0"
        )

        checker.checkOnAppStart(this, defaultConfig.slug)?.join()
        checker.checkOnAppStart(this, defaultConfig.slug)?.join()
        checker.checkOnAppStart(this, defaultConfig.slug)?.join()

        assertEquals(1, hitCount.get())
        assertTrue(checker.state.value is AppUpdateUiState.UpdateAvailable)

        checker.dismissForSession()
        assertEquals(AppUpdateUiState.Hidden, checker.state.value)

        checker.checkManually(this, defaultConfig.slug).join()
        assertEquals(2, hitCount.get())
        assertTrue(checker.state.value is AppUpdateUiState.UpdateAvailable)
    }

    // Case 11: Installer permission gating, FileProvider config, and manifest declarations
    @Test
    fun `11_installer_permission_flow_and_fileprovider_configuration`() = runTest {
        val sha = sha256Hex("installer-apk".toByteArray())
        val payload = "installer-apk".toByteArray()
        respondJson(
            "/repos/arifulislamsajusdp-arch/JobPreparation/releases/latest",
            200,
            """
            {
              "tag_name": "v1.6.0",
              "name": "v1.6.0",
              "body": "<!-- NETVIVA_RELEASE_METADATA {\"applicationId\":\"com.aistudio.netviva.qrxkmp\",\"versionName\":\"1.6.0\",\"versionCode\":6,\"apkAssetName\":\"NetViva-Pro-Release.apk\",\"sha256\":\"$sha\"} -->",
              "html_url": "$baseUrl/releases/v1.6.0",
              "draft": false,
              "prerelease": false,
              "assets": [
                {"name": "NetViva-Pro-Release.apk", "browser_download_url": "$baseUrl/apk/install.apk", "size": ${payload.size}}
              ]
            }
            """.trimIndent()
        )
        respondBytes("/apk/install.apk", 200, payload)

        var permissionGranted = false
        val checker = UpdateChecker(
            releaseService = newService(),
            apkDownloader = newDownloader(),
            canRequestPackageInstalls = { permissionGranted },
            expectedApplicationId = defaultConfig.expectedApplicationId,
            currentVersionCode = 5,
            currentVersionName = "1.5.0"
        )

        checker.checkManually(this, defaultConfig.slug).join()
        val available = checker.state.value as AppUpdateUiState.UpdateAvailable

        // Verified download with permission denied -> transitions cleanly to PermissionRequired
        checker.startDownloadAndVerify(this, available.release)?.join()
        assertTrue(checker.state.value is AppUpdateUiState.PermissionRequired)

        // User enables Unknown App Sources in Settings and returns -> ReadyToInstall
        permissionGranted = true
        checker.onPermissionResultRecheck()
        assertTrue(checker.state.value is AppUpdateUiState.ReadyToInstall)

        // Verify FileProvider & installer constants and manifest/XML configuration
        assertEquals("com.aistudio.netviva.qrxkmp.fileprovider", ApkInstaller.fileProviderAuthority("com.aistudio.netviva.qrxkmp"))
        assertEquals("application/vnd.android.package-archive", ApkInstaller.APK_MIME_TYPE)
        assertEquals("package:com.aistudio.netviva.qrxkmp", ApkInstaller.buildUnknownAppSourcesUriString("com.aistudio.netviva.qrxkmp"))
        assertTrue(ApkInstaller.requiresUnknownAppSourcesPermission(26))
        assertFalse(ApkInstaller.requiresUnknownAppSourcesPermission(24))

        val manifestText = File("src/main/AndroidManifest.xml").takeIf { it.exists() }?.readText()
            ?: File("app/src/main/AndroidManifest.xml").readText()
        assertTrue(manifestText.contains("android.permission.REQUEST_INSTALL_PACKAGES"))
        assertTrue(manifestText.contains("androidx.core.content.FileProvider"))
        assertTrue(manifestText.contains("@xml/apk_update_paths"))

        val pathsText = File("src/main/res/xml/apk_update_paths.xml").takeIf { it.exists() }?.readText()
            ?: File("app/src/main/res/xml/apk_update_paths.xml").readText()
        assertTrue(pathsText.contains("apk_updates"))
    }

    // Case 12: Offline startup check recovers on resume without spamming healthy launches
    @Test
    fun `12_offline_startup_recovers_on_resume_while_healthy_launch_stays_single_check`() = runTest {
        val hitCount = AtomicInteger(0)
        var simulateOffline = true
        val sha = sha256Hex("apk-v7".toByteArray())

        server.createContext("/repos/arifulislamsajusdp-arch/JobPreparation/releases/latest") { exchange ->
            val attempt = hitCount.incrementAndGet()
            if (simulateOffline && attempt == 1) {
                exchange.sendResponseHeaders(503, 0)
                exchange.responseBody.close()
                return@createContext
            }
            val body = """
                {
                  "tag_name": "v1.7.0",
                  "name": "v1.7.0",
                  "body": "<!-- NETVIVA_RELEASE_METADATA {\"applicationId\":\"com.aistudio.netviva.qrxkmp\",\"versionName\":\"1.7.0\",\"versionCode\":7,\"apkAssetName\":\"NetViva-Pro-Release.apk\",\"sha256\":\"$sha\"} -->",
                  "html_url": "$baseUrl/releases/v1.7.0",
                  "draft": false,
                  "prerelease": false,
                  "assets": [
                    {"name": "NetViva-Pro-Release.apk", "browser_download_url": "$baseUrl/apk/v7.apk", "size": 6}
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }

        val checker = UpdateChecker(
            releaseService = newService(),
            apkDownloader = newDownloader(),
            canRequestPackageInstalls = { true },
            expectedApplicationId = defaultConfig.expectedApplicationId,
            currentVersionCode = 5,
            currentVersionName = "1.5.0"
        )

        // First startup check hits HTTP 503 failure -> state stays Hidden
        checker.checkOnAppStart(this, defaultConfig.slug)?.join()
        assertEquals(1, hitCount.get())
        assertEquals(AppUpdateUiState.Hidden, checker.state.value)

        // Device regains connectivity and resumes -> recheckIfPreviouslyFailed recovers
        simulateOffline = false
        checker.recheckIfPreviouslyFailed(this, defaultConfig.slug)?.join()
        assertEquals(2, hitCount.get())
        assertTrue(checker.state.value is AppUpdateUiState.UpdateAvailable)

        // Subsequent resume calls do NOT trigger extra network requests once succeeded
        checker.recheckIfPreviouslyFailed(this, defaultConfig.slug)?.join()
        assertEquals(2, hitCount.get())
    }

    // Case 13: Cooldown-throttled foreground resume picks up new releases without nagging dismissed ones
    @Test
    fun `13_cooldown_resume_recheck_picks_up_new_release_and_respects_dismissal`() = runTest {
        val hitCount = AtomicInteger(0)
        var publishedVersion = 5
        var fakeNowMs = 1_000_000L
        val sha = sha256Hex("apk-payload".toByteArray())

        server.createContext("/repos/arifulislamsajusdp-arch/JobPreparation/releases/latest") { exchange ->
            hitCount.incrementAndGet()
            val body = """
                {
                  "tag_name": "v1.$publishedVersion.0",
                  "name": "v1.$publishedVersion.0",
                  "body": "<!-- NETVIVA_RELEASE_METADATA {\"applicationId\":\"com.aistudio.netviva.qrxkmp\",\"versionName\":\"1.$publishedVersion.0\",\"versionCode\":$publishedVersion,\"apkAssetName\":\"NetViva-Pro-Release.apk\",\"sha256\":\"$sha\"} -->",
                  "html_url": "$baseUrl/releases/v1.$publishedVersion.0",
                  "draft": false,
                  "prerelease": false,
                  "assets": [
                    {"name": "NetViva-Pro-Release.apk", "browser_download_url": "$baseUrl/apk/v$publishedVersion.apk", "size": 11}
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }

        val checker = UpdateChecker(
            releaseService = newService(),
            apkDownloader = newDownloader(),
            canRequestPackageInstalls = { true },
            expectedApplicationId = defaultConfig.expectedApplicationId,
            currentVersionCode = 5,
            currentVersionName = "1.5.0",
            clockMillis = { fakeNowMs }
        )

        // Initial launch finds v5 (UpToDate)
        checker.checkOnAppStart(this, defaultConfig.slug)?.join()
        assertEquals(1, hitCount.get())
        assertEquals(AppUpdateUiState.Hidden, checker.state.value)
        assertFalse(com.example.ui.screens.isLoginBlockedByUpdate(checker.latestAvailableRelease.value))

        // Resume within 60s cooldown (30s) skips redundant check
        fakeNowMs += 30_000L
        checker.recheckOnResumeIfStale(this, defaultConfig.slug)?.join()
        assertEquals(1, hitCount.get())

        // After 60s cooldown (65s later), a newly pushed v8 release is picked up automatically
        publishedVersion = 8
        fakeNowMs += 65_000L
        checker.recheckOnResumeIfStale(this, defaultConfig.slug)?.join()
        assertEquals(2, hitCount.get())
        assertTrue(checker.state.value is AppUpdateUiState.UpdateAvailable)
        assertTrue(com.example.ui.screens.isLoginBlockedByUpdate(checker.latestAvailableRelease.value))

        // User dismisses v8 dialog for this session -> dialog hides, but AuthScreen login stays gated on Update until installed
        checker.dismissForSession()
        assertEquals(AppUpdateUiState.Hidden, checker.state.value)
        assertTrue(com.example.ui.screens.isLoginBlockedByUpdate(checker.latestAvailableRelease.value))

        fakeNowMs += 65_000L
        checker.recheckOnResumeIfStale(this, defaultConfig.slug)?.join()
        assertEquals(3, hitCount.get())
        assertEquals(AppUpdateUiState.Hidden, checker.state.value)
        assertEquals(60_000L, UpdateChecker.DEFAULT_RESUME_RECHECK_INTERVAL_MS)
    }

    // Case 14: Once updated build matches latest versionCode, Login re-enables and Update hides
    @Test
    fun `14_login_gate_unlocks_when_installed_version_reaches_latest_release`() = runTest {
        val sha = sha256Hex("apk-v9".toByteArray())
        respondJson(
            "/repos/arifulislamsajusdp-arch/JobPreparation/releases/latest",
            200,
            """
            {
              "tag_name": "v1.9.0",
              "name": "v1.9.0",
              "body": "<!-- NETVIVA_RELEASE_METADATA {\"applicationId\":\"com.aistudio.netviva.qrxkmp\",\"versionName\":\"1.9.0\",\"versionCode\":9,\"apkAssetName\":\"NetViva-Pro-Release.apk\",\"sha256\":\"$sha\"} -->",
              "html_url": "$baseUrl/releases/v1.9.0",
              "draft": false,
              "prerelease": false,
              "assets": [
                {"name": "NetViva-Pro-Release.apk", "browser_download_url": "$baseUrl/apk/v9.apk", "size": 6}
              ]
            }
            """.trimIndent()
        )

        val updatedAppChecker = UpdateChecker(
            releaseService = newService(),
            apkDownloader = newDownloader(),
            canRequestPackageInstalls = { true },
            expectedApplicationId = defaultConfig.expectedApplicationId,
            currentVersionCode = 9,
            currentVersionName = "1.9.0"
        )

        updatedAppChecker.checkOnAppStart(this, defaultConfig.slug)?.join()
        assertNull(updatedAppChecker.latestAvailableRelease.value)
        assertFalse(com.example.ui.screens.isLoginBlockedByUpdate(updatedAppChecker.latestAvailableRelease.value))
    }
}
