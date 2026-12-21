package com.smokingtracker.domain.support

import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.SupportPromptPreferencesState
import java.util.concurrent.TimeUnit

enum class SupportPromptHeadlineKind {
    MONEY_SAVED,
    ACTIVE_DAYS,
}

data class SupportPromptContext(
    val prefs: SupportPromptPreferencesState,
    val activeDays: Int,
    val totalMoneySaved: Float,
    val packPrice: Float,
    val currentStreakDays: Int,
    val unlockedAchievementsCount: Int,
    val smokedTodayCount: Int,
    val dailyLimit: Int,
    val appMode: AppMode,
    val nowMillis: Long,
)

object SupportPromptPolicy {
    const val STATS_BANNER_MIN_ACTIVE_DAYS = 7
    const val PROACTIVE_MIN_ACTIVE_DAYS = 10
    const val MIN_SAVED_PACKS = 3f
    const val MIN_STREAK_DAYS_FOR_PROACTIVE = 3
    const val MIN_ACHIEVEMENTS_FOR_PROACTIVE = 4
    const val COOLDOWN_DAYS = 30L
    val COOLDOWN_MILLIS: Long = TimeUnit.DAYS.toMillis(COOLDOWN_DAYS)
    const val COOLDOWN_MIN_NEW_ACTIVE_DAYS = 7
    const val MAX_AUTO_PROMPTS = 3

    fun shouldShowStatisticsBanner(
        prefs: SupportPromptPreferencesState,
        activeDays: Int,
        totalMoneySaved: Float,
        packPrice: Float,
        nowMillis: Long,
    ): Boolean {
        if (prefs.neverShow) return false
        if (activeDays < STATS_BANNER_MIN_ACTIVE_DAYS) return false
        if (packPrice <= 0f || totalMoneySaved < packPrice * MIN_SAVED_PACKS) return false
        if (prefs.lastPromptedAtMillis > 0L && (nowMillis - prefs.lastPromptedAtMillis) < COOLDOWN_MILLIS) {
            return false
        }
        return true
    }

    fun shouldShowProactiveSheet(ctx: SupportPromptContext): Boolean {
        if (ctx.prefs.neverShow) return false
        if (ctx.prefs.promptCount >= MAX_AUTO_PROMPTS) return false
        if (ctx.activeDays < PROACTIVE_MIN_ACTIVE_DAYS) return false

        // Negative-context guard: never ask right after a relapse or over-limit day.
        if (ctx.appMode == AppMode.SMOKE_FREE && ctx.smokedTodayCount > 0) return false
        if (ctx.appMode == AppMode.TRACKING && ctx.dailyLimit > 0 && ctx.smokedTodayCount > ctx.dailyLimit) {
            return false
        }

        // Cooldown guard: require both elapsed calendar time and new active days.
        if (ctx.prefs.lastPromptedAtMillis > 0L) {
            val elapsedMillis = ctx.nowMillis - ctx.prefs.lastPromptedAtMillis
            val newActiveDays = ctx.activeDays - ctx.prefs.lastPromptedActiveDays
            if (elapsedMillis < COOLDOWN_MILLIS || newActiveDays < COOLDOWN_MIN_NEW_ACTIVE_DAYS) {
                return false
            }
        }

        val hasSavingsWin = ctx.packPrice > 0f && ctx.totalMoneySaved >= ctx.packPrice * MIN_SAVED_PACKS
        val hasStreakWin = ctx.currentStreakDays >= MIN_STREAK_DAYS_FOR_PROACTIVE
        val hasAchievementsWin = ctx.unlockedAchievementsCount >= MIN_ACHIEVEMENTS_FOR_PROACTIVE
        return hasSavingsWin || hasStreakWin || hasAchievementsWin
    }

    fun resolveProactiveHeadlineKind(
        totalMoneySaved: Float,
        packPrice: Float,
    ): SupportPromptHeadlineKind =
        if (packPrice > 0f && totalMoneySaved >= packPrice) {
            SupportPromptHeadlineKind.MONEY_SAVED
        } else {
            SupportPromptHeadlineKind.ACTIVE_DAYS
        }
}
