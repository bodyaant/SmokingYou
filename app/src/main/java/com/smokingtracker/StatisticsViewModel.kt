package com.smokingtracker

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.NotificationPreferences
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.repository.SmokingEntry
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.data.repository.TriggerRepository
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
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    private val analyticsVisitMutex = Mutex()
    private val baselineMutex = Mutex()
    private val lastAnalyticsVisitTimestampNs = AtomicLong(0L)

    private val _graphScrollTarget = MutableStateFlow<String?>(null)
    val graphScrollTarget: StateFlow<String?> = _graphScrollTarget.asStateFlow()

    fun setGraphScrollTarget(target: String?) {
        val clean = target?.trim()?.takeIf { it.isNotEmpty() }
        _graphScrollTarget.value = clean
    }

    fun clearGraphScrollTarget() {
        _graphScrollTarget.value = null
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

    val nonResistedDomainEntries: StateFlow<List<SmokingEntry>> = repository.smokedEntries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val resistedDomainEntries: StateFlow<List<SmokingEntry>> = repository.resistedDomainEntries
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

    val dailyLimit: StateFlow<Int> = userPreferences.dailyLimit.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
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

    val historicalPackPrice: StateFlow<Float> = userPreferences.historicalPackPrice.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0f
    )

    val historicalPackSize: StateFlow<Int> = userPreferences.historicalPackSize.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences.DEFAULT_PACK_SIZE
    )

    val historicalTriggerPriorities: StateFlow<List<String>> = userPreferences.historicalTriggerPriorities.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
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
        userPreferences.quitDateMillis
    ) { entries, trackingStart, mode, quitDate ->
        statisticsManager.calculateStats(
            entries = entries,
            trackingStartMillis = if (mode == AppMode.SMOKE_FREE) trackingStart else null,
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
        combine(userPreferences.appMode, userPreferences.quitDateMillis, firstAppLaunchDateFlow) { mode, quitDate, launch ->
            Triple(mode, quitDate, launch)
        }
    ) { entries, resistedTs, (limit, histAvg), (price, size), (mode, quitDate, launch) ->
        statisticsManager.calculateSavings(
            entries = entries,
            resistedCount = resistedTs.size,
            dailyLimit = limit,
            packPrice = price,
            packSize = size,
            trackingStartMillis = if (mode == AppMode.SMOKE_FREE) launch else null,
            appMode = mode,
            historicalDailyAvg = histAvg,
            quitDateMillis = quitDate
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
        combine(userPreferences.appMode, userPreferences.quitDateMillis) { mode, quitDate -> mode to quitDate }
    ) { prefs, entries, resistedTs, trackingStart, (mode, quitDate) ->
        if (prefs.hasBaseline) {
            statisticsManager.calculateBaselineAnalytics(
                startDate = prefs.startDate,
                dailyAvg = prefs.dailyAvg,
                packPrice = prefs.packPrice,
                packSize = prefs.packSize,
                entries = entries,
                resistedEntries = resistedTs,
                trackingStartMillis = trackingStart,
                appMode = mode,
                quitDateMillis = quitDate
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

    val smokingIntervals: StateFlow<StatisticsManager.SmokingIntervalData> = repository.nonResistedTimestamps
        .map { entries -> statisticsManager.calculateSmokingIntervals(entries) }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StatisticsManager.SmokingIntervalData.EMPTY
        )

    val resistedIntervals: StateFlow<StatisticsManager.SmokingIntervalData> = resistedTimestampsFlow
        .map { entries -> statisticsManager.calculateSmokingIntervals(entries) }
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
        safeLaunch(ioDispatcher) {
            achievementsCoordinator.checkAndUpdateSuspend()
        }
    }

    fun saveBaseline(
        startDate: Long,
        dailyAvg: Int,
        packPrice: Float = this.packPrice.value,
        packSize: Int = this.packSize.value
    ) {
        val now = System.currentTimeMillis()
        if (startDate <= 0L || startDate > now || dailyAvg <= 0) return

        val safeDailyAvg = dailyAvg.coerceIn(1, MAX_DAILY_AVG)
        val safePackPrice = if (packPrice.isFinite() && packPrice >= 0f) {
            packPrice.coerceAtMost(MAX_PACK_PRICE)
        } else {
            0f
        }
        val safePackSize = packSize.takeIf { it in 1..MAX_PACK_SIZE } ?: UserPreferences.DEFAULT_PACK_SIZE

        safeLaunch(ioDispatcher) {
            baselineMutex.withLock {
                val existingPriorities = userPreferences.historicalTriggerPriorities.first()
                userPreferences.saveHistoricalBaseline(
                    startDate = startDate,
                    dailyAvg = safeDailyAvg,
                    packPrice = safePackPrice,
                    packSize = safePackSize,
                    triggerPriorities = existingPriorities
                )
            }
        }
    }

    fun saveHistoricalBaseline(
        startDate: Long,
        dailyAvg: Int,
        packPrice: Float,
        packSize: Int,
        triggerPriorities: List<String>
    ) {
        val now = System.currentTimeMillis()
        if (startDate <= 0L || startDate > now || dailyAvg <= 0) return

        val safeDailyAvg = dailyAvg.coerceIn(1, MAX_DAILY_AVG)
        val safePackPrice = if (packPrice.isFinite() && packPrice >= 0f) {
            packPrice.coerceAtMost(MAX_PACK_PRICE)
        } else {
            0f
        }
        val safePackSize = packSize.takeIf { it in 1..MAX_PACK_SIZE } ?: UserPreferences.DEFAULT_PACK_SIZE
        val sanitizedPriorities = triggerPriorities
            .mapNotNull { it.trim().takeIf(String::isNotEmpty) }
            .distinct()

        safeLaunch(ioDispatcher) {
            baselineMutex.withLock {
                userPreferences.saveHistoricalBaseline(
                    startDate = startDate,
                    dailyAvg = safeDailyAvg,
                    packPrice = safePackPrice,
                    packSize = safePackSize,
                    triggerPriorities = sanitizedPriorities
                )
            }
        }
    }

    fun clearHistoricalBaseline() {
        safeLaunch(ioDispatcher) {
            baselineMutex.withLock {
                userPreferences.clearHistoricalBaseline()
            }
        }
    }

    fun saveSavingsGoal(title: String, amount: Float) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || !amount.isFinite() || amount <= 0f) return
        val safeAmount = amount.coerceAtMost(MAX_SAVINGS_GOAL_AMOUNT)

        safeLaunch(ioDispatcher) {
            userPreferences.saveSavingsGoal(cleanTitle, safeAmount)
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
