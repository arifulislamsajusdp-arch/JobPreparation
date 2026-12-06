package com.example

import com.example.data.local.PersistedAuthSession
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
    fun `stays logged in after app restart or phone refresh when user has not confirmed logout`() {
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
}
