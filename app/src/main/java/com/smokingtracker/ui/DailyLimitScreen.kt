package com.smokingtracker.ui

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.R
import com.smokingtracker.SettingsViewModel
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.ScreenBottomActionBar
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing
import org.koin.androidx.compose.koinViewModel

@Composable
fun DailyLimitScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val dailyLimit by viewModel.dailyLimit.collectAsStateWithLifecycle()
    val taperingPlanEnabled by viewModel.taperingPlanEnabled.collectAsStateWithLifecycle()
    val taperingIntervalDays by viewModel.taperingIntervalDays.collectAsStateWithLifecycle()
    val showLimitOnGraph by viewModel.showLimitOnGraph.collectAsStateWithLifecycle()
    val pacingTimerEnabled by viewModel.pacingTimerEnabled.collectAsStateWithLifecycle()
    val wakingSchedule by viewModel.wakingSchedule.collectAsStateWithLifecycle()
    val packPrice by viewModel.packPrice.collectAsStateWithLifecycle()
    val packSize by viewModel.packSize.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()

    DailyLimitScreenContent(
        dailyLimit = dailyLimit,
        taperingPlanEnabled = taperingPlanEnabled,
        taperingIntervalDays = taperingIntervalDays,
        showLimitOnGraph = showLimitOnGraph,
        pacingTimerEnabled = pacingTimerEnabled,
        wakingSchedule = wakingSchedule,
        packPrice = packPrice,
        packSize = packSize,
        currency = currency,
        onSaveAll = viewModel::saveDailyLimitSettings,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DailyLimitScreenContent(
    dailyLimit: Int,
    taperingPlanEnabled: Boolean = false,
    taperingIntervalDays: Int = TaperingCalculator.DEFAULT_INTERVAL_DAYS,
    showLimitOnGraph: Boolean = true,
    pacingTimerEnabled: Boolean = false,
    wakingSchedule: WakingSchedule = WakingSchedule.DEFAULT,
    packPrice: Float = 0f,
    packSize: Int = UserPreferences.DEFAULT_PACK_SIZE,
    currency: String = "",
    vibrationEnabled: Boolean = LocalVibrationEnabled.current,
    onSaveAll: (Int, Boolean, Int, Boolean, Boolean, WakingSchedule) -> Unit = { _, _, _, _, _, _ -> },
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currentLocale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val currencySymbol = remember(currency) {
        if (currency.isNotEmpty()) currencySymbol(currency) else ""
    }

    var userModified by rememberSaveable { mutableStateOf(false) }
    var limitEnabled by rememberSaveable { mutableStateOf(dailyLimit > 0) }
    var limitValue by rememberSaveable {
        mutableIntStateOf(if (dailyLimit > 0) dailyLimit else TaperingCalculator.DEFAULT_DAILY_LIMIT)
    }
    var taperingEnabled by rememberSaveable { mutableStateOf(taperingPlanEnabled && dailyLimit > 0) }
    var taperingInterval by rememberSaveable {
        mutableIntStateOf(normalizeTaperingInterval(taperingIntervalDays))
    }
    var limitOnGraphEnabled by rememberSaveable { mutableStateOf(showLimitOnGraph) }
    var pacingEnabled by rememberSaveable { mutableStateOf(pacingTimerEnabled && dailyLimit > 0) }
    var wakingScheduleJson by rememberSaveable { mutableStateOf(wakingSchedule.toJson()) }
    val currentWakingSchedule = remember(wakingScheduleJson) {
        WakingSchedule.fromJsonOrDefault(wakingScheduleJson)
    }

    LaunchedEffect(dailyLimit, taperingPlanEnabled, taperingIntervalDays, showLimitOnGraph, pacingTimerEnabled, wakingSchedule) {
        if (!userModified) {
            limitEnabled = dailyLimit > 0
            limitValue = if (dailyLimit > 0) dailyLimit else TaperingCalculator.DEFAULT_DAILY_LIMIT
            taperingEnabled = taperingPlanEnabled && dailyLimit > 0
            taperingInterval = normalizeTaperingInterval(taperingIntervalDays)
            limitOnGraphEnabled = showLimitOnGraph
            pacingEnabled = pacingTimerEnabled && dailyLimit > 0
            wakingScheduleJson = wakingSchedule.toJson()
        }
    }

    val savedStr = stringResource(R.string.settings_saved)

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // Outer Scaffold in Navigation.kt already applies horizontal safeDrawing insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopAppBar(
                title = stringResource(R.string.settings_daily_limit),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            ScreenBottomActionBar(
                buttonText = stringResource(R.string.pack_save_button),
                icon = Icons.Default.Check,
                onClick = {
                    val finalLimit = if (limitEnabled) limitValue else 0
                    val finalTapering = limitEnabled && taperingEnabled
                    val finalPacing = limitEnabled && pacingEnabled
                    onSaveAll(
                        finalLimit,
                        finalTapering,
                        taperingInterval,
                        limitOnGraphEnabled,
                        finalPacing,
                        currentWakingSchedule,
                    )
                    Toast.makeText(context, savedStr, Toast.LENGTH_SHORT).show()
                    onBack()
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = Spacing.lg,
                    end = Spacing.lg,
                    top = Spacing.md,
                    bottom = Spacing.xl,
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Text(
                text = stringResource(R.string.daily_limit_bottom_sheet_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SettingsSwitchRow(
                title = stringResource(R.string.daily_limit_switch_label),
                supporting = if (limitEnabled) {
                    stringResource(R.string.daily_limit_active_subtitle, limitValue)
                } else {
                    stringResource(R.string.daily_limit_off_subtitle)
                },
                checked = limitEnabled,
                onCheckedChange = {
                    userModified = true
                    limitEnabled = it
                },
                index = 0,
                count = 1,
                icon = Icons.Default.Speed,
            )

            AnimatedVisibility(
                visible = limitEnabled,
                enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg),
                ) {
                    DailyLimitCounterCard(
                        limitValue = limitValue,
                        onLimitChanged = {
                            userModified = true
                            limitValue = it
                        },
                        vibrationEnabled = vibrationEnabled,
                        haptic = haptic,
                    )

                    SettingsSwitchRow(
                        title = stringResource(R.string.graph_setting_show_limit),
                        supporting = stringResource(R.string.graph_setting_show_limit_desc),
                        checked = limitOnGraphEnabled,
                        onCheckedChange = {
                            userModified = true
                            limitOnGraphEnabled = it
                        },
                        index = 0,
                        count = 1,
                        icon = Icons.Filled.BarChart,
                    )

                    SheetHint(stringResource(R.string.daily_limit_info_hint))

                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSectionHeader(
                            text = stringResource(R.string.tapering_plan_dialog_title),
                            first = true,
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(Spacing.md),
                        ) {
                            SettingsSwitchRow(
                                title = stringResource(R.string.tapering_plan_dialog_title),
                                supporting = if (taperingEnabled) {
                                    pluralStringResource(R.plurals.tapering_plan_subtitle_active, taperingInterval, taperingInterval)
                                } else {
                                    stringResource(R.string.tapering_plan_subtitle_off)
                                },
                                checked = taperingEnabled,
                                onCheckedChange = {
                                    userModified = true
                                    taperingEnabled = it
                                },
                                index = 0,
                                count = 1,
                                icon = Icons.AutoMirrored.Filled.TrendingDown,
                            )

                            AnimatedVisibility(
                                visible = taperingEnabled,
                                enter = expandVertically(motion.defaultSpatialSpec()) +
                                    fadeIn(motion.defaultEffectsSpec()),
                                exit = shrinkVertically(motion.fastSpatialSpec()) +
                                    fadeOut(motion.fastEffectsSpec()),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                                ) {
                                    TaperingIntervalSelector(
                                        taperingInterval = taperingInterval,
                                        onIntervalChanged = {
                                            userModified = true
                                            taperingInterval = it
                                        },
                                        vibrationEnabled = vibrationEnabled,
                                        haptic = haptic,
                                    )

                                    val taperingPlan = remember(limitValue, taperingInterval, currentLocale) {
                                        TaperingCalculator.calculatePlan(
                                            initialLimit = limitValue,
                                            intervalDays = taperingInterval,
                                            locale = currentLocale,
                                        )
                                    }

                                    TaperingChartPreview(
                                        plan = taperingPlan,
                                        packPrice = packPrice,
                                        packSize = packSize,
                                        currencySymbol = currencySymbol,
                                        vibrationEnabled = vibrationEnabled,
                                    )

                                    SheetHint(pluralStringResource(R.plurals.tapering_plan_step_info, taperingInterval, taperingInterval))
                                }
                            }
                        }
                    }

                    PacingSettingsSection(
                        limitValue = limitValue,
                        pacingEnabled = pacingEnabled,
                        schedule = currentWakingSchedule,
                        onPacingEnabledChange = {
                            userModified = true
                            pacingEnabled = it
                        },
                        onScheduleChange = { updated ->
                            userModified = true
                            wakingScheduleJson = updated.sanitized().toJson()
                        },
                        vibrationEnabled = vibrationEnabled,
                        haptic = haptic,
                    )
                }
            }
        }
    }
}

private fun normalizeTaperingInterval(intervalDays: Int): Int =
    if (intervalDays in TaperingCalculator.MIN_INTERVAL_DAYS..TaperingCalculator.MAX_INTERVAL_DAYS) {
        intervalDays
    } else {
        TaperingCalculator.DEFAULT_INTERVAL_DAYS
    }

@PreviewLightDark
@Composable
private fun DailyLimitScreenPreview() {
    AppTheme {
        DailyLimitScreenContent(
            dailyLimit = 15,
            taperingPlanEnabled = true,
            taperingIntervalDays = 7,
            packPrice = 200f,
            packSize = 20,
            currency = "RUB",
            vibrationEnabled = false,
        )
    }
}

@PreviewLightDark
@Composable
private fun DailyLimitScreenDisabledPreview() {
    AppTheme {
        DailyLimitScreenContent(
            dailyLimit = 0,
            vibrationEnabled = false,
        )
    }
}

@Preview(name = "Compact Large Font", widthDp = 320, fontScale = 1.3f, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DailyLimitScreenCompactLargeFontPreview() {
    AppTheme {
        DailyLimitScreenContent(
            dailyLimit = 12,
            taperingPlanEnabled = true,
            taperingIntervalDays = 7,
            packPrice = 200f,
            packSize = 20,
            currency = "RUB",
            vibrationEnabled = false,
        )
    }
}
