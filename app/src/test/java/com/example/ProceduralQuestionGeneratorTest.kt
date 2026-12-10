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
        assertEquals(80_000L, deck.totalCount)
        assertEquals(50_000L, deck.writtenStartIndex)
        assertEquals(60_000L, deck.vivaStartIndex)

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

    @Test
    fun virtualExamDeckAndBankSupportTwoBillionPerTrackOffline() {
        val sixBillionDeck = com.example.domain.VirtualExamDeck(
            seed = 2026L,
            trackFilter = "ALL",
            topicFilter = "ALL",
            difficultyFilter = "ALL",
            mcqCount = 2_000_000_000,
            writtenCount = 2_000_000_000,
            vivaCount = 2_000_000_000
        )
        assertEquals(6_000_000_000L, sixBillionDeck.totalCount)
        assertEquals(2_000_000_000L, sixBillionDeck.writtenStartIndex)
        assertEquals(4_000_000_000L, sixBillionDeck.vivaStartIndex)

        val firstMcq = sixBillionDeck.questionAt(0L)
        assertEquals(QuestionType.MCQ.key, firstMcq.questionType)
        assertTrue(sixBillionDeck.isMcqSlot(0L))

        val lastMcq = sixBillionDeck.questionAt(1_999_999_999L)
        assertEquals(QuestionType.MCQ.key, lastMcq.questionType)
        assertTrue(sixBillionDeck.isMcqSlot(1_999_999_999L))

        val lastViva = sixBillionDeck.questionAt(5_999_999_999L)
        assertEquals(QuestionType.VIVA.key, lastViva.questionType)
        assertFalse(sixBillionDeck.isMcqSlot(5_999_999_999L))

        val highBankQuestion = ProceduralQuestionGenerator.generateIndexedQuestion(
            id = "vbank_op_1999999999",
            trackFilter = "OPERATOR",
            topicFilter = "ALL",
            difficultyFilter = "ALL",
            forcedTypeKey = "ALL",
            seed = 123456L,
            index = 1_999_999_999L
        )
        assertTrue(highBankQuestion.questionBn.isNotBlank())
        assertTrue(highBankQuestion.answerBn.isNotBlank())
        assertTrue(highBankQuestion.questionType in listOf(
            QuestionType.MCQ.key,
            QuestionType.WRITTEN.key,
            QuestionType.CALCULATION.key,
            QuestionType.VIVA.key
        ))
    }

    @Test
    fun protocolPortsSeedAndGeneratorCoverTelnetTcpUdpAndMultiPortProtocols() {
        val seedItems = com.example.data.local.SeedProtocolPortsQuestions.items
        assertTrue(seedItems.size >= 20)
        val combinedText = seedItems.joinToString("\n") {
            "${it.questionBn} ${it.answerBn} ${it.englishFormulaOrCli} ${it.keywordsEnOrBn}"
        }.lowercase()

        listOf(
            "telnet", "23", "ssh", "22", "ftp", "20", "21",
            "smtp", "25", "465", "587", "dns", "53", "dhcp", "67", "68",
            "snmp", "161", "162", "pop3", "110", "995", "imap", "143", "993",
            "ldap", "389", "636", "kerberos", "88", "464", "smb", "445",
            "radius", "1812", "1813", "tacacs+", "49", "ike", "500", "4500",
            "rdp", "3389", "syslog", "514", "6514", "sip", "5060", "5061",
            "tcp", "udp"
        ).forEach { token ->
            assertTrue("Missing expected protocol/port token '$token' in SeedProtocolPortsQuestions", combinedText.contains(token))
        }

        seedItems.forEach { q ->
            val opts = q.optionsList()
            assertTrue("Expected >= 2 options for ${q.id}", opts.size >= 2)
            assertTrue("Invalid correctOptionIndex for ${q.id}", q.correctOptionIndex in opts.indices)
            assertTrue("Blank answer for ${q.id}", q.answerBn.isNotBlank())
        }

        val generatedProtocolText = (0L until 250L).joinToString("\n") { idx ->
            val q = ProceduralQuestionGenerator.generateIndexedQuestion(
                id = "test_proto_$idx",
                trackFilter = "NETWORKING",
                topicFilter = NetTopic.PROTOCOLS.key,
                difficultyFilter = "ALL",
                forcedTypeKey = "ALL",
                seed = 777L,
                index = idx
            )
            "${q.questionBn} ${q.answerBn} ${q.englishFormulaOrCli}"
        }.lowercase()
        assertTrue(generatedProtocolText.contains("telnet"))
        assertTrue(generatedProtocolText.contains("23"))
        assertTrue(generatedProtocolText.contains("161"))
        assertTrue(generatedProtocolText.contains("587"))
    }

    @Test
    fun granularNetworkingSeedAndGeneratorCoverTinyToAdvancedTopics() {
        val granularSeeds = com.example.data.local.SeedNetworkingGranularQuestions.items
        assertTrue(granularSeeds.size >= 22)

        val networkingTopics = NetTopic.topicsForTrack("NETWORKING")
        assertEquals(10, networkingTopics.size)

        networkingTopics.forEach { topic ->
            val hasSeed = granularSeeds.any { it.topic == topic.key }
            assertTrue("Expected granular curated questions for topic ${topic.key}", hasSeed)
        }

        granularSeeds.forEach { q ->
            val opts = q.optionsList()
            assertTrue("Expected >= 2 options for ${q.id}", opts.size >= 2)
            assertTrue("Invalid correctOptionIndex for ${q.id}", q.correctOptionIndex in opts.indices)
            assertTrue("Blank answer for ${q.id}", q.answerBn.isNotBlank())
        }

        val combinedGranular = granularSeeds.joinToString("\n") {
            "${it.questionBn} ${it.answerBn} ${it.englishFormulaOrCli} ${it.keywordsEnOrBn}"
        }.lowercase()
        listOf(
            "mac", "oui", "rj45", "t568b", "cat6a", "sfp+", "full-duplex", "csma/ca",
            "ethernet", "jumbo", "fcs", "anycast", "12.5 mb/s", "ttl", "fe80", "ndp",
            "time_wait", "icmp", "apipa", "cgnat", "supernetting", "longest prefix match",
            "split horizon", "router id", "route reflector", "hsrp", "cam", "native vlan",
            "bpdu guard", "garp", "ip helper-address", "ptr", "401", "502", "cia", "sha-256",
            "dai", "dhcp snooping", "zero trust", "capwap", "vxlan", "flushdns", "startup-config",
            "jitter", "wireshark", "iperf3"
        ).forEach { keyword ->
            assertTrue("Missing granular networking concept '$keyword'", combinedGranular.contains(keyword))
        }
    }
}

