package com.smokingtracker.ui

import android.content.res.Configuration
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.R
import com.smokingtracker.SmokeFreeTimerFormatter
import com.smokingtracker.data.preferences.DailyWakingWindow
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.domain.statistics.PacingCalculator
import com.smokingtracker.firstDayOfWeek
import com.smokingtracker.ui.dailylimit.pacing.EditingTimeField
import com.smokingtracker.ui.dailylimit.pacing.PacingSettingsExpandedContent
import com.smokingtracker.ui.dailylimit.pacing.PacingSettingsState
import com.smokingtracker.ui.dailylimit.pacing.PacingTimePickOutcome
import com.smokingtracker.ui.dailylimit.pacing.PacingTimePickerDialog
import com.smokingtracker.ui.dailylimit.pacing.rememberPacingSettingsState
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PacingSettingsSection(
    limitValue: Int,
    pacingEnabled: Boolean,
    schedule: WakingSchedule,
    onPacingEnabledChange: (Boolean) -> Unit,
    onScheduleChange: (WakingSchedule) -> Unit,
    modifier: Modifier = Modifier,
    vibrationEnabled: Boolean = LocalVibrationEnabled.current,
    haptic: HapticFeedback = LocalHapticFeedback.current,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val locale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    val weekStartDay = firstDayOfWeek(locale)
    val orderedDays = remember(locale, weekStartDay) {
        PacingSettingsState.orderedWeekDays(weekStartDay)
    }
    val state = rememberPacingSettingsState()
    val selectedDay = state.selectedDay

    val activeWindow = remember(schedule, selectedDay) {
        PacingSettingsState.activeWindowFor(schedule, selectedDay)
    }
    val baseIntervalMs = remember(activeWindow, limitValue) {
        PacingCalculator.calculateBaseIntervalMillis(activeWindow, limitValue)
    }
    val formattedInterval = remember(baseIntervalMs, limitValue, resources, locale) {
        if (limitValue == 1) {
            resources.getString(R.string.pacing_single_limit_label)
        } else {
            SmokeFreeTimerFormatter.formatRemaining(
                remainingMillis = baseIntervalMs,
                resources = resources,
                locale = locale,
            ) ?: resources.getString(R.string.minutes_format_min, 1)
        }
    }
    val formattedDuration = remember(activeWindow, resources, locale) {
        SmokeFreeTimerFormatter.formatRemaining(
            remainingMillis = activeWindow.durationMinutes * 60_000L,
            resources = resources,
            locale = locale,
        ) ?: resources.getString(R.string.minutes_format_hour, 1).trim()
    }

    val invalidWindowMsg = stringResource(R.string.pacing_invalid_window_error)
    val appliedAllDaysMsg = stringResource(R.string.pacing_applied_all_days)

    state.editingField?.let { field ->
        val initialTime = remember(activeWindow, field) {
            PacingSettingsState.pickerInitialTime(activeWindow, field)
        }
        PacingTimePickerDialog(
            field = field,
            initialTime = initialTime,
            is24Hour = is24Hour,
            onDismiss = state::dismissTimePicker,
            onConfirm = { hour, minute ->
                when (val outcome = state.applyPickedTime(schedule, field, hour, minute)) {
                    PacingTimePickOutcome.InvalidWindow -> {
                        HapticFeedbackHelper.performError(vibrationEnabled, haptic)
                        Toast.makeText(context, invalidWindowMsg, Toast.LENGTH_SHORT).show()
                    }
                    is PacingTimePickOutcome.Updated -> onScheduleChange(outcome.schedule)
                }
            },
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionHeader(
            text = stringResource(R.string.pacing_section_title),
            first = true,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            SettingsSwitchRow(
                title = stringResource(R.string.pacing_switch_title),
                supporting = when {
                    !pacingEnabled -> stringResource(R.string.pacing_switch_subtitle_off)
                    limitValue == 1 -> stringResource(R.string.pacing_home_ready_single)
                    else -> stringResource(R.string.pacing_switch_subtitle_active, formattedInterval)
                },
                checked = pacingEnabled,
                onCheckedChange = onPacingEnabledChange,
                index = 0,
                count = 1,
                icon = Icons.Filled.Schedule,
            )

            AnimatedVisibility(
                visible = pacingEnabled,
                enter = expandVertically(motion.defaultSpatialSpec()) +
                    fadeIn(motion.defaultEffectsSpec()),
                exit = shrinkVertically(motion.fastSpatialSpec()) +
                    fadeOut(motion.fastEffectsSpec()),
            ) {
                PacingSettingsExpandedContent(
                    schedule = schedule,
                    activeWindow = activeWindow,
                    orderedDays = orderedDays,
                    selectedDay = selectedDay,
                    formattedInterval = formattedInterval,
                    formattedDuration = formattedDuration,
                    limitValue = limitValue,
                    locale = locale,
                    is24Hour = is24Hour,
                    vibrationEnabled = vibrationEnabled,
                    haptic = haptic,
                    onPerDayEnabledChange = { perDay ->
                        onScheduleChange(state.setPerDayEnabled(schedule, perDay))
                    },
                    onSelectDay = state::selectDay,
                    onApplyAllDays = {
                        onScheduleChange(state.applyWindowToAllDays(schedule))
                        Toast.makeText(context, appliedAllDaysMsg, Toast.LENGTH_SHORT).show()
                    },
                    onWakeClick = { state.startEditing(EditingTimeField.WAKE) },
                    onSleepClick = { state.startEditing(EditingTimeField.SLEEP) },
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PacingSettingsSectionPreview() {
    AppTheme {
        Surface {
            PacingSettingsSection(
                limitValue = 8,
                pacingEnabled = true,
                schedule = WakingSchedule.DEFAULT,
                onPacingEnabledChange = {},
                onScheduleChange = {},
                vibrationEnabled = false,
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}

@Preview(name = "By Day - Compact Large Font", widthDp = 320, fontScale = 1.3f, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PacingSettingsSectionByDayPreview() {
    AppTheme {
        Surface {
            PacingSettingsSection(
                limitValue = 10,
                pacingEnabled = true,
                schedule = WakingSchedule(
                    defaultWindow = DailyWakingWindow(wakeMinutes = 10 * 60, sleepMinutes = 2 * 60),
                    perDayEnabled = true,
                ),
                onPacingEnabledChange = {},
                onScheduleChange = {},
                vibrationEnabled = false,
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}
