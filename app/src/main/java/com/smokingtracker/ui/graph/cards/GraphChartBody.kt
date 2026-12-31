package com.smokingtracker.ui.graph.cards

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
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
import com.smokingtracker.ui.components.charts.ChartViewStyle
import com.smokingtracker.ui.components.charts.MonthCalendarHeatmap
import com.smokingtracker.ui.components.charts.PillBarChart
import com.smokingtracker.ui.components.charts.SmoothSplineLineChart
import com.smokingtracker.ui.graph.models.ChartPeriod
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GraphChartBody(
    state: GraphChartSectionState,
    limitLabel: String?,
    onSelectIndex: (Int?) -> Unit,
) {
    if (state.totalCount == 0 && state.cleanDayIndices.isEmpty()) {
        GraphChartEmptyState()
        return
    }

    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = state.chartViewStyle,
        transitionSpec = {
            (fadeIn(motion.defaultEffectsSpec()) + slideInVertically(motion.defaultSpatialSpec()) { it / 20 })
                .togetherWith(fadeOut(motion.fastEffectsSpec()))
        },
        label = "chartViewStyleAnimation",
    ) { style ->
        when (style) {
            ChartViewStyle.BARS -> GraphPillBarChart(
                state = state,
                limitLabel = limitLabel,
                onSelectIndex = onSelectIndex,
            )
            ChartViewStyle.LINE -> SmoothSplineLineChart(
                dataPoints = state.currentData,
                selectedIndex = state.selectedIndex,
                onSelectIndex = onSelectIndex,
                dailyLimit = if (state.hasDailyLimit) state.dailyLimit else 0,
                showLimit = state.showLimitLine,
                xAxisLabels = state.xAxisLabels,
                period = state.selectedPeriod,
                todayIndex = state.todayIndex,
                limitLabel = limitLabel,
                vibrationEnabled = state.vibrationEnabled,
            )
            ChartViewStyle.CALENDAR -> {
                if (state.selectedPeriod == ChartPeriod.MONTH) {
                    val countsMap = remember(state.currentData) {
                        state.currentData.mapIndexed { idx, cnt -> (idx + 1) to cnt }.toMap()
                    }
                    MonthCalendarHeatmap(
                        year = state.monthlyYear,
                        month = state.monthlyMonth,
                        countsByDay = countsMap,
                        dailyLimit = if (state.hasDailyLimit) state.dailyLimit else 0,
                        selectedDay = state.selectedIndex?.plus(1),
                        onSelectDay = { day ->
                            val idx = day - 1
                            onSelectIndex(if (state.selectedIndex == idx) null else idx)
                        },
                        todayDay = state.monthlyTodayDay,
                        firstTrackedDate = state.firstTrackedDate,
                        todayDate = state.todayDate,
                        isSmokeFreeMode = state.isSmokeFreeMode,
                        vibrationEnabled = state.vibrationEnabled,
                    )
                } else {
                    GraphPillBarChart(
                        state = state,
                        limitLabel = limitLabel,
                        onSelectIndex = onSelectIndex,
                    )
                }
            }
        }
    }
}

@Composable
private fun GraphPillBarChart(
    state: GraphChartSectionState,
    limitLabel: String?,
    onSelectIndex: (Int?) -> Unit,
) {
    PillBarChart(
        dataPoints = state.currentData,
        selectedIndex = state.selectedIndex,
        onSelectIndex = onSelectIndex,
        dailyLimit = if (state.hasDailyLimit) state.dailyLimit else 0,
        showLimit = state.showLimitLine,
        xAxisLabels = state.xAxisLabels,
        period = state.selectedPeriod,
        todayIndex = state.todayIndex,
        cleanDayIndices = state.cleanDayIndices,
        limitLabel = limitLabel,
        vibrationEnabled = state.vibrationEnabled,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GraphChartEmptyState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(Spacing.md))
            Text(
                text = stringResource(R.string.graph_no_data),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.graph_no_data_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )
        }
    }
}
