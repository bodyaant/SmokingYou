package com.smokingtracker.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.StatisticsViewModel
import com.smokingtracker.data.AppMode
import com.smokingtracker.toLocalDate
import com.smokingtracker.ui.components.SupportBottomSheet
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.graph.models.GraphFilteredSnapshot
import com.smokingtracker.ui.graph.models.GraphOverlayState
import com.smokingtracker.ui.graph.models.GraphScreenCallbacks
import com.smokingtracker.ui.graph.rememberGraphScreenState
import com.smokingtracker.ui.graph.tabs.GraphChartsTab
import com.smokingtracker.ui.graph.tabs.GraphStatisticsTab
import com.smokingtracker.ui.graph.triggers.TriggersTab
import com.smokingtracker.ui.navigation.StatDetailKind
import com.smokingtracker.ui.statistics.models.GraphScrollRequest
import com.smokingtracker.ui.statistics.models.StatisticsUiState
import com.smokingtracker.ui.theme.Spacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GraphScreen(
    viewModel: StatisticsViewModel = koinViewModel(),
    @Suppress("UNUSED_PARAMETER") initialTarget: String? = null,
    onNavigateToSettings: (() -> Unit)? = null,
    onNavigateToBaseline: () -> Unit = {},
    onNavigateToTriggers: () -> Unit = {},
    onNavigateToStatDetail: (StatDetailKind) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollRequest by viewModel.graphScrollRequest.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.onAnalyticsTabVisited()
    }

    val callbacks = remember(
        viewModel,
        onNavigateToSettings,
        onNavigateToBaseline,
        onNavigateToTriggers,
        onNavigateToStatDetail,
    ) {
        GraphScreenCallbacks(
            onClearScrollTarget = viewModel::clearGraphScrollTarget,
            onNavigateToSettings = onNavigateToSettings,
            onNavigateToBaseline = onNavigateToBaseline,
            onNavigateToTriggers = onNavigateToTriggers,
            onNavigateToStatDetail = onNavigateToStatDetail,
            onDismissSupportBanner = viewModel::snoozeSupportPrompt,
            onSupportEngaged = viewModel::optOutSupportPrompt,
            onTimeTick = viewModel::refreshTimeMetrics,
        )
    }

    GraphScreenContent(
        uiState = uiState,
        scrollRequest = scrollRequest,
        callbacks = callbacks,
        statisticsManager = viewModel.statisticsManager,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GraphScreenContent(
    uiState: StatisticsUiState,
    scrollRequest: GraphScrollRequest? = null,
    callbacks: GraphScreenCallbacks = GraphScreenCallbacks(),
    statisticsManager: StatisticsManager = remember { StatisticsManager() },
) {
    val screenState = rememberGraphScreenState()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val isInspectionMode = LocalInspectionMode.current

    if (!isInspectionMode) {
        LifecycleResumeEffect(Unit) {
            callbacks.onTimeTick(System.currentTimeMillis())
            screenState.onResume()
            onPauseOrDispose {
                screenState.onPause()
            }
        }
        LaunchedEffect(Unit) {
            while (true) {
                delay(60_000L)
                callbacks.onTimeTick(System.currentTimeMillis())
                screenState.onMinuteTick()
            }
        }
    }

    LaunchedEffect(scrollRequest) {
        if (scrollRequest != null) {
            pagerState.animateScrollToPage(0)
            screenState.applyScrollRequest(scrollRequest)
            listState.animateScrollToItem(0)
            callbacks.onClearScrollTarget()
        }
    }

    val nowMillis = remember(
        screenState.clockTick,
        uiState.smokingEntries,
        uiState.resistedTimestamps,
        uiState.nonResistedEntities,
        uiState.resistedEntities,
    ) {
        System.currentTimeMillis()
    }
    val snapshot = remember(
        nowMillis,
        uiState.smokingEntries,
        uiState.resistedTimestamps,
        uiState.nonResistedEntities,
        uiState.resistedEntities,
    ) {
        val today = Calendar.getInstance().apply { timeInMillis = nowMillis }
        GraphFilteredSnapshot(
            nowMillis = nowMillis,
            today = today,
            todayLocalDate = toLocalDate(today.timeInMillis, today.timeZone.toZoneId()),
            nonFutureEntries = uiState.smokingEntries.filter { it in 1L..nowMillis },
            nonFutureResisted = uiState.resistedTimestamps.filter { it in 1L..nowMillis },
            nonFutureTriggerEntities = uiState.nonResistedEntities.filter { it.timestamp in 1L..nowMillis },
            nonFutureResistedEntities = uiState.resistedEntities.filter { it.timestamp in 1L..nowMillis },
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
                    vibrationEnabled = uiState.vibrationEnabled,
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                )
            }
        },
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
        ) { page ->
            when (page) {
                0 -> GraphChartsTab(
                    uiState = uiState,
                    screenState = screenState,
                    snapshot = snapshot,
                    listState = listState,
                    statisticsManager = statisticsManager,
                )
                1 -> GraphStatisticsTab(
                    uiState = uiState,
                    snapshot = snapshot,
                    statisticsManager = statisticsManager,
                    onNavigateToBaseline = callbacks.onNavigateToBaseline,
                    onNavigateToStatDetail = callbacks.onNavigateToStatDetail,
                    onNavigateToSettings = callbacks.onNavigateToSettings,
                    onOpenSupport = screenState::openSupport,
                    onDismissSupportBanner = callbacks.onDismissSupportBanner,
                )
                2 -> Box(modifier = Modifier.fillMaxSize()) {
                    val isSmokeFreeMode = uiState.appMode == AppMode.SMOKE_FREE
                    TriggersTab(
                        triggerEntities = if (isSmokeFreeMode) uiState.resistedEntities else uiState.nonResistedEntities,
                        onOpenTriggerManagement = callbacks.onNavigateToTriggers,
                        vibrationEnabled = uiState.vibrationEnabled,
                        isSmokeFreeMode = isSmokeFreeMode,
                        nowMillis = snapshot.nowMillis,
                    )
                }
            }
        }
    }

    if (screenState.overlay == GraphOverlayState.Support) {
        SupportBottomSheet(
            onDismissRequest = screenState::dismissOverlay,
            vibrationEnabled = uiState.vibrationEnabled,
            onSupportEngaged = callbacks.onSupportEngaged,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun GraphScreenPreview() {
    MaterialTheme {
        GraphScreenContent(uiState = StatisticsUiState())
    }
}
