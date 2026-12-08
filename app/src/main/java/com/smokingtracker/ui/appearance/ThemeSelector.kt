package com.smokingtracker.ui.appearance

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.data.ThemePreference
import com.smokingtracker.ui.designsystem.SegmentedSelector

@Composable
fun ThemeSegmentedButton(
    currentTheme: ThemePreference,
    onThemeChange: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier,
    vibrationEnabled: Boolean = true
) {
    SegmentedSelector(
        options = ThemePreference.entries,
        selected = currentTheme,
        onSelect = onThemeChange,
        label = {
            stringResource(
                when (it) {
                    ThemePreference.SYSTEM -> R.string.theme_system
                    ThemePreference.LIGHT -> R.string.theme_light
                    ThemePreference.DARK -> R.string.theme_dark
                }
            )
        },
        icon = {
            when (it) {
                ThemePreference.SYSTEM -> Icons.Filled.BrightnessAuto
                ThemePreference.LIGHT -> Icons.Filled.LightMode
                ThemePreference.DARK -> Icons.Filled.DarkMode
            }
        },
        vibrationEnabled = vibrationEnabled,
        modifier = modifier,
    )
}
