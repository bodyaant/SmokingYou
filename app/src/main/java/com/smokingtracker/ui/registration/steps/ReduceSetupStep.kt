package com.smokingtracker.ui.registration.steps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.ui.DailyLimitCounterCard
import com.smokingtracker.ui.TaperingIntervalSelector
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.registration.RegistrationFormState
import com.smokingtracker.ui.registration.components.PastHabitBaselineControls
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing

@Composable
internal fun ReduceSetupStep(
    state: RegistrationFormState,
    onUpdate: ((RegistrationFormState) -> RegistrationFormState) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val locale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.xl, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Text(
            text = stringResource(R.string.onboarding_reduce_setup_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )

        DailyLimitCounterCard(
            limitValue = state.limitValue,
            onLimitChanged = { limit -> onUpdate { it.copy(limitValue = limit) } },
            vibrationEnabled = vibrationEnabled,
            haptic = haptic,
        )

        SettingsSwitchRow(
            title = stringResource(R.string.onboarding_reduce_auto_switch),
            checked = state.taperingEnabled,
            onCheckedChange = { enabled -> onUpdate { it.copy(taperingEnabled = enabled) } },
            index = 0,
            count = 1,
        )

        AnimatedVisibility(
            visible = state.taperingEnabled,
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                TaperingIntervalSelector(
                    taperingInterval = state.taperingInterval,
                    onIntervalChanged = { interval -> onUpdate { it.copy(taperingInterval = interval) } },
                    vibrationEnabled = vibrationEnabled,
                    haptic = haptic,
                )
                val daysToZero = TaperingCalculator.calculateTotalDaysToZero(
                    state.limitValue,
                    state.taperingInterval,
                )
                val targetDateStr = TaperingCalculator.formatTargetDate(
                    TaperingCalculator.calculateTargetDate(daysToZero),
                    locale,
                )
                SheetHint(
                    text = pluralStringResource(
                        R.plurals.tapering_plan_forecast_desc,
                        daysToZero,
                        daysToZero,
                        targetDateStr,
                    ),
                )
            }
        }

        SettingsSwitchRow(
            title = stringResource(R.string.onboarding_track_baseline_toggle),
            supporting = stringResource(R.string.settings_baseline_title),
            checked = state.trackIncludeBaseline,
            onCheckedChange = { enabled -> onUpdate { it.withReduceBaselineToggled(enabled) } },
            index = 0,
            count = 1,
        )

        AnimatedVisibility(
            visible = state.trackIncludeBaseline,
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            PastHabitBaselineControls(
                dailyAvg = state.trackBaselineAvg,
                onDailyAvgChange = { avg ->
                    onUpdate { it.copy(trackBaselineAvg = avg, trackBaselineAvgEdited = true) }
                },
                yearsSmoked = state.trackBaselineYears,
                onYearsSmokedChange = { years -> onUpdate { it.copy(trackBaselineYears = years) } },
            )
        }
    }
}
