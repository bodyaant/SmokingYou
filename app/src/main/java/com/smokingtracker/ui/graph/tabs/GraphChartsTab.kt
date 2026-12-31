package com.smokingtracker.ui.graph.tabs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.data.AppMode
import com.smokingtracker.firstDayOfWeek
import com.smokingtracker.toLocalDate
import com.smokingtracker.ui.components.charts.ChartViewStyle
import com.smokingtracker.ui.designsystem.AppDatePickerDialog
import com.smokingtracker.ui.graph.GraphScreenState
import com.smokingtracker.ui.graph.cards.GraphChartSection
import com.smokingtracker.ui.graph.cards.GraphChartSectionState
import com.smokingtracker.ui.graph.cards.GraphKpiRow
import com.smokingtracker.ui.graph.cards.PeakSmokingHoursCard
import com.smokingtracker.ui.graph.components.GraphPeriodControls
import com.smokingtracker.ui.graph.models.ChartPeriod
import com.smokingtracker.ui.graph.models.GraphChartDatasets
import com.smokingtracker.ui.graph.models.GraphControlsState
import com.smokingtracker.ui.graph.models.GraphFilteredSnapshot
import com.smokingtracker.ui.graph.models.GraphOverlayState
import com.smokingtracker.ui.graph.models.GraphPeriodCalculator
import com.smokingtracker.ui.graph.models.GraphPeriodFormatter
import com.smokingtracker.ui.graph.models.GraphPeriodMetrics
import com.smokingtracker.ui.graph.models.SelectedSliceData
import com.smokingtracker.ui.graph.models.calculatePeriodMetrics
import com.smokingtracker.ui.graph.models.resolveSelectedSliceData
import com.smokingtracker.ui.graph.sheets.PeakSmokingHoursBottomSheet
import com.smokingtracker.ui.graph.sheets.WeeklyComparisonBottomSheet
import com.smokingtracker.ui.navigation.LocalBottomBarClearance
import com.smokingtracker.ui.statistics.models.StatisticsUiState
import com.smokingtracker.ui.theme.Spacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar

@Immutable
private data class GraphPeriodViewData(
    val currentData: List<Int>,
    val currentDateStr: String,
    val canGoNext: Boolean,
    val hasDailyLimit: Boolean,
    val showLimitLine: Boolean,
    val todayIndex: Int?,
    val firstTrackedDate: LocalDate?,
    val cleanDayIndices: Set<Int>,
    val xAxisLabels: List<String>,
    val tooltipFormatter: (Int) -> String,
    val effectiveSelection: Int?,
    val selectedDayDetail: SelectedSliceData?,
    val periodMetrics: GraphPeriodMetrics,
    val effectiveChartStyle: ChartViewStyle,
    val monthlyYear: Int,
    val monthlyMonth: Int,
    val monthlyTodayDay: Int?,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GraphChartsTab(
    uiState: StatisticsUiState,
    screenState: GraphScreenState,
    snapshot: GraphFilteredSnapshot,
    listState: LazyListState,
    statisticsManager: StatisticsManager,
) {
    val locale = LocalLocale.current.platformLocale
    val weekStartDay = remember(locale) { firstDayOfWeek(locale) }
    val zoneId = remember(snapshot.today) { snapshot.today.timeZone.toZoneId() }
    val isSmokeFreeMode = uiState.appMode == AppMode.SMOKE_FREE
    val controls = screenState.controls
    val selectedPeriod = controls.selectedPeriod
    val chartTimestamps = remember(snapshot, isSmokeFreeMode) { snapshot.chartTimestamps(isSmokeFreeMode) }

    val datasets = rememberGraphChartDatasets(
        chartTimestamps = chartTimestamps,
        controls = controls,
        today = snapshot.today,
        weekStartDay = weekStartDay,
        statisticsManager = statisticsManager,
    )
    val viewData = rememberGraphPeriodViewData(
        uiState = uiState,
        controls = controls,
        snapshot = snapshot,
        datasets = datasets,
        weekStartDay = weekStartDay,
        zoneId = zoneId,
    )

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            top = Spacing.sm,
            bottom = LocalBottomBarClearance.current + Spacing.lg,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "graph_period_controls") {
            GraphPeriodControls(
                selectedPeriod = selectedPeriod,
                onPeriodSelected = screenState::selectPeriod,
                currentDateStr = viewData.currentDateStr,
                canGoNext = viewData.canGoNext,
                onPrevious = { screenState.shiftCurrentPeriod(-1, zoneId) },
                onNext = { screenState.shiftCurrentPeriod(1, zoneId) },
                onDateClick = screenState::openDatePicker,
                onJumpToday = { screenState.jumpToToday() },
                vibrationEnabled = uiState.vibrationEnabled,
            )
        }
        item(key = "graph_chart_group") {
            GraphChartSection(
                state = GraphChartSectionState(
                    selectedPeriod = selectedPeriod,
                    currentData = viewData.currentData,
                    totalCount = viewData.periodMetrics.totalCount,
                    todayIndex = viewData.todayIndex,
                    cleanDayIndices = viewData.cleanDayIndices,
                    xAxisLabels = viewData.xAxisLabels,
                    selectedIndex = viewData.effectiveSelection,
                    chartViewStyle = viewData.effectiveChartStyle,
                    monthlyYear = viewData.monthlyYear,
                    monthlyMonth = viewData.monthlyMonth,
                    monthlyTodayDay = viewData.monthlyTodayDay,
                    dailyLimit = uiState.dailyLimit,
                    hasDailyLimit = viewData.hasDailyLimit,
                    showLimitLine = viewData.showLimitLine,
                    isSmokeFreeMode = isSmokeFreeMode,
                    vibrationEnabled = uiState.vibrationEnabled,
                    tooltipFormatter = viewData.tooltipFormatter,
                    selectedDayDetail = viewData.selectedDayDetail,
                    currency = uiState.currency,
                    weeklyComparison = datasets.weeklyComparison,
                    hourlyDistribution = datasets.hourlyDistribution,
                    firstTrackedDate = viewData.firstTrackedDate,
                    todayDate = snapshot.todayLocalDate,
                ),
                onSelectIndex = screenState::selectIndex,
                onChartStyleSelected = screenState::selectChartStyle,
                onShowWeeklyComparison = screenState::openWeeklyComparison,
                onShowPeakHours = screenState::openPeakHours,
            )
        }
        item(key = "graph_kpi_row") {
            GraphKpiRow(
                metrics = viewData.periodMetrics,
                isLimitApplicable = viewData.hasDailyLimit,
                isSmokeFreeMode = isSmokeFreeMode,
                selectedPeriod = selectedPeriod,
            )
        }
        item(key = "peak_smoking_hours_card") {
            AnimatedVisibility(
                visible = selectedPeriod != ChartPeriod.DAY,
                enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                PeakSmokingHoursCard(
                    distribution = datasets.hourlyDistribution,
                    vibrationEnabled = uiState.vibrationEnabled,
                    isSmokeFreeMode = isSmokeFreeMode,
                    onClick = screenState::openPeakHours,
                )
            }
        }
    }

    GraphChartsOverlays(
        screenState = screenState,
        datasets = datasets,
        vibrationEnabled = uiState.vibrationEnabled,
        isSmokeFreeMode = isSmokeFreeMode,
    )
}

@Composable
private fun rememberGraphPeriodViewData(
    uiState: StatisticsUiState,
    controls: GraphControlsState,
    snapshot: GraphFilteredSnapshot,
    datasets: GraphChartDatasets,
    weekStartDay: DayOfWeek,
    zoneId: ZoneId,
): GraphPeriodViewData {
    val locale = LocalLocale.current.platformLocale
    val context = LocalContext.current
    val is24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }
    val yearMonthLabels = rememberYearMonthLabels()
    val isSmokeFreeMode = uiState.appMode == AppMode.SMOKE_FREE
    val selectedPeriod = controls.selectedPeriod
    val periodDateMillis = controls.dateMillisFor(selectedPeriod)
    val currentData = datasets.dataFor(selectedPeriod)

    val firstTrackedDate = remember(snapshot, isSmokeFreeMode, uiState.quitDateMillis, uiState.firstAppLaunchDate, zoneId) {
        GraphPeriodCalculator.resolveFirstTrackedDate(
            snapshot.nonFutureEntries, snapshot.nonFutureResisted, isSmokeFreeMode,
            uiState.quitDateMillis, uiState.firstAppLaunchDate, snapshot.todayLocalDate, snapshot.nowMillis, zoneId,
        )
    }
    val currentDateStr = remember(selectedPeriod, periodDateMillis, locale, weekStartDay, zoneId) {
        GraphPeriodFormatter.formatPeriodHeader(selectedPeriod, periodDateMillis, locale, weekStartDay, zoneId)
    }
    val canGoNext = remember(selectedPeriod, periodDateMillis, snapshot.todayLocalDate, weekStartDay, zoneId) {
        GraphPeriodCalculator.canGoNext(selectedPeriod, periodDateMillis, snapshot.todayLocalDate, weekStartDay, zoneId)
    }
    val hasDailyLimit = GraphPeriodCalculator.hasDailyLimitForPeriod(isSmokeFreeMode, uiState.dailyLimit, selectedPeriod)
    val todayIndex = remember(selectedPeriod, periodDateMillis, snapshot.today, snapshot.todayLocalDate, weekStartDay, zoneId) {
        GraphPeriodCalculator.resolveTodayIndex(
            selectedPeriod, periodDateMillis, snapshot.todayLocalDate, snapshot.today.get(Calendar.HOUR_OF_DAY), weekStartDay, zoneId,
        )
    }
    val firstTrackedIndex = remember(selectedPeriod, firstTrackedDate, periodDateMillis, currentData.size, weekStartDay, zoneId) {
        GraphPeriodCalculator.resolveFirstTrackedIndexInPeriod(
            selectedPeriod, firstTrackedDate, periodDateMillis, currentData.size, weekStartDay, zoneId,
        )
    }
    val cleanDayIndices = remember(
        currentData, selectedPeriod, todayIndex, firstTrackedDate, firstTrackedIndex,
        periodDateMillis, snapshot.todayLocalDate, weekStartDay, isSmokeFreeMode, zoneId,
    ) {
        GraphPeriodCalculator.resolveCleanDayIndices(
            currentData, selectedPeriod, todayIndex, firstTrackedDate, firstTrackedIndex,
            periodDateMillis, snapshot.todayLocalDate, weekStartDay, isSmokeFreeMode, zoneId,
        )
    }
    val xAxisLabels = remember(selectedPeriod, controls.weeklyDateMillis, datasets.monthlyDailyData.size, yearMonthLabels, locale, weekStartDay, is24Hour, zoneId) {
        GraphPeriodFormatter.buildXAxisLabels(
            selectedPeriod, controls.weeklyDateMillis, datasets.monthlyDailyData.size, yearMonthLabels, locale, weekStartDay, is24Hour, zoneId,
        )
    }
    val tooltipFormatter: (Int) -> String = remember(selectedPeriod, controls.weeklyDateMillis, controls.monthlyDateMillis, controls.yearlyDateMillis, locale, weekStartDay, is24Hour, zoneId) {
        { index ->
            GraphPeriodFormatter.formatSliceTooltip(
                selectedPeriod, index, controls.weeklyDateMillis, controls.monthlyDateMillis, controls.yearlyDateMillis, locale, weekStartDay, is24Hour, zoneId,
            )
        }
    }
    val effectiveSelection = GraphPeriodCalculator.resolveEffectiveSelection(controls.selectedIndex, currentData.size, todayIndex)
    val periodCalendar = remember(periodDateMillis) { Calendar.getInstance().apply { timeInMillis = periodDateMillis } }
    val selectedDayDetail = remember(
        effectiveSelection, todayIndex, selectedPeriod, currentData, snapshot.nonFutureTriggerEntities,
        snapshot.nonFutureResistedEntities, periodCalendar, uiState.packPrice, uiState.packSize, isSmokeFreeMode, weekStartDay,
    ) {
        resolveSelectedSliceData(
            selectedIndex = effectiveSelection,
            todayIndex = todayIndex,
            selectedPeriod = selectedPeriod,
            currentData = currentData,
            triggerEntities = if (isSmokeFreeMode) snapshot.nonFutureResistedEntities else snapshot.nonFutureTriggerEntities,
            periodDate = periodCalendar,
            packPrice = uiState.packPrice,
            packSize = uiState.packSize,
            tooltipFormatter = tooltipFormatter,
            isSmokeFreeMode = isSmokeFreeMode,
            firstDayOfWeek = weekStartDay,
        )
    }
    val periodMetrics = remember(currentData, todayIndex, uiState.dailyLimit, firstTrackedIndex) {
        calculatePeriodMetrics(currentData, todayIndex, uiState.dailyLimit, firstTrackedIndex)
    }
    val monthlyLocalDate = remember(controls.monthlyDateMillis, zoneId) { toLocalDate(controls.monthlyDateMillis, zoneId) }
    val monthlyTodayDay = if (GraphPeriodCalculator.isCurrentMonth(controls.monthlyDateMillis, snapshot.todayLocalDate, zoneId)) {
        snapshot.todayLocalDate.dayOfMonth
    } else {
        null
    }
    return GraphPeriodViewData(
        currentData = currentData,
        currentDateStr = currentDateStr,
        canGoNext = canGoNext,
        hasDailyLimit = hasDailyLimit,
        showLimitLine = hasDailyLimit && uiState.showLimitOnGraph,
        todayIndex = todayIndex,
        firstTrackedDate = firstTrackedDate,
        cleanDayIndices = cleanDayIndices,
        xAxisLabels = xAxisLabels,
        tooltipFormatter = tooltipFormatter,
        effectiveSelection = effectiveSelection,
        selectedDayDetail = selectedDayDetail,
        periodMetrics = periodMetrics,
        effectiveChartStyle = GraphPeriodCalculator.resolveEffectiveChartStyle(selectedPeriod, controls.preferredChartStyle, controls.isCalendarMode),
        monthlyYear = monthlyLocalDate.year,
        monthlyMonth = monthlyLocalDate.monthValue,
        monthlyTodayDay = monthlyTodayDay,
    )
}

@Composable
private fun rememberGraphChartDatasets(
    chartTimestamps: List<Long>,
    controls: GraphControlsState,
    today: Calendar,
    weekStartDay: DayOfWeek,
    statisticsManager: StatisticsManager,
): GraphChartDatasets {
    val dailyCal = remember(controls.dailyDateMillis) { Calendar.getInstance().apply { timeInMillis = controls.dailyDateMillis } }
    val weeklyCal = remember(controls.weeklyDateMillis) { Calendar.getInstance().apply { timeInMillis = controls.weeklyDateMillis } }
    val monthlyCal = remember(controls.monthlyDateMillis) { Calendar.getInstance().apply { timeInMillis = controls.monthlyDateMillis } }
    val yearlyCal = remember(controls.yearlyDateMillis) { Calendar.getInstance().apply { timeInMillis = controls.yearlyDateMillis } }

    val dailyData by produceState(StatisticsManager.EMPTY_DAILY_DATA, chartTimestamps, dailyCal, statisticsManager) {
        value = statisticsManager.generateDailyDataAsync(chartTimestamps, dailyCal)
    }
    val weeklyData by produceState(StatisticsManager.EMPTY_WEEKLY_DATA, chartTimestamps, weeklyCal, weekStartDay, statisticsManager) {
        value = statisticsManager.generateWeeklyDataAsync(chartTimestamps, weeklyCal, weekStartDay)
    }
    val monthlyDailyData by produceState(List(30) { 0 }, chartTimestamps, monthlyCal, statisticsManager) {
        value = statisticsManager.generateMonthlyDailyDataAsync(chartTimestamps, monthlyCal)
    }
    val yearlyData by produceState(StatisticsManager.EMPTY_YEARLY_DATA, chartTimestamps, yearlyCal, statisticsManager) {
        value = statisticsManager.generateYearlyDataAsync(chartTimestamps, yearlyCal)
    }
    val weeklyComparison by produceState(StatisticsManager.WeeklyComparisonData.EMPTY, chartTimestamps, weeklyCal, weekStartDay, today, statisticsManager) {
        value = statisticsManager.calculateWeeklyComparisonAsync(
            entries = chartTimestamps,
            referenceDate = weeklyCal,
            now = today,
            firstDayOfWeek = weekStartDay,
        )
    }
    val hourlyDistribution by produceState(StatisticsManager.HourlyDistributionData.EMPTY, chartTimestamps, statisticsManager) {
        value = statisticsManager.calculateHourlyDistributionAsync(chartTimestamps)
    }

    return remember(dailyData, weeklyData, monthlyDailyData, yearlyData, weeklyComparison, hourlyDistribution) {
        GraphChartDatasets(
            dailyData = dailyData,
            weeklyData = weeklyData,
            monthlyDailyData = monthlyDailyData,
            yearlyData = yearlyData,
            weeklyComparison = weeklyComparison,
            hourlyDistribution = hourlyDistribution,
        )
    }
}

@Composable
private fun rememberYearMonthLabels(): List<String> {
    val jan = stringResource(R.string.month_jan_short)
    val feb = stringResource(R.string.month_feb_short)
    val mar = stringResource(R.string.month_mar_short)
    val apr = stringResource(R.string.month_apr_short)
    val may = stringResource(R.string.month_may_short)
    val jun = stringResource(R.string.month_jun_short)
    val jul = stringResource(R.string.month_jul_short)
    val aug = stringResource(R.string.month_aug_short)
    val sep = stringResource(R.string.month_sep_short)
    val oct = stringResource(R.string.month_oct_short)
    val nov = stringResource(R.string.month_nov_short)
    val dec = stringResource(R.string.month_dec_short)
    return remember(jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec) {
        listOf(jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
    }
}

@Composable
private fun GraphChartsOverlays(
    screenState: GraphScreenState,
    datasets: GraphChartDatasets,
    vibrationEnabled: Boolean,
    isSmokeFreeMode: Boolean,
) {
    when (val overlay = screenState.overlay) {
        is GraphOverlayState.DatePicker -> {
            AppDatePickerDialog(
                initialDateMillis = screenState.controls.dateMillisFor(overlay.period),
                onDateSelected = { screenState.onDatePicked(overlay.period, it) },
                onDismissRequest = screenState::dismissOverlay,
            )
        }
        GraphOverlayState.WeeklyComparison -> {
            val comparison = datasets.weeklyComparison
            if (comparison.thisWeekCount > 0 || comparison.lastWeekCount > 0) {
                val weeklyCal = remember(screenState.controls.weeklyDateMillis) {
                    Calendar.getInstance().apply { timeInMillis = screenState.controls.weeklyDateMillis }
                }
                WeeklyComparisonBottomSheet(
                    comparison = comparison,
                    weeklyDate = weeklyCal,
                    vibrationEnabled = vibrationEnabled,
                    isSmokeFreeMode = isSmokeFreeMode,
                    onDismissRequest = screenState::dismissOverlay,
                )
            }
        }
        GraphOverlayState.PeakHours -> {
            PeakSmokingHoursBottomSheet(
                distribution = datasets.hourlyDistribution,
                vibrationEnabled = vibrationEnabled,
                isSmokeFreeMode = isSmokeFreeMode,
                onDismissRequest = screenState::dismissOverlay,
            )
        }
        GraphOverlayState.None, GraphOverlayState.Support -> Unit
    }
}
