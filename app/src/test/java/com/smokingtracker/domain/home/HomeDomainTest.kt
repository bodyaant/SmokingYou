package com.smokingtracker.domain.home

import com.smokingtracker.StatisticsManager
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.WakingSchedule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class HomeDomainTest {

    @Test
    fun `determineHesitantCancellation checks tracked window, fallback timestamp, and resisted flag`() {
        val now = 1_700_000_020_000L
        val tracked = mutableMapOf(
            1L to (now - 5_000L),
            2L to (now - 15_000L),
            3L to (now - 2_000L),
        )

        assertTrue(HomeEntryMutator.determineHesitantCancellation(1L, 0L, isResisted = false, tracked, now))
        assertFalse(tracked.containsKey(1L))

        assertFalse(HomeEntryMutator.determineHesitantCancellation(2L, now, isResisted = false, tracked, now))
        assertFalse(tracked.containsKey(2L))

        assertFalse(HomeEntryMutator.determineHesitantCancellation(3L, now, isResisted = true, tracked, now))
        assertFalse(tracked.containsKey(3L))

        assertTrue(HomeEntryMutator.determineHesitantCancellation(4L, now - 8_000L, isResisted = false, tracked, now))
        assertFalse(HomeEntryMutator.determineHesitantCancellation(5L, now - 11_000L, isResisted = false, tracked, now))
        assertFalse(HomeEntryMutator.determineHesitantCancellation(6L, 0L, isResisted = false, tracked, now))
    }

    @Test
    fun `sanitizeTimestamp and sanitizeTrigger validate inputs and normalize built-in triggers`() {
        val now = 1_700_000_000_000L
        assertNull(HomeEntryMutator.sanitizeTimestamp(0L, now))
        assertNull(HomeEntryMutator.sanitizeTimestamp(-100L, now))
        assertNull(HomeEntryMutator.sanitizeTimestamp(now + 120_000L, now))
        assertEquals(now, HomeEntryMutator.sanitizeTimestamp(now + 30_000L, now))
        assertEquals(now - 5_000L, HomeEntryMutator.sanitizeTimestamp(now - 5_000L, now))

        assertNull(HomeEntryMutator.sanitizeTrigger(null))
        assertNull(HomeEntryMutator.sanitizeTrigger("   "))
        assertEquals("Stress", HomeEntryMutator.sanitizeTrigger("  stress  "))
        assertEquals("morning walk", HomeEntryMutator.sanitizeTrigger("  morning walk "))
    }

    @Test
    fun `HomeDayMetricsCalculator computes tracking limits, pacing, prev timestamps, and ignores future hero entries`() {
        val zone = ZoneId.of("UTC")
        val day = LocalDate.of(2026, 6, 15)
        fun at(hour: Int, minute: Int): Long =
            day.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

        val t1 = at(8, 0)
        val t2 = at(9, 0) // early vs 4h spacing
        val tResisted = at(9, 30)
        val t3 = at(14, 0)
        val t4OverLimit = at(18, 0)
        val futureTs = at(23, 0)
        val now = at(19, 0)
        val prevDay = day.minusDays(1).atTime(LocalTime.of(10, 0)).atZone(zone).toInstant().toEpochMilli()

        val allEntities = listOf(
            SmokingEntryEntity(id = 10, timestamp = prevDay, isResisted = false),
            SmokingEntryEntity(id = 1, timestamp = t1, isResisted = false),
            SmokingEntryEntity(id = 2, timestamp = t2, isResisted = false),
            SmokingEntryEntity(id = 9, timestamp = tResisted, isResisted = true),
            SmokingEntryEntity(id = 3, timestamp = t3, isResisted = false),
            SmokingEntryEntity(id = 4, timestamp = t4OverLimit, isResisted = false),
        )
        val smokedEntries = listOf(prevDay, t1, t2, t3, t4OverLimit, futureTs)

        val metrics = HomeDayMetricsCalculator.calculate(
            entries = smokedEntries,
            allEntities = allEntities,
            dailyLimit = 3,
            appMode = AppMode.TRACKING,
            smokeFreeAnchorMillis = null,
            pacingTimerEnabled = true,
            wakingSchedule = WakingSchedule.DEFAULT,
            selectedDateMillis = now,
            weekStartDay = DayOfWeek.MONDAY,
            statisticsManager = StatisticsManager(),
            nowMillis = now,
            zoneId = zone,
        )

        assertEquals(5, metrics.selectedDateSmokedCount) // includes futureTs on same day, matching HomeScreen behavior
        assertEquals(5, metrics.dailyStatCount)
        assertEquals(listOf(4L, 3L, 9L, 2L, 1L), metrics.selectedDateAllEntities.map { it.id })
        assertEquals(setOf(4L), metrics.overLimitEntryIds)
        assertEquals(t4OverLimit, metrics.heroTimestamp) // ignores futureTs
        assertEquals(null, metrics.prevSmokedTimestampByEntryId[1L])
        assertEquals(t1, metrics.prevSmokedTimestampByEntryId[2L])
        assertEquals(t2, metrics.prevSmokedTimestampByEntryId[3L])
        assertEquals(t3, metrics.prevSmokedTimestampByEntryId[4L])
        assertFalse(metrics.prevSmokedTimestampByEntryId.containsKey(9L))
        assertFalse(metrics.pacingStatusByEntryId.containsKey(4L))
        assertTrue(metrics.pacingStatusByEntryId.containsKey(2L))
        assertTrue(metrics.weeklyStatCount >= 5)
        assertTrue(metrics.monthlyStatCount >= 5)
    }

    @Test
    fun `HomeDayMetricsCalculator uses resisted counts and anchor in SMOKE_FREE mode`() {
        val zone = ZoneId.of("UTC")
        val day = LocalDate.of(2026, 6, 15)
        val r1 = day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        val r2 = day.atTime(15, 0).atZone(zone).toInstant().toEpochMilli()
        val smoked = day.minusDays(2).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val anchor = day.minusDays(1).atTime(0, 0).atZone(zone).toInstant().toEpochMilli()
        val now = day.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()

        val metrics = HomeDayMetricsCalculator.calculate(
            entries = listOf(smoked),
            allEntities = listOf(
                SmokingEntryEntity(id = 1, timestamp = smoked, isResisted = false),
                SmokingEntryEntity(id = 2, timestamp = r1, isResisted = true),
                SmokingEntryEntity(id = 3, timestamp = r2, isResisted = true),
            ),
            dailyLimit = 2,
            appMode = AppMode.SMOKE_FREE,
            smokeFreeAnchorMillis = anchor,
            pacingTimerEnabled = true,
            wakingSchedule = WakingSchedule.DEFAULT,
            selectedDateMillis = now,
            weekStartDay = DayOfWeek.MONDAY,
            statisticsManager = StatisticsManager(),
            nowMillis = now,
            zoneId = zone,
        )

        assertEquals(0, metrics.selectedDateSmokedCount)
        assertEquals(2, metrics.dailyStatCount)
        assertEquals(2, metrics.weeklyStatCount)
        assertEquals(2, metrics.monthlyStatCount)
        assertEquals(anchor, metrics.heroTimestamp)
        assertTrue(metrics.overLimitEntryIds.isEmpty())
        assertTrue(metrics.pacingStatusByEntryId.isEmpty())
    }

    @Test
    fun `resolveSelectedDateTimestamp and shiftSelectedDateByDays preserve bounds`() {
        val zone = ZoneId.of("UTC")
        val now = Instant.parse("2026-06-15T14:30:00Z").toEpochMilli()
        val yesterday = Instant.parse("2026-06-14T08:00:00Z").toEpochMilli()
        val tomorrow = Instant.parse("2026-06-16T08:00:00Z").toEpochMilli()

        val resolvedYesterday = HomeDayMetricsCalculator.resolveSelectedDateTimestamp(yesterday, now, zone)
        assertEquals(Instant.parse("2026-06-14T14:30:00Z").toEpochMilli(), resolvedYesterday)
        assertEquals(now, HomeDayMetricsCalculator.resolveSelectedDateTimestamp(tomorrow, now, zone))

        val prev = HomeDayMetricsCalculator.shiftSelectedDateByDays(now, -1, now, zone)
        assertEquals(Instant.parse("2026-06-14T14:30:00Z").toEpochMilli(), prev)
        assertEquals(now, HomeDayMetricsCalculator.shiftSelectedDateByDays(now, 1, now, zone))
    }
}
