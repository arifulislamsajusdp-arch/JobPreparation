package com.example

import com.example.data.local.Difficulty
import com.example.data.local.NetTopic
import com.example.data.local.QuestionType
import com.example.domain.ProceduralQuestionGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ProceduralQuestionGeneratorTest {

    @Test
    fun generatesRequestedCountWithUniqueIdsAndPromptsAcrossAllTopics() {
        val batch = ProceduralQuestionGenerator.generateUniqueQuestions(
            count = 20,
            topicFilter = "ALL",
            difficultyFilter = "ALL",
            examMode = "MIXED",
            existingPrompts = emptySet(),
            rng = Random(42L)
        )

        assertEquals(20, batch.size)
        assertEquals(20, batch.map { it.id }.distinct().size)
        assertEquals(20, batch.map { it.questionBn }.distinct().size)
        batch.forEach { q ->
            assertTrue("questionBn blank for ${q.id}", q.questionBn.isNotBlank())
            assertTrue("answerBn blank for ${q.id}", q.answerBn.isNotBlank())
            assertTrue("explanationBn blank for ${q.id}", q.explanationBn.isNotBlank())
            assertTrue("Auto-Generated tag missing for ${q.id}", q.tags.contains("Auto-Generated"))
        }
    }

    @Test
    fun mcqModeProducesValidOptionsAndCorrectIndexForEveryTopic() {
        NetTopic.entries.forEachIndexed { idx, topic ->
            val questions = ProceduralQuestionGenerator.generateUniqueQuestions(
                count = 5,
                topicFilter = topic.key,
                difficultyFilter = Difficulty.MEDIUM.key,
                examMode = QuestionType.MCQ.key,
                existingPrompts = emptySet(),
                rng = Random(100L + idx)
            )

            assertTrue("Expected generated questions for ${topic.key}", questions.isNotEmpty())
            questions.forEach { q ->
                assertEquals(topic.key, q.topic)
                assertEquals(QuestionType.MCQ.key, q.questionType)
                val opts = q.optionsList()
                assertTrue("MCQ must have >= 2 options for ${q.id}", opts.size >= 2)
                assertTrue(
                    "correctOptionIndex (${q.correctOptionIndex}) out of bounds (${opts.size}) for ${q.id}",
                    q.correctOptionIndex in opts.indices
                )
                assertEquals("Options must be distinct for ${q.id}", opts.distinct().size, opts.size)
            }
        }
    }

    @Test
    fun writtenAndVivaModesRespectQuestionTypeFilters() {
        val written = ProceduralQuestionGenerator.generateUniqueQuestions(
            count = 10,
            topicFilter = NetTopic.SUBNETTING.key,
            difficultyFilter = "ALL",
            examMode = "WRITTEN",
            rng = Random(7L)
        )
        assertEquals(10, written.size)
        written.forEach { q ->
            assertTrue(
                q.questionType == QuestionType.WRITTEN.key || q.questionType == QuestionType.CALCULATION.key
            )
            assertTrue(q.answerBn.isNotBlank())
        }

        val viva = ProceduralQuestionGenerator.generateUniqueQuestions(
            count = 10,
            topicFilter = NetTopic.ROUTING.key,
            difficultyFilter = Difficulty.HARD.key,
            examMode = "VIVA",
            rng = Random(9L)
        )
        assertEquals(10, viva.size)
        viva.forEach { q ->
            assertEquals(QuestionType.VIVA.key, q.questionType)
            assertEquals(Difficulty.HARD.key, q.difficulty)
            assertTrue(q.answerBn.isNotBlank())
        }
    }

    @Test
    fun avoidsExistingPromptsWhenGeneratingSecondBatch() {
        val firstBatch = ProceduralQuestionGenerator.generateUniqueQuestions(
            count = 15,
            topicFilter = NetTopic.SUBNETTING.key,
            difficultyFilter = "ALL",
            examMode = "MCQ",
            existingPrompts = emptySet(),
            rng = Random(1234L)
        )
        val existing = firstBatch.map { it.questionBn }.toSet()

        val secondBatch = ProceduralQuestionGenerator.generateUniqueQuestions(
            count = 15,
            topicFilter = NetTopic.SUBNETTING.key,
            difficultyFilter = "ALL",
            examMode = "MCQ",
            existingPrompts = existing,
            rng = Random(5678L)
        )

        assertEquals(15, secondBatch.size)
        secondBatch.forEach { q ->
            assertFalse("Duplicate prompt generated: ${q.questionBn}", q.questionBn in existing)
        }
    }

    @Test
    fun virtualExamDeckSupportsEightyThousandQuestionsInO1Memory() {
        val deck = com.example.domain.VirtualExamDeck(
            seed = 999L,
            trackFilter = "ALL",
            topicFilter = "ALL",
            difficultyFilter = "ALL",
            mcqCount = 50_000,
            writtenCount = 10_000,
            vivaCount = 20_000
        )
        assertEquals(80_000, deck.totalCount)
        assertEquals(50_000, deck.writtenStartIndex)
        assertEquals(60_000, deck.vivaStartIndex)

        val mcqSample = deck.questionAt(12_345)
        assertEquals(QuestionType.MCQ.key, mcqSample.questionType)
        assertTrue(mcqSample.optionsList().size >= 2)
        assertTrue(deck.isMcqSlot(12_345))

        val writtenSample = deck.questionAt(55_000)
        assertTrue(
            writtenSample.questionType == QuestionType.WRITTEN.key ||
                writtenSample.questionType == QuestionType.CALCULATION.key
        )
        assertFalse(deck.isMcqSlot(55_000))

        val vivaSample = deck.questionAt(79_999)
        assertEquals(QuestionType.VIVA.key, vivaSample.questionType)
        assertFalse(deck.isMcqSlot(79_999))
    }
}

