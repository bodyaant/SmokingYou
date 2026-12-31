package com.smokingtracker.domain.support

import com.smokingtracker.StatisticsManager
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.SupportPromptPreferencesState
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.startOfDayMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicBoolean

data class ProactiveSupportPromptState(
    val headlineKind: SupportPromptHeadlineKind,
    val totalMoneySaved: Float,
    val currency: String,
    val activeDays: Int,
)

data class ProactiveSupportEvaluationInput(
    val isRegistered: Boolean,
    val prefs: SupportPromptPreferencesState,
    val appLaunchDates: List<Long>,
    val unlockedAchievementsCount: Int,
    val smokedTimestamps: List<Long>,
    val resistedTimestamps: List<Long>,
    val appMode: AppMode,
    val dailyLimit: Int,
    val packPrice: Float,
    val packSize: Int,
    val currency: String,
    val historicalDailyAvg: Int,
    val quitDateMillis: Long,
)

class ProactiveSupportCoordinator(
    private val appMetaPreferences: AppMetaPreferences,
    private val userPreferences: UserPreferences,
    private val repository: SmokingRepository? = null,
    private val statisticsManager: StatisticsManager = StatisticsManager(),
) {
    private val _prompt = MutableStateFlow<ProactiveSupportPromptState?>(null)
    val prompt: StateFlow<ProactiveSupportPromptState?> = _prompt.asStateFlow()

    private val evaluatedThisSession = AtomicBoolean(false)

    fun tryMarkEvaluatedThisSession(): Boolean = evaluatedThisSession.compareAndSet(false, true)

    suspend fun evaluate(nowMillis: Long = System.currentTimeMillis()) {
        val snapshot = appMetaPreferences.getAchievementMetaSnapshot()
        if (!snapshot.isRegistered) return

        val prefs = appMetaPreferences.getSupportPromptState()
        val entries = repository?.nonResistedTimestamps?.first().orEmpty()
        val resistedTs = repository?.resistedEntries?.first()?.map { it.timestamp }.orEmpty()

        val input = ProactiveSupportEvaluationInput(
            isRegistered = snapshot.isRegistered,
            prefs = prefs,
            appLaunchDates = snapshot.appLaunchDates.toList(),
            unlockedAchievementsCount = snapshot.unlockedAchievements.size,
            smokedTimestamps = entries,
            resistedTimestamps = resistedTs,
            appMode = userPreferences.appMode.first(),
            dailyLimit = userPreferences.dailyLimit.first(),
            packPrice = userPreferences.packPrice.first(),
            packSize = userPreferences.packSize.first(),
            currency = userPreferences.currency.first(),
            historicalDailyAvg = userPreferences.historicalDailyAvg.first(),
            quitDateMillis = userPreferences.quitDateMillis.first(),
        )

        val resolved = resolvePrompt(
            input = input,
            statisticsManager = statisticsManager,
            nowMillis = nowMillis,
        )
        if (resolved != null) {
            _prompt.value = resolved
        }
    }

    fun dismissPrompt() {
        _prompt.value = null
    }

    suspend fun persistSnooze(nowMillis: Long = System.currentTimeMillis()) {
        val activeDays = appMetaPreferences.appLaunchDates.first().size
        appMetaPreferences.snoozeSupportPrompt(
            nowMillis = nowMillis,
            activeDays = activeDays,
        )
    }

    suspend fun persistOptOut() {
        appMetaPreferences.optOutSupportPrompt()
    }

    companion object {
        fun resolvePrompt(
            input: ProactiveSupportEvaluationInput,
            statisticsManager: StatisticsManager = StatisticsManager(),
            nowMillis: Long = System.currentTimeMillis(),
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): ProactiveSupportPromptState? {
            if (!input.isRegistered) return null

            val todayStart = startOfDayMillis(nowMillis, zoneId)
            val smokedTodayCount = input.smokedTimestamps.count { it in todayStart..nowMillis }

            val savings = statisticsManager.calculateSavings(
                entries = input.smokedTimestamps,
                resistedCount = input.resistedTimestamps.size,
                dailyLimit = input.dailyLimit,
                packPrice = input.packPrice,
                packSize = input.packSize,
                trackingStartMillis = if (input.appMode == AppMode.SMOKE_FREE) {
                    input.appLaunchDates.minOrNull()
                } else {
                    null
                },
                appMode = input.appMode,
                historicalDailyAvg = input.historicalDailyAvg,
                quitDateMillis = input.quitDateMillis,
                resistedEntries = input.resistedTimestamps,
            )

            val ctx = SupportPromptContext(
                prefs = input.prefs,
                activeDays = input.appLaunchDates.size,
                totalMoneySaved = savings.totalMoneySaved,
                packPrice = input.packPrice,
                currentStreakDays = savings.currentStreakDays,
                unlockedAchievementsCount = input.unlockedAchievementsCount,
                smokedTodayCount = smokedTodayCount,
                dailyLimit = input.dailyLimit,
                appMode = input.appMode,
                nowMillis = nowMillis,
            )

            if (!SupportPromptPolicy.shouldShowProactiveSheet(ctx)) return null

            return ProactiveSupportPromptState(
                headlineKind = SupportPromptPolicy.resolveProactiveHeadlineKind(
                    totalMoneySaved = savings.totalMoneySaved,
                    packPrice = input.packPrice,
                ),
                totalMoneySaved = savings.totalMoneySaved,
                currency = input.currency,
                activeDays = input.appLaunchDates.size,
            )
        }
    }
}
