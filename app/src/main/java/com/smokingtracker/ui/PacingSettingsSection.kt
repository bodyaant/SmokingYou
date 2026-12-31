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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.R
import com.smokingtracker.SmokeFreeTimerFormatter
import com.smokingtracker.data.preferences.DailyWakingWindow
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.domain.statistics.PacingCalculator
import com.smokingtracker.firstDayOfWeek
import com.smokingtracker.ui.designsystem.AppTimePickerDialog
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsRow
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private enum class EditingTimeField {
    WAKE,
    SLEEP,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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
        (0 until 7).map { weekStartDay.plus(it.toLong()) }
    }
    var selectedDayValue by rememberSaveable {
        mutableIntStateOf(LocalDate.now().dayOfWeek.value)
    }
    val selectedDay = remember(selectedDayValue) {
        DayOfWeek.of(selectedDayValue.coerceIn(1, 7))
    }
    var editingField by rememberSaveable { mutableStateOf<EditingTimeField?>(null) }

    val activeWindow = remember(schedule, selectedDay) {
        if (schedule.perDayEnabled) {
            schedule.windowForDay(selectedDay)
        } else {
            schedule.defaultWindow.sanitized()
        }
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

    editingField?.let { field ->
        val initialMinutes = if (field == EditingTimeField.WAKE) {
            activeWindow.wakeMinutes
        } else {
            activeWindow.sleepMinutes
        }
        val normalizedInitial = DailyWakingWindow.normalizeMinuteOfDay(initialMinutes)
        val timePickerState = remember(field, normalizedInitial, is24Hour) {
            TimePickerState(
                initialHour = normalizedInitial / 60,
                initialMinute = normalizedInitial % 60,
                is24Hour = is24Hour,
            )
        }
        val pickerTitle = stringResource(
            if (field == EditingTimeField.WAKE) R.string.pacing_wake_up_label else R.string.pacing_bedtime_label
        )
        AppTimePickerDialog(
            title = pickerTitle,
            onDismissRequest = { editingField = null },
            onConfirm = {
                val pickedMinutes = timePickerState.hour * 60 + timePickerState.minute
                val newWake = if (field == EditingTimeField.WAKE) pickedMinutes else activeWindow.wakeMinutes
                val newSleep = if (field == EditingTimeField.SLEEP) pickedMinutes else activeWindow.sleepMinutes
                if (!DailyWakingWindow.isValidDuration(newWake, newSleep)) {
                    HapticFeedbackHelper.performError(vibrationEnabled, haptic)
                    Toast.makeText(context, invalidWindowMsg, Toast.LENGTH_SHORT).show()
                } else {
                    val updatedWindow = DailyWakingWindow(wakeMinutes = newWake, sleepMinutes = newSleep).sanitized()
                    val updatedSchedule = if (schedule.perDayEnabled) {
                        schedule.withDayWindow(selectedDay, updatedWindow)
                    } else {
                        schedule.copy(defaultWindow = updatedWindow)
                    }
                    onScheduleChange(updatedSchedule)
                    editingField = null
                }
            },
        ) {
            val pastelContainer = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
            TimePicker(
                state = timePickerState,
                colors = TimePickerDefaults.colors(
                    clockDialColor = pastelContainer,
                    timeSelectorContainerColor = pastelContainer,
                    timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    timeSelectorContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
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
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.largeIncreased,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            Text(
                                text = stringResource(R.string.pacing_summary_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formattedInterval,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.pacing_summary_subtitle, formattedDuration, limitValue),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    SegmentedSelector(
                        options = listOf(false, true),
                        selected = schedule.perDayEnabled,
                        onSelect = { perDay ->
                            onScheduleChange(schedule.copy(perDayEnabled = perDay))
                        },
                        label = { perDay ->
                            stringResource(
                                if (perDay) R.string.pacing_schedule_by_day else R.string.pacing_schedule_every_day
                            )
                        },
                        vibrationEnabled = vibrationEnabled,
                    )

                    AnimatedVisibility(
                        visible = schedule.perDayEnabled,
                        enter = expandVertically(motion.defaultSpatialSpec()) +
                            fadeIn(motion.defaultEffectsSpec()),
                        exit = shrinkVertically(motion.fastSpatialSpec()) +
                            fadeOut(motion.fastEffectsSpec()),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                            ) {
                                orderedDays.forEachIndexed { index, day ->
                                    val checked = day == selectedDay
                                    val narrowLabel = remember(day, locale) {
                                        day.getDisplayName(TextStyle.NARROW_STANDALONE, locale)
                                    }
                                    val fullLabel = remember(day, locale) {
                                        day.getDisplayName(TextStyle.FULL_STANDALONE, locale)
                                            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
                                    }
                                    ToggleButton(
                                        checked = checked,
                                        onCheckedChange = {
                                            if (!checked) {
                                                HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                                                selectedDayValue = day.value
                                            }
                                        },
                                        shapes = when (index) {
                                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                            orderedDays.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                        },
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        ),
                                        contentPadding = PaddingValues(
                                            horizontal = Spacing.xs,
                                            vertical = Spacing.sm,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .semantics {
                                                role = Role.RadioButton
                                                contentDescription = fullLabel
                                            },
                                    ) {
                                        Text(
                                            text = narrowLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Clip,
                                        )
                                    }
                                }
                            }

                            val dayTitle = remember(selectedDay, locale) {
                                selectedDay.getDisplayName(TextStyle.FULL_STANDALONE, locale)
                                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.pacing_day_header, dayTitle, formattedDuration),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = {
                                        onScheduleChange(schedule.withAllDays(activeWindow))
                                        Toast.makeText(context, appliedAllDaysMsg, Toast.LENGTH_SHORT).show()
                                    },
                                ) {
                                    Text(
                                        text = stringResource(R.string.pacing_apply_all_days),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    val wakeFormatted = remember(activeWindow, locale, is24Hour) {
                        LocalizedDateTimeFormatter.formatLocalTime(activeWindow.wakeLocalTime, locale, is24Hour)
                    }
                    val sleepBaseFormatted = remember(activeWindow, locale, is24Hour) {
                        LocalizedDateTimeFormatter.formatLocalTime(activeWindow.sleepLocalTime, locale, is24Hour)
                    }
                    val sleepFormatted = if (activeWindow.crossesMidnight) {
                        stringResource(R.string.pacing_next_day_suffix, sleepBaseFormatted)
                    } else {
                        sleepBaseFormatted
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                    ) {
                        SettingsRow(
                            title = stringResource(R.string.pacing_wake_up_label),
                            supporting = wakeFormatted,
                            icon = Icons.Filled.WbSunny,
                            index = 0,
                            count = 2,
                            onClick = { editingField = EditingTimeField.WAKE },
                        )
                        SettingsRow(
                            title = stringResource(R.string.pacing_bedtime_label),
                            supporting = sleepFormatted,
                            icon = Icons.Filled.Bedtime,
                            index = 1,
                            count = 2,
                            onClick = { editingField = EditingTimeField.SLEEP },
                        )
                    }

                    SheetHint(stringResource(R.string.pacing_adaptive_hint))
                }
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
