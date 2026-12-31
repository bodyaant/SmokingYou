package com.smokingtracker.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.ui.NavDisplay
import com.smokingtracker.AchievementsViewModel
import com.smokingtracker.BackupRestoreUiState
import com.smokingtracker.HomeViewModel
import com.smokingtracker.MainUiState
import com.smokingtracker.MainViewModel
import com.smokingtracker.SettingsViewModel
import com.smokingtracker.StatisticsViewModel
import com.smokingtracker.ui.components.HomeFabMenu
import com.smokingtracker.ui.navigation.AppRoute
import com.smokingtracker.ui.navigation.BottomNavigationBar
import com.smokingtracker.ui.navigation.GlobalOverlayHost
import com.smokingtracker.ui.navigation.LocalBottomBarClearance
import com.smokingtracker.ui.navigation.NavBarDefaults
import com.smokingtracker.ui.navigation.Navigator
import com.smokingtracker.ui.navigation.PostRestoreNotificationDialog
import com.smokingtracker.ui.navigation.StatDetailKind
import com.smokingtracker.ui.navigation.fadeThroughTransform
import com.smokingtracker.ui.navigation.isTopLevelScene
import com.smokingtracker.ui.navigation.rememberAppEntryProvider
import com.smokingtracker.ui.navigation.rememberNavigationState
import com.smokingtracker.ui.navigation.rememberPostRestoreNotificationController
import com.smokingtracker.ui.navigation.rememberPredictiveExitSpec
import com.smokingtracker.ui.navigation.sharedAxisXBackward
import com.smokingtracker.ui.navigation.sharedAxisXForward
import com.smokingtracker.ui.navigation.shouldShowBottomBar
import com.smokingtracker.ui.theme.findActivity
import com.smokingtracker.widget.WidgetLaunchAction
import org.koin.androidx.compose.koinViewModel

@Composable
fun MainApp(viewModel: MainViewModel, uiState: MainUiState) {
    val isRegistered = uiState.isRegistered
    val vibrationEnabled = uiState.vibrationEnabled
    val expressiveNavBar = uiState.expressiveNavBar
    val onboardingRestoreState by viewModel.onboardingRestoreState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val motion = MaterialTheme.motionScheme

    LaunchedEffect(isRegistered, onboardingRestoreState) {
        val doneState = onboardingRestoreState as? BackupRestoreUiState.Done
        if (isRegistered == true && doneState != null) {
            viewModel.resetOnboardingRestoreState()
            if (doneState.requiresActivityRecreate) {
                context.findActivity()?.recreate()
            }
        }
    }

    val effectiveRegistered = if (onboardingRestoreState is BackupRestoreUiState.Loading) {
        false
    } else {
        isRegistered
    }

    AnimatedContent(
        targetState = effectiveRegistered,
        transitionSpec = {
            fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
        },
        label = "AuthGateTransition",
    ) { registered ->
        when (registered) {
            null -> Box(modifier = Modifier.fillMaxSize())
            false -> RegistrationScreen(
                onRegister = {},
                onSubmitWithResult = { config, onFinished ->
                    viewModel.registerUser(
                        appMode = config.appMode,
                        quitDateMillis = config.quitDateMillis,
                        dailyLimit = config.dailyLimit,
                        taperingPlanEnabled = config.taperingPlanEnabled,
                        taperingIntervalDays = config.taperingIntervalDays,
                        packPrice = config.packPrice,
                        packSize = config.packSize,
                        currency = config.currency,
                        baselineStartDate = config.baselineStartDate,
                        baselineDailyAvg = config.baselineDailyAvg,
                        onFinished = onFinished,
                    )
                },
                restoreOperationState = onboardingRestoreState,
                onRestoreBackup = { uri, onSuccess, onError ->
                    viewModel.restoreBackupFromOnboarding(uri, onSuccess, onError)
                },
                onResetRestoreState = { viewModel.resetOnboardingRestoreState() },
            )
            true -> AuthenticatedAppShell(
                mainViewModel = viewModel,
                vibrationEnabled = vibrationEnabled,
                expressiveNavBar = expressiveNavBar,
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    mainViewModel: MainViewModel,
    vibrationEnabled: Boolean,
    expressiveNavBar: Boolean,
) {
    val homeViewModel: HomeViewModel = koinViewModel()
    val statisticsViewModel: StatisticsViewModel = koinViewModel()
    val achievementsViewModel: AchievementsViewModel = koinViewModel()
    val settingsViewModel: SettingsViewModel = koinViewModel()
    val homeAppMode by homeViewModel.appMode.collectAsStateWithLifecycle()
    val showTaperingCheckIn by homeViewModel.showTaperingCheckIn.collectAsStateWithLifecycle()
    val pendingWidgetLaunchAction by mainViewModel.pendingWidgetLaunchAction.collectAsStateWithLifecycle()
    val onboardingPendingNotifPrompt by mainViewModel.pendingPostRestoreNotificationPrompt.collectAsStateWithLifecycle()
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    val postRestoreNotification = rememberPostRestoreNotificationController(
        onboardingPendingPrompt = onboardingPendingNotifPrompt,
        settingsPendingPrompt = settingsUiState.pendingPostRestoreNotificationPrompt,
        settingsRestoreState = settingsUiState.restoreOperationState,
        ongoingNotificationEnabled = settingsUiState.ongoingNotificationEnabled,
        notificationLowPriority = settingsUiState.notificationLowPriority,
        onDismissPrompts = {
            mainViewModel.dismissPostRestoreNotificationPrompt()
            settingsViewModel.dismissPostRestoreNotificationPrompt()
        },
        onEnableRestoredNotification = settingsViewModel::enableRestoredOngoingNotification,
        onRefreshOngoingNotification = { settingsViewModel.refreshOngoingNotification() },
    )

    val navigationState = rememberNavigationState(startRoute = AppRoute.Home)
    val navigator = remember(navigationState) { Navigator(navigationState) }
    val currentRoute = navigationState.currentRoute

    LaunchedEffect(pendingWidgetLaunchAction) {
        val action = pendingWidgetLaunchAction ?: return@LaunchedEffect
        when (action) {
            WidgetLaunchAction.OPEN_MINDFUL_PAUSE -> {
                navigator.navigateToRoot(AppRoute.Home)
                homeViewModel.triggerFabMindfulPause()
            }
            WidgetLaunchAction.OPEN_LOG_WITH_TRIGGER -> {
                navigator.navigateToRoot(AppRoute.Home)
                homeViewModel.triggerFabLogWithTrigger()
            }
            WidgetLaunchAction.OPEN_SAVINGS -> navigator.navigate(AppRoute.StatDetail(StatDetailKind.MONEY_SAVED))
            WidgetLaunchAction.OPEN_WHO_RECOVERY -> navigator.navigate(AppRoute.StatDetail(StatDetailKind.WHO_RECOVERY))
        }
        mainViewModel.consumeWidgetLaunchAction()
    }

    var isFabMenuExpanded by rememberSaveable { mutableStateOf(false) }

    val motion = MaterialTheme.motionScheme
    val layoutDirection = LocalLayoutDirection.current
    val predictiveExitSpec = rememberPredictiveExitSpec()

    val barHorizontalAndBottomInsets =
        WindowInsets.navigationBars.union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    val systemBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomBarClearance = systemBottomInset + NavBarDefaults.Clearance

    val entryProvider = rememberAppEntryProvider(
        mainViewModel = mainViewModel,
        homeViewModel = homeViewModel,
        statisticsViewModel = statisticsViewModel,
        achievementsViewModel = achievementsViewModel,
        settingsViewModel = settingsViewModel,
        navigator = navigator,
        vibrationEnabled = vibrationEnabled,
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
            modifier = Modifier.fillMaxSize(),
        ) { innerPadding ->
            CompositionLocalProvider(LocalBottomBarClearance provides bottomBarClearance) {
                NavDisplay(
                    entries = navigationState.toDecoratedEntries(entryProvider),
                    onBack = navigator::goBack,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                    transitionSpec = {
                        if (initialState.isTopLevelScene() && targetState.isTopLevelScene()) {
                            fadeThroughTransform(motion)
                        } else {
                            sharedAxisXForward(motion, layoutDirection)
                        }
                    },
                    popTransitionSpec = {
                        if (initialState.isTopLevelScene() && targetState.isTopLevelScene()) {
                            fadeThroughTransform(motion)
                        } else {
                            sharedAxisXBackward(
                                motion = motion,
                                layoutDirection = layoutDirection,
                                exitSlideSpec = predictiveExitSpec,
                            )
                        }
                    },
                    predictivePopTransitionSpec = { _ ->
                        if (initialState.isTopLevelScene() && targetState.isTopLevelScene()) {
                            fadeThroughTransform(motion)
                        } else {
                            sharedAxisXBackward(
                                motion = motion,
                                layoutDirection = layoutDirection,
                                exitSlideSpec = predictiveExitSpec,
                            )
                        }
                    },
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(barHorizontalAndBottomInsets)
                .padding(bottom = NavBarDefaults.BottomOffset),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = shouldShowBottomBar(currentRoute),
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = motion.defaultSpatialSpec(),
                ) + fadeIn(motion.defaultEffectsSpec()),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = motion.fastSpatialSpec(),
                ) + fadeOut(motion.fastEffectsSpec()),
            ) {
                BottomNavigationBar(
                    selectedRoute = navigationState.topLevelRoute,
                    onSelectRoute = navigator::navigate,
                    expressiveColors = expressiveNavBar,
                )
            }
        }

        // FloatingActionButtonMenu adds its own 16.dp bottom & horizontal spacing, so reserving
        // NavBarDefaults.Clearance anchors the 80.dp Medium FAB 16.dp above the floating navbar.
        HomeFabMenu(
            visible = currentRoute == AppRoute.Home,
            expanded = isFabMenuExpanded,
            onExpandedChange = { isFabMenuExpanded = it },
            onSmokedClick = { homeViewModel.triggerFabSmoked() },
            onResistedClick = { homeViewModel.triggerFabResisted() },
            onMindfulPauseClick = { homeViewModel.triggerFabMindfulPause() },
            appMode = homeAppMode,
            vibrationEnabled = vibrationEnabled,
            modifier = Modifier
                .windowInsetsPadding(barHorizontalAndBottomInsets)
                .padding(bottom = NavBarDefaults.Clearance),
        )

        GlobalOverlayHost(
            mainViewModel = mainViewModel,
            achievementsViewModel = achievementsViewModel,
            canShowAchievementOverlay = currentRoute !is AppRoute.Achievements &&
                currentRoute !is AppRoute.AchievementShare,
            canShowProactiveSupport = currentRoute == AppRoute.Home &&
                !showTaperingCheckIn &&
                !isFabMenuExpanded &&
                !postRestoreNotification.isDialogVisible,
            vibrationEnabled = vibrationEnabled,
            onOpenAchievement = { achievementId ->
                navigator.navigate(AppRoute.Achievements(initialAchievementId = achievementId))
            },
        )

        PostRestoreNotificationDialog(
            controller = postRestoreNotification,
            vibrationEnabled = vibrationEnabled,
        )
    }
}
