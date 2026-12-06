package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "netviva_settings")

class ThemePreferences(context: Context) {
    private val appContext = context.applicationContext

    val themeModeFlow: Flow<ThemeMode> = appContext.dataStore.data.map { prefs ->
        ThemeMode.fromString(prefs[KEY_THEME_MODE])
    }

    val appLanguageFlow: Flow<AppLanguage> = appContext.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[KEY_APP_LANGUAGE])
    }

    val githubUrlFlow: Flow<String> = appContext.dataStore.data.map { prefs ->
        prefs[KEY_GITHUB_URL] ?: ""
    }

    val githubRepoFlow: Flow<String> = appContext.dataStore.data.map { prefs ->
        (prefs[KEY_GITHUB_REPO] ?: "").ifBlank { BuildConfig.DEFAULT_GITHUB_REPO }
    }

    val dismissedReleaseTagFlow: Flow<String> = appContext.dataStore.data.map { prefs ->
        prefs[KEY_DISMISSED_RELEASE_TAG] ?: ""
    }

    val syncedVersionFlow: Flow<Int> = appContext.dataStore.data.map { prefs ->
        prefs[KEY_SYNCED_VERSION] ?: 1
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        appContext.dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        appContext.dataStore.edit { prefs ->
            prefs[KEY_APP_LANGUAGE] = language.code
        }
    }

    suspend fun setGithubConfig(url: String, version: Int) {
        appContext.dataStore.edit { prefs ->
            prefs[KEY_GITHUB_URL] = url
            prefs[KEY_SYNCED_VERSION] = version
        }
    }

    suspend fun setGithubRepo(repoSlug: String) {
        appContext.dataStore.edit { prefs ->
            prefs[KEY_GITHUB_REPO] = repoSlug
        }
    }

    suspend fun setDismissedReleaseTag(tag: String) {
        appContext.dataStore.edit { prefs ->
            prefs[KEY_DISMISSED_RELEASE_TAG] = tag
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_GITHUB_URL = stringPreferencesKey("github_sync_url")
        val KEY_GITHUB_REPO = stringPreferencesKey("github_repo_slug")
        val KEY_DISMISSED_RELEASE_TAG = stringPreferencesKey("dismissed_release_tag")
        val KEY_SYNCED_VERSION = intPreferencesKey("synced_version")
    }
}
