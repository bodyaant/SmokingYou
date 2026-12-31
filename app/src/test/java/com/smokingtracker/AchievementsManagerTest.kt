package com.smokingtracker

import com.smokingtracker.data.preferences.AppMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class AchievementsManagerTest {

    private val manager = AchievementsManager()
    private val zone = ZoneId.of("UTC")
    private val dayMs = TimeUnit.DAYS.toMillis(1)

    @Test
    fun `achievementsList has 21 items without removed smoking or clicker secrets`() {
        assertEquals(21, manager.achievementsList.size)
        val removedIds = setOf(
            "secret_night_owl",
            "secret_morning_ritual",
            "secret_synchronization",
            "secret_punctuality",
            "secret_hesitant",
            "secret_explorer",
            "secret_analytics_collector",
            "secret_double_damage",
            "secret_crisis",
            "secret_blind_eye",
        )
        for (id in removedIds) {
            assertNull(manager.getAchievementById(id), "Removed secret $id should not exist")
        }
    }

    @Test
    fun `willpower resist and mindful pause achievements unlock and track progress accurately`() {
        val t0 = 1_700_000_000_000L
        val resisted = (0 until 10).map { t0 + it * 60_000L } + listOf(t0 + 100 * dayMs) // last is future
        val now = t0 + dayMs

        val ctx = AchievementContext(
            timeWithoutSmoking = 0L,
            entries = emptyList(),
            launches = listOf(t0),
            resistedEntries = resisted,
            hasCompletedMindfulPause = true,
            nowMillis = now,
            zoneId = zone,
        )

        val unlocked = manager.calculateUnlockedAchievements(ctx)
        assertTrue("resist_1" in unlocked)
        assertTrue("resist_10" in unlocked)
        assertFalse("resist_50" in unlocked)
        assertTrue("mindful_1" in unlocked)

        val prog50 = manager.getAchievementProgress(
            achievementId = "resist_50",
            entries = emptyList(),
            launches = listOf(t0),
            nowMillis = now,
            resistedEntries = resisted,
        )
        assertEquals("10", prog50.currentDisplay)
        assertEquals("50", prog50.targetDisplay)
        assertEquals(0.2f, prog50.fraction, 0.001f)

        val ts10 = manager.estimateHistoricalUnlockTimestamp(
            achievementId = "resist_10",
            entries = emptyList(),
            launches = listOf(t0),
            nowMillis = now,
            resistedEntries = resisted,
        )
        assertEquals(resisted[9], ts10)
    }

    @Test
    fun `tracking mode does not unlock nosmoke from launch-to-first-entry gap when fallback disabled`() {
        val launch = 1_700_000_000_000L
        val firstCig = launch + 5 * dayMs
        val now = firstCig + 2 * 3_600_000L

        val ctx = AchievementContext(
            timeWithoutSmoking = 2 * 3_600_000L,
            entries = listOf(firstCig),
            launches = listOf(launch),
            nowMillis = now,
            zoneId = zone,
            appMode = AppMode.TRACKING,
            useLaunchFallbackWhenEmpty = false,
        )

        val unlocked = manager.calculateUnlockedAchievements(ctx)
        assertFalse("nosmoke_1d" in unlocked)
        assertFalse("nosmoke_3d" in unlocked)
    }

    @Test
    fun `smoke free validQuitDate split prevents fake cross-boundary nosmoke unlocks`() {
        val t0 = 1_700_000_000_000L
        val preQuitCig = t0
        val quitDate = t0 + 10 * dayMs
        val postSlip = quitDate + 1 * dayMs
        val now = quitDate + 2 * dayMs

        val ctx = AchievementContext(
            timeWithoutSmoking = now - postSlip, // 1 day
            entries = listOf(preQuitCig, postSlip),
            launches = listOf(t0),
            nowMillis = now,
            zoneId = zone,
            appMode = AppMode.SMOKE_FREE,
            quitDateMillis = quitDate,
            useLaunchFallbackWhenEmpty = false,
        )

        val unlocked = manager.calculateUnlockedAchievements(ctx)
        assertTrue("nosmoke_1d" in unlocked)
        assertFalse("nosmoke_3d" in unlocked)
        assertFalse("nosmoke_1w" in unlocked)
    }

    @Test
    fun `remainingDays is populated for multi-day no-smoke and login achievements`() {
        val t0 = 1_700_000_000_000L
        val noSmokeProg = manager.getAchievementProgress(
            achievementId = "nosmoke_1w",
            entries = listOf(t0),
            launches = listOf(t0),
            nowMillis = t0 + 2 * dayMs,
            zoneId = zone,
            useLaunchFallbackWhenEmpty = false,
        )
        assertEquals(5, noSmokeProg.remainingDays)

        val loginProg = manager.getAchievementProgress(
            achievementId = "login_7",
            entries = emptyList(),
            launches = listOf(t0, t0 + dayMs),
            nowMillis = t0 + dayMs,
            zoneId = zone,
        )
        assertEquals(5, loginProg.remainingDays)
    }
}
