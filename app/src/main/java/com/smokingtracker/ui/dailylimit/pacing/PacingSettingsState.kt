package com.smokingtracker.ui.dailylimit.pacing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.smokingtracker.data.preferences.DailyWakingWindow
import com.smokingtracker.data.preferences.WakingSchedule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

internal enum class EditingTimeField {
    WAKE,
    SLEEP,
}

internal sealed interface PacingTimePickOutcome {
    data class Updated(val schedule: WakingSchedule) : PacingTimePickOutcome
    data object InvalidWindow : PacingTimePickOutcome
}

@Immutable
internal data class PacingTimePickerInitial(
    val hour: Int,
    val minute: Int,
)

@Stable
internal class PacingSettingsState(
    initialSelectedDayValue: Int,
    initialEditingField: EditingTimeField? = null,
) {
    var selectedDayValue by mutableIntStateOf(normalizeDayOfWeekValue(initialSelectedDayValue))
        private set

    val selectedDay: DayOfWeek
        get() = DayOfWeek.of(selectedDayValue)

    var editingField by mutableStateOf(initialEditingField)
        private set

    fun selectDay(day: DayOfWeek) {
        selectedDayValue = day.value
    }

    fun startEditing(field: EditingTimeField) {
        editingField = field
    }

    fun dismissTimePicker() {
        editingField = null
    }

    private fun resolveActiveWindow(schedule: WakingSchedule): DailyWakingWindow =
        activeWindowFor(schedule, selectedDay)

    fun applyPickedTime(
        schedule: WakingSchedule,
        field: EditingTimeField,
        hour: Int,
        minute: Int,
    ): PacingTimePickOutcome {
        val outcome = applyPickedTime(
            schedule = schedule,
            selectedDay = selectedDay,
            field = field,
            hour = hour,
            minute = minute,
        )
        if (outcome is PacingTimePickOutcome.Updated) {
            editingField = null
        }
        return outcome
    }

    fun applyWindowToAllDays(schedule: WakingSchedule): WakingSchedule =
        schedule.withAllDays(resolveActiveWindow(schedule))

    fun setPerDayEnabled(schedule: WakingSchedule, perDayEnabled: Boolean): WakingSchedule =
        schedule.copy(perDayEnabled = perDayEnabled)

    companion object {
        private const val FIELD_TAG_NONE = 0
        private const val FIELD_TAG_WAKE = 1
        private const val FIELD_TAG_SLEEP = 2

        fun encodeEditingField(field: EditingTimeField?): Int = when (field) {
            null -> FIELD_TAG_NONE
            EditingTimeField.WAKE -> FIELD_TAG_WAKE
            EditingTimeField.SLEEP -> FIELD_TAG_SLEEP
        }

        fun decodeEditingField(tag: Int): EditingTimeField? = when (tag) {
            FIELD_TAG_WAKE -> EditingTimeField.WAKE
            FIELD_TAG_SLEEP -> EditingTimeField.SLEEP
            else -> null
        }

        fun normalizeDayOfWeekValue(value: Int): Int = value.coerceIn(1, 7)

        fun orderedWeekDays(weekStartDay: DayOfWeek): List<DayOfWeek> =
            (0 until 7).map { weekStartDay.plus(it.toLong()) }

        fun activeWindowFor(schedule: WakingSchedule, selectedDay: DayOfWeek): DailyWakingWindow =
            if (schedule.perDayEnabled) {
                schedule.windowForDay(selectedDay)
            } else {
                schedule.defaultWindow.sanitized()
            }

        fun pickerInitialTime(
            window: DailyWakingWindow,
            field: EditingTimeField,
        ): PacingTimePickerInitial {
            val initialMinutes = if (field == EditingTimeField.WAKE) {
                window.wakeMinutes
            } else {
                window.sleepMinutes
            }
            val normalizedInitial = DailyWakingWindow.normalizeMinuteOfDay(initialMinutes)
            return PacingTimePickerInitial(
                hour = normalizedInitial / 60,
                minute = normalizedInitial % 60,
            )
        }

        fun applyPickedTime(
            schedule: WakingSchedule,
            selectedDay: DayOfWeek,
            field: EditingTimeField,
            hour: Int,
            minute: Int,
        ): PacingTimePickOutcome {
            val activeWindow = activeWindowFor(schedule, selectedDay)
            val pickedMinutes = hour * 60 + minute
            val newWake = if (field == EditingTimeField.WAKE) pickedMinutes else activeWindow.wakeMinutes
            val newSleep = if (field == EditingTimeField.SLEEP) pickedMinutes else activeWindow.sleepMinutes
            if (!DailyWakingWindow.isValidDuration(newWake, newSleep)) {
                return PacingTimePickOutcome.InvalidWindow
            }
            val updatedWindow = DailyWakingWindow(
                wakeMinutes = newWake,
                sleepMinutes = newSleep,
            ).sanitized()
            val updatedSchedule = if (schedule.perDayEnabled) {
                schedule.withDayWindow(selectedDay, updatedWindow)
            } else {
                schedule.copy(defaultWindow = updatedWindow)
            }
            return PacingTimePickOutcome.Updated(updatedSchedule)
        }

        fun formatDayDisplayName(
            day: DayOfWeek,
            style: TextStyle,
            locale: Locale,
            capitalize: Boolean = false,
        ): String {
            val raw = day.getDisplayName(style, locale)
            return if (capitalize) {
                raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
            } else {
                raw
            }
        }

        val Saver: Saver<PacingSettingsState, Any> = listSaver<PacingSettingsState, Any>(
            save = { state ->
                listOf(
                    state.selectedDayValue,
                    encodeEditingField(state.editingField),
                )
            },
            restore = { saved ->
                if (saved.size < 2) {
                    PacingSettingsState(
                        initialSelectedDayValue = DayOfWeek.MONDAY.value,
                        initialEditingField = null,
                    )
                } else {
                    val dayVal = (saved[0] as? Int)?.let(::normalizeDayOfWeekValue)
                        ?: DayOfWeek.MONDAY.value
                    val field = (saved[1] as? Int)?.let(::decodeEditingField)
                    PacingSettingsState(
                        initialSelectedDayValue = dayVal,
                        initialEditingField = field,
                    )
                }
            },
        )
    }
}

@Composable
internal fun rememberPacingSettingsState(
    initialDayValue: Int? = null,
): PacingSettingsState = rememberSaveable(saver = PacingSettingsState.Saver) {
    PacingSettingsState(
        initialSelectedDayValue = initialDayValue ?: LocalDate.now().dayOfWeek.value,
    )
}
