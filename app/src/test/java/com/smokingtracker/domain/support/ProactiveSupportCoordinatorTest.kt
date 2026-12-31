package com.smokingtracker.domain.support

import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.SupportPromptPreferencesState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class ProactiveSupportCoordinatorTest {

    private val zone = ZoneId.of("UTC")
    private val dayMs = TimeUnit.DAYS.toMillis(1)
    private val today = LocalDate.of(2026, 6, 15)
    private val now = today.atTime(LocalTime.of(12, 0)).atZone(zone).toInstant().toEpochMilli()
    private val tenLaunchDays = (9 downTo 0).map { offset ->
        today.minusDays(offset.toLong()).atTime(LocalTime.of(9, 0)).atZone(zone).toInstant().toEpochMilli()
    }

    private fun baseInput(
        isRegistered: Boolean = true,
        prefs: SupportPromptPreferencesState = SupportPromptPreferencesState(),
        appLaunchDates: List<Long> = tenLaunchDays,
        unlockedAchievementsCount: Int = 0,
        smokedTimestamps: List<Long> = emptyList(),
        resistedTimestamps: List<Long> = emptyList(),
        appMode: AppMode = AppMode.SMOKE_FREE,
        dailyLimit: Int = 0,
        packPrice: Float = 200f,
        packSize: Int = 20,
        currency: String = "RUB",
        historicalDailyAvg: Int = 20,
        quitDateMillis: Long = now - 10 * dayMs,
    ) = ProactiveSupportEvaluationInput(
        isRegistered = isRegistered,
        prefs = prefs,
        appLaunchDates = appLaunchDates,
        unlockedAchievementsCount = unlockedAchievementsCount,
        smokedTimestamps = smokedTimestamps,
        resistedTimestamps = resistedTimestamps,
        appMode = appMode,
        dailyLimit = dailyLimit,
        packPrice = packPrice,
        packSize = packSize,
        currency = currency,
        historicalDailyAvg = historicalDailyAvg,
        quitDateMillis = quitDateMillis,
    )

    @Test
    fun `resolvePrompt returns null when user is not registered`() {
        val result = ProactiveSupportCoordinator.resolvePrompt(
            input = baseInput(isRegistered = false),
            nowMillis = now,
            zoneId = zone,
        )
        assertNull(result)
    }

    @Test
    fun `resolvePrompt returns null on negative context in smoke-free and tracking modes`() {
        val smokeFreeRelapseToday = ProactiveSupportCoordinator.resolvePrompt(
            input = baseInput(
                appMode = AppMode.SMOKE_FREE,
                smokedTimestamps = listOf(now - 30 * 60_000L),
            ),
            nowMillis = now,
            zoneId = zone,
        )
        assertNull(smokeFreeRelapseToday)

        val trackingOverLimitToday = ProactiveSupportCoordinator.resolvePrompt(
            input = baseInput(
                appMode = AppMode.TRACKING,
                dailyLimit = 2,
                packPrice = 0f,
                unlockedAchievementsCount = 5,
                smokedTimestamps = listOf(
                    now - 3 * 3_600_000L,
                    now - 2 * 3_600_000L,
                    now - 1 * 3_600_000L,
                ),
            ),
            nowMillis = now,
            zoneId = zone,
        )
        assertNull(trackingOverLimitToday)
    }

    @Test
    fun `resolvePrompt returns money saved headline when savings threshold is met`() {
        val result = ProactiveSupportCoordinator.resolvePrompt(
            input = baseInput(
                currency = "EUR",
                packPrice = 200f,
                packSize = 20,
                historicalDailyAvg = 20,
                quitDateMillis = now - 10 * dayMs,
            ),
            nowMillis = now,
            zoneId = zone,
        )
        assertNotNull(result)
        assertEquals(SupportPromptHeadlineKind.MONEY_SAVED, result!!.headlineKind)
        assertEquals("EUR", result.currency)
        assertEquals(10, result.activeDays)
        assertTrue(result.totalMoneySaved >= 600f)
    }

    @Test
    fun `resolvePrompt returns active days headline when unlocked achievements meet threshold without pack price`() {
        val result = ProactiveSupportCoordinator.resolvePrompt(
            input = baseInput(
                appMode = AppMode.TRACKING,
                dailyLimit = 5,
                packPrice = 0f,
                historicalDailyAvg = 0,
                quitDateMillis = 0L,
                unlockedAchievementsCount = SupportPromptPolicy.MIN_ACHIEVEMENTS_FOR_PROACTIVE,
            ),
            nowMillis = now,
            zoneId = zone,
        )
        assertNotNull(result)
        assertEquals(SupportPromptHeadlineKind.ACTIVE_DAYS, result!!.headlineKind)
        assertEquals(0f, result.totalMoneySaved)
        assertEquals(10, result.activeDays)
    }

    @Test
    fun `resolvePrompt ignores yesterday and future timestamps for smokedTodayCount in specified zone`() {
        val yesterdayLate = today.minusDays(1).atTime(LocalTime.of(23, 59)).atZone(zone).toInstant().toEpochMilli()
        val futureLaterToday = now + 60 * 60_000L

        val result = ProactiveSupportCoordinator.resolvePrompt(
            input = baseInput(
                appMode = AppMode.TRACKING,
                dailyLimit = 2,
                packPrice = 0f,
                historicalDailyAvg = 0,
                quitDateMillis = 0L,
                unlockedAchievementsCount = SupportPromptPolicy.MIN_ACHIEVEMENTS_FOR_PROACTIVE,
                smokedTimestamps = listOf(
                    yesterdayLate,
                    now - 2 * 3_600_000L,
                    now - 1 * 3_600_000L,
                    futureLaterToday,
                ),
            ),
            nowMillis = now,
            zoneId = zone,
        )
        assertNotNull(result)
        assertEquals(SupportPromptHeadlineKind.ACTIVE_DAYS, result!!.headlineKind)
    }

    @Test
    fun `resolvePrompt uses earliest app launch date as tracking start in smoke-free mode`() {
        val result = ProactiveSupportCoordinator.resolvePrompt(
            input = baseInput(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = 0L,
                appLaunchDates = tenLaunchDays,
                historicalDailyAvg = 20,
                packPrice = 200f,
                packSize = 20,
                unlockedAchievementsCount = 0,
            ),
            nowMillis = now,
            zoneId = zone,
        )
        assertNotNull(result)
        assertEquals(SupportPromptHeadlineKind.MONEY_SAVED, result!!.headlineKind)
        assertTrue(result.totalMoneySaved >= 600f)
    }
}
