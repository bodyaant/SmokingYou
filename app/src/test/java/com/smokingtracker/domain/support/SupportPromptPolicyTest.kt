package com.smokingtracker.domain.support

import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.SupportPromptPreferencesState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

class SupportPromptPolicyTest {

    private val dayMs = TimeUnit.DAYS.toMillis(1)
    private val baseNow = 1_800_000_000_000L

    private fun baseContext(
        prefs: SupportPromptPreferencesState = SupportPromptPreferencesState(),
        activeDays: Int = 10,
        totalMoneySaved: Float = 600f,
        packPrice: Float = 200f,
        currentStreakDays: Int = 0,
        unlockedAchievementsCount: Int = 0,
        smokedTodayCount: Int = 0,
        dailyLimit: Int = 10,
        appMode: AppMode = AppMode.TRACKING,
        nowMillis: Long = baseNow,
    ) = SupportPromptContext(
        prefs = prefs,
        activeDays = activeDays,
        totalMoneySaved = totalMoneySaved,
        packPrice = packPrice,
        currentStreakDays = currentStreakDays,
        unlockedAchievementsCount = unlockedAchievementsCount,
        smokedTodayCount = smokedTodayCount,
        dailyLimit = dailyLimit,
        appMode = appMode,
        nowMillis = nowMillis,
    )

    // --- Statistics Banner ---

    @Test
    fun `statistics banner hidden when neverShow is true`() {
        assertFalse(
            SupportPromptPolicy.shouldShowStatisticsBanner(
                prefs = SupportPromptPreferencesState(neverShow = true),
                activeDays = 30,
                totalMoneySaved = 5000f,
                packPrice = 200f,
                nowMillis = baseNow,
            )
        )
    }

    @Test
    fun `statistics banner respects minimum active days boundary`() {
        assertFalse(
            SupportPromptPolicy.shouldShowStatisticsBanner(
                prefs = SupportPromptPreferencesState(),
                activeDays = 6,
                totalMoneySaved = 600f,
                packPrice = 200f,
                nowMillis = baseNow,
            )
        )
        assertTrue(
            SupportPromptPolicy.shouldShowStatisticsBanner(
                prefs = SupportPromptPreferencesState(),
                activeDays = 7,
                totalMoneySaved = 600f,
                packPrice = 200f,
                nowMillis = baseNow,
            )
        )
    }

    @Test
    fun `statistics banner requires pack price and at least 3 saved packs`() {
        assertFalse(
            SupportPromptPolicy.shouldShowStatisticsBanner(
                prefs = SupportPromptPreferencesState(),
                activeDays = 10,
                totalMoneySaved = 1000f,
                packPrice = 0f,
                nowMillis = baseNow,
            )
        )
        assertFalse(
            SupportPromptPolicy.shouldShowStatisticsBanner(
                prefs = SupportPromptPreferencesState(),
                activeDays = 10,
                totalMoneySaved = 599.9f,
                packPrice = 200f,
                nowMillis = baseNow,
            )
        )
        assertTrue(
            SupportPromptPolicy.shouldShowStatisticsBanner(
                prefs = SupportPromptPreferencesState(),
                activeDays = 10,
                totalMoneySaved = 600f,
                packPrice = 200f,
                nowMillis = baseNow,
            )
        )
    }

    @Test
    fun `statistics banner respects 30 day cooldown`() {
        val lastAt = baseNow - 29L * dayMs
        assertFalse(
            SupportPromptPolicy.shouldShowStatisticsBanner(
                prefs = SupportPromptPreferencesState(lastPromptedAtMillis = lastAt),
                activeDays = 40,
                totalMoneySaved = 1000f,
                packPrice = 200f,
                nowMillis = baseNow,
            )
        )
        assertTrue(
            SupportPromptPolicy.shouldShowStatisticsBanner(
                prefs = SupportPromptPreferencesState(lastPromptedAtMillis = baseNow - 30L * dayMs),
                activeDays = 40,
                totalMoneySaved = 1000f,
                packPrice = 200f,
                nowMillis = baseNow,
            )
        )
    }

    // --- Proactive Sheet ---

    @Test
    fun `proactive sheet hidden when neverShow is true or max prompts reached`() {
        assertFalse(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(prefs = SupportPromptPreferencesState(neverShow = true))
            )
        )
        assertFalse(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(prefs = SupportPromptPreferencesState(promptCount = 3))
            )
        )
        assertTrue(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(prefs = SupportPromptPreferencesState(promptCount = 2))
            )
        )
    }

    @Test
    fun `proactive sheet respects minimum active days boundary`() {
        assertFalse(SupportPromptPolicy.shouldShowProactiveSheet(baseContext(activeDays = 9)))
        assertTrue(SupportPromptPolicy.shouldShowProactiveSheet(baseContext(activeDays = 10)))
    }

    @Test
    fun `proactive sheet blocks negative context for relapse and over limit`() {
        assertFalse(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(appMode = AppMode.SMOKE_FREE, smokedTodayCount = 1)
            )
        )
        assertFalse(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(appMode = AppMode.TRACKING, dailyLimit = 5, smokedTodayCount = 6)
            )
        )
        assertTrue(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(appMode = AppMode.TRACKING, dailyLimit = 5, smokedTodayCount = 5)
            )
        )
        assertTrue(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(appMode = AppMode.TRACKING, dailyLimit = 0, smokedTodayCount = 5)
            )
        )
    }

    @Test
    fun `proactive sheet cooldown requires both 30 elapsed days and 7 new active days`() {
        val thirtyDaysAgo = baseNow - 30L * dayMs
        assertFalse(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(
                    prefs = SupportPromptPreferencesState(
                        lastPromptedAtMillis = baseNow - 29L * dayMs,
                        lastPromptedActiveDays = 10,
                        promptCount = 1,
                    ),
                    activeDays = 20,
                )
            )
        )
        assertFalse(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(
                    prefs = SupportPromptPreferencesState(
                        lastPromptedAtMillis = thirtyDaysAgo,
                        lastPromptedActiveDays = 10,
                        promptCount = 1,
                    ),
                    activeDays = 16,
                )
            )
        )
        assertTrue(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(
                    prefs = SupportPromptPreferencesState(
                        lastPromptedAtMillis = thirtyDaysAgo,
                        lastPromptedActiveDays = 10,
                        promptCount = 1,
                    ),
                    activeDays = 17,
                )
            )
        )
    }

    @Test
    fun `proactive sheet requires at least one positive progress win`() {
        assertFalse(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(
                    totalMoneySaved = 0f,
                    packPrice = 200f,
                    currentStreakDays = 2,
                    unlockedAchievementsCount = 3,
                )
            )
        )
        assertTrue(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(
                    totalMoneySaved = 600f,
                    packPrice = 200f,
                    currentStreakDays = 0,
                    unlockedAchievementsCount = 0,
                )
            )
        )
        assertTrue(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(
                    totalMoneySaved = 0f,
                    packPrice = 0f,
                    currentStreakDays = 3,
                    unlockedAchievementsCount = 0,
                )
            )
        )
        assertTrue(
            SupportPromptPolicy.shouldShowProactiveSheet(
                baseContext(
                    totalMoneySaved = 0f,
                    packPrice = 0f,
                    currentStreakDays = 0,
                    unlockedAchievementsCount = 4,
                )
            )
        )
    }

    @Test
    fun `resolveProactiveHeadlineKind picks money saved only when at least one pack saved`() {
        assertEquals(
            SupportPromptHeadlineKind.MONEY_SAVED,
            SupportPromptPolicy.resolveProactiveHeadlineKind(totalMoneySaved = 200f, packPrice = 200f)
        )
        assertEquals(
            SupportPromptHeadlineKind.ACTIVE_DAYS,
            SupportPromptPolicy.resolveProactiveHeadlineKind(totalMoneySaved = 199.9f, packPrice = 200f)
        )
        assertEquals(
            SupportPromptHeadlineKind.ACTIVE_DAYS,
            SupportPromptPolicy.resolveProactiveHeadlineKind(totalMoneySaved = 500f, packPrice = 0f)
        )
    }
}
