package com.smokingtracker.ui.graph.models

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.smokingtracker.StatisticsManager
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.ui.components.charts.ChartViewStyle
import com.smokingtracker.ui.navigation.StatDetailKind
import java.time.LocalDate
import java.util.Calendar

private const val PERIOD_DAY = "day"
private const val PERIOD_WEEK = "week"
private const val PERIOD_MONTH = "month"
private const val PERIOD_YEAR = "year"

private const val STYLE_BARS = "bars"
private const val STYLE_LINE = "line"
private const val STYLE_CALENDAR = "calendar"

private fun periodToToken(period: ChartPeriod): String = when (period) {
    ChartPeriod.DAY -> PERIOD_DAY
    ChartPeriod.WEEK -> PERIOD_WEEK
    ChartPeriod.MONTH -> PERIOD_MONTH
    ChartPeriod.YEAR -> PERIOD_YEAR
}

private fun tokenToPeriod(token: String?): ChartPeriod = when (token) {
    PERIOD_DAY -> ChartPeriod.DAY
    PERIOD_MONTH -> ChartPeriod.MONTH
    PERIOD_YEAR -> ChartPeriod.YEAR
    else -> ChartPeriod.WEEK
}

private fun styleToToken(style: ChartViewStyle): String = when (style) {
    ChartViewStyle.BARS -> STYLE_BARS
    ChartViewStyle.LINE -> STYLE_LINE
    ChartViewStyle.CALENDAR -> STYLE_CALENDAR
}

private fun tokenToStyle(token: String?): ChartViewStyle = when (token) {
    STYLE_LINE -> ChartViewStyle.LINE
    STYLE_CALENDAR -> ChartViewStyle.CALENDAR
    else -> ChartViewStyle.BARS
}

@Immutable
internal data class GraphControlsState(
    val selectedPeriod: ChartPeriod = ChartPeriod.WEEK,
    val preferredChartStyle: ChartViewStyle = ChartViewStyle.BARS,
    val isCalendarMode: Boolean = false,
    val selectedIndex: Int? = null,
    val dailyDateMillis: Long,
    val weeklyDateMillis: Long,
    val monthlyDateMillis: Long,
    val yearlyDateMillis: Long,
) {
    fun dateMillisFor(period: ChartPeriod): Long = when (period) {
        ChartPeriod.DAY -> dailyDateMillis
        ChartPeriod.WEEK -> weeklyDateMillis
        ChartPeriod.MONTH -> monthlyDateMillis
        ChartPeriod.YEAR -> yearlyDateMillis
    }

    fun withDateFor(period: ChartPeriod, dateMillis: Long): GraphControlsState = when (period) {
        ChartPeriod.DAY -> copy(dailyDateMillis = dateMillis)
        ChartPeriod.WEEK -> copy(weeklyDateMillis = dateMillis)
        ChartPeriod.MONTH -> copy(monthlyDateMillis = dateMillis)
        ChartPeriod.YEAR -> copy(yearlyDateMillis = dateMillis)
    }

    companion object {
        fun initial(nowMillis: Long = System.currentTimeMillis()): GraphControlsState =
            GraphControlsState(
                dailyDateMillis = nowMillis,
                weeklyDateMillis = nowMillis,
                monthlyDateMillis = nowMillis,
                yearlyDateMillis = nowMillis,
            )

        val Saver: Saver<GraphControlsState, Any> = listSaver(
            save = { state ->
                listOf(
                    periodToToken(state.selectedPeriod),
                    styleToToken(state.preferredChartStyle),
                    state.isCalendarMode,
                    state.selectedIndex != null,
                    state.selectedIndex ?: 0,
                    state.dailyDateMillis,
                    state.weeklyDateMillis,
                    state.monthlyDateMillis,
                    state.yearlyDateMillis,
                )
            },
            restore = { saved ->
                val fallbackNow = System.currentTimeMillis()
                if (saved.size < 9) {
                    initial(fallbackNow)
                } else {
                    val hasSelection = saved[3] as? Boolean ?: false
                    val selectionValue = saved[4] as? Int ?: 0
                    GraphControlsState(
                        selectedPeriod = tokenToPeriod(saved[0] as? String),
                        preferredChartStyle = tokenToStyle(saved[1] as? String),
                        isCalendarMode = saved[2] as? Boolean ?: false,
                        selectedIndex = if (hasSelection) selectionValue else null,
                        dailyDateMillis = saved[5] as? Long ?: fallbackNow,
                        weeklyDateMillis = saved[6] as? Long ?: fallbackNow,
                        monthlyDateMillis = saved[7] as? Long ?: fallbackNow,
                        yearlyDateMillis = saved[8] as? Long ?: fallbackNow,
                    )
                }
            },
        )
    }
}

internal sealed interface GraphOverlayState {
    data object None : GraphOverlayState
    data class DatePicker(val period: ChartPeriod) : GraphOverlayState
    data object WeeklyComparison : GraphOverlayState
    data object PeakHours : GraphOverlayState
    data object Support : GraphOverlayState

    companion object {
        private const val OVERLAY_NONE = "none"
        private const val OVERLAY_DATE_PICKER = "date_picker"
        private const val OVERLAY_WEEKLY_COMPARISON = "weekly_comparison"
        private const val OVERLAY_PEAK_HOURS = "peak_hours"
        private const val OVERLAY_SUPPORT = "support"

        val Saver: Saver<GraphOverlayState, Any> = listSaver(
            save = { state ->
                when (state) {
                    None -> listOf(OVERLAY_NONE)
                    is DatePicker -> listOf(OVERLAY_DATE_PICKER, periodToToken(state.period))
                    WeeklyComparison -> listOf(OVERLAY_WEEKLY_COMPARISON)
                    PeakHours -> listOf(OVERLAY_PEAK_HOURS)
                    Support -> listOf(OVERLAY_SUPPORT)
                }
            },
            restore = { saved ->
                when (saved.firstOrNull()) {
                    OVERLAY_DATE_PICKER -> DatePicker(tokenToPeriod(saved.getOrNull(1)))
                    OVERLAY_WEEKLY_COMPARISON -> WeeklyComparison
                    OVERLAY_PEAK_HOURS -> PeakHours
                    OVERLAY_SUPPORT -> Support
                    else -> None
                }
            },
        )
    }
}

@Immutable
internal data class GraphFilteredSnapshot(
    val nowMillis: Long,
    val today: Calendar,
    val todayLocalDate: LocalDate,
    val nonFutureEntries: List<Long>,
    val nonFutureResisted: List<Long>,
    val nonFutureTriggerEntities: List<SmokingEntryEntity>,
    val nonFutureResistedEntities: List<SmokingEntryEntity>,
) {
    fun chartTimestamps(isSmokeFreeMode: Boolean): List<Long> =
        if (isSmokeFreeMode) nonFutureResisted else nonFutureEntries
}

@Immutable
internal data class GraphChartDatasets(
    val dailyData: List<Int> = StatisticsManager.EMPTY_DAILY_DATA,
    val weeklyData: List<Int> = StatisticsManager.EMPTY_WEEKLY_DATA,
    val monthlyDailyData: List<Int> = List(30) { 0 },
    val yearlyData: List<Int> = StatisticsManager.EMPTY_YEARLY_DATA,
    val weeklyComparison: StatisticsManager.WeeklyComparisonData = StatisticsManager.WeeklyComparisonData.EMPTY,
    val hourlyDistribution: StatisticsManager.HourlyDistributionData = StatisticsManager.HourlyDistributionData.EMPTY,
) {
    fun dataFor(period: ChartPeriod): List<Int> = when (period) {
        ChartPeriod.DAY -> dailyData
        ChartPeriod.WEEK -> weeklyData
        ChartPeriod.MONTH -> monthlyDailyData
        ChartPeriod.YEAR -> yearlyData
    }
}

@Immutable
internal data class GraphScreenCallbacks(
    val onClearScrollTarget: () -> Unit = {},
    val onNavigateToSettings: (() -> Unit)? = null,
    val onNavigateToBaseline: () -> Unit = {},
    val onNavigateToTriggers: () -> Unit = {},
    val onNavigateToStatDetail: (StatDetailKind) -> Unit = {},
    val onDismissSupportBanner: () -> Unit = {},
    val onSupportEngaged: () -> Unit = {},
    val onTimeTick: (Long) -> Unit = {},
)
