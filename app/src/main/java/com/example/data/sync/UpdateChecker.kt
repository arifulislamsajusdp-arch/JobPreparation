package com.example.data.sync

import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

sealed interface AppUpdateUiState {
    data object Hidden : AppUpdateUiState

    data class Checking(val isManual: Boolean) : AppUpdateUiState

    data class UpToDate(
        val installedVersionName: String,
        val installedVersionCode: Int
    ) : AppUpdateUiState

    data class UpdateAvailable(
        val release: ValidatedReleaseUpdate
    ) : AppUpdateUiState

    data class Downloading(
        val release: ValidatedReleaseUpdate,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val percent: Int
    ) : AppUpdateUiState

    data class Verifying(
        val release: ValidatedReleaseUpdate
    ) : AppUpdateUiState

    data class PermissionRequired(
        val release: ValidatedReleaseUpdate,
        val apkFile: File
    ) : AppUpdateUiState

    data class ReadyToInstall(
        val release: ValidatedReleaseUpdate,
        val apkFile: File
    ) : AppUpdateUiState

    data class Error(
        val message: String,
        val release: ValidatedReleaseUpdate? = null,
        val isManual: Boolean = false,
        val canRetryDownload: Boolean = false
    ) : AppUpdateUiState
}

/**
 * Coordinates once-per-launch startup update checks, manual checks from Settings,
 * session-level dismissal, verified APK downloads, and install handoff state.
 */
class UpdateChecker(
    private val releaseService: GitHubReleaseService,
    private val apkDownloader: ApkDownloader?,
    private val canRequestPackageInstalls: () -> Boolean,
    private val expectedApplicationId: String = BuildConfig.APPLICATION_ID,
    private val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    private val currentVersionName: String = BuildConfig.VERSION_NAME,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    private val _state = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Hidden)
    val state: StateFlow<AppUpdateUiState> = _state.asStateFlow()

    private val _latestAvailableRelease = MutableStateFlow<ValidatedReleaseUpdate?>(null)
    val latestAvailableRelease: StateFlow<ValidatedReleaseUpdate?> = _latestAvailableRelease.asStateFlow()

    private val hasStartedStartupCheck = AtomicBoolean(false)
    @Volatile
    private var lastStartupCheckFailed = false
    @Volatile
    private var lastCheckCompletedAtMs = 0L
    private var dismissedVersionCodeInSession: Int? = null
    private var checkJob: Job? = null
    private var downloadJob: Job? = null

    fun checkOnAppStart(scope: CoroutineScope, repoSlug: String): Job? {
        if (!hasStartedStartupCheck.compareAndSet(false, true)) {
            return checkJob
        }
        val effectiveSlug = repoSlug.trim().ifBlank { GitHubRepositoryConfig.defaultRepoSlug() }
        checkJob = scope.launch {
            runCheck(repoSlug = effectiveSlug, isManual = false)
        }
        return checkJob
    }

    /**
     * Retries an automatic release check on foreground resume only if the initial startup check
     * failed (for example when the device was offline on launch) and no active download is running.
     */
    fun recheckIfPreviouslyFailed(scope: CoroutineScope, repoSlug: String): Job? {
        if (!lastStartupCheckFailed) return null
        val current = _state.value
        if (current is AppUpdateUiState.Downloading || current is AppUpdateUiState.Verifying) {
            return downloadJob
        }
        if (checkJob?.isActive == true) {
            return checkJob
        }
        val effectiveSlug = repoSlug.trim().ifBlank { GitHubRepositoryConfig.defaultRepoSlug() }
        val job = scope.launch {
            runCheck(repoSlug = effectiveSlug, isManual = false)
        }
        checkJob = job
        return job
    }

    /**
     * Checks for new APK releases on foreground resume if either the startup check failed
     * or enough time has elapsed since the previous check, while respecting session dismissals.
     */
    fun recheckOnResumeIfStale(
        scope: CoroutineScope,
        repoSlug: String,
        minIntervalMs: Long = DEFAULT_RESUME_RECHECK_INTERVAL_MS
    ): Job? {
        if (!hasStartedStartupCheck.get()) return null
        val current = _state.value
        if (current is AppUpdateUiState.Downloading || current is AppUpdateUiState.Verifying) {
            return downloadJob
        }
        if (checkJob?.isActive == true) {
            return checkJob
        }
        val isStale = lastCheckCompletedAtMs > 0L && (clockMillis() - lastCheckCompletedAtMs) >= minIntervalMs
        if (!lastStartupCheckFailed && !isStale) {
            return null
        }
        val effectiveSlug = repoSlug.trim().ifBlank { GitHubRepositoryConfig.defaultRepoSlug() }
        val job = scope.launch {
            runCheck(repoSlug = effectiveSlug, isManual = false)
        }
        checkJob = job
        return job
    }

    fun checkManually(scope: CoroutineScope, repoSlug: String): Job {
        val current = _state.value
        if (current is AppUpdateUiState.Downloading || current is AppUpdateUiState.Verifying) {
            return downloadJob ?: scope.launch {}
        }
        dismissedVersionCodeInSession = null
        checkJob?.cancel()
        val effectiveSlug = repoSlug.trim().ifBlank { GitHubRepositoryConfig.defaultRepoSlug() }
        val job = scope.launch {
            runCheck(repoSlug = effectiveSlug, isManual = true)
        }
        checkJob = job
        return job
    }

    private suspend fun runCheck(repoSlug: String, isManual: Boolean) {
        val configResult = GitHubRepositoryConfig.fromSlug(
            slugInput = repoSlug,
            expectedApplicationId = expectedApplicationId,
            currentVersionCode = currentVersionCode,
            currentVersionName = currentVersionName
        )
        val config = configResult.getOrElse { err ->
            if (isManual) {
                _state.value = AppUpdateUiState.Error(
                    message = err.localizedMessage ?: "Invalid GitHub repository configuration.",
                    isManual = true
                )
            }
            return
        }

        if (isManual) {
            _state.value = AppUpdateUiState.Checking(isManual = true)
        }

        when (val result = releaseService.fetchLatestUpdate(config)) {
            is ReleaseEvaluationResult.UpdateAvailable -> {
                lastStartupCheckFailed = false
                lastCheckCompletedAtMs = clockMillis()
                _latestAvailableRelease.value = result.release
                val shouldSuppressOptional = !isManual &&
                    dismissedVersionCodeInSession == result.release.versionCode
                if (!shouldSuppressOptional) {
                    _state.value = AppUpdateUiState.UpdateAvailable(result.release)
                }
            }

            is ReleaseEvaluationResult.UpToDate,
            is ReleaseEvaluationResult.NoPublishedRelease -> {
                lastStartupCheckFailed = false
                lastCheckCompletedAtMs = clockMillis()
                _latestAvailableRelease.value = null
                if (isManual) {
                    _state.value = AppUpdateUiState.UpToDate(
                        installedVersionName = currentVersionName,
                        installedVersionCode = currentVersionCode
                    )
                }
            }

            is ReleaseEvaluationResult.MissingApkAsset -> {
                lastStartupCheckFailed = false
                lastCheckCompletedAtMs = clockMillis()
                _latestAvailableRelease.value = null
                if (isManual) {
                    _state.value = AppUpdateUiState.Error(
                        message = "Release is missing the expected APK file (${result.expectedAssetName}).",
                        isManual = true
                    )
                }
            }

            is ReleaseEvaluationResult.InvalidMetadata -> {
                lastStartupCheckFailed = false
                lastCheckCompletedAtMs = clockMillis()
                _latestAvailableRelease.value = null
                if (isManual) {
                    _state.value = AppUpdateUiState.Error(
                        message = "Release metadata is invalid or incomplete: ${result.reason}",
                        isManual = true
                    )
                }
            }

            is ReleaseEvaluationResult.Failure -> {
                lastStartupCheckFailed = true
                lastCheckCompletedAtMs = clockMillis()
                if (isManual) {
                    _state.value = AppUpdateUiState.Error(
                        message = formatCheckFailure(result.error),
                        isManual = true
                    )
                }
            }
        }
    }

    fun startDownloadAndVerify(scope: CoroutineScope, release: ValidatedReleaseUpdate): Job? {
        val downloader = apkDownloader
        if (downloader == null) {
            _state.value = AppUpdateUiState.Error(
                message = "APK downloader is not configured.",
                release = release,
                isManual = true,
                canRetryDownload = false
            )
            return null
        }
        downloadJob?.cancel()
        val job = scope.launch {
            _state.value = AppUpdateUiState.Downloading(
                release = release,
                downloadedBytes = 0L,
                totalBytes = release.expectedSizeBytes,
                percent = 0
            )
            try {
                val result = downloader.downloadAndVerify(
                    release = release,
                    onProgress = { progress ->
                        _state.value = AppUpdateUiState.Downloading(
                            release = release,
                            downloadedBytes = progress.downloadedBytes,
                            totalBytes = progress.totalBytes,
                            percent = progress.percent
                        )
                    },
                    onVerifying = {
                        _state.value = AppUpdateUiState.Verifying(release)
                    }
                )
                when (result) {
                    is ApkDownloadResult.Verified -> {
                        _latestAvailableRelease.value = null
                        if (canRequestPackageInstalls()) {
                            _state.value = AppUpdateUiState.ReadyToInstall(release, result.apkFile)
                        } else {
                            _state.value = AppUpdateUiState.PermissionRequired(release, result.apkFile)
                        }
                    }

                    is ApkDownloadResult.Failed -> {
                        _state.value = AppUpdateUiState.Error(
                            message = formatDownloadFailure(result.error),
                            release = release,
                            isManual = true,
                            canRetryDownload = result.error !is ApkDownloadFailure.InvalidInput
                        )
                    }
                }
            } catch (e: CancellationException) {
                downloader.cleanupObsoleteFiles(keepFileName = null)
                throw e
            }
        }
        downloadJob = job
        return job
    }

    fun cancelDownload() {
        val release = when (val current = _state.value) {
            is AppUpdateUiState.Downloading -> current.release
            is AppUpdateUiState.Verifying -> current.release
            else -> null
        }
        downloadJob?.cancel()
        downloadJob = null
        apkDownloader?.cleanupObsoleteFiles(keepFileName = null)
        _state.value = if (release != null) {
            AppUpdateUiState.UpdateAvailable(release)
        } else {
            AppUpdateUiState.Hidden
        }
    }

    fun onPermissionResultRecheck() {
        val current = _state.value
        if (current is AppUpdateUiState.PermissionRequired && canRequestPackageInstalls()) {
            _state.value = AppUpdateUiState.ReadyToInstall(current.release, current.apkFile)
        }
    }

    fun onInstallerLaunchedResult(cancelledOrFailedMessage: String?) {
        val current = _state.value
        val release = when (current) {
            is AppUpdateUiState.ReadyToInstall -> current.release
            is AppUpdateUiState.PermissionRequired -> current.release
            else -> null
        }
        if (cancelledOrFailedMessage != null && release != null) {
            _state.value = AppUpdateUiState.Error(
                message = cancelledOrFailedMessage,
                release = release,
                isManual = true,
                canRetryDownload = true
            )
        }
    }

    fun dismissForSession() {
        when (val current = _state.value) {
            is AppUpdateUiState.UpdateAvailable -> {
                dismissedVersionCodeInSession = current.release.versionCode
            }
            is AppUpdateUiState.ReadyToInstall -> {
                dismissedVersionCodeInSession = current.release.versionCode
            }
            is AppUpdateUiState.PermissionRequired -> {
                dismissedVersionCodeInSession = current.release.versionCode
            }
            is AppUpdateUiState.Error -> {
                current.release?.let { dismissedVersionCodeInSession = it.versionCode }
            }
            is AppUpdateUiState.Downloading,
            is AppUpdateUiState.Verifying -> {
                cancelDownload()
                return
            }
            else -> Unit
        }
        _state.value = AppUpdateUiState.Hidden
    }

    fun resetStatusBanner() {
        val current = _state.value
        if (current is AppUpdateUiState.UpToDate || (current is AppUpdateUiState.Error && current.release == null)) {
            _state.value = AppUpdateUiState.Hidden
        }
    }

    private fun formatCheckFailure(failure: UpdateCheckFailure): String = when (failure) {
        UpdateCheckFailure.NetworkOffline ->
            "Unable to reach GitHub. Please check your internet connection."
        UpdateCheckFailure.Timeout ->
            "GitHub update check timed out. Please try again."
        is UpdateCheckFailure.RateLimited ->
            failure.retryAfterSeconds?.let {
                "GitHub API rate limit reached. Try again in ${it}s."
            } ?: "GitHub API rate limit reached. Please try again later."
        is UpdateCheckFailure.HttpError ->
            "GitHub returned HTTP ${failure.code} while checking for updates."
        is UpdateCheckFailure.Unexpected ->
            failure.message
    }

    private fun formatDownloadFailure(failure: ApkDownloadFailure): String = when (failure) {
        ApkDownloadFailure.NetworkOffline ->
            "Download interrupted. Please check your internet connection and retry."
        ApkDownloadFailure.Timeout ->
            "Download timed out. Please retry."
        is ApkDownloadFailure.HttpError ->
            "Failed to download APK (HTTP ${failure.code})."
        is ApkDownloadFailure.InsufficientStorage ->
            "Not enough free storage to download the update APK."
        is ApkDownloadFailure.IncompleteDownload ->
            "Downloaded APK was incomplete (${failure.downloadedBytes} bytes). Please retry."
        is ApkDownloadFailure.ChecksumMismatch ->
            "Security verification failed: downloaded APK SHA-256 did not match release metadata."
        is ApkDownloadFailure.InvalidInput ->
            failure.reason
        ApkDownloadFailure.Cancelled ->
            "Download cancelled."
        is ApkDownloadFailure.Unexpected ->
            failure.message
    }

    companion object {
        const val DEFAULT_RESUME_RECHECK_INTERVAL_MS = 60 * 1000L
    }
}
