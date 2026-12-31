package com.smokingtracker.domain.statistics

import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.startOfDayMillis
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class StatDetailAnalyticsCalculatorTest {

    private val zone = ZoneId.of("UTC")

    private fun at(date: LocalDate, hour: Int, minute: Int = 0): Long =
        startOfDayMillis(date, zone) + hour * 3_600_000L + minute * 60_000L

    @Test
    fun `consumption detail counts clean, in-limit, and over-limit days accurately`() {
        val today = LocalDate.of(2026, 5, 10)
        val start = today.minusDays(4) // 5 days: May 6..10
        val entries = listOf(
            // May 6: 3 cigs (over limit 2)
            at(start, 9), at(start, 12), at(start, 18),
            // May 7: 0 cigs (clean)
            // May 8: 2 cigs (in limit)
            at(start.plusDays(2), 10), at(start.plusDays(2), 15),
            // May 9: 0 cigs (clean)
            // May 10: 1 cig (in limit)
            at(today, 11),
        )

        val result = StatDetailAnalyticsCalculator.calculateConsumptionDetail(
            entries = entries,
            trackingSinceMillis = at(start, 8),
            dailyLimit = 2,
            zoneId = zone,
            nowMillis = at(today, 20),
            firstDayOfWeek = DayOfWeek.MONDAY,
        )

        assertEquals(2, result.cleanDays)
        assertEquals(2, result.inLimitDays)
        assertEquals(1, result.overLimitDays)
        assertEquals(6, result.weeklyBars.size)
        assertTrue(result.weeklyBars.last().isCurrentWeek)
        assertEquals(6, result.weeklyBars.last().totalCount)
    }

    @Test
    fun `streak detail builds 28-day window and extracts top streaks sorted descending`() {
        val today = LocalDate.of(2026, 6, 20)
        // Smoked on May 25, June 5 (10-day gap: May 26..June 4), June 14 (8-day gap: June 6..13)
        // Current trailing gap: June 15..20 = 6 days
        val entries = listOf(
            at(LocalDate.of(2026, 5, 25), 10),
            at(LocalDate.of(2026, 6, 5), 10),
            at(LocalDate.of(2026, 6, 14), 10),
        )

        val result = StatDetailAnalyticsCalculator.calculateStreakDetail(
            entries = entries,
            trackingSinceMillis = at(LocalDate.of(2026, 5, 25), 8),
            appMode = AppMode.TRACKING,
            zoneId = zone,
            nowMillis = at(today, 18),
        )

        // 24h blocks: May 25 10:00 -> June 5 10:00 = 11 days, June 5 10:00 -> June 14 10:00 = 9 days,
        // June 14 10:00 -> June 20 18:00 = 6 days (6d 8h)
        assertEquals(28, result.recentDays.size)
        assertEquals(3, result.topStreaks.size)
        assertEquals(11, result.topStreaks[0].days)
        assertEquals(9, result.topStreaks[1].days)
        assertEquals(6, result.topStreaks[2].days)
        assertTrue(result.topStreaks[2].isCurrent)
    }

    @Test
    fun `interval detail buckets gaps and ignores overnight sleep gaps`() {
        val day = LocalDate.of(2026, 5, 10)
        val entries = listOf(
            at(day, 8, 0),
            at(day, 8, 20),  // 20m -> UNDER_30M
            at(day, 9, 5),   // 45m -> M30_TO_60
            at(day, 10, 35), // 90m -> H1_TO_2
            at(day, 13, 35), // 180m -> H2_TO_4
            at(day, 18, 35), // 300m -> OVER_4H
            at(day.plusDays(1), 8, 0), // 13h25m -> sleep gap, ignored
        )

        val result = StatDetailAnalyticsCalculator.calculateIntervalDetail(
            entries = entries,
            zoneId = zone,
            nowMillis = at(day.plusDays(1), 12),
        )

        assertEquals(5, result.buckets.size)
        assertEquals(listOf(1, 1, 1, 1, 1), result.buckets.map { it.count })
        assertEquals(1, result.recentDailyAverages.size)
        assertEquals(day, result.recentDailyAverages.first().date)
        assertEquals(127, result.recentDailyAverages.first().avgMinutes)
    }

    @Test
    fun `resisted detail aggregates time periods, 7 days, and top triggers`() {
        val today = LocalDate.of(2026, 5, 10)
        val entities = listOf(
            SmokingEntryEntity(timestamp = at(today, 2), isResisted = true, trigger = "Stress"),
            SmokingEntryEntity(timestamp = at(today, 9), isResisted = true, trigger = "Stress"),
            SmokingEntryEntity(timestamp = at(today.minusDays(1), 14), isResisted = true, trigger = "Food/Coffee"),
            SmokingEntryEntity(timestamp = at(today.minusDays(2), 21), isResisted = true, trigger = ""),
        )

        val result = StatDetailAnalyticsCalculator.calculateResistedDetail(
            resistedEntities = entities,
            zoneId = zone,
            nowMillis = at(today, 23),
        )

        assertEquals(1, result.nightCount)
        assertEquals(1, result.morningCount)
        assertEquals(1, result.afternoonCount)
        assertEquals(1, result.eveningCount)
        assertEquals(7, result.last7Days.size)
        assertEquals(2, result.last7Days.last().count)
        assertEquals(2, result.topTriggers.size)
        assertEquals("Stress", result.topTriggers[0].key)
        assertEquals(2, result.topTriggers[0].count)
        assertEquals("Food/Coffee", result.topTriggers[1].key)
    }

    @Test
    fun `consumption detail in smoke free mode ignores stale daily limit and pre-quit entries`() {
        val quitDay = LocalDate.of(2026, 5, 8)
        val today = LocalDate.of(2026, 5, 10)
        val quitMillis = at(quitDay, 15)
        val entries = listOf(
            // Pre-quit days (must be excluded)
            at(quitDay.minusDays(2), 9), at(quitDay.minusDays(2), 12), at(quitDay.minusDays(2), 15),
            // Earlier on quit day before quitMillis (must be excluded)
            at(quitDay, 9), at(quitDay, 11),
            // Post-quit slips on May 9 (would exceed stale dailyLimit=1 if not ignored)
            at(quitDay.plusDays(1), 10), at(quitDay.plusDays(1), 16),
        )

        val result = StatDetailAnalyticsCalculator.calculateConsumptionDetail(
            entries = entries,
            trackingSinceMillis = at(quitDay.minusDays(2), 8),
            dailyLimit = 1,
            zoneId = zone,
            nowMillis = at(today, 20),
            firstDayOfWeek = DayOfWeek.MONDAY,
            appMode = AppMode.SMOKE_FREE,
            quitDateMillis = quitMillis,
        )

        // May 8: clean (0 post-quit), May 9: smoked (2 slips, not over-limit), May 10: clean (0)
        assertEquals(2, result.cleanDays)
        assertEquals(1, result.inLimitDays)
        assertEquals(0, result.overLimitDays)
        assertEquals(2, result.weeklyBars.last().totalCount)
    }

    @Test
    fun `projections compute rates, horizons, and goal ETA safely`() {
        val projWithBaseline = StatDetailAnalyticsCalculator.calculateProjections(
            moneySaved = 50f,
            lifeMinutesSaved = 110,
            packPrice = 200f,
            packSize = 20, // 10 per cig
            dailyAvg = 5f,
            dailyLimit = 10,
            baselineDailyAvg = 15, // norm=15 prioritized => 10 avoided/day => 100/day, 110 min/day
            trackingDays = 10,
            savingsGoalAmount = 200f, // 150 remaining / 100/day => ceil(1.5) = 2 days
        )

        assertEquals(100f, projWithBaseline.dailyMoneyRate, 0.01f)
        assertEquals(3000f, projWithBaseline.monthMoney, 0.01f)
        assertEquals(2, projWithBaseline.estimatedDaysToGoal)
        assertEquals(110f, projWithBaseline.dailyLifeMinutesRate, 0.01f)
        assertEquals(3300, projWithBaseline.monthLifeMinutes)

        val projLimitFallback = StatDetailAnalyticsCalculator.calculateProjections(
            moneySaved = 50f,
            lifeMinutesSaved = 110,
            packPrice = 200f,
            packSize = 20, // 10 per cig
            dailyAvg = 5f,
            dailyLimit = 10, // fallback norm=10 => 5 avoided/day => 50/day, 55 min/day
            baselineDailyAvg = 0,
            trackingDays = 10,
            savingsGoalAmount = 200f, // 150 remaining / 50/day => 3 days
        )

        assertEquals(50f, projLimitFallback.dailyMoneyRate, 0.01f)
        assertEquals(1500f, projLimitFallback.monthMoney, 0.01f)
        assertEquals(3, projLimitFallback.estimatedDaysToGoal)
        assertEquals(55f, projLimitFallback.dailyLifeMinutesRate, 0.01f)
        assertEquals(1650, projLimitFallback.monthLifeMinutes)

        val reached = StatDetailAnalyticsCalculator.calculateProjections(
            moneySaved = 250f,
            lifeMinutesSaved = 110,
            packPrice = 200f,
            packSize = 20,
            dailyAvg = 5f,
            dailyLimit = 10,
            baselineDailyAvg = 15,
            trackingDays = 10,
            savingsGoalAmount = 200f,
        )
        assertNull(reached.estimatedDaysToGoal)
    }

    @Test
    fun `resolveEffectiveDailyAvgForProjections handles tracking and smoke free modes`() {
        val today = LocalDate.of(2026, 6, 15)
        val now = at(today, 18)

        assertEquals(
            7.5f,
            StatDetailAnalyticsCalculator.resolveEffectiveDailyAvgForProjections(
                appMode = AppMode.TRACKING,
                quitDateMillis = 0L,
                entries = emptyList(),
                baselineCurrentAvg7Days = 7.5f,
                overallAvgPerDay = 12f,
                nowMillis = now,
            ),
            0.001f,
        )
        assertEquals(
            12f,
            StatDetailAnalyticsCalculator.resolveEffectiveDailyAvgForProjections(
                appMode = AppMode.TRACKING,
                quitDateMillis = 0L,
                entries = emptyList(),
                baselineCurrentAvg7Days = null,
                overallAvgPerDay = 12f,
                nowMillis = now,
            ),
            0.001f,
        )

        val quitMillis = at(today.minusDays(4), 18) // exactly 4 full days
        val entries = listOf(
            at(today.minusDays(5), 10), // pre-quit ignored
            at(today.minusDays(3), 9),  // post-quit #1
            at(today.minusDays(1), 14), // post-quit #2
            at(today.plusDays(1), 9),   // future ignored
        )
        assertEquals(
            0.5f,
            StatDetailAnalyticsCalculator.resolveEffectiveDailyAvgForProjections(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = quitMillis,
                entries = entries,
                baselineCurrentAvg7Days = 10f,
                overallAvgPerDay = 12f,
                nowMillis = now,
            ),
            0.001f,
        )

        // Sub-day smoke-free clamps denominator to 1 day
        assertEquals(
            1f,
            StatDetailAnalyticsCalculator.resolveEffectiveDailyAvgForProjections(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = now - 3_600_000L,
                entries = listOf(now - 1_800_000L),
                baselineCurrentAvg7Days = 10f,
                overallAvgPerDay = 12f,
                nowMillis = now,
            ),
            0.001f,
        )

        // Missing or future quit date yields 0
        assertEquals(
            0f,
            StatDetailAnalyticsCalculator.resolveEffectiveDailyAvgForProjections(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = 0L,
                entries = entries,
                baselineCurrentAvg7Days = 10f,
                overallAvgPerDay = 12f,
                nowMillis = now,
            ),
            0.001f,
        )
        assertEquals(
            0f,
            StatDetailAnalyticsCalculator.resolveEffectiveDailyAvgForProjections(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = at(today.plusDays(1), 12),
                entries = entries,
                baselineCurrentAvg7Days = 10f,
                overallAvgPerDay = 12f,
                nowMillis = now,
            ),
            0.001f,
        )
    }
}
