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
}
