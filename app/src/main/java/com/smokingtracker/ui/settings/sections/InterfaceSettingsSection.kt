package com.smokingtracker.ui.settings.sections

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.SettingsRow
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.theme.HapticFeedbackHelper

fun LazyListScope.interfaceSettingsSection(
    showTimerMilestone: Boolean,
    vibrationEnabled: Boolean,
    onShowTimerMilestoneChange: (Boolean) -> Unit,
    onAppearanceClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onWidgetsClick: () -> Unit
) {
    item(key = "section_interface") {
        SettingsSectionHeader(
            text = stringResource(R.string.settings_section_interface),
            first = true,
        )
    }
    item(key = "appearance") {
        SettingsRow(
            icon = Icons.Filled.Brightness4,
            title = stringResource(R.string.settings_appearance),
            supporting = stringResource(R.string.settings_appearance_desc),
            index = 0, count = 4,
            onClick = onAppearanceClick
        )
    }
    item(key = "language") {
        val currentPlatformLocale = LocalLocale.current.platformLocale
        val langDisplay = currentPlatformLocale.getDisplayLanguage(currentPlatformLocale).replaceFirstChar { it.uppercase() }
        SettingsRow(
            icon = Icons.Filled.Language,
            title = stringResource(R.string.settings_language),
            supporting = langDisplay,
            index = 1, count = 4,
            onClick = onLanguageClick
        )
    }
    item(key = "widgets") {
        SettingsRow(
            icon = Icons.Filled.Widgets,
            title = stringResource(R.string.settings_widgets_title),
            supporting = stringResource(R.string.settings_widgets_desc),
            index = 2, count = 4,
            onClick = onWidgetsClick
        )
    }
    item(key = "timer_milestone") {
        val context = LocalContext.current
        val haptic = LocalHapticFeedback.current
        SettingsSwitchRow(
            icon = Icons.Filled.EmojiEvents,
            title = stringResource(R.string.settings_timer_milestone),
            supporting = stringResource(R.string.settings_timer_milestone_desc),
            checked = showTimerMilestone,
            onCheckedChange = { enabled ->
                HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                onShowTimerMilestoneChange(enabled)
            },
            index = 3, count = 4,
        )
    }
}
