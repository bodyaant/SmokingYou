package com.smokingtracker.ui.notifications

import com.smokingtracker.notification.NotificationAccessState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NotificationSettingsLogicTest {

    @Test
    fun `resolveNotificationAccessRequestAction covers full permission matrix`() {
        for (isTiramisu in listOf(false, true)) {
            for (canShow in listOf(false, true)) {
                assertEquals(
                    NotificationAccessRequestAction.ENABLE_DIRECTLY,
                    resolveNotificationAccessRequestAction(
                        accessState = NotificationAccessState.GRANTED,
                        isTiramisuOrAbove = isTiramisu,
                        canShowRuntimeDialog = canShow,
                        autoEnableOnReturn = true,
                    ),
                )
                assertEquals(
                    NotificationAccessRequestAction.REFRESH_ONLY,
                    resolveNotificationAccessRequestAction(
                        accessState = NotificationAccessState.GRANTED,
                        isTiramisuOrAbove = isTiramisu,
                        canShowRuntimeDialog = canShow,
                        autoEnableOnReturn = false,
                    ),
                )

                for (settingsState in listOf(
                    NotificationAccessState.APP_NOTIFICATIONS_DISABLED,
                    NotificationAccessState.CHANNEL_DISABLED,
                )) {
                    assertEquals(
                        NotificationAccessRequestAction.OPEN_SETTINGS_AND_AWAIT_ENABLE,
                        resolveNotificationAccessRequestAction(
                            accessState = settingsState,
                            isTiramisuOrAbove = isTiramisu,
                            canShowRuntimeDialog = canShow,
                            autoEnableOnReturn = true,
                        ),
                    )
                    assertEquals(
                        NotificationAccessRequestAction.OPEN_SETTINGS_ONLY,
                        resolveNotificationAccessRequestAction(
                            accessState = settingsState,
                            isTiramisuOrAbove = isTiramisu,
                            canShowRuntimeDialog = canShow,
                            autoEnableOnReturn = false,
                        ),
                    )
                }
            }
        }

        // Runtime dialog applies on API 33+ when eligible
        for (autoEnable in listOf(false, true)) {
            assertEquals(
                NotificationAccessRequestAction.REQUEST_RUNTIME_PERMISSION,
                resolveNotificationAccessRequestAction(
                    accessState = NotificationAccessState.RUNTIME_PERMISSION_REQUIRED,
                    isTiramisuOrAbove = true,
                    canShowRuntimeDialog = true,
                    autoEnableOnReturn = autoEnable,
                ),
            )
        }

        // Otherwise falls back to system settings
        assertEquals(
            NotificationAccessRequestAction.OPEN_SETTINGS_AND_AWAIT_ENABLE,
            resolveNotificationAccessRequestAction(
                accessState = NotificationAccessState.RUNTIME_PERMISSION_REQUIRED,
                isTiramisuOrAbove = true,
                canShowRuntimeDialog = false,
                autoEnableOnReturn = true,
            ),
        )
        assertEquals(
            NotificationAccessRequestAction.OPEN_SETTINGS_ONLY,
            resolveNotificationAccessRequestAction(
                accessState = NotificationAccessState.RUNTIME_PERMISSION_REQUIRED,
                isTiramisuOrAbove = false,
                canShowRuntimeDialog = true,
                autoEnableOnReturn = false,
            ),
        )
    }

    @Test
    fun `resolveNotificationSettingsResumeEffect covers all four branches`() {
        assertEquals(
            NotificationSettingsResumeEffect.CLEAR_PENDING_AND_ENABLE,
            resolveNotificationSettingsResumeEffect(
                pendingEnableAfterSettings = true,
                enabled = false,
                accessState = NotificationAccessState.GRANTED,
            ),
        )
        assertEquals(
            NotificationSettingsResumeEffect.CLEAR_PENDING_ONLY,
            resolveNotificationSettingsResumeEffect(
                pendingEnableAfterSettings = true,
                enabled = true,
                accessState = NotificationAccessState.CHANNEL_DISABLED,
            ),
        )
        assertEquals(
            NotificationSettingsResumeEffect.REFRESH_ONGOING,
            resolveNotificationSettingsResumeEffect(
                pendingEnableAfterSettings = false,
                enabled = true,
                accessState = NotificationAccessState.GRANTED,
            ),
        )
        assertEquals(
            NotificationSettingsResumeEffect.NONE,
            resolveNotificationSettingsResumeEffect(
                pendingEnableAfterSettings = false,
                enabled = false,
                accessState = NotificationAccessState.GRANTED,
            ),
        )
        assertEquals(
            NotificationSettingsResumeEffect.NONE,
            resolveNotificationSettingsResumeEffect(
                pendingEnableAfterSettings = false,
                enabled = true,
                accessState = NotificationAccessState.APP_NOTIFICATIONS_DISABLED,
            ),
        )
    }

    @Test
    fun `resolveNotificationPermissionResultEffect handles granted and channel disabled states`() {
        for (isGranted in listOf(false, true)) {
            assertEquals(
                NotificationPermissionResultEffect.ENABLE_NOTIFICATION,
                resolveNotificationPermissionResultEffect(isGranted, NotificationAccessState.GRANTED),
            )
            assertEquals(
                NotificationPermissionResultEffect.NONE,
                resolveNotificationPermissionResultEffect(isGranted, NotificationAccessState.APP_NOTIFICATIONS_DISABLED),
            )
            assertEquals(
                NotificationPermissionResultEffect.NONE,
                resolveNotificationPermissionResultEffect(isGranted, NotificationAccessState.RUNTIME_PERMISSION_REQUIRED),
            )
        }

        assertEquals(
            NotificationPermissionResultEffect.OPEN_CHANNEL_SETTINGS_AND_AWAIT,
            resolveNotificationPermissionResultEffect(true, NotificationAccessState.CHANNEL_DISABLED),
        )
        assertEquals(
            NotificationPermissionResultEffect.NONE,
            resolveNotificationPermissionResultEffect(false, NotificationAccessState.CHANNEL_DISABLED),
        )
    }

    @Test
    fun `resolveNotificationToggleStatusKind prioritizes disabled then access then priority`() {
        for (state in NotificationAccessState.entries) {
            assertEquals(
                NotificationToggleStatusKind.DISABLED,
                resolveNotificationToggleStatusKind(enabled = false, accessState = state, lowPriority = true),
            )
        }
        assertEquals(
            NotificationToggleStatusKind.CHANNEL_DISABLED,
            resolveNotificationToggleStatusKind(
                enabled = true,
                accessState = NotificationAccessState.CHANNEL_DISABLED,
                lowPriority = true,
            ),
        )
        assertEquals(
            NotificationToggleStatusKind.PERMISSION_REQUIRED,
            resolveNotificationToggleStatusKind(
                enabled = true,
                accessState = NotificationAccessState.RUNTIME_PERMISSION_REQUIRED,
                lowPriority = false,
            ),
        )
        assertEquals(
            NotificationToggleStatusKind.PERMISSION_REQUIRED,
            resolveNotificationToggleStatusKind(
                enabled = true,
                accessState = NotificationAccessState.APP_NOTIFICATIONS_DISABLED,
                lowPriority = true,
            ),
        )
        assertEquals(
            NotificationToggleStatusKind.ENABLED_LOW_PRIORITY,
            resolveNotificationToggleStatusKind(
                enabled = true,
                accessState = NotificationAccessState.GRANTED,
                lowPriority = true,
            ),
        )
        assertEquals(
            NotificationToggleStatusKind.ENABLED_DEFAULT_PRIORITY,
            resolveNotificationToggleStatusKind(
                enabled = true,
                accessState = NotificationAccessState.GRANTED,
                lowPriority = false,
            ),
        )
    }

    @Test
    fun `resolveNotificationPreviewSpec computes sample metrics, timestamp precedence, and mode filtering`() {
        val noLimit = resolveNotificationPreviewSpec(
            NotificationOptionsState(
                showTimer = true,
                showProgress = true,
                showAddButton = true,
                showResistButton = false,
                showPacing = true,
                pacingTimerEnabled = true,
                dailyLimit = 0,
                isSmokeFreeMode = false,
            ),
        )
        assertFalse(noLimit.showPacingPreview)
        assertEquals(4, noLimit.sampleSmoked)
        assertEquals(10, noLimit.sampleLimit)
        assertEquals(40, noLimit.samplePercent)
        assertEquals(NotificationPreviewTimestampKind.TIMER, noLimit.timestampKind)
        assertTrue(noLimit.showProgressBar)
        assertTrue(noLimit.showAddAction)
        assertFalse(noLimit.showResistAction)

        val smallLimit = resolveNotificationPreviewSpec(
            NotificationOptionsState(
                showTimer = false,
                showProgress = true,
                showAddButton = true,
                showResistButton = true,
                showPacing = true,
                pacingTimerEnabled = true,
                dailyLimit = 5,
                isSmokeFreeMode = false,
            ),
        )
        assertTrue(smallLimit.showPacingPreview)
        assertEquals(4, smallLimit.sampleSmoked)
        assertEquals(5, smallLimit.sampleLimit)
        assertEquals(80, smallLimit.samplePercent)
        assertEquals(NotificationPreviewTimestampKind.PACING, smallLimit.timestampKind)

        val trackingJustNow = resolveNotificationPreviewSpec(
            NotificationOptionsState(
                showTimer = false,
                showProgress = false,
                showAddButton = false,
                showResistButton = false,
                showPacing = false,
                pacingTimerEnabled = true,
                dailyLimit = 20,
                isSmokeFreeMode = false,
            ),
        )
        assertFalse(trackingJustNow.showPacingPreview)
        assertEquals(8, trackingJustNow.sampleSmoked)
        assertEquals(20, trackingJustNow.sampleLimit)
        assertEquals(40, trackingJustNow.samplePercent)
        assertEquals(NotificationPreviewTimestampKind.JUST_NOW, trackingJustNow.timestampKind)
        assertFalse(trackingJustNow.showProgressBar)
        assertFalse(trackingJustNow.showAddAction)

        val smokeFree = resolveNotificationPreviewSpec(
            NotificationOptionsState(
                showTimer = true,
                showProgress = true,
                showAddButton = true,
                showResistButton = true,
                showPacing = true,
                pacingTimerEnabled = true,
                dailyLimit = 20,
                isSmokeFreeMode = true,
            ),
        )
        assertFalse(smokeFree.showPacingPreview)
        assertFalse(smokeFree.showProgressBar)
        assertFalse(smokeFree.showAddAction)
        assertTrue(smokeFree.showResistAction)
        assertEquals(NotificationPreviewTimestampKind.TIMER, smokeFree.timestampKind)
    }

    @Test
    fun `resolveNotificationOptionRows returns expected row order per mode and pacing`() {
        assertEquals(
            listOf(
                NotificationOptionRowKind.SHOW_TIMER,
                NotificationOptionRowKind.SHOW_RESIST_BUTTON,
            ),
            resolveNotificationOptionRows(
                isSmokeFreeMode = true,
                pacingTimerEnabled = true,
                dailyLimit = 15,
            ),
        )

        assertEquals(
            listOf(
                NotificationOptionRowKind.SHOW_TIMER,
                NotificationOptionRowKind.SHOW_PROGRESS,
                NotificationOptionRowKind.SHOW_ADD_BUTTON,
                NotificationOptionRowKind.SHOW_RESIST_BUTTON,
            ),
            resolveNotificationOptionRows(
                isSmokeFreeMode = false,
                pacingTimerEnabled = false,
                dailyLimit = 15,
            ),
        )

        assertEquals(
            listOf(
                NotificationOptionRowKind.SHOW_TIMER,
                NotificationOptionRowKind.SHOW_PROGRESS,
                NotificationOptionRowKind.SHOW_ADD_BUTTON,
                NotificationOptionRowKind.SHOW_RESIST_BUTTON,
            ),
            resolveNotificationOptionRows(
                isSmokeFreeMode = false,
                pacingTimerEnabled = true,
                dailyLimit = 0,
            ),
        )

        assertEquals(
            listOf(
                NotificationOptionRowKind.SHOW_TIMER,
                NotificationOptionRowKind.SHOW_PACING,
                NotificationOptionRowKind.SHOW_PROGRESS,
                NotificationOptionRowKind.SHOW_ADD_BUTTON,
                NotificationOptionRowKind.SHOW_RESIST_BUTTON,
            ),
            resolveNotificationOptionRows(
                isSmokeFreeMode = false,
                pacingTimerEnabled = true,
                dailyLimit = 15,
            ),
        )
    }
}
