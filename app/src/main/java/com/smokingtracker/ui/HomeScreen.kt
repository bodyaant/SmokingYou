package com.smokingtracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.AchievementsManager
import com.smokingtracker.HomeFabUiAction
import com.smokingtracker.HomeViewModel
import com.smokingtracker.data.AppMode
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.ui.navigation.LocalBottomBarClearance
import com.smokingtracker.ui.navigation.NavBarDefaults
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import com.smokingtracker.domain.seasonal.SeasonalThemePolicy
import com.smokingtracker.domain.statistics.EntryPacingStatus
import com.smokingtracker.domain.statistics.PacingCalculator
import com.smokingtracker.firstDayOfWeek
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.startOfTodayMillis
import com.smokingtracker.toLocalDate
import com.smokingtracker.ui.home.components.HeroTimerSection
import com.smokingtracker.ui.home.components.HomeDailyLimitSection
import com.smokingtracker.ui.home.components.HomeDateSelector
import com.smokingtracker.ui.home.components.HomeEmptyState
import com.smokingtracker.ui.home.components.HomePacingSection
import com.smokingtracker.ui.home.components.HomeSnackbarHost
import com.smokingtracker.ui.home.components.HomeStatsRow
import com.smokingtracker.ui.home.components.SwipeableEntryItem
import com.smokingtracker.ui.home.components.HomeTopAppBar
import com.smokingtracker.ui.home.components.WinterCardSnowRim
import com.smokingtracker.ui.home.dialogs.DailyLimitWarningDialog
import com.smokingtracker.ui.designsystem.AppDatePickerDialog
import com.smokingtracker.ui.home.dialogs.HomeTriggerBottomSheet
import com.smokingtracker.ui.home.dialogs.RelapseConfirmationBottomSheet
import com.smokingtracker.ui.home.dialogs.TriggerSheetMode
import com.smokingtracker.ui.home.models.AppSnackbarVisuals
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

@Preview(showBackground = true)
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeScreenPreview() {
    HomeScreenContent(entries = emptyList(), dailyLimit = 10, viewModel = null)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    vibrationEnabled: Boolean = true,
    seasonalDecorEnabled: Boolean = true,
    onNavigateToAchievements: () -> Unit = {},
    onNavigateToGraphs: (String, Long) -> Unit = { _, _ -> },
    onNavigateToDailyLimit: () -> Unit = {}
) {
    val entries by viewModel.smokingEntries.collectAsStateWithLifecycle()
    val dailyLimit by viewModel.dailyLimit.collectAsStateWithLifecycle()
    val unlockedAchievements by viewModel.unlockedAchievements.collectAsStateWithLifecycle()
    val taperingIntervalDays by viewModel.taperingIntervalDays.collectAsStateWithLifecycle()
    val showTimerMilestone by viewModel.showTimerMilestone.collectAsStateWithLifecycle()
    val pacingTimerEnabled by viewModel.pacingTimerEnabled.collectAsStateWithLifecycle()
    val wakingSchedule by viewModel.wakingSchedule.collectAsStateWithLifecycle()
    val appMode by viewModel.appMode.collectAsStateWithLifecycle()
    val smokeFreeAnchorMillis by viewModel.smokeFreeAnchorMillis.collectAsStateWithLifecycle()
    HomeScreenContent(
        entries = entries,
        dailyLimit = dailyLimit,
        appMode = appMode,
        smokeFreeAnchorMillis = smokeFreeAnchorMillis,
        unlockedAchievements = unlockedAchievements,
        taperingIntervalDays = taperingIntervalDays,
        showTimerMilestone = showTimerMilestone,
        pacingTimerEnabled = pacingTimerEnabled,
        wakingSchedule = wakingSchedule,
        viewModel = viewModel,
        statisticsManager = viewModel.statisticsManager,
        achievementsManager = viewModel.achievementsManager,
        vibrationEnabled = vibrationEnabled,
        seasonalDecorEnabled = seasonalDecorEnabled,
        onNavigateToAchievements = onNavigateToAchievements,
        onNavigateToGraphs = onNavigateToGraphs,
        onNavigateToDailyLimit = onNavigateToDailyLimit
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HomeScreenContent(
    entries: List<Long>,
    dailyLimit: Int,
    appMode: AppMode = AppMode.TRACKING,
    smokeFreeAnchorMillis: Long? = null,
    unlockedAchievements: Set<String> = emptySet(),
    taperingIntervalDays: Int = 7,
    showTimerMilestone: Boolean = true,
    pacingTimerEnabled: Boolean = false,
    wakingSchedule: WakingSchedule = WakingSchedule.DEFAULT,
    viewModel: HomeViewModel? = null,
    statisticsManager: StatisticsManager = remember(viewModel) { viewModel?.statisticsManager ?: StatisticsManager() },
    achievementsManager: AchievementsManager = remember(viewModel) { viewModel?.achievementsManager ?: AchievementsManager() },
    vibrationEnabled: Boolean = true,
    seasonalDecorEnabled: Boolean = true,
    onNavigateToAchievements: () -> Unit = {},
    onNavigateToGraphs: (String, Long) -> Unit = { _, _ -> },
    onNavigateToDailyLimit: () -> Unit = {}
) {
    var currentDateMillis by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var todayStartMs by remember { mutableLongStateOf(startOfTodayMillis()) }
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumeTick++
        val freshTodayStart = startOfTodayMillis()
        if (freshTodayStart != todayStartMs) {
            if (startOfDayMillis(currentDateMillis) == todayStartMs) {
                currentDateMillis = System.currentTimeMillis()
            }
            todayStartMs = freshTodayStart
        }
        viewModel?.checkTaperingPlanEligibility()
        onPauseOrDispose {}
    }
    LaunchedEffect(todayStartMs) {
        val nextMidnightMs = Calendar.getInstance().apply {
            timeInMillis = todayStartMs
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val waitMs = (nextMidnightMs - System.currentTimeMillis() + 1_000L).coerceAtLeast(1_000L)
        delay(waitMs)
        val freshTodayStart = startOfTodayMillis()
        if (startOfDayMillis(currentDateMillis) == todayStartMs) {
            currentDateMillis = System.currentTimeMillis()
        }
        todayStartMs = freshTodayStart
        viewModel?.checkTaperingPlanEligibility()
    }
    val currentDate = remember(currentDateMillis) {
        Calendar.getInstance().apply { timeInMillis = currentDateMillis }
    }

    var showLimitWarning by rememberSaveable { mutableStateOf(false) }
    var isProcessingAdd by remember { mutableStateOf(false) }
    var lastAddActionTimeMs by remember { mutableLongStateOf(0L) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTriggerDialog by rememberSaveable { mutableStateOf(false) }
    var triggerSheetMode by rememberSaveable { mutableStateOf(TriggerSheetMode.SMOKED) }
    var showRelapseDialog by rememberSaveable { mutableStateOf(false) }
    var mindfulPauseTrigger by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddTriggerDialog by rememberSaveable { mutableStateOf(false) }
    val allEntities by viewModel?.allSmokingEntities?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) }
    val showTaperingCheckIn by viewModel?.showTaperingCheckIn?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val taperingCompliance by viewModel?.taperingCompliance?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val activeTriggers by viewModel?.activeTriggers?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(TriggerType.allEntries().map { TriggerItem.fromBuiltIn(it) }) }
    val customTriggers by viewModel?.customTriggers?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) }
    var pendingLogTime by rememberSaveable { mutableLongStateOf(0L) }
    var pendingTriggerToLog by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRelapseTrigger by rememberSaveable { mutableStateOf<String?>(null) }
    var startInMindfulPause by rememberSaveable { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var undoSnackbarJob by remember { mutableStateOf<Job?>(null) }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val locale = LocalLocale.current.platformLocale

    val resolveSelectedDateTimestamp: () -> Long = {
        val now = Calendar.getInstance()
        val entryDate = Calendar.getInstance().apply { timeInMillis = currentDateMillis }
        entryDate.set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY))
        entryDate.set(Calendar.MINUTE, now.get(Calendar.MINUTE))
        entryDate.set(Calendar.SECOND, now.get(Calendar.SECOND))
        entryDate.set(Calendar.MILLISECOND, now.get(Calendar.MILLISECOND))
        if (entryDate.timeInMillis <= now.timeInMillis) entryDate.timeInMillis else now.timeInMillis
    }

    val resolveEffectiveLogTime: () -> Long = {
        if (pendingLogTime > 0L) pendingLogTime else resolveSelectedDateTimestamp()
    }

    val resistedSuccessMsg = stringResource(R.string.resisted_craving_success)
    val latestAppMode by androidx.compose.runtime.rememberUpdatedState(appMode)
    val latestResolveSelectedDateTimestamp by androidx.compose.runtime.rememberUpdatedState(resolveSelectedDateTimestamp)
    LaunchedEffect(currentDateMillis, viewModel) {
        viewModel?.setSelectedDate(currentDateMillis)
    }
    LaunchedEffect(viewModel) {
        viewModel?.fabActionEvents?.collect { action ->
            when (action) {
                is HomeFabUiAction.OpenSmokedDialog -> {
                    pendingLogTime = latestResolveSelectedDateTimestamp()
                    if (latestAppMode == AppMode.SMOKE_FREE) {
                        pendingRelapseTrigger = null
                        showRelapseDialog = true
                    } else {
                        triggerSheetMode = TriggerSheetMode.SMOKED
                        startInMindfulPause = false
                        showTriggerDialog = true
                    }
                }
                is HomeFabUiAction.OpenResistedTriggerDialog -> {
                    pendingLogTime = latestResolveSelectedDateTimestamp()
                    triggerSheetMode = TriggerSheetMode.RESISTED
                    startInMindfulPause = false
                    showTriggerDialog = true
                }
                is HomeFabUiAction.OpenMindfulPauseDialog -> {
                    pendingLogTime = latestResolveSelectedDateTimestamp()
                    mindfulPauseTrigger = null
                    triggerSheetMode = TriggerSheetMode.SMOKED
                    startInMindfulPause = true
                    showTriggerDialog = true
                }
            }
        }
    }

    val selectedDateEntries = remember(entries, currentDateMillis) {
        val currentYear = currentDate.get(Calendar.YEAR)
        val currentDay = currentDate.get(Calendar.DAY_OF_YEAR)
        val checkCal = Calendar.getInstance()
        entries.filter { timestamp ->
            checkCal.timeInMillis = timestamp
            checkCal.get(Calendar.YEAR) == currentYear &&
            checkCal.get(Calendar.DAY_OF_YEAR) == currentDay
        }.sortedDescending()
    }

    val attemptLogSmoking: (String?) -> Unit = { triggerKey ->
        val nowMs = System.currentTimeMillis()
        if (latestAppMode == AppMode.SMOKE_FREE) {
            pendingRelapseTrigger = triggerKey
            showTriggerDialog = false
            showRelapseDialog = true
            isProcessingAdd = false
        } else if (!isProcessingAdd && (nowMs - lastAddActionTimeMs) >= 400L) {
            if (dailyLimit in 1..selectedDateEntries.size) {
                HapticFeedbackHelper.performError(vibrationEnabled, haptic)
                pendingTriggerToLog = triggerKey
                showLimitWarning = true
            } else {
                isProcessingAdd = true
                lastAddActionTimeMs = nowMs
                HapticFeedbackHelper.performNeutralLog(vibrationEnabled, haptic, context)
                val targetLogTime = resolveEffectiveLogTime()
                viewModel?.addSmokingEntryWithTrigger(targetLogTime, triggerKey)
                showTriggerDialog = false
                isProcessingAdd = false
            }
        }
    }

    val showResistedFeedback: () -> Unit = {
        HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic)
        scope.launch {
            snackbarHostState.showSnackbar(
                AppSnackbarVisuals(
                    message = resistedSuccessMsg,
                    duration = SnackbarDuration.Short,
                    icon = Icons.Filled.Shield,
                    isError = false
                )
            )
        }
    }

    if (showAddTriggerDialog) {
        AddTriggerDialog(
            customTriggers = customTriggers,
            vibrationEnabled = vibrationEnabled,
            playSuccessHaptic = false,
            onDismiss = { showAddTriggerDialog = false },
            onConfirm = { name ->
                viewModel?.addCustomTrigger(name) { added ->
                    if (added != null) {
                        showAddTriggerDialog = false
                        if (triggerSheetMode == TriggerSheetMode.RESISTED) {
                            val targetLogTime = resolveEffectiveLogTime()
                            viewModel.addResistedEntry(added, targetLogTime)
                            showTriggerDialog = false
                            pendingLogTime = 0L
                            showResistedFeedback()
                        } else {
                            attemptLogSmoking(added)
                        }
                    }
                }
            }
        )
    }

    DailyLimitWarningDialog(
        visible = showLimitWarning,
        isProcessingAdd = isProcessingAdd,
        vibrationEnabled = vibrationEnabled,
        onConfirm = {
            val nowMs = System.currentTimeMillis()
            if (!isProcessingAdd && (nowMs - lastAddActionTimeMs) >= 400L) {
                isProcessingAdd = true
                lastAddActionTimeMs = nowMs
                val targetLogTime = resolveEffectiveLogTime()
                viewModel?.addSmokingEntryWithTrigger(targetLogTime, pendingTriggerToLog)
                showLimitWarning = false
                showTriggerDialog = false
                isProcessingAdd = false
            }
        },
        onDismiss = {
            showLimitWarning = false
            isProcessingAdd = false
        }
    )

    if (showDatePicker) {
        AppDatePickerDialog(
            initialDateMillis = currentDateMillis,
            onDateSelected = { utcMillis ->
                currentDateMillis = resolveQuitTimestampFromPickerMillis(
                    utcPickerMillis = utcMillis,
                    preserveNowIfToday = true,
                )
            },
            onDismissRequest = { showDatePicker = false },
        )
    }

    HomeTriggerBottomSheet(
        visible = showTriggerDialog,
        activeTriggers = activeTriggers,
        startInMindfulPause = startInMindfulPause,
        mindfulPauseTrigger = mindfulPauseTrigger,
        mode = triggerSheetMode,
        vibrationEnabled = vibrationEnabled,
        onDismiss = {
            showTriggerDialog = false
            isProcessingAdd = false
            startInMindfulPause = false
            mindfulPauseTrigger = null
            pendingLogTime = 0L
        },
        onSelectTrigger = { triggerKey ->
            if (triggerSheetMode == TriggerSheetMode.RESISTED) {
                val targetLogTime = resolveEffectiveLogTime()
                viewModel?.addResistedEntry(triggerKey, targetLogTime)
                showTriggerDialog = false
                isProcessingAdd = false
                startInMindfulPause = false
                mindfulPauseTrigger = null
                pendingLogTime = 0L
                showResistedFeedback()
            } else {
                attemptLogSmoking(triggerKey)
            }
        },
        onAddCustomTrigger = {
            showAddTriggerDialog = true
        },
        onMindfulPauseSuccess = { trigger ->
            val targetLogTime = resolveEffectiveLogTime()
            viewModel?.recordMindfulPauseResisted(trigger, targetLogTime)
            showTriggerDialog = false
            isProcessingAdd = false
            startInMindfulPause = false
            mindfulPauseTrigger = null
            pendingLogTime = 0L
            showResistedFeedback()
        },
        onMindfulPauseFailure = { trigger ->
            attemptLogSmoking(trigger)
            startInMindfulPause = false
            mindfulPauseTrigger = null
        }
    )

    RelapseConfirmationBottomSheet(
        visible = showRelapseDialog,
        activeTriggers = activeTriggers,
        initialTrigger = pendingRelapseTrigger,
        vibrationEnabled = vibrationEnabled,
        onOneTimeSlip = { chosenTrigger ->
            val targetLogTime = resolveEffectiveLogTime()
            viewModel?.recordRelapse(
                timestamp = targetLogTime,
                trigger = chosenTrigger,
                switchToTracking = false
            )
            showRelapseDialog = false
            pendingRelapseTrigger = null
            pendingLogTime = 0L
        },
        onSwitchToTracking = { chosenTrigger ->
            val targetLogTime = resolveEffectiveLogTime()
            viewModel?.recordRelapse(
                timestamp = targetLogTime,
                trigger = chosenTrigger,
                switchToTracking = true
            )
            showRelapseDialog = false
            pendingRelapseTrigger = null
            pendingLogTime = 0L
        },
        onDismiss = {
            showRelapseDialog = false
            pendingRelapseTrigger = null
            pendingLogTime = 0L
        }
    )

    if (showTaperingCheckIn) {
        TaperingCheckInBottomSheet(
            currentLimit = dailyLimit,
            intervalDays = taperingIntervalDays,
            compliance = taperingCompliance,
            onReduceLimit = { viewModel?.acceptTaperingReduction() },
            onKeepLimit = { viewModel?.keepTaperingLimit() },
            onSnooze = { viewModel?.snoozeTaperingCheckIn() },
            onDismiss = { viewModel?.dismissTaperingCheckIn() },
            vibrationEnabled = vibrationEnabled
        )
    }

    val selectedDateStr = remember(currentDateMillis, locale) {
        LocalizedDateTimeFormatter.formatFullDate(currentDateMillis, locale)
    }

    val canGoNext = remember(currentDateMillis, todayStartMs) {
        startOfDayMillis(currentDateMillis) < todayStartMs
    }

    val onPreviousDay: () -> Unit = {
        val newDate = Calendar.getInstance().apply { timeInMillis = currentDateMillis }
        newDate.add(Calendar.DAY_OF_YEAR, -1)
        currentDateMillis = newDate.timeInMillis
    }

    val onNextDay: () -> Unit = {
        if (canGoNext) {
            val newDate = Calendar.getInstance().apply { timeInMillis = currentDateMillis }
            newDate.add(Calendar.DAY_OF_YEAR, 1)
            currentDateMillis = newDate.timeInMillis.coerceAtMost(System.currentTimeMillis())
        }
    }

    val navBarClearance = LocalBottomBarClearance.current + Spacing.lg
    val fabListClearance = LocalBottomBarClearance.current + NavBarDefaults.FabGap + NavBarDefaults.MediumFabSize + Spacing.lg
    val winterDecorActive = remember(seasonalDecorEnabled, todayStartMs) {
        SeasonalThemePolicy.isWinterDecorActive(seasonalDecorEnabled, todayStartMs)
    }

    val undoDeleteStr = stringResource(R.string.undo_delete)
    val undoStr = stringResource(R.string.undo)

    Scaffold(
        // Outer Scaffold in Navigation.kt already applies system insets.
        contentWindowInsets = WindowInsets(0),
        snackbarHost = {
            HomeSnackbarHost(hostState = snackbarHostState)
        },
        topBar = {
            HomeTopAppBar(
                unlockedAchievements = unlockedAchievements,
                achievementsManager = achievementsManager,
                appMode = appMode,
                winterDecorActive = winterDecorActive,
                onNavigateToAchievements = onNavigateToAchievements
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues).consumeWindowInsets(paddingValues)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(Spacing.md))
                val lastSmokedTimestamp = remember(entries, todayStartMs, resumeTick) {
                    val now = System.currentTimeMillis()
                    entries.filter { it in 1L..now }.maxOrNull()
                }
                val isSmokeFreeMode = appMode == AppMode.SMOKE_FREE
                val heroTimestamp = if (isSmokeFreeMode) {
                    smokeFreeAnchorMillis ?: lastSmokedTimestamp
                } else {
                    lastSmokedTimestamp
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            HeroTimerSection(
                                lastEntryTimestamp = heroTimestamp,
                                isSmokeFreeMode = isSmokeFreeMode,
                                unlockedAchievements = unlockedAchievements,
                                showMilestone = showTimerMilestone,
                                vibrationEnabled = vibrationEnabled,
                                onMilestoneClick = onNavigateToAchievements,
                                onMilestoneReached = { viewModel?.refreshState() }
                            )
                            if (!isSmokeFreeMode) {
                                HomeDailyLimitSection(
                                    currentCount = selectedDateEntries.size,
                                    dailyLimit = dailyLimit
                                )
                                HomePacingSection(
                                    entries = entries,
                                    dailyLimit = dailyLimit,
                                    appMode = appMode,
                                    pacingTimerEnabled = pacingTimerEnabled,
                                    wakingSchedule = wakingSchedule,
                                    isViewingToday = !canGoNext,
                                    onOpenSettings = onNavigateToDailyLimit
                                )
                            }
                        }
                        if (winterDecorActive) {
                            WinterCardSnowRim(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(12.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(Spacing.md))

                val weekStartDay = remember(locale) { firstDayOfWeek(locale) }
                val weeklyCount = remember(entries, currentDate, weekStartDay, statisticsManager) {
                    statisticsManager.getWeeklyCount(entries, currentDate, weekStartDay)
                }
                val monthlyCount = remember(entries, currentDate, statisticsManager) {
                    statisticsManager.getMonthlyCount(entries, currentDate)
                }
                val resistedTimestamps = remember(allEntities) {
                    allEntities.asSequence().filter { it.isResisted }.map { it.timestamp }.toList()
                }
                val selectedDateResistedCount = remember(resistedTimestamps, currentDateMillis) {
                    val currentYear = currentDate.get(Calendar.YEAR)
                    val currentDay = currentDate.get(Calendar.DAY_OF_YEAR)
                    val checkCal = Calendar.getInstance()
                    resistedTimestamps.count { ts ->
                        checkCal.timeInMillis = ts
                        checkCal.get(Calendar.YEAR) == currentYear &&
                            checkCal.get(Calendar.DAY_OF_YEAR) == currentDay
                    }
                }
                val resistedWeeklyCount = remember(resistedTimestamps, currentDate, weekStartDay, statisticsManager) {
                    statisticsManager.getWeeklyCount(resistedTimestamps, currentDate, weekStartDay)
                }
                val resistedMonthlyCount = remember(resistedTimestamps, currentDate, statisticsManager) {
                    statisticsManager.getMonthlyCount(resistedTimestamps, currentDate)
                }

                HomeStatsRow(
                    dailyCount = if (isSmokeFreeMode) selectedDateResistedCount else selectedDateEntries.size,
                    weeklyCount = if (isSmokeFreeMode) resistedWeeklyCount else weeklyCount,
                    monthlyCount = if (isSmokeFreeMode) resistedMonthlyCount else monthlyCount,
                    isSmokeFreeMode = isSmokeFreeMode,
                    vibrationEnabled = vibrationEnabled,
                    onNavigateToGraphs = { target -> onNavigateToGraphs(target, currentDateMillis) }
                )

                Spacer(modifier = Modifier.height(Spacing.md))

                HomeDateSelector(
                    selectedDateStr = selectedDateStr,
                    canGoNext = canGoNext,
                    onPreviousDay = onPreviousDay,
                    onNextDay = onNextDay,
                    onOpenDatePicker = { showDatePicker = true },
                    vibrationEnabled = vibrationEnabled
                )

                Spacer(modifier = Modifier.height(Spacing.lg))

                val selectedDateAllEntities = remember(allEntities, currentDateMillis) {
                    val currentYear = currentDate.get(Calendar.YEAR)
                    val currentDay = currentDate.get(Calendar.DAY_OF_YEAR)
                    val checkCal = Calendar.getInstance()
                    allEntities.filter { entity ->
                        checkCal.timeInMillis = entity.timestamp
                        checkCal.get(Calendar.YEAR) == currentYear && checkCal.get(Calendar.DAY_OF_YEAR) == currentDay
                    }.sortedByDescending { it.timestamp }
                }

                val overLimitEntryIds = remember(selectedDateAllEntities, dailyLimit, isSmokeFreeMode) {
                    if (!isSmokeFreeMode && dailyLimit > 0) {
                        val nonResistedAsc = selectedDateAllEntities.filter { !it.isResisted }.sortedBy { it.timestamp }
                        if (nonResistedAsc.size > dailyLimit) {
                            nonResistedAsc.drop(dailyLimit).map { it.id }.toSet()
                        } else {
                            emptySet()
                        }
                    } else {
                        emptySet()
                    }
                }

                val pacingStatusByEntryId = remember(
                    selectedDateAllEntities,
                    dailyLimit,
                    pacingTimerEnabled,
                    wakingSchedule,
                    isSmokeFreeMode,
                    currentDateMillis,
                    overLimitEntryIds,
                ) {
                    if (!isSmokeFreeMode && pacingTimerEnabled && dailyLimit >= 2) {
                        val nonResistedAsc = selectedDateAllEntities.filter { !it.isResisted }.sortedBy { it.timestamp }
                        if (nonResistedAsc.size >= 2) {
                            val statuses = PacingCalculator.evaluateDayEntries(
                                dayEntriesAsc = nonResistedAsc.map { it.timestamp },
                                date = toLocalDate(currentDateMillis),
                                dailyLimit = dailyLimit,
                                schedule = wakingSchedule,
                            )
                            buildMap<Long, EntryPacingStatus> {
                                for (item in nonResistedAsc) {
                                    if (item.id !in overLimitEntryIds) {
                                        statuses[item.timestamp]?.let { put(item.id, it) }
                                    }
                                }
                            }
                        } else {
                            emptyMap()
                        }
                    } else {
                        emptyMap()
                    }
                }

                val entriesListState = rememberLazyListState()
                val latestEntryId = selectedDateAllEntities.firstOrNull()?.id
                LaunchedEffect(latestEntryId) {
                    if (selectedDateAllEntities.isNotEmpty()) {
                        entriesListState.animateScrollToItem(0)
                    }
                }

                if (selectedDateAllEntities.isEmpty()) {
                    HomeEmptyState(
                        canGoNext = canGoNext,
                        onPreviousDay = onPreviousDay,
                        onNextDay = onNextDay,
                        isSmokeFreeMode = isSmokeFreeMode,
                        vibrationEnabled = vibrationEnabled,
                        modifier = Modifier.weight(1f).padding(bottom = navBarClearance)
                    )
                } else {
                    LazyColumn(
                        state = entriesListState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = fabListClearance),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                    ) {
                        itemsIndexed(
                            items = selectedDateAllEntities,
                            key = { _, entity -> entity.id }
                        ) { index, entity ->
                            val prevTime = if (!entity.isResisted) {
                                (index + 1 until selectedDateAllEntities.size)
                                    .firstOrNull { !selectedDateAllEntities[it].isResisted }
                                    ?.let { selectedDateAllEntities[it].timestamp }
                            } else {
                                null
                            }
                            val handleEntryDeletion: () -> Unit = {
                                viewModel?.removeSmokingEntry(entity.id, entity.timestamp, entity.isResisted)
                                undoSnackbarJob?.cancel()
                                snackbarHostState.currentSnackbarData?.dismiss()
                                undoSnackbarJob = scope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        AppSnackbarVisuals(
                                            message = undoDeleteStr,
                                            actionLabel = undoStr,
                                            duration = SnackbarDuration.Short,
                                            icon = Icons.Filled.Delete,
                                            isError = true
                                        )
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        if (entity.isResisted) {
                                            viewModel?.addResistedEntry(entity.trigger, entity.timestamp)
                                        } else {
                                            viewModel?.addSmokingEntryWithTrigger(entity.timestamp, entity.trigger)
                                        }
                                    }
                                }
                            }

                            SwipeableEntryItem(
                                entryTime = entity.timestamp,
                                prevEntryTime = prevTime,
                                isResisted = entity.isResisted,
                                isOverLimit = overLimitEntryIds.contains(entity.id),
                                pacingStatus = pacingStatusByEntryId[entity.id],
                                index = index,
                                trigger = entity.trigger,
                                allTriggers = activeTriggers,
                                vibrationEnabled = vibrationEnabled,
                                onDelete = handleEntryDeletion,
                                onEdit = { newTime ->
                                    viewModel?.editSmokingEntry(entity.id, entity.timestamp, newTime)
                                },
                                shape = ListItemDefaults.segmentedShapes(index, selectedDateAllEntities.size).shape,
                                onUpdateTrigger = { newTrigger ->
                                    viewModel?.updateSmokingEntryTrigger(entity.id, newTrigger)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
