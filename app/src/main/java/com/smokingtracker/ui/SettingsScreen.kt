package com.smokingtracker.ui

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.BackupRestoreUiState
import com.smokingtracker.R
import com.smokingtracker.SettingsViewModel
import com.smokingtracker.data.AppMode
import com.smokingtracker.data.FontPreset
import com.smokingtracker.data.QuickAddWidgetAction
import com.smokingtracker.data.ThemePreference
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.settings.SettingsTab
import com.smokingtracker.util.LocaleHelper
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalScreen(
    viewModel: SettingsViewModel = koinViewModel(),
    onNavigateToAbout: () -> Unit,
    onNavigateToAchievements: () -> Unit,
    onNavigateToAppearance: () -> Unit
) {
    val themePreference by viewModel.themePreference.collectAsStateWithLifecycle()
    val appMode by viewModel.appMode.collectAsStateWithLifecycle()
    val quitDateMillis by viewModel.quitDateMillis.collectAsStateWithLifecycle()
    val dailyLimit by viewModel.dailyLimit.collectAsStateWithLifecycle()
    val fontPreset by viewModel.fontPreset.collectAsStateWithLifecycle()
    val packPrice by viewModel.packPrice.collectAsStateWithLifecycle()
    val packSize by viewModel.packSize.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val checkUpdatesOnStart by viewModel.checkUpdatesOnStart.collectAsStateWithLifecycle()
    val taperingPlanEnabled by viewModel.taperingPlanEnabled.collectAsStateWithLifecycle()
    val taperingIntervalDays by viewModel.taperingIntervalDays.collectAsStateWithLifecycle()
    val hasHistoricalBaseline by viewModel.hasHistoricalBaseline.collectAsStateWithLifecycle()
    val historicalStartDate by viewModel.historicalStartDate.collectAsStateWithLifecycle()
    val historicalDailyAvg by viewModel.historicalDailyAvg.collectAsStateWithLifecycle()
    val customTriggers by viewModel.customTriggers.collectAsStateWithLifecycle()
    val disabledDefaultTriggers by viewModel.disabledDefaultTriggers.collectAsStateWithLifecycle()
    val ongoingNotificationEnabled by viewModel.ongoingNotificationEnabled.collectAsStateWithLifecycle()
    val notificationLowPriority by viewModel.notificationLowPriority.collectAsStateWithLifecycle()
    val notificationShowTimer by viewModel.notificationShowTimer.collectAsStateWithLifecycle()
    val notificationShowProgress by viewModel.notificationShowProgress.collectAsStateWithLifecycle()
    val notificationShowAddButton by viewModel.notificationShowAddButton.collectAsStateWithLifecycle()
    val notificationShowResistButton by viewModel.notificationShowResistButton.collectAsStateWithLifecycle()
    val widgetShowResistButton by viewModel.widgetShowResistButton.collectAsStateWithLifecycle()
    val quickAddWidgetAction by viewModel.quickAddWidgetAction.collectAsStateWithLifecycle()
    val showLimitOnGraph by viewModel.showLimitOnGraph.collectAsStateWithLifecycle()
    val showTimerMilestone by viewModel.showTimerMilestone.collectAsStateWithLifecycle()
    val vibrationEnabled by viewModel.vibrationEnabled.collectAsStateWithLifecycle()
    val backupOperationState by viewModel.backupOperationState.collectAsStateWithLifecycle()
    val restoreOperationState by viewModel.restoreOperationState.collectAsStateWithLifecycle()

    PersonalScreenContent(
        themePreference = themePreference,
        appMode = appMode,
        quitDateMillis = quitDateMillis,
        dailyLimit = dailyLimit,
        fontPreset = fontPreset,
        packPrice = packPrice,
        packSize = packSize,
        currency = currency,
        checkUpdatesOnStart = checkUpdatesOnStart,
        taperingPlanEnabled = taperingPlanEnabled,
        taperingIntervalDays = taperingIntervalDays,
        customTriggers = customTriggers,
        disabledDefaultTriggers = disabledDefaultTriggers,
        ongoingNotificationEnabled = ongoingNotificationEnabled,
        notificationLowPriority = notificationLowPriority,
        notificationShowTimer = notificationShowTimer,
        notificationShowProgress = notificationShowProgress,
        notificationShowAddButton = notificationShowAddButton,
        notificationShowResistButton = notificationShowResistButton,
        widgetShowResistButton = widgetShowResistButton,
        quickAddWidgetAction = quickAddWidgetAction,
        vibrationEnabled = vibrationEnabled,
        backupOperationState = backupOperationState,
        restoreOperationState = restoreOperationState,
        onResetBackupState = viewModel::resetBackupOperationState,
        onResetRestoreState = viewModel::resetRestoreOperationState,
        onAddCustomTrigger = viewModel::addCustomTrigger,
        onRemoveCustomTrigger = viewModel::removeCustomTrigger,
        onToggleDefaultTrigger = viewModel::toggleDefaultTrigger,
        onSetTaperingPlanSettings = viewModel::setTaperingPlanSettings,
        onOngoingNotificationEnabledChange = viewModel::updateOngoingNotificationEnabled,
        onNotificationLowPriorityChange = viewModel::updateNotificationLowPriority,
        onNotificationShowTimerChange = viewModel::updateNotificationShowTimer,
        onNotificationShowProgressChange = viewModel::updateNotificationShowProgress,
        onNotificationShowAddButtonChange = viewModel::updateNotificationShowAddButton,
        onNotificationShowResistButtonChange = viewModel::updateNotificationShowResistButton,
        onWidgetShowResistButtonChange = viewModel::updateWidgetShowResistButton,
        onQuickAddWidgetActionChange = viewModel::updateQuickAddWidgetAction,
        onThemeChange = viewModel::updateThemePreference,
        showLimitOnGraph = showLimitOnGraph,
        onSetShowLimitOnGraph = viewModel::setShowLimitOnGraph,
        showTimerMilestone = showTimerMilestone,
        onSetShowTimerMilestone = viewModel::setShowTimerMilestone,
        onSetDailyLimit = viewModel::setDailyLimit,
        onSwitchToSmokeFreeMode = { quitMillis -> viewModel.switchToSmokeFreeMode(quitMillis) },
        onSwitchToTrackingMode = viewModel::switchToTrackingMode,
        onUpdateQuitDateMillis = { quitMillis -> viewModel.updateQuitDateMillis(quitMillis) },
        onFontPresetChange = viewModel::updateFontPreset,
        onUpdatePackDetails = viewModel::updatePackDetails,
        onCheckUpdatesOnStartChange = viewModel::updateCheckUpdatesOnStart,
        onBackupData = { uri, onSuccess, onError -> viewModel.backupData(uri, onSuccess, onError) },
        onRestoreData = { uri, onSuccess, onError -> viewModel.restoreData(uri, onSuccess, onError) },
        onRecordLanguageChange = { tag -> viewModel.recordLanguageChange(tag) },
        onNavigateToAbout = onNavigateToAbout,
        onNavigateToAchievements = onNavigateToAchievements,
        onNavigateToAppearance = onNavigateToAppearance,
        hasHistoricalBaseline = hasHistoricalBaseline,
        historicalStartDate = historicalStartDate,
        historicalDailyAvg = historicalDailyAvg,
        onSaveBaseline = viewModel::saveBaseline,
        onClearBaseline = viewModel::clearHistoricalBaseline,
        onResetAllData = viewModel::resetAllSmokingData
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalScreenContent(
    themePreference: ThemePreference,
    appMode: AppMode = AppMode.TRACKING,
    quitDateMillis: Long = 0L,
    dailyLimit: Int,
    fontPreset: FontPreset,
    packPrice: Float,
    packSize: Int,
    currency: String,
    checkUpdatesOnStart: Boolean,
    taperingPlanEnabled: Boolean = false,
    taperingIntervalDays: Int = 7,
    customTriggers: List<String> = emptyList(),
    disabledDefaultTriggers: Set<String> = emptySet(),
    ongoingNotificationEnabled: Boolean = false,
    notificationLowPriority: Boolean = true,
    notificationShowTimer: Boolean = true,
    notificationShowProgress: Boolean = true,
    notificationShowAddButton: Boolean = true,
    notificationShowResistButton: Boolean = false,
    widgetShowResistButton: Boolean = true,
    quickAddWidgetAction: QuickAddWidgetAction = QuickAddWidgetAction.LOG_SMOKE,
    showLimitOnGraph: Boolean = true,
    showTimerMilestone: Boolean = true,
    vibrationEnabled: Boolean = true,
    backupOperationState: BackupRestoreUiState = BackupRestoreUiState.Idle,
    restoreOperationState: BackupRestoreUiState = BackupRestoreUiState.Idle,
    onResetBackupState: () -> Unit = {},
    onResetRestoreState: () -> Unit = {},
    onAddCustomTrigger: (String, (String?) -> Unit) -> Unit = { _, _ -> },
    onRemoveCustomTrigger: (String) -> Unit = {},
    onToggleDefaultTrigger: (String, Boolean) -> Unit = { _, _ -> },
    onSetTaperingPlanSettings: (Boolean, Int) -> Unit = { _, _ -> },
    onSetShowLimitOnGraph: (Boolean) -> Unit = {},
    onSetShowTimerMilestone: (Boolean) -> Unit = {},
    onOngoingNotificationEnabledChange: (Boolean) -> Unit = {},
    onNotificationLowPriorityChange: (Boolean) -> Unit = {},
    onNotificationShowTimerChange: (Boolean) -> Unit = {},
    onNotificationShowProgressChange: (Boolean) -> Unit = {},
    onNotificationShowAddButtonChange: (Boolean) -> Unit = {},
    onNotificationShowResistButtonChange: (Boolean) -> Unit = {},
    onWidgetShowResistButtonChange: (Boolean) -> Unit = {},
    onQuickAddWidgetActionChange: (QuickAddWidgetAction) -> Unit = {},
    onThemeChange: (ThemePreference) -> Unit = {},
    onSetDailyLimit: (Int) -> Unit = {},
    onSwitchToSmokeFreeMode: (Long) -> Unit = {},
    onSwitchToTrackingMode: () -> Unit = {},
    onUpdateQuitDateMillis: (Long) -> Unit = {},
    onFontPresetChange: (FontPreset) -> Unit = {},
    onUpdatePackDetails: (Float, Int, String) -> Unit = { _, _, _ -> },
    onCheckUpdatesOnStartChange: (Boolean) -> Unit = {},
    onBackupData: (Uri, () -> Unit, () -> Unit) -> Unit = { _, _, _ -> },
    onRestoreData: (Uri, () -> Unit, () -> Unit) -> Unit = { _, _, _ -> },
    onRecordLanguageChange: (String) -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    onNavigateToAchievements: () -> Unit = {},
    onNavigateToAppearance: () -> Unit = {},
    hasHistoricalBaseline: Boolean = false,
    historicalStartDate: Long = 0L,
    historicalDailyAvg: Int = 0,
    onSaveBaseline: (Long, Int) -> Unit = { _, _ -> },
    onClearBaseline: () -> Unit = {},
    onResetAllData: () -> Unit = {}
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // Outer Scaffold in Navigation.kt already applies system insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopAppBar(
                title = stringResource(R.string.personal_title),
                scrollBehavior = scrollBehavior,
            )
        }
    ) { paddingValues ->
        SettingsTab(
            modifier = Modifier
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            currentTheme = themePreference,
            dailyLimit = dailyLimit,
            currentFontPreset = fontPreset,
            packPrice = packPrice,
            packSize = packSize,
            currency = currency,
            checkUpdatesOnStart = checkUpdatesOnStart,
            taperingPlanEnabled = taperingPlanEnabled,
            taperingIntervalDays = taperingIntervalDays,
            customTriggers = customTriggers,
            disabledDefaultTriggers = disabledDefaultTriggers,
            ongoingNotificationEnabled = ongoingNotificationEnabled,
            notificationLowPriority = notificationLowPriority,
            notificationShowTimer = notificationShowTimer,
            notificationShowProgress = notificationShowProgress,
            notificationShowAddButton = notificationShowAddButton,
            notificationShowResistButton = notificationShowResistButton,
            widgetShowResistButton = widgetShowResistButton,
            quickAddWidgetAction = quickAddWidgetAction,
            showLimitOnGraph = showLimitOnGraph,
            showTimerMilestone = showTimerMilestone,
            vibrationEnabled = vibrationEnabled,
            backupOperationState = backupOperationState,
            restoreOperationState = restoreOperationState,
            onResetBackupState = onResetBackupState,
            onResetRestoreState = onResetRestoreState,
            onAddCustomTrigger = onAddCustomTrigger,
            onRemoveCustomTrigger = onRemoveCustomTrigger,
            onToggleDefaultTrigger = onToggleDefaultTrigger,
            onSetTaperingPlanSettings = onSetTaperingPlanSettings,
            onSetShowLimitOnGraph = onSetShowLimitOnGraph,
            onSetShowTimerMilestone = onSetShowTimerMilestone,
            onOngoingNotificationEnabledChange = onOngoingNotificationEnabledChange,
            onNotificationLowPriorityChange = onNotificationLowPriorityChange,
            onNotificationShowTimerChange = onNotificationShowTimerChange,
            onNotificationShowProgressChange = onNotificationShowProgressChange,
            onNotificationShowAddButtonChange = onNotificationShowAddButtonChange,
            onNotificationShowResistButtonChange = onNotificationShowResistButtonChange,
            onWidgetShowResistButtonChange = onWidgetShowResistButtonChange,
            onQuickAddWidgetActionChange = onQuickAddWidgetActionChange,
            onThemeChange = onThemeChange,
            onSetDailyLimit = onSetDailyLimit,
            onSwitchToSmokeFreeMode = onSwitchToSmokeFreeMode,
            onSwitchToTrackingMode = onSwitchToTrackingMode,
            onUpdateQuitDateMillis = onUpdateQuitDateMillis,
            onFontPresetChange = onFontPresetChange,
            onUpdatePackDetails = onUpdatePackDetails,
            onCheckUpdatesOnStartChange = onCheckUpdatesOnStartChange,
            onBackupData = onBackupData,
            onRestoreData = onRestoreData,
            onRecordLanguageChange = onRecordLanguageChange,
            onNavigateToAbout = onNavigateToAbout,
            onNavigateToAchievements = onNavigateToAchievements,
            onNavigateToAppearance = onNavigateToAppearance,
            hasHistoricalBaseline = hasHistoricalBaseline,
            historicalStartDate = historicalStartDate,
            historicalDailyAvg = historicalDailyAvg,
            onSaveBaseline = onSaveBaseline,
            onClearBaseline = onClearBaseline,
            onResetAllData = onResetAllData
        )
    }
}

fun changeLanguage(context: Context, languageTag: String) {
    LocaleHelper.changeLanguage(context, languageTag)
}

