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
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.AppearanceViewModel
import com.smokingtracker.R
import com.smokingtracker.data.ThemePreference
import com.smokingtracker.domain.seasonal.SeasonalThemePolicy
import com.smokingtracker.ui.appearance.AppIconSelector
import com.smokingtracker.ui.appearance.ColorPresetSelector
import com.smokingtracker.ui.appearance.FontSelectionSection
import com.smokingtracker.ui.appearance.ThemeSegmentedButton
import com.smokingtracker.ui.components.AppearanceSupportFooter
import com.smokingtracker.ui.components.SupportBottomSheet
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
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
    val expressiveNavBar by viewModel.expressiveNavBar.collectAsStateWithLifecycle()
    val seasonalDecorEnabled by viewModel.seasonalDecorEnabled.collectAsStateWithLifecycle()
    val colorPreset by viewModel.colorPreset.collectAsStateWithLifecycle()
    val appIcon by viewModel.appIcon.collectAsStateWithLifecycle()
    val vibrationEnabled by viewModel.vibrationEnabled.collectAsStateWithLifecycle()
    val showTimerMilestone by viewModel.showTimerMilestone.collectAsStateWithLifecycle()
    val useCustomVariableFont by viewModel.useCustomVariableFont.collectAsStateWithLifecycle()
    val customFontWeight by viewModel.customFontWeight.collectAsStateWithLifecycle()
    val customFontWidth by viewModel.customFontWidth.collectAsStateWithLifecycle()
    val customFontRoundness by viewModel.customFontRoundness.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val isInspectionMode = LocalInspectionMode.current
    var isWinterSeason by remember { mutableStateOf(SeasonalThemePolicy.isWinterSeason()) }
    if (!isInspectionMode) {
        LifecycleResumeEffect(Unit) {
            isWinterSeason = SeasonalThemePolicy.isWinterSeason()
            onPauseOrDispose {}
        }
    }
    var showSupportSheet by rememberSaveable { mutableStateOf(false) }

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
            AppTopAppBar(
                title = stringResource(R.string.settings_appearance),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
            contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            top = Spacing.lg,
            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + Spacing.xxl,
        ),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            item(key = "header_theme") {
                SettingsSectionHeader(stringResource(R.string.settings_theme), first = true)
            }

            item(key = "card_theme") {
                SelectorGroup(index = 0, count = 2) {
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
                    count = 2,
                    icon = Icons.Filled.Brightness4,
                    enabled = useDarkTheme,
                )
            }

            item(key = "header_color_preset") {
                SettingsSectionHeader(stringResource(R.string.settings_color_preset))
            }

            item(key = "card_color_preset") {
                SelectorGroup(
                    index = 0,
                    count = 1,
                    contentPadding = PaddingValues(vertical = Spacing.lg),
                ) {
                    ColorPresetSelector(
                        currentPreset = colorPreset,
                        useDarkTheme = useDarkTheme,
                        onPresetChange = viewModel::updateColorPreset,
                        vibrationEnabled = vibrationEnabled,
                        contentPadding = PaddingValues(horizontal = Spacing.lg)
                    )
                }
            }

            item(key = "header_interface") {
                SettingsSectionHeader(stringResource(R.string.settings_appearance_section_interface))
            }

            val interfaceRowCount = if (isWinterSeason) 3 else 2

            item(key = "card_expressive_navbar") {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_expressive_navbar),
                    supporting = stringResource(R.string.settings_expressive_navbar_desc),
                    checked = expressiveNavBar,
                    onCheckedChange = viewModel::updateExpressiveNavBar,
                    index = 0,
                    count = interfaceRowCount,
                    icon = Icons.Filled.Palette,
                )
            }

            item(key = "card_timer_milestone") {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_timer_milestone),
                    supporting = stringResource(R.string.settings_timer_milestone_desc),
                    checked = showTimerMilestone,
                    onCheckedChange = viewModel::setShowTimerMilestone,
                    index = 1,
                    count = interfaceRowCount,
                    icon = Icons.Filled.EmojiEvents,
                )
            }

            if (isWinterSeason) {
                item(key = "card_seasonal_decor") {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_seasonal_decor),
                        supporting = stringResource(R.string.settings_seasonal_decor_desc),
                        checked = seasonalDecorEnabled,
                        onCheckedChange = viewModel::updateSeasonalDecorEnabled,
                        index = 2,
                        count = interfaceRowCount,
                        icon = Icons.Rounded.AcUnit,
                    )
                }
            }

            item(key = "header_app_icon") {
                SettingsSectionHeader(stringResource(R.string.settings_app_icon))
            }

            item(key = "card_app_icon") {
                AppIconSelector(
                    currentIcon = appIcon,
                    onIconChange = viewModel::updateAppIcon,
                    vibrationEnabled = vibrationEnabled
                )
            }

            item(key = "header_font") {
                SettingsSectionHeader(stringResource(R.string.settings_font))
            }

            item(key = "card_font") {
                FontSelectionSection(
                    currentPreset = fontPreset,
                    onFamilyPresetChange = viewModel::updateFontPreset,
                    onBuiltInPresetSelect = viewModel::selectBuiltInFontPreset,
                    useCustomVariableFont = useCustomVariableFont,
                    onUseCustomVariableFontChange = viewModel::updateUseCustomVariableFont,
                    customFontWeight = customFontWeight,
                    onCustomFontWeightChange = viewModel::updateCustomFontWeight,
                    customFontWidth = customFontWidth,
                    onCustomFontWidthChange = viewModel::updateCustomFontWidth,
                    customFontRoundness = customFontRoundness,
                    onCustomFontRoundnessChange = viewModel::updateCustomFontRoundness,
                    onResetCustomFont = viewModel::resetCustomFontToPreset,
                    vibrationEnabled = vibrationEnabled
                )
            }

            item(key = "header_feedback") {
                SettingsSectionHeader(stringResource(R.string.settings_appearance_section_feedback))
            }

            item(key = "card_vibration") {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_vibration),
                    supporting = stringResource(R.string.settings_vibration_desc),
                    checked = vibrationEnabled,
                    hapticEnabled = false,
                    onCheckedChange = { enabled ->
                        viewModel.updateVibrationEnabled(enabled)
                        if (enabled) {
                            HapticFeedbackHelper.performToggle(true, true, haptic)
                        }
                    },
                    index = 0,
                    count = 1,
                    icon = Icons.Filled.Vibration,
                )
            }

            item(key = "appearance_support_footer") {
                AppearanceSupportFooter(
                    onSupportClick = { showSupportSheet = true },
                    modifier = Modifier.padding(top = Spacing.lg),
                )
            }
        }
    }

    if (showSupportSheet) {
        SupportBottomSheet(
            onDismissRequest = { showSupportSheet = false },
            vibrationEnabled = vibrationEnabled,
            onSupportEngaged = viewModel::markSupportEngaged,
        )
    }
}

/** Selector block shaped as one segment of a SettingsRow group, so it joins the rows next to it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SelectorGroup(
    index: Int = 0,
    count: Int = 1,
    contentPadding: PaddingValues = PaddingValues(Spacing.lg),
    content: @Composable () -> Unit
) {
    Surface(
        shape = ListItemDefaults.segmentedShapes(index, count).shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(Modifier.padding(contentPadding)) { content() }
    }
}

