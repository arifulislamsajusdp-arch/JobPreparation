package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

import com.example.ui.theme.AppLanguage

enum class NetTopic(
    val key: String,
    val labelBn: String,
    val shortEn: String,
    val labelEn: String = shortEn
) {
    PHYSICAL("PHYSICAL", "ফিজিক্যাল মিডিয়া ও কেবল", "Physical", "Physical Media & Cabling"),
    OSI("OSI", "OSI ও নেটওয়ার্ক লেয়ার", "OSI Model", "OSI & Network Layers"),
    TCP_IP("TCP_IP", "TCP/IP ও ট্রান্সপোর্ট", "TCP/IP", "TCP/IP & Transport"),
    SUBNETTING("SUBNETTING", "সাবনেটিং ও IP অ্যাড্রেসিং", "Subnetting", "Subnetting & IP Addressing"),
    ROUTING("ROUTING", "রাউটিং প্রোটোকল", "Routing", "Routing Protocols"),
    SWITCHING("SWITCHING", "সুইচিং, VLAN ও STP", "Switching", "Switching, VLAN & STP"),
    PROTOCOLS("PROTOCOLS", "DNS, DHCP, NAT ও ARP", "Protocols", "DNS, DHCP, NAT & ARP"),
    SECURITY("SECURITY", "নেটওয়ার্ক সিকিউরিটি ও VPN", "Security", "Network Security & VPN"),
    CLOUD_SDN("CLOUD_SDN", "ওয়্যারলেস, SDN ও ক্লাউড", "Wireless/SDN", "Wireless, SDN & Cloud"),
    CLI_TOOLS("CLI_TOOLS", "ট্রাবলশুটিং ও CLI কমান্ড", "CLI & Tools", "Troubleshooting & CLI");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else labelBn

    companion object {
        fun fromKey(key: String): NetTopic =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OSI
    }
}

enum class QuestionType(val key: String, val labelBn: String, val labelEn: String) {
    MCQ("MCQ", "MCQ কুইজ", "MCQ Quiz"),
    WRITTEN("WRITTEN", "লিখিত (Written)", "Written"),
    VIVA("VIVA", "ভাইভা (Viva)", "Viva"),
    CALCULATION("CALCULATION", "ক্যালকুলেশন", "Calculation");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else labelBn

    companion object {
        fun fromKey(key: String): QuestionType = when (key.uppercase()) {
            "MCQ" -> MCQ
            "WRITTEN", "VIVA_LONG" -> WRITTEN
            "VIVA", "VIVA_SHORT" -> VIVA
            "CALCULATION" -> CALCULATION
            else -> VIVA
        }
    }
}

enum class Difficulty(val key: String, val labelBn: String, val labelEn: String) {
    EASY("EASY", "সহজ", "Easy"),
    MEDIUM("MEDIUM", "মাঝারি", "Medium"),
    HARD("HARD", "কঠিন", "Hard");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else labelBn

    companion object {
        fun fromKey(key: String): Difficulty =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: EASY
    }
}

@Entity(
    tableName = "questions",
    indices = [
        Index(value = ["topic"]),
        Index(value = ["questionType"]),
        Index(value = ["difficulty"]),
        Index(value = ["topic", "difficulty"]),
        Index(value = ["questionType", "topic"])
    ]
)
data class QuestionEntity(
    @PrimaryKey val id: String,
    val topic: String,
    val questionType: String,
    val difficulty: String,
    val questionBn: String,
    val answerBn: String,
    val explanationBn: String,
    val englishFormulaOrCli: String,
    val mcqOptionsJoined: String,
    val correctOptionIndex: Int,
    val keywordsEnOrBn: String = "",
    val tags: String,
    val version: Int
) {
    fun optionsList(): List<String> =
        mcqOptionsJoined.split("||").map { it.trim() }.filter { it.isNotEmpty() }

    fun keywordList(): List<String> =
        keywordsEnOrBn.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
}

@Entity(
    tableName = "formulas",
    indices = [Index(value = ["topic"])]
)
data class FormulaEntity(
    @PrimaryKey val id: String,
    val topic: String,
    val titleBn: String,
    val formulaEn: String,
    val exampleEn: String,
    val explanationBn: String,
    val version: Int
)

@Entity(
    tableName = "attempted_questions",
    indices = [Index(value = ["topic"])]
)
data class AttemptedQuestionEntity(
    @PrimaryKey val questionId: String,
    val topic: String,
    val questionType: String,
    val attemptCount: Int,
    val lastCorrect: Boolean,
    val lastAttemptedAtMs: Long
)
