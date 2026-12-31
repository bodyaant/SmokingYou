package com.smokingtracker

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.SupportPromptPreferencesState
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.ui.statistics.models.GraphScrollRequest
import com.smokingtracker.ui.statistics.models.StatisticsUiState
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
import java.util.concurrent.atomic.AtomicLong

class StatisticsViewModel(
    private val repository: SmokingRepository,
    private val userPreferences: UserPreferences,
    private val themePreferences: ThemePreferences,
    private val appMetaPreferences: AppMetaPreferences,
    private val achievementsCoordinator: AchievementsCoordinator,
    val statisticsManager: StatisticsManager = StatisticsManager(),
    private val widgetUpdateManager: WidgetUpdateManager? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val analyticsVisitMutex = Mutex()
    private val lastAnalyticsVisitTimestampNs = AtomicLong(0L)

    private val _graphScrollRequest = MutableStateFlow<GraphScrollRequest?>(null)
    val graphScrollRequest: StateFlow<GraphScrollRequest?> = _graphScrollRequest.asStateFlow()

    private val timeRefreshMillis = MutableStateFlow(System.currentTimeMillis())

    fun refreshTimeMetrics(nowMillis: Long = System.currentTimeMillis()) {
        timeRefreshMillis.value = nowMillis
    }

    fun setGraphScrollTarget(target: String?, dateMillis: Long? = null) {
        val clean = target?.trim()?.takeIf { it.isNotEmpty() }
        _graphScrollRequest.value = clean?.let {
            GraphScrollRequest(
                target = it,
                targetDateMillis = dateMillis?.takeIf { millis -> millis > 0L },
            )
        }
    }

    fun clearGraphScrollTarget() {
        _graphScrollRequest.value = null
    }

    private val resistedTimestampsFlow: Flow<List<Long>> = repository.resistedEntries
        .map { list -> list.map { it.timestamp } }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)

    private val firstAppLaunchDateFlow: Flow<Long?> = appMetaPreferences.appLaunchDates
        .map { it.minOrNull() }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)

    private val activeLaunchDaysCountFlow: Flow<Int> = appMetaPreferences.appLaunchDates
        .map { it.size }
        .distinctUntilChanged()

    private val entriesSlice: Flow<EntriesSlice> = combine(
        repository.nonResistedTimestamps,
        repository.nonResistedEntries,
        repository.resistedEntries,
        resistedTimestampsFlow,
    ) { smokedTimestamps, nonResistedEntities, resistedEntities, resistedTimestamps ->
        EntriesSlice(
            smokingEntries = smokedTimestamps,
            nonResistedEntities = nonResistedEntities,
            resistedEntities = resistedEntities,
            resistedTimestamps = resistedTimestamps,
        )
    }

    private val prefsModeSlice: Flow<PrefsModeSlice> = combine(
        userPreferences.appMode,
        userPreferences.quitDateMillis,
        userPreferences.dailyLimit,
        userPreferences.showLimitOnGraph,
        themePreferences.vibrationEnabled,
    ) { appMode, quitDateMillis, dailyLimit, showLimitOnGraph, vibrationEnabled ->
        PrefsModeSlice(appMode, quitDateMillis, dailyLimit, showLimitOnGraph, vibrationEnabled)
    }

    private val prefsSavingsSlice: Flow<PrefsSavingsSlice> = combine(
        userPreferences.packPrice,
        userPreferences.packSize,
        userPreferences.currency,
        userPreferences.savingsGoalTitle,
        userPreferences.savingsGoalAmount,
    ) { packPrice, packSize, currency, savingsGoalTitle, savingsGoalAmount ->
        PrefsSavingsSlice(packPrice, packSize, currency, savingsGoalTitle, savingsGoalAmount)
    }

    private val prefsBaselinePacingSlice: Flow<PrefsBaselinePacingSlice> = combine(
        userPreferences.hasHistoricalBaseline,
        userPreferences.historicalStartDate,
        userPreferences.historicalDailyAvg,
        userPreferences.pacingTimerEnabled,
        userPreferences.wakingSchedule,
    ) { hasBaseline, startDate, dailyAvg, pacingTimerEnabled, wakingSchedule ->
        PrefsBaselinePacingSlice(hasBaseline, startDate, dailyAvg, pacingTimerEnabled, wakingSchedule)
    }

    private val prefsSlice: Flow<PrefsSlice> = combine(
        prefsModeSlice,
        prefsSavingsSlice,
        prefsBaselinePacingSlice,
    ) { mode, savings, baselinePacing ->
        PrefsSlice(mode, savings, baselinePacing)
    }

    private val metaSlice: Flow<MetaSlice> = combine(
        firstAppLaunchDateFlow,
        appMetaPreferences.supportPromptState,
        activeLaunchDaysCountFlow,
    ) { firstLaunch, supportPromptState, activeLaunchDaysCount ->
        MetaSlice(firstLaunch, supportPromptState, activeLaunchDaysCount)
    }

    private val statsFlow: Flow<StatisticsData> = combine(
        repository.nonResistedTimestamps,
        firstAppLaunchDateFlow,
        userPreferences.appMode,
        userPreferences.quitDateMillis,
        timeRefreshMillis,
    ) { entries, trackingStart, mode, quitDate, nowMillis ->
        statisticsManager.calculateStats(
            entries = entries,
            trackingStartMillis = if (mode == AppMode.SMOKE_FREE) trackingStart else null,
            nowMillis = nowMillis,
            appMode = mode,
            quitDateMillis = quitDate,
        )
    }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)

    private val savingsFlow: Flow<StatisticsManager.SavingsData> = combine(
        repository.nonResistedTimestamps,
        resistedTimestampsFlow,
        combine(userPreferences.dailyLimit, userPreferences.historicalDailyAvg) { limit, histAvg -> limit to histAvg },
        combine(userPreferences.packPrice, userPreferences.packSize) { price, size -> price to size },
        combine(
            userPreferences.appMode,
            userPreferences.quitDateMillis,
            firstAppLaunchDateFlow,
            timeRefreshMillis,
        ) { mode, quitDate, launch, nowMillis ->
            ModeTimePart(mode, quitDate, launch, nowMillis)
        },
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
            resistedEntries = resistedTs,
        )
    }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)

    private val baselineFlow: Flow<StatisticsManager.SmokingBaselineAnalytics?> = combine(
        combine(
            userPreferences.hasHistoricalBaseline,
            userPreferences.historicalStartDate,
            userPreferences.historicalDailyAvg,
            userPreferences.packPrice,
            userPreferences.packSize,
        ) { hasBaseline, startDate, dailyAvg, price, size ->
            BaselinePrefsPart(hasBaseline, startDate, dailyAvg, price, size)
        },
        repository.nonResistedTimestamps,
        resistedTimestampsFlow,
        firstAppLaunchDateFlow,
        combine(
            userPreferences.appMode,
            userPreferences.quitDateMillis,
            timeRefreshMillis,
        ) { mode, quitDate, nowMillis ->
            ModeTimePart(mode, quitDate, null, nowMillis)
        },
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
                quitDateMillis = modeTime.quitDateMillis,
            )
        } else {
            null
        }
    }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)

    private val smokingIntervalsFlow: Flow<StatisticsManager.SmokingIntervalData> = combine(
        repository.nonResistedTimestamps,
        timeRefreshMillis,
    ) { entries, nowMillis ->
        statisticsManager.calculateSmokingIntervals(entries, nowMillis = nowMillis)
    }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)

    private val resistedIntervalsFlow: Flow<StatisticsManager.SmokingIntervalData> = combine(
        resistedTimestampsFlow,
        timeRefreshMillis,
    ) { entries, nowMillis ->
        statisticsManager.calculateSmokingIntervals(entries, nowMillis = nowMillis, applySleepFilter = false)
    }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)

    private val analyticsSlice: Flow<AnalyticsSlice> = combine(
        statsFlow,
        savingsFlow,
        baselineFlow,
        smokingIntervalsFlow,
        resistedIntervalsFlow,
    ) { stats, savingsData, baselineAnalytics, smokingIntervals, resistedIntervals ->
        AnalyticsSlice(stats, savingsData, baselineAnalytics, smokingIntervals, resistedIntervals)
    }

    val uiState: StateFlow<StatisticsUiState> = combine(
        entriesSlice,
        prefsSlice,
        metaSlice,
        analyticsSlice,
    ) { entries, prefs, meta, analytics ->
        StatisticsUiState(
            smokingEntries = entries.smokingEntries,
            nonResistedEntities = entries.nonResistedEntities,
            resistedEntities = entries.resistedEntities,
            resistedTimestamps = entries.resistedTimestamps,
            firstAppLaunchDate = meta.firstAppLaunchDate,
            supportPromptState = meta.supportPromptState,
            activeLaunchDaysCount = meta.activeLaunchDaysCount,
            dailyLimit = prefs.mode.dailyLimit,
            pacingTimerEnabled = prefs.baselinePacing.pacingTimerEnabled,
            wakingSchedule = prefs.baselinePacing.wakingSchedule,
            vibrationEnabled = prefs.mode.vibrationEnabled,
            packPrice = prefs.savings.packPrice,
            packSize = prefs.savings.packSize,
            currency = prefs.savings.currency,
            savingsGoalTitle = prefs.savings.savingsGoalTitle,
            savingsGoalAmount = prefs.savings.savingsGoalAmount,
            hasHistoricalBaseline = prefs.baselinePacing.hasHistoricalBaseline,
            historicalStartDate = prefs.baselinePacing.historicalStartDate,
            historicalDailyAvg = prefs.baselinePacing.historicalDailyAvg,
            showLimitOnGraph = prefs.mode.showLimitOnGraph,
            appMode = prefs.mode.appMode,
            quitDateMillis = prefs.mode.quitDateMillis,
            stats = analytics.stats,
            savingsData = analytics.savingsData,
            baselineAnalytics = analytics.baselineAnalytics,
            smokingIntervals = analytics.smokingIntervals,
            resistedIntervals = analytics.resistedIntervals,
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StatisticsUiState(),
        )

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

    fun saveSavingsGoal(title: String, amount: Float) {
        val sanitized = sanitizeSavingsGoal(title, amount) ?: return
        val (cleanTitle, safeAmount) = sanitized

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
        block: suspend () -> Unit,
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

    private data class EntriesSlice(
        val smokingEntries: List<Long>,
        val nonResistedEntities: List<SmokingEntryEntity>,
        val resistedEntities: List<SmokingEntryEntity>,
        val resistedTimestamps: List<Long>,
    )

    private data class PrefsModeSlice(
        val appMode: AppMode,
        val quitDateMillis: Long,
        val dailyLimit: Int,
        val showLimitOnGraph: Boolean,
        val vibrationEnabled: Boolean,
    )

    private data class PrefsSavingsSlice(
        val packPrice: Float,
        val packSize: Int,
        val currency: String,
        val savingsGoalTitle: String,
        val savingsGoalAmount: Float,
    )

    private data class PrefsBaselinePacingSlice(
        val hasHistoricalBaseline: Boolean,
        val historicalStartDate: Long,
        val historicalDailyAvg: Int,
        val pacingTimerEnabled: Boolean,
        val wakingSchedule: WakingSchedule,
    )

    private data class PrefsSlice(
        val mode: PrefsModeSlice,
        val savings: PrefsSavingsSlice,
        val baselinePacing: PrefsBaselinePacingSlice,
    )

    private data class MetaSlice(
        val firstAppLaunchDate: Long?,
        val supportPromptState: SupportPromptPreferencesState,
        val activeLaunchDaysCount: Int,
    )

    private data class AnalyticsSlice(
        val stats: StatisticsData,
        val savingsData: StatisticsManager.SavingsData,
        val baselineAnalytics: StatisticsManager.SmokingBaselineAnalytics?,
        val smokingIntervals: StatisticsManager.SmokingIntervalData,
        val resistedIntervals: StatisticsManager.SmokingIntervalData,
    )

    private data class ModeTimePart(
        val appMode: AppMode,
        val quitDateMillis: Long,
        val firstLaunch: Long?,
        val nowMillis: Long,
    )

    private data class BaselinePrefsPart(
        val hasBaseline: Boolean,
        val startDate: Long,
        val dailyAvg: Int,
        val packPrice: Float,
        val packSize: Int,
    )

    companion object {
        private const val TAG = "StatisticsViewModel"
        private const val ANALYTICS_VISIT_COOLDOWN_NS = 3_000_000_000L // 3s cooldown across rotations/recompositions
        internal const val MAX_SAVINGS_GOAL_AMOUNT = 100_000_000f

        internal fun sanitizeSavingsGoal(title: String, amount: Float): Pair<String, Float>? {
            val cleanTitle = title.trim()
            if (cleanTitle.isEmpty() && (!amount.isFinite() || amount <= 0f)) {
                return "" to 0f
            }
            if (cleanTitle.isEmpty() || !amount.isFinite() || amount <= 0f) {
                return null
            }
            return cleanTitle to amount.coerceAtMost(MAX_SAVINGS_GOAL_AMOUNT)
        }
    }
}
