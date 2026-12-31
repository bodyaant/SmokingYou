package com.smokingtracker.ui.dailylimit.pacing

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
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.smokingtracker.R
import com.smokingtracker.data.preferences.DailyWakingWindow
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.ui.designsystem.AppTimePickerDialog
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsRow
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PacingSettingsExpandedContent(
    schedule: WakingSchedule,
    activeWindow: DailyWakingWindow,
    orderedDays: List<DayOfWeek>,
    selectedDay: DayOfWeek,
    formattedInterval: String,
    formattedDuration: String,
    limitValue: Int,
    locale: Locale,
    is24Hour: Boolean,
    vibrationEnabled: Boolean,
    haptic: HapticFeedback,
    onPerDayEnabledChange: (Boolean) -> Unit,
    onSelectDay: (DayOfWeek) -> Unit,
    onApplyAllDays: () -> Unit,
    onWakeClick: () -> Unit,
    onSleepClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        PacingIntervalSummaryCard(
            formattedInterval = formattedInterval,
            formattedDuration = formattedDuration,
            limitValue = limitValue,
        )

        SegmentedSelector(
            options = listOf(false, true),
            selected = schedule.perDayEnabled,
            onSelect = onPerDayEnabledChange,
            label = { perDay ->
                stringResource(
                    if (perDay) R.string.pacing_schedule_by_day else R.string.pacing_schedule_every_day,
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
            PacingWeekdaySelector(
                orderedDays = orderedDays,
                selectedDay = selectedDay,
                formattedDuration = formattedDuration,
                locale = locale,
                vibrationEnabled = vibrationEnabled,
                haptic = haptic,
                onSelectDay = onSelectDay,
                onApplyAllDays = onApplyAllDays,
            )
        }

        PacingWindowRows(
            activeWindow = activeWindow,
            locale = locale,
            is24Hour = is24Hour,
            onWakeClick = onWakeClick,
            onSleepClick = onSleepClick,
        )

        SheetHint(stringResource(R.string.pacing_adaptive_hint))
    }
}

@Composable
internal fun PacingIntervalSummaryCard(
    formattedInterval: String,
    formattedDuration: String,
    limitValue: Int,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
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
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PacingWeekdaySelector(
    orderedDays: List<DayOfWeek>,
    selectedDay: DayOfWeek,
    formattedDuration: String,
    locale: Locale,
    vibrationEnabled: Boolean,
    haptic: HapticFeedback,
    onSelectDay: (DayOfWeek) -> Unit,
    onApplyAllDays: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            orderedDays.forEachIndexed { index, day ->
                val checked = day == selectedDay
                val narrowLabel = remember(day, locale) {
                    PacingSettingsState.formatDayDisplayName(day, TextStyle.NARROW_STANDALONE, locale)
                }
                val fullLabel = remember(day, locale) {
                    PacingSettingsState.formatDayDisplayName(day, TextStyle.FULL_STANDALONE, locale, capitalize = true)
                }
                ToggleButton(
                    checked = checked,
                    onCheckedChange = {
                        if (!checked) {
                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                            onSelectDay(day)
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
            PacingSettingsState.formatDayDisplayName(selectedDay, TextStyle.FULL_STANDALONE, locale, capitalize = true)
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
            TextButton(onClick = onApplyAllDays) {
                Text(
                    text = stringResource(R.string.pacing_apply_all_days),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun PacingWindowRows(
    activeWindow: DailyWakingWindow,
    locale: Locale,
    is24Hour: Boolean,
    onWakeClick: () -> Unit,
    onSleepClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        SettingsRow(
            title = stringResource(R.string.pacing_wake_up_label),
            supporting = wakeFormatted,
            icon = Icons.Filled.WbSunny,
            index = 0,
            count = 2,
            onClick = onWakeClick,
        )
        SettingsRow(
            title = stringResource(R.string.pacing_bedtime_label),
            supporting = sleepFormatted,
            icon = Icons.Filled.Bedtime,
            index = 1,
            count = 2,
            onClick = onSleepClick,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PacingTimePickerDialog(
    field: EditingTimeField,
    initialTime: PacingTimePickerInitial,
    is24Hour: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
) {
    val timePickerState = remember(field, initialTime, is24Hour) {
        TimePickerState(
            initialHour = initialTime.hour,
            initialMinute = initialTime.minute,
            is24Hour = is24Hour,
        )
    }
    val pickerTitle = stringResource(
        if (field == EditingTimeField.WAKE) R.string.pacing_wake_up_label else R.string.pacing_bedtime_label,
    )
    AppTimePickerDialog(
        title = pickerTitle,
        onDismissRequest = onDismiss,
        onConfirm = { onConfirm(timePickerState.hour, timePickerState.minute) },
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
