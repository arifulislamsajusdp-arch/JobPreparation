package com.example.data.sync

import com.example.data.local.FormulaEntity
import com.example.data.local.NetVivaDao
import com.example.data.local.QuestionEntity
import com.example.data.local.QuestionType
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GitHubSyncManifest(
    val version: Int = 1,
    val updatedAt: String = "",
    val questions: List<GitHubQuestionItem> = emptyList(),
    val formulas: List<GitHubFormulaItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GitHubQuestionItem(
    val id: String,
    val topic: String,
    val questionType: String = "VIVA",
    val difficulty: String = "MEDIUM",
    val questionBn: String,
    val answerBn: String,
    val explanationBn: String = "",
    val englishFormulaOrCli: String = "",
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0,
    val keywords: String = "",
    val tags: String = ""
)

@JsonClass(generateAdapter = true)
data class GitHubFormulaItem(
    val id: String,
    val topic: String,
    val titleBn: String,
    val formulaEn: String,
    val exampleEn: String = "",
    val explanationBn: String = ""
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseResponse(
    @Json(name = "tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @Json(name = "html_url") val htmlUrl: String = "",
    @Json(name = "published_at") val publishedAt: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubReleaseAsset> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseAsset(
    val name: String = "",
    @Json(name = "browser_download_url") val browserDownloadUrl: String = ""
)

data class AppReleaseInfo(
    val repoSlug: String,
    val versionTag: String,
    val releaseTitle: String,
    val releaseNotesBnOrEn: String,
    val releasePageUrl: String,
    val downloadUrl: String,
    val publishedAt: String,
    val isNewerThanCurrent: Boolean
)

data class SyncSummary(
    val remoteVersion: Int,
    val syncedQuestions: Int,
    val syncedFormulas: Int,
    val updatedAt: String
)

data class RemoteManifestStatus(
    val remoteVersion: Int,
    val updatedAt: String,
    val questionCount: Int,
    val formulaCount: Int,
    val hasUpdate: Boolean
)

class GitHubSyncService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val manifestAdapter = moshi.adapter(GitHubSyncManifest::class.java)
    private val releaseAdapter = moshi.adapter(GitHubReleaseResponse::class.java)

    fun normalizeRepoSlug(input: String): Result<String> {
        val trimmed = input.trim().removeSuffix("/")
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("GitHub রিপোজিটরি (username/repo) দিন।"))
        }

        val slug = if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            val parsed = trimmed.toHttpUrlOrNull()
                ?: return Result.failure(IllegalArgumentException("সঠিক GitHub URL দিন।"))
            if (!parsed.isHttps || !parsed.host.equals("github.com", ignoreCase = true)) {
                return Result.failure(IllegalArgumentException("শুধুমাত্র https://github.com/<user>/<repo> অনুমোদিত।"))
            }
            val segments = parsed.pathSegments.filter { it.isNotBlank() }
            if (segments.size < 2) {
                return Result.failure(IllegalArgumentException("GitHub URL-এ username ও repo নাম থাকতে হবে।"))
            }
            "${segments[0]}/${segments[1].removeSuffix(".git")}"
        } else {
            trimmed.removeSuffix(".git")
        }

        if (!REPO_SLUG_REGEX.matches(slug)) {
            return Result.failure(
                IllegalArgumentException("সঠিক ফরম্যাট দিন, যেমন: username/NetViva-Pro")
            )
        }
        return Result.success(slug)
    }

    fun defaultRawJsonUrlForRepo(repoSlug: String): String =
        "https://raw.githubusercontent.com/$repoSlug/main/docs/questions_sync_template.json"

    fun releasesPageUrlForRepo(repoSlug: String): String =
        "https://github.com/$repoSlug/releases/latest"

    fun validateGitHubRawUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("GitHub Raw JSON URL খালি রাখা যাবে না।"))
        }
        val parsed = trimmed.toHttpUrlOrNull()
            ?: return Result.failure(IllegalArgumentException("সঠিক HTTPS URL দিন।"))
        if (!parsed.isHttps) {
            return Result.failure(IllegalArgumentException("নিরাপত্তার জন্য শুধুমাত্র HTTPS লিংক অনুমোদিত।"))
        }
        val allowedHosts = setOf(
            "raw.githubusercontent.com",
            "gist.githubusercontent.com"
        )
        if (parsed.host.lowercase() !in allowedHosts) {
            return Result.failure(
                IllegalArgumentException("শুধুমাত্র raw.githubusercontent.com অথবা gist.githubusercontent.com লিংক অনুমোদিত।")
            )
        }
        return Result.success(parsed.toString())
    }

    suspend fun checkLatestRelease(
        repoInput: String,
        currentVersionName: String
    ): Result<AppReleaseInfo?> = withContext(Dispatchers.IO) {
        try {
            val slug = normalizeRepoSlug(repoInput).getOrElse { return@withContext Result.failure(it) }
            val apiUrl = "https://api.github.com/repos/$slug/releases/latest"
            val request = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "NetVivaPro-Android")
                .header("Cache-Control", "no-cache")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@withContext Result.success(null)
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("GitHub Release যাচাই করা যায়নি (HTTP ${response.code})।")
                    )
                }
                val body = response.body
                    ?: return@withContext Result.success(null)
                val bytes = body.bytes()
                if (bytes.size > MAX_RELEASE_PAYLOAD_BYTES) {
                    return@withContext Result.failure(IllegalStateException("Release ডেটা সীমা অতিক্রম করেছে।"))
                }
                val release = releaseAdapter.fromJson(bytes.toString(Charsets.UTF_8))
                    ?: return@withContext Result.success(null)
                if (release.draft || release.tagName.isBlank()) {
                    return@withContext Result.success(null)
                }

                val safePageUrl = sanitizeGitHubHttpsUrl(release.htmlUrl)
                    ?: releasesPageUrlForRepo(slug)
                val apkAssetUrl = release.assets
                    .firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                    ?.browserDownloadUrl
                    ?.let { sanitizeGitHubHttpsUrl(it) }
                    ?: safePageUrl

                val isNewer = compareSemanticVersions(release.tagName, currentVersionName) > 0

                Result.success(
                    AppReleaseInfo(
                        repoSlug = slug,
                        versionTag = release.tagName.trim(),
                        releaseTitle = release.name.ifBlank { release.tagName }.trim(),
                        releaseNotesBnOrEn = release.body.trim(),
                        releasePageUrl = safePageUrl,
                        downloadUrl = apkAssetUrl,
                        publishedAt = release.publishedAt,
                        isNewerThanCurrent = isNewer
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkRemoteManifestStatus(
        rawUrl: String,
        currentSyncedVersion: Int
    ): Result<RemoteManifestStatus?> = withContext(Dispatchers.IO) {
        try {
            val validUrl = validateGitHubRawUrl(rawUrl).getOrElse { return@withContext Result.failure(it) }
            val request = Request.Builder()
                .url(validUrl)
                .header("Accept", "application/json")
                .header("Cache-Control", "no-cache")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@withContext Result.success(null)
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("GitHub আপডেট যাচাই করা যায়নি (HTTP ${response.code})।")
                    )
                }
                val body = response.body ?: return@withContext Result.success(null)
                val bytes = body.bytes()
                if (bytes.size > MAX_PAYLOAD_BYTES) {
                    return@withContext Result.failure(IllegalStateException("JSON ফাইলের আকার ১০ MB-এর বেশি।"))
                }
                val manifest = manifestAdapter.fromJson(bytes.toString(Charsets.UTF_8))
                    ?: return@withContext Result.success(null)
                Result.success(
                    RemoteManifestStatus(
                        remoteVersion = manifest.version,
                        updatedAt = manifest.updatedAt,
                        questionCount = manifest.questions.size,
                        formulaCount = manifest.formulas.size,
                        hasUpdate = manifest.version > currentSyncedVersion
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncFromGitHub(
        rawUrl: String,
        dao: NetVivaDao,
        currentSyncedVersion: Int
    ): Result<SyncSummary> = withContext(Dispatchers.IO) {
        try {
            val validUrl = validateGitHubRawUrl(rawUrl).getOrElse { return@withContext Result.failure(it) }
            val request = Request.Builder()
                .url(validUrl)
                .header("Accept", "application/json")
                .header("Cache-Control", "no-cache")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@withContext Result.failure(
                        IllegalStateException("রিপোজিটরিতে প্রশ্ন JSON ফাইল পাওয়া যায়নি (404)।")
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("GitHub থেকে ডেটা আনা যায়নি (HTTP ${response.code})।")
                    )
                }
                val body = response.body
                    ?: return@withContext Result.failure(IllegalStateException("GitHub রেসপন্স খালি।"))
                val bytes = body.bytes()
                if (bytes.size > MAX_PAYLOAD_BYTES) {
                    return@withContext Result.failure(IllegalStateException("JSON ফাইলের আকার ১০ MB-এর বেশি হতে পারবে না।"))
                }
                val jsonText = bytes.toString(Charsets.UTF_8)
                val manifest = manifestAdapter.fromJson(jsonText)
                    ?: return@withContext Result.failure(IllegalStateException("JSON ফরম্যাট সঠিক নয়।"))

                if (manifest.version <= currentSyncedVersion && manifest.questions.isEmpty() && manifest.formulas.isEmpty()) {
                    return@withContext Result.success(
                        SyncSummary(
                            remoteVersion = manifest.version,
                            syncedQuestions = 0,
                            syncedFormulas = 0,
                            updatedAt = manifest.updatedAt
                        )
                    )
                }

                val questionEntities = manifest.questions
                    .filter { it.id.isNotBlank() && it.questionBn.isNotBlank() && it.answerBn.isNotBlank() }
                    .map { item ->
                        QuestionEntity(
                            id = item.id.take(128),
                            topic = item.topic.uppercase().take(40),
                            questionType = QuestionType.fromKey(item.questionType).key,
                            difficulty = item.difficulty.uppercase().take(20),
                            questionBn = item.questionBn.trim(),
                            answerBn = item.answerBn.trim(),
                            explanationBn = item.explanationBn.trim(),
                            englishFormulaOrCli = item.englishFormulaOrCli.trim(),
                            mcqOptionsJoined = item.options.take(4).joinToString("||") { it.trim() },
                            correctOptionIndex = item.correctOptionIndex.coerceIn(0, 3),
                            keywordsEnOrBn = item.keywords.trim(),
                            tags = item.tags.trim(),
                            version = manifest.version
                        )
                    }

                val formulaEntities = manifest.formulas
                    .filter { it.id.isNotBlank() && it.titleBn.isNotBlank() && it.formulaEn.isNotBlank() }
                    .map { item ->
                        FormulaEntity(
                            id = item.id.take(128),
                            topic = item.topic.uppercase().take(40),
                            titleBn = item.titleBn.trim(),
                            formulaEn = item.formulaEn.trim(),
                            exampleEn = item.exampleEn.trim(),
                            explanationBn = item.explanationBn.trim(),
                            version = manifest.version
                        )
                    }

                if (questionEntities.isNotEmpty()) {
                    questionEntities.chunked(250).forEach { batch ->
                        dao.upsertQuestions(batch)
                    }
                }
                if (formulaEntities.isNotEmpty()) {
                    formulaEntities.chunked(250).forEach { batch ->
                        dao.upsertFormulas(batch)
                    }
                }

                Result.success(
                    SyncSummary(
                        remoteVersion = manifest.version,
                        syncedQuestions = questionEntities.size,
                        syncedFormulas = formulaEntities.size,
                        updatedAt = manifest.updatedAt
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun sanitizeGitHubHttpsUrl(url: String): String? {
        val parsed = url.trim().toHttpUrlOrNull() ?: return null
        if (!parsed.isHttps) return null
        val allowed = setOf("github.com", "objects.githubusercontent.com")
        return if (parsed.host.lowercase() in allowed) parsed.toString() else null
    }

    companion object {
        private const val MAX_PAYLOAD_BYTES = 10 * 1024 * 1024 // 10 MB safety cap
        private const val MAX_RELEASE_PAYLOAD_BYTES = 2 * 1024 * 1024
        private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

        /**
         * Compares semantic version tags such as "v1.0.1" vs "1.0" or "v2.1.0" vs "1.9".
         * Returns > 0 if remote > current, 0 if equal, < 0 if remote < current.
         */
        fun compareSemanticVersions(remoteVersion: String, currentVersion: String): Int {
            val remoteParts = parseVersionParts(remoteVersion)
            val currentParts = parseVersionParts(currentVersion)
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r.compareTo(c)
            }
            return 0
        }

        private fun parseVersionParts(raw: String): List<Int> {
            val cleaned = raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore("-")
                .substringBefore("+")
            if (cleaned.isBlank()) return listOf(0)
            return cleaned.split(".").map { part ->
                part.filter { it.isDigit() }.toIntOrNull() ?: 0
            }
        }
    }
}
