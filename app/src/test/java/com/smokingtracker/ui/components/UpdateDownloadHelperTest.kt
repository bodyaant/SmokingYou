package com.smokingtracker.ui.components

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UpdateDownloadHelperTest {

    @Test
    fun `allows official github https hosts`() {
        assertTrue(
            UpdateDownloadHelper.isAllowedUpdateUrl(
                "https://github.com/user/repo/releases/download/v1.0/app.apk",
            ),
        )
        assertTrue(
            UpdateDownloadHelper.isAllowedUpdateUrl(
                "https://api.github.com/repos/user/repo/releases/latest",
            ),
        )
        assertTrue(
            UpdateDownloadHelper.isAllowedUpdateUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/app.apk",
            ),
        )
        assertTrue(
            UpdateDownloadHelper.isAllowedUpdateUrl(
                "https://githubusercontent.com/user/repo/main/app.apk",
            ),
        )
    }

    @Test
    fun `rejects non-https, invalid schemes, lookalike domains, and blank urls`() {
        assertFalse(UpdateDownloadHelper.isAllowedUpdateUrl("http://github.com/user/repo"))
        assertFalse(UpdateDownloadHelper.isAllowedUpdateUrl("javascript:alert(1)"))
        assertFalse(UpdateDownloadHelper.isAllowedUpdateUrl("file:///etc/passwd"))
        assertFalse(UpdateDownloadHelper.isAllowedUpdateUrl("https://evilgithub.com/app.apk"))
        assertFalse(UpdateDownloadHelper.isAllowedUpdateUrl("https://github.com.evil.com/app.apk"))
        assertFalse(UpdateDownloadHelper.isAllowedUpdateUrl(null))
        assertFalse(UpdateDownloadHelper.isAllowedUpdateUrl(""))
        assertFalse(UpdateDownloadHelper.isAllowedUpdateUrl("   "))
    }
}
