package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.remote.ExamAttempt
import com.example.ui.theme.AppLanguage
import com.google.firebase.Timestamp
import java.util.Date

object SyncStatus {
    const val SYNCED = "SYNCED"
    const val PENDING_UPSERT = "PENDING_UPSERT"
    const val PENDING_DELETE = "PENDING_DELETE"
}

enum class StudyTrack(
    val key: String,
    val labelBn: String,
    val labelEn: String
) {
    NETWORKING("NETWORKING", "নেটওয়ার্কিং", "Networking"),
    COMPUTER_OPERATOR("COMPUTER_OPERATOR", "কম্পিউটার অপারেটর", "Computer Operator");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else labelBn

    companion object {
        fun fromKey(key: String): StudyTrack =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: NETWORKING
    }
}

enum class NetTopic(
    val key: String,
    val labelBn: String,
    val shortEn: String,
    val labelEn: String = shortEn,
    val track: StudyTrack = StudyTrack.NETWORKING
) {
    // Networking Track (10 topics)
    PHYSICAL("PHYSICAL", "ফিজিক্যাল মিডিয়া ও কেবল", "Physical", "Physical Media & Cabling", StudyTrack.NETWORKING),
    OSI("OSI", "OSI ও নেটওয়ার্ক লেয়ার", "OSI Model", "OSI & Network Layers", StudyTrack.NETWORKING),
    TCP_IP("TCP_IP", "TCP/IP ও ট্রান্সপোর্ট", "TCP/IP", "TCP/IP & Transport", StudyTrack.NETWORKING),
    SUBNETTING("SUBNETTING", "সাবনেটিং ও IP অ্যাড্রেসিং", "Subnetting", "Subnetting & IP Addressing", StudyTrack.NETWORKING),
    ROUTING("ROUTING", "রাউটিং প্রোটোকল", "Routing", "Routing Protocols", StudyTrack.NETWORKING),
    SWITCHING("SWITCHING", "সুইচিং, VLAN ও STP", "Switching", "Switching, VLAN & STP", StudyTrack.NETWORKING),
    PROTOCOLS("PROTOCOLS", "DNS, DHCP, NAT ও ARP", "Protocols", "DNS, DHCP, NAT & ARP", StudyTrack.NETWORKING),
    SECURITY("SECURITY", "নেটওয়ার্ক সিকিউরিটি ও VPN", "Security", "Network Security & VPN", StudyTrack.NETWORKING),
    CLOUD_SDN("CLOUD_SDN", "ওয়্যারলেস, SDN ও ক্লাউড", "Wireless/SDN", "Wireless, SDN & Cloud", StudyTrack.NETWORKING),
    CLI_TOOLS("CLI_TOOLS", "ট্রাবলশুটিং ও CLI কমান্ড", "CLI & Tools", "Troubleshooting & CLI", StudyTrack.NETWORKING),

    // Computer Operator Track (8 topics)
    MS_WORD("MS_WORD", "MS Word ও ডকুমেন্টেশন", "MS Word", "MS Word & Documentation", StudyTrack.COMPUTER_OPERATOR),
    MS_EXCEL("MS_EXCEL", "MS Excel, ফর্মুলা ও ডেটা", "MS Excel", "MS Excel, Formulas & Data", StudyTrack.COMPUTER_OPERATOR),
    MS_POWERPOINT("MS_POWERPOINT", "MS PowerPoint প্রেজেন্টেশন", "PowerPoint", "MS PowerPoint Presentation", StudyTrack.COMPUTER_OPERATOR),
    TYPING_BANGLA("TYPING_BANGLA", "বাংলা-ইংরেজি টাইপিং (বিজয়/অভ্র)", "Typing & Unicode", "Bangla-English Typing (Bijoy/Avro)", StudyTrack.COMPUTER_OPERATOR),
    OS_WINDOWS("OS_WINDOWS", "উইন্ডোজ, ফাইল ও শর্টকাট", "OS & Shortcuts", "Windows OS, Files & Shortcuts", StudyTrack.COMPUTER_OPERATOR),
    HARDWARE_PRINTER("HARDWARE_PRINTER", "কম্পিউটার হার্ডওয়্যার ও প্রিন্টার", "Hardware", "Hardware, Printers & Scanners", StudyTrack.COMPUTER_OPERATOR),
    INTERNET_CYBER("INTERNET_CYBER", "ইন্টারনেট, ই-মেইল ও সাইবার নিরাপত্তা", "Internet & Cyber", "Internet, Email & Cyber Safety", StudyTrack.COMPUTER_OPERATOR),
    OPERATOR_VIVA("OPERATOR_VIVA", "সরকারি/ব্যাংক অপারেটর ভাইভা", "Govt Job Viva", "Govt/Bank Operator Viva & Written", StudyTrack.COMPUTER_OPERATOR);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else labelBn

    companion object {
        fun fromKey(key: String): NetTopic =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OSI

        fun topicsForTrack(trackKey: String): List<NetTopic> = when (trackKey.uppercase()) {
            StudyTrack.NETWORKING.key -> entries.filter { it.track == StudyTrack.NETWORKING }
            StudyTrack.COMPUTER_OPERATOR.key -> entries.filter { it.track == StudyTrack.COMPUTER_OPERATOR }
            else -> entries
        }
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
        Index(value = ["track"]),
        Index(value = ["topic"]),
        Index(value = ["questionType"]),
        Index(value = ["difficulty"]),
        Index(value = ["track", "topic"]),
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
    val version: Int,
    val track: String = NetTopic.fromKey(topic).track.key
) {
    fun optionsList(): List<String> =
        mcqOptionsJoined.split("||").map { it.trim() }.filter { it.isNotEmpty() }

    fun keywordList(): List<String> =
        keywordsEnOrBn.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
}

@Entity(
    tableName = "formulas",
    indices = [
        Index(value = ["track"]),
        Index(value = ["topic"])
    ]
)
data class FormulaEntity(
    @PrimaryKey val id: String,
    val topic: String,
    val titleBn: String,
    val formulaEn: String,
    val exampleEn: String,
    val explanationBn: String,
    val version: Int,
    val track: String = NetTopic.fromKey(topic).track.key
)

@Entity(
    tableName = "attempted_questions",
    primaryKeys = ["userId", "questionId"],
    indices = [
        Index(value = ["userId"]),
        Index(value = ["userId", "topic"])
    ]
)
data class AttemptedQuestionEntity(
    val userId: String,
    val questionId: String,
    val topic: String,
    val questionType: String,
    val attemptCount: Int,
    val lastCorrect: Boolean,
    val lastAttemptedAtMs: Long,
    val syncState: String = SyncStatus.SYNCED
)

@Entity(
    tableName = "read_questions",
    primaryKeys = ["userId", "questionId"],
    indices = [
        Index(value = ["userId"]),
        Index(value = ["userId", "track"]),
        Index(value = ["userId", "topic"])
    ]
)
data class ReadQuestionEntity(
    val userId: String,
    val questionId: String,
    val track: String,
    val topic: String,
    val questionType: String,
    val difficulty: String,
    val questionBn: String,
    val answerBn: String,
    val explanationBn: String,
    val englishFormulaOrCli: String,
    val readAtMs: Long,
    val syncState: String = SyncStatus.SYNCED
)

@Entity(
    tableName = "bookmarked_questions",
    primaryKeys = ["userId", "questionId"],
    indices = [
        Index(value = ["userId"])
    ]
)
data class BookmarkEntity(
    val userId: String,
    val questionId: String,
    val topic: String,
    val createdAtMs: Long,
    val syncState: String = SyncStatus.SYNCED
)

@Entity(
    tableName = "exam_attempts",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["userId", "completedAtMs"])
    ]
)
data class ExamAttemptEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val topicFilter: String,
    val difficultyFilter: String,
    val examMode: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val scorePercent: Int,
    val durationSeconds: Int,
    val topicBreakdownEncoded: String,
    val completedAtMs: Long,
    val syncState: String = SyncStatus.PENDING_UPSERT
) {
    fun topicBreakdownMap(): Map<String, Int> = decodeTopicBreakdown(topicBreakdownEncoded)

    fun toExamAttempt(): ExamAttempt = ExamAttempt(
        id = id,
        userId = userId,
        topicFilter = topicFilter,
        difficultyFilter = difficultyFilter,
        examMode = examMode,
        totalQuestions = totalQuestions.toLong(),
        correctCount = correctCount.toLong(),
        scorePercent = scorePercent.toLong(),
        durationSeconds = durationSeconds.toLong(),
        topicBreakdown = topicBreakdownMap().mapValues { it.value.toLong() },
        completedAt = Timestamp(Date(completedAtMs))
    )

    companion object {
        fun encodeTopicBreakdown(map: Map<String, Int>): String =
            map.entries
                .take(30)
                .joinToString(";") { (k, v) ->
                    "${k.replace("=", "").replace(";", "").trim()}=${v.coerceIn(0, 100)}"
                }

        fun decodeTopicBreakdown(encoded: String): Map<String, Int> {
            if (encoded.isBlank()) return emptyMap()
            return buildMap {
                encoded.split(";").forEach { entry ->
                    val idx = entry.indexOf('=')
                    if (idx > 0) {
                        val key = entry.substring(0, idx).trim()
                        val value = entry.substring(idx + 1).trim().toIntOrNull()
                        if (key.isNotEmpty() && value != null) {
                            put(key, value.coerceIn(0, 100))
                        }
                    }
                }
            }
        }
    }
}
