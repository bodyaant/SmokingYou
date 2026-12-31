package com.smokingtracker.domain.settings

import com.smokingtracker.BaselineViewModel
import com.smokingtracker.DailyLimitViewModel
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.DailyWakingWindow
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.startOfDayMillis
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class SettingsDomainTest {

    private val zone = ZoneId.of("UTC")

    private fun at(date: LocalDate, hour: Int = 12): Long =
        date.atTime(LocalTime.of(hour, 0)).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `SettingsMutationCoordinator validates quit dates, pack details, and language deduplication`() {
        val now = 1_700_000_000_000L
        assertEquals(now, SettingsMutationCoordinator.resolveValidQuitDate(0L, now))
        assertEquals(now, SettingsMutationCoordinator.resolveValidQuitDate(-10L, now))
        assertEquals(now, SettingsMutationCoordinator.resolveValidQuitDate(now + 10_000L, now))
        assertEquals(now - 5_000L, SettingsMutationCoordinator.resolveValidQuitDate(now - 5_000L, now))

        assertFalse(SettingsMutationCoordinator.isValidQuitDateUpdate(0L, now))
        assertFalse(SettingsMutationCoordinator.isValidQuitDateUpdate(now + 1L, now))
        assertTrue(SettingsMutationCoordinator.isValidQuitDateUpdate(now, now))
        assertTrue(SettingsMutationCoordinator.isValidQuitDateUpdate(1L, now))

        assertNull(SettingsMutationCoordinator.sanitizePackDetails(-1f, 20, "USD"))
        assertNull(SettingsMutationCoordinator.sanitizePackDetails(Float.NaN, 20, "USD"))
        assertNull(SettingsMutationCoordinator.sanitizePackDetails(Float.POSITIVE_INFINITY, 20, "USD"))
        assertNull(SettingsMutationCoordinator.sanitizePackDetails(5f, 0, "USD"))
        assertEquals(
            SettingsMutationCoordinator.SanitizedPackDetails(5.5f, 20, UserPreferences.DEFAULT_CURRENCY),
            SettingsMutationCoordinator.sanitizePackDetails(5.5f, 20, "   "),
        )
        assertEquals(
            SettingsMutationCoordinator.SanitizedPackDetails(0f, 10, "EUR"),
            SettingsMutationCoordinator.sanitizePackDetails(0f, 10, " EUR "),
        )

        assertFalse(SettingsMutationCoordinator.shouldRecordLanguageChange("ru", "RU", null))
        assertFalse(SettingsMutationCoordinator.shouldRecordLanguageChange("en", "de", "EN"))
        assertTrue(SettingsMutationCoordinator.shouldRecordLanguageChange("fr", "de", "en"))
        assertTrue(SettingsMutationCoordinator.shouldRecordLanguageChange("", "ru", null))
    }

    @Test
    fun `DailyLimitViewModel sanitizes limits, disables dependent toggles at zero, and tracks tapering reset`() {
        val schedule = WakingSchedule(
            perDayEnabled = false,
            defaultWindow = DailyWakingWindow(wakeMinutes = 480, sleepMinutes = 1380),
        )
        assertNull(
            DailyLimitViewModel.sanitizeDailyLimitSettings(
                limit = -1,
                taperingEnabled = true,
                taperingIntervalDays = 7,
                showLimitOnGraph = true,
                pacingEnabled = true,
                wakingSchedule = schedule,
            ),
        )

        val zero = DailyLimitViewModel.sanitizeDailyLimitSettings(
            limit = 0,
            taperingEnabled = true,
            taperingIntervalDays = 999,
            showLimitOnGraph = false,
            pacingEnabled = true,
            wakingSchedule = schedule,
        )
        assertNotNull(zero)
        assertEquals(0, zero!!.limit)
        assertFalse(zero.taperingEnabled)
        assertFalse(zero.pacingEnabled)
        assertFalse(zero.showLimitOnGraph)
        assertEquals(TaperingCalculator.validateIntervalDays(999), zero.taperingIntervalDays)

        val positive = DailyLimitViewModel.sanitizeDailyLimitSettings(
            limit = 12,
            taperingEnabled = true,
            taperingIntervalDays = 0,
            showLimitOnGraph = true,
            pacingEnabled = true,
            wakingSchedule = schedule,
        )!!
        assertTrue(positive.taperingEnabled)
        assertTrue(positive.pacingEnabled)
        assertEquals(TaperingCalculator.validateIntervalDays(0), positive.taperingIntervalDays)

        val now = 1_700_000_000_000L
        assertFalse(DailyLimitViewModel.shouldResetTaperingCheckIn(10, 10, true, false, now - 1000, now))
        assertFalse(DailyLimitViewModel.shouldResetTaperingCheckIn(10, 10, true, true, now - 1000, now))
        assertTrue(DailyLimitViewModel.shouldResetTaperingCheckIn(10, 10, false, true, now - 1000, now))
        assertTrue(DailyLimitViewModel.shouldResetTaperingCheckIn(10, 8, true, true, now - 1000, now))
        assertTrue(DailyLimitViewModel.shouldResetTaperingCheckIn(10, 10, true, true, 0L, now))
        assertTrue(DailyLimitViewModel.shouldResetTaperingCheckIn(10, 10, true, true, now + 1000, now))
    }

    @Test
    fun `BaselineViewModel validates startDate, dailyAvg, and smoke-free quit-day boundary`() {
        val today = LocalDate.of(2026, 6, 15)
        val now = at(today, 18)
        val quitDay = today.minusDays(5)
        val quitMillis = at(quitDay, 15)
        val quitDayStart = startOfDayMillis(quitDay, zone)

        assertFalse(BaselineViewModel.isValidBaselineInput(0L, 10, AppMode.TRACKING, 0L, now, zone))
        assertFalse(BaselineViewModel.isValidBaselineInput(at(today.minusDays(10)), 0, AppMode.TRACKING, 0L, now, zone))
        assertFalse(BaselineViewModel.isValidBaselineInput(now + 1000L, 10, AppMode.TRACKING, 0L, now, zone))
        assertTrue(BaselineViewModel.isValidBaselineInput(at(today.minusDays(10)), 15, AppMode.TRACKING, 0L, now, zone))

        // In SMOKE_FREE mode, startDate must be strictly before startOfDay(quitDateMillis)
        assertTrue(BaselineViewModel.isValidBaselineInput(quitDayStart - 1L, 15, AppMode.SMOKE_FREE, quitMillis, now, zone))
        assertFalse(BaselineViewModel.isValidBaselineInput(quitDayStart, 15, AppMode.SMOKE_FREE, quitMillis, now, zone))
        assertFalse(BaselineViewModel.isValidBaselineInput(quitMillis, 15, AppMode.SMOKE_FREE, quitMillis, now, zone))
        // Future or unset quit date does not block otherwise valid historical baseline
        assertTrue(BaselineViewModel.isValidBaselineInput(at(today.minusDays(10)), 15, AppMode.SMOKE_FREE, 0L, now, zone))
    }
}
