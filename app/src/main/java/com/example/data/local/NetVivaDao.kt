package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class TopicCountRow(
    val topic: String,
    val count: Int
)

@Dao
interface NetVivaDao {

    @Query(
        """
        SELECT * FROM questions
        WHERE (:track = 'ALL' OR track = :track)
          AND (:topic = 'ALL' OR topic = :topic)
          AND (:type = 'ALL' OR questionType = :type)
          AND (:difficulty = 'ALL' OR difficulty = :difficulty)
          AND (
              :attemptedFilter = 'ALL'
              OR (:attemptedFilter = 'UNSEEN' AND id NOT IN (SELECT questionId FROM attempted_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE'))
              OR (:attemptedFilter = 'ATTEMPTED' AND id IN (SELECT questionId FROM attempted_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE'))
          )
          AND (
              :readFilter = 'ALL'
              OR (:readFilter = 'UNREAD' AND id NOT IN (SELECT questionId FROM read_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE'))
              OR (:readFilter = 'READ' AND id IN (SELECT questionId FROM read_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE'))
          )
          AND (
              :searchQuery = ''
              OR questionBn LIKE '%' || :searchQuery || '%'
              OR answerBn LIKE '%' || :searchQuery || '%'
              OR explanationBn LIKE '%' || :searchQuery || '%'
              OR englishFormulaOrCli LIKE '%' || :searchQuery || '%'
              OR tags LIKE '%' || :searchQuery || '%'
          )
        ORDER BY version DESC, id ASC
        LIMIT :limit
        """
    )
    fun observeFilteredQuestions(
        userId: String,
        track: String,
        topic: String,
        type: String,
        difficulty: String,
        attemptedFilter: String,
        readFilter: String,
        searchQuery: String,
        limit: Int
    ): Flow<List<QuestionEntity>>

    @Query(
        """
        SELECT COUNT(*) FROM questions
        WHERE (:track = 'ALL' OR track = :track)
          AND (:topic = 'ALL' OR topic = :topic)
          AND (:type = 'ALL' OR questionType = :type)
          AND (:difficulty = 'ALL' OR difficulty = :difficulty)
          AND (
              :attemptedFilter = 'ALL'
              OR (:attemptedFilter = 'UNSEEN' AND id NOT IN (SELECT questionId FROM attempted_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE'))
              OR (:attemptedFilter = 'ATTEMPTED' AND id IN (SELECT questionId FROM attempted_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE'))
          )
          AND (
              :readFilter = 'ALL'
              OR (:readFilter = 'UNREAD' AND id NOT IN (SELECT questionId FROM read_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE'))
              OR (:readFilter = 'READ' AND id IN (SELECT questionId FROM read_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE'))
          )
          AND (
              :searchQuery = ''
              OR questionBn LIKE '%' || :searchQuery || '%'
              OR answerBn LIKE '%' || :searchQuery || '%'
              OR explanationBn LIKE '%' || :searchQuery || '%'
              OR englishFormulaOrCli LIKE '%' || :searchQuery || '%'
              OR tags LIKE '%' || :searchQuery || '%'
          )
        """
    )
    fun observeFilteredCount(
        userId: String,
        track: String,
        topic: String,
        type: String,
        difficulty: String,
        attemptedFilter: String,
        readFilter: String,
        searchQuery: String
    ): Flow<Int>

    @Query("SELECT COUNT(*) FROM questions WHERE (:track = 'ALL' OR track = :track)")
    fun observeTotalQuestionCount(track: String = "ALL"): Flow<Int>

    @Query("SELECT topic, COUNT(*) as count FROM questions WHERE (:track = 'ALL' OR track = :track) GROUP BY topic")
    fun observeTopicCounts(track: String = "ALL"): Flow<List<TopicCountRow>>

    @Query(
        """
        SELECT * FROM questions
        WHERE (:track = 'ALL' OR track = :track)
          AND (:topic = 'ALL' OR topic = :topic)
          AND (:difficulty = 'ALL' OR difficulty = :difficulty)
          AND (
              :examMode = 'MIXED'
              OR (:examMode = 'MCQ' AND (questionType = 'MCQ' OR mcqOptionsJoined != ''))
              OR (:examMode = 'WRITTEN' AND (questionType = 'WRITTEN' OR questionType = 'CALCULATION'))
              OR (:examMode = 'VIVA' AND questionType = 'VIVA')
          )
          AND id NOT IN (SELECT questionId FROM attempted_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE')
        ORDER BY RANDOM()
        LIMIT :limit
        """
    )
    suspend fun getUnattemptedExamQuestions(
        userId: String,
        track: String,
        topic: String,
        difficulty: String,
        examMode: String,
        limit: Int
    ): List<QuestionEntity>

    @Query(
        """
        SELECT COUNT(*) FROM questions
        WHERE (:track = 'ALL' OR track = :track)
          AND (:topic = 'ALL' OR topic = :topic)
          AND (:difficulty = 'ALL' OR difficulty = :difficulty)
          AND (
              :examMode = 'MIXED'
              OR (:examMode = 'MCQ' AND (questionType = 'MCQ' OR mcqOptionsJoined != ''))
              OR (:examMode = 'WRITTEN' AND (questionType = 'WRITTEN' OR questionType = 'CALCULATION'))
              OR (:examMode = 'VIVA' AND questionType = 'VIVA')
          )
          AND id NOT IN (SELECT questionId FROM attempted_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE')
        """
    )
    fun observeUnattemptedCountForExam(
        userId: String,
        track: String,
        topic: String,
        difficulty: String,
        examMode: String
    ): Flow<Int>

    @Query("SELECT questionId FROM attempted_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE'")
    fun observeAttemptedQuestionIds(userId: String): Flow<List<String>>

    @Query("SELECT * FROM attempted_questions WHERE userId = :userId")
    suspend fun getAllAttemptedOnce(userId: String): List<AttemptedQuestionEntity>

    @Query("SELECT * FROM attempted_questions WHERE userId = :userId AND syncState != 'SYNCED'")
    suspend fun getPendingAttemptedQuestions(userId: String): List<AttemptedQuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttemptedQuestions(items: List<AttemptedQuestionEntity>)

    // Per-user "পড়া হয়েছে" (Read) queries
    @Query(
        """
        SELECT * FROM read_questions
        WHERE userId = :userId
          AND syncState != 'PENDING_DELETE'
          AND (:track = 'ALL' OR track = :track)
          AND (:topic = 'ALL' OR topic = :topic)
          AND (
              :searchQuery = ''
              OR questionBn LIKE '%' || :searchQuery || '%'
              OR answerBn LIKE '%' || :searchQuery || '%'
              OR explanationBn LIKE '%' || :searchQuery || '%'
              OR englishFormulaOrCli LIKE '%' || :searchQuery || '%'
          )
        ORDER BY readAtMs DESC
        """
    )
    fun observeReadQuestions(
        userId: String,
        track: String,
        topic: String,
        searchQuery: String
    ): Flow<List<ReadQuestionEntity>>

    @Query("SELECT questionId FROM read_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE'")
    fun observeReadQuestionIds(userId: String): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM read_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE' AND (:track = 'ALL' OR track = :track)")
    fun observeReadCount(userId: String, track: String = "ALL"): Flow<Int>

    @Query("SELECT * FROM read_questions WHERE userId = :userId")
    suspend fun getAllReadOnce(userId: String): List<ReadQuestionEntity>

    @Query("SELECT * FROM read_questions WHERE userId = :userId AND syncState != 'SYNCED'")
    suspend fun getPendingReadQuestions(userId: String): List<ReadQuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadQuestions(items: List<ReadQuestionEntity>)

    @Query("UPDATE read_questions SET syncState = 'PENDING_DELETE' WHERE userId = :userId AND questionId = :questionId")
    suspend fun markReadQuestionPendingDelete(userId: String, questionId: String)

    @Query("DELETE FROM read_questions WHERE userId = :userId AND questionId = :questionId")
    suspend fun deleteReadQuestion(userId: String, questionId: String)

    // Per-user offline-first Bookmarks
    @Query("SELECT questionId FROM bookmarked_questions WHERE userId = :userId AND syncState != 'PENDING_DELETE'")
    fun observeBookmarkedIds(userId: String): Flow<List<String>>

    @Query("SELECT * FROM bookmarked_questions WHERE userId = :userId")
    suspend fun getAllBookmarksOnce(userId: String): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarked_questions WHERE userId = :userId AND syncState != 'SYNCED'")
    suspend fun getPendingBookmarks(userId: String): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmarks(items: List<BookmarkEntity>)

    @Query("UPDATE bookmarked_questions SET syncState = 'PENDING_DELETE' WHERE userId = :userId AND questionId = :questionId")
    suspend fun markBookmarkPendingDelete(userId: String, questionId: String)

    @Query("DELETE FROM bookmarked_questions WHERE userId = :userId AND questionId = :questionId")
    suspend fun deleteBookmarkPermanent(userId: String, questionId: String)

    // Per-user offline-first Exam Attempts
    @Query("SELECT * FROM exam_attempts WHERE userId = :userId AND syncState != 'PENDING_DELETE' ORDER BY completedAtMs DESC LIMIT 50")
    fun observeExamAttempts(userId: String): Flow<List<ExamAttemptEntity>>

    @Query("SELECT * FROM exam_attempts WHERE userId = :userId")
    suspend fun getAllExamAttemptsOnce(userId: String): List<ExamAttemptEntity>

    @Query("SELECT * FROM exam_attempts WHERE userId = :userId AND syncState != 'SYNCED'")
    suspend fun getPendingExamAttempts(userId: String): List<ExamAttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExamAttempts(items: List<ExamAttemptEntity>)

    @Query("UPDATE exam_attempts SET syncState = 'PENDING_DELETE' WHERE userId = :userId AND id = :attemptId")
    suspend fun markExamAttemptPendingDelete(userId: String, attemptId: String)

    @Query("DELETE FROM exam_attempts WHERE userId = :userId AND id = :attemptId")
    suspend fun deleteExamAttemptPermanent(userId: String, attemptId: String)

    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM attempted_questions WHERE userId = :userId AND syncState != 'SYNCED') +
            (SELECT COUNT(*) FROM read_questions WHERE userId = :userId AND syncState != 'SYNCED') +
            (SELECT COUNT(*) FROM bookmarked_questions WHERE userId = :userId AND syncState != 'SYNCED') +
            (SELECT COUNT(*) FROM exam_attempts WHERE userId = :userId AND syncState != 'SYNCED')
        """
    )
    fun observePendingSyncCount(userId: String): Flow<Int>

    @Query(
        """
        SELECT * FROM formulas
        WHERE (:track = 'ALL' OR track = :track)
          AND (:topic = 'ALL' OR topic = :topic)
          AND (
              :searchQuery = ''
              OR titleBn LIKE '%' || :searchQuery || '%'
              OR formulaEn LIKE '%' || :searchQuery || '%'
              OR explanationBn LIKE '%' || :searchQuery || '%'
          )
        ORDER BY id ASC
        """
    )
    fun observeFormulas(track: String, topic: String, searchQuery: String): Flow<List<FormulaEntity>>

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun getQuestionCountOnce(): Int

    @Query("SELECT COUNT(*) FROM formulas")
    suspend fun getFormulaCountOnce(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(items: List<QuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFormulas(items: List<FormulaEntity>)
}
