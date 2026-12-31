package com.smokingtracker.ui.settings.sections

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.notification.NotificationAccessState
import com.smokingtracker.ui.designsystem.SettingsRow
import com.smokingtracker.ui.designsystem.SettingsSectionHeader

fun LazyListScope.notificationSettingsSection(
    ongoingNotificationEnabled: Boolean,
    notificationLowPriority: Boolean,
    notificationAccessState: NotificationAccessState = NotificationAccessState.GRANTED,
    onNotificationClick: () -> Unit,
    onWidgetsClick: () -> Unit,
) {
    item(key = "section_notifications") {
        SettingsSectionHeader(
            text = stringResource(R.string.settings_section_notifications),
        )
    }
    item(key = "ongoing_notification") {
        val notifStatus = when {
            !ongoingNotificationEnabled -> stringResource(R.string.notification_status_disabled)
            notificationAccessState == NotificationAccessState.CHANNEL_DISABLED ->
                stringResource(R.string.notification_status_channel_disabled)
            notificationAccessState != NotificationAccessState.GRANTED ->
                stringResource(R.string.notification_status_permission_required)
            else -> stringResource(
                R.string.notification_status_enabled_format,
                stringResource(if (notificationLowPriority) R.string.notification_priority_low else R.string.notification_priority_default)
            )
        }
        SettingsRow(
            icon = Icons.Filled.Notifications,
            title = stringResource(R.string.settings_ongoing_notification_title),
            supporting = notifStatus,
            index = 0, count = 2,
            onClick = onNotificationClick
        )
    }
    item(key = "widgets") {
        SettingsRow(
            icon = Icons.Filled.Widgets,
            title = stringResource(R.string.settings_widgets_title),
            supporting = stringResource(R.string.settings_widgets_desc),
            index = 1, count = 2,
            onClick = onWidgetsClick
        )
    }
}
