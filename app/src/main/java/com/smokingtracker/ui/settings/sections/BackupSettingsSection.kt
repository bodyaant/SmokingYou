package com.smokingtracker.ui.settings.sections

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.SettingsRow

fun LazyListScope.backupSettingsSection(
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onResetDataClick: () -> Unit
) {
    item(key = "section_data") {
        Text(
            text = stringResource(R.string.settings_data),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp, start = 8.dp)
        )
    }
    item(key = "backup") {
        SettingsRow(
            icon = Icons.Filled.Backup,
            title = stringResource(R.string.settings_backup),
            supporting = stringResource(R.string.backup_desc),
            index = 0, count = 3,
            onClick = onBackupClick
        )
    }
    item(key = "restore") {
        SettingsRow(
            icon = Icons.Filled.Restore,
            title = stringResource(R.string.settings_restore),
            supporting = stringResource(R.string.restore_desc),
            index = 1, count = 3,
            onClick = onRestoreClick
        )
    }
    item(key = "reset_data") {
        SettingsRow(
            icon = Icons.Filled.RestartAlt,
            title = stringResource(R.string.settings_reset_data),
            supporting = stringResource(R.string.settings_reset_data_desc),
            index = 2, count = 3,
            onClick = onResetDataClick
        )
    }
}
