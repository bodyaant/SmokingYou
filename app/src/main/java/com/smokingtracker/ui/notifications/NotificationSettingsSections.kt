package com.smokingtracker.ui.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.notification.NotificationAccessState
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.theme.Spacing

internal enum class NotificationOptionRowKind {
    SHOW_TIMER,
    SHOW_PACING,
    SHOW_PROGRESS,
    SHOW_ADD_BUTTON,
    SHOW_RESIST_BUTTON,
}

internal fun resolveNotificationOptionRows(
    isSmokeFreeMode: Boolean,
    pacingTimerEnabled: Boolean,
    dailyLimit: Int,
): List<NotificationOptionRowKind> = buildList {
    add(NotificationOptionRowKind.SHOW_TIMER)
    if (!isSmokeFreeMode && pacingTimerEnabled && dailyLimit > 0) {
        add(NotificationOptionRowKind.SHOW_PACING)
    }
    if (!isSmokeFreeMode) {
        add(NotificationOptionRowKind.SHOW_PROGRESS)
        add(NotificationOptionRowKind.SHOW_ADD_BUTTON)
    }
    add(NotificationOptionRowKind.SHOW_RESIST_BUTTON)
}

@Composable
internal fun NotificationMasterToggleRow(
    enabled: Boolean,
    accessState: NotificationAccessState,
    lowPriority: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val supporting = when (resolveNotificationToggleStatusKind(enabled, accessState, lowPriority)) {
        NotificationToggleStatusKind.DISABLED ->
            stringResource(R.string.notification_status_disabled)
        NotificationToggleStatusKind.CHANNEL_DISABLED ->
            stringResource(R.string.notification_status_channel_disabled)
        NotificationToggleStatusKind.PERMISSION_REQUIRED ->
            stringResource(R.string.notification_status_permission_required)
        NotificationToggleStatusKind.ENABLED_LOW_PRIORITY ->
            stringResource(
                R.string.notification_status_enabled_format,
                stringResource(R.string.notification_priority_low),
            )
        NotificationToggleStatusKind.ENABLED_DEFAULT_PRIORITY ->
            stringResource(
                R.string.notification_status_enabled_format,
                stringResource(R.string.notification_priority_default),
            )
    }

    SettingsSwitchRow(
        title = stringResource(R.string.settings_ongoing_notification_title),
        supporting = supporting,
        checked = enabled,
        onCheckedChange = onToggle,
        index = 0,
        count = 1,
        icon = Icons.Filled.Notifications,
        modifier = modifier,
    )
}

@Composable
internal fun NotificationAccessWarningBanner(
    accessState: NotificationAccessState,
    canLaunchRuntimeDialog: Boolean,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isChannelDisabled = accessState == NotificationAccessState.CHANNEL_DISABLED
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = stringResource(
                        if (isChannelDisabled) {
                            R.string.notification_channel_banner_title
                        } else {
                            R.string.notification_permission_banner_title
                        },
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            Text(
                text = stringResource(
                    if (isChannelDisabled) {
                        R.string.notification_channel_banner_desc
                    } else {
                        R.string.notification_permission_banner_desc
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Button(
                onClick = onActionClick,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(
                    text = stringResource(
                        if (canLaunchRuntimeDialog) {
                            R.string.onboarding_notif_allow
                        } else {
                            R.string.notification_open_settings
                        },
                    ),
                )
            }
        }
    }
}

@Composable
internal fun NotificationPrioritySection(
    lowPriority: Boolean,
    vibrationEnabled: Boolean,
    onLowPriorityChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        SettingsSectionHeader(
            text = stringResource(R.string.notification_priority_label),
        )

        SegmentedSelector(
            options = listOf(true, false),
            selected = lowPriority,
            onSelect = onLowPriorityChange,
            label = {
                stringResource(
                    if (it) {
                        R.string.notification_priority_low
                    } else {
                        R.string.notification_priority_default
                    },
                )
            },
            icon = { if (it) Icons.Filled.NotificationsOff else Icons.Filled.NotificationsActive },
            vibrationEnabled = vibrationEnabled,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NotificationContentOptionsSection(
    options: NotificationOptionsState,
    callbacks: NotificationOptionsCallbacks,
    modifier: Modifier = Modifier,
) {
    val rows = resolveNotificationOptionRows(
        isSmokeFreeMode = options.isSmokeFreeMode,
        pacingTimerEnabled = options.pacingTimerEnabled,
        dailyLimit = options.dailyLimit,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        rows.forEachIndexed { index, row ->
            when (row) {
                NotificationOptionRowKind.SHOW_TIMER -> SettingsSwitchRow(
                    title = stringResource(R.string.notification_show_timer),
                    checked = options.showTimer,
                    onCheckedChange = callbacks.onShowTimerChange,
                    index = index,
                    count = rows.size,
                )
                NotificationOptionRowKind.SHOW_PACING -> SettingsSwitchRow(
                    title = stringResource(R.string.notification_show_pacing),
                    supporting = stringResource(R.string.notification_show_pacing_desc),
                    checked = options.showPacing,
                    onCheckedChange = callbacks.onShowPacingChange,
                    index = index,
                    count = rows.size,
                )
                NotificationOptionRowKind.SHOW_PROGRESS -> SettingsSwitchRow(
                    title = stringResource(R.string.notification_show_progress),
                    checked = options.showProgress,
                    onCheckedChange = callbacks.onShowProgressChange,
                    index = index,
                    count = rows.size,
                )
                NotificationOptionRowKind.SHOW_ADD_BUTTON -> SettingsSwitchRow(
                    title = stringResource(R.string.notification_show_add_button),
                    checked = options.showAddButton,
                    onCheckedChange = callbacks.onShowAddButtonChange,
                    index = index,
                    count = rows.size,
                )
                NotificationOptionRowKind.SHOW_RESIST_BUTTON -> SettingsSwitchRow(
                    title = stringResource(R.string.notification_show_resist_button),
                    checked = options.showResistButton,
                    onCheckedChange = callbacks.onShowResistButtonChange,
                    index = index,
                    count = rows.size,
                )
            }
        }
    }
}
