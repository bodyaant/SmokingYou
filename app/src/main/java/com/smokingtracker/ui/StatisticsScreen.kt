package com.smokingtracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.smokingtracker.R
import com.smokingtracker.StatisticsData
import com.smokingtracker.StatisticsManager
import com.smokingtracker.data.AppMode
import com.smokingtracker.domain.statistics.PackYearsRiskLevel
import com.smokingtracker.domain.statistics.SavingsCalculator
import com.smokingtracker.domain.statistics.SavingsData
import com.smokingtracker.domain.statistics.SmokeFreeAnchorResolver
import com.smokingtracker.domain.statistics.SmokingBaselineAnalytics
import com.smokingtracker.domain.statistics.SmokingIntervalData
import com.smokingtracker.ui.components.StatisticsSupportBanner
import com.smokingtracker.ui.components.statistics.cards.BaselineSummaryCard
import com.smokingtracker.ui.components.statistics.cards.StatisticsOverviewCard
import com.smokingtracker.ui.navigation.LocalBottomBarClearance
import com.smokingtracker.ui.navigation.StatDetailKind
import com.smokingtracker.ui.statistics.sections.BaselineBannerCard
import com.smokingtracker.ui.statistics.sections.DEFAULT_WHO_MILESTONES
import com.smokingtracker.ui.statistics.sections.HealthAndStreakSection
import com.smokingtracker.ui.statistics.sections.IntervalsAndResistedSection
import com.smokingtracker.ui.statistics.sections.SavingsAndLifeSection
import com.smokingtracker.ui.statistics.sections.SavingsSetupWarningCard
import com.smokingtracker.ui.statistics.sections.getCurrencySymbol
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.CurrencyFormatter
import com.smokingtracker.util.LocalizedDateTimeFormatter
import org.koin.compose.koinInject
import java.util.Date

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatisticsList(
    modifier: Modifier = Modifier,
    stats: StatisticsData,
    entries: List<Long>,
    resistedCount: Int = 0,
    resistedTimestamps: List<Long> = emptyList(),
    trackingStartMillis: Long? = null,
    dailyLimit: Int,
    packPrice: Float,
    packSize: Int,
    currency: String,
    baselineAnalytics: StatisticsManager.SmokingBaselineAnalytics? = null,
    hasHistoricalBaseline: Boolean = false,
    historicalDailyAvg: Int = 0,
    appMode: AppMode = AppMode.TRACKING,
    quitDateMillis: Long = 0L,
    savingsGoalTitle: String = "",
    savingsGoalAmount: Float = 0f,
    savingsData: StatisticsManager.SavingsData? = null,
    intervalData: StatisticsManager.SmokingIntervalData? = null,
    onOpenBaselineSettings: () -> Unit = {},
    onOpenStatDetail: (StatDetailKind) -> Unit = {},
    onNavigateToSettings: (() -> Unit)? = null,
    showSupportBanner: Boolean = false,
    onOpenSupport: () -> Unit = {},
    onDismissSupportBanner: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(
        top = Spacing.md,
        bottom = LocalBottomBarClearance.current + Spacing.lg,
    ),
    statisticsManager: StatisticsManager = koinInject(),
) {
    val isSmokeFreeMode = appMode == AppMode.SMOKE_FREE
    val isInspectionMode = LocalInspectionMode.current
    val locale = LocalLocale.current.platformLocale
    val noDataStr = stringResource(R.string.stats_no_data)

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    if (!isInspectionMode) {
        LifecycleResumeEffect(Unit) {
            nowMillis = System.currentTimeMillis()
            onPauseOrDispose {}
        }
        LaunchedEffect(Unit) {
            while (true) {
                kotlinx.coroutines.delay(60_000L)
                nowMillis = System.currentTimeMillis()
            }
        }
    }

    val trackingSinceStr = remember(stats.trackingSince, locale, noDataStr) {
        stats.trackingSince?.let { LocalizedDateTimeFormatter.formatFullDate(it, locale) } ?: noDataStr
    }

    val lastCigaretteTime = remember(appMode, quitDateMillis, entries, trackingStartMillis, nowMillis) {
        val validLastSmoked = entries.filter { it in 1L..nowMillis }.maxOrNull()
        SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            lastSmokedTimestamp = validLastSmoked,
            firstAppLaunchMillis = if (appMode == AppMode.SMOKE_FREE) trackingStartMillis else null,
            nowMillis = nowMillis,
        ) ?: 0L
    }
    val timeElapsedMs = if (lastCigaretteTime > 0L) (nowMillis - lastCigaretteTime).coerceAtLeast(0L) else 0L
    val timeElapsedMinutes = (timeElapsedMs / (1000 * 60)).toFloat()

    val computedSavings by produceState(
        initialValue = savingsData ?: StatisticsManager.SavingsData(resistedCount = resistedCount),
        entries,
        resistedCount,
        resistedTimestamps,
        dailyLimit,
        packPrice,
        packSize,
        trackingStartMillis,
        appMode,
        historicalDailyAvg,
        quitDateMillis,
        savingsData,
        statisticsManager,
    ) {
        value = savingsData ?: statisticsManager.calculateSavingsAsync(
            entries = entries,
            resistedCount = resistedCount,
            dailyLimit = dailyLimit,
            packPrice = packPrice,
            packSize = packSize,
            trackingStartMillis = trackingStartMillis,
            appMode = appMode,
            historicalDailyAvg = historicalDailyAvg,
            quitDateMillis = quitDateMillis,
            resistedEntries = resistedTimestamps,
        )
    }

    val currencySymbol = remember(currency) { getCurrencySymbol(currency) }
    val whoMilestones = DEFAULT_WHO_MILESTONES

    val completedMilestonesCount = remember(timeElapsedMinutes, lastCigaretteTime) {
        if (lastCigaretteTime == 0L) 0
        else whoMilestones.count { timeElapsedMinutes >= it.targetMinutes }
    }

        val computedIntervals by produceState(
        initialValue = intervalData ?: StatisticsManager.SmokingIntervalData.EMPTY,
        entries,
        resistedTimestamps,
        isSmokeFreeMode,
        intervalData,
        statisticsManager,
    ) {
        value = intervalData ?: statisticsManager.calculateSmokingIntervalsAsync(
            entries = if (isSmokeFreeMode) resistedTimestamps else entries,
            applySleepFilter = !isSmokeFreeMode,
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.lg),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "stats_overview") {
            StatisticsOverviewCard(
                totalCount = stats.totalCount,
                avgPerDay = stats.avgPerDay,
                trackingDays = if (isSmokeFreeMode) {
                    computedSavings.currentStreakDays
                } else {
                    stats.totalTrackingDays
                },
                trackingSince = trackingSinceStr,
                onClick = { onOpenStatDetail(StatDetailKind.CONSUMPTION) },
                isSmokeFreeMode = isSmokeFreeMode,
                avoidedCigarettes = computedSavings.totalAvoidedCigarettes,
                resistedCount = resistedCount,
            )
        }

        if (baselineAnalytics != null) {
            item(key = "stats_baseline_card") {
                BaselineSummaryCard(
                    baselineAnalytics = baselineAnalytics,
                    onClick = { onOpenStatDetail(StatDetailKind.BASELINE) },
                )
            }
        } else if (!hasHistoricalBaseline) {
            item(key = "stats_baseline_banner") {
                BaselineBannerCard(onOpenBaselineSettings = onOpenBaselineSettings)
            }
        }

        val effectiveNorm = SavingsCalculator.resolveEffectiveDailyNorm(dailyLimit, historicalDailyAvg)
        val showSavingsWarning = effectiveNorm <= 0 || packPrice <= 0f
        if (showSavingsWarning) {
            item(key = "stats_savings_warning") {
                SavingsSetupWarningCard(
                    onNavigateToSettings = onNavigateToSettings,
                    isSmokeFreeMode = isSmokeFreeMode,
                )
            }
        }

        item(key = "stats_bento_row_1") {
            HealthAndStreakSection(
                currentStreakDays = computedSavings.currentStreakDays,
                longestStreakDays = stats.longestStreakDays,
                completedMilestonesCount = completedMilestonesCount,
                totalMilestonesCount = whoMilestones.size,
                onStreakClick = { onOpenStatDetail(StatDetailKind.STREAK) },
                onWhoClick = { onOpenStatDetail(StatDetailKind.WHO_RECOVERY) },
            )
        }

        item(key = "stats_bento_row_2") {
            SavingsAndLifeSection(
                totalMoneySaved = computedSavings.totalMoneySaved,
                currencySymbol = currencySymbol,
                savingsGoalTitle = savingsGoalTitle,
                savingsGoalAmount = savingsGoalAmount,
                totalLifeMinutes = computedSavings.totalLifeMinutes,
                onMoneyClick = { onOpenStatDetail(StatDetailKind.MONEY_SAVED) },
                onLifeClick = { onOpenStatDetail(StatDetailKind.LIFE_RECLAIMED) },
            )
        }

        item(key = "stats_bento_row_3") {
            IntervalsAndResistedSection(
                intervalData = computedIntervals,
                resistedCount = resistedCount,
                onIntervalClick = { onOpenStatDetail(StatDetailKind.AVERAGE_INTERVAL) },
                onResistedClick = { onOpenStatDetail(StatDetailKind.RESISTED_CRAVINGS) },
                isSmokeFreeMode = isSmokeFreeMode,
            )
        }

        if (showSupportBanner && computedSavings.totalMoneySaved > 0f) {
            item(key = "stats_support_banner") {
                val formattedSaved = remember(computedSavings.totalMoneySaved, currencySymbol, locale) {
                    CurrencyFormatter.formatMoney(computedSavings.totalMoneySaved, currencySymbol, locale, decimals = 0)
                }
                StatisticsSupportBanner(
                    moneySavedFormatted = formattedSaved,
                    onSupportClick = onOpenSupport,
                    onDismissClick = onDismissSupportBanner,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun StatisticsListPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            StatisticsList(
                stats = StatisticsData(
                    maxPerDay = 8,
                    minPerDay = 0,
                    avgPerDay = 0.2f,
                    totalCount = 62,
                    trackingSince = 1761264000000L,
                    longestStreakDays = 45,
                    totalTrackingDays = 412,
                ),
                entries = listOf(System.currentTimeMillis() - 5L * 24 * 60 * 60 * 1000L),
                resistedCount = 34,
                dailyLimit = 10,
                packPrice = 200f,
                packSize = 20,
                currency = "RUB",
                baselineAnalytics = SmokingBaselineAnalytics(
                    baselineDailyAvg = 15,
                    smokingYears = 5.5f,
                    totalYearsInt = 5,
                    totalMonthsInt = 6,
                    packYears = 4.1f,
                    riskLevel = PackYearsRiskLevel.LOW,
                    pastCigarettes = 30112,
                    pastMoneySpent = 301120.0,
                    currentAvg7Days = 0.2f,
                    reductionPercentage = 98,
                    totalAvoidedCigarettes = 1240,
                    totalAvoidedMoney = 12400.0,
                ),
                hasHistoricalBaseline = true,
                savingsGoalTitle = "Weekend trip",
                savingsGoalAmount = 15000f,
                savingsData = SavingsData(
                    currentStreakDays = 14,
                    totalMoneySaved = 6400f,
                    totalLifeMinutes = 4200,
                    totalAvoidedCigarettes = 382,
                    resistedCount = 34,
                ),
                intervalData = SmokingIntervalData(
                    avgIntervalMinutes = 105,
                    minIntervalMinutes = 25,
                    maxIntervalMinutes = 260,
                    todayAvgMinutes = 135,
                    totalIntervalsCount = 68,
                ),
                statisticsManager = StatisticsManager(),
            )
        }
    }
}
