package com.example

import com.example.data.sync.GitHubSyncService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubSyncServiceTest {

    private val service = GitHubSyncService()

    @Test
    fun normalizeRepoSlugAcceptsSlugAndFullHttpsUrl() {
        assertEquals("ariful/NetViva-Pro", service.normalizeRepoSlug("ariful/NetViva-Pro").getOrNull())
        assertEquals(
            "ariful/NetViva-Pro",
            service.normalizeRepoSlug("https://github.com/ariful/NetViva-Pro").getOrNull()
        )
        assertEquals(
            "ariful/NetViva-Pro",
            service.normalizeRepoSlug("https://github.com/ariful/NetViva-Pro.git").getOrNull()
        )
    }

    @Test
    fun normalizeRepoSlugRejectsUnsafeOrMalformedInputs() {
        assertTrue(service.normalizeRepoSlug("").isFailure)
        assertTrue(service.normalizeRepoSlug("just-one-segment").isFailure)
        assertTrue(service.normalizeRepoSlug("https://evil.example.com/a/b").isFailure)
        assertTrue(service.normalizeRepoSlug("http://github.com/a/b").isFailure)
    }

    @Test
    fun semanticVersionComparisonHandlesVPrefixAndPatchUpdates() {
        assertTrue(GitHubSyncService.compareSemanticVersions("v1.0.1", "1.0") > 0)
        assertTrue(GitHubSyncService.compareSemanticVersions("v1.1.0", "1.0") > 0)
        assertTrue(GitHubSyncService.compareSemanticVersions("2.0", "1.9.9") > 0)
        assertEquals(0, GitHubSyncService.compareSemanticVersions("v1.0.0", "1.0"))
        assertTrue(GitHubSyncService.compareSemanticVersions("v1.0", "1.1") < 0)
    }

    @Test
    fun defaultRawJsonUrlAndReleasesPagePointToExpectedEndpoints() {
        val url = service.defaultRawJsonUrlForRepo("ariful/NetViva-Pro")
        assertEquals(
            "https://raw.githubusercontent.com/ariful/NetViva-Pro/main/docs/questions_sync_template.json",
            url
        )
        assertTrue(service.validateGitHubRawUrl(url).isSuccess)
        assertEquals(
            "https://github.com/ariful/NetViva-Pro/releases/latest",
            service.releasesPageUrlForRepo("ariful/NetViva-Pro")
        )
    }
}
