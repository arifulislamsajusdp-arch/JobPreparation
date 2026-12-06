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
        WHERE (:topic = 'ALL' OR topic = :topic)
          AND (:type = 'ALL' OR questionType = :type)
          AND (:difficulty = 'ALL' OR difficulty = :difficulty)
          AND (
              :attemptedFilter = 'ALL'
              OR (:attemptedFilter = 'UNSEEN' AND id NOT IN (SELECT questionId FROM attempted_questions))
              OR (:attemptedFilter = 'ATTEMPTED' AND id IN (SELECT questionId FROM attempted_questions))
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
        topic: String,
        type: String,
        difficulty: String,
        attemptedFilter: String,
        searchQuery: String,
        limit: Int
    ): Flow<List<QuestionEntity>>

    @Query(
        """
        SELECT COUNT(*) FROM questions
        WHERE (:topic = 'ALL' OR topic = :topic)
          AND (:type = 'ALL' OR questionType = :type)
          AND (:difficulty = 'ALL' OR difficulty = :difficulty)
          AND (
              :attemptedFilter = 'ALL'
              OR (:attemptedFilter = 'UNSEEN' AND id NOT IN (SELECT questionId FROM attempted_questions))
              OR (:attemptedFilter = 'ATTEMPTED' AND id IN (SELECT questionId FROM attempted_questions))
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
        topic: String,
        type: String,
        difficulty: String,
        attemptedFilter: String,
        searchQuery: String
    ): Flow<Int>

    @Query("SELECT COUNT(*) FROM questions")
    fun observeTotalQuestionCount(): Flow<Int>

    @Query("SELECT topic, COUNT(*) as count FROM questions GROUP BY topic")
    fun observeTopicCounts(): Flow<List<TopicCountRow>>

    @Query(
        """
        SELECT * FROM questions
        WHERE (:topic = 'ALL' OR topic = :topic)
          AND (:difficulty = 'ALL' OR difficulty = :difficulty)
          AND (
              :examMode = 'MIXED'
              OR (:examMode = 'MCQ' AND (questionType = 'MCQ' OR mcqOptionsJoined != ''))
              OR (:examMode = 'WRITTEN' AND (questionType = 'WRITTEN' OR questionType = 'CALCULATION'))
              OR (:examMode = 'VIVA' AND questionType = 'VIVA')
          )
          AND id NOT IN (SELECT questionId FROM attempted_questions)
        ORDER BY RANDOM()
        LIMIT :limit
        """
    )
    suspend fun getUnattemptedExamQuestions(
        topic: String,
        difficulty: String,
        examMode: String,
        limit: Int
    ): List<QuestionEntity>

    @Query(
        """
        SELECT COUNT(*) FROM questions
        WHERE (:topic = 'ALL' OR topic = :topic)
          AND (:difficulty = 'ALL' OR difficulty = :difficulty)
          AND (
              :examMode = 'MIXED'
              OR (:examMode = 'MCQ' AND (questionType = 'MCQ' OR mcqOptionsJoined != ''))
              OR (:examMode = 'WRITTEN' AND (questionType = 'WRITTEN' OR questionType = 'CALCULATION'))
              OR (:examMode = 'VIVA' AND questionType = 'VIVA')
          )
          AND id NOT IN (SELECT questionId FROM attempted_questions)
        """
    )
    fun observeUnattemptedCountForExam(
        topic: String,
        difficulty: String,
        examMode: String
    ): Flow<Int>

    @Query("SELECT questionId FROM attempted_questions")
    fun observeAttemptedQuestionIds(): Flow<List<String>>

    @Query("SELECT * FROM attempted_questions")
    suspend fun getAllAttemptedOnce(): List<AttemptedQuestionEntity>

    @Query("SELECT questionBn FROM questions")
    suspend fun getAllQuestionPromptsOnce(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttemptedQuestions(items: List<AttemptedQuestionEntity>)

    @Query(
        """
        SELECT * FROM formulas
        WHERE (:topic = 'ALL' OR topic = :topic)
          AND (
              :searchQuery = ''
              OR titleBn LIKE '%' || :searchQuery || '%'
              OR formulaEn LIKE '%' || :searchQuery || '%'
              OR explanationBn LIKE '%' || :searchQuery || '%'
          )
        ORDER BY id ASC
        """
    )
    fun observeFormulas(topic: String, searchQuery: String): Flow<List<FormulaEntity>>

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun getQuestionCountOnce(): Int

    @Query("SELECT COUNT(*) FROM formulas")
    suspend fun getFormulaCountOnce(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(items: List<QuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFormulas(items: List<FormulaEntity>)
}
