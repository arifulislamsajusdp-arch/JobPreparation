package com.example.data.sync

import com.example.data.local.FormulaEntity
import com.example.data.local.NetVivaDao
import com.example.data.local.QuestionEntity
import com.example.data.local.QuestionType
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

data class SyncSummary(
    val remoteVersion: Int,
    val syncedQuestions: Int,
    val syncedFormulas: Int,
    val updatedAt: String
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

    private val adapter = moshi.adapter(GitHubSyncManifest::class.java)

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
                val manifest = adapter.fromJson(jsonText)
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

    companion object {
        private const val MAX_PAYLOAD_BYTES = 10 * 1024 * 1024 // 10 MB safety cap
    }
}
