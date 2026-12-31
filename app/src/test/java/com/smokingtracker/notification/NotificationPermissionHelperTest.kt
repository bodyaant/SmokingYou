package com.smokingtracker.notification

import android.os.Build
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NotificationPermissionHelperTest {

    @Test
    fun `resolveAccessState returns RUNTIME_PERMISSION_REQUIRED on API 33 plus when runtime permission denied`() {
        val state = NotificationPermissionHelper.resolveAccessState(
            sdkInt = Build.VERSION_CODES.TIRAMISU,
            runtimePermissionGranted = false,
            appNotificationsEnabled = true,
            channelEnabled = true,
        )
        assertEquals(NotificationAccessState.RUNTIME_PERMISSION_REQUIRED, state)
    }

    @Test
    fun `resolveAccessState ignores runtime permission flag below API 33`() {
        val state = NotificationPermissionHelper.resolveAccessState(
            sdkInt = Build.VERSION_CODES.S_V2,
            runtimePermissionGranted = false,
            appNotificationsEnabled = true,
            channelEnabled = true,
        )
        assertEquals(NotificationAccessState.GRANTED, state)
    }

    @Test
    fun `resolveAccessState returns APP_NOTIFICATIONS_DISABLED below API 33 when app notifications off`() {
        val state = NotificationPermissionHelper.resolveAccessState(
            sdkInt = Build.VERSION_CODES.S_V2,
            runtimePermissionGranted = false,
            appNotificationsEnabled = false,
            channelEnabled = true,
        )
        assertEquals(NotificationAccessState.APP_NOTIFICATIONS_DISABLED, state)
    }

    @Test
    fun `resolveAccessState returns APP_NOTIFICATIONS_DISABLED on API 33 plus when runtime granted but app disabled`() {
        val state = NotificationPermissionHelper.resolveAccessState(
            sdkInt = Build.VERSION_CODES.TIRAMISU,
            runtimePermissionGranted = true,
            appNotificationsEnabled = false,
            channelEnabled = true,
        )
        assertEquals(NotificationAccessState.APP_NOTIFICATIONS_DISABLED, state)
    }

    @Test
    fun `resolveAccessState returns CHANNEL_DISABLED when channel is blocked`() {
        val state = NotificationPermissionHelper.resolveAccessState(
            sdkInt = Build.VERSION_CODES.TIRAMISU,
            runtimePermissionGranted = true,
            appNotificationsEnabled = true,
            channelEnabled = false,
        )
        assertEquals(NotificationAccessState.CHANNEL_DISABLED, state)
    }

    @Test
    fun `resolveAccessState returns GRANTED when all checks pass`() {
        val state = NotificationPermissionHelper.resolveAccessState(
            sdkInt = Build.VERSION_CODES.TIRAMISU,
            runtimePermissionGranted = true,
            appNotificationsEnabled = true,
            channelEnabled = true,
        )
        assertEquals(NotificationAccessState.GRANTED, state)
    }
}
