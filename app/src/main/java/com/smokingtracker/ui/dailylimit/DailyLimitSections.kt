package com.smokingtracker.ui.dailylimit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.ui.DailyLimitCounterCard
import com.smokingtracker.ui.PacingSettingsSection
import com.smokingtracker.ui.TaperingChartPreview
import com.smokingtracker.ui.TaperingIntervalSelector
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.Spacing

@Composable
internal fun DailyLimitMasterSection(
    limitEnabled: Boolean,
    limitValue: Int,
    onLimitEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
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
            onCheckedChange = onLimitEnabledChange,
            index = 0,
            count = 1,
            icon = Icons.Default.Speed,
        )
    }
}

@Composable
internal fun DailyLimitEnabledBody(
    formState: DailyLimitFormState,
    packPrice: Float,
    packSize: Int,
    currencySymbol: String,
    vibrationEnabled: Boolean,
    haptic: HapticFeedback,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        DailyLimitCounterCard(
            limitValue = formState.limitValue,
            onLimitChanged = formState::onLimitValueChange,
            vibrationEnabled = vibrationEnabled,
            haptic = haptic,
        )

        SettingsSwitchRow(
            title = stringResource(R.string.graph_setting_show_limit),
            supporting = stringResource(R.string.graph_setting_show_limit_desc),
            checked = formState.limitOnGraphEnabled,
            onCheckedChange = formState::onLimitOnGraphChange,
            index = 0,
            count = 1,
            icon = Icons.Filled.BarChart,
        )

        SheetHint(stringResource(R.string.daily_limit_info_hint))

        DailyLimitTaperingSection(
            formState = formState,
            packPrice = packPrice,
            packSize = packSize,
            currencySymbol = currencySymbol,
            vibrationEnabled = vibrationEnabled,
            haptic = haptic,
        )

        PacingSettingsSection(
            limitValue = formState.limitValue,
            pacingEnabled = formState.pacingEnabled,
            schedule = formState.wakingSchedule,
            onPacingEnabledChange = formState::onPacingEnabledChange,
            onScheduleChange = formState::onWakingScheduleChange,
            vibrationEnabled = vibrationEnabled,
            haptic = haptic,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DailyLimitTaperingSection(
    formState: DailyLimitFormState,
    packPrice: Float,
    packSize: Int,
    currencySymbol: String,
    vibrationEnabled: Boolean,
    haptic: HapticFeedback,
    modifier: Modifier = Modifier,
) {
    val currentLocale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme

    Column(modifier = modifier.fillMaxWidth()) {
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
                supporting = if (formState.taperingEnabled) {
                    pluralStringResource(
                        R.plurals.tapering_plan_subtitle_active,
                        formState.taperingInterval,
                        formState.taperingInterval,
                    )
                } else {
                    stringResource(R.string.tapering_plan_subtitle_off)
                },
                checked = formState.taperingEnabled,
                onCheckedChange = formState::onTaperingEnabledChange,
                index = 0,
                count = 1,
                icon = Icons.AutoMirrored.Filled.TrendingDown,
            )

            AnimatedVisibility(
                visible = formState.taperingEnabled,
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
                        taperingInterval = formState.taperingInterval,
                        onIntervalChanged = formState::onTaperingIntervalChange,
                        vibrationEnabled = vibrationEnabled,
                        haptic = haptic,
                    )

                    val taperingPlan = remember(formState.limitValue, formState.taperingInterval, currentLocale) {
                        TaperingCalculator.calculatePlan(
                            initialLimit = formState.limitValue,
                            intervalDays = formState.taperingInterval,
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

                    SheetHint(
                        pluralStringResource(
                            R.plurals.tapering_plan_step_info,
                            formState.taperingInterval,
                            formState.taperingInterval,
                        ),
                    )
                }
            }
        }
    }
}
