package com.smokingtracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.StatisticsData
import com.smokingtracker.StatisticsManager
import com.smokingtracker.data.AppMode
import com.smokingtracker.domain.statistics.SmokeFreeAnchorResolver
import com.smokingtracker.ui.components.statistics.cards.StatisticsOverviewCard
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.statistics.sections.BaselineBannerCard
import com.smokingtracker.ui.statistics.sections.BaselineStatisticsCard
import com.smokingtracker.ui.statistics.sections.DEFAULT_WHO_MILESTONES
import com.smokingtracker.ui.statistics.sections.HealthAndStreakSection
import com.smokingtracker.ui.statistics.sections.IntervalsAndResistedSection
import com.smokingtracker.ui.statistics.sections.SavingsAndLifeSection
import com.smokingtracker.ui.statistics.sections.SavingsSetupWarningCard
import com.smokingtracker.ui.statistics.sections.StatisticsDetailSheets
import com.smokingtracker.ui.statistics.sections.TrackingSinceFooter
import com.smokingtracker.ui.statistics.sections.getCurrencySymbol
import com.smokingtracker.ui.statistics.sections.rememberStatisticsSheetState
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import com.smokingtracker.ui.navigation.LocalBottomBarClearance
import java.util.Date

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatisticsList(
    modifier: Modifier = Modifier,
    stats: StatisticsData,
    entries: List<Long>,
    resistedCount: Int = 0,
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
    vibrationEnabled: Boolean = true,
    savingsGoalTitle: String = "",
    savingsGoalAmount: Float = 0f,
    savingsData: StatisticsManager.SavingsData? = null,
    intervalData: StatisticsManager.SmokingIntervalData? = null,
    onSaveSavingsGoal: (String, Float) -> Unit = { _, _ -> },
    onOpenBaselineSheet: () -> Unit = {},
    onNavigateToSettings: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(
        top = Spacing.lg,
        bottom = LocalBottomBarClearance.current + Spacing.lg,
    ),
    statisticsManager: StatisticsManager = koinInject()
) {
    val isSmokeFreeMode = appMode == AppMode.SMOKE_FREE
    val locale = LocalLocale.current.platformLocale
    val noDataStr = stringResource(R.string.stats_no_data)

    val dateFormat = remember(locale) { SimpleDateFormat("d MMMM yyyy", locale) }
    val trackingSinceStr = remember(stats.trackingSince, dateFormat, noDataStr) {
        stats.trackingSince?.let { dateFormat.format(Date(it)) } ?: noDataStr
    }

    val lastCigaretteTime = remember(appMode, quitDateMillis, entries, trackingStartMillis) {
        SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            lastSmokedTimestamp = entries.maxOrNull(),
            firstAppLaunchMillis = if (appMode == AppMode.SMOKE_FREE) trackingStartMillis else null
        ) ?: 0L
    }
    val timeElapsedMs = if (lastCigaretteTime > 0L) (System.currentTimeMillis() - lastCigaretteTime).coerceAtLeast(0L) else 0L
    val timeElapsedMinutes = (timeElapsedMs / (1000 * 60)).toFloat()

    val computedSavings by produceState(
        initialValue = savingsData ?: StatisticsManager.SavingsData(resistedCount = resistedCount),
        entries,
        resistedCount,
        dailyLimit,
        packPrice,
        packSize,
        trackingStartMillis,
        appMode,
        historicalDailyAvg,
        quitDateMillis,
        savingsData,
        statisticsManager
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
            quitDateMillis = quitDateMillis
        )
    }

    val currencySymbol = remember(currency) { getCurrencySymbol(currency) }
    val whoMilestones = DEFAULT_WHO_MILESTONES

    val completedMilestonesCount = remember(timeElapsedMinutes, lastCigaretteTime) {
        if (lastCigaretteTime == 0L) 0
        else whoMilestones.count { timeElapsedMinutes >= it.targetMinutes }
    }
    val nextMilestone = remember(whoMilestones, timeElapsedMinutes) {
        whoMilestones.firstOrNull { timeElapsedMinutes < it.targetMinutes }
    }

    val computedIntervals by produceState(
        initialValue = intervalData ?: StatisticsManager.SmokingIntervalData.EMPTY,
        entries,
        intervalData,
        statisticsManager
    ) {
        value = intervalData ?: statisticsManager.calculateSmokingIntervalsAsync(entries)
    }

    val sheetState = rememberStatisticsSheetState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.lg),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        item(key = "stats_overview") {
            StatisticsOverviewCard(
                totalCount = stats.totalCount,
                avgPerDay = stats.avgPerDay,
                trackingDays = if (isSmokeFreeMode) {
                    computedSavings.currentStreakDays.coerceAtLeast(stats.totalTrackingDays)
                } else {
                    stats.totalTrackingDays
                },
                trackingSince = trackingSinceStr,
                onClick = { sheetState.showConsumptionSheet = true },
                vibrationEnabled = vibrationEnabled,
                isSmokeFreeMode = isSmokeFreeMode,
                avoidedCigarettes = computedSavings.totalAvoidedCigarettes,
                resistedCount = resistedCount
            )
        }

        if (baselineAnalytics != null) {
            item(key = "stats_baseline_card") {
                BaselineStatisticsCard(
                    baselineAnalytics = baselineAnalytics,
                    currencySymbol = currencySymbol,
                    onOpenBaselineSheet = onOpenBaselineSheet,
                    onOpenPackYearsSheet = { sheetState.showPackYearsSheet = true },
                    vibrationEnabled = vibrationEnabled
                )
            }
        } else if (!hasHistoricalBaseline) {
            item(key = "stats_baseline_banner") {
                BaselineBannerCard(onOpenBaselineSheet = onOpenBaselineSheet)
            }
        }

        val showSavingsWarning = if (isSmokeFreeMode) {
            !hasHistoricalBaseline || packPrice <= 0f
        } else {
            dailyLimit <= 0 || packPrice <= 0f
        }
        if (showSavingsWarning) {
            item(key = "stats_savings_warning") {
                SavingsSetupWarningCard(
                    onNavigateToSettings = onNavigateToSettings,
                    isSmokeFreeMode = isSmokeFreeMode
                )
            }
        }

        item(key = "stats_bento_row_1") {
            HealthAndStreakSection(
                currentStreakDays = computedSavings.currentStreakDays,
                longestStreakDays = stats.longestStreakDays,
                completedMilestonesCount = completedMilestonesCount,
                totalMilestonesCount = whoMilestones.size,
                nextMilestoneTimeStr = nextMilestone?.let { stringResource(it.timeResId) },
                onStreakClick = { sheetState.showStreakSheet = true },
                onWhoClick = { sheetState.showWhoSheet = true },
                vibrationEnabled = vibrationEnabled
            )
        }

        item(key = "stats_bento_row_2") {
            SavingsAndLifeSection(
                totalMoneySaved = computedSavings.totalMoneySaved,
                currencySymbol = currencySymbol,
                packPrice = packPrice,
                savingsGoalTitle = savingsGoalTitle,
                savingsGoalAmount = savingsGoalAmount,
                totalLifeMinutes = computedSavings.totalLifeMinutes,
                onMoneyClick = { sheetState.showMoneySheet = true },
                onLifeClick = { sheetState.showLifeSheet = true },
                vibrationEnabled = vibrationEnabled,
                onGoalClick = { sheetState.showSavingsGoalDialog = true }
            )
        }

        item(key = "stats_bento_row_3") {
            IntervalsAndResistedSection(
                intervalData = computedIntervals,
                resistedCount = resistedCount,
                onIntervalClick = { sheetState.showIntervalSheet = true },
                onResistedClick = { sheetState.showResistedSheet = true },
                vibrationEnabled = vibrationEnabled,
                isSmokeFreeMode = isSmokeFreeMode
            )
        }

        item(key = "stats_tracking_since") {
            TrackingSinceFooter(trackingSinceStr = trackingSinceStr)
        }
    }

    StatisticsDetailSheets(
        sheetState = sheetState,
        savingsGoalTitle = savingsGoalTitle,
        savingsGoalAmount = savingsGoalAmount,
        currencySymbol = currencySymbol,
        computedSavings = computedSavings,
        onSaveSavingsGoal = onSaveSavingsGoal,
        stats = stats,
        dailyLimit = dailyLimit,
        packPrice = packPrice,
        packSize = packSize,
        baselineAnalytics = baselineAnalytics,
        whoMilestones = whoMilestones,
        timeElapsedMinutes = timeElapsedMinutes,
        resistedCount = resistedCount,
        computedIntervals = computedIntervals,
        isSmokeFreeMode = isSmokeFreeMode,
        historicalDailyAvg = historicalDailyAvg
    )
}
