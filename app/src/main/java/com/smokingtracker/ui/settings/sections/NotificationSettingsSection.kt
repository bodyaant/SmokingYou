package com.smokingtracker.ui.settings.sections

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.SettingsRow
import com.smokingtracker.ui.designsystem.SettingsSectionHeader

fun LazyListScope.notificationSettingsSection(
    ongoingNotificationEnabled: Boolean,
    notificationLowPriority: Boolean,
    onNotificationClick: () -> Unit
) {
    item(key = "section_notifications") {
        SettingsSectionHeader(
            text = stringResource(R.string.settings_section_notifications),
        )
    }
    item(key = "ongoing_notification") {
        val notifStatus = if (ongoingNotificationEnabled) {
            stringResource(
                R.string.notification_status_enabled_format,
                stringResource(if (notificationLowPriority) R.string.notification_priority_low else R.string.notification_priority_default)
            )
        } else {
            stringResource(R.string.notification_status_disabled)
        }
        SettingsRow(
            icon = Icons.Filled.Notifications,
            title = stringResource(R.string.settings_ongoing_notification_title),
            supporting = notifStatus,
            index = 0, count = 1,
            onClick = onNotificationClick
        )
    }
}
