package com.example

import com.example.data.remote.ExamAttempt
import com.example.domain.SkillLevelCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkillLevelCalculatorTest {

    @Test
    fun `level progresses from 1 to 5 based on average score`() {
        assertEquals(1, SkillLevelCalculator.fromAttempts(emptyList()).levelNumber)
        assertEquals(2, SkillLevelCalculator.fromScore(45).levelNumber)
        assertEquals(3, SkillLevelCalculator.fromScore(65).levelNumber)
        assertEquals(4, SkillLevelCalculator.fromScore(80).levelNumber)
        assertEquals(5, SkillLevelCalculator.fromScore(95).levelNumber)

        val attempts = listOf(
            ExamAttempt(scorePercent = 80L),
            ExamAttempt(scorePercent = 100L)
        )
        val combined = SkillLevelCalculator.fromAttempts(attempts)
        assertEquals(5, combined.levelNumber)
        assertEquals(90, combined.avgScore)
        assertEquals(2, combined.totalExams)
    }

    @Test
    fun `written answer evaluator checks keywords accurately`() {
        val keywords = listOf("ospf", "link-state", "dijkstra", "spf")
        assertTrue(
            SkillLevelCalculator.evaluateWrittenAnswer(
                userAnswer = "OSPF একটি link-state প্রোটোকল যা Dijkstra অ্যালগরিদম ব্যবহার করে।",
                keywords = keywords,
                officialAnswer = ""
            )
        )
        assertFalse(
            SkillLevelCalculator.evaluateWrittenAnswer(
                userAnswer = "আমি জানি না",
                keywords = keywords,
                officialAnswer = ""
            )
        )
    }
}
