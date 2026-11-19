package com.smokingtracker.ui.settings.sections

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.SettingsRow

fun LazyListScope.interfaceSettingsSection(
    onAppearanceClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onWidgetsClick: () -> Unit
) {
    item(key = "section_interface") {
        Text(
            text = stringResource(R.string.settings_section_interface),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp, start = 8.dp)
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
