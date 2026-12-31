package com.smokingtracker.domain.statistics

import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.isValidHistoricalStartDate
import com.smokingtracker.localMillisToUtcDatePickerMillis
import com.smokingtracker.startOfDayMillis
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId

class SavingsCalculatorTest {

    private val zone = ZoneId.of("UTC")

    private fun at(date: LocalDate, hour: Int, minute: Int = 0): Long =
        startOfDayMillis(date, zone) + hour * 3_600_000L + minute * 60_000L

    @Test
    fun `resolveEffectiveDailyNorm prioritizes historical baseline over daily limit`() {
        assertEquals(20, SavingsCalculator.resolveEffectiveDailyNorm(dailyLimit = 10, historicalDailyAvg = 20))
        assertEquals(10, SavingsCalculator.resolveEffectiveDailyNorm(dailyLimit = 10, historicalDailyAvg = 0))
        assertEquals(0, SavingsCalculator.resolveEffectiveDailyNorm(dailyLimit = 0, historicalDailyAvg = 0))
    }

    @Test
    fun `tracking mode accumulates reduction savings without double counting resisted cravings`() {
        val day1 = LocalDate.of(2026, 6, 1)
        val day2 = day1.plusDays(1)
        val day3 = day1.plusDays(2) // today
        val nowMillis = at(day3, 18)

        // Norm = 10/day
        // Day 1: 6 cigs -> 4 avoided by reduction; 1 resisted (< 4) -> dayTotal = 4 (1 resisted + 3 reduction)
        // Day 2: 9 cigs -> 1 avoided by reduction; 3 resisted (> 1) -> dayTotal = 3 (3 resisted + 0 reduction)
        // Day 3 (today): 2 resisted -> counted immediately (+2 resisted)
        val entries = listOf(
            at(day1, 8), at(day1, 10), at(day1, 12), at(day1, 14), at(day1, 16), at(day1, 20),
            at(day2, 7), at(day2, 8), at(day2, 9), at(day2, 10), at(day2, 11),
            at(day2, 12), at(day2, 14), at(day2, 16), at(day2, 18),
        )
        val resisted = listOf(
            at(day1, 15),
            at(day2, 13), at(day2, 17), at(day2, 21),
            at(day3, 9), at(day3, 14),
        )

        val savings = SavingsCalculator.calculateSavings(
            entries = entries,
            resistedCount = resisted.size,
            dailyLimit = 10,
            packPrice = 200f,
            packSize = 20,
            zoneId = zone,
            nowMillis = nowMillis,
            appMode = AppMode.TRACKING,
            historicalDailyAvg = 0,
            resistedEntries = resisted,
        )

        assertEquals(9, savings.totalAvoidedCigarettes)
        assertEquals(6, savings.resistedCount)
        assertEquals(3, savings.streakCigarettesSaved)
        assertEquals(90f, savings.totalMoneySaved, 0.01f)
        assertEquals(9 * 11, savings.totalLifeMinutes)
    }

    @Test
    fun `smoke free mode accumulates full quit days and single slip only subtracts one`() {
        val quitDate = LocalDate.of(2026, 6, 1)
        val quitMillis = at(quitDate, 10)
        // 5 full 24h blocks + 2h elapsed
        val nowMillis = quitMillis + 5L * 86_400_000L + 2L * 3_600_000L
        val singleSlip = quitMillis + 2L * 86_400_000L

        val savings = SavingsCalculator.calculateSavings(
            entries = listOf(singleSlip),
            resistedCount = 0,
            dailyLimit = 10,
            packPrice = 200f,
            packSize = 20,
            zoneId = zone,
            nowMillis = nowMillis,
            appMode = AppMode.SMOKE_FREE,
            historicalDailyAvg = 10,
            quitDateMillis = quitMillis,
            resistedEntries = emptyList(),
        )

        // 5 full days * 10 - 1 slip = 49 (must NOT reset to 2 days or 0!)
        assertEquals(49, savings.totalAvoidedCigarettes)
        assertEquals(490f, savings.totalMoneySaved, 0.01f)
        // Active streak after slip is 3 full days (5d2h - 2d = 3d2h -> 3)
        assertEquals(3, savings.currentStreakDays)
    }

    @Test
    fun `baseline analytics and calculateSavings agree on total avoided cigarettes`() {
        val startDate = LocalDate.of(2025, 1, 1)
        val day1 = LocalDate.of(2026, 6, 1)
        val day2 = LocalDate.of(2026, 6, 2)
        val today = LocalDate.of(2026, 6, 3)
        val nowMillis = at(today, 16)

        val entries = listOf(
            at(day1, 9), at(day1, 13), at(day1, 18),
            at(day2, 10), at(day2, 20),
        )
        val resisted = listOf(
            at(day1, 15),
            at(today, 11),
        )

        val savings = SavingsCalculator.calculateSavings(
            entries = entries,
            resistedCount = resisted.size,
            dailyLimit = 8,
            packPrice = 200f,
            packSize = 20,
            zoneId = zone,
            nowMillis = nowMillis,
            appMode = AppMode.TRACKING,
            historicalDailyAvg = 12,
            resistedEntries = resisted,
        )

        val baseline = SavingsCalculator.calculateBaselineAnalytics(
            startDate = at(startDate, 0),
            dailyAvg = 12,
            packPrice = 200f,
            packSize = 20,
            entries = entries,
            resistedEntries = resisted,
            zoneId = zone,
            nowMillis = nowMillis,
            appMode = AppMode.TRACKING,
        )

        assertNotNull(baseline)
        assertEquals(savings.totalAvoidedCigarettes, baseline!!.totalAvoidedCigarettes)
        assertEquals(savings.totalMoneySaved.toDouble(), baseline.totalAvoidedMoney, 0.5)
    }

    @Test
    fun `pre-1970 historical start date is valid and computes baseline metrics`() {
        val pre1970Date = LocalDate.of(1965, 6, 15)
        val startMillis = at(pre1970Date, 0)
        val nowMillis = at(LocalDate.of(2026, 6, 15), 12)

        assertTrue(startMillis < 0L)
        assertTrue(isValidHistoricalStartDate(startMillis, nowMillis = nowMillis))

        val utcPickerMillis = localMillisToUtcDatePickerMillis(
            epochMillis = startMillis,
            nowMillis = nowMillis,
            zoneId = zone,
        )
        assertTrue(utcPickerMillis < 0L)
        assertEquals(startMillis, utcPickerMillis)

        val preview = SavingsCalculator.calculateBaselinePreview(
            startDate = startMillis,
            dailyAvg = 20,
            packPrice = 200f,
            packSize = 20,
            nowMillis = nowMillis,
            zoneId = zone,
        )
        assertNotNull(preview)
        assertTrue(preview.totalDays > 22_000)
        assertTrue(preview.packYears > 60f)

        val analytics = SavingsCalculator.calculateBaselineAnalytics(
            startDate = startMillis,
            dailyAvg = 20,
            packPrice = 200f,
            packSize = 20,
            entries = emptyList(),
            resistedEntries = emptyList(),
            zoneId = zone,
            nowMillis = nowMillis,
            appMode = AppMode.TRACKING,
        )
        assertNotNull(analytics)
        assertTrue(analytics!!.totalYearsInt >= 60)
        assertTrue(analytics.smokingYears > 60f)
        assertTrue(analytics.packYears > 60f)
        assertTrue(analytics.pastCigarettes > 400_000L)
    }

    @Test
    fun `smoke free mode includes pre-quit resisted cravings logged earlier on quit day`() {
        val quitDay = LocalDate.of(2026, 6, 1)
        val quitMillis = at(quitDay, 15)
        val nowMillis = at(quitDay, 18)
        val morningResisted = listOf(
            at(quitDay, 9),
            at(quitDay, 11),
            at(quitDay, 13),
        )

        val savingsNoNorm = SavingsCalculator.calculateSavings(
            entries = emptyList(),
            resistedCount = morningResisted.size,
            dailyLimit = 0,
            packPrice = 200f,
            packSize = 20,
            zoneId = zone,
            nowMillis = nowMillis,
            appMode = AppMode.SMOKE_FREE,
            historicalDailyAvg = 0,
            quitDateMillis = quitMillis,
            resistedEntries = morningResisted,
        )
        assertEquals(3, savingsNoNorm.resistedCount)
        assertEquals(3, savingsNoNorm.totalAvoidedCigarettes)
        assertEquals(30f, savingsNoNorm.totalMoneySaved, 0.01f)

        val savingsWithNorm = SavingsCalculator.calculateSavings(
            entries = emptyList(),
            resistedCount = morningResisted.size,
            dailyLimit = 0,
            packPrice = 200f,
            packSize = 20,
            zoneId = zone,
            nowMillis = nowMillis + 86_400_000L, // 1 full quit day elapsed
            appMode = AppMode.SMOKE_FREE,
            historicalDailyAvg = 10,
            quitDateMillis = quitMillis,
            resistedEntries = morningResisted,
        )
        assertEquals(13, savingsWithNorm.totalAvoidedCigarettes)
        assertEquals(130f, savingsWithNorm.totalMoneySaved, 0.01f)
    }

    @Test
    fun `baseline analytics in smoke free mode handles startDate after quitDate safely`() {
        val quitDay = LocalDate.of(2026, 1, 1)
        val startAfterQuit = LocalDate.of(2026, 4, 1)
        val nowMillis = at(LocalDate.of(2026, 6, 1), 12)

        val analytics = SavingsCalculator.calculateBaselineAnalytics(
            startDate = at(startAfterQuit, 0),
            dailyAvg = 20,
            packPrice = 200f,
            packSize = 20,
            entries = emptyList(),
            resistedEntries = emptyList(),
            zoneId = zone,
            nowMillis = nowMillis,
            appMode = AppMode.SMOKE_FREE,
            quitDateMillis = at(quitDay, 10),
        )

        assertNotNull(analytics)
        assertEquals(0, analytics!!.totalYearsInt)
        assertEquals(0f, analytics.packYears, 0.001f)
        assertEquals(0L, analytics.pastCigarettes)
    }
}
