package com.smokingtracker.ui.settings.sections

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.ui.res.stringResource
import com.smokingtracker.BuildConfig
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.SettingsRow
import com.smokingtracker.ui.designsystem.SettingsSectionHeader

fun LazyListScope.infoSettingsSection(
    onAboutClick: () -> Unit,
) {
    item(key = "section_info") {
        SettingsSectionHeader(
            text = stringResource(R.string.settings_info),
        )
    }
    item(key = "about") {
        SettingsRow(
            icon = Icons.Filled.Info,
            title = stringResource(R.string.about_app),
            supporting = "${BuildConfig.VERSION_NAME} · ${stringResource(R.string.about_app_desc)}",
            index = 0,
            count = 1,
            onClick = onAboutClick,
        )
    }
}
