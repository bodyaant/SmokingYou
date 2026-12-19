package com.smokingtracker.ui.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing

/**
 * Settings row on native SegmentedListItem. Place rows of one group in a Column with
 * `Arrangement.spacedBy(ListItemDefaults.SegmentedGap)`; [index]/[count] give the corner shapes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsRow(
    title: String,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    supporting: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val shapes = ListItemDefaults.segmentedShapes(index, count)
    val leading: (@Composable () -> Unit)? = icon?.let { { RowIcon(it) } }
    val supportingContent: (@Composable () -> Unit)? = supporting?.let { { Text(it) } }
    if (onClick != null) {
        SegmentedListItem(
            onClick = onClick,
            shapes = shapes,
            colors = rowColors(),
            enabled = enabled,
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier,
            leadingContent = leading,
            trailingContent = trailing,
            supportingContent = supportingContent,
        ) { Text(title) }
    } else {
        SegmentedListItem(
            shapes = shapes,
            colors = rowColors(),
            enabled = enabled,
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier,
            leadingContent = leading,
            trailingContent = trailing,
            supportingContent = supportingContent,
        ) { Text(title) }
    }
}

/** The whole row toggles; the Switch is visual only, so semantics stay on one node. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    supporting: String? = null,
    enabled: Boolean = true,
    hapticEnabled: Boolean = true,
) {
    val vibrationEnabled = LocalVibrationEnabled.current
    val haptic = LocalHapticFeedback.current
    SegmentedListItem(
        checked = checked,
        onCheckedChange = { newChecked ->
            if (hapticEnabled) {
                HapticFeedbackHelper.performToggle(vibrationEnabled, newChecked, haptic)
            }
            onCheckedChange(newChecked)
        },
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = rowColors(),
        enabled = enabled,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
        leadingContent = icon?.let { { RowIcon(it) } },
        supportingContent = supporting?.let { { Text(it) } },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                thumbContent = {
                    Icon(
                        if (checked) Icons.Filled.Check else Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                },
            )
        },
    ) { Text(title) }
}

/** Section title above a group of [SettingsRow]s; [first] drops the top gap under the app bar. */
@Composable
fun SettingsSectionHeader(text: String, modifier: Modifier = Modifier, first: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(
                top = if (first) Spacing.sm else Spacing.xl,
                bottom = Spacing.sm,
            )
            .semantics { heading() },
    )
}

// Default segmented container is `surface`, same as the page, so groups would be invisible.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rowColors(): ListItemColors =
    ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)

@Composable
private fun RowIcon(icon: ImageVector) = ContainerIcon(
    icon = icon,
    tint = MaterialTheme.colorScheme.onPrimaryContainer,
    backdropColor = MaterialTheme.colorScheme.primaryContainer,
)

@PreviewLightDark
@Composable
private fun SettingsRowPreview() {
    AppTheme {
        Column(
            Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            SettingsSwitchRow(
                title = "Notifications",
                supporting = "Ongoing timer in the shade",
                checked = true,
                onCheckedChange = {},
                index = 0, count = 3,
                icon = Icons.Filled.Notifications,
            )
            SettingsSwitchRow(
                title = "Haptic feedback",
                supporting = "Tactile feedback for key actions, gestures, and breathing",
                checked = false,
                onCheckedChange = {},
                index = 1, count = 3,
                icon = Icons.Filled.Vibration,
            )
            SettingsRow(
                title = "Language",
                supporting = "System",
                index = 2, count = 3,
                icon = Icons.Filled.Language,
                onClick = {},
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
            )
        }
    }
}
