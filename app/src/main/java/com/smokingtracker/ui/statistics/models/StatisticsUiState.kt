package com.smokingtracker.ui.statistics.models

import androidx.compose.runtime.Immutable
import com.smokingtracker.StatisticsData
import com.smokingtracker.StatisticsManager
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.SupportPromptPreferencesState
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WakingSchedule

@Immutable
data class GraphScrollRequest(
    val target: String,
    val targetDateMillis: Long? = null,
)

@Immutable
data class StatisticsUiState(
    val smokingEntries: List<Long> = emptyList(),
    val nonResistedEntities: List<SmokingEntryEntity> = emptyList(),
    val resistedEntities: List<SmokingEntryEntity> = emptyList(),
    val resistedTimestamps: List<Long> = emptyList(),
    val firstAppLaunchDate: Long? = null,
    val supportPromptState: SupportPromptPreferencesState = SupportPromptPreferencesState(),
    val activeLaunchDaysCount: Int = 0,
    val dailyLimit: Int = 0,
    val pacingTimerEnabled: Boolean = false,
    val wakingSchedule: WakingSchedule = WakingSchedule.DEFAULT,
    val vibrationEnabled: Boolean = true,
    val packPrice: Float = 0.0f,
    val packSize: Int = UserPreferences.DEFAULT_PACK_SIZE,
    val currency: String = UserPreferences.DEFAULT_CURRENCY,
    val savingsGoalTitle: String = "",
    val savingsGoalAmount: Float = 0f,
    val hasHistoricalBaseline: Boolean = false,
    val historicalStartDate: Long = 0L,
    val historicalDailyAvg: Int = 0,
    val showLimitOnGraph: Boolean = true,
    val appMode: AppMode = AppMode.TRACKING,
    val quitDateMillis: Long = 0L,
    val stats: StatisticsData = StatisticsData.EMPTY,
    val savingsData: StatisticsManager.SavingsData = StatisticsManager.SavingsData(),
    val baselineAnalytics: StatisticsManager.SmokingBaselineAnalytics? = null,
    val smokingIntervals: StatisticsManager.SmokingIntervalData = StatisticsManager.SmokingIntervalData.EMPTY,
    val resistedIntervals: StatisticsManager.SmokingIntervalData = StatisticsManager.SmokingIntervalData.EMPTY,
)
