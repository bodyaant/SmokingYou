package com.smokingtracker.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import com.smokingtracker.AchievementsViewModel
import com.smokingtracker.BackupRestoreUiState
import com.smokingtracker.HomeViewModel
import com.smokingtracker.MainUiState
import com.smokingtracker.MainViewModel
import com.smokingtracker.SettingsViewModel
import com.smokingtracker.R
import com.smokingtracker.StatisticsViewModel
import com.smokingtracker.notification.NotificationAccessState
import com.smokingtracker.notification.NotificationPermissionHelper
import com.smokingtracker.ui.achievements.share.AchievementShareScreen
import com.smokingtracker.ui.components.HomeFabMenu
import com.smokingtracker.ui.designsystem.AppAlertDialog
import com.smokingtracker.ui.navigation.AppRoute
import com.smokingtracker.ui.navigation.BottomNavigationBar
import com.smokingtracker.ui.navigation.GlobalOverlayHost
import com.smokingtracker.ui.theme.findActivity
import com.smokingtracker.ui.navigation.LocalBottomBarClearance
import com.smokingtracker.ui.navigation.NavBarDefaults
import com.smokingtracker.ui.navigation.Navigator
import com.smokingtracker.ui.navigation.StatDetailKind
import com.smokingtracker.ui.navigation.rememberNavigationState
import com.smokingtracker.ui.navigation.shouldShowBottomBar
import com.smokingtracker.ui.statistics.detail.StatDetailRouteHost
import com.smokingtracker.ui.widget.WidgetSettingsScreen
import com.smokingtracker.widget.WidgetLaunchAction
import org.koin.androidx.compose.koinViewModel

private const val MetadataTopLevelKey = "smoking_you_top_level"
private val TopLevelEntryMetadata = mapOf<String, Any>(MetadataTopLevelKey to true)

private fun Scene<NavKey>.isTopLevelScene(): Boolean =
    entries.lastOrNull()?.metadata?.get(MetadataTopLevelKey) == true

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
    val settingsPendingNotifPrompt by settingsViewModel.pendingPostRestoreNotificationPrompt.collectAsStateWithLifecycle()
    val settingsRestoreState by settingsViewModel.restoreOperationState.collectAsStateWithLifecycle()
    val ongoingNotificationEnabled by settingsViewModel.ongoingNotificationEnabled.collectAsStateWithLifecycle()
    val notificationLowPriority by settingsViewModel.notificationLowPriority.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    var awaitingSystemNotifSettingsAfterRestore by rememberSaveable { mutableStateOf(false) }
    var postRestorePermissionRequestedOnce by rememberSaveable { mutableStateOf(false) }
    var postRestoreAccessState by remember {
        mutableStateOf(
            if (isInspectionMode) {
                NotificationAccessState.GRANTED
            } else {
                NotificationPermissionHelper.checkOngoingNotificationAccess(context, notificationLowPriority)
            }
        )
    }

    val showPostRestoreNotifDialog = !awaitingSystemNotifSettingsAfterRestore &&
        (onboardingPendingNotifPrompt ||
            (settingsPendingNotifPrompt && settingsRestoreState is BackupRestoreUiState.Idle))

    fun dismissPostRestoreNotifPrompts() {
        mainViewModel.dismissPostRestoreNotificationPrompt()
        settingsViewModel.dismissPostRestoreNotificationPrompt()
    }

    val postRestorePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        val access = NotificationPermissionHelper.checkOngoingNotificationAccess(context, notificationLowPriority)
        postRestoreAccessState = access
        dismissPostRestoreNotifPrompts()
        if (access == NotificationAccessState.GRANTED) {
            settingsViewModel.enableRestoredOngoingNotification()
        } else if (access == NotificationAccessState.CHANNEL_DISABLED) {
            awaitingSystemNotifSettingsAfterRestore = true
            NotificationPermissionHelper.openNotificationSettingsForState(context, access, notificationLowPriority)
        }
    }

    LaunchedEffect(showPostRestoreNotifDialog, notificationLowPriority) {
        if (!isInspectionMode && showPostRestoreNotifDialog) {
            val access = NotificationPermissionHelper.checkOngoingNotificationAccess(context, notificationLowPriority)
            postRestoreAccessState = access
            if (access == NotificationAccessState.GRANTED) {
                dismissPostRestoreNotifPrompts()
                settingsViewModel.enableRestoredOngoingNotification()
            }
        }
    }

    if (!isInspectionMode) {
        LifecycleResumeEffect(
            context,
            ongoingNotificationEnabled,
            notificationLowPriority,
            awaitingSystemNotifSettingsAfterRestore,
            showPostRestoreNotifDialog,
        ) {
            val access = NotificationPermissionHelper.checkOngoingNotificationAccess(context, notificationLowPriority)
            postRestoreAccessState = access
            if (awaitingSystemNotifSettingsAfterRestore) {
                awaitingSystemNotifSettingsAfterRestore = false
                if (access == NotificationAccessState.GRANTED) {
                    dismissPostRestoreNotifPrompts()
                    settingsViewModel.enableRestoredOngoingNotification()
                }
            } else if (showPostRestoreNotifDialog && access == NotificationAccessState.GRANTED) {
                dismissPostRestoreNotifPrompts()
                settingsViewModel.enableRestoredOngoingNotification()
            } else if (ongoingNotificationEnabled && access == NotificationAccessState.GRANTED) {
                settingsViewModel.refreshOngoingNotification()
            }
            onPauseOrDispose { }
        }
    }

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
    // custom: critical damping (dampingRatio = 1f) so predictive-back exit never bounces back.
    val predictiveExitSpec = remember {
        spring<IntOffset>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 800f,
        )
    }

    val barHorizontalAndBottomInsets =
        WindowInsets.navigationBars.union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    val systemBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomBarClearance = systemBottomInset + NavBarDefaults.Clearance

    val entryProvider = remember(
        mainViewModel,
        homeViewModel,
        statisticsViewModel,
        achievementsViewModel,
        settingsViewModel,
        navigator,
        vibrationEnabled,
    ) {
        entryProvider<NavKey> {
            entry<AppRoute.Home>(metadata = TopLevelEntryMetadata) {
                val mainUiState by mainViewModel.uiState.collectAsStateWithLifecycle()
                HomeScreen(
                    viewModel = homeViewModel,
                    vibrationEnabled = mainUiState.vibrationEnabled,
                    seasonalDecorEnabled = mainUiState.seasonalDecorEnabled,
                    onNavigateToAchievements = { navigator.navigate(AppRoute.Achievements()) },
                    onNavigateToGraphs = { target, dateMillis ->
                        statisticsViewModel.setGraphScrollTarget(target, dateMillis)
                        navigator.navigate(AppRoute.Graph)
                    },
                    onNavigateToDailyLimit = { navigator.navigate(AppRoute.DailyLimitSettings) },
                )
            }
            entry<AppRoute.Graph>(metadata = TopLevelEntryMetadata) {
                GraphScreen(
                    viewModel = statisticsViewModel,
                    onNavigateToSettings = { navigator.navigate(AppRoute.Personal) },
                    onNavigateToBaseline = { navigator.navigate(AppRoute.BaselineSettings) },
                    onNavigateToTriggers = { navigator.navigate(AppRoute.TriggerManagement) },
                    onNavigateToStatDetail = { kind -> navigator.navigate(AppRoute.StatDetail(kind)) },
                )
            }
            entry<AppRoute.Personal>(metadata = TopLevelEntryMetadata) {
                PersonalScreen(
                    viewModel = settingsViewModel,
                    onNavigateToAbout = { navigator.navigate(AppRoute.About) },
                    onNavigateToAchievements = { navigator.navigate(AppRoute.Achievements()) },
                    onNavigateToAppearance = { navigator.navigate(AppRoute.AppearanceSettings) },
                    onNavigateToDailyLimit = { navigator.navigate(AppRoute.DailyLimitSettings) },
                    onNavigateToBaseline = { navigator.navigate(AppRoute.BaselineSettings) },
                    onNavigateToNotifications = { navigator.navigate(AppRoute.NotificationSettings) },
                    onNavigateToTriggers = { navigator.navigate(AppRoute.TriggerManagement) },
                    onNavigateToWidgets = { navigator.navigate(AppRoute.WidgetSettings) },
                )
            }
            entry<AppRoute.About> {
                val updateCheckState by mainViewModel.updateCheckState.collectAsStateWithLifecycle()
                val checkUpdatesOnStart by settingsViewModel.checkUpdatesOnStart.collectAsStateWithLifecycle()
                AboutScreen(
                    onBack = navigator::goBack,
                    updateCheckState = updateCheckState,
                    onCheckForUpdates = { mainViewModel.checkForUpdates(isManual = true) },
                    onResetUpdateCheckState = { mainViewModel.resetUpdateCheckState() },
                    checkUpdatesOnStart = checkUpdatesOnStart,
                    onCheckUpdatesOnStartChange = settingsViewModel::updateCheckUpdatesOnStart,
                    vibrationEnabled = vibrationEnabled,
                    onSupportEngaged = mainViewModel::optOutSupportPrompt,
                )
            }
            entry<AppRoute.Achievements> { route ->
                AchievementsScreen(
                    viewModel = achievementsViewModel,
                    initialAchievementId = route.initialAchievementId,
                    onBack = navigator::goBack,
                    onShareAchievement = { achievementId ->
                        navigator.navigate(AppRoute.AchievementShare(achievementId))
                    },
                )
            }
            entry<AppRoute.AchievementShare> { route ->
                val mainUiState by mainViewModel.uiState.collectAsStateWithLifecycle()
                AchievementShareScreen(
                    achievementId = route.achievementId,
                    viewModel = achievementsViewModel,
                    colorPreset = mainUiState.colorPreset,
                    onBack = navigator::goBack,
                )
            }
            entry<AppRoute.AppearanceSettings> {
                AppearanceSettingsScreen(onBack = navigator::goBack)
            }
            entry<AppRoute.DailyLimitSettings> {
                DailyLimitScreen(
                    viewModel = settingsViewModel,
                    onBack = navigator::goBack,
                )
            }
            entry<AppRoute.BaselineSettings> {
                BaselineScreen(
                    viewModel = settingsViewModel,
                    onBack = navigator::goBack,
                )
            }
            entry<AppRoute.NotificationSettings> {
                NotificationSettingsScreen(
                    viewModel = settingsViewModel,
                    onBack = navigator::goBack,
                )
            }
            entry<AppRoute.TriggerManagement> {
                TriggerManagementScreen(
                    viewModel = settingsViewModel,
                    onBack = navigator::goBack,
                )
            }
            entry<AppRoute.WidgetSettings> {
                WidgetSettingsScreen(
                    onBack = navigator::goBack,
                )
            }
            entry<AppRoute.StatDetail> { route ->
                StatDetailRouteHost(
                    kind = route.kind,
                    viewModel = statisticsViewModel,
                    onEditBaseline = { navigator.navigate(AppRoute.BaselineSettings) },
                    onBack = navigator::goBack,
                )
            }
        }
    }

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
                !showPostRestoreNotifDialog,
            vibrationEnabled = vibrationEnabled,
            onOpenAchievement = { achievementId ->
                navigator.navigate(AppRoute.Achievements(initialAchievementId = achievementId))
            },
        )

        if (showPostRestoreNotifDialog) {
            val canLaunchRuntimeDialog =
                postRestoreAccessState == NotificationAccessState.RUNTIME_PERMISSION_REQUIRED &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    NotificationPermissionHelper.canShowRuntimePermissionDialog(
                        activity = context.findActivity(),
                        permissionRequestedOnce = postRestorePermissionRequestedOnce,
                    )
            AppAlertDialog(
                onDismissRequest = { dismissPostRestoreNotifPrompts() },
                icon = Icons.Filled.NotificationsActive,
                title = stringResource(R.string.restore_notification_permission_title),
                text = stringResource(
                    if (postRestoreAccessState == NotificationAccessState.CHANNEL_DISABLED) {
                        R.string.restore_notification_channel_message
                    } else {
                        R.string.restore_notification_permission_message
                    }
                ),
                confirmText = stringResource(
                    if (canLaunchRuntimeDialog) {
                        R.string.onboarding_notif_allow
                    } else {
                        R.string.notification_open_settings
                    }
                ),
                dismissText = stringResource(R.string.restore_notification_permission_later),
                vibrationEnabled = vibrationEnabled,
                onConfirm = {
                    val currentAccess = NotificationPermissionHelper.checkOngoingNotificationAccess(
                        context = context,
                        lowPriority = notificationLowPriority,
                    )
                    postRestoreAccessState = currentAccess
                    when {
                        currentAccess == NotificationAccessState.GRANTED -> {
                            dismissPostRestoreNotifPrompts()
                            settingsViewModel.enableRestoredOngoingNotification()
                        }
                        currentAccess == NotificationAccessState.RUNTIME_PERMISSION_REQUIRED &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            NotificationPermissionHelper.canShowRuntimePermissionDialog(
                                activity = context.findActivity(),
                                permissionRequestedOnce = postRestorePermissionRequestedOnce,
                            ) -> {
                            postRestorePermissionRequestedOnce = true
                            postRestorePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        else -> {
                            dismissPostRestoreNotifPrompts()
                            awaitingSystemNotifSettingsAfterRestore = true
                            NotificationPermissionHelper.openNotificationSettingsForState(
                                context = context,
                                state = currentAccess,
                                lowPriority = notificationLowPriority,
                            )
                        }
                    }
                },
            )
        }
    }
}

private fun fadeThroughTransform(motion: MotionScheme): ContentTransform =
    (fadeIn(motion.defaultEffectsSpec()) +
        scaleIn(initialScale = 0.94f, animationSpec = motion.defaultSpatialSpec())) togetherWith
        fadeOut(motion.fastEffectsSpec())

private fun sharedAxisXForward(
    motion: MotionScheme,
    layoutDirection: LayoutDirection,
): ContentTransform {
    val dir = if (layoutDirection == LayoutDirection.Ltr) 1 else -1
    return (slideInHorizontally(motion.defaultSpatialSpec()) { dir * it } +
        fadeIn(motion.defaultEffectsSpec())) togetherWith
        (slideOutHorizontally(motion.fastSpatialSpec()) { -dir * it / 4 } +
            fadeOut(motion.fastEffectsSpec()))
}

private fun sharedAxisXBackward(
    motion: MotionScheme,
    layoutDirection: LayoutDirection,
    exitSlideSpec: FiniteAnimationSpec<IntOffset>,
): ContentTransform {
    val dir = if (layoutDirection == LayoutDirection.Ltr) 1 else -1
    return (slideInHorizontally(motion.defaultSpatialSpec()) { -dir * it / 4 } +
        fadeIn(motion.defaultEffectsSpec())) togetherWith
        (slideOutHorizontally(exitSlideSpec) { dir * it } +
            fadeOut(motion.fastEffectsSpec()))
}
