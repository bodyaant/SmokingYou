package com.smokingtracker

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.NotificationPreferences
import com.smokingtracker.data.preferences.SupportPromptPreferencesState
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.data.repository.TriggerRepository
import com.smokingtracker.widget.WidgetUpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

class StatisticsViewModel(
    private val repository: SmokingRepository,
    private val triggerRepository: TriggerRepository,
    private val userPreferences: UserPreferences,
    private val themePreferences: ThemePreferences,
    private val notificationPreferences: NotificationPreferences,
    private val appMetaPreferences: AppMetaPreferences,
    private val achievementsCoordinator: AchievementsCoordinator,
    val statisticsManager: StatisticsManager = StatisticsManager(),
    private val widgetUpdateManager: WidgetUpdateManager? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    private val analyticsVisitMutex = Mutex()
    private val lastAnalyticsVisitTimestampNs = AtomicLong(0L)

    private val _graphScrollTarget = MutableStateFlow<String?>(null)
    val graphScrollTarget: StateFlow<String?> = _graphScrollTarget.asStateFlow()

    private val _graphTargetDateMillis = MutableStateFlow<Long?>(null)
    val graphTargetDateMillis: StateFlow<Long?> = _graphTargetDateMillis.asStateFlow()

    private val timeRefreshMillis = MutableStateFlow(System.currentTimeMillis())

    fun refreshTimeMetrics(nowMillis: Long = System.currentTimeMillis()) {
        timeRefreshMillis.value = nowMillis
    }

    fun setGraphScrollTarget(target: String?, dateMillis: Long? = null) {
        val clean = target?.trim()?.takeIf { it.isNotEmpty() }
        _graphTargetDateMillis.value = dateMillis?.takeIf { it > 0L }
        _graphScrollTarget.value = clean
    }

    fun clearGraphScrollTarget() {
        _graphScrollTarget.value = null
        _graphTargetDateMillis.value = null
    }

    val smokingEntries: StateFlow<List<Long>> = repository.nonResistedTimestamps
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val nonResistedEntities: StateFlow<List<SmokingEntryEntity>> = repository.nonResistedEntries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val resistedEntries: StateFlow<List<SmokingEntryEntity>> = repository.resistedEntries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val resistedTimestampsFlow: Flow<List<Long>> = repository.resistedEntries
        .map { list -> list.map { it.timestamp } }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)

    val resistedTimestamps: StateFlow<List<Long>> = resistedTimestampsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val firstAppLaunchDateFlow: Flow<Long?> = appMetaPreferences.appLaunchDates
        .map { it.minOrNull() }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)

    val firstAppLaunchDate: StateFlow<Long?> = firstAppLaunchDateFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val supportPromptState: StateFlow<SupportPromptPreferencesState> = appMetaPreferences.supportPromptState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SupportPromptPreferencesState()
        )

    val activeLaunchDaysCount: StateFlow<Int> = appMetaPreferences.appLaunchDates
        .map { it.size }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val dailyLimit: StateFlow<Int> = userPreferences.dailyLimit.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val pacingTimerEnabled: StateFlow<Boolean> = userPreferences.pacingTimerEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val wakingSchedule: StateFlow<WakingSchedule> = userPreferences.wakingSchedule.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WakingSchedule.DEFAULT
    )

    val vibrationEnabled: StateFlow<Boolean> = themePreferences.vibrationEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val packPrice: StateFlow<Float> = userPreferences.packPrice.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0.0f
    )

    val packSize: StateFlow<Int> = userPreferences.packSize.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences.DEFAULT_PACK_SIZE
    )

    val currency: StateFlow<String> = userPreferences.currency.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences.DEFAULT_CURRENCY
    )

    val savingsGoalTitle: StateFlow<String> = userPreferences.savingsGoalTitle.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val savingsGoalAmount: StateFlow<Float> = userPreferences.savingsGoalAmount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0f
    )

    val hasHistoricalBaseline: StateFlow<Boolean> = userPreferences.hasHistoricalBaseline.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val historicalStartDate: StateFlow<Long> = userPreferences.historicalStartDate.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0L
    )

    val historicalDailyAvg: StateFlow<Int> = userPreferences.historicalDailyAvg.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val customTriggers: StateFlow<List<String>> = triggerRepository.customTriggers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val disabledDefaultTriggers: StateFlow<Set<String>> = triggerRepository.disabledDefaultTriggers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val showLimitOnGraph: StateFlow<Boolean> = userPreferences.showLimitOnGraph.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val appMode: StateFlow<AppMode> = userPreferences.appMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppMode.TRACKING
    )

    val quitDateMillis: StateFlow<Long> = userPreferences.quitDateMillis.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0L
    )

    val stats: StateFlow<StatisticsData> = combine(
        repository.nonResistedTimestamps,
        firstAppLaunchDateFlow,
        userPreferences.appMode,
        userPreferences.quitDateMillis,
        timeRefreshMillis
    ) { entries, trackingStart, mode, quitDate, nowMillis ->
        statisticsManager.calculateStats(
            entries = entries,
            trackingStartMillis = if (mode == AppMode.SMOKE_FREE) trackingStart else null,
            nowMillis = nowMillis,
            appMode = mode,
            quitDateMillis = quitDate
        )
    }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StatisticsData.EMPTY
        )

    val savingsData: StateFlow<StatisticsManager.SavingsData> = combine(
        repository.nonResistedTimestamps,
        resistedTimestampsFlow,
        combine(userPreferences.dailyLimit, userPreferences.historicalDailyAvg) { limit, histAvg -> limit to histAvg },
        combine(userPreferences.packPrice, userPreferences.packSize) { price, size -> price to size },
        combine(
            userPreferences.appMode,
            userPreferences.quitDateMillis,
            firstAppLaunchDateFlow,
            timeRefreshMillis
        ) { mode, quitDate, launch, nowMillis ->
            ModeTimePart(mode, quitDate, launch, nowMillis)
        }
    ) { entries, resistedTs, (limit, histAvg), (price, size), modeTime ->
        statisticsManager.calculateSavings(
            entries = entries,
            resistedCount = resistedTs.size,
            dailyLimit = limit,
            packPrice = price,
            packSize = size,
            trackingStartMillis = if (modeTime.appMode == AppMode.SMOKE_FREE) modeTime.firstLaunch else null,
            nowMillis = modeTime.nowMillis,
            appMode = modeTime.appMode,
            historicalDailyAvg = histAvg,
            quitDateMillis = modeTime.quitDateMillis,
            resistedEntries = resistedTs
        )
    }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StatisticsManager.SavingsData()
        )

    val baselineAnalytics: StateFlow<StatisticsManager.SmokingBaselineAnalytics?> = combine(
        combine(
            userPreferences.hasHistoricalBaseline,
            userPreferences.historicalStartDate,
            userPreferences.historicalDailyAvg,
            userPreferences.packPrice,
            userPreferences.packSize
        ) { hasBaseline, startDate, dailyAvg, price, size ->
            BaselinePrefsPart(hasBaseline, startDate, dailyAvg, price, size)
        },
        repository.nonResistedTimestamps,
        resistedTimestampsFlow,
        firstAppLaunchDateFlow,
        combine(
            userPreferences.appMode,
            userPreferences.quitDateMillis,
            timeRefreshMillis
        ) { mode, quitDate, nowMillis ->
            ModeTimePart(mode, quitDate, null, nowMillis)
        }
    ) { prefs, entries, resistedTs, trackingStart, modeTime ->
        if (prefs.hasBaseline) {
            statisticsManager.calculateBaselineAnalytics(
                startDate = prefs.startDate,
                dailyAvg = prefs.dailyAvg,
                packPrice = prefs.packPrice,
                packSize = prefs.packSize,
                entries = entries,
                resistedEntries = resistedTs,
                trackingStartMillis = trackingStart,
                nowMillis = modeTime.nowMillis,
                appMode = modeTime.appMode,
                quitDateMillis = modeTime.quitDateMillis
            )
        } else {
            null
        }
    }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val smokingIntervals: StateFlow<StatisticsManager.SmokingIntervalData> = combine(
        repository.nonResistedTimestamps,
        timeRefreshMillis
    ) { entries, nowMillis ->
        statisticsManager.calculateSmokingIntervals(entries, nowMillis = nowMillis)
    }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StatisticsManager.SmokingIntervalData.EMPTY
        )

    val resistedIntervals: StateFlow<StatisticsManager.SmokingIntervalData> = combine(
        resistedTimestampsFlow,
        timeRefreshMillis
    ) { entries, nowMillis ->
        statisticsManager.calculateSmokingIntervals(entries, nowMillis = nowMillis, applySleepFilter = false)
    }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StatisticsManager.SmokingIntervalData.EMPTY
        )

    val hourlyDistribution: StateFlow<StatisticsManager.HourlyDistributionData> = repository.nonResistedTimestamps
        .map { entries -> statisticsManager.calculateHourlyDistribution(entries) }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StatisticsManager.HourlyDistributionData.EMPTY
        )

    suspend fun addCustomTriggerSuspend(name: String): String? =
        triggerRepository.addCustomTrigger(name)

    fun addCustomTrigger(name: String, onResult: ((String?) -> Unit)? = null) {
        safeLaunch(ioDispatcher) {
            val added = addCustomTriggerSuspend(name)
            if (onResult != null) {
                withContext(mainDispatcher) {
                    onResult(added)
                }
            }
        }
    }

    fun removeCustomTrigger(name: String) {
        safeLaunch(ioDispatcher) {
            triggerRepository.removeCustomTrigger(name)
        }
    }

    fun toggleDefaultTrigger(key: String, isEnabled: Boolean) {
        safeLaunch(ioDispatcher) {
            triggerRepository.toggleDefaultTrigger(key, isEnabled)
        }
    }

    fun onAnalyticsTabVisited() {
        val nowNs = System.nanoTime()
        val prevNs = lastAnalyticsVisitTimestampNs.get()
        if (prevNs != 0L && (nowNs - prevNs) in 0L until ANALYTICS_VISIT_COOLDOWN_NS) {
            return
        }
        if (!lastAnalyticsVisitTimestampNs.compareAndSet(prevNs, nowNs)) {
            return
        }

        safeLaunch(ioDispatcher) {
            analyticsVisitMutex.withLock {
                appMetaPreferences.recordAnalyticsVisit()
                achievementsCoordinator.checkAndUpdateSuspend()
            }
        }
    }

    fun refreshStatistics() {
        timeRefreshMillis.value = System.currentTimeMillis()
        safeLaunch(ioDispatcher) {
            achievementsCoordinator.checkAndUpdateSuspend()
        }
    }

    fun saveSavingsGoal(title: String, amount: Float) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() && (!amount.isFinite() || amount <= 0f)) {
            safeLaunch(ioDispatcher) {
                userPreferences.saveSavingsGoal("", 0f)
                widgetUpdateManager?.updateAllAsync()
            }
            return
        }
        if (cleanTitle.isEmpty() || !amount.isFinite() || amount <= 0f) return
        val safeAmount = amount.coerceAtMost(MAX_SAVINGS_GOAL_AMOUNT)

        safeLaunch(ioDispatcher) {
            userPreferences.saveSavingsGoal(cleanTitle, safeAmount)
            widgetUpdateManager?.updateAllAsync()
        }
    }

    fun snoozeSupportPrompt() {
        safeLaunch(ioDispatcher) {
            val activeDays = appMetaPreferences.appLaunchDates.first().size
            appMetaPreferences.snoozeSupportPrompt(
                nowMillis = System.currentTimeMillis(),
                activeDays = activeDays,
            )
        }
    }

    fun optOutSupportPrompt() {
        safeLaunch(ioDispatcher) {
            appMetaPreferences.optOutSupportPrompt()
        }
    }

    private fun safeLaunch(
        dispatcher: CoroutineDispatcher = ioDispatcher,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch(dispatcher) {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error in StatisticsViewModel coroutine", e)
            }
        }
    }

    private data class ModeTimePart(
        val appMode: AppMode,
        val quitDateMillis: Long,
        val firstLaunch: Long?,
        val nowMillis: Long
    )

    private data class BaselinePrefsPart(
        val hasBaseline: Boolean,
        val startDate: Long,
        val dailyAvg: Int,
        val packPrice: Float,
        val packSize: Int
    )

    companion object {
        private const val TAG = "StatisticsViewModel"
        private const val ANALYTICS_VISIT_COOLDOWN_NS = 3_000_000_000L // 3s cooldown across rotations/recompositions
        private const val MAX_DAILY_AVG = 500
        private const val MAX_PACK_SIZE = 1000
        private const val MAX_PACK_PRICE = 1_000_000f
        private const val MAX_SAVINGS_GOAL_AMOUNT = 100_000_000f
    }
}
