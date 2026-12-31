package com.smokingtracker.domain.statistics

import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.startOfDayMillis
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId

class StreakCalculatorTest {

    private val zone = ZoneId.of("UTC")
    private val dayMs = SmokeFreeAnchorResolver.DAY_MILLIS

    private fun at(date: LocalDate, hour: Int, minute: Int = 0): Long =
        startOfDayMillis(date, zone) + hour * 3_600_000L + minute * 60_000L

    @Test
    fun `streak days use full 24h blocks`() {
        val anchor = at(LocalDate.of(2026, 7, 1), 10, 0)

        assertEquals(
            0,
            SmokeFreeAnchorResolver.resolveCurrentStreakDays(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = anchor,
                lastSmokedTimestamp = null,
                firstAppLaunchMillis = anchor,
                zoneId = zone,
                nowMillis = anchor + dayMs - 60_000L, // 23h 59m
            ),
        )
        assertEquals(
            1,
            SmokeFreeAnchorResolver.resolveCurrentStreakDays(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = anchor,
                lastSmokedTimestamp = null,
                firstAppLaunchMillis = anchor,
                zoneId = zone,
                nowMillis = anchor + dayMs, // exact 24h
            ),
        )
        assertEquals(
            2,
            StreakCalculator.currentSmokeFreeStreakDays(
                entries = listOf(anchor - 10_000L),
                zoneId = zone,
                nowMillis = anchor + 2 * dayMs + 3_600_000L, // 49h since quit anchor
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = anchor,
            ),
        )
    }

    @Test
    fun `calculateStats ignores future entries and guarantees longest ge current`() {
        val start = at(LocalDate.of(2026, 7, 1), 8)
        val nowMillis = start + 5 * dayMs
        val entries = listOf(
            start,
            start + dayMs,
            nowMillis + 10 * dayMs, // future entry must be ignored
        )

        val stats = StreakCalculator.calculateStats(
            entries = entries,
            zoneId = zone,
            nowMillis = nowMillis,
            appMode = AppMode.TRACKING,
        )

        val current = StreakCalculator.currentSmokeFreeStreakDays(
            entries = entries,
            zoneId = zone,
            nowMillis = nowMillis,
            appMode = AppMode.TRACKING,
        )

        assertEquals(2, stats.totalCount)
        assertEquals(4, current)
        assertTrue(stats.longestStreakDays >= current)
        assertEquals(4, stats.longestStreakDays)
    }

    @Test
    fun `smoke free validQuitDate splits pre and post quit segments so gaps never cross boundary`() {
        // Pre-quit cig on July 1; Quit date = July 10; Post-quit relapse on July 11; now = July 13
        // Unsplit gap (July 1 -> July 11 = 10 days) would be FAKE!
        // True gaps: pre-quit (0), quit->slip (1d), current (2d) -> longestStreakDays MUST be 2.
        val july1 = at(LocalDate.of(2026, 7, 1), 12)
        val quitDate = at(LocalDate.of(2026, 7, 10), 12)
        val postSlip = at(LocalDate.of(2026, 7, 11), 12)
        val nowMillis = at(LocalDate.of(2026, 7, 13), 12)

        val stats = StreakCalculator.calculateStats(
            entries = listOf(july1, postSlip),
            zoneId = zone,
            nowMillis = nowMillis,
            appMode = AppMode.SMOKE_FREE,
            quitDateMillis = quitDate,
        )

        assertEquals(2, stats.longestStreakDays)
    }
}
