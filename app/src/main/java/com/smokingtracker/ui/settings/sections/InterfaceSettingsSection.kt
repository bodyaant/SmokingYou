package com.smokingtracker.ui.settings.sections

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.SettingsRow
import com.smokingtracker.ui.designsystem.SettingsSectionHeader

fun LazyListScope.interfaceSettingsSection(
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
            index = 0, count = 3,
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
            index = 1, count = 3,
            onClick = onLanguageClick
        )
    }
    item(key = "widgets") {
        SettingsRow(
            icon = Icons.Filled.Widgets,
            title = stringResource(R.string.settings_widgets_title),
            supporting = stringResource(R.string.settings_widgets_desc),
            index = 2, count = 3,
            onClick = onWidgetsClick
        )
    }
}
