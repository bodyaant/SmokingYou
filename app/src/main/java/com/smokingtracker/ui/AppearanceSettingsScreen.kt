package com.smokingtracker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.AppearanceViewModel
import com.smokingtracker.R
import com.smokingtracker.data.ThemePreference
import com.smokingtracker.ui.appearance.AppIconSelector
import com.smokingtracker.ui.appearance.ColorPresetSelector
import com.smokingtracker.ui.appearance.FontSelectionSection
import com.smokingtracker.ui.appearance.ThemeSegmentedButton
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import org.koin.androidx.compose.koinViewModel

typealias AppIconOption = com.smokingtracker.ui.appearance.AppIconOption

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppearanceSettingsScreen(
    viewModel: AppearanceViewModel = koinViewModel(),
    onBack: () -> Unit
) {
    val themePreference by viewModel.themePreference.collectAsStateWithLifecycle()
    val fontPreset by viewModel.fontPreset.collectAsStateWithLifecycle()
    val amoledTheme by viewModel.amoledTheme.collectAsStateWithLifecycle()
    val colorPreset by viewModel.colorPreset.collectAsStateWithLifecycle()
    val appIcon by viewModel.appIcon.collectAsStateWithLifecycle()
    val vibrationEnabled by viewModel.vibrationEnabled.collectAsStateWithLifecycle()
    val useCustomVariableFont by viewModel.useCustomVariableFont.collectAsStateWithLifecycle()
    val customFontWeight by viewModel.customFontWeight.collectAsStateWithLifecycle()
    val customFontWidth by viewModel.customFontWidth.collectAsStateWithLifecycle()
    val customFontRoundness by viewModel.customFontRoundness.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val useDarkTheme = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // Outer Scaffold in Navigation.kt already applies system insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.settings_appearance)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.btn_back))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
            contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.lg, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            item(key = "header_theme") {
                SettingsSectionHeader(stringResource(R.string.settings_theme), first = true)
            }

            item(key = "card_theme") {
                SelectorGroup(index = 0, count = 3) {
                    ThemeSegmentedButton(
                        currentTheme = themePreference,
                        onThemeChange = viewModel::updateThemePreference,
                        vibrationEnabled = vibrationEnabled
                    )
                }
            }

            item(key = "card_amoled") {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_amoled_theme),
                    supporting = stringResource(R.string.settings_amoled_theme_desc),
                    checked = amoledTheme && useDarkTheme,
                    onCheckedChange = viewModel::updateAmoledTheme,
                    index = 1,
                    count = 3,
                    icon = Icons.Filled.Brightness4,
                    enabled = useDarkTheme,
                )
            }

            item(key = "card_vibration") {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_vibration),
                    supporting = stringResource(R.string.settings_vibration_desc),
                    checked = vibrationEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.updateVibrationEnabled(enabled)
                        if (enabled) {
                            HapticFeedbackHelper.performClick(true, null, context)
                        }
                    },
                    index = 2,
                    count = 3,
                    icon = Icons.Filled.TouchApp,
                )
            }

            item(key = "header_color_preset") {
                SettingsSectionHeader(stringResource(R.string.settings_color_preset))
            }

            item(key = "card_color_preset") {
                SelectorGroup {
                    ColorPresetSelector(
                        currentPreset = colorPreset,
                        useDarkTheme = useDarkTheme,
                        onPresetChange = viewModel::updateColorPreset,
                        vibrationEnabled = vibrationEnabled
                    )
                }
            }

            item(key = "header_app_icon") {
                SettingsSectionHeader(stringResource(R.string.settings_app_icon))
            }

            item(key = "card_app_icon") {
                SelectorGroup {
                    AppIconSelector(
                        currentIcon = appIcon,
                        onIconChange = viewModel::updateAppIcon
                    )
                }
            }

            item(key = "header_font") {
                SettingsSectionHeader(stringResource(R.string.settings_font))
            }

            item(key = "card_font") {
                SelectorGroup {
                    FontSelectionSection(
                        currentPreset = fontPreset,
                        onPresetChange = viewModel::updateFontPreset,
                        useCustomVariableFont = useCustomVariableFont,
                        onUseCustomVariableFontChange = viewModel::updateUseCustomVariableFont,
                        customFontWeight = customFontWeight,
                        onCustomFontWeightChange = viewModel::updateCustomFontWeight,
                        customFontWidth = customFontWidth,
                        onCustomFontWidthChange = viewModel::updateCustomFontWidth,
                        customFontRoundness = customFontRoundness,
                        onCustomFontRoundnessChange = viewModel::updateCustomFontRoundness,
                        vibrationEnabled = vibrationEnabled
                    )
                }
            }
        }
    }
}

/** Selector block shaped as one segment of a SettingsRow group, so it joins the rows next to it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SelectorGroup(index: Int = 0, count: Int = 1, content: @Composable () -> Unit) {
    Surface(
        shape = ListItemDefaults.segmentedShapes(index, count).shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(Modifier.padding(Spacing.lg)) { content() }
    }
}

