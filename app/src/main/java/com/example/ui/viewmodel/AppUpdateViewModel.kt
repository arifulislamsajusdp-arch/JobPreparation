package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ThemePreferences
import com.example.data.sync.ApkDownloader
import com.example.data.sync.ApkInstaller
import com.example.data.sync.AppUpdateUiState
import com.example.data.sync.GitHubReleaseService
import com.example.data.sync.GitHubRepositoryConfig
import com.example.data.sync.UpdateChecker
import com.example.data.sync.ValidatedReleaseUpdate
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Activity-scoped ViewModel hosting UpdateChecker so startup release checks happen strictly once per app launch,
 * off the main thread, and survive configuration changes or auth-shell transitions.
 */
class AppUpdateViewModel(application: Application) : AndroidViewModel(application) {

    private val themePrefs = ThemePreferences(application)
    private val releaseService = GitHubReleaseService()
    private val apkDownloader = ApkDownloader(application)

    val updateChecker = UpdateChecker(
        releaseService = releaseService,
        apkDownloader = apkDownloader,
        canRequestPackageInstalls = { ApkInstaller.canRequestPackageInstalls(getApplication()) }
    )

    val updateState: StateFlow<AppUpdateUiState> = updateChecker.state
    val latestAvailableRelease: StateFlow<ValidatedReleaseUpdate?> = updateChecker.latestAvailableRelease

    fun triggerStartupCheckOnce() {
        viewModelScope.launch {
            val savedRepo = themePrefs.githubRepoFlow.first().trim()
            val effectiveRepo = savedRepo.ifBlank { GitHubRepositoryConfig.defaultRepoSlug() }
            updateChecker.checkOnAppStart(viewModelScope, effectiveRepo)
        }
    }

    fun recheckOnResumeIfNeeded() {
        viewModelScope.launch {
            val savedRepo = themePrefs.githubRepoFlow.first().trim()
            val effectiveRepo = savedRepo.ifBlank { GitHubRepositoryConfig.defaultRepoSlug() }
            updateChecker.recheckIfPreviouslyFailed(viewModelScope, effectiveRepo)
        }
    }

    fun checkManually(repoInput: String = "") {
        viewModelScope.launch {
            val savedRepo = themePrefs.githubRepoFlow.first().trim()
            val effectiveRepo = repoInput.trim().ifBlank { savedRepo }
                .ifBlank { GitHubRepositoryConfig.defaultRepoSlug() }
            val validSlug = GitHubRepositoryConfig.normalizeSlug(effectiveRepo).getOrNull()
            if (validSlug != null) {
                themePrefs.setGithubRepo(validSlug)
            }
            updateChecker.checkManually(viewModelScope, effectiveRepo)
        }
    }

    fun startDownload(release: ValidatedReleaseUpdate) {
        updateChecker.startDownloadAndVerify(viewModelScope, release)
    }

    fun cancelDownload() {
        updateChecker.cancelDownload()
    }

    fun dismissForSession() {
        updateChecker.dismissForSession()
    }

    fun resetStatusBanner() {
        updateChecker.resetStatusBanner()
    }

    fun onPermissionSettingsReturned() {
        updateChecker.onPermissionResultRecheck()
    }

    fun onInstallerResult(cancelledOrError: String?) {
        updateChecker.onInstallerLaunchedResult(cancelledOrError)
    }
}
