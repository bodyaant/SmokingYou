package com.smokingtracker.domain.statistics

import com.smokingtracker.startOfDayMillis
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class TaperingCalculatorTest {

    @Test
    fun `calculateCigarettesAvoided handles edge and typical cases`() {
        assertEquals(0, TaperingCalculator.calculateCigarettesAvoided(initialLimit = 1, intervalDays = 7))
        assertEquals(0, TaperingCalculator.calculateCigarettesAvoided(initialLimit = 0, intervalDays = 7))
        assertEquals(7, TaperingCalculator.calculateCigarettesAvoided(initialLimit = 2, intervalDays = 7))
        assertEquals(735, TaperingCalculator.calculateCigarettesAvoided(initialLimit = 15, intervalDays = 7))
    }

    @Test
    fun `calculateEstimatedMoneySaved computes savings and guards invalid inputs`() {
        assertEquals(
            7350.0,
            TaperingCalculator.calculateEstimatedMoneySaved(
                cigarettesAvoided = 735,
                packPrice = 200f,
                packSize = 20,
            ),
            0.001,
        )
        assertEquals(0.0, TaperingCalculator.calculateEstimatedMoneySaved(735, 0f, 20), 0.001)
        assertEquals(0.0, TaperingCalculator.calculateEstimatedMoneySaved(735, -10f, 20), 0.001)
        assertEquals(0.0, TaperingCalculator.calculateEstimatedMoneySaved(735, Float.NaN, 20), 0.001)
        assertEquals(0.0, TaperingCalculator.calculateEstimatedMoneySaved(735, 200f, 0), 0.001)
        assertEquals(0.0, TaperingCalculator.calculateEstimatedMoneySaved(0, 200f, 20), 0.001)
    }

    @Test
    fun `formatTargetDate omits year when same year and includes 4-digit year across year boundary`() {
        val fromDate = LocalDate.of(2026, 5, 1)
        val sameYearTarget = LocalDate.of(2026, 8, 15)
        val nextYearTarget = LocalDate.of(2027, 2, 10)

        val sameYearFormatted = TaperingCalculator.formatTargetDate(
            targetDate = sameYearTarget,
            locale = Locale.US,
            fromDate = fromDate,
        )
        val nextYearFormatted = TaperingCalculator.formatTargetDate(
            targetDate = nextYearTarget,
            locale = Locale.US,
            fromDate = fromDate,
        )

        assertFalse(sameYearFormatted.contains("2026"))
        assertTrue(nextYearFormatted.contains("2027"))
    }

    @Test
    fun `calculatePlan populates cigarettesAvoided, days, and points`() {
        val fromDate = LocalDate.of(2026, 5, 1)
        val plan = TaperingCalculator.calculatePlan(
            initialLimit = 15,
            intervalDays = 7,
            locale = Locale.US,
            fromDate = fromDate,
        )

        assertEquals(735, plan.cigarettesAvoided)
        assertEquals(105, plan.totalDaysToZero)
        assertEquals(16, plan.points.size)
        assertEquals(15, plan.points.first().limit)
        assertEquals(0, plan.points.last().limit)
        assertEquals(15, plan.steps.size)
    }

    @Test
    fun `evaluateCompliance is not eligible before interval elapses`() {
        val zone = ZoneId.of("UTC")
        val lastCheckin = LocalDate.of(2026, 6, 1)
        val nowMillis = startOfDayMillis(lastCheckin.plusDays(6), zone) + 12 * 3_600_000L

        val result = TaperingCalculator.evaluateCompliance(
            entries = emptyList(),
            currentLimit = 5,
            lastCheckinMillis = startOfDayMillis(lastCheckin, zone),
            intervalDays = 7,
            nowMillis = nowMillis,
            zoneId = zone,
        )

        assertFalse(result.isEligible)
        assertFalse(result.isSuccess)
    }

    @Test
    fun `evaluateCompliance succeeds at 5 of 7 days (71 percent) and treats exact limit as in-limit`() {
        val zone = ZoneId.of("UTC")
        val day0 = LocalDate.of(2026, 6, 1)
        val today = day0.plusDays(7)
        val nowMillis = startOfDayMillis(today, zone) + 10 * 3_600_000L

        // Days 0..4 within limit (Day 0 has exact limit = 5); Days 5..6 over limit (6 each)
        val entries = buildList {
            repeat(5) { add(startOfDayMillis(day0, zone) + (8 + it) * 3_600_000L) }
            for (offset in 5..6) {
                val dayStart = startOfDayMillis(day0.plusDays(offset.toLong()), zone)
                repeat(6) { add(dayStart + (8 + it) * 3_600_000L) }
            }
        }

        val result = TaperingCalculator.evaluateCompliance(
            entries = entries,
            currentLimit = 5,
            lastCheckinMillis = startOfDayMillis(day0, zone),
            intervalDays = 7,
            nowMillis = nowMillis,
            zoneId = zone,
        )

        assertTrue(result.isEligible)
        assertEquals(7, result.daysEvaluated)
        assertEquals(5, result.daysInLimit)
        assertEquals(71, result.adherencePercent)
        assertTrue(result.isSuccess)
    }

    @Test
    fun `evaluateCompliance fails at 4 of 7 days (57 percent)`() {
        val zone = ZoneId.of("UTC")
        val day0 = LocalDate.of(2026, 6, 1)
        val today = day0.plusDays(7)
        val nowMillis = startOfDayMillis(today, zone) + 10 * 3_600_000L

        // Days 4..6 over limit (6 cigs)
        val entries = buildList {
            for (offset in 4..6) {
                val dayStart = startOfDayMillis(day0.plusDays(offset.toLong()), zone)
                repeat(6) { add(dayStart + (8 + it) * 3_600_000L) }
            }
        }

        val result = TaperingCalculator.evaluateCompliance(
            entries = entries,
            currentLimit = 5,
            lastCheckinMillis = startOfDayMillis(day0, zone),
            intervalDays = 7,
            nowMillis = nowMillis,
            zoneId = zone,
        )

        assertTrue(result.isEligible)
        assertEquals(7, result.daysEvaluated)
        assertEquals(4, result.daysInLimit)
        assertEquals(57, result.adherencePercent)
        assertFalse(result.isSuccess)
    }

    @Test
    fun `evaluateCompliance succeeds at exact 70 percent threshold (7 of 10) and ignores future entries`() {
        val zone = ZoneId.of("UTC")
        val day0 = LocalDate.of(2026, 6, 1)
        val today = day0.plusDays(10)
        val nowMillis = startOfDayMillis(today, zone) + 10 * 3_600_000L

        // Days 0..2 over limit (6 cigs), plus bogus future entries that must be ignored
        val entries = buildList {
            for (offset in 0..2) {
                val dayStart = startOfDayMillis(day0.plusDays(offset.toLong()), zone)
                repeat(6) { add(dayStart + (8 + it) * 3_600_000L) }
            }
            repeat(20) { add(nowMillis + (it + 1) * 3_600_000L) }
        }

        val result = TaperingCalculator.evaluateCompliance(
            entries = entries,
            currentLimit = 5,
            lastCheckinMillis = startOfDayMillis(day0, zone),
            intervalDays = 10,
            nowMillis = nowMillis,
            zoneId = zone,
        )

        assertTrue(result.isEligible)
        assertEquals(10, result.daysEvaluated)
        assertEquals(7, result.daysInLimit)
        assertEquals(70, result.adherencePercent)
        assertTrue(result.isSuccess)
    }
}
