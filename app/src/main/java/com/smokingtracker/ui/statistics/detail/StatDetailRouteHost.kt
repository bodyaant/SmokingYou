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
import com.smokingtracker.ui.statistics.sections.DEFAULT_WHO_MILESTONES
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.util.Date

@Composable
fun StatDetailRouteHost(
    kind: StatDetailKind,
    viewModel: StatisticsViewModel,
    onEditBaseline: () -> Unit,
    onBack: () -> Unit,
) {
    val entries by viewModel.smokingEntries.collectAsStateWithLifecycle()
    val resistedEntities by viewModel.resistedEntries.collectAsStateWithLifecycle()
    val resistedTimestamps by viewModel.resistedTimestamps.collectAsStateWithLifecycle()
    val firstAppLaunchDate by viewModel.firstAppLaunchDate.collectAsStateWithLifecycle()
    val appMode by viewModel.appMode.collectAsStateWithLifecycle()
    val quitDateMillis by viewModel.quitDateMillis.collectAsStateWithLifecycle()
    val dailyLimit by viewModel.dailyLimit.collectAsStateWithLifecycle()
    val pacingTimerEnabled by viewModel.pacingTimerEnabled.collectAsStateWithLifecycle()
    val wakingSchedule by viewModel.wakingSchedule.collectAsStateWithLifecycle()
    val packPrice by viewModel.packPrice.collectAsStateWithLifecycle()
    val packSize by viewModel.packSize.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val historicalDailyAvg by viewModel.historicalDailyAvg.collectAsStateWithLifecycle()
    val savingsGoalTitle by viewModel.savingsGoalTitle.collectAsStateWithLifecycle()
    val savingsGoalAmount by viewModel.savingsGoalAmount.collectAsStateWithLifecycle()
    val vibrationEnabled by viewModel.vibrationEnabled.collectAsStateWithLifecycle()

    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val savingsData by viewModel.savingsData.collectAsStateWithLifecycle()
    val baselineAnalytics by viewModel.baselineAnalytics.collectAsStateWithLifecycle()
    val smokingIntervals by viewModel.smokingIntervals.collectAsStateWithLifecycle()
    val resistedIntervals by viewModel.resistedIntervals.collectAsStateWithLifecycle()

    val isSmokeFreeMode = appMode == AppMode.SMOKE_FREE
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
    val nonFutureResistedCount = remember(resistedEntities, nowMillis) {
        resistedEntities.count { it.timestamp in 1L..nowMillis }
    }
    val symbol = remember(currency) { currencySymbol(currency) }
    val locale = LocalLocale.current.platformLocale
    val noDataStr = stringResource(R.string.stats_no_data)
    val trackingSinceStr = remember(stats.trackingSince, locale, noDataStr) {
        stats.trackingSince?.let { LocalizedDateTimeFormatter.formatFullDate(it, locale) } ?: noDataStr
    }

    when (kind) {
        StatDetailKind.CONSUMPTION -> {
            val weekStartDay = remember(locale) { firstDayOfWeek(locale) }
            val consumptionAnalytics by produceState(
                initialValue = ConsumptionDetailAnalytics(0, 0, 0, emptyList()),
                entries,
                stats.trackingSince,
                dailyLimit,
                weekStartDay,
                appMode,
                quitDateMillis,
                nowMillis,
            ) {
                value = withContext(Dispatchers.Default) {
                    StatDetailAnalyticsCalculator.calculateConsumptionDetail(
                        entries = entries,
                        trackingSinceMillis = stats.trackingSince,
                        dailyLimit = dailyLimit,
                        nowMillis = nowMillis,
                        firstDayOfWeek = weekStartDay,
                        appMode = appMode,
                        quitDateMillis = quitDateMillis,
                    )
                }
            }
            val postQuitSlipsCount = remember(isSmokeFreeMode, quitDateMillis, entries, stats.totalCount, nowMillis) {
                if (!isSmokeFreeMode) {
                    stats.totalCount
                } else {
                    val validQuit = quitDateMillis.takeIf { it in 1L..nowMillis }
                    if (validQuit != null) entries.count { it in validQuit..nowMillis } else stats.totalCount
                }
            }
            ConsumptionDetailScreen(
                stats = stats,
                analytics = consumptionAnalytics,
                dailyLimit = if (isSmokeFreeMode) 0 else dailyLimit,
                trackingSince = trackingSinceStr,
                isSmokeFreeMode = isSmokeFreeMode,
                avoidedCigarettes = savingsData.totalAvoidedCigarettes,
                resistedCount = nonFutureResistedCount,
                smokeFreeDays = savingsData.currentStreakDays,
                postQuitSlipsCount = postQuitSlipsCount,
                onBack = onBack,
            )
        }

        StatDetailKind.BASELINE -> {
            BaselineDetailScreen(
                baselineAnalytics = baselineAnalytics,
                currencySymbol = symbol,
                onEditBaseline = onEditBaseline,
                onBack = onBack,
            )
        }

        StatDetailKind.STREAK -> {
            val streakAnalytics by produceState(
                initialValue = StreakDetailAnalytics(emptyList(), 0, 0, emptyList()),
                entries,
                stats.trackingSince,
                appMode,
                quitDateMillis,
                nowMillis,
            ) {
                value = withContext(Dispatchers.Default) {
                    StatDetailAnalyticsCalculator.calculateStreakDetail(
                        entries = entries,
                        trackingSinceMillis = stats.trackingSince,
                        appMode = appMode,
                        quitDateMillis = quitDateMillis,
                        nowMillis = nowMillis,
                    )
                }
            }
            StreakDetailScreen(
                currentStreakDays = savingsData.currentStreakDays,
                longestStreakDays = stats.longestStreakDays,
                analytics = streakAnalytics,
                onBack = onBack,
            )
        }

        StatDetailKind.WHO_RECOVERY -> {
            val lastCigaretteTime = remember(appMode, quitDateMillis, entries, firstAppLaunchDate, nowMillis) {
                val validLastSmoked = entries.filter { it in 1L..nowMillis }.maxOrNull()
                SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                    appMode = appMode,
                    quitDateMillis = quitDateMillis,
                    lastSmokedTimestamp = validLastSmoked,
                    firstAppLaunchMillis = if (appMode == AppMode.SMOKE_FREE) firstAppLaunchDate else null,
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

        StatDetailKind.MONEY_SAVED -> {
            val trackingDays = if (isSmokeFreeMode) {
                savingsData.currentStreakDays.coerceAtLeast(1)
            } else {
                stats.totalTrackingDays
            }
            val effectiveDailyAvg = remember(isSmokeFreeMode, quitDateMillis, entries, baselineAnalytics, stats.avgPerDay, nowMillis) {
                if (isSmokeFreeMode) {
                    val validQuit = quitDateMillis.takeIf { it in 1L..nowMillis }
                    if (validQuit != null) {
                        val fullDays = ((nowMillis - validQuit) / SmokeFreeAnchorResolver.DAY_MILLIS).coerceAtLeast(1L)
                        entries.count { it in validQuit..nowMillis }.toFloat() / fullDays.toFloat()
                    } else {
                        0f
                    }
                } else {
                    baselineAnalytics?.currentAvg7Days ?: stats.avgPerDay
                }
            }
            val projections = remember(
                savingsData,
                packPrice,
                packSize,
                effectiveDailyAvg,
                dailyLimit,
                baselineAnalytics?.baselineDailyAvg,
                historicalDailyAvg,
                trackingDays,
                savingsGoalAmount,
                appMode,
            ) {
                StatDetailAnalyticsCalculator.calculateProjections(
                    moneySaved = savingsData.totalMoneySaved,
                    lifeMinutesSaved = savingsData.totalLifeMinutes,
                    packPrice = packPrice,
                    packSize = packSize,
                    dailyAvg = effectiveDailyAvg,
                    dailyLimit = dailyLimit,
                    baselineDailyAvg = baselineAnalytics?.baselineDailyAvg ?: historicalDailyAvg,
                    trackingDays = trackingDays,
                    savingsGoalAmount = savingsGoalAmount,
                    appMode = appMode,
                )
            }
            MoneySavedDetailScreen(
                savingsData = savingsData,
                projections = projections,
                currencySymbol = symbol,
                savingsGoalTitle = savingsGoalTitle,
                savingsGoalAmount = savingsGoalAmount,
                isSmokeFreeMode = isSmokeFreeMode,
                vibrationEnabled = vibrationEnabled,
                onSaveSavingsGoal = viewModel::saveSavingsGoal,
                onSupportEngaged = viewModel::optOutSupportPrompt,
                onBack = onBack,
            )
        }

        StatDetailKind.LIFE_RECLAIMED -> {
            val trackingDays = if (isSmokeFreeMode) {
                savingsData.currentStreakDays.coerceAtLeast(1)
            } else {
                stats.totalTrackingDays
            }
            val effectiveDailyAvg = remember(isSmokeFreeMode, quitDateMillis, entries, baselineAnalytics, stats.avgPerDay, nowMillis) {
                if (isSmokeFreeMode) {
                    val validQuit = quitDateMillis.takeIf { it in 1L..nowMillis }
                    if (validQuit != null) {
                        val fullDays = ((nowMillis - validQuit) / SmokeFreeAnchorResolver.DAY_MILLIS).coerceAtLeast(1L)
                        entries.count { it in validQuit..nowMillis }.toFloat() / fullDays.toFloat()
                    } else {
                        0f
                    }
                } else {
                    baselineAnalytics?.currentAvg7Days ?: stats.avgPerDay
                }
            }
            val projections = remember(
                savingsData,
                packPrice,
                packSize,
                effectiveDailyAvg,
                dailyLimit,
                baselineAnalytics?.baselineDailyAvg,
                historicalDailyAvg,
                trackingDays,
                appMode,
            ) {
                StatDetailAnalyticsCalculator.calculateProjections(
                    moneySaved = savingsData.totalMoneySaved,
                    lifeMinutesSaved = savingsData.totalLifeMinutes,
                    packPrice = packPrice,
                    packSize = packSize,
                    dailyAvg = effectiveDailyAvg,
                    dailyLimit = dailyLimit,
                    baselineDailyAvg = baselineAnalytics?.baselineDailyAvg ?: historicalDailyAvg,
                    trackingDays = trackingDays,
                    savingsGoalAmount = 0f,
                    appMode = appMode,
                )
            }
            LifeReclaimedDetailScreen(
                savingsData = savingsData,
                projections = projections,
                isSmokeFreeMode = isSmokeFreeMode,
                onBack = onBack,
            )
        }

        StatDetailKind.AVERAGE_INTERVAL -> {
            val activeEntries = if (isSmokeFreeMode) resistedTimestamps else entries
            val activeIntervalData = if (isSmokeFreeMode) resistedIntervals else smokingIntervals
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
                entries,
                dailyLimit,
                pacingTimerEnabled,
                wakingSchedule,
                isSmokeFreeMode,
                nowMillis,
            ) {
                value = if (!isSmokeFreeMode && pacingTimerEnabled && dailyLimit > 0) {
                    withContext(Dispatchers.Default) {
                        PacingCalculator.calculateAdherenceSummary(
                            entries = entries,
                            dailyLimit = dailyLimit,
                            schedule = wakingSchedule,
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

        StatDetailKind.RESISTED_CRAVINGS -> {
            val resistedAnalytics by produceState(
                initialValue = ResistedDetailAnalytics(0, 0, 0, 0, emptyList(), emptyList()),
                resistedEntities,
                nowMillis,
            ) {
                value = withContext(Dispatchers.Default) {
                    StatDetailAnalyticsCalculator.calculateResistedDetail(
                        resistedEntities = resistedEntities,
                        nowMillis = nowMillis,
                    )
                }
            }
            ResistedCravingsDetailScreen(
                resistedCount = nonFutureResistedCount,
                resistedMoneySaved = savingsData.resistedMoneySaved,
                resistedLifeMinutes = savingsData.resistedLifeMinutes,
                currencySymbol = symbol,
                analytics = resistedAnalytics,
                isSmokeFreeMode = isSmokeFreeMode,
                onBack = onBack,
            )
        }
    }
}
