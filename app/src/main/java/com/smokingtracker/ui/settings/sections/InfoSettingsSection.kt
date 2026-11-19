package com.smokingtracker.ui.settings.sections

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.SettingsRow
import com.smokingtracker.ui.designsystem.SettingsSwitchRow

fun LazyListScope.infoSettingsSection(
    checkUpdatesOnStart: Boolean,
    onCheckUpdatesOnStartChange: (Boolean) -> Unit,
    onAboutClick: () -> Unit,
    onCheckForUpdates: () -> Unit
) {
    item(key = "section_info") {
        Text(
            text = stringResource(R.string.settings_info),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp, start = 8.dp)
        )
    }
    item(key = "about") {
        SettingsRow(
            icon = Icons.Filled.Info,
            title = stringResource(R.string.about_app),
            supporting = stringResource(R.string.about_app_desc),
            index = 0, count = 3,
            onClick = onAboutClick
        )
    }
    item(key = "check_updates") {
        SettingsRow(
            icon = Icons.Filled.SystemUpdate,
            title = stringResource(R.string.settings_check_updates),
            supporting = stringResource(R.string.settings_check_updates_desc),
            index = 1, count = 3,
            onClick = onCheckForUpdates
        )
    }
    item(key = "check_updates_on_start") {
        SettingsSwitchRow(
            icon = Icons.Filled.SystemUpdate,
            title = stringResource(R.string.settings_check_updates_on_start),
            supporting = stringResource(R.string.settings_check_updates_on_start_desc),
            checked = checkUpdatesOnStart,
            onCheckedChange = onCheckUpdatesOnStartChange,
            index = 2, count = 3,
        )
    }
}
