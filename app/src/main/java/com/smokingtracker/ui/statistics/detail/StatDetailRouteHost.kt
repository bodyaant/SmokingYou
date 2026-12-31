package com.smokingtracker.ui.statistics.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.R
import com.smokingtracker.StatisticsViewModel
import com.smokingtracker.data.AppMode
import com.smokingtracker.domain.statistics.ConsumptionDetailAnalytics
import com.smokingtracker.domain.statistics.IntervalDetailAnalytics
import com.smokingtracker.domain.statistics.PacingAdherenceSummary
import com.smokingtracker.domain.statistics.PacingCalculator
import com.smokingtracker.domain.statistics.ResistedDetailAnalytics
import com.smokingtracker.domain.statistics.SmokeFreeAnchorResolver
import com.smokingtracker.domain.statistics.StatDetailAnalyticsCalculator
import com.smokingtracker.domain.statistics.StreakDetailAnalytics
import com.smokingtracker.firstDayOfWeek
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.ui.navigation.StatDetailKind
import com.smokingtracker.ui.statistics.models.StatisticsUiState
import com.smokingtracker.ui.statistics.sections.DEFAULT_WHO_MILESTONES
import com.smokingtracker.util.LocalizedDateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun StatDetailRouteHost(
    kind: StatDetailKind,
    viewModel: StatisticsViewModel,
    onEditBaseline: () -> Unit,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isInspectionMode = LocalInspectionMode.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    if (!isInspectionMode) {
        LifecycleResumeEffect(Unit) {
            val freshNow = System.currentTimeMillis()
            nowMillis = freshNow
            viewModel.refreshTimeMetrics(freshNow)
            onPauseOrDispose {}
        }
        LaunchedEffect(Unit) {
            while (true) {
                delay(60_000L)
                val freshNow = System.currentTimeMillis()
                nowMillis = freshNow
                viewModel.refreshTimeMetrics(freshNow)
            }
        }
    }

    val nonFutureResistedCount = remember(uiState.resistedEntities, nowMillis) {
        uiState.resistedEntities.count { it.timestamp in 1L..nowMillis }
    }
    val symbol = remember(uiState.currency) { currencySymbol(uiState.currency) }

    when (kind) {
        StatDetailKind.CONSUMPTION -> ConsumptionDetailRoute(
            uiState = uiState,
            nowMillis = nowMillis,
            nonFutureResistedCount = nonFutureResistedCount,
            onBack = onBack,
        )
        StatDetailKind.BASELINE -> BaselineDetailScreen(
            baselineAnalytics = uiState.baselineAnalytics,
            currencySymbol = symbol,
            onEditBaseline = onEditBaseline,
            onBack = onBack,
        )
        StatDetailKind.STREAK -> StreakDetailRoute(
            uiState = uiState,
            nowMillis = nowMillis,
            onBack = onBack,
        )
        StatDetailKind.WHO_RECOVERY -> WhoRecoveryDetailRoute(
            uiState = uiState,
            nowMillis = nowMillis,
            onBack = onBack,
        )
        StatDetailKind.MONEY_SAVED -> MoneySavedDetailRoute(
            uiState = uiState,
            currencySymbol = symbol,
            nowMillis = nowMillis,
            onSaveSavingsGoal = viewModel::saveSavingsGoal,
            onSupportEngaged = viewModel::optOutSupportPrompt,
            onBack = onBack,
        )
        StatDetailKind.LIFE_RECLAIMED -> LifeReclaimedDetailRoute(
            uiState = uiState,
            nowMillis = nowMillis,
            onBack = onBack,
        )
        StatDetailKind.AVERAGE_INTERVAL -> AverageIntervalDetailRoute(
            uiState = uiState,
            nowMillis = nowMillis,
            onBack = onBack,
        )
        StatDetailKind.RESISTED_CRAVINGS -> ResistedCravingsDetailRoute(
            uiState = uiState,
            currencySymbol = symbol,
            nonFutureResistedCount = nonFutureResistedCount,
            nowMillis = nowMillis,
            onBack = onBack,
        )
    }
}

@Composable
private fun ConsumptionDetailRoute(
    uiState: StatisticsUiState,
    nowMillis: Long,
    nonFutureResistedCount: Int,
    onBack: () -> Unit,
) {
    val isSmokeFreeMode = uiState.appMode == AppMode.SMOKE_FREE
    val locale = LocalLocale.current.platformLocale
    val weekStartDay = remember(locale) { firstDayOfWeek(locale) }
    val noDataStr = stringResource(R.string.stats_no_data)
    val trackingSinceStr = remember(uiState.stats.trackingSince, locale, noDataStr) {
        uiState.stats.trackingSince?.let { LocalizedDateTimeFormatter.formatFullDate(it, locale) } ?: noDataStr
    }
    val consumptionAnalytics by produceState(
        initialValue = ConsumptionDetailAnalytics(0, 0, 0, emptyList()),
        uiState.smokingEntries,
        uiState.stats.trackingSince,
        uiState.dailyLimit,
        weekStartDay,
        uiState.appMode,
        uiState.quitDateMillis,
        nowMillis,
    ) {
        value = withContext(Dispatchers.Default) {
            StatDetailAnalyticsCalculator.calculateConsumptionDetail(
                entries = uiState.smokingEntries,
                trackingSinceMillis = uiState.stats.trackingSince,
                dailyLimit = uiState.dailyLimit,
                nowMillis = nowMillis,
                firstDayOfWeek = weekStartDay,
                appMode = uiState.appMode,
                quitDateMillis = uiState.quitDateMillis,
            )
        }
    }
    val postQuitSlipsCount = remember(isSmokeFreeMode, uiState.quitDateMillis, uiState.smokingEntries, uiState.stats.totalCount, nowMillis) {
        if (!isSmokeFreeMode) {
            uiState.stats.totalCount
        } else {
            val validQuit = uiState.quitDateMillis.takeIf { it in 1L..nowMillis }
            if (validQuit != null) uiState.smokingEntries.count { it in validQuit..nowMillis } else uiState.stats.totalCount
        }
    }
    ConsumptionDetailScreen(
        stats = uiState.stats,
        analytics = consumptionAnalytics,
        dailyLimit = if (isSmokeFreeMode) 0 else uiState.dailyLimit,
        trackingSince = trackingSinceStr,
        isSmokeFreeMode = isSmokeFreeMode,
        avoidedCigarettes = uiState.savingsData.totalAvoidedCigarettes,
        resistedCount = nonFutureResistedCount,
        smokeFreeDays = uiState.savingsData.currentStreakDays,
        postQuitSlipsCount = postQuitSlipsCount,
        onBack = onBack,
    )
}

@Composable
private fun StreakDetailRoute(
    uiState: StatisticsUiState,
    nowMillis: Long,
    onBack: () -> Unit,
) {
    val streakAnalytics by produceState(
        initialValue = StreakDetailAnalytics(emptyList(), 0, 0, emptyList()),
        uiState.smokingEntries,
        uiState.stats.trackingSince,
        uiState.appMode,
        uiState.quitDateMillis,
        nowMillis,
    ) {
        value = withContext(Dispatchers.Default) {
            StatDetailAnalyticsCalculator.calculateStreakDetail(
                entries = uiState.smokingEntries,
                trackingSinceMillis = uiState.stats.trackingSince,
                appMode = uiState.appMode,
                quitDateMillis = uiState.quitDateMillis,
                nowMillis = nowMillis,
            )
        }
    }
    StreakDetailScreen(
        currentStreakDays = uiState.savingsData.currentStreakDays,
        longestStreakDays = uiState.stats.longestStreakDays,
        analytics = streakAnalytics,
        onBack = onBack,
    )
}

@Composable
private fun WhoRecoveryDetailRoute(
    uiState: StatisticsUiState,
    nowMillis: Long,
    onBack: () -> Unit,
) {
    val lastCigaretteTime = remember(uiState.appMode, uiState.quitDateMillis, uiState.smokingEntries, uiState.firstAppLaunchDate, nowMillis) {
        val validLastSmoked = uiState.smokingEntries.filter { it in 1L..nowMillis }.maxOrNull()
        SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
            appMode = uiState.appMode,
            quitDateMillis = uiState.quitDateMillis,
            lastSmokedTimestamp = validLastSmoked,
            firstAppLaunchMillis = if (uiState.appMode == AppMode.SMOKE_FREE) uiState.firstAppLaunchDate else null,
            nowMillis = nowMillis,
        ) ?: 0L
    }
    val elapsedMinutes = if (lastCigaretteTime > 0L) {
        ((nowMillis - lastCigaretteTime).coerceAtLeast(0L) / 60_000L).toFloat()
    } else {
        0f
    }
    WhoRecoveryDetailScreen(
        milestones = DEFAULT_WHO_MILESTONES,
        timeElapsedMinutes = elapsedMinutes,
        hasAnchor = lastCigaretteTime > 0L,
        onBack = onBack,
    )
}

@Composable
private fun MoneySavedDetailRoute(
    uiState: StatisticsUiState,
    currencySymbol: String,
    nowMillis: Long,
    onSaveSavingsGoal: (String, Float) -> Unit,
    onSupportEngaged: () -> Unit,
    onBack: () -> Unit,
) {
    val isSmokeFreeMode = uiState.appMode == AppMode.SMOKE_FREE
    val trackingDays = if (isSmokeFreeMode) uiState.savingsData.currentStreakDays.coerceAtLeast(1) else uiState.stats.totalTrackingDays
    val effectiveDailyAvg = remember(
        uiState.appMode,
        uiState.quitDateMillis,
        uiState.smokingEntries,
        uiState.baselineAnalytics,
        uiState.stats.avgPerDay,
        nowMillis,
    ) {
        StatDetailAnalyticsCalculator.resolveEffectiveDailyAvgForProjections(
            appMode = uiState.appMode,
            quitDateMillis = uiState.quitDateMillis,
            entries = uiState.smokingEntries,
            baselineCurrentAvg7Days = uiState.baselineAnalytics?.currentAvg7Days,
            overallAvgPerDay = uiState.stats.avgPerDay,
            nowMillis = nowMillis,
        )
    }
    val projections = remember(
        uiState.savingsData,
        uiState.packPrice,
        uiState.packSize,
        effectiveDailyAvg,
        uiState.dailyLimit,
        uiState.baselineAnalytics?.baselineDailyAvg,
        uiState.historicalDailyAvg,
        trackingDays,
        uiState.savingsGoalAmount,
        uiState.appMode,
    ) {
        StatDetailAnalyticsCalculator.calculateProjections(
            moneySaved = uiState.savingsData.totalMoneySaved,
            lifeMinutesSaved = uiState.savingsData.totalLifeMinutes,
            packPrice = uiState.packPrice,
            packSize = uiState.packSize,
            dailyAvg = effectiveDailyAvg,
            dailyLimit = uiState.dailyLimit,
            baselineDailyAvg = uiState.baselineAnalytics?.baselineDailyAvg ?: uiState.historicalDailyAvg,
            trackingDays = trackingDays,
            savingsGoalAmount = uiState.savingsGoalAmount,
            appMode = uiState.appMode,
        )
    }
    MoneySavedDetailScreen(
        savingsData = uiState.savingsData,
        projections = projections,
        currencySymbol = currencySymbol,
        savingsGoalTitle = uiState.savingsGoalTitle,
        savingsGoalAmount = uiState.savingsGoalAmount,
        isSmokeFreeMode = isSmokeFreeMode,
        vibrationEnabled = uiState.vibrationEnabled,
        onSaveSavingsGoal = onSaveSavingsGoal,
        onSupportEngaged = onSupportEngaged,
        onBack = onBack,
    )
}

@Composable
private fun LifeReclaimedDetailRoute(
    uiState: StatisticsUiState,
    nowMillis: Long,
    onBack: () -> Unit,
) {
    val isSmokeFreeMode = uiState.appMode == AppMode.SMOKE_FREE
    val trackingDays = if (isSmokeFreeMode) uiState.savingsData.currentStreakDays.coerceAtLeast(1) else uiState.stats.totalTrackingDays
    val effectiveDailyAvg = remember(
        uiState.appMode,
        uiState.quitDateMillis,
        uiState.smokingEntries,
        uiState.baselineAnalytics,
        uiState.stats.avgPerDay,
        nowMillis,
    ) {
        StatDetailAnalyticsCalculator.resolveEffectiveDailyAvgForProjections(
            appMode = uiState.appMode,
            quitDateMillis = uiState.quitDateMillis,
            entries = uiState.smokingEntries,
            baselineCurrentAvg7Days = uiState.baselineAnalytics?.currentAvg7Days,
            overallAvgPerDay = uiState.stats.avgPerDay,
            nowMillis = nowMillis,
        )
    }
    val projections = remember(
        uiState.savingsData,
        uiState.packPrice,
        uiState.packSize,
        effectiveDailyAvg,
        uiState.dailyLimit,
        uiState.baselineAnalytics?.baselineDailyAvg,
        uiState.historicalDailyAvg,
        trackingDays,
        uiState.appMode,
    ) {
        StatDetailAnalyticsCalculator.calculateProjections(
            moneySaved = uiState.savingsData.totalMoneySaved,
            lifeMinutesSaved = uiState.savingsData.totalLifeMinutes,
            packPrice = uiState.packPrice,
            packSize = uiState.packSize,
            dailyAvg = effectiveDailyAvg,
            dailyLimit = uiState.dailyLimit,
            baselineDailyAvg = uiState.baselineAnalytics?.baselineDailyAvg ?: uiState.historicalDailyAvg,
            trackingDays = trackingDays,
            savingsGoalAmount = 0f,
            appMode = uiState.appMode,
        )
    }
    LifeReclaimedDetailScreen(
        savingsData = uiState.savingsData,
        projections = projections,
        isSmokeFreeMode = isSmokeFreeMode,
        onBack = onBack,
    )
}

@Composable
private fun AverageIntervalDetailRoute(
    uiState: StatisticsUiState,
    nowMillis: Long,
    onBack: () -> Unit,
) {
    val isSmokeFreeMode = uiState.appMode == AppMode.SMOKE_FREE
    val activeEntries = if (isSmokeFreeMode) uiState.resistedTimestamps else uiState.smokingEntries
    val activeIntervalData = if (isSmokeFreeMode) uiState.resistedIntervals else uiState.smokingIntervals
    val intervalAnalytics by produceState(
        initialValue = IntervalDetailAnalytics(emptyList(), emptyList()),
        activeEntries,
        isSmokeFreeMode,
        nowMillis,
    ) {
        value = withContext(Dispatchers.Default) {
            StatDetailAnalyticsCalculator.calculateIntervalDetail(
                entries = activeEntries,
                nowMillis = nowMillis,
                applySleepFilter = !isSmokeFreeMode,
            )
        }
    }
    val pacingAdherence by produceState<PacingAdherenceSummary?>(
        initialValue = null,
        uiState.smokingEntries,
        uiState.dailyLimit,
        uiState.pacingTimerEnabled,
        uiState.wakingSchedule,
        isSmokeFreeMode,
        nowMillis,
    ) {
        value = if (!isSmokeFreeMode && uiState.pacingTimerEnabled && uiState.dailyLimit > 0) {
            withContext(Dispatchers.Default) {
                PacingCalculator.calculateAdherenceSummary(
                    entries = uiState.smokingEntries,
                    dailyLimit = uiState.dailyLimit,
                    schedule = uiState.wakingSchedule,
                    nowMillis = nowMillis,
                )
            }
        } else {
            null
        }
    }
    AverageIntervalDetailScreen(
        intervalData = activeIntervalData,
        analytics = intervalAnalytics,
        isSmokeFreeMode = isSmokeFreeMode,
        pacingAdherence = pacingAdherence,
        onBack = onBack,
    )
}

@Composable
private fun ResistedCravingsDetailRoute(
    uiState: StatisticsUiState,
    currencySymbol: String,
    nonFutureResistedCount: Int,
    nowMillis: Long,
    onBack: () -> Unit,
) {
    val resistedAnalytics by produceState(
        initialValue = ResistedDetailAnalytics(0, 0, 0, 0, emptyList(), emptyList()),
        uiState.resistedEntities,
        nowMillis,
    ) {
        value = withContext(Dispatchers.Default) {
            StatDetailAnalyticsCalculator.calculateResistedDetail(
                resistedEntities = uiState.resistedEntities,
                nowMillis = nowMillis,
            )
        }
    }
    ResistedCravingsDetailScreen(
        resistedCount = nonFutureResistedCount,
        resistedMoneySaved = uiState.savingsData.resistedMoneySaved,
        resistedLifeMinutes = uiState.savingsData.resistedLifeMinutes,
        currencySymbol = currencySymbol,
        analytics = resistedAnalytics,
        isSmokeFreeMode = uiState.appMode == AppMode.SMOKE_FREE,
        onBack = onBack,
    )
}
