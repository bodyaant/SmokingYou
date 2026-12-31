package com.smokingtracker.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.R
import com.smokingtracker.StatisticsData
import com.smokingtracker.StatisticsManager
import com.smokingtracker.StatisticsViewModel
import com.smokingtracker.data.AppMode
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.SupportPromptPreferencesState
import com.smokingtracker.daysBetween
import com.smokingtracker.domain.support.SupportPromptPolicy
import com.smokingtracker.firstDayOfWeek
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.startOfWeek
import com.smokingtracker.toLocalDate
import com.smokingtracker.ui.components.SupportBottomSheet
import com.smokingtracker.ui.components.charts.ChartViewStyle
import com.smokingtracker.ui.designsystem.AppDatePickerDialog
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.graph.cards.GraphChartSection
import com.smokingtracker.ui.graph.cards.GraphKpiRow
import com.smokingtracker.ui.graph.cards.PeakSmokingHoursCard
import com.smokingtracker.ui.graph.cards.resolveSelectedSliceData
import com.smokingtracker.ui.graph.components.GraphPeriodControls
import com.smokingtracker.ui.graph.models.ChartPeriod
import com.smokingtracker.ui.graph.models.calculatePeriodMetrics
import com.smokingtracker.ui.graph.sheets.PeakSmokingHoursBottomSheet
import com.smokingtracker.ui.graph.sheets.WeeklyComparisonBottomSheet
import com.smokingtracker.ui.graph.triggers.TriggersTab
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.time.LocalDate
import java.util.Calendar
import com.smokingtracker.ui.navigation.LocalBottomBarClearance
import com.smokingtracker.ui.navigation.StatDetailKind

private val CalendarSaver: Saver<Calendar, Long> = Saver(
    save = { it.timeInMillis },
    restore = { Calendar.getInstance().apply { timeInMillis = it } }
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GraphScreen(
    viewModel: StatisticsViewModel = koinViewModel(),
    initialTarget: String? = null,
    onNavigateToSettings: (() -> Unit)? = null,
    onNavigateToBaseline: () -> Unit = {},
    onNavigateToTriggers: () -> Unit = {},
    onNavigateToStatDetail: (StatDetailKind) -> Unit = {},
) {
    val entries by viewModel.smokingEntries.collectAsStateWithLifecycle()
    val nonResistedEntities by viewModel.nonResistedEntities.collectAsStateWithLifecycle()
    val resistedEntries by viewModel.resistedEntries.collectAsStateWithLifecycle()
    val resistedTimestamps by viewModel.resistedTimestamps.collectAsStateWithLifecycle()
    val firstAppLaunchDate by viewModel.firstAppLaunchDate.collectAsStateWithLifecycle()
    val appMode by viewModel.appMode.collectAsStateWithLifecycle()
    val quitDateMillis by viewModel.quitDateMillis.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val savingsData by viewModel.savingsData.collectAsStateWithLifecycle()
    val baselineAnalytics by viewModel.baselineAnalytics.collectAsStateWithLifecycle()
    val smokingIntervals by viewModel.smokingIntervals.collectAsStateWithLifecycle()
    val resistedIntervals by viewModel.resistedIntervals.collectAsStateWithLifecycle()
    val dailyLimit by viewModel.dailyLimit.collectAsStateWithLifecycle()
    val packPrice by viewModel.packPrice.collectAsStateWithLifecycle()
    val packSize by viewModel.packSize.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val hasHistoricalBaseline by viewModel.hasHistoricalBaseline.collectAsStateWithLifecycle()
    val historicalStartDate by viewModel.historicalStartDate.collectAsStateWithLifecycle()
    val historicalDailyAvg by viewModel.historicalDailyAvg.collectAsStateWithLifecycle()
    val vibrationEnabled by viewModel.vibrationEnabled.collectAsStateWithLifecycle()
    val showLimitOnGraph by viewModel.showLimitOnGraph.collectAsStateWithLifecycle()
    val scrollTarget by viewModel.graphScrollTarget.collectAsStateWithLifecycle()
    val targetDateMillis by viewModel.graphTargetDateMillis.collectAsStateWithLifecycle()
    val savingsGoalTitle by viewModel.savingsGoalTitle.collectAsStateWithLifecycle()
    val savingsGoalAmount by viewModel.savingsGoalAmount.collectAsStateWithLifecycle()
    val supportPromptState by viewModel.supportPromptState.collectAsStateWithLifecycle()
    val activeLaunchDaysCount by viewModel.activeLaunchDaysCount.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.onAnalyticsTabVisited()
    }

    GraphScreenContent(
        entries = entries,
        resistedCount = resistedEntries.size,
        resistedTimestamps = resistedTimestamps,
        statsData = stats,
        savingsData = savingsData,
        baselineAnalyticsData = baselineAnalytics,
        smokingIntervals = smokingIntervals,
        resistedIntervals = resistedIntervals,
        appMode = appMode,
        quitDateMillis = quitDateMillis,
        trackingStartMillis = firstAppLaunchDate,
        triggerEntities = nonResistedEntities,
        resistedEntities = resistedEntries,
        dailyLimit = dailyLimit,
        showLimitOnGraph = showLimitOnGraph,
        packPrice = packPrice,
        packSize = packSize,
        currency = currency,
        vibrationEnabled = vibrationEnabled,
        savingsGoalTitle = savingsGoalTitle,
        savingsGoalAmount = savingsGoalAmount,
        scrollTarget = scrollTarget,
        targetDateMillis = targetDateMillis,
        onClearScrollTarget = { viewModel.clearGraphScrollTarget() },
        hasHistoricalBaseline = hasHistoricalBaseline,
        historicalStartDate = historicalStartDate,
        historicalDailyAvg = historicalDailyAvg,
        onNavigateToSettings = onNavigateToSettings,
        onNavigateToBaseline = onNavigateToBaseline,
        onNavigateToTriggers = onNavigateToTriggers,
        onNavigateToStatDetail = onNavigateToStatDetail,
        supportPromptState = supportPromptState,
        activeLaunchDaysCount = activeLaunchDaysCount,
        onDismissSupportBanner = viewModel::snoozeSupportPrompt,
        onSupportEngaged = viewModel::optOutSupportPrompt,
        onTimeTick = viewModel::refreshTimeMetrics,
        statisticsManager = viewModel.statisticsManager
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GraphScreenContent(
    entries: List<Long>,
    resistedCount: Int = 0,
    resistedTimestamps: List<Long> = emptyList(),
    statsData: StatisticsData? = null,
    savingsData: StatisticsManager.SavingsData? = null,
    baselineAnalyticsData: StatisticsManager.SmokingBaselineAnalytics? = null,
    smokingIntervals: StatisticsManager.SmokingIntervalData? = null,
    resistedIntervals: StatisticsManager.SmokingIntervalData = StatisticsManager.SmokingIntervalData.EMPTY,
    appMode: AppMode = AppMode.TRACKING,
    quitDateMillis: Long = 0L,
    trackingStartMillis: Long? = null,
    triggerEntities: List<SmokingEntryEntity> = emptyList(),
    resistedEntities: List<SmokingEntryEntity> = emptyList(),
    dailyLimit: Int = 0,
    showLimitOnGraph: Boolean = true,
    packPrice: Float = 0f,
    packSize: Int = 20,
    currency: String = "",
    vibrationEnabled: Boolean = true,
    savingsGoalTitle: String = "",
    savingsGoalAmount: Float = 0f,
    scrollTarget: String? = null,
    targetDateMillis: Long? = null,
    onClearScrollTarget: () -> Unit = {},
    hasHistoricalBaseline: Boolean = false,
    historicalStartDate: Long = 0L,
    historicalDailyAvg: Int = 0,
    onNavigateToSettings: (() -> Unit)? = null,
    onNavigateToBaseline: () -> Unit = {},
    onNavigateToTriggers: () -> Unit = {},
    onNavigateToStatDetail: (StatDetailKind) -> Unit = {},
    supportPromptState: SupportPromptPreferencesState = SupportPromptPreferencesState(),
    activeLaunchDaysCount: Int = 0,
    onDismissSupportBanner: () -> Unit = {},
    onSupportEngaged: () -> Unit = {},
    onTimeTick: (Long) -> Unit = {},
    statisticsManager: StatisticsManager = koinInject()
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val isInspectionMode = LocalInspectionMode.current
    val locale = LocalLocale.current.platformLocale
    val weekStartDay = remember(locale) { firstDayOfWeek(locale) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val is24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }
    var showSupportSheet by rememberSaveable { mutableStateOf(false) }

    var clockTick by remember { mutableIntStateOf(0) }
    var wasPaused by remember { mutableStateOf(false) }
    if (!isInspectionMode) {
        LifecycleResumeEffect(Unit) {
            onTimeTick(System.currentTimeMillis())
            if (wasPaused) {
                wasPaused = false
                clockTick++
            }
            onPauseOrDispose {
                wasPaused = true
            }
        }
        LaunchedEffect(Unit) {
            while (true) {
                delay(60_000L)
                onTimeTick(System.currentTimeMillis())
                clockTick++
            }
        }
    }

    val nowMillis = remember(clockTick, entries, resistedTimestamps, triggerEntities, resistedEntities) {
        System.currentTimeMillis()
    }
    val today = remember(nowMillis) { Calendar.getInstance().apply { timeInMillis = nowMillis } }
    val todayLocalDate = remember(today) { toLocalDate(today.timeInMillis, today.timeZone.toZoneId()) }

    val isSmokeFreeMode = appMode == AppMode.SMOKE_FREE
    val nonFutureEntries = remember(entries, nowMillis) { entries.filter { it in 1L..nowMillis } }
    val nonFutureResisted = remember(resistedTimestamps, nowMillis) { resistedTimestamps.filter { it in 1L..nowMillis } }
    val nonFutureTriggerEntities = remember(triggerEntities, nowMillis) { triggerEntities.filter { it.timestamp in 1L..nowMillis } }
    val nonFutureResistedEntities = remember(resistedEntities, nowMillis) { resistedEntities.filter { it.timestamp in 1L..nowMillis } }
    val chartTimestamps = if (isSmokeFreeMode) nonFutureResisted else nonFutureEntries

    val firstTrackedDate = remember(
        nonFutureEntries, nonFutureResisted, isSmokeFreeMode,
        quitDateMillis, trackingStartMillis, todayLocalDate, nowMillis,
    ) {
        val zoneId = today.timeZone.toZoneId()
        val earliestActivity = if (isSmokeFreeMode) {
            listOfNotNull(
                quitDateMillis.takeIf { it in 1L..nowMillis },
                nonFutureEntries.minOrNull(),
                nonFutureResisted.minOrNull(),
                trackingStartMillis?.takeIf { it in 1L..nowMillis },
            ).minOrNull()
        } else {
            listOfNotNull(
                nonFutureEntries.minOrNull(),
                nonFutureResisted.minOrNull(),
            ).minOrNull()
        }
        earliestActivity?.let { ts ->
            val d = toLocalDate(ts, zoneId)
            if (d.isAfter(todayLocalDate)) todayLocalDate else d
        }
    }

    val computedBaselineAnalytics by produceState<StatisticsManager.SmokingBaselineAnalytics?>(
        initialValue = baselineAnalyticsData,
        baselineAnalyticsData,
        hasHistoricalBaseline,
        historicalStartDate,
        historicalDailyAvg,
        packPrice,
        packSize,
        nonFutureEntries,
        nonFutureResisted,
        trackingStartMillis,
        appMode,
        quitDateMillis,
        clockTick,
        statisticsManager
    ) {
        value = baselineAnalyticsData ?: if (hasHistoricalBaseline) {
            statisticsManager.calculateBaselineAnalyticsAsync(
                startDate = historicalStartDate,
                dailyAvg = historicalDailyAvg,
                packPrice = packPrice,
                packSize = packSize,
                entries = nonFutureEntries,
                resistedEntries = nonFutureResisted,
                trackingStartMillis = trackingStartMillis,
                nowMillis = nowMillis,
                appMode = appMode,
                quitDateMillis = quitDateMillis
            )
        } else null
    }
    val baselineAnalytics = baselineAnalyticsData ?: computedBaselineAnalytics

    var selectedPeriod by rememberSaveable { mutableStateOf(ChartPeriod.WEEK) }
    var preferredChartStyle by rememberSaveable { mutableStateOf(ChartViewStyle.BARS) }
    var isCalendarMode by rememberSaveable { mutableStateOf(false) }
    var selectedIndex by rememberSaveable(selectedPeriod) { mutableStateOf<Int?>(null) }

    var dailyDate by rememberSaveable(stateSaver = CalendarSaver) { mutableStateOf(Calendar.getInstance()) }
    var weeklyDate by rememberSaveable(stateSaver = CalendarSaver) { mutableStateOf(Calendar.getInstance()) }
    var monthlyDate by rememberSaveable(stateSaver = CalendarSaver) { mutableStateOf(Calendar.getInstance()) }
    var yearlyDate by rememberSaveable(stateSaver = CalendarSaver) { mutableStateOf(Calendar.getInstance()) }

    LaunchedEffect(scrollTarget, targetDateMillis) {
        if (scrollTarget != null) {
            pagerState.animateScrollToPage(0)
            selectedIndex = null
            val resolvedTargetCal = targetDateMillis?.takeIf { it > 0L }?.let { millis ->
                Calendar.getInstance().apply { timeInMillis = millis }
            }
            when (scrollTarget) {
                "daily" -> {
                    selectedPeriod = ChartPeriod.DAY
                    resolvedTargetCal?.let { dailyDate = it }
                }
                "weekly" -> {
                    selectedPeriod = ChartPeriod.WEEK
                    resolvedTargetCal?.let { weeklyDate = it }
                }
                "monthly" -> {
                    selectedPeriod = ChartPeriod.MONTH
                    resolvedTargetCal?.let { monthlyDate = it }
                }
                "yearly" -> {
                    selectedPeriod = ChartPeriod.YEAR
                    resolvedTargetCal?.let { yearlyDate = it }
                }
            }
            listState.animateScrollToItem(0)
            onClearScrollTarget()
        }
    }

    val dailyData by produceState(
        initialValue = StatisticsManager.EMPTY_DAILY_DATA,
        chartTimestamps,
        dailyDate,
        statisticsManager
    ) {
        value = statisticsManager.generateDailyDataAsync(chartTimestamps, dailyDate)
    }
    val weeklyData by produceState(
        initialValue = StatisticsManager.EMPTY_WEEKLY_DATA,
        chartTimestamps,
        weeklyDate,
        weekStartDay,
        statisticsManager
    ) {
        value = statisticsManager.generateWeeklyDataAsync(chartTimestamps, weeklyDate, weekStartDay)
    }
    val monthlyData by produceState(
        initialValue = StatisticsManager.EMPTY_MONTHLY_CHUNKS,
        chartTimestamps,
        monthlyDate,
        statisticsManager
    ) {
        value = statisticsManager.generateMonthlyDataAsync(chartTimestamps, monthlyDate)
    }
    val monthlyDailyData by produceState(
        initialValue = List(30) { 0 },
        chartTimestamps,
        monthlyDate,
        statisticsManager
    ) {
        value = statisticsManager.generateMonthlyDailyDataAsync(chartTimestamps, monthlyDate)
    }
    val yearlyData by produceState(
        initialValue = StatisticsManager.EMPTY_YEARLY_DATA,
        chartTimestamps,
        yearlyDate,
        statisticsManager
    ) {
        value = statisticsManager.generateYearlyDataAsync(chartTimestamps, yearlyDate)
    }


    var activeDatePickerTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val weeklyComparison by produceState(
        initialValue = StatisticsManager.WeeklyComparisonData.EMPTY,
        chartTimestamps,
        weeklyDate,
        weekStartDay,
        clockTick,
        statisticsManager
    ) {
        value = statisticsManager.calculateWeeklyComparisonAsync(
            entries = chartTimestamps,
            referenceDate = weeklyDate,
            now = today,
            firstDayOfWeek = weekStartDay
        )
    }
    var showWeeklyComparisonSheet by rememberSaveable { mutableStateOf(false) }
    val hourlyDistribution by produceState(
        initialValue = StatisticsManager.HourlyDistributionData.EMPTY,
        chartTimestamps,
        statisticsManager
    ) {
        value = statisticsManager.calculateHourlyDistributionAsync(chartTimestamps)
    }
    var showPeakHoursSheet by rememberSaveable { mutableStateOf(false) }

    activeDatePickerTarget?.let { target ->
        val targetCalendar = when (target) {
            "daily" -> dailyDate
            "weekly" -> weeklyDate
            "monthly" -> monthlyDate
            else -> yearlyDate
        }
        AppDatePickerDialog(
            initialDateMillis = targetCalendar.timeInMillis,
            onDateSelected = { selectedMillis ->
                val resolvedMillis = resolveQuitTimestampFromPickerMillis(
                    utcPickerMillis = selectedMillis,
                    preserveNowIfToday = true,
                )
                val cal = Calendar.getInstance().apply { timeInMillis = resolvedMillis }
                selectedIndex = null
                when (target) {
                    "daily" -> dailyDate = cal
                    "weekly" -> weeklyDate = cal
                    "monthly" -> monthlyDate = cal
                    "yearly" -> yearlyDate = cal
                }
            },
            onDismissRequest = { activeDatePickerTarget = null },
        )
    }

    if (showWeeklyComparisonSheet && (weeklyComparison.thisWeekCount > 0 || weeklyComparison.lastWeekCount > 0)) {
        WeeklyComparisonBottomSheet(
            comparison = weeklyComparison,
            weeklyDate = weeklyDate,
            vibrationEnabled = vibrationEnabled,
            isSmokeFreeMode = isSmokeFreeMode,
            onDismissRequest = { showWeeklyComparisonSheet = false }
        )
    }

    if (showPeakHoursSheet) {
        PeakSmokingHoursBottomSheet(
            distribution = hourlyDistribution,
            vibrationEnabled = vibrationEnabled,
            isSmokeFreeMode = isSmokeFreeMode,
            onDismissRequest = { showPeakHoursSheet = false }
        )
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // Outer Scaffold in Navigation.kt already applies system insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Column {
                AppTopAppBar(
                    title = stringResource(R.string.analytics_title),
                    scrollBehavior = scrollBehavior,
                )
                val tabs = listOf(R.string.tab_graphs, R.string.settings_statistics, R.string.tab_triggers)
                SegmentedSelector(
                    options = tabs.indices.toList(),
                    selected = pagerState.currentPage,
                    onSelect = { coroutineScope.launch { pagerState.animateScrollToPage(it) } },
                    label = { stringResource(tabs[it]) },
                    vibrationEnabled = vibrationEnabled,
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)
                )
            }
        }
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
        ) { page ->
            when (page) {
                0 -> {
                    val dailyStr = remember(dailyDate, locale) {
                        LocalizedDateTimeFormatter.formatFullDate(dailyDate.timeInMillis, locale, dailyDate.timeZone.toZoneId())
                    }
                    val canGoNextDaily = remember(dailyDate, todayLocalDate) {
                        toLocalDate(dailyDate.timeInMillis, dailyDate.timeZone.toZoneId()).isBefore(todayLocalDate)
                    }

                    val weeklyStr = remember(weeklyDate, locale, weekStartDay) {
                        val zoneId = weeklyDate.timeZone.toZoneId()
                        val weekStartDate = startOfWeek(toLocalDate(weeklyDate.timeInMillis, zoneId), weekStartDay)
                        val weekEndDate = weekStartDate.plusDays(6)
                        "${LocalizedDateTimeFormatter.formatShortDayMonth(weekStartDate, locale)} - ${LocalizedDateTimeFormatter.formatShortDayMonth(weekEndDate, locale)}"
                    }
                    val canGoNextWeekly = remember(weeklyDate, todayLocalDate, weekStartDay) {
                        val selectedWeekStart = startOfWeek(
                            toLocalDate(weeklyDate.timeInMillis, weeklyDate.timeZone.toZoneId()),
                            weekStartDay
                        )
                        val currentWeekStart = startOfWeek(todayLocalDate, weekStartDay)
                        selectedWeekStart.isBefore(currentWeekStart)
                    }

                    val monthlyStr = remember(monthlyDate, locale) {
                        LocalizedDateTimeFormatter.formatMonthYear(monthlyDate.timeInMillis, locale, monthlyDate.timeZone.toZoneId())
                    }
                    val canGoNextMonthly = remember(monthlyDate, todayLocalDate) {
                        val selectedMonth = toLocalDate(monthlyDate.timeInMillis, monthlyDate.timeZone.toZoneId()).withDayOfMonth(1)
                        val currentMonth = todayLocalDate.withDayOfMonth(1)
                        selectedMonth.isBefore(currentMonth)
                    }

                    val yearlyStr = remember(yearlyDate, locale) {
                        LocalizedDateTimeFormatter.formatYear(yearlyDate.timeInMillis, locale, yearlyDate.timeZone.toZoneId())
                    }
                    val canGoNextYearly = remember(yearlyDate, todayLocalDate) {
                        toLocalDate(yearlyDate.timeInMillis, yearlyDate.timeZone.toZoneId()).year < todayLocalDate.year
                    }

                    val monthJan = stringResource(R.string.month_jan_short)
                    val monthFeb = stringResource(R.string.month_feb_short)
                    val monthMar = stringResource(R.string.month_mar_short)
                    val monthApr = stringResource(R.string.month_apr_short)
                    val monthMay = stringResource(R.string.month_may_short)
                    val monthJun = stringResource(R.string.month_jun_short)
                    val monthJul = stringResource(R.string.month_jul_short)
                    val monthAug = stringResource(R.string.month_aug_short)
                    val monthSep = stringResource(R.string.month_sep_short)
                    val monthOct = stringResource(R.string.month_oct_short)
                    val monthNov = stringResource(R.string.month_nov_short)
                    val monthDec = stringResource(R.string.month_dec_short)
                    val yearMonthLabels = remember(
                        monthJan, monthFeb, monthMar, monthApr, monthMay, monthJun,
                        monthJul, monthAug, monthSep, monthOct, monthNov, monthDec,
                    ) {
                        listOf(
                            monthJan, monthFeb, monthMar, monthApr, monthMay, monthJun,
                            monthJul, monthAug, monthSep, monthOct, monthNov, monthDec,
                        )
                    }

                    val currentData = when (selectedPeriod) {
                        ChartPeriod.DAY -> dailyData
                        ChartPeriod.WEEK -> weeklyData
                        ChartPeriod.MONTH -> monthlyDailyData
                        ChartPeriod.YEAR -> yearlyData
                    }
                    val currentDateStr = when (selectedPeriod) {
                        ChartPeriod.DAY -> dailyStr
                        ChartPeriod.WEEK -> weeklyStr
                        ChartPeriod.MONTH -> monthlyStr
                        ChartPeriod.YEAR -> yearlyStr
                    }
                    val canGoNext = when (selectedPeriod) {
                        ChartPeriod.DAY -> canGoNextDaily
                        ChartPeriod.WEEK -> canGoNextWeekly
                        ChartPeriod.MONTH -> canGoNextMonthly
                        ChartPeriod.YEAR -> canGoNextYearly
                    }
                    val periodDate = when (selectedPeriod) {
                        ChartPeriod.DAY -> dailyDate
                        ChartPeriod.WEEK -> weeklyDate
                        ChartPeriod.MONTH -> monthlyDate
                        ChartPeriod.YEAR -> yearlyDate
                    }

                    val hasDailyLimit = !isSmokeFreeMode && dailyLimit > 0 &&
                        (selectedPeriod == ChartPeriod.WEEK || selectedPeriod == ChartPeriod.MONTH)
                    val showLimitLine = hasDailyLimit && showLimitOnGraph

                    val todayIndex = remember(selectedPeriod, dailyDate, weeklyDate, monthlyDate, yearlyDate, today, todayLocalDate, weekStartDay) {
                        when (selectedPeriod) {
                            ChartPeriod.DAY -> {
                                if (toLocalDate(dailyDate.timeInMillis, dailyDate.timeZone.toZoneId()) == todayLocalDate) {
                                    today.get(Calendar.HOUR_OF_DAY)
                                } else null
                            }
                            ChartPeriod.WEEK -> {
                                val weekStart = startOfWeek(
                                    toLocalDate(weeklyDate.timeInMillis, weeklyDate.timeZone.toZoneId()),
                                    weekStartDay
                                )
                                if (!todayLocalDate.isBefore(weekStart) && !todayLocalDate.isAfter(weekStart.plusDays(6))) {
                                    daysBetween(weekStart, todayLocalDate).toInt()
                                } else null
                            }
                            ChartPeriod.MONTH -> {
                                val selectedMonthDate = toLocalDate(monthlyDate.timeInMillis, monthlyDate.timeZone.toZoneId())
                                if (selectedMonthDate.year == todayLocalDate.year &&
                                    selectedMonthDate.month == todayLocalDate.month
                                ) todayLocalDate.dayOfMonth - 1 else null
                            }
                            ChartPeriod.YEAR -> {
                                val selectedYear = toLocalDate(yearlyDate.timeInMillis, yearlyDate.timeZone.toZoneId()).year
                                if (selectedYear == todayLocalDate.year) {
                                    todayLocalDate.monthValue - 1
                                } else null
                            }
                        }
                    }

                    val firstTrackedIndexInPeriod = remember(
                        selectedPeriod, firstTrackedDate, weeklyDate, monthlyDate, yearlyDate, currentData.size, weekStartDay
                    ) {
                        val firstDate = firstTrackedDate ?: return@remember 0
                        when (selectedPeriod) {
                            ChartPeriod.DAY -> 0
                            ChartPeriod.WEEK -> {
                                val weekStart = startOfWeek(
                                    toLocalDate(weeklyDate.timeInMillis, weeklyDate.timeZone.toZoneId()),
                                    weekStartDay
                                )
                                val weekEnd = weekStart.plusDays(6)
                                when {
                                    weekEnd.isBefore(firstDate) -> currentData.size
                                    firstDate.isAfter(weekStart) -> daysBetween(weekStart, firstDate).toInt().coerceIn(0, currentData.size)
                                    else -> 0
                                }
                            }
                            ChartPeriod.MONTH -> {
                                val monthDate = toLocalDate(monthlyDate.timeInMillis, monthlyDate.timeZone.toZoneId()).withDayOfMonth(1)
                                val monthEnd = monthDate.withDayOfMonth(monthDate.lengthOfMonth())
                                when {
                                    monthEnd.isBefore(firstDate) -> currentData.size
                                    firstDate.year == monthDate.year && firstDate.month == monthDate.month ->
                                        (firstDate.dayOfMonth - 1).coerceIn(0, currentData.size)
                                    else -> 0
                                }
                            }
                            ChartPeriod.YEAR -> {
                                val selectedYear = toLocalDate(yearlyDate.timeInMillis, yearlyDate.timeZone.toZoneId()).year
                                when {
                                    selectedYear < firstDate.year -> currentData.size
                                    selectedYear == firstDate.year -> (firstDate.monthValue - 1).coerceIn(0, currentData.size)
                                    else -> 0
                                }
                            }
                        }
                    }

                    val cleanDayIndices = remember(
                        currentData, selectedPeriod, todayIndex, firstTrackedDate, firstTrackedIndexInPeriod,
                        weeklyDate, monthlyDate, todayLocalDate, weekStartDay, isSmokeFreeMode,
                    ) {
                        if (!isSmokeFreeMode && firstTrackedDate != null &&
                            (selectedPeriod == ChartPeriod.WEEK || selectedPeriod == ChartPeriod.MONTH)
                        ) {
                            val weekStart = startOfWeek(
                                toLocalDate(weeklyDate.timeInMillis, weeklyDate.timeZone.toZoneId()),
                                weekStartDay
                            )
                            val monthStart = toLocalDate(monthlyDate.timeInMillis, monthlyDate.timeZone.toZoneId()).withDayOfMonth(1)
                            currentData.indices.filter { idx ->
                                val afterStart = idx >= firstTrackedIndexInPeriod
                                val isZero = currentData[idx] == 0
                                val sliceDate = if (selectedPeriod == ChartPeriod.WEEK) {
                                    weekStart.plusDays(idx.toLong())
                                } else {
                                    monthStart.plusDays(idx.toLong())
                                }
                                val notFuture = if (todayIndex != null) {
                                    idx <= todayIndex
                                } else {
                                    sliceDate.isBefore(todayLocalDate)
                                }
                                afterStart && isZero && notFuture
                            }.toSet()
                        } else {
                            emptySet()
                        }
                    }

                    val xAxisLabels = remember(selectedPeriod, weeklyDate, monthlyDailyData.size, locale, yearMonthLabels, weekStartDay, is24Hour) {
                        when (selectedPeriod) {
                            ChartPeriod.DAY -> (0..23).map { LocalizedDateTimeFormatter.formatHourTick(it, locale, is24Hour) }
                            ChartPeriod.WEEK -> {
                                val zoneId = weeklyDate.timeZone.toZoneId()
                                val weekStart = startOfWeek(toLocalDate(weeklyDate.timeInMillis, zoneId), weekStartDay)
                                (0..6).map { offset ->
                                    LocalizedDateTimeFormatter.formatShortWeekday(weekStart.plusDays(offset.toLong()), locale)
                                }
                            }
                            ChartPeriod.MONTH -> {
                                val daysInMonth = monthlyDailyData.size.coerceAtLeast(1)
                                (1..daysInMonth).map { "$it" }
                            }
                            ChartPeriod.YEAR -> yearMonthLabels
                        }
                    }

                    val tooltipFormatter: (Int) -> String = remember(
                        selectedPeriod, dailyDate, weeklyDate, monthlyDate, yearlyDate, locale, weekStartDay, is24Hour,
                    ) {
                        { index ->
                            when (selectedPeriod) {
                                ChartPeriod.DAY -> {
                                    LocalizedDateTimeFormatter.formatHourRange(index, index + 1, locale, is24Hour)
                                }
                                ChartPeriod.WEEK -> {
                                    val zoneId = weeklyDate.timeZone.toZoneId()
                                    val dayDate = startOfWeek(toLocalDate(weeklyDate.timeInMillis, zoneId), weekStartDay).plusDays(index.toLong())
                                    LocalizedDateTimeFormatter.formatWeekdayDayMonth(dayDate, locale)
                                }
                                ChartPeriod.MONTH -> {
                                    val cal = monthlyDate.clone() as Calendar
                                    cal.set(Calendar.DAY_OF_MONTH, index + 1)
                                    LocalizedDateTimeFormatter.formatLongDayMonth(cal.timeInMillis, locale, cal.timeZone.toZoneId())
                                }
                                ChartPeriod.YEAR -> {
                                    val cal = yearlyDate.clone() as Calendar
                                    cal.set(Calendar.DAY_OF_MONTH, 1)
                                    cal.set(Calendar.MONTH, index)
                                    LocalizedDateTimeFormatter.formatMonthYear(cal.timeInMillis, locale, cal.timeZone.toZoneId())
                                }
                            }
                        }
                    }

                    val effectiveSelection = selectedIndex?.takeIf {
                        it in currentData.indices && (todayIndex == null || it <= todayIndex)
                    }

                    val selectedDayDetail = remember(
                        effectiveSelection, todayIndex, selectedPeriod, currentData,
                        nonFutureTriggerEntities, nonFutureResistedEntities, periodDate, packPrice, packSize, isSmokeFreeMode, weekStartDay,
                    ) {
                        resolveSelectedSliceData(
                            selectedIndex = effectiveSelection,
                            todayIndex = todayIndex,
                            selectedPeriod = selectedPeriod,
                            currentData = currentData,
                            triggerEntities = if (isSmokeFreeMode) nonFutureResistedEntities else nonFutureTriggerEntities,
                            periodDate = periodDate,
                            packPrice = packPrice,
                            packSize = packSize,
                            tooltipFormatter = tooltipFormatter,
                            isSmokeFreeMode = isSmokeFreeMode,
                            firstDayOfWeek = weekStartDay,
                        )
                    }

                    val periodMetrics = remember(currentData, todayIndex, dailyLimit, firstTrackedIndexInPeriod) {
                        calculatePeriodMetrics(
                            dataPoints = currentData,
                            todayIndex = todayIndex,
                            dailyLimit = dailyLimit,
                            startIndex = firstTrackedIndexInPeriod,
                        )
                    }

                    val effectiveChartStyle = if (selectedPeriod == ChartPeriod.MONTH && isCalendarMode) {
                        ChartViewStyle.CALENDAR
                    } else {
                        preferredChartStyle
                    }

                    val isCurrentMonth = monthlyDate.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                        monthlyDate.get(Calendar.MONTH) == today.get(Calendar.MONTH)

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
                                onPeriodSelected = {
                                    selectedIndex = null
                                    selectedPeriod = it
                                },
                                currentDateStr = currentDateStr,
                                canGoNext = canGoNext,
                                onPrevious = {
                                    selectedIndex = null
                                    when (selectedPeriod) {
                                        ChartPeriod.DAY -> dailyDate = dailyDate.clone().apply { (this as Calendar).add(Calendar.DAY_OF_YEAR, -1) } as Calendar
                                        ChartPeriod.WEEK -> weeklyDate = weeklyDate.clone().apply { (this as Calendar).add(Calendar.DAY_OF_YEAR, -7) } as Calendar
                                        ChartPeriod.MONTH -> monthlyDate = monthlyDate.clone().apply { (this as Calendar).add(Calendar.MONTH, -1) } as Calendar
                                        ChartPeriod.YEAR -> yearlyDate = yearlyDate.clone().apply { (this as Calendar).add(Calendar.YEAR, -1) } as Calendar
                                    }
                                },
                                onNext = {
                                    selectedIndex = null
                                    when (selectedPeriod) {
                                        ChartPeriod.DAY -> dailyDate = dailyDate.clone().apply { (this as Calendar).add(Calendar.DAY_OF_YEAR, 1) } as Calendar
                                        ChartPeriod.WEEK -> weeklyDate = weeklyDate.clone().apply { (this as Calendar).add(Calendar.DAY_OF_YEAR, 7) } as Calendar
                                        ChartPeriod.MONTH -> monthlyDate = monthlyDate.clone().apply { (this as Calendar).add(Calendar.MONTH, 1) } as Calendar
                                        ChartPeriod.YEAR -> yearlyDate = yearlyDate.clone().apply { (this as Calendar).add(Calendar.YEAR, 1) } as Calendar
                                    }
                                },
                                onDateClick = {
                                    activeDatePickerTarget = when (selectedPeriod) {
                                        ChartPeriod.DAY -> "daily"
                                        ChartPeriod.WEEK -> "weekly"
                                        ChartPeriod.MONTH -> "monthly"
                                        ChartPeriod.YEAR -> "yearly"
                                    }
                                },
                                onJumpToday = {
                                    selectedIndex = null
                                    val now = Calendar.getInstance()
                                    when (selectedPeriod) {
                                        ChartPeriod.DAY -> dailyDate = now
                                        ChartPeriod.WEEK -> weeklyDate = now
                                        ChartPeriod.MONTH -> monthlyDate = now
                                        ChartPeriod.YEAR -> yearlyDate = now
                                    }
                                },
                                vibrationEnabled = vibrationEnabled,
                            )
                        }

                        item(key = "graph_chart_group") {
                            GraphChartSection(
                                selectedPeriod = selectedPeriod,
                                currentData = currentData,
                                totalCount = periodMetrics.totalCount,
                                todayIndex = todayIndex,
                                cleanDayIndices = cleanDayIndices,
                                xAxisLabels = xAxisLabels,
                                selectedIndex = effectiveSelection,
                                onSelectIndex = { selectedIndex = it },
                                chartViewStyle = effectiveChartStyle,
                                onChartStyleSelected = { style ->
                                    selectedIndex = null
                                    if (style == ChartViewStyle.CALENDAR) {
                                        isCalendarMode = true
                                    } else {
                                        isCalendarMode = false
                                        preferredChartStyle = style
                                    }
                                },
                                monthlyYear = monthlyDate.get(Calendar.YEAR),
                                monthlyMonth = monthlyDate.get(Calendar.MONTH) + 1,
                                monthlyTodayDay = if (isCurrentMonth) today.get(Calendar.DAY_OF_MONTH) else null,
                                dailyLimit = dailyLimit,
                                isLimitApplicable = hasDailyLimit,
                                isSmokeFreeMode = isSmokeFreeMode,
                                vibrationEnabled = vibrationEnabled,
                                tooltipFormatter = tooltipFormatter,
                                selectedDayDetail = selectedDayDetail,
                                currency = currency,
                                weeklyComparison = weeklyComparison,
                                onShowWeeklyComparison = { showWeeklyComparisonSheet = true },
                                hourlyDistribution = hourlyDistribution,
                                onShowPeakHours = { showPeakHoursSheet = true },
                                hasDailyLimit = hasDailyLimit,
                                showLimitLine = showLimitLine,
                                firstTrackedDate = firstTrackedDate,
                                todayDate = todayLocalDate,
                            )
                        }

                        item(key = "graph_kpi_row") {
                            GraphKpiRow(
                                metrics = periodMetrics,
                                isLimitApplicable = hasDailyLimit,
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
                                    distribution = hourlyDistribution,
                                    vibrationEnabled = vibrationEnabled,
                                    isSmokeFreeMode = isSmokeFreeMode,
                                    onClick = { showPeakHoursSheet = true },
                                )
                            }
                        }
                    }
                }
                1 -> {
                    val computedStats by produceState(
                        initialValue = statsData ?: StatisticsData.EMPTY,
                        statsData,
                        entries,
                        trackingStartMillis,
                        appMode,
                        quitDateMillis,
                        statisticsManager
                    ) {
                        value = statsData ?: statisticsManager.calculateStatsAsync(
                            entries = entries,
                            trackingStartMillis = trackingStartMillis,
                            appMode = appMode,
                            quitDateMillis = quitDateMillis
                        )
                    }
                    val stats = statsData ?: computedStats
                    if (!isSmokeFreeMode && entries.isEmpty() && resistedCount == 0 && !hasHistoricalBaseline && baselineAnalytics == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = Spacing.xxl,
                                    end = Spacing.xxl,
                                    top = Spacing.xxl,
                                    bottom = LocalBottomBarClearance.current + Spacing.lg
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    shape = MaterialShapes.Cookie9Sided.toShape(),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Analytics,
                                            contentDescription = null,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(Spacing.md))
                                Text(
                                    text = stringResource(R.string.stats_no_data),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Spacer(modifier = Modifier.height(Spacing.xs))
                                Text(
                                    text = stringResource(R.string.stats_no_data_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        val totalSaved = savingsData?.totalMoneySaved ?: 0f
                        val showStatsSupportBanner = remember(
                            supportPromptState,
                            activeLaunchDaysCount,
                            totalSaved,
                            packPrice,
                            nowMillis,
                        ) {
                            SupportPromptPolicy.shouldShowStatisticsBanner(
                                prefs = supportPromptState,
                                activeDays = activeLaunchDaysCount,
                                totalMoneySaved = totalSaved,
                                packPrice = packPrice,
                                nowMillis = nowMillis,
                            )
                        }
                        StatisticsList(
                            stats = stats,
                            entries = nonFutureEntries,
                            resistedCount = nonFutureResisted.size,
                            resistedTimestamps = nonFutureResisted,
                            trackingStartMillis = trackingStartMillis,
                            dailyLimit = dailyLimit,
                            packPrice = packPrice,
                            packSize = packSize,
                            currency = currency,
                            baselineAnalytics = baselineAnalytics,
                            hasHistoricalBaseline = hasHistoricalBaseline,
                            historicalDailyAvg = historicalDailyAvg,
                            appMode = appMode,
                            quitDateMillis = quitDateMillis,
                            savingsGoalTitle = savingsGoalTitle,
                            savingsGoalAmount = savingsGoalAmount,
                            savingsData = savingsData,
                            intervalData = if (isSmokeFreeMode) resistedIntervals else smokingIntervals,
                            onOpenBaselineSettings = onNavigateToBaseline,
                            onOpenStatDetail = onNavigateToStatDetail,
                            onNavigateToSettings = onNavigateToSettings,
                            showSupportBanner = showStatsSupportBanner,
                            onOpenSupport = { showSupportSheet = true },
                            onDismissSupportBanner = onDismissSupportBanner,
                            statisticsManager = statisticsManager
                        )
                    }
                }
                2 -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        TriggersTab(
                            triggerEntities = if (isSmokeFreeMode) resistedEntities else triggerEntities,
                            onOpenTriggerManagement = onNavigateToTriggers,
                            vibrationEnabled = vibrationEnabled,
                            isSmokeFreeMode = isSmokeFreeMode,
                            nowMillis = nowMillis,
                        )
                    }
                }
            }
        }
    }

    if (showSupportSheet) {
        SupportBottomSheet(
            onDismissRequest = { showSupportSheet = false },
            vibrationEnabled = vibrationEnabled,
            onSupportEngaged = onSupportEngaged,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun GraphScreenPreview() {
    MaterialTheme {
        GraphScreenContent(entries = emptyList())
    }
}
