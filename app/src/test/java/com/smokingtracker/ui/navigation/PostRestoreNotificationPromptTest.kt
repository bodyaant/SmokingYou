package com.smokingtracker.ui.navigation

import com.smokingtracker.BackupRestoreUiState
import com.smokingtracker.notification.NotificationAccessState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PostRestoreNotificationPromptTest {

    @Test
    fun `shouldShowPostRestoreNotificationDialog enforces awaiting flag and settings idle gate`() {
        val idle = BackupRestoreUiState.Idle
        val loading = BackupRestoreUiState.Loading
        val done = BackupRestoreUiState.Done()
        val error = BackupRestoreUiState.Error("boom")

        assertFalse(shouldShowPostRestoreNotificationDialog(true, true, true, idle))
        assertFalse(shouldShowPostRestoreNotificationDialog(false, false, false, idle))

        assertTrue(shouldShowPostRestoreNotificationDialog(false, true, false, loading))
        assertTrue(shouldShowPostRestoreNotificationDialog(false, true, false, done))
        assertTrue(shouldShowPostRestoreNotificationDialog(false, true, false, error))

        assertTrue(shouldShowPostRestoreNotificationDialog(false, false, true, idle))
        assertFalse(shouldShowPostRestoreNotificationDialog(false, false, true, loading))
        assertFalse(shouldShowPostRestoreNotificationDialog(false, false, true, done))
        assertFalse(shouldShowPostRestoreNotificationDialog(false, false, true, error))
    }

    @Test
    fun `resolvePostRestoreConfirmAction handles all access states and runtime dialog eligibility`() {
        for (isTiramisu in listOf(false, true)) {
            for (canShow in listOf(false, true)) {
                assertEquals(
                    PostRestoreConfirmAction.ENABLE_DIRECTLY,
                    resolvePostRestoreConfirmAction(NotificationAccessState.GRANTED, isTiramisu, canShow),
                )
                assertEquals(
                    PostRestoreConfirmAction.OPEN_SYSTEM_SETTINGS,
                    resolvePostRestoreConfirmAction(NotificationAccessState.APP_NOTIFICATIONS_DISABLED, isTiramisu, canShow),
                )
                assertEquals(
                    PostRestoreConfirmAction.OPEN_SYSTEM_SETTINGS,
                    resolvePostRestoreConfirmAction(NotificationAccessState.CHANNEL_DISABLED, isTiramisu, canShow),
                )
            }
        }

        assertEquals(
            PostRestoreConfirmAction.REQUEST_RUNTIME_PERMISSION,
            resolvePostRestoreConfirmAction(
                accessState = NotificationAccessState.RUNTIME_PERMISSION_REQUIRED,
                isTiramisuOrAbove = true,
                canShowRuntimeDialog = true,
            ),
        )
        assertEquals(
            PostRestoreConfirmAction.OPEN_SYSTEM_SETTINGS,
            resolvePostRestoreConfirmAction(
                accessState = NotificationAccessState.RUNTIME_PERMISSION_REQUIRED,
                isTiramisuOrAbove = true,
                canShowRuntimeDialog = false,
            ),
        )
        assertEquals(
            PostRestoreConfirmAction.OPEN_SYSTEM_SETTINGS,
            resolvePostRestoreConfirmAction(
                accessState = NotificationAccessState.RUNTIME_PERMISSION_REQUIRED,
                isTiramisuOrAbove = false,
                canShowRuntimeDialog = true,
            ),
        )
    }

    @Test
    fun `resolvePostRestoreResumeEffect covers all five resume branches`() {
        assertEquals(
            PostRestoreResumeEffect.CLEAR_AWAITING_AND_ENABLE,
            resolvePostRestoreResumeEffect(
                awaitingSystemSettings = true,
                isDialogVisible = false,
                ongoingNotificationEnabled = false,
                accessState = NotificationAccessState.GRANTED,
            ),
        )
        assertEquals(
            PostRestoreResumeEffect.CLEAR_AWAITING_ONLY,
            resolvePostRestoreResumeEffect(
                awaitingSystemSettings = true,
                isDialogVisible = true,
                ongoingNotificationEnabled = true,
                accessState = NotificationAccessState.CHANNEL_DISABLED,
            ),
        )
        assertEquals(
            PostRestoreResumeEffect.ENABLE_RESTORED,
            resolvePostRestoreResumeEffect(
                awaitingSystemSettings = false,
                isDialogVisible = true,
                ongoingNotificationEnabled = true,
                accessState = NotificationAccessState.GRANTED,
            ),
        )
        assertEquals(
            PostRestoreResumeEffect.REFRESH_ONGOING,
            resolvePostRestoreResumeEffect(
                awaitingSystemSettings = false,
                isDialogVisible = false,
                ongoingNotificationEnabled = true,
                accessState = NotificationAccessState.GRANTED,
            ),
        )
        assertEquals(
            PostRestoreResumeEffect.NONE,
            resolvePostRestoreResumeEffect(
                awaitingSystemSettings = false,
                isDialogVisible = false,
                ongoingNotificationEnabled = false,
                accessState = NotificationAccessState.GRANTED,
            ),
        )
        assertEquals(
            PostRestoreResumeEffect.NONE,
            resolvePostRestoreResumeEffect(
                awaitingSystemSettings = false,
                isDialogVisible = true,
                ongoingNotificationEnabled = true,
                accessState = NotificationAccessState.APP_NOTIFICATIONS_DISABLED,
            ),
        )
    }
}
