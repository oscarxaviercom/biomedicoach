package com.coachbiomedico.app.data.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateManagerTest {

    @Test
    fun `detects newer semantic versions correctly`() {
        assertTrue(GitHubUpdateManager.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(GitHubUpdateManager.isNewerVersion("1.2.0", "1.1.9"))
        assertTrue(GitHubUpdateManager.isNewerVersion("v2.0.0", "1.9.9"))
        assertFalse(GitHubUpdateManager.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(GitHubUpdateManager.isNewerVersion("v0.9.9", "1.0.0"))
    }
}
