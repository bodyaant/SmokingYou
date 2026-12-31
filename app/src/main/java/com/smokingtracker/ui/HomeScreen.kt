package com.smokingtracker.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.AchievementsManager
import com.smokingtracker.HomeViewModel
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.data.AppMode
import com.smokingtracker.domain.home.HomeDayMetricsCalculator
import com.smokingtracker.domain.seasonal.SeasonalThemePolicy
import com.smokingtracker.firstDayOfWeek
import com.smokingtracker.ui.home.components.HomeDateSelector
import com.smokingtracker.ui.home.components.HomeEntriesList
import com.smokingtracker.ui.home.components.HomeHeroCard
import com.smokingtracker.ui.home.components.HomeSnackbarHost
import com.smokingtracker.ui.home.components.HomeStatsRow
import com.smokingtracker.ui.home.components.HomeTopAppBar
import com.smokingtracker.ui.home.dialogs.HomeDialogsHost
import com.smokingtracker.ui.home.models.HomeUiState
import com.smokingtracker.ui.home.rememberHomeScreenState
import com.smokingtracker.ui.navigation.LocalBottomBarClearance
import com.smokingtracker.ui.navigation.NavBarDefaults
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter
import kotlinx.coroutines.delay
import java.util.Calendar

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    HomeScreenContent(
        uiState = HomeUiState(dailyLimit = 10),
        viewModel = null,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    vibrationEnabled: Boolean = true,
    seasonalDecorEnabled: Boolean = true,
    onNavigateToAchievements: () -> Unit = {},
    onNavigateToGraphs: (String, Long) -> Unit = { _, _ -> },
    onNavigateToDailyLimit: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreenContent(
        uiState = uiState,
        viewModel = viewModel,
        statisticsManager = viewModel.statisticsManager,
        achievementsManager = viewModel.achievementsManager,
        vibrationEnabled = vibrationEnabled,
        seasonalDecorEnabled = seasonalDecorEnabled,
        onNavigateToAchievements = onNavigateToAchievements,
        onNavigateToGraphs = onNavigateToGraphs,
        onNavigateToDailyLimit = onNavigateToDailyLimit,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HomeScreenContent(
    uiState: HomeUiState,
    viewModel: HomeViewModel? = null,
    statisticsManager: StatisticsManager = remember(viewModel) { viewModel?.statisticsManager ?: StatisticsManager() },
    achievementsManager: AchievementsManager = remember(viewModel) { viewModel?.achievementsManager ?: AchievementsManager() },
    vibrationEnabled: Boolean = true,
    seasonalDecorEnabled: Boolean = true,
    onNavigateToAchievements: () -> Unit = {},
    onNavigateToGraphs: (String, Long) -> Unit = { _, _ -> },
    onNavigateToDailyLimit: () -> Unit = {},
) {
    val screenState = rememberHomeScreenState()
    val scope = rememberCoroutineScope()
    val locale = LocalLocale.current.platformLocale
    val latestAppMode by rememberUpdatedState(uiState.appMode)

    LifecycleResumeEffect(Unit) {
        screenState.onResume()
        viewModel?.checkTaperingPlanEligibility()
        onPauseOrDispose {}
    }

    LaunchedEffect(screenState.todayStartMs) {
        val nextMidnightMs = Calendar.getInstance().apply {
            timeInMillis = screenState.todayStartMs
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val waitMs = (nextMidnightMs - System.currentTimeMillis() + 1_000L).coerceAtLeast(1_000L)
        delay(waitMs)
        screenState.onMidnightRollover()
        viewModel?.checkTaperingPlanEligibility()
    }

    LaunchedEffect(viewModel) {
        viewModel?.fabActionEvents?.collect { action ->
            screenState.onFabAction(action, latestAppMode)
        }
    }

    val weekStartDay = remember(locale) { firstDayOfWeek(locale) }
    val metrics = remember(
        uiState.smokingEntries,
        uiState.allSmokingEntities,
        uiState.dailyLimit,
        uiState.appMode,
        uiState.smokeFreeAnchorMillis,
        uiState.pacingTimerEnabled,
        uiState.wakingSchedule,
        screenState.currentDateMillis,
        screenState.todayStartMs,
        screenState.resumeTick,
        weekStartDay,
        statisticsManager,
    ) {
        HomeDayMetricsCalculator.calculate(
            entries = uiState.smokingEntries,
            allEntities = uiState.allSmokingEntities,
            dailyLimit = uiState.dailyLimit,
            appMode = uiState.appMode,
            smokeFreeAnchorMillis = uiState.smokeFreeAnchorMillis,
            pacingTimerEnabled = uiState.pacingTimerEnabled,
            wakingSchedule = uiState.wakingSchedule,
            selectedDateMillis = screenState.currentDateMillis,
            weekStartDay = weekStartDay,
            statisticsManager = statisticsManager,
        )
    }

    HomeDialogsHost(
        screenState = screenState,
        uiState = uiState,
        selectedDateSmokedCount = metrics.selectedDateSmokedCount,
        viewModel = viewModel,
        vibrationEnabled = vibrationEnabled,
    )

    val selectedDateStr = remember(screenState.currentDateMillis, locale) {
        LocalizedDateTimeFormatter.formatFullDate(screenState.currentDateMillis, locale)
    }
    val canGoNext = screenState.canGoNext
    val isSmokeFreeMode = uiState.appMode == AppMode.SMOKE_FREE
    val winterDecorActive = remember(seasonalDecorEnabled, screenState.todayStartMs) {
        SeasonalThemePolicy.isWinterDecorActive(seasonalDecorEnabled, screenState.todayStartMs)
    }
    val navBarClearance = LocalBottomBarClearance.current + Spacing.lg
    val fabListClearance = LocalBottomBarClearance.current + NavBarDefaults.FabGap + NavBarDefaults.MediumFabSize + Spacing.lg
    val undoDeleteStr = stringResource(R.string.undo_delete)
    val undoStr = stringResource(R.string.undo)

    Scaffold(
        // Outer Scaffold in Navigation.kt already applies system insets.
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { HomeSnackbarHost(hostState = screenState.snackbarHostState) },
        topBar = {
            HomeTopAppBar(
                unlockedAchievements = uiState.unlockedAchievements,
                achievementsManager = achievementsManager,
                appMode = uiState.appMode,
                winterDecorActive = winterDecorActive,
                onNavigateToAchievements = onNavigateToAchievements,
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(Spacing.md))

                HomeHeroCard(
                    uiState = uiState,
                    heroTimestamp = metrics.heroTimestamp,
                    selectedDateSmokedCount = metrics.selectedDateSmokedCount,
                    isViewingToday = !canGoNext,
                    winterDecorActive = winterDecorActive,
                    vibrationEnabled = vibrationEnabled,
                    onMilestoneClick = onNavigateToAchievements,
                    onMilestoneReached = { viewModel?.refreshState() },
                    onOpenDailyLimit = onNavigateToDailyLimit,
                )

                Spacer(modifier = Modifier.height(Spacing.md))

                HomeStatsRow(
                    dailyCount = metrics.dailyStatCount,
                    weeklyCount = metrics.weeklyStatCount,
                    monthlyCount = metrics.monthlyStatCount,
                    isSmokeFreeMode = isSmokeFreeMode,
                    vibrationEnabled = vibrationEnabled,
                    onNavigateToGraphs = { target -> onNavigateToGraphs(target, screenState.currentDateMillis) },
                )

                Spacer(modifier = Modifier.height(Spacing.md))

                HomeDateSelector(
                    selectedDateStr = selectedDateStr,
                    canGoNext = canGoNext,
                    onPreviousDay = screenState::onPreviousDay,
                    onNextDay = screenState::onNextDay,
                    onOpenDatePicker = screenState::openDatePicker,
                    vibrationEnabled = vibrationEnabled,
                )

                Spacer(modifier = Modifier.height(Spacing.lg))

                HomeEntriesList(
                    metrics = metrics,
                    activeTriggers = uiState.activeTriggers,
                    isSmokeFreeMode = isSmokeFreeMode,
                    canGoNext = canGoNext,
                    navBarClearance = navBarClearance,
                    fabListClearance = fabListClearance,
                    vibrationEnabled = vibrationEnabled,
                    onPreviousDay = screenState::onPreviousDay,
                    onNextDay = screenState::onNextDay,
                    onDeleteEntry = { entity ->
                        viewModel?.removeSmokingEntry(entity.id, entity.timestamp, entity.isResisted)
                        screenState.showUndoDeleteSnackbar(
                            scope = scope,
                            message = undoDeleteStr,
                            actionLabel = undoStr,
                            onUndo = {
                                if (entity.isResisted) {
                                    viewModel?.addResistedEntry(entity.trigger, entity.timestamp)
                                } else {
                                    viewModel?.addSmokingEntryWithTrigger(entity.timestamp, entity.trigger)
                                }
                            },
                        )
                    },
                    onEditEntry = { entity, newTime ->
                        viewModel?.editSmokingEntry(entity.id, entity.timestamp, newTime)
                    },
                    onUpdateEntryTrigger = { entity, newTrigger ->
                        viewModel?.updateSmokingEntryTrigger(entity.id, newTrigger)
                    },
                )
            }
        }
    }
}
