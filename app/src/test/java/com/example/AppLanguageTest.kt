package com.example

import com.example.data.local.Difficulty
import com.example.data.local.NetTopic
import com.example.data.local.QuestionType
import com.example.domain.SkillLevelCalculator
import com.example.domain.SubnetCalculator
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.tr
import com.example.ui.viewmodel.ExamMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLanguageTest {

    @Test
    fun `fromCode resolves BN and EN with BN default fallback`() {
        assertEquals(AppLanguage.BN, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.BN, AppLanguage.fromCode("bn"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("EN"))
        assertEquals(AppLanguage.BN, AppLanguage.fromCode("unknown"))
    }

    @Test
    fun `toggled switches cleanly between BN and EN`() {
        assertEquals(AppLanguage.EN, AppLanguage.BN.toggled())
        assertEquals(AppLanguage.BN, AppLanguage.EN.toggled())
    }

    @Test
    fun `tr selects matching language text`() {
        assertEquals("বাংলা", tr(AppLanguage.BN, "বাংলা", "English"))
        assertEquals("English", tr(AppLanguage.EN, "বাংলা", "English"))
    }

    @Test
    fun `domain models provide English and Bengali labels`() {
        assertTrue(NetTopic.SUBNETTING.label(AppLanguage.EN).contains("Subnetting"))
        assertTrue(NetTopic.SUBNETTING.label(AppLanguage.BN).contains("সাবনেটিং"))

        assertEquals("MCQ Quiz", QuestionType.MCQ.label(AppLanguage.EN))
        assertEquals("Written", QuestionType.WRITTEN.label(AppLanguage.EN))
        assertEquals("Viva", QuestionType.VIVA.label(AppLanguage.EN))

        assertEquals("Medium", Difficulty.MEDIUM.label(AppLanguage.EN))
        assertEquals("All Types (Mixed)", ExamMode.MIXED.label(AppLanguage.EN))
        assertEquals("A+ (Outstanding)", SkillLevelCalculator.gradeLabel(95, AppLanguage.EN))

        val invalidSubnet = SubnetCalculator.calculate("invalid", 24)
        val enErr = invalidSubnet.errorMessage(AppLanguage.EN)
        assertNotNull(enErr)
        assertTrue(enErr!!.contains("IPv4"))
    }
}
