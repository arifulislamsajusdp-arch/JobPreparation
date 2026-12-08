package com.example.domain

import android.util.Log
import com.example.data.local.QuestionEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class WrittenGradeResult(
    val scoreOutOf10: Int,
    val maxScore: Int = 10,
    val isCorrect: Boolean,
    val feedbackBn: String,
    val gradedByAi: Boolean,
    val isAiPending: Boolean = false,
    val aiErrorMessage: String? = null
)

class OfflineAiUnavailableException(message: String) : IllegalStateException(message)

/**
 * Evaluates user-typed Written and Viva responses using instant keyword/concept scoring
 * paired with Firebase AI Logic (Gemini) semantic grading and failover.
 */
class HybridAnswerGrader(
    private val isOnlineProvider: () -> Boolean = { true }
) {

    private val evaluationSchema = Schema.obj(
        properties = mapOf(
            "scoreOutOf10" to Schema.integer(
                description = "Integer marks from 0 to 10 based on technical accuracy against the model answer."
            ),
            "isPassed" to Schema.boolean(
                description = "True if the candidate earned >= 5 out of 10."
            ),
            "feedbackBn" to Schema.string(
                description = "Concise 1-2 sentence constructive feedback in Bengali (or matching user language)."
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = evaluationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    fun evaluateInstant(question: QuestionEntity, userAnswer: String): WrittenGradeResult {
        val rubric = SkillLevelCalculator.evaluateWrittenRubric(
            userAnswer = userAnswer,
            keywords = question.keywordList(),
            officialAnswer = question.answerBn,
            formulaOrCli = question.englishFormulaOrCli
        )
        return WrittenGradeResult(
            scoreOutOf10 = rubric.scoreOutOf10,
            maxScore = 10,
            isCorrect = rubric.isCorrect,
            feedbackBn = rubric.feedbackBn,
            gradedByAi = false,
            isAiPending = false
        )
    }

    suspend fun evaluateWithAi(
        question: QuestionEntity,
        userAnswer: String
    ): Result<WrittenGradeResult> {
        val cleanAnswer = userAnswer.trim()
        if (cleanAnswer.length < 3) {
            return Result.success(
                WrittenGradeResult(
                    scoreOutOf10 = 0,
                    maxScore = 10,
                    isCorrect = false,
                    feedbackBn = "উত্তর লেখা হয়নি, তাই ০ নম্বর দেওয়া হয়েছে।",
                    gradedByAi = true
                )
            )
        }

        if (!isOnlineProvider()) {
            return Result.failure(
                OfflineAiUnavailableException(
                    "ইন্টারনেট সংযোগ নেই — অফলাইন স্কোর দেখানো হচ্ছে। অনলাইন হলে ১-ট্যাপে AI মূল্যায়ন করতে পারবেন।"
                )
            )
        }

        val prompt = buildString {
            appendLine("You are a strict, fair technical examiner for Networking and Computer Operator job exams in Bangladesh.")
            appendLine("Compare the Candidate Answer against the Official Model Answer and award marks from 0 to 10.")
            appendLine("Accept valid Bengali, English, or mixed Banglish answers if the technical meaning/formula is accurate.")
            appendLine("Question: ${question.questionBn}")
            appendLine("Official Answer: ${question.answerBn}")
            if (question.englishFormulaOrCli.isNotBlank()) {
                appendLine("Formula/Command/Shortcut: ${question.englishFormulaOrCli}")
            }
            appendLine("Candidate Answer: $cleanAnswer")
        }

        return try {
            val jsonText = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonText.isBlank()) {
                return Result.failure(IllegalStateException("AI মডেল কোনো উত্তর ফেরত দেয়নি।"))
            }

            val json = JSONObject(jsonText)
            val score = json.optInt("scoreOutOf10", 0).coerceIn(0, 10)
            val passed = json.optBoolean("isPassed", score >= 5)
            val feedback = json.optString("feedbackBn", "").ifBlank {
                "AI মূল্যায়ন সম্পন্ন: $score/10 নম্বর।"
            }

            Result.success(
                WrittenGradeResult(
                    scoreOutOf10 = score,
                    maxScore = 10,
                    isCorrect = passed,
                    feedbackBn = feedback,
                    gradedByAi = true,
                    isAiPending = false
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI written grading timed out after fallback", e)
            Result.failure(IllegalStateException("AI মূল্যায়ন টাইমআউট হয়েছে। ইন্টারনেট সংযোগ দেখে আবার চেষ্টা করুন।", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI written grading failed", e)
            Result.failure(e)
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI grader timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary AI grader hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private companion object {
        const val TAG = "HybridAnswerGrader"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}
