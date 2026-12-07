package com.example.data.sync

import com.example.BuildConfig
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Configurable public GitHub repository target and trust rules for release checks and APK downloads.
 */
data class GitHubRepositoryConfig(
    val owner: String,
    val repo: String,
    val expectedApplicationId: String = BuildConfig.APPLICATION_ID,
    val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    val currentVersionName: String = BuildConfig.VERSION_NAME
) {
    val slug: String
        get() = "$owner/$repo"

    fun latestReleaseApiUrl(apiBaseUrl: String = DEFAULT_API_BASE_URL): String {
        val normalizedBase = apiBaseUrl.trimEnd('/')
        return "$normalizedBase/repos/$owner/$repo/releases/latest"
    }

    fun latestReleasePageUrl(): String = "https://github.com/$owner/$repo/releases/latest"

    companion object {
        const val DEFAULT_API_BASE_URL = "https://api.github.com"
        const val FALLBACK_DEFAULT_OWNER = "arifulislamsajusdp-arch"
        const val FALLBACK_DEFAULT_REPO = "JobPreparation"
        const val FALLBACK_DEFAULT_SLUG = "$FALLBACK_DEFAULT_OWNER/$FALLBACK_DEFAULT_REPO"

        private val OWNER_OR_REPO_REGEX = Regex("^[A-Za-z0-9_.-]+$")
        private val SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

        private val TRUSTED_API_HOSTS = setOf("api.github.com")
        private val TRUSTED_DOWNLOAD_HOSTS = setOf(
            "github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
            "github-releases.githubusercontent.com",
            "codeload.github.com"
        )

        fun defaultRepoSlug(buildConfigSlug: String = BuildConfig.DEFAULT_GITHUB_REPO): String {
            val candidate = buildConfigSlug.trim()
            return if (SLUG_REGEX.matches(candidate)) candidate else FALLBACK_DEFAULT_SLUG
        }

        fun fromSlug(
            slugInput: String,
            expectedApplicationId: String = BuildConfig.APPLICATION_ID,
            currentVersionCode: Int = BuildConfig.VERSION_CODE,
            currentVersionName: String = BuildConfig.VERSION_NAME
        ): Result<GitHubRepositoryConfig> {
            val cleaned = normalizeSlug(slugInput).getOrElse { return Result.failure(it) }
            val parts = cleaned.split('/')
            return Result.success(
                GitHubRepositoryConfig(
                    owner = parts[0],
                    repo = parts[1],
                    expectedApplicationId = expectedApplicationId,
                    currentVersionCode = currentVersionCode,
                    currentVersionName = currentVersionName
                )
            )
        }

        fun defaultConfig(
            overrideSlug: String = "",
            expectedApplicationId: String = BuildConfig.APPLICATION_ID,
            currentVersionCode: Int = BuildConfig.VERSION_CODE,
            currentVersionName: String = BuildConfig.VERSION_NAME
        ): GitHubRepositoryConfig {
            val slug = overrideSlug.trim().ifBlank { defaultRepoSlug() }
            return fromSlug(
                slugInput = slug,
                expectedApplicationId = expectedApplicationId,
                currentVersionCode = currentVersionCode,
                currentVersionName = currentVersionName
            ).getOrElse {
                GitHubRepositoryConfig(
                    owner = FALLBACK_DEFAULT_OWNER,
                    repo = FALLBACK_DEFAULT_REPO,
                    expectedApplicationId = expectedApplicationId,
                    currentVersionCode = currentVersionCode,
                    currentVersionName = currentVersionName
                )
            }
        }

        fun normalizeSlug(input: String): Result<String> {
            val trimmed = input.trim().removeSuffix("/")
            if (trimmed.isEmpty()) {
                return Result.failure(IllegalArgumentException("GitHub repository (owner/repo) is required."))
            }

            val candidate = if (
                trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                val parsed = trimmed.toHttpUrlOrNull()
                    ?: return Result.failure(IllegalArgumentException("Invalid GitHub repository URL."))
                if (!parsed.isHttps || !parsed.host.equals("github.com", ignoreCase = true)) {
                    return Result.failure(IllegalArgumentException("Only https://github.com/<owner>/<repo> URLs are allowed."))
                }
                val segments = parsed.pathSegments.filter { it.isNotBlank() }
                if (segments.size < 2) {
                    return Result.failure(IllegalArgumentException("GitHub URL must include owner and repo name."))
                }
                "${segments[0]}/${segments[1].removeSuffix(".git")}"
            } else {
                trimmed.removeSuffix(".git")
            }

            val parts = candidate.split('/')
            if (parts.size != 2 || !OWNER_OR_REPO_REGEX.matches(parts[0]) || !OWNER_OR_REPO_REGEX.matches(parts[1])) {
                return Result.failure(
                    IllegalArgumentException("Invalid GitHub repository format. Use owner/repo.")
                )
            }
            return Result.success("${parts[0]}/${parts[1]}")
        }

        fun validateTrustedHttpsUrl(
            url: String,
            allowCustomLocalhostForTests: Boolean = false,
            isApiEndpoint: Boolean = false
        ): HttpUrl? {
            val parsed = url.trim().toHttpUrlOrNull() ?: return null
            val host = parsed.host.lowercase()
            if (allowCustomLocalhostForTests && (host == "127.0.0.1" || host == "localhost")) {
                return parsed
            }
            if (!parsed.isHttps) return null
            val allowedHosts = if (isApiEndpoint) TRUSTED_API_HOSTS else TRUSTED_DOWNLOAD_HOSTS
            return if (host in allowedHosts) parsed else null
        }
    }
}
