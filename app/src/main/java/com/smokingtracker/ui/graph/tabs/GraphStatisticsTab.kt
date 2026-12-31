package com.smokingtracker.ui.graph.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.data.AppMode
import com.smokingtracker.domain.support.SupportPromptPolicy
import com.smokingtracker.ui.StatisticsList
import com.smokingtracker.ui.graph.models.GraphFilteredSnapshot
import com.smokingtracker.ui.navigation.LocalBottomBarClearance
import com.smokingtracker.ui.navigation.StatDetailKind
import com.smokingtracker.ui.statistics.models.StatisticsUiState
import com.smokingtracker.ui.theme.Spacing

@Composable
internal fun GraphStatisticsTab(
    uiState: StatisticsUiState,
    snapshot: GraphFilteredSnapshot,
    statisticsManager: StatisticsManager,
    onNavigateToBaseline: () -> Unit,
    onNavigateToStatDetail: (StatDetailKind) -> Unit,
    onNavigateToSettings: (() -> Unit)?,
    onOpenSupport: () -> Unit,
    onDismissSupportBanner: () -> Unit,
) {
    val isSmokeFreeMode = uiState.appMode == AppMode.SMOKE_FREE
    if (!isSmokeFreeMode &&
        uiState.smokingEntries.isEmpty() &&
        uiState.resistedEntities.isEmpty() &&
        !uiState.hasHistoricalBaseline &&
        uiState.baselineAnalytics == null
    ) {
        GraphStatisticsEmptyState()
        return
    }

    val totalSaved = uiState.savingsData.totalMoneySaved
    val showStatsSupportBanner = remember(
        uiState.supportPromptState,
        uiState.activeLaunchDaysCount,
        totalSaved,
        uiState.packPrice,
        snapshot.nowMillis,
    ) {
        SupportPromptPolicy.shouldShowStatisticsBanner(
            prefs = uiState.supportPromptState,
            activeDays = uiState.activeLaunchDaysCount,
            totalMoneySaved = totalSaved,
            packPrice = uiState.packPrice,
            nowMillis = snapshot.nowMillis,
        )
    }
    StatisticsList(
        stats = uiState.stats,
        entries = snapshot.nonFutureEntries,
        resistedCount = snapshot.nonFutureResisted.size,
        resistedTimestamps = snapshot.nonFutureResisted,
        trackingStartMillis = uiState.firstAppLaunchDate,
        dailyLimit = uiState.dailyLimit,
        packPrice = uiState.packPrice,
        packSize = uiState.packSize,
        currency = uiState.currency,
        baselineAnalytics = uiState.baselineAnalytics,
        hasHistoricalBaseline = uiState.hasHistoricalBaseline,
        historicalDailyAvg = uiState.historicalDailyAvg,
        appMode = uiState.appMode,
        quitDateMillis = uiState.quitDateMillis,
        savingsGoalTitle = uiState.savingsGoalTitle,
        savingsGoalAmount = uiState.savingsGoalAmount,
        savingsData = uiState.savingsData,
        intervalData = if (isSmokeFreeMode) uiState.resistedIntervals else uiState.smokingIntervals,
        onOpenBaselineSettings = onNavigateToBaseline,
        onOpenStatDetail = onNavigateToStatDetail,
        onNavigateToSettings = onNavigateToSettings,
        showSupportBanner = showStatsSupportBanner,
        onOpenSupport = onOpenSupport,
        onDismissSupportBanner = onDismissSupportBanner,
        statisticsManager = statisticsManager,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GraphStatisticsEmptyState() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = Spacing.xxl,
                end = Spacing.xxl,
                top = Spacing.xxl,
                bottom = LocalBottomBarClearance.current + Spacing.lg,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Analytics,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(Spacing.md))
            Text(
                text = stringResource(R.string.stats_no_data),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.stats_no_data_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )
        }
    }
}
