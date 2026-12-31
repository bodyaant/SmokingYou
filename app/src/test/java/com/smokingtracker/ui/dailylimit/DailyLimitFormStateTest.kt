package com.smokingtracker.ui.dailylimit

import androidx.compose.runtime.saveable.SaverScope
import com.smokingtracker.data.preferences.DailyWakingWindow
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.domain.statistics.TaperingCalculator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DailyLimitFormStateTest {

    private val saverScope = SaverScope { true }

    @Test
    fun `normalization helpers enforce valid limit and tapering interval bounds`() {
        assertEquals(TaperingCalculator.DEFAULT_DAILY_LIMIT, DailyLimitFormState.normalizeDailyLimitValue(0))
        assertEquals(TaperingCalculator.DEFAULT_DAILY_LIMIT, DailyLimitFormState.normalizeDailyLimitValue(-5))
        assertEquals(12, DailyLimitFormState.normalizeDailyLimitValue(12))

        assertEquals(
            TaperingCalculator.DEFAULT_INTERVAL_DAYS,
            DailyLimitFormState.normalizeTaperingInterval(TaperingCalculator.MIN_INTERVAL_DAYS - 1),
        )
        assertEquals(
            TaperingCalculator.DEFAULT_INTERVAL_DAYS,
            DailyLimitFormState.normalizeTaperingInterval(TaperingCalculator.MAX_INTERVAL_DAYS + 1),
        )
        assertEquals(
            TaperingCalculator.MIN_INTERVAL_DAYS,
            DailyLimitFormState.normalizeTaperingInterval(TaperingCalculator.MIN_INTERVAL_DAYS),
        )
        assertEquals(
            TaperingCalculator.MAX_INTERVAL_DAYS,
            DailyLimitFormState.normalizeTaperingInterval(TaperingCalculator.MAX_INTERVAL_DAYS),
        )
    }

    @Test
    fun `resolveCurrencySymbol returns empty string for empty code and delegates known codes`() {
        assertEquals("", DailyLimitFormState.resolveCurrencySymbol(""))
        assertEquals("$", DailyLimitFormState.resolveCurrencySymbol("USD"))
        assertEquals("₽", DailyLimitFormState.resolveCurrencySymbol("RUB"))
        assertEquals("Br", DailyLimitFormState.resolveCurrencySymbol("BYN"))
    }

    @Test
    fun `fromSource initializes active and disabled sources cleanly`() {
        val customSchedule = WakingSchedule(
            defaultWindow = DailyWakingWindow(wakeMinutes = 8 * 60, sleepMinutes = 22 * 60),
            perDayEnabled = true,
            dayOverrides = mapOf("99" to DailyWakingWindow(wakeMinutes = 0, sleepMinutes = 0)),
        )
        val disabledState = DailyLimitFormState.fromSource(
            DailyLimitFormSource(
                dailyLimit = 0,
                taperingPlanEnabled = true,
                taperingIntervalDays = 100,
                showLimitOnGraph = false,
                pacingTimerEnabled = true,
                wakingSchedule = customSchedule,
            ),
        )
        assertFalse(disabledState.userModified)
        assertFalse(disabledState.limitEnabled)
        assertEquals(TaperingCalculator.DEFAULT_DAILY_LIMIT, disabledState.limitValue)
        assertFalse(disabledState.taperingEnabled)
        assertEquals(TaperingCalculator.DEFAULT_INTERVAL_DAYS, disabledState.taperingInterval)
        assertFalse(disabledState.limitOnGraphEnabled)
        assertFalse(disabledState.pacingEnabled)
        assertEquals(customSchedule.sanitized(), disabledState.wakingSchedule)

        val activeState = DailyLimitFormState.fromSource(
            DailyLimitFormSource(
                dailyLimit = 18,
                taperingPlanEnabled = true,
                taperingIntervalDays = 10,
                showLimitOnGraph = true,
                pacingTimerEnabled = true,
                wakingSchedule = customSchedule,
            ),
        )
        assertTrue(activeState.limitEnabled)
        assertEquals(18, activeState.limitValue)
        assertTrue(activeState.taperingEnabled)
        assertEquals(10, activeState.taperingInterval)
        assertTrue(activeState.limitOnGraphEnabled)
        assertTrue(activeState.pacingEnabled)
    }

    @Test
    fun `syncFromSource updates clean state and ignores updates after user edits`() {
        val state = DailyLimitFormState.fromSource(
            DailyLimitFormSource(
                dailyLimit = 10,
                taperingPlanEnabled = false,
                taperingIntervalDays = 7,
                showLimitOnGraph = true,
                pacingTimerEnabled = false,
                wakingSchedule = WakingSchedule.DEFAULT,
            ),
        )
        val updatedSource = DailyLimitFormSource(
            dailyLimit = 20,
            taperingPlanEnabled = true,
            taperingIntervalDays = 14,
            showLimitOnGraph = false,
            pacingTimerEnabled = true,
            wakingSchedule = WakingSchedule(perDayEnabled = true),
        )
        state.syncFromSource(updatedSource)
        assertTrue(state.limitEnabled)
        assertEquals(20, state.limitValue)
        assertTrue(state.taperingEnabled)
        assertEquals(14, state.taperingInterval)
        assertFalse(state.limitOnGraphEnabled)
        assertTrue(state.pacingEnabled)
        assertTrue(state.wakingSchedule.perDayEnabled)

        state.onLimitValueChange(16)
        assertTrue(state.userModified)
        state.syncFromSource(
            DailyLimitFormSource(
                dailyLimit = 0,
                taperingPlanEnabled = false,
                taperingIntervalDays = 3,
                showLimitOnGraph = true,
                pacingTimerEnabled = false,
                wakingSchedule = WakingSchedule.DEFAULT,
            ),
        )
        assertTrue(state.limitEnabled)
        assertEquals(16, state.limitValue)
        assertTrue(state.taperingEnabled)
        assertEquals(14, state.taperingInterval)
        assertFalse(state.limitOnGraphEnabled)
        assertTrue(state.pacingEnabled)
    }

    @Test
    fun `mutations sanitize values and buildSavePayload masks disabled limit flags`() {
        val state = DailyLimitFormState.fromSource(
            DailyLimitFormSource(
                dailyLimit = 14,
                taperingPlanEnabled = true,
                taperingIntervalDays = 7,
                showLimitOnGraph = true,
                pacingTimerEnabled = true,
                wakingSchedule = WakingSchedule.DEFAULT,
            ),
        )
        val invalidSchedule = WakingSchedule(
            defaultWindow = DailyWakingWindow(wakeMinutes = 9 * 60, sleepMinutes = 9 * 60),
            perDayEnabled = true,
            dayOverrides = mapOf("6" to DailyWakingWindow(wakeMinutes = 10 * 60, sleepMinutes = 2 * 60)),
        )
        state.onTaperingIntervalChange(999)
        state.onLimitOnGraphChange(false)
        state.onWakingScheduleChange(invalidSchedule)
        assertEquals(TaperingCalculator.DEFAULT_INTERVAL_DAYS, state.taperingInterval)
        assertEquals(invalidSchedule.sanitized(), state.wakingSchedule)

        val enabledPayload = state.buildSavePayload()
        assertEquals(14, enabledPayload.dailyLimit)
        assertTrue(enabledPayload.taperingPlanEnabled)
        assertEquals(TaperingCalculator.DEFAULT_INTERVAL_DAYS, enabledPayload.taperingIntervalDays)
        assertFalse(enabledPayload.showLimitOnGraph)
        assertTrue(enabledPayload.pacingTimerEnabled)
        assertEquals(invalidSchedule.sanitized(), enabledPayload.wakingSchedule)

        // Turning master switch off masks save payload but preserves inner selections when re-enabled.
        state.onLimitEnabledChange(false)
        val disabledPayload = state.buildSavePayload()
        assertEquals(0, disabledPayload.dailyLimit)
        assertFalse(disabledPayload.taperingPlanEnabled)
        assertEquals(TaperingCalculator.DEFAULT_INTERVAL_DAYS, disabledPayload.taperingIntervalDays)
        assertFalse(disabledPayload.showLimitOnGraph)
        assertFalse(disabledPayload.pacingTimerEnabled)
        assertEquals(invalidSchedule.sanitized(), disabledPayload.wakingSchedule)

        state.onLimitEnabledChange(true)
        val reEnabledPayload = state.buildSavePayload()
        assertEquals(14, reEnabledPayload.dailyLimit)
        assertTrue(reEnabledPayload.taperingPlanEnabled)
        assertTrue(reEnabledPayload.pacingTimerEnabled)
    }

    @Test
    fun `Saver round trips states and falls back safely on malformed saved lists`() {
        val overnightSchedule = WakingSchedule(
            defaultWindow = DailyWakingWindow(wakeMinutes = 10 * 60, sleepMinutes = 2 * 60),
            perDayEnabled = true,
            dayOverrides = mapOf(
                "1" to DailyWakingWindow(wakeMinutes = 7 * 60, sleepMinutes = 23 * 60),
                "6" to DailyWakingWindow(wakeMinutes = 11 * 60, sleepMinutes = 3 * 60),
            ),
        )
        val cases = listOf(
            DailyLimitFormState(),
            DailyLimitFormState(
                initialUserModified = true,
                initialLimitEnabled = true,
                initialLimitValue = 17,
                initialTaperingEnabled = true,
                initialTaperingInterval = 10,
                initialLimitOnGraphEnabled = false,
                initialPacingEnabled = true,
                initialWakingSchedule = overnightSchedule,
            ),
            DailyLimitFormState(
                initialUserModified = true,
                initialLimitEnabled = false,
                initialLimitValue = 9,
                initialTaperingEnabled = true,
                initialTaperingInterval = 5,
                initialLimitOnGraphEnabled = true,
                initialPacingEnabled = false,
                initialWakingSchedule = overnightSchedule,
            ),
        )

        for (case in cases) {
            val restored = with(DailyLimitFormState.Saver) {
                val saved = with(saverScope) { save(case) }!!
                restore(saved)
            }!!
            assertEquals(case.userModified, restored.userModified)
            assertEquals(case.limitEnabled, restored.limitEnabled)
            assertEquals(case.limitValue, restored.limitValue)
            assertEquals(case.taperingEnabled, restored.taperingEnabled)
            assertEquals(case.taperingInterval, restored.taperingInterval)
            assertEquals(case.limitOnGraphEnabled, restored.limitOnGraphEnabled)
            assertEquals(case.pacingEnabled, restored.pacingEnabled)
            assertEquals(case.wakingSchedule, restored.wakingSchedule)
        }

        val truncated = with(DailyLimitFormState.Saver) { restore(listOf(true, false)) }!!
        assertFalse(truncated.userModified)
        assertFalse(truncated.limitEnabled)
        assertEquals(TaperingCalculator.DEFAULT_DAILY_LIMIT, truncated.limitValue)
        assertEquals(TaperingCalculator.DEFAULT_INTERVAL_DAYS, truncated.taperingInterval)
        assertTrue(truncated.limitOnGraphEnabled)
        assertEquals(WakingSchedule.DEFAULT, truncated.wakingSchedule)

        val corrupted = with(DailyLimitFormState.Saver) {
            restore(listOf("bad", 123, -10, "nope", 999, "wrong", null, "{not valid json"))
        }!!
        assertFalse(corrupted.userModified)
        assertFalse(corrupted.limitEnabled)
        assertEquals(TaperingCalculator.DEFAULT_DAILY_LIMIT, corrupted.limitValue)
        assertEquals(TaperingCalculator.DEFAULT_INTERVAL_DAYS, corrupted.taperingInterval)
        assertTrue(corrupted.limitOnGraphEnabled)
        assertFalse(corrupted.pacingEnabled)
        assertEquals(WakingSchedule.DEFAULT, corrupted.wakingSchedule)
    }
}
