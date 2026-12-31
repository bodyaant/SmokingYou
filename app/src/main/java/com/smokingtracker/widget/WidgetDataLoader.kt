package com.smokingtracker.widget

import android.content.Context
import com.smokingtracker.AchievementsManager
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.ColorPreset
import com.smokingtracker.data.preferences.ThemePreference
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.domain.statistics.PacingCalculator
import com.smokingtracker.domain.statistics.PacingState
import com.smokingtracker.domain.statistics.SavingsCalculator
import com.smokingtracker.domain.statistics.SavingsData
import com.smokingtracker.domain.statistics.StreakCalculator
import com.smokingtracker.domain.statistics.WhoRecoveryCalculator
import com.smokingtracker.domain.statistics.WhoRecoveryProgress
import com.smokingtracker.groupCountByDay
import com.smokingtracker.notification.OngoingNotificationManager
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.util.LocaleHelper
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

data class WidgetDataSnapshot(
    val isRegistered: Boolean = false,
    val appMode: AppMode = AppMode.TRACKING,
    val dailyLimit: Int = 0,
    val todayCount: Int = 0,
    val todayResistedCount: Int = 0,
    val referenceTimestamp: Long? = null,
    val elapsedMillis: Long = 0L,
    val streakDays: Int = 0,
    val last7DaysCounts: List<Int> = List(7) { 0 },
    val last7DaysLabels: List<String> = List(7) { "" },
    val avg7Days: Float = 0f,
    val savingsData: SavingsData = SavingsData(),
    val currencyCode: String = UserPreferences.DEFAULT_CURRENCY,
    val currencySymbol: String = "$",
    val savingsGoalTitle: String = "",
    val savingsGoalAmount: Float = 0f,
    val whoProgress: WhoRecoveryProgress = WhoRecoveryProgress.EMPTY,
    val nextAchievementTitleResId: Int? = null,
    val nextAchievementRemainingMs: Long? = null,
    val allAchievementsCompleted: Boolean = false,
    val pacingTimerEnabled: Boolean = false,
    val pacingState: PacingState = PacingState.Disabled,
    val appThemePreference: ThemePreference = ThemePreference.SYSTEM,
    val appColorPreset: ColorPreset = ColorPreset.SYSTEM,
    val appAmoledTheme: Boolean = false,
    val nowMillis: Long = System.currentTimeMillis(),
) {
    val isSmokeFreeMode: Boolean get() = appMode == AppMode.SMOKE_FREE
    val hasAnchor: Boolean get() = referenceTimestamp != null
    val savingsGoalProgress: Float
        get() = if (savingsGoalAmount > 0f) {
            (savingsData.totalMoneySaved / savingsGoalAmount).coerceIn(0f, 1f)
        } else {
            0f
        }
}

class WidgetDataLoader(
    private val repository: SmokingRepository,
    private val userPreferences: UserPreferences,
    private val appMetaPreferences: AppMetaPreferences,
    private val themePreferences: ThemePreferences,
) {
    suspend fun loadSnapshot(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): WidgetDataSnapshot {
        val localizedContext = LocaleHelper.localizedContext(context)
        val locale = localizedContext.resources.configuration.locales.let {
            if (it.isEmpty) Locale.getDefault() else it[0]
        }

        val appThemePref = themePreferences.appTheme.first()
        val appColorPreset = themePreferences.colorPreset.first()
        val appAmoledTheme = themePreferences.amoledTheme.first()

        val isRegistered = appMetaPreferences.isRegistered.first()
        if (!isRegistered) {
            return WidgetDataSnapshot(
                isRegistered = false,
                last7DaysLabels = buildDayLabels(LocalDate.now(zoneId), locale),
                appThemePreference = appThemePref,
                appColorPreset = appColorPreset,
                appAmoledTheme = appAmoledTheme,
                nowMillis = nowMillis,
            )
        }

        val allEntries = repository.getAllEntries()
        val smokedTimestamps = ArrayList<Long>(allEntries.size)
        val resistedTimestamps = ArrayList<Long>()
        var lastSmokedTimestamp: Long? = null

        for (entry in allEntries) {
            if (entry.isResisted) {
                resistedTimestamps.add(entry.timestamp)
            } else {
                smokedTimestamps.add(entry.timestamp)
                if (entry.timestamp in 1L..nowMillis && (lastSmokedTimestamp == null || entry.timestamp > lastSmokedTimestamp)) {
                    lastSmokedTimestamp = entry.timestamp
                }
            }
        }

        val appMode = userPreferences.appMode.first()
        val quitDateMillis = userPreferences.quitDateMillis.first()
        val dailyLimit = userPreferences.dailyLimit.first()
        val pacingTimerEnabled = userPreferences.pacingTimerEnabled.first()
        val wakingSchedule = userPreferences.wakingSchedule.first()
        val packPrice = userPreferences.packPrice.first()
        val packSize = userPreferences.packSize.first()
        val currencyCode = userPreferences.currency.first()
        val historicalDailyAvg = userPreferences.historicalDailyAvg.first()
        val savingsGoalTitle = userPreferences.savingsGoalTitle.first()
        val savingsGoalAmount = userPreferences.savingsGoalAmount.first()
        val launchDates = appMetaPreferences.appLaunchDates.first()
        val unlockedAchievements = appMetaPreferences.unlockedAchievements.first()
        val firstLaunchMillis = launchDates.minOrNull()

        val today = LocalDate.now(zoneId)
        val todayStart = startOfDayMillis(today, zoneId)
        val todayEnd = (startOfDayMillis(today.plusDays(1), zoneId) - 1L).coerceAtLeast(todayStart)

        val todayCount = smokedTimestamps.count { it in todayStart..todayEnd }
        val todayResistedCount = resistedTimestamps.count { it in todayStart..todayEnd }

        val referenceTimestamp = OngoingNotificationManager.resolveTimerReferenceTimestamp(
            showTimer = true,
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            lastSmokedTimestamp = lastSmokedTimestamp,
            firstAppLaunchMillis = if (appMode == AppMode.SMOKE_FREE) firstLaunchMillis else null,
            nowMillis = nowMillis,
        )
        val elapsedMillis = referenceTimestamp?.let { (nowMillis - it).coerceAtLeast(0L) } ?: 0L
        val elapsedMinutes = elapsedMillis / 60_000f

        val chartSource = if (appMode == AppMode.SMOKE_FREE) resistedTimestamps else smokedTimestamps
        val countsByDay = groupCountByDay(chartSource.filter { it in 1L..nowMillis }, zoneId)
        val last7DaysCounts = (6 downTo 0).map { offset ->
            countsByDay[today.minusDays(offset.toLong())] ?: 0
        }
        val avg7Days = last7DaysCounts.sum() / 7f

        val savingsData = SavingsCalculator.calculateSavings(
            entries = smokedTimestamps,
            resistedCount = resistedTimestamps.size,
            dailyLimit = dailyLimit,
            packPrice = packPrice,
            packSize = packSize,
            trackingStartMillis = firstLaunchMillis,
            zoneId = zoneId,
            nowMillis = nowMillis,
            appMode = appMode,
            historicalDailyAvg = historicalDailyAvg,
            quitDateMillis = quitDateMillis,
            resistedEntries = resistedTimestamps,
        )

        val streakDays = StreakCalculator.currentSmokeFreeStreakDays(
            entries = smokedTimestamps,
            zoneId = zoneId,
            trackingStartMillis = firstLaunchMillis,
            nowMillis = nowMillis,
            appMode = appMode,
            quitDateMillis = quitDateMillis,
        )

        val whoProgress = WhoRecoveryCalculator.calculateProgress(
            elapsedMinutes = elapsedMinutes,
            hasAnchor = referenceTimestamp != null,
        )

        val nextMilestone = referenceTimestamp?.let {
            AchievementsManager.nextNoSmokeMilestone(
                elapsedMillis = elapsedMillis,
                unlockedAchievements = unlockedAchievements,
            )
        }

        val pacingState = PacingCalculator.calculate(
            enabled = pacingTimerEnabled,
            appMode = appMode,
            dailyLimit = dailyLimit,
            schedule = wakingSchedule,
            smokedTimestamps = smokedTimestamps,
            nowMillis = nowMillis,
            zoneId = zoneId,
        )

        return WidgetDataSnapshot(
            isRegistered = true,
            appMode = appMode,
            dailyLimit = dailyLimit,
            todayCount = todayCount,
            todayResistedCount = todayResistedCount,
            referenceTimestamp = referenceTimestamp,
            elapsedMillis = elapsedMillis,
            streakDays = streakDays,
            last7DaysCounts = last7DaysCounts,
            last7DaysLabels = buildDayLabels(today, locale),
            avg7Days = avg7Days,
            savingsData = savingsData,
            currencyCode = currencyCode,
            currencySymbol = currencySymbol(currencyCode),
            savingsGoalTitle = savingsGoalTitle,
            savingsGoalAmount = savingsGoalAmount,
            whoProgress = whoProgress,
            nextAchievementTitleResId = nextMilestone?.achievement?.titleResId,
            nextAchievementRemainingMs = nextMilestone?.remainingMs,
            allAchievementsCompleted = nextMilestone?.allMilestonesCompleted ?: false,
            pacingTimerEnabled = pacingTimerEnabled,
            pacingState = pacingState,
            appThemePreference = appThemePref,
            appColorPreset = appColorPreset,
            appAmoledTheme = appAmoledTheme,
            nowMillis = nowMillis,
        )
    }

    internal fun buildDayLabels(today: LocalDate, locale: Locale): List<String> =
        (6 downTo 0).map { offset ->
            today.minusDays(offset.toLong())
                .dayOfWeek
                .getDisplayName(TextStyle.NARROW, locale)
                .uppercase(locale)
        }

    companion object {
        fun samplePreviewSnapshot(base: WidgetDataSnapshot): WidgetDataSnapshot {
            if (base.isRegistered && (base.hasAnchor || base.todayCount > 0 || base.todayResistedCount > 0)) {
                return base
            }
            return base.copy(
                isRegistered = true,
                todayCount = 4,
                todayResistedCount = 2,
                dailyLimit = if (base.dailyLimit > 0) base.dailyLimit else 10,
                referenceTimestamp = base.nowMillis - 5_100_000L, // 1h 25m
                elapsedMillis = 5_100_000L,
                streakDays = 5,
                last7DaysCounts = listOf(8, 7, 6, 9, 5, 6, 4),
                avg7Days = 6.4f,
                savingsData = SavingsData(
                    currentStreakDays = 5,
                    streakCigarettesSaved = 24,
                    resistedCount = 9,
                    totalMoneySaved = 18.5f,
                    totalLifeMinutes = 264,
                    totalAvoidedCigarettes = 24,
                ),
                savingsGoalTitle = base.savingsGoalTitle,
                savingsGoalAmount = if (base.savingsGoalAmount > 0f) base.savingsGoalAmount else 50f,
                whoProgress = WhoRecoveryCalculator.calculateProgress(
                    elapsedMinutes = 85f,
                    hasAnchor = true,
                ),
                pacingTimerEnabled = !base.isSmokeFreeMode,
                pacingState = if (!base.isSmokeFreeMode) {
                    PacingState.Waiting(
                        nextAllowedMillis = base.nowMillis + 45 * 60_000L,
                        effectiveIntervalMs = 2 * 3_600_000L,
                        baseIntervalMs = 2 * 3_600_000L,
                        isExtended = false,
                        extensionMillis = 0L,
                        remainingToday = 6,
                        windowEndMillis = base.nowMillis + 8 * 3_600_000L,
                    )
                } else {
                    PacingState.Disabled
                },
            )
        }
    }
}
