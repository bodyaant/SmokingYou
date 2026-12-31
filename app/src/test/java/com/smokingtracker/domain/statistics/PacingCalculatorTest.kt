package com.smokingtracker.domain.statistics

import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.DailyWakingWindow
import com.smokingtracker.data.preferences.WakingSchedule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class PacingCalculatorTest {

    private val utc = ZoneId.of("UTC")
    private val defaultDate = LocalDate.of(2026, 6, 15) // Monday
    private val defaultSchedule = WakingSchedule.DEFAULT // 07:00 - 23:00 (16h)

    private fun at(date: LocalDate, hour: Int, minute: Int = 0, zone: ZoneId = utc): Long =
        date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `returns Disabled when disabled, smoke-free mode, or daily limit is zero`() {
        val now = at(defaultDate, 10, 0)
        assertEquals(
            PacingState.Disabled,
            PacingCalculator.calculate(
                enabled = false,
                appMode = AppMode.TRACKING,
                dailyLimit = 8,
                schedule = defaultSchedule,
                smokedTimestamps = emptyList(),
                nowMillis = now,
                zoneId = utc,
            )
        )
        assertEquals(
            PacingState.Disabled,
            PacingCalculator.calculate(
                enabled = true,
                appMode = AppMode.SMOKE_FREE,
                dailyLimit = 8,
                schedule = defaultSchedule,
                smokedTimestamps = emptyList(),
                nowMillis = now,
                zoneId = utc,
            )
        )
        assertEquals(
            PacingState.Disabled,
            PacingCalculator.calculate(
                enabled = true,
                appMode = AppMode.TRACKING,
                dailyLimit = 0,
                schedule = defaultSchedule,
                smokedTimestamps = emptyList(),
                nowMillis = now,
                zoneId = utc,
            )
        )
    }

    @Test
    fun `calculates base interval for 16h window and limit 8`() {
        val intervalMs = PacingCalculator.calculateBaseIntervalMillis(DailyWakingWindow.DEFAULT, 8)
        assertEquals(2 * 3_600_000L, intervalMs)
    }

    @Test
    fun `on-schedule chain keeps steady 2h interval through 7th cigarette without jumping to bedtime`() {
        val smokedSoFar = mutableListOf<Long>()
        val times = listOf(7, 9, 11, 13, 15, 17, 19)
        for ((index, hour) in times.withIndex()) {
            val smokeTime = at(defaultDate, hour, 0)
            smokedSoFar.add(smokeTime)
            val state = PacingCalculator.calculate(
                enabled = true,
                appMode = AppMode.TRACKING,
                dailyLimit = 8,
                schedule = defaultSchedule,
                smokedTimestamps = smokedSoFar,
                nowMillis = smokeTime + 1_000L,
                zoneId = utc,
            )
            assertTrue(state is PacingState.Waiting, "Expected Waiting after cig #${index + 1} at $hour:00, got $state")
            val waiting = state as PacingState.Waiting
            assertEquals(2 * 3_600_000L, waiting.baseIntervalMs)
            assertEquals(2 * 3_600_000L, waiting.effectiveIntervalMs)
            assertEquals(at(defaultDate, hour + 2, 0), waiting.nextAllowedMillis)
            assertFalse(waiting.isExtended)
            assertEquals(8 - (index + 1), waiting.remainingToday)
        }
    }

    @Test
    fun `smoking earlier than planned stretches the next interval adaptively`() {
        // 2nd cig at 08:00 instead of 09:00: R = 6, remaining = 15h, 15h / 7 = 2h 08m 34s
        val entries = listOf(at(defaultDate, 7, 0), at(defaultDate, 8, 0))
        val state = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 8,
            schedule = defaultSchedule,
            smokedTimestamps = entries,
            nowMillis = at(defaultDate, 8, 5),
            zoneId = utc,
        ) as PacingState.Waiting

        val expectedAdaptive = (15 * 3_600_000L) / 7L
        assertEquals(expectedAdaptive, state.effectiveIntervalMs)
        assertEquals(at(defaultDate, 8, 0) + expectedAdaptive, state.nextAllowedMillis)
        assertTrue(state.isExtended)
        assertTrue(state.extensionMillis > 8 * 60_000L)

        // 4 cigs by 09:00: R = 4, remaining = 14h, 14h / 5 = 2h 48m
        val clusterEntries = listOf(
            at(defaultDate, 7, 0),
            at(defaultDate, 7, 30),
            at(defaultDate, 8, 0),
            at(defaultDate, 9, 0),
        )
        val clusterState = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 8,
            schedule = defaultSchedule,
            smokedTimestamps = clusterEntries,
            nowMillis = at(defaultDate, 9, 10),
            zoneId = utc,
        ) as PacingState.Waiting

        assertEquals(168 * 60_000L, clusterState.effectiveIntervalMs) // 2h 48m
        assertEquals(at(defaultDate, 11, 48), clusterState.nextAllowedMillis)
        assertTrue(clusterState.isExtended)
    }

    @Test
    fun `waiting longer never shortens next interval below base interval`() {
        // First cig at 13:00: R = 7, remaining = 10h, 10h / 8 = 1h 15m < 2h base -> clamped to 2h
        val entries = listOf(at(defaultDate, 13, 0))
        val state = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 8,
            schedule = defaultSchedule,
            smokedTimestamps = entries,
            nowMillis = at(defaultDate, 13, 1),
            zoneId = utc,
        ) as PacingState.Waiting

        assertEquals(2 * 3_600_000L, state.effectiveIntervalMs)
        assertEquals(at(defaultDate, 15, 0), state.nextAllowedMillis)
        assertFalse(state.isExtended)
        assertEquals(0L, state.extensionMillis)
    }

    @Test
    fun `returns Ready after waiting completes and for first cigarette of day`() {
        val firstState = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 8,
            schedule = defaultSchedule,
            smokedTimestamps = listOf(at(defaultDate.minusDays(1), 22, 30)),
            nowMillis = at(defaultDate, 7, 15),
            zoneId = utc,
        ) as PacingState.Ready
        assertTrue(firstState.isFirstOfDay)
        assertEquals(8, firstState.remainingToday)
        assertEquals(2 * 3_600_000L, firstState.baseIntervalMs)

        val metState = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 8,
            schedule = defaultSchedule,
            smokedTimestamps = listOf(at(defaultDate, 8, 0)),
            nowMillis = at(defaultDate, 10, 15),
            zoneId = utc,
        ) as PacingState.Ready
        assertFalse(metState.isFirstOfDay)
        assertEquals(7, metState.remainingToday)
        assertEquals(15 * 60_000L, metState.extraWaitMillis)
    }

    @Test
    fun `handles daily limit of 1 and limit reached or exceeded`() {
        val beforeFirst = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 1,
            schedule = defaultSchedule,
            smokedTimestamps = emptyList(),
            nowMillis = at(defaultDate, 10, 0),
            zoneId = utc,
        ) as PacingState.Ready
        assertTrue(beforeFirst.isFirstOfDay)
        assertEquals(1, beforeFirst.remainingToday)

        val afterFirst = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 1,
            schedule = defaultSchedule,
            smokedTimestamps = listOf(at(defaultDate, 10, 0)),
            nowMillis = at(defaultDate, 10, 5),
            zoneId = utc,
        ) as PacingState.LimitReached
        assertEquals(at(defaultDate.plusDays(1), 7, 0), afterFirst.nextWakeMillis)

        val overLimit = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 2,
            schedule = defaultSchedule,
            smokedTimestamps = listOf(
                at(defaultDate, 8, 0),
                at(defaultDate, 9, 0),
                at(defaultDate, 10, 0),
            ),
            nowMillis = at(defaultDate, 10, 30),
            zoneId = utc,
        )
        assertTrue(overLimit is PacingState.LimitReached)
    }

    @Test
    fun `returns DayComplete when next allowed time exceeds bedtime`() {
        val state = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 8,
            schedule = defaultSchedule,
            smokedTimestamps = listOf(at(defaultDate, 22, 0)),
            nowMillis = at(defaultDate, 22, 10),
            zoneId = utc,
        ) as PacingState.DayComplete
        assertEquals(at(defaultDate.plusDays(1), 7, 0), state.nextWakeMillis)
        assertEquals(7, state.remainingToday)
    }

    @Test
    fun `returns OutsideWakingHours before wake and after bedtime`() {
        val beforeWake = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 8,
            schedule = defaultSchedule,
            smokedTimestamps = emptyList(),
            nowMillis = at(defaultDate, 6, 30),
            zoneId = utc,
        ) as PacingState.OutsideWakingHours
        assertEquals(at(defaultDate, 7, 0), beforeWake.nextWakeMillis)

        val afterSleep = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 8,
            schedule = defaultSchedule,
            smokedTimestamps = emptyList(),
            nowMillis = at(defaultDate, 23, 30),
            zoneId = utc,
        ) as PacingState.OutsideWakingHours
        assertEquals(at(defaultDate.plusDays(1), 7, 0), afterSleep.nextWakeMillis)
    }

    @Test
    fun `supports overnight waking window crossing midnight and isolates sessions`() {
        val nightSchedule = WakingSchedule(
            defaultWindow = DailyWakingWindow(wakeMinutes = 10 * 60, sleepMinutes = 2 * 60), // 16h
        )
        val mondayNight = at(defaultDate, 23, 0)
        val tuesdayEarly = at(defaultDate.plusDays(1), 1, 0)
        val tuesdayLateMorning = at(defaultDate.plusDays(1), 10, 30)

        // At 01:00 Tuesday, still inside Monday's 10:00..02:00 window
        val activeAtOneAm = PacingCalculator.resolveActiveWindow(nightSchedule, tuesdayEarly, utc)
        assertTrue(activeAtOneAm.isCurrentlyInside)
        assertEquals(defaultDate, activeAtOneAm.logicalDate)
        assertEquals(at(defaultDate.plusDays(1), 10, 0), activeAtOneAm.nextWakeMillis)

        // Entries at 10:00 Mon and 23:00 Mon belong to Monday's session
        val sessionEntries = listOf(at(defaultDate, 10, 0), mondayNight)
        val state = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 8,
            schedule = nightSchedule,
            smokedTimestamps = sessionEntries,
            nowMillis = at(defaultDate.plusDays(1), 0, 30),
            zoneId = utc,
        ) as PacingState.Waiting
        assertEquals(at(defaultDate.plusDays(1), 1, 0), state.nextAllowedMillis)

        // After Tuesday 10:00, entries from Monday's night session (including 01:00 Tue) are excluded
        val nextSessionStart = PacingCalculator.resolveSessionEntryStartMillis(nightSchedule, tuesdayLateMorning, utc)
        assertEquals(at(defaultDate.plusDays(1), 2, 0), nextSessionStart)
        val tuesdayState = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 8,
            schedule = nightSchedule,
            smokedTimestamps = listOf(tuesdayEarly),
            nowMillis = tuesdayLateMorning,
            zoneId = utc,
        ) as PacingState.Ready
        assertTrue(tuesdayState.isFirstOfDay)
    }

    @Test
    fun `applies per-day schedule overrides correctly`() {
        val schedule = WakingSchedule(
            defaultWindow = DailyWakingWindow(wakeMinutes = 7 * 60, sleepMinutes = 23 * 60), // 16h
            perDayEnabled = true,
            dayOverrides = mapOf(
                DayOfWeek.SATURDAY.value.toString() to DailyWakingWindow(wakeMinutes = 10 * 60, sleepMinutes = 22 * 60), // 12h
            ),
        )
        val monday = defaultDate
        val saturday = LocalDate.of(2026, 6, 20)

        val monState = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 6,
            schedule = schedule,
            smokedTimestamps = emptyList(),
            nowMillis = at(monday, 9, 0),
            zoneId = utc,
        ) as PacingState.Ready
        assertEquals((16 * 3_600_000L) / 6L, monState.baseIntervalMs)

        // Saturday 09:00 is before 10:00 wake time
        val satBefore = PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 6,
            schedule = schedule,
            smokedTimestamps = emptyList(),
            nowMillis = at(saturday, 9, 0),
            zoneId = utc,
        ) as PacingState.OutsideWakingHours
        assertEquals(at(saturday, 10, 0), satBefore.nextWakeMillis)
        assertEquals(2 * 3_600_000L, satBefore.baseIntervalMs) // 12h / 6
    }

    @Test
    fun `handles DST spring forward transition cleanly`() {
        val berlin = ZoneId.of("Europe/Berlin")
        val dstSpringDate = LocalDate.of(2026, 3, 29) // 02:00 jumps to 03:00
        val schedule = WakingSchedule(
            defaultWindow = DailyWakingWindow(wakeMinutes = 1 * 60, sleepMinutes = 5 * 60),
        )
        val active = PacingCalculator.resolveActiveWindow(
            schedule = schedule,
            nowMillis = at(dstSpringDate, 3, 30, berlin),
            zoneId = berlin,
        )
        assertTrue(active.isCurrentlyInside)
        // 01:00 CET -> 05:00 CEST is 3 real elapsed hours, not 4
        assertEquals(3 * 3_600_000L, active.endMillis - active.startMillis)
    }

    @Test
    fun `nextTransitionMillis maps every PacingState accurately`() {
        assertNull(PacingCalculator.nextTransitionMillis(PacingState.Disabled))
        assertEquals(100L, PacingCalculator.nextTransitionMillis(PacingState.Waiting(100L, 10L, 10L, false, 0L, 2, 500L)))
        assertEquals(500L, PacingCalculator.nextTransitionMillis(PacingState.Ready(10L, 2, false, 0L, 500L)))
        assertEquals(700L, PacingCalculator.nextTransitionMillis(PacingState.OutsideWakingHours(700L, 10L)))
        assertEquals(800L, PacingCalculator.nextTransitionMillis(PacingState.LimitReached(800L, 10L)))
        assertEquals(900L, PacingCalculator.nextTransitionMillis(PacingState.DayComplete(900L, 10L, 1)))
    }

    @Test
    fun `WakingSchedule handles json round-trip, malformed json, and invalid durations`() {
        val custom = WakingSchedule(
            defaultWindow = DailyWakingWindow(wakeMinutes = 8 * 60, sleepMinutes = 22 * 60 + 30),
            perDayEnabled = true,
            dayOverrides = mapOf(
                "6" to DailyWakingWindow(wakeMinutes = 10 * 60, sleepMinutes = 1 * 60),
            ),
        )
        val json = custom.toJson()
        val parsed = WakingSchedule.fromJsonOrDefault(json)
        assertEquals(custom, parsed)

        // Broken / partial JSON falls back safely without throwing
        assertEquals(WakingSchedule.DEFAULT, WakingSchedule.fromJsonOrDefault("{broken"))
        assertEquals(WakingSchedule.DEFAULT, WakingSchedule.fromJsonOrDefault(""))
        assertEquals(WakingSchedule.DEFAULT, WakingSchedule.fromJsonOrDefault(null))

        val partialJson = """{"perDayEnabled": true, "dayOverrides": {"99": {"wakeMinutes": 100, "sleepMinutes": 900}, "1": {"wakeMinutes": 480}}}"""
        val partialParsed = WakingSchedule.fromJsonOrDefault(partialJson)
        assertTrue(partialParsed.perDayEnabled)
        assertEquals(DailyWakingWindow.DEFAULT, partialParsed.defaultWindow)
        assertTrue(partialParsed.dayOverrides.isEmpty())

        // Equal wake and sleep (24h/0h) is invalid and sanitized to DEFAULT
        assertFalse(DailyWakingWindow.isValidDuration(420, 420))
        assertEquals(DailyWakingWindow.DEFAULT, DailyWakingWindow(420, 420).sanitized())
    }

    @Test
    fun `evaluateDayEntries marks first neutral, on-pace, early with adaptive extension, and over-limit early`() {
        // 07:00 - 23:00 (16h), limit = 8 -> base 2h
        val t1 = at(defaultDate, 7, 0)
        val t2 = at(defaultDate, 8, 0) // EARLY (< 09:00); adaptive next interval = 15h / 7 = 2h 08m 34s -> ~10:08:34
        val t3 = at(defaultDate, 10, 5) // EARLY against stretched threshold (~10:08:34) even though 2h 05m > base 2h!
        val t4 = at(defaultDate, 13, 0) // ON_PACE (well after stretched interval)

        val statuses = PacingCalculator.evaluateDayEntries(
            dayEntriesAsc = listOf(t1, t2, t3, t4),
            date = defaultDate,
            dailyLimit = 8,
            schedule = defaultSchedule,
            zoneId = utc,
        )
        assertNull(statuses[t1])
        assertEquals(EntryPacingStatus.EARLY, statuses[t2])
        assertEquals(EntryPacingStatus.EARLY, statuses[t3])
        assertEquals(EntryPacingStatus.ON_PACE, statuses[t4])

        // Over-limit entries are always EARLY
        val smallLimitEntries = listOf(
            at(defaultDate, 7, 0),
            at(defaultDate, 15, 0), // ON_PACE for limit 2 (base 8h)
            at(defaultDate, 23, 30), // prevCount == 2 >= dailyLimit -> EARLY
        )
        val smallStatuses = PacingCalculator.evaluateDayEntries(
            dayEntriesAsc = smallLimitEntries,
            date = defaultDate,
            dailyLimit = 2,
            schedule = defaultSchedule,
            zoneId = utc,
        )
        assertEquals(EntryPacingStatus.ON_PACE, smallStatuses[smallLimitEntries[1]])
        assertEquals(EntryPacingStatus.EARLY, smallStatuses[smallLimitEntries[2]])

        // Fewer than 2 entries or limit <= 0 returns empty
        assertTrue(PacingCalculator.evaluateDayEntries(listOf(t1), defaultDate, 8, defaultSchedule, utc).isEmpty())
        assertTrue(PacingCalculator.evaluateDayEntries(listOf(t1, t2), defaultDate, 0, defaultSchedule, utc).isEmpty())
    }

    @Test
    fun `calculateAdherenceSummary aggregates multi-day entries and respects overnight logical date`() {
        val emptySummary = PacingCalculator.calculateAdherenceSummary(
            entries = emptyList(),
            dailyLimit = 0,
            schedule = defaultSchedule,
            nowMillis = at(defaultDate, 18, 0),
            zoneId = utc,
        )
        assertEquals(PacingAdherenceSummary.EMPTY, emptySummary)

        val nightSchedule = WakingSchedule(
            defaultWindow = DailyWakingWindow(wakeMinutes = 10 * 60, sleepMinutes = 2 * 60), // 16h
        )
        val monday = defaultDate
        val tuesday = defaultDate.plusDays(1)
        // Monday night session (limit 8 -> base 2h): 22:00 Mon, 00:00 Tue (ON_PACE, logicalDate = Mon), 00:30 Tue (EARLY)
        val e1 = at(monday, 22, 0)
        val e2 = at(tuesday, 0, 0)
        val e3 = at(tuesday, 0, 30)
        // Tuesday session: 10:00 Tue (first of Tue), 12:30 Tue (ON_PACE)
        val e4 = at(tuesday, 10, 0)
        val e5 = at(tuesday, 12, 30)

        assertEquals(monday, PacingCalculator.resolveLogicalDate(e2, nightSchedule, utc))
        assertEquals(tuesday, PacingCalculator.resolveLogicalDate(e4, nightSchedule, utc))

        val summary = PacingCalculator.calculateAdherenceSummary(
            entries = listOf(e1, e2, e3, e4, e5),
            dailyLimit = 8,
            schedule = nightSchedule,
            nowMillis = at(tuesday, 15, 0),
            zoneId = utc,
        )
        assertEquals(3, summary.totalEvaluated)
        assertEquals(2, summary.onPaceCount)
        assertEquals(1, summary.earlyCount)
        assertEquals(67, summary.adherencePercent)
        assertEquals(120, summary.targetBaseIntervalMinutes)
    }
}
