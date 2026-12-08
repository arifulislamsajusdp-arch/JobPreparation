package com.example

import com.example.data.local.ExamAttemptEntity
import com.example.data.local.PersistedAuthSession
import com.example.data.local.SyncStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionPersistenceTest {

    @Test
    fun `returns null while DataStore is still loading and firebaseUser is null`() {
        val resolved = resolveActiveAuthSession(
            firebaseSession = null,
            persistedSession = null
        )
        assertNull(resolved)
    }

    @Test
    fun `stays logged in after app restart or offline launch when user has not confirmed logout`() {
        val saved = PersistedAuthSession(
            isLoggedIn = true,
            uid = "user_123",
            displayName = "Ariful Islam",
            email = "ariful@gmail.com",
            photoUrl = "https://example.com/photo.png"
        )
        val resolved = resolveActiveAuthSession(
            firebaseSession = null,
            persistedSession = saved
        )
        assertNotNull(resolved)
        assertTrue(resolved!!.isLoggedIn)
        assertEquals("user_123", resolved.uid)
        assertEquals("Ariful Islam", resolved.displayName)
        assertEquals("ariful@gmail.com", resolved.email)
    }

    @Test
    fun `requires login only when persisted session is explicitly logged out and firebaseUser is null`() {
        val resolved = resolveActiveAuthSession(
            firebaseSession = null,
            persistedSession = PersistedAuthSession(isLoggedIn = false)
        )
        assertNotNull(resolved)
        assertFalse(resolved!!.isLoggedIn)
    }

    @Test
    fun `merges live firebase session with fallback persisted metadata`() {
        val live = PersistedAuthSession(
            isLoggedIn = true,
            uid = "user_123",
            displayName = "",
            email = "ariful@gmail.com",
            photoUrl = ""
        )
        val saved = PersistedAuthSession(
            isLoggedIn = true,
            uid = "user_123",
            displayName = "Ariful Islam",
            email = "ariful@gmail.com",
            photoUrl = "https://example.com/photo.png"
        )
        val resolved = resolveActiveAuthSession(live, saved)
        assertNotNull(resolved)
        assertTrue(resolved!!.isLoggedIn)
        assertEquals("Ariful Islam", resolved.displayName)
        assertEquals("https://example.com/photo.png", resolved.photoUrl)
    }

    @Test
    fun `exam attempt entity round-trips topic breakdown without org json stubs`() {
        val breakdown = mapOf("OSI" to 85, "MS_EXCEL" to 92, "SUBNETTING" to 70)
        val encoded = ExamAttemptEntity.encodeTopicBreakdown(breakdown)
        val decoded = ExamAttemptEntity.decodeTopicBreakdown(encoded)
        assertEquals(breakdown, decoded)

        val entity = ExamAttemptEntity(
            id = "att_offline_101",
            userId = "user_123",
            topicFilter = "ALL",
            difficultyFilter = "MEDIUM",
            examMode = "MIXED",
            totalQuestions = 1000,
            correctCount = 860,
            scorePercent = 86,
            durationSeconds = 945,
            topicBreakdownEncoded = encoded,
            completedAtMs = 1_750_000_000_000L,
            syncState = SyncStatus.PENDING_UPSERT
        )
        val remoteModel = entity.toExamAttempt()
        assertEquals("att_offline_101", remoteModel.id)
        assertEquals("user_123", remoteModel.userId)
        assertEquals(86L, remoteModel.scorePercent)
        assertEquals(85L, remoteModel.topicBreakdown["OSI"])
        assertEquals(92L, remoteModel.topicBreakdown["MS_EXCEL"])
        assertNotNull(remoteModel.completedAt)
    }
}
