package com.example

import com.example.data.local.Difficulty
import com.example.data.local.QuestionEntity
import com.example.data.local.QuestionType
import com.example.data.remote.ExamAttempt
import com.example.domain.HybridAnswerGrader
import com.example.domain.OfflineAiUnavailableException
import com.example.domain.SkillLevelCalculator
import kotlinx.coroutines.runBlocking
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

    @Test
    fun `written rubric awards scaled 0 to 10 marks with formula and shortcut matching`() {
        val strong = SkillLevelCalculator.evaluateWrittenRubric(
            userAnswer = "Excel-এ =VLOOKUP(A2, B2:D10, 2, FALSE) ব্যবহার করে lookup value দিয়ে কলাম থেকে ডেটা খুঁজে বের করা হয়।",
            keywords = listOf("vlookup", "lookup"),
            officialAnswer = "VLOOKUP ফর্মুলা দিয়ে টেবিলের প্রথম কলাম থেকে ডেটা খোঁজা হয়।",
            formulaOrCli = "=VLOOKUP(A2, B2:D10, 2, FALSE)"
        )
        assertTrue(strong.scoreOutOf10 >= 6)
        assertTrue(strong.isCorrect)

        val shortcutMatch = SkillLevelCalculator.evaluateWrittenRubric(
            userAnswer = "Ctrl+B এবং F4 চাপলে কাজ হয়",
            keywords = emptyList(),
            officialAnswer = "বোল্ড ও রিপিট শর্টকাট",
            formulaOrCli = "Ctrl + B | F4"
        )
        assertTrue(shortcutMatch.scoreOutOf10 >= 5)
        assertTrue(shortcutMatch.isCorrect)

        val empty = SkillLevelCalculator.evaluateWrittenRubric(
            userAnswer = "",
            keywords = listOf("vlookup"),
            officialAnswer = "VLOOKUP ফর্মুলা"
        )
        assertEquals(0, empty.scoreOutOf10)
        assertFalse(empty.isCorrect)
    }

    @Test
    fun `hybrid grader skips network AI immediately when offline without hanging`() = runBlocking {
        val offlineGrader = HybridAnswerGrader(isOnlineProvider = { false })
        val question = QuestionEntity(
            id = "q_offline_1",
            topic = "SUBNETTING",
            questionType = QuestionType.WRITTEN.key,
            difficulty = Difficulty.MEDIUM.key,
            questionBn = "/26 সাবনেটের সাবনেট মাস্ক কত এবং কয়টি ব্যবহারযোগ্য হোস্ট পাওয়া যায়?",
            answerBn = "সাবনেট মাস্ক 255.255.255.192 এবং ব্যবহারযোগ্য হোস্ট 62টি।",
            explanationBn = "2^6 - 2 = 62",
            englishFormulaOrCli = "255.255.255.192 | Hosts = 62",
            mcqOptionsJoined = "",
            correctOptionIndex = 0,
            keywordsEnOrBn = "255.255.255.192,62,host",
            tags = "subnet",
            version = 1
        )

        val instant = offlineGrader.evaluateInstant(
            question,
            "সাবনেট মাস্ক 255.255.255.192 এবং ব্যবহারযোগ্য host সংখ্যা 62 টি।"
        )
        assertFalse(instant.gradedByAi)
        assertTrue(instant.scoreOutOf10 >= 6)
        assertTrue(instant.isCorrect)

        val startMs = System.currentTimeMillis()
        val aiRes = offlineGrader.evaluateWithAi(question, "255.255.255.192 এবং 62")
        val elapsedMs = System.currentTimeMillis() - startMs

        assertTrue(aiRes.isFailure)
        assertTrue(aiRes.exceptionOrNull() is OfflineAiUnavailableException)
        assertTrue("Expected instant offline failure, took ${elapsedMs}ms", elapsedMs < 1000L)
    }
}
