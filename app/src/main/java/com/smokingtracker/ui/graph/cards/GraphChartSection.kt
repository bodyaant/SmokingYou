package com.smokingtracker.ui.graph.cards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import com.smokingtracker.ui.components.charts.ChartViewStyle
import com.smokingtracker.ui.components.charts.DayDetailCard
import com.smokingtracker.ui.graph.models.ChartPeriod
import com.smokingtracker.ui.graph.models.SelectedSliceData
import com.smokingtracker.ui.graph.models.resolveLastSelectableIndex
import com.smokingtracker.ui.theme.Spacing
import java.time.LocalDate

@Immutable
data class GraphChartSectionState(
    val selectedPeriod: ChartPeriod,
    val currentData: List<Int>,
    val totalCount: Int,
    val todayIndex: Int?,
    val cleanDayIndices: Set<Int>,
    val xAxisLabels: List<String>,
    val selectedIndex: Int?,
    val chartViewStyle: ChartViewStyle,
    val monthlyYear: Int,
    val monthlyMonth: Int,
    val monthlyTodayDay: Int?,
    val dailyLimit: Int,
    val hasDailyLimit: Boolean,
    val showLimitLine: Boolean,
    val isSmokeFreeMode: Boolean,
    val vibrationEnabled: Boolean,
    val tooltipFormatter: (Int) -> String,
    val selectedDayDetail: SelectedSliceData?,
    val currency: String,
    val weeklyComparison: StatisticsManager.WeeklyComparisonData?,
    val hourlyDistribution: StatisticsManager.HourlyDistributionData?,
    val firstTrackedDate: LocalDate? = null,
    val todayDate: LocalDate = LocalDate.now(),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GraphChartSection(
    state: GraphChartSectionState,
    onSelectIndex: (Int?) -> Unit,
    onChartStyleSelected: (ChartViewStyle) -> Unit,
    onShowWeeklyComparison: (() -> Unit)?,
    onShowPeakHours: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val hasDetail = state.selectedDayDetail != null
    val segmentCount = if (hasDetail) 2 else 1

    var cachedDetail by remember { mutableStateOf<SelectedSliceData?>(null) }
    if (state.selectedDayDetail != null) {
        cachedDetail = state.selectedDayDetail
    }

    val limitLabel = if (state.showLimitLine) {
        stringResource(R.string.graph_limit_short, state.dailyLimit)
    } else {
        null
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ListItemDefaults.segmentedShapes(index = 0, count = segmentCount).shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                GraphChartHeader(
                    state = state,
                    onChartStyleSelected = onChartStyleSelected,
                    onShowWeeklyComparison = onShowWeeklyComparison,
                    onShowPeakHours = onShowPeakHours,
                )
                GraphChartBody(
                    state = state,
                    limitLabel = limitLabel,
                    onSelectIndex = onSelectIndex,
                )
            }
        }

        GraphChartSelectedDetail(
            state = state,
            cachedDetail = cachedDetail,
            onSelectIndex = onSelectIndex,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GraphChartSelectedDetail(
    state: GraphChartSectionState,
    cachedDetail: SelectedSliceData?,
    onSelectIndex: (Int?) -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val isDayGranularity = state.selectedPeriod == ChartPeriod.WEEK || state.selectedPeriod == ChartPeriod.MONTH

    AnimatedVisibility(
        visible = state.selectedDayDetail != null,
        enter = fadeIn(motion.defaultEffectsSpec()) + expandVertically(motion.defaultSpatialSpec()),
        exit = fadeOut(motion.fastEffectsSpec()) + shrinkVertically(motion.fastSpatialSpec()),
    ) {
        cachedDetail?.let { detail ->
            val trigName = detail.topTriggerKey?.let { key ->
                TriggerType.fromKey(key)?.let { type ->
                    stringResource(type.labelResId)
                } ?: key.removePrefix(TriggerItem.CUSTOM_KEY_PREFIX)
            }

            val detailTitle = when (state.selectedPeriod) {
                ChartPeriod.DAY -> stringResource(R.string.chart_selected_hour)
                ChartPeriod.WEEK, ChartPeriod.MONTH -> stringResource(R.string.chart_selected_day)
                ChartPeriod.YEAR -> stringResource(R.string.chart_selected_month)
            }

            val lastSelectable = resolveLastSelectableIndex(state.currentData.size, state.todayIndex)
            val currentSel = state.selectedIndex ?: -1

            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(ListItemDefaults.SegmentedGap))
                DayDetailCard(
                    title = detailTitle,
                    dateFormatted = detail.dateFormatted,
                    count = detail.count,
                    dailyLimit = if (state.hasDailyLimit) state.dailyLimit else 0,
                    cost = detail.cost,
                    currency = state.currency,
                    avgIntervalMinutes = detail.avgInterval,
                    topTrigger = trigName,
                    shape = ListItemDefaults.segmentedShapes(index = 1, count = 2).shape,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    canGoPrev = currentSel > 0,
                    canGoNext = currentSel in 0 until lastSelectable,
                    onPrev = {
                        if (currentSel > 0) {
                            onSelectIndex(currentSel - 1)
                        }
                    },
                    onNext = {
                        if (currentSel in 0 until lastSelectable) {
                            onSelectIndex(currentSel + 1)
                        }
                    },
                    vibrationEnabled = state.vibrationEnabled,
                    onClose = { onSelectIndex(null) },
                    isSmokeFreeMode = state.isSmokeFreeMode,
                    isDayGranularity = isDayGranularity,
                )
            }
        }
    }
}
