package com.smokingtracker.data.manager

import com.smokingtracker.data.manager.GitHubUpdateManager.UpdateError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection

class GitHubUpdateManagerTest {

    private val manager = GitHubUpdateManager()

    @Test
    fun `mapHttpError returns typed UpdateError variants`() {
        assertEquals(UpdateError.RateLimitExceeded, manager.mapHttpError(429, null))
        assertEquals(UpdateError.RateLimitExceeded, manager.mapHttpError(HttpURLConnection.HTTP_FORBIDDEN, "0"))
        assertEquals(UpdateError.AccessForbidden(403), manager.mapHttpError(HttpURLConnection.HTTP_FORBIDDEN, "42"))
        assertEquals(UpdateError.HttpError(500), manager.mapHttpError(500, null))
        assertEquals(UpdateError.HttpError(404), manager.mapHttpError(404, null))
    }

    @Test
    fun `isNewerVersion compares SemVer tags accurately`() {
        assertTrue(manager.isNewerVersion("v3.0.1", "3.0.0"))
        assertTrue(manager.isNewerVersion("3.1.0", "3.0.9"))
        assertTrue(manager.isNewerVersion("3.0.0", "3.0.0-beta.1"))
        assertFalse(manager.isNewerVersion("3.0.0", "3.0.0"))
        assertFalse(manager.isNewerVersion("2.9.9", "3.0.0"))
        assertFalse(manager.isNewerVersion("invalid", "3.0.0"))
    }
}
