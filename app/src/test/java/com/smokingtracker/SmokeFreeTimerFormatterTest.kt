package com.smokingtracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class SmokeFreeTimerFormatterTest {

    @Test
    fun decomposeElapsed_negativeElapsedReturnsInvalidFuture() {
        assertEquals(ElapsedTimerFormat.InvalidFuture, SmokeFreeTimerFormatter.decomposeElapsed(-1L))
        assertEquals(ElapsedTimerFormat.InvalidFuture, SmokeFreeTimerFormatter.decomposeElapsed(Long.MIN_VALUE))
    }

    @Test
    fun decomposeElapsed_subHourBoundariesStayInMinutesSeconds() {
        assertEquals(ElapsedTimerFormat.MinutesSeconds(0L, 0L), SmokeFreeTimerFormatter.decomposeElapsed(0L))
        assertEquals(ElapsedTimerFormat.MinutesSeconds(0L, 59L), SmokeFreeTimerFormatter.decomposeElapsed(59_999L))
        assertEquals(ElapsedTimerFormat.MinutesSeconds(59L, 59L), SmokeFreeTimerFormatter.decomposeElapsed(3_599_999L))
    }

    @Test
    fun decomposeElapsed_oneToTwentyFourHoursStayInHoursMinutesSeconds() {
        assertEquals(
            ElapsedTimerFormat.HoursMinutesSeconds(1L, 0L, 0L),
            SmokeFreeTimerFormatter.decomposeElapsed(3_600_000L)
        )
        assertEquals(
            ElapsedTimerFormat.HoursMinutesSeconds(23L, 59L, 59L),
            SmokeFreeTimerFormatter.decomposeElapsed(86_399_999L)
        )
    }

    @Test
    fun decomposeElapsed_daysScaleUsesDaysAndHoursThrough364Days() {
        assertEquals(
            ElapsedTimerFormat.DaysHours(1L, 0L),
            SmokeFreeTimerFormatter.decomposeElapsed(86_400_000L)
        )
        val userCaseMs = TimeUnit.HOURS.toMillis(593) + TimeUnit.MINUTES.toMillis(37)
        assertEquals(
            ElapsedTimerFormat.DaysHours(24L, 17L),
            SmokeFreeTimerFormatter.decomposeElapsed(userCaseMs)
        )
        // 30..364 days stay in days + hours (no month split before 1 year).
        assertEquals(
            ElapsedTimerFormat.DaysHours(30L, 0L),
            SmokeFreeTimerFormatter.decomposeElapsed(TimeUnit.DAYS.toMillis(30))
        )
        assertEquals(
            ElapsedTimerFormat.DaysHours(364L, 23L),
            SmokeFreeTimerFormatter.decomposeElapsed(TimeUnit.DAYS.toMillis(365) - 1L)
        )
    }

    @Test
    fun decomposeElapsed_yearScaleStartsAt365DaysAndDoesNotOverflowMaxLong() {
        assertEquals(
            ElapsedTimerFormat.YearsDays(1L, 0L),
            SmokeFreeTimerFormatter.decomposeElapsed(TimeUnit.DAYS.toMillis(365))
        )
        assertEquals(
            ElapsedTimerFormat.YearsDays(1L, 45L),
            SmokeFreeTimerFormatter.decomposeElapsed(TimeUnit.DAYS.toMillis(410))
        )
        val maxResult = SmokeFreeTimerFormatter.decomposeElapsed(Long.MAX_VALUE)
        assertTrue(maxResult is ElapsedTimerFormat.YearsDays && maxResult.years > 0L)
    }

    @Test
    fun decomposeRemaining_nonPositiveReturnsNullAndSubMinuteClampsToOneMinute() {
        assertNull(SmokeFreeTimerFormatter.decomposeRemaining(0L))
        assertNull(SmokeFreeTimerFormatter.decomposeRemaining(-1_000L))
        assertNull(SmokeFreeTimerFormatter.decomposeRemaining(Long.MIN_VALUE))

        assertEquals(CompactDurationFormat.Minutes(1L), SmokeFreeTimerFormatter.decomposeRemaining(1L))
        assertEquals(CompactDurationFormat.Minutes(1L), SmokeFreeTimerFormatter.decomposeRemaining(59_999L))
        assertEquals(CompactDurationFormat.Minutes(59L), SmokeFreeTimerFormatter.decomposeRemaining(3_599_999L))
    }

    @Test
    fun decomposeRemaining_hoursDaysYearsBoundaries() {
        assertEquals(
            CompactDurationFormat.HoursMinutes(1L, 0L),
            SmokeFreeTimerFormatter.decomposeRemaining(3_600_000L)
        )
        assertEquals(
            CompactDurationFormat.HoursMinutes(23L, 59L),
            SmokeFreeTimerFormatter.decomposeRemaining(86_399_999L)
        )
        val remainingFrom30d = TimeUnit.DAYS.toMillis(30) - (TimeUnit.HOURS.toMillis(593) + TimeUnit.MINUTES.toMillis(37))
        assertEquals(
            CompactDurationFormat.DaysHours(5L, 6L),
            SmokeFreeTimerFormatter.decomposeRemaining(remainingFrom30d)
        )
        assertEquals(
            CompactDurationFormat.YearsDays(1L, 0L),
            SmokeFreeTimerFormatter.decomposeRemaining(TimeUnit.DAYS.toMillis(365))
        )
        val maxRemaining = SmokeFreeTimerFormatter.decomposeRemaining(Long.MAX_VALUE)
        assertTrue(maxRemaining is CompactDurationFormat.YearsDays && maxRemaining.years > 0L)
    }

    @Test
    fun nextTickDelayMillis_alignsToSecondUnderDayAndMinuteAtOrAboveDay() {
        assertEquals(1_000L, SmokeFreeTimerFormatter.nextTickDelayMillis(-500L))
        assertEquals(1_000L, SmokeFreeTimerFormatter.nextTickDelayMillis(0L))
        assertEquals(500L, SmokeFreeTimerFormatter.nextTickDelayMillis(500L))
        assertEquals(50L, SmokeFreeTimerFormatter.nextTickDelayMillis(999L))

        val dayMs = SmokeFreeTimerFormatter.DAY_MILLIS
        assertEquals(60_000L, SmokeFreeTimerFormatter.nextTickDelayMillis(dayMs))
        assertEquals(20_000L, SmokeFreeTimerFormatter.nextTickDelayMillis(dayMs + 40_000L))
        assertEquals(200L, SmokeFreeTimerFormatter.nextTickDelayMillis(dayMs + 59_990L))
    }

    @Test
    fun nextNoSmokeMilestone_tracksCurrentRunAndAdvancesExactlyAtThresholds() {
        assertNull(AchievementsManager.nextNoSmokeMilestone(-1L))

        val atZero = AchievementsManager.nextNoSmokeMilestone(0L)
        assertNotNull(atZero)
        assertEquals("nosmoke_1d", atZero!!.achievement.id)
        assertEquals(TimeUnit.DAYS.toMillis(1), atZero.remainingMs)
        assertFalse(atZero.allMilestonesCompleted)

        val userElapsed = TimeUnit.HOURS.toMillis(593) + TimeUnit.MINUTES.toMillis(37)
        val beforeMonth = AchievementsManager.nextNoSmokeMilestone(
            elapsedMillis = userElapsed,
            unlockedAchievements = setOf("nosmoke_1d", "nosmoke_3d", "nosmoke_1w", "nosmoke_1m")
        )
        assertNotNull(beforeMonth)
        assertEquals("nosmoke_1m", beforeMonth!!.achievement.id)
        assertEquals(TimeUnit.DAYS.toMillis(30) - userElapsed, beforeMonth.remainingMs)
        assertTrue(beforeMonth.isAlreadyUnlocked)
        assertFalse(beforeMonth.allMilestonesCompleted)

        val exactMonth = AchievementsManager.nextNoSmokeMilestone(TimeUnit.DAYS.toMillis(30))
        assertNotNull(exactMonth)
        assertEquals("nosmoke_3m", exactMonth!!.achievement.id)

        val pastYear = AchievementsManager.nextNoSmokeMilestone(TimeUnit.DAYS.toMillis(400))
        assertNotNull(pastYear)
        assertEquals("nosmoke_1y", pastYear!!.achievement.id)
        assertEquals(0L, pastYear.remainingMs)
        assertEquals(1f, pastYear.fraction, 0.0001f)
        assertTrue(pastYear.allMilestonesCompleted)
    }

    @Test
    fun findFirstReachedLockedNoSmokeId_returnsEarliestMissingThreshold() {
        assertNull(AchievementsManager.findFirstReachedLockedNoSmokeId(-10L, emptySet()))
        assertNull(AchievementsManager.findFirstReachedLockedNoSmokeId(TimeUnit.HOURS.toMillis(23), emptySet()))

        assertEquals(
            "nosmoke_1d",
            AchievementsManager.findFirstReachedLockedNoSmokeId(TimeUnit.DAYS.toMillis(8), emptySet())
        )
        assertEquals(
            "nosmoke_3d",
            AchievementsManager.findFirstReachedLockedNoSmokeId(
                TimeUnit.DAYS.toMillis(8),
                setOf("nosmoke_1d")
            )
        )
        assertNull(
            AchievementsManager.findFirstReachedLockedNoSmokeId(
                TimeUnit.DAYS.toMillis(8),
                setOf("nosmoke_1d", "nosmoke_3d", "nosmoke_1w")
            )
        )
    }

    @Test
    fun getAchievementProgress_populatesRemainingDurationMsForNoSmokeMilestones() {
        val manager = AchievementsManager()
        val now = 1_765_000_000_000L

        val elapsed23h30m = TimeUnit.HOURS.toMillis(23) + TimeUnit.MINUTES.toMillis(30)
        val progress1d = manager.getAchievementProgress(
            achievementId = "nosmoke_1d",
            entries = listOf(now - elapsed23h30m),
            launches = emptyList(),
            nowMillis = now
        )
        assertEquals(TimeUnit.MINUTES.toMillis(30), progress1d.remainingDurationMs)
        assertEquals("1h", progress1d.remainingDisplay)

        val elapsed593h37m = TimeUnit.HOURS.toMillis(593) + TimeUnit.MINUTES.toMillis(37)
        val progress1m = manager.getAchievementProgress(
            achievementId = "nosmoke_1m",
            entries = listOf(now - elapsed593h37m),
            launches = emptyList(),
            nowMillis = now
        )
        assertEquals(TimeUnit.DAYS.toMillis(30) - elapsed593h37m, progress1m.remainingDurationMs)
        assertEquals("24", progress1m.currentDisplay)
        assertEquals("30", progress1m.targetDisplay)
        assertEquals("6", progress1m.remainingDisplay)

        val completed1m = manager.getAchievementProgress(
            achievementId = "nosmoke_1m",
            entries = listOf(now - TimeUnit.DAYS.toMillis(31)),
            launches = emptyList(),
            nowMillis = now
        )
        assertNull(completed1m.remainingDurationMs)
        assertNull(completed1m.remainingDisplay)
    }

    @Test
    fun backupData_showTimerMilestoneRoundTripsAndDefaultsSafelyWhenMissing() {
        val gson = com.google.gson.Gson()
        val withFalse = BackupManager.BackupData(
            entries = listOf(BackupManager.BackupEntry(timestamp = 1_700_000_000_000L)),
            showTimerMilestone = false
        )
        val parsedFalse = gson.fromJson(gson.toJson(withFalse), BackupManager.BackupData::class.java)
        assertEquals(false, parsedFalse.showTimerMilestone)

        val missingFieldJson = """{"entries": [{"timestamp": 1700000000000}]}"""
        val parsedMissing = gson.fromJson(missingFieldJson, BackupManager.BackupData::class.java)
        assertTrue(parsedMissing.showTimerMilestone ?: true)
    }
}
