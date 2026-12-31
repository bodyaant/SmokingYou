package com.smokingtracker.ui.baseline

import androidx.compose.runtime.saveable.SaverScope
import com.smokingtracker.MIN_VALID_HISTORICAL_MILLIS
import com.smokingtracker.data.AppMode
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.subtractYearsMillis
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneOffset

class BaselineFormStateTest {

    private val saverScope = SaverScope { true }
    private val utc = ZoneOffset.UTC
    private val nowMillis = LocalDate.of(2026, 6, 15).atTime(14, 30).toInstant(utc).toEpochMilli()
    private val quitDateMillis = LocalDate.of(2026, 1, 10).atTime(9, 15).toInstant(utc).toEpochMilli()
    private val validStartMillis = LocalDate.of(2021, 1, 10).atStartOfDay(utc).toInstant().toEpochMilli()

    @Test
    fun `normalizeDailyAvg clamps valid values and falls back to default for non positive input`() {
        assertEquals(BaselineFormState.DEFAULT_DAILY_AVG, BaselineFormState.normalizeDailyAvg(0))
        assertEquals(BaselineFormState.DEFAULT_DAILY_AVG, BaselineFormState.normalizeDailyAvg(-12))
        assertEquals(BaselineFormState.MIN_DAILY_AVG, BaselineFormState.normalizeDailyAvg(1))
        assertEquals(17, BaselineFormState.normalizeDailyAvg(17))
        assertEquals(BaselineFormState.MAX_DAILY_AVG, BaselineFormState.normalizeDailyAvg(50))
        assertEquals(BaselineFormState.MAX_DAILY_AVG, BaselineFormState.normalizeDailyAvg(99))
    }

    @Test
    fun `reference and max allowed dates respect app mode and quit date bounds`() {
        assertEquals(
            nowMillis,
            BaselineFormState.resolveReferenceEndMillis(AppMode.TRACKING, quitDateMillis, nowMillis),
        )
        assertEquals(
            quitDateMillis,
            BaselineFormState.resolveReferenceEndMillis(AppMode.SMOKE_FREE, quitDateMillis, nowMillis),
        )
        assertEquals(
            nowMillis,
            BaselineFormState.resolveReferenceEndMillis(AppMode.SMOKE_FREE, 0L, nowMillis),
        )
        assertEquals(
            nowMillis,
            BaselineFormState.resolveReferenceEndMillis(AppMode.SMOKE_FREE, nowMillis + 10_000L, nowMillis),
        )

        val todayStart = startOfDayMillis(nowMillis, utc)
        val quitDayStart = startOfDayMillis(quitDateMillis, utc)
        assertEquals(
            todayStart,
            BaselineFormState.resolveMaxAllowedExclusiveMillis(AppMode.TRACKING, quitDateMillis, nowMillis, utc),
        )
        assertEquals(
            quitDayStart,
            BaselineFormState.resolveMaxAllowedExclusiveMillis(AppMode.SMOKE_FREE, quitDateMillis, nowMillis, utc),
        )
        assertEquals(
            todayStart,
            BaselineFormState.resolveMaxAllowedExclusiveMillis(AppMode.SMOKE_FREE, 0L, nowMillis, utc),
        )
        assertEquals(
            todayStart,
            BaselineFormState.resolveMaxAllowedExclusiveMillis(AppMode.SMOKE_FREE, nowMillis + 10_000L, nowMillis, utc),
        )

        assertEquals(
            quitDayStart - 1L,
            BaselineFormState.resolveDatePickerMaxDateMillis(quitDayStart),
        )
        assertEquals(
            MIN_VALID_HISTORICAL_MILLIS,
            BaselineFormState.resolveDatePickerMaxDateMillis(MIN_VALID_HISTORICAL_MILLIS),
        )
    }

    @Test
    fun `default start date preset matching date validity and duration badge rules behave accurately`() {
        val threeYearsBeforeQuit = subtractYearsMillis(quitDateMillis, BaselineFormState.DEFAULT_DURATION_YEARS, utc)
        assertEquals(
            validStartMillis,
            BaselineFormState.resolveDefaultStartDate(validStartMillis, quitDateMillis, utc),
        )
        assertEquals(
            threeYearsBeforeQuit,
            BaselineFormState.resolveDefaultStartDate(0L, quitDateMillis, utc),
        )
        assertEquals(
            threeYearsBeforeQuit,
            BaselineFormState.resolveDefaultStartDate(MIN_VALID_HISTORICAL_MILLIS - 1L, quitDateMillis, utc),
        )

        for (years in BaselineFormState.DURATION_YEAR_PRESETS) {
            val presetMillis = subtractYearsMillis(quitDateMillis, years, utc)
            assertEquals(years, BaselineFormState.resolveSelectedPresetYears(presetMillis, quitDateMillis, utc))
        }
        val nonPresetMillis = LocalDate.of(2024, 5, 20).atStartOfDay(utc).toInstant().toEpochMilli()
        assertNull(BaselineFormState.resolveSelectedPresetYears(nonPresetMillis, quitDateMillis, utc))

        val quitDayStart = startOfDayMillis(quitDateMillis, utc)
        assertFalse(BaselineFormState.isStartDateValid(0L, quitDayStart))
        assertFalse(BaselineFormState.isStartDateValid(MIN_VALID_HISTORICAL_MILLIS - 1L, quitDayStart))
        assertTrue(BaselineFormState.isStartDateValid(MIN_VALID_HISTORICAL_MILLIS, quitDayStart))
        assertTrue(BaselineFormState.isStartDateValid(quitDayStart - 1L, quitDayStart))
        assertFalse(BaselineFormState.isStartDateValid(quitDayStart, quitDayStart))

        assertTrue(BaselineFormState.shouldUseYearsOnlyDurationBadge(yearsInt = 3, monthsInt = 0))
        assertFalse(BaselineFormState.shouldUseYearsOnlyDurationBadge(yearsInt = 0, monthsInt = 0))
        assertFalse(BaselineFormState.shouldUseYearsOnlyDurationBadge(yearsInt = 3, monthsInt = 4))
    }

    @Test
    fun `effective preview end millis and baseline preview calculation handle past and future start dates`() {
        assertEquals(
            quitDateMillis,
            BaselineFormState.resolveEffectivePreviewEndMillis(validStartMillis, quitDateMillis, nowMillis),
        )
        assertEquals(
            nowMillis,
            BaselineFormState.resolveEffectivePreviewEndMillis(quitDateMillis, quitDateMillis, nowMillis),
        )

        val preview = BaselineFormState.calculateBaselinePreview(
            selectedStartDate = validStartMillis,
            dailyAvg = 20,
            packPrice = 10f,
            packSize = 20,
            referenceEndMillis = quitDateMillis,
            nowMillis = nowMillis,
            zoneId = utc,
        )
        assertEquals(5, preview.yearsInt)
        assertTrue(preview.packYears > 4.5f)
        assertTrue(preview.estimatedPastCigarettes > 30_000L)
        assertTrue(preview.estimatedPastCost > 15_000.0)
    }

    @Test
    fun `mutations sync guard dialog transitions and save payload enforce form invariants`() {
        val initialSource = BaselineFormSource(
            hasBaseline = true,
            historicalStartDate = validStartMillis,
            historicalDailyAvg = 10,
            referenceEndMillis = quitDateMillis,
        )
        val state = BaselineFormState.fromSource(initialSource, utc)
        assertFalse(state.userModified)
        assertEquals(10, state.dailyAvg)
        assertEquals(validStartMillis, state.selectedStartDate)
        assertEquals(BaselineDialogState.None, state.dialogState)

        // Clean state syncs from updated source.
        val secondStart = subtractYearsMillis(quitDateMillis, 10, utc)
        state.syncFromSource(
            BaselineFormSource(
                hasBaseline = true,
                historicalStartDate = secondStart,
                historicalDailyAvg = 25,
                referenceEndMillis = quitDateMillis,
            ),
            utc,
        )
        assertEquals(secondStart, state.selectedStartDate)
        assertEquals(25, state.dailyAvg)

        // Slider returning same rounded int marks modified without tick signal.
        assertFalse(state.onDailyAvgSliderChange(25.2f))
        assertTrue(state.userModified)
        assertTrue(state.onDailyAvgSliderChange(26.6f))
        assertEquals(27, state.dailyAvg)

        // Once modified, syncFromSource is ignored.
        state.syncFromSource(initialSource, utc)
        assertEquals(secondStart, state.selectedStartDate)
        assertEquals(27, state.dailyAvg)

        // Boundary increments and decrements.
        state.onDailyAvgSelect(BaselineFormState.MIN_DAILY_AVG)
        assertFalse(state.decrementDailyAvg())
        assertTrue(state.incrementDailyAvg())
        assertEquals(2, state.dailyAvg)
        state.onDailyAvgSelect(BaselineFormState.MAX_DAILY_AVG)
        assertFalse(state.incrementDailyAvg())
        assertTrue(state.decrementDailyAvg())
        assertEquals(49, state.dailyAvg)

        // Preset selection and date picker callback.
        state.selectDurationPreset(5, quitDateMillis, utc)
        assertEquals(subtractYearsMillis(quitDateMillis, 5, utc), state.selectedStartDate)
        val pickedUtc = LocalDate.of(2020, 3, 15).atStartOfDay(utc).toInstant().toEpochMilli()
        state.onDatePicked(pickedUtc, nowMillis, utc)
        assertEquals(pickedUtc, state.selectedStartDate)

        // Dialog transitions.
        state.openDatePicker()
        assertEquals(BaselineDialogState.DatePicker, state.dialogState)
        state.openResetConfirmation()
        assertEquals(BaselineDialogState.ResetConfirmation, state.dialogState)
        state.dismissDialog()
        assertEquals(BaselineDialogState.None, state.dialogState)

        // Save payload respects validity.
        val quitDayStart = startOfDayMillis(quitDateMillis, utc)
        val validPayload = state.buildSavePayload(quitDayStart)
        assertNotNull(validPayload)
        assertEquals(pickedUtc, validPayload!!.startDate)
        assertEquals(49, validPayload.dailyAvg)

        state.onDatePicked(quitDateMillis, nowMillis, utc)
        assertNull(state.buildSavePayload(quitDayStart))
    }

    @Test
    fun `Saver round trips all dialog states and falls back safely on malformed input`() {
        val dialogs = listOf(
            BaselineDialogState.None,
            BaselineDialogState.DatePicker,
            BaselineDialogState.ResetConfirmation,
        )
        for ((index, dialog) in dialogs.withIndex()) {
            val original = BaselineFormState(
                initialUserModified = index != 0,
                initialSelectedStartDate = validStartMillis + index * 86_400_000L,
                initialDailyAvg = 10 + index * 7,
                initialDialogState = dialog,
            )
            val restored = with(BaselineFormState.Saver) {
                val saved = with(saverScope) { save(original) }!!
                restore(saved)
            }!!
            assertEquals(original.userModified, restored.userModified)
            assertEquals(original.selectedStartDate, restored.selectedStartDate)
            assertEquals(original.dailyAvg, restored.dailyAvg)
            assertEquals(original.dialogState, restored.dialogState)
        }

        val truncated = with(BaselineFormState.Saver) { restore(listOf(true, validStartMillis)) }!!
        assertFalse(truncated.userModified)
        assertEquals(0L, truncated.selectedStartDate)
        assertEquals(BaselineFormState.DEFAULT_DAILY_AVG, truncated.dailyAvg)
        assertEquals(BaselineDialogState.None, truncated.dialogState)

        val corrupted = with(BaselineFormState.Saver) {
            restore(listOf("bad", "long", 999, 77))
        }!!
        assertFalse(corrupted.userModified)
        assertEquals(0L, corrupted.selectedStartDate)
        assertEquals(BaselineFormState.MAX_DAILY_AVG, corrupted.dailyAvg)
        assertEquals(BaselineDialogState.None, corrupted.dialogState)
    }
}
