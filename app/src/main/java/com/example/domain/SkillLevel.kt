package com.example.domain

import com.example.data.remote.ExamAttempt
import com.example.ui.theme.AppLanguage

data class StudentSkillLevel(
    val levelNumber: Int,
    val titleEn: String,
    val titleBn: String,
    val avgScore: Int,
    val totalExams: Int,
    val progressToNext: Float,
    val nextLevelHintBn: String,
    val nextLevelHintEn: String = ""
) {
    fun title(lang: AppLanguage): String = if (lang == AppLanguage.EN) titleEn else titleBn
    fun nextLevelHint(lang: AppLanguage): String =
        if (lang == AppLanguage.EN && nextLevelHintEn.isNotBlank()) nextLevelHintEn else nextLevelHintBn
}

object SkillLevelCalculator {

    fun fromAttempts(attempts: List<ExamAttempt>): StudentSkillLevel {
        if (attempts.isEmpty()) {
            return StudentSkillLevel(
                levelNumber = 1,
                titleEn = "Network Novice",
                titleBn = "নেটওয়ার্ক নবিশ (নতুন)",
                avgScore = 0,
                totalExams = 0,
                progressToNext = 0.05f,
                nextLevelHintBn = "প্রথম এক্সাম দিলে আপনার লেভেল আনলক হবে",
                nextLevelHintEn = "Complete your first exam to unlock progress"
            )
        }
        val avg = attempts.map { it.scorePercent.toInt() }.average().toInt().coerceIn(0, 100)
        return fromScore(avg, attempts.size)
    }

    fun fromScore(scorePercent: Int, totalExams: Int = 1): StudentSkillLevel {
        val score = scorePercent.coerceIn(0, 100)
        return when {
            score >= 90 -> StudentSkillLevel(
                levelNumber = 5,
                titleEn = "NetViva Master",
                titleBn = "নেটভাইভা মাস্টার (এক্সপার্ট)",
                avgScore = score,
                totalExams = totalExams,
                progressToNext = 1f,
                nextLevelHintBn = "সর্বোচ্চ লেভেল অর্জন করেছেন!",
                nextLevelHintEn = "Highest level achieved!"
            )
            score >= 75 -> StudentSkillLevel(
                levelNumber = 4,
                titleEn = "Routing Architect",
                titleBn = "রাউটিং আর্কিটেক্ট",
                avgScore = score,
                totalExams = totalExams,
                progressToNext = ((score - 75) / 15f).coerceIn(0.1f, 0.99f),
                nextLevelHintBn = "Level 5 পেতে ৯০%+ গড় স্কোর প্রয়োজন",
                nextLevelHintEn = "90%+ average score needed for Level 5"
            )
            score >= 60 -> StudentSkillLevel(
                levelNumber = 3,
                titleEn = "Subnet Specialist",
                titleBn = "সাবনেট স্পেশালিস্ট",
                avgScore = score,
                totalExams = totalExams,
                progressToNext = ((score - 60) / 15f).coerceIn(0.1f, 0.99f),
                nextLevelHintBn = "Level 4 পেতে ৭৫%+ গড় স্কোর প্রয়োজন",
                nextLevelHintEn = "75%+ average score needed for Level 4"
            )
            score >= 40 -> StudentSkillLevel(
                levelNumber = 2,
                titleEn = "Packet Explorer",
                titleBn = "প্যাকেট এক্সপ্লোরার",
                avgScore = score,
                totalExams = totalExams,
                progressToNext = ((score - 40) / 20f).coerceIn(0.1f, 0.99f),
                nextLevelHintBn = "Level 3 পেতে ৬০%+ গড় স্কোর প্রয়োজন",
                nextLevelHintEn = "60%+ average score needed for Level 3"
            )
            else -> StudentSkillLevel(
                levelNumber = 1,
                titleEn = "Network Novice",
                titleBn = "নেটওয়ার্ক নবিশ",
                avgScore = score,
                totalExams = totalExams,
                progressToNext = (score / 40f).coerceIn(0.08f, 0.99f),
                nextLevelHintBn = "Level 2 পেতে ৪০%+ গড় স্কোর প্রয়োজন",
                nextLevelHintEn = "40%+ average score needed for Level 2"
            )
        }
    }

    fun gradeLabel(scorePercent: Int, lang: AppLanguage = AppLanguage.BN): String = when {
        scorePercent >= 90 -> if (lang == AppLanguage.EN) "A+ (Outstanding)" else "A+ (অসাধারণ)"
        scorePercent >= 80 -> if (lang == AppLanguage.EN) "A (Excellent)" else "A (চমৎকার)"
        scorePercent >= 70 -> if (lang == AppLanguage.EN) "B+ (Good)" else "B+ (ভালো)"
        scorePercent >= 60 -> if (lang == AppLanguage.EN) "B (Satisfactory)" else "B (সন্তোষজনক)"
        scorePercent >= 40 -> if (lang == AppLanguage.EN) "C (Pass)" else "C (চলনসই)"
        else -> if (lang == AppLanguage.EN) "Needs More Practice" else "আরও চর্চা প্রয়োজন"
    }

    fun evaluateWrittenAnswer(userAnswer: String, keywords: List<String>, officialAnswer: String): Boolean {
        val normalized = userAnswer.trim().lowercase()
        if (normalized.length < 3) return false
        if (keywords.isNotEmpty()) {
            val hits = keywords.count { kw -> normalized.contains(kw) }
            val requiredHits = if (keywords.size <= 2) 1 else 2
            return hits >= requiredHits
        }
        val tokens = officialAnswer.lowercase().split(" ", ",", "।", ".").filter { it.length >= 4 }.take(6)
        return tokens.any { normalized.contains(it) }
    }

    fun evaluateWrittenRubric(
        userAnswer: String,
        keywords: List<String>,
        officialAnswer: String,
        formulaOrCli: String = ""
    ): WrittenRubricScore {
        val raw = userAnswer.trim()
        if (raw.length < 3) {
            return WrittenRubricScore(
                scoreOutOf10 = 0,
                isCorrect = false,
                feedbackBn = "উত্তর লেখা হয়নি বা খুব সংক্ষিপ্ত।"
            )
        }

        val normalized = normalizeForMatch(raw)
        val compactUser = normalized.replace(" ", "")

        val formulaTokens = extractTechnicalTokens(formulaOrCli)
        val cleanKeywords = keywords.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
        val combinedExpected = (cleanKeywords + formulaTokens).distinct()

        if (combinedExpected.isNotEmpty()) {
            val hits = combinedExpected.count { token ->
                val compactToken = normalizeForMatch(token).replace(" ", "")
                normalized.contains(token.lowercase()) ||
                    (compactToken.length >= 2 && compactUser.contains(compactToken))
            }
            val ratio = hits.toDouble() / combinedExpected.size.toDouble()
            val lengthBonus = when {
                normalized.length >= 40 && hits > 0 -> 2
                normalized.length >= 16 && hits > 0 -> 1
                else -> 0
            }
            val rawScore = (ratio * 8.0).toInt() + lengthBonus
            val score = rawScore.coerceIn(if (hits > 0) 2 else 0, 10)
            val passed = score >= 5
            val feedback = if (passed) {
                "অফলাইন মূল্যায়ন ($score/10): কীওয়ার্ড ও ফর্মুলা ম্যাচ ($hits/${combinedExpected.size})।"
            } else {
                "অফলাইন মূল্যায়ন ($score/10): মূল কীওয়ার্ড/ফর্মুলা কম মিলেছে ($hits/${combinedExpected.size})।"
            }
            return WrittenRubricScore(
                scoreOutOf10 = score,
                isCorrect = passed,
                feedbackBn = feedback
            )
        }

        val tokens = (
            officialAnswer.lowercase()
                .split(" ", ",", "।", ".", ";", ":", "(", ")", "\n")
                .map { it.trim() }
                .filter { it.length >= 3 } +
                formulaTokens
            ).distinct().take(10)

        val matched = tokens.count { token ->
            val compactToken = normalizeForMatch(token).replace(" ", "")
            normalized.contains(token) || (compactToken.length >= 2 && compactUser.contains(compactToken))
        }
        val ratio = if (tokens.isEmpty()) 0.0 else matched.toDouble() / tokens.size.toDouble()
        val score = ((ratio * 9.0).toInt() + if (matched > 0) 1 else 0).coerceIn(0, 10)
        val passed = score >= 5
        return WrittenRubricScore(
            scoreOutOf10 = score,
            isCorrect = passed,
            feedbackBn = if (passed) {
                "অফলাইন মূল্যায়ন ($score/10): আদর্শ উত্তরের সাথে মূল কনসেপ্ট মিলেছে।"
            } else {
                "অফলাইন মূল্যায়ন ($score/10): আদর্শ উত্তরের মূল পয়েন্ট আরও যোগ করুন।"
            }
        )
    }

    private fun normalizeForMatch(input: String): String = input
        .lowercase()
        .replace("+", " + ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun extractTechnicalTokens(formulaOrCli: String): List<String> {
        if (formulaOrCli.isBlank()) return emptyList()
        return formulaOrCli
            .split(" ", ",", ";", "\n", "|", "(", ")", "=", "\"")
            .map { it.trim().lowercase() }
            .filter { token ->
                token.length >= 2 && token !in STOP_WORDS
            }
            .distinct()
            .take(6)
    }

    private val STOP_WORDS = setOf("or", "and", "the", "to", "in", "of", "for", "with", "on")
}

data class WrittenRubricScore(
    val scoreOutOf10: Int,
    val isCorrect: Boolean,
    val feedbackBn: String
)

