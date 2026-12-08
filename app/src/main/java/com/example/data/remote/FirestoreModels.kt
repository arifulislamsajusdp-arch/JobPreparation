package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val preferredTheme: String = "SYSTEM",
    val githubSyncUrl: String? = null,
    val lastSyncedVersion: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topicFilter: String = "ALL",
    val difficultyFilter: String = "ALL",
    val examMode: String = "MIXED",
    val totalQuestions: Long = 0L,
    val correctCount: Long = 0L,
    val scorePercent: Long = 0L,
    val durationSeconds: Long = 0L,
    val topicBreakdown: Map<String, Long> = emptyMap(),
    @ServerTimestamp val completedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val topic: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttemptedQuestionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val topic: String = "",
    val questionType: String = "MCQ",
    val attemptCount: Long = 1L,
    val lastCorrect: Boolean = false,
    @ServerTimestamp val lastAttemptedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReadQuestionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val track: String = "NETWORKING",
    val topic: String = "",
    val questionType: String = "MCQ",
    val difficulty: String = "MEDIUM",
    val questionBn: String = "",
    val answerBn: String = "",
    val explanationBn: String = "",
    val englishFormulaOrCli: String = "",
    @ServerTimestamp val readAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicQuestionDto(
    @DocumentId val id: String = "",
    val topic: String = "",
    val questionType: String = "VIVA_SHORT",
    val difficulty: String = "MEDIUM",
    val questionBn: String = "",
    val answerBn: String = "",
    val explanationBn: String = "",
    val englishFormulaOrCli: String = "",
    val mcqOptionsJoined: String = "",
    val correctOptionIndex: Long = 0L,
    val tags: String = "",
    val version: Long = 1L,
    val published: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
