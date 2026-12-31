package com.smokingtracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.smokingtracker.AchievementsViewModel
import com.smokingtracker.HomeViewModel
import com.smokingtracker.MainViewModel
import com.smokingtracker.SettingsViewModel
import com.smokingtracker.StatisticsViewModel
import com.smokingtracker.ui.AboutScreen
import com.smokingtracker.ui.AchievementsScreen
import com.smokingtracker.ui.AppearanceSettingsScreen
import com.smokingtracker.ui.BaselineScreen
import com.smokingtracker.ui.DailyLimitScreen
import com.smokingtracker.ui.GraphScreen
import com.smokingtracker.ui.HomeScreen
import com.smokingtracker.ui.NotificationSettingsScreen
import com.smokingtracker.ui.PersonalScreen
import com.smokingtracker.ui.TriggerManagementScreen
import com.smokingtracker.ui.achievements.share.AchievementShareScreen
import com.smokingtracker.ui.statistics.detail.StatDetailRouteHost
import com.smokingtracker.ui.widget.WidgetSettingsScreen

@Composable
internal fun rememberAppEntryProvider(
    mainViewModel: MainViewModel,
    homeViewModel: HomeViewModel,
    statisticsViewModel: StatisticsViewModel,
    achievementsViewModel: AchievementsViewModel,
    settingsViewModel: SettingsViewModel,
    navigator: Navigator,
    vibrationEnabled: Boolean,
): (NavKey) -> NavEntry<NavKey> = remember(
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
            val aboutSettingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
            AboutScreen(
                onBack = navigator::goBack,
                updateCheckState = updateCheckState,
                onCheckForUpdates = { mainViewModel.checkForUpdates(isManual = true) },
                onResetUpdateCheckState = { mainViewModel.resetUpdateCheckState() },
                checkUpdatesOnStart = aboutSettingsState.checkUpdatesOnStart,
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
                onBack = navigator::goBack,
            )
        }
        entry<AppRoute.BaselineSettings> {
            BaselineScreen(
                onBack = navigator::goBack,
            )
        }
        entry<AppRoute.NotificationSettings> {
            NotificationSettingsScreen(
                onBack = navigator::goBack,
            )
        }
        entry<AppRoute.TriggerManagement> {
            TriggerManagementScreen(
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
