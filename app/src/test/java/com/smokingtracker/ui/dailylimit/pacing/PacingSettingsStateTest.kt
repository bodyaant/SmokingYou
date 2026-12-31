package com.smokingtracker.ui.dailylimit.pacing

import androidx.compose.runtime.saveable.SaverScope
import com.smokingtracker.data.preferences.DailyWakingWindow
import com.smokingtracker.data.preferences.WakingSchedule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

class PacingSettingsStateTest {

    private val saverScope = SaverScope { true }

    @Test
    fun `normalizeDayOfWeekValue clamps values into 1 to 7`() {
        assertEquals(1, PacingSettingsState.normalizeDayOfWeekValue(-3))
        assertEquals(1, PacingSettingsState.normalizeDayOfWeekValue(0))
        assertEquals(1, PacingSettingsState.normalizeDayOfWeekValue(1))
        assertEquals(4, PacingSettingsState.normalizeDayOfWeekValue(4))
        assertEquals(7, PacingSettingsState.normalizeDayOfWeekValue(7))
        assertEquals(7, PacingSettingsState.normalizeDayOfWeekValue(12))
        assertEquals(1, PacingSettingsState(initialSelectedDayValue = 0).selectedDayValue)
        assertEquals(7, PacingSettingsState(initialSelectedDayValue = 9).selectedDayValue)
    }

    @Test
    fun `orderedWeekDays rotates week starting from given first day`() {
        assertEquals(
            listOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY,
                DayOfWeek.SUNDAY,
            ),
            PacingSettingsState.orderedWeekDays(DayOfWeek.MONDAY),
        )
        assertEquals(
            listOf(
                DayOfWeek.SUNDAY,
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY,
            ),
            PacingSettingsState.orderedWeekDays(DayOfWeek.SUNDAY),
        )
        assertEquals(
            listOf(
                DayOfWeek.SATURDAY,
                DayOfWeek.SUNDAY,
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
            ),
            PacingSettingsState.orderedWeekDays(DayOfWeek.SATURDAY),
        )
    }

    @Test
    fun `activeWindowFor returns default in every day mode and override or fallback in per day mode`() {
        val defaultWindow = DailyWakingWindow(wakeMinutes = 8 * 60, sleepMinutes = 22 * 60)
        val satWindow = DailyWakingWindow(wakeMinutes = 10 * 60, sleepMinutes = 2 * 60)
        val everyDaySchedule = WakingSchedule(
            defaultWindow = defaultWindow,
            perDayEnabled = false,
            dayOverrides = mapOf("6" to satWindow),
        )
        assertEquals(defaultWindow, PacingSettingsState.activeWindowFor(everyDaySchedule, DayOfWeek.SATURDAY))

        val perDaySchedule = everyDaySchedule.copy(perDayEnabled = true)
        assertEquals(satWindow, PacingSettingsState.activeWindowFor(perDaySchedule, DayOfWeek.SATURDAY))
        assertEquals(defaultWindow, PacingSettingsState.activeWindowFor(perDaySchedule, DayOfWeek.MONDAY))

        val invalidDefault = WakingSchedule(
            defaultWindow = DailyWakingWindow(wakeMinutes = 9 * 60, sleepMinutes = 9 * 60),
            perDayEnabled = false,
        )
        assertEquals(DailyWakingWindow.DEFAULT, PacingSettingsState.activeWindowFor(invalidDefault, DayOfWeek.TUESDAY))
    }

    @Test
    fun `pickerInitialTime decomposes normal and wrap-around minutes`() {
        val window = DailyWakingWindow(wakeMinutes = 7 * 60 + 35, sleepMinutes = 23 * 60 + 15)
        assertEquals(
            PacingTimePickerInitial(hour = 7, minute = 35),
            PacingSettingsState.pickerInitialTime(window, EditingTimeField.WAKE),
        )
        assertEquals(
            PacingTimePickerInitial(hour = 23, minute = 15),
            PacingSettingsState.pickerInitialTime(window, EditingTimeField.SLEEP),
        )

        val wrappedWindow = DailyWakingWindow(wakeMinutes = -30, sleepMinutes = 1440 + 95)
        assertEquals(
            PacingTimePickerInitial(hour = 23, minute = 30),
            PacingSettingsState.pickerInitialTime(wrappedWindow, EditingTimeField.WAKE),
        )
        assertEquals(
            PacingTimePickerInitial(hour = 1, minute = 35),
            PacingSettingsState.pickerInitialTime(wrappedWindow, EditingTimeField.SLEEP),
        )
    }

    @Test
    fun `applyPickedTime rejects durations below 1 hour or above 23 hours and keeps dialog open`() {
        val schedule = WakingSchedule(
            defaultWindow = DailyWakingWindow(wakeMinutes = 8 * 60, sleepMinutes = 22 * 60),
            perDayEnabled = false,
        )
        val state = PacingSettingsState(
            initialSelectedDayValue = DayOfWeek.WEDNESDAY.value,
            initialEditingField = EditingTimeField.SLEEP,
        )

        // 30 minutes duration (< 1h)
        val tooShort = state.applyPickedTime(schedule, EditingTimeField.SLEEP, hour = 8, minute = 30)
        assertEquals(PacingTimePickOutcome.InvalidWindow, tooShort)
        assertEquals(EditingTimeField.SLEEP, state.editingField)

        // 23h 30m duration (> 23h)
        val tooLong = state.applyPickedTime(schedule, EditingTimeField.SLEEP, hour = 7, minute = 30)
        assertEquals(PacingTimePickOutcome.InvalidWindow, tooLong)
        assertEquals(EditingTimeField.SLEEP, state.editingField)

        // 0m (same time)
        val zeroDuration = state.applyPickedTime(schedule, EditingTimeField.SLEEP, hour = 8, minute = 0)
        assertEquals(PacingTimePickOutcome.InvalidWindow, zeroDuration)
        assertEquals(EditingTimeField.SLEEP, state.editingField)

        // Exact duration boundaries: 59m invalid vs 60m valid; 23h01m invalid vs 23h00m valid
        assertEquals(
            PacingTimePickOutcome.InvalidWindow,
            state.applyPickedTime(schedule, EditingTimeField.SLEEP, hour = 8, minute = 59),
        )
        assertEquals(EditingTimeField.SLEEP, state.editingField)
        assertTrue(
            state.applyPickedTime(schedule, EditingTimeField.SLEEP, hour = 9, minute = 0) is PacingTimePickOutcome.Updated,
        )
        assertNull(state.editingField)

        state.startEditing(EditingTimeField.SLEEP)
        assertEquals(
            PacingTimePickOutcome.InvalidWindow,
            state.applyPickedTime(schedule, EditingTimeField.SLEEP, hour = 7, minute = 59),
        )
        assertEquals(EditingTimeField.SLEEP, state.editingField)
        assertTrue(
            state.applyPickedTime(schedule, EditingTimeField.SLEEP, hour = 7, minute = 0) is PacingTimePickOutcome.Updated,
        )

        // Midnight-crossing boundaries: 23:30..00:29 invalid vs 23:30..00:30 valid
        val lateWake = WakingSchedule(
            defaultWindow = DailyWakingWindow(wakeMinutes = 23 * 60 + 30, sleepMinutes = 6 * 60),
            perDayEnabled = false,
        )
        state.startEditing(EditingTimeField.SLEEP)
        assertEquals(
            PacingTimePickOutcome.InvalidWindow,
            state.applyPickedTime(lateWake, EditingTimeField.SLEEP, hour = 0, minute = 29),
        )
        assertEquals(EditingTimeField.SLEEP, state.editingField)
        assertTrue(
            state.applyPickedTime(lateWake, EditingTimeField.SLEEP, hour = 0, minute = 30) is PacingTimePickOutcome.Updated,
        )

        // Invalid edit on WAKE keeps editingField as WAKE
        state.startEditing(EditingTimeField.WAKE)
        assertEquals(
            PacingTimePickOutcome.InvalidWindow,
            state.applyPickedTime(schedule, EditingTimeField.WAKE, hour = 21, minute = 30),
        )
        assertEquals(EditingTimeField.WAKE, state.editingField)
    }

    @Test
    fun `applyPickedTime updates default or per day schedule and preserves overrides when per day is off`() {
        val satOverride = DailyWakingWindow(wakeMinutes = 11 * 60, sleepMinutes = 1 * 60)
        val everyDaySchedule = WakingSchedule(
            defaultWindow = DailyWakingWindow(wakeMinutes = 7 * 60, sleepMinutes = 23 * 60),
            perDayEnabled = false,
            dayOverrides = mapOf("6" to satOverride),
        )
        val state = PacingSettingsState(
            initialSelectedDayValue = DayOfWeek.MONDAY.value,
            initialEditingField = EditingTimeField.WAKE,
        )

        val updatedDefault = state.applyPickedTime(everyDaySchedule, EditingTimeField.WAKE, hour = 9, minute = 0)
        assertTrue(updatedDefault is PacingTimePickOutcome.Updated)
        val nextEveryDay = (updatedDefault as PacingTimePickOutcome.Updated).schedule
        assertEquals(DailyWakingWindow(wakeMinutes = 9 * 60, sleepMinutes = 23 * 60), nextEveryDay.defaultWindow)
        assertEquals(satOverride, nextEveryDay.dayOverrides["6"])
        assertNull(state.editingField)

        // Per-day overnight window update
        val perDaySchedule = nextEveryDay.copy(perDayEnabled = true)
        state.selectDay(DayOfWeek.FRIDAY)
        state.startEditing(EditingTimeField.SLEEP)
        val updatedPerDay = state.applyPickedTime(perDaySchedule, EditingTimeField.SLEEP, hour = 2, minute = 0)
        assertTrue(updatedPerDay is PacingTimePickOutcome.Updated)
        val nextPerDay = (updatedPerDay as PacingTimePickOutcome.Updated).schedule
        assertEquals(
            DailyWakingWindow(wakeMinutes = 9 * 60, sleepMinutes = 2 * 60),
            nextPerDay.windowForDay(DayOfWeek.FRIDAY),
        )
        assertEquals(nextEveryDay.defaultWindow, nextPerDay.defaultWindow)
        assertEquals(satOverride, nextPerDay.windowForDay(DayOfWeek.SATURDAY))
        assertNull(state.editingField)

        // Editing a day with an existing override preserves its sleepMinutes instead of reading defaultWindow
        state.selectDay(DayOfWeek.SATURDAY)
        state.startEditing(EditingTimeField.WAKE)
        val updatedExistingOverride = state.applyPickedTime(nextPerDay, EditingTimeField.WAKE, hour = 12, minute = 0)
        assertTrue(updatedExistingOverride is PacingTimePickOutcome.Updated)
        val satUpdated = (updatedExistingOverride as PacingTimePickOutcome.Updated).schedule
        assertEquals(
            DailyWakingWindow(wakeMinutes = 12 * 60, sleepMinutes = 1 * 60),
            satUpdated.windowForDay(DayOfWeek.SATURDAY),
        )
        assertEquals(nextEveryDay.defaultWindow, satUpdated.defaultWindow)
        assertNull(state.editingField)
    }

    @Test
    fun `state transitions and schedule helpers update day dialog and all-day copy`() {
        val state = PacingSettingsState(initialSelectedDayValue = DayOfWeek.MONDAY.value)
        assertEquals(DayOfWeek.MONDAY, state.selectedDay)
        assertNull(state.editingField)

        state.startEditing(EditingTimeField.WAKE)
        assertEquals(EditingTimeField.WAKE, state.editingField)
        state.dismissTimePicker()
        assertNull(state.editingField)

        val schedule = WakingSchedule(
            defaultWindow = DailyWakingWindow(wakeMinutes = 7 * 60, sleepMinutes = 23 * 60),
            perDayEnabled = true,
            dayOverrides = mapOf(
                "6" to DailyWakingWindow(wakeMinutes = 10 * 60, sleepMinutes = 2 * 60),
                "7" to DailyWakingWindow(wakeMinutes = 11 * 60, sleepMinutes = 22 * 60),
            ),
        )
        state.selectDay(DayOfWeek.SATURDAY)
        val appliedAll = state.applyWindowToAllDays(schedule)
        assertEquals(DailyWakingWindow(wakeMinutes = 10 * 60, sleepMinutes = 2 * 60), appliedAll.defaultWindow)
        assertTrue(appliedAll.dayOverrides.isEmpty())

        val disabledPerDay = state.setPerDayEnabled(schedule, perDayEnabled = false)
        assertFalse(disabledPerDay.perDayEnabled)
        assertEquals(schedule.dayOverrides, disabledPerDay.dayOverrides)
    }

    @Test
    fun `formatDayDisplayName formats localized labels with optional capitalization`() {
        val enMonday = PacingSettingsState.formatDayDisplayName(
            day = DayOfWeek.MONDAY,
            style = TextStyle.FULL_STANDALONE,
            locale = Locale.US,
            capitalize = true,
        )
        assertEquals("Monday", enMonday)

        val ruLocale = Locale.forLanguageTag("ru")
        val ruMonday = PacingSettingsState.formatDayDisplayName(
            day = DayOfWeek.MONDAY,
            style = TextStyle.FULL_STANDALONE,
            locale = ruLocale,
            capitalize = true,
        )
        val ruMondayLower = PacingSettingsState.formatDayDisplayName(
            day = DayOfWeek.MONDAY,
            style = TextStyle.FULL_STANDALONE,
            locale = ruLocale,
            capitalize = false,
        )
        assertTrue(ruMonday.isNotEmpty())
        assertTrue(ruMonday[0].isUpperCase())
        assertEquals(ruMonday.lowercase(ruLocale), ruMondayLower.lowercase(ruLocale))
        assertTrue(ruMondayLower[0].isLowerCase())

        val enNarrow = PacingSettingsState.formatDayDisplayName(
            day = DayOfWeek.WEDNESDAY,
            style = TextStyle.NARROW_STANDALONE,
            locale = Locale.US,
            capitalize = false,
        )
        assertEquals("W", enNarrow)
    }

    @Test
    fun `Saver round trips states without enum names and falls back on malformed lists`() {
        val cases = listOf(
            PacingSettingsState(DayOfWeek.MONDAY.value, null) to listOf(1, 0),
            PacingSettingsState(DayOfWeek.WEDNESDAY.value, EditingTimeField.WAKE) to listOf(3, 1),
            PacingSettingsState(DayOfWeek.SUNDAY.value, EditingTimeField.SLEEP) to listOf(7, 2),
        )
        for ((case, expectedPayload) in cases) {
            val saved = with(PacingSettingsState.Saver) {
                with(saverScope) { save(case) }
            }!!
            assertTrue(saved is List<*>)
            val savedList = saved as List<*>
            assertEquals(expectedPayload, savedList)
            assertTrue(savedList.all { it is Int })
            val restored = with(PacingSettingsState.Saver) { restore(saved) }!!
            assertEquals(case.selectedDayValue, restored.selectedDayValue)
            assertEquals(case.editingField, restored.editingField)
        }

        val empty = with(PacingSettingsState.Saver) { restore(emptyList<Any>()) }!!
        assertEquals(DayOfWeek.MONDAY.value, empty.selectedDayValue)
        assertNull(empty.editingField)

        val lowerBound = with(PacingSettingsState.Saver) { restore(listOf(0, -1)) }!!
        assertEquals(DayOfWeek.MONDAY.value, lowerBound.selectedDayValue)
        assertNull(lowerBound.editingField)

        val truncated = with(PacingSettingsState.Saver) { restore(listOf(5)) }!!
        assertEquals(DayOfWeek.MONDAY.value, truncated.selectedDayValue)
        assertNull(truncated.editingField)

        val wrongTypes = with(PacingSettingsState.Saver) { restore(listOf("bad", "WAKE")) }!!
        assertEquals(DayOfWeek.MONDAY.value, wrongTypes.selectedDayValue)
        assertNull(wrongTypes.editingField)

        val outOfRange = with(PacingSettingsState.Saver) { restore(listOf(99, 77)) }!!
        assertEquals(DayOfWeek.SUNDAY.value, outOfRange.selectedDayValue)
        assertNull(outOfRange.editingField)
    }
}
