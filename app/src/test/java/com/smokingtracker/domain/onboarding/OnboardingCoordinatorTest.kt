package com.smokingtracker.domain.onboarding

import com.smokingtracker.AchievementsManager
import com.smokingtracker.data.preferences.AppMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

class OnboardingCoordinatorTest {

    private val dayMs = TimeUnit.DAYS.toMillis(1)
    private val now = 1_750_000_000_000L

    @Test
    fun `sanitizeQuitDate zeroes tracking mode and clamps invalid smoke-free timestamps to now`() {
        assertEquals(0L, OnboardingCoordinator.sanitizeQuitDate(AppMode.TRACKING, now - dayMs, now))
        assertEquals(0L, OnboardingCoordinator.sanitizeQuitDate(AppMode.TRACKING, now, now))

        assertEquals(now - dayMs, OnboardingCoordinator.sanitizeQuitDate(AppMode.SMOKE_FREE, now - dayMs, now))
        assertEquals(now, OnboardingCoordinator.sanitizeQuitDate(AppMode.SMOKE_FREE, now, now))
        assertEquals(now, OnboardingCoordinator.sanitizeQuitDate(AppMode.SMOKE_FREE, 0L, now))
        assertEquals(now, OnboardingCoordinator.sanitizeQuitDate(AppMode.SMOKE_FREE, -5_000L, now))
        assertEquals(now, OnboardingCoordinator.sanitizeQuitDate(AppMode.SMOKE_FREE, now + 10_000L, now))
    }

    @Test
    fun `sanitizeDailyLimit zeroes smoke-free mode and clamps negative tracking limits`() {
        assertEquals(0, OnboardingCoordinator.sanitizeDailyLimit(AppMode.SMOKE_FREE, 15))
        assertEquals(0, OnboardingCoordinator.sanitizeDailyLimit(AppMode.SMOKE_FREE, -3))

        assertEquals(0, OnboardingCoordinator.sanitizeDailyLimit(AppMode.TRACKING, -5))
        assertEquals(0, OnboardingCoordinator.sanitizeDailyLimit(AppMode.TRACKING, 0))
        assertEquals(12, OnboardingCoordinator.sanitizeDailyLimit(AppMode.TRACKING, 12))
    }

    @Test
    fun `isDebounced enforces 750ms window and ignores initial or negative deltas`() {
        val t0 = 10_000_000_000L
        assertFalse(OnboardingCoordinator.isDebounced(0L, t0))
        assertTrue(OnboardingCoordinator.isDebounced(t0, t0))
        assertTrue(OnboardingCoordinator.isDebounced(t0, t0 + OnboardingCoordinator.REGISTER_DEBOUNCE_NS - 1L))
        assertFalse(OnboardingCoordinator.isDebounced(t0, t0 + OnboardingCoordinator.REGISTER_DEBOUNCE_NS))
        assertFalse(OnboardingCoordinator.isDebounced(t0, t0 + OnboardingCoordinator.REGISTER_DEBOUNCE_NS + 1_000L))
        assertFalse(OnboardingCoordinator.isDebounced(t0, t0 - 1L))
    }

    @Test
    fun `resolveInitialAchievements skips smoke-free unlocks in tracking mode`() {
        val manager = AchievementsManager()
        val launches = listOf(now - 10 * dayMs, now)
        val (unlocked, dates) = OnboardingCoordinator.resolveInitialAchievements(
            achievementsManager = manager,
            launches = launches,
            appMode = AppMode.TRACKING,
            validQuit = 0L,
            safeLimit = 10,
            nowMillis = now,
        )

        assertFalse("nosmoke_1d" in unlocked)
        assertFalse("nosmoke_3d" in unlocked)
        assertFalse("nosmoke_1w" in unlocked)
        assertEquals(unlocked, dates.keys)
    }

    @Test
    fun `resolveInitialAchievements unlocks historical smoke-free milestones with quit-relative timestamps`() {
        val manager = AchievementsManager()
        val quitDate = now - 8 * dayMs
        val (unlocked, dates) = OnboardingCoordinator.resolveInitialAchievements(
            achievementsManager = manager,
            launches = listOf(now),
            appMode = AppMode.SMOKE_FREE,
            validQuit = quitDate,
            safeLimit = 0,
            nowMillis = now,
        )

        assertTrue("nosmoke_1d" in unlocked)
        assertTrue("nosmoke_3d" in unlocked)
        assertTrue("nosmoke_1w" in unlocked)
        assertFalse("nosmoke_1m" in unlocked)
        assertEquals(quitDate + dayMs, dates["nosmoke_1d"])
        assertEquals(quitDate + 3 * dayMs, dates["nosmoke_3d"])
        assertEquals(quitDate + 7 * dayMs, dates["nosmoke_1w"])
        assertEquals(unlocked, dates.keys)
    }
}
