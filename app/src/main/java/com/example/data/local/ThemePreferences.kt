package com.example.data.local

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.data.sync.GitHubRepositoryConfig
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(
    name = "netviva_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

data class PersistedAuthSession(
    val isLoggedIn: Boolean = false,
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = ""
)

class ThemePreferences(context: Context) {
    private val appContext = context.applicationContext

    val themeModeFlow: Flow<ThemeMode> = appContext.dataStore.data.map { prefs ->
        ThemeMode.fromString(prefs[KEY_THEME_MODE])
    }

    val appLanguageFlow: Flow<AppLanguage> = appContext.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[KEY_APP_LANGUAGE])
    }

    val authSessionFlow: Flow<PersistedAuthSession?> = appContext.dataStore.data.map { prefs ->
        val loggedIn = prefs[KEY_IS_LOGGED_IN] ?: false
        val uid = prefs[KEY_USER_UID] ?: ""
        if (loggedIn && uid.isNotBlank()) {
            PersistedAuthSession(
                isLoggedIn = true,
                uid = uid,
                displayName = prefs[KEY_USER_NAME] ?: "",
                email = prefs[KEY_USER_EMAIL] ?: "",
                photoUrl = prefs[KEY_USER_PHOTO] ?: ""
            )
        } else {
            PersistedAuthSession(isLoggedIn = false)
        }
    }

    val githubUrlFlow: Flow<String> = appContext.dataStore.data.map { prefs ->
        prefs[KEY_GITHUB_URL] ?: ""
    }

    val githubRepoFlow: Flow<String> = appContext.dataStore.data.map { prefs ->
        (prefs[KEY_GITHUB_REPO] ?: "").ifBlank {
            GitHubRepositoryConfig.defaultRepoSlug(BuildConfig.DEFAULT_GITHUB_REPO)
        }
    }

    val dismissedReleaseTagFlow: Flow<String> = appContext.dataStore.data.map { prefs ->
        prefs[KEY_DISMISSED_RELEASE_TAG] ?: ""
    }

    val syncedVersionFlow: Flow<Int> = appContext.dataStore.data.map { prefs ->
        prefs[KEY_SYNCED_VERSION] ?: 1
    }

    val notificationPromptedFlow: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[KEY_NOTIFICATION_PROMPTED] ?: false
    }

    suspend fun saveAuthSession(user: FirebaseUser) {
        saveAuthSession(
            uid = user.uid,
            displayName = user.displayName.orEmpty(),
            email = user.email.orEmpty(),
            photoUrl = user.photoUrl?.toString().orEmpty()
        )
    }

    suspend fun saveAuthSession(
        uid: String,
        displayName: String,
        email: String,
        photoUrl: String
    ) {
        if (uid.isBlank()) return
        appContext.dataStore.edit { prefs ->
            prefs[KEY_IS_LOGGED_IN] = true
            prefs[KEY_USER_UID] = uid
            prefs[KEY_USER_NAME] = displayName
            prefs[KEY_USER_EMAIL] = email
            prefs[KEY_USER_PHOTO] = photoUrl
        }
    }

    suspend fun clearAuthSession() {
        appContext.dataStore.edit { prefs ->
            prefs[KEY_IS_LOGGED_IN] = false
            prefs.remove(KEY_USER_UID)
            prefs.remove(KEY_USER_NAME)
            prefs.remove(KEY_USER_EMAIL)
            prefs.remove(KEY_USER_PHOTO)
        }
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

    suspend fun markNotificationPrompted() {
        appContext.dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATION_PROMPTED] = true
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_IS_LOGGED_IN = booleanPreferencesKey("auth_is_logged_in")
        val KEY_USER_UID = stringPreferencesKey("auth_user_uid")
        val KEY_USER_NAME = stringPreferencesKey("auth_user_name")
        val KEY_USER_EMAIL = stringPreferencesKey("auth_user_email")
        val KEY_USER_PHOTO = stringPreferencesKey("auth_user_photo")
        val KEY_GITHUB_URL = stringPreferencesKey("github_sync_url")
        val KEY_GITHUB_REPO = stringPreferencesKey("github_repo_slug")
        val KEY_DISMISSED_RELEASE_TAG = stringPreferencesKey("dismissed_release_tag")
        val KEY_SYNCED_VERSION = intPreferencesKey("synced_version")
        val KEY_NOTIFICATION_PROMPTED = booleanPreferencesKey("notification_prompted")
    }
}
