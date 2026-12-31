package com.smokingtracker.ui.settings

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.smokingtracker.BackupRestoreUiState
import com.smokingtracker.R
import com.smokingtracker.data.AppMode
import com.smokingtracker.data.FontPreset
import com.smokingtracker.data.QuickAddWidgetAction
import com.smokingtracker.data.ThemePreference
import com.smokingtracker.notification.NotificationAccessState
import com.smokingtracker.notification.NotificationPermissionHelper
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.ui.BackupBottomSheet
import com.smokingtracker.ui.PackSettingsBottomSheet
import com.smokingtracker.ui.RestoreBottomSheet
import com.smokingtracker.ui.designsystem.AppDatePickerDialog
import com.smokingtracker.ui.settings.dialogs.AppModeBottomSheet
import com.smokingtracker.ui.settings.dialogs.LanguageBottomSheet
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.settings.dialogs.ResetDataDialog
import com.smokingtracker.ui.settings.sections.backupSettingsSection
import com.smokingtracker.ui.settings.sections.generalSettingsSection
import com.smokingtracker.ui.settings.sections.infoSettingsSection
import com.smokingtracker.ui.settings.sections.interfaceSettingsSection
import com.smokingtracker.ui.settings.sections.notificationSettingsSection
import androidx.compose.material3.ListItemDefaults
import com.smokingtracker.ui.navigation.LocalBottomBarClearance

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTab(
    modifier: Modifier = Modifier,
    appMode: AppMode = AppMode.TRACKING,
    quitDateMillis: Long = 0L,
    currentTheme: ThemePreference = ThemePreference.SYSTEM,
    dailyLimit: Int,
    currentFontPreset: FontPreset = FontPreset.SYSTEM,
    packPrice: Float,
    packSize: Int,
    currency: String,
    taperingPlanEnabled: Boolean = false,
    taperingIntervalDays: Int = 7,
    hasHistoricalBaseline: Boolean = false,
    historicalStartDate: Long = 0L,
    historicalDailyAvg: Int = 0,
    customTriggers: List<String> = emptyList(),
    disabledDefaultTriggers: Set<String> = emptySet(),
    ongoingNotificationEnabled: Boolean = false,
    notificationLowPriority: Boolean = true,
    widgetShowResistButton: Boolean = true,
    quickAddWidgetAction: QuickAddWidgetAction = QuickAddWidgetAction.LOG_SMOKE,
    vibrationEnabled: Boolean = true,
    backupOperationState: BackupRestoreUiState = BackupRestoreUiState.Idle,
    restoreOperationState: BackupRestoreUiState = BackupRestoreUiState.Idle,
    onResetBackupState: () -> Unit = {},
    onResetRestoreState: () -> Unit = {},
    onWidgetShowResistButtonChange: (Boolean) -> Unit = {},
    onQuickAddWidgetActionChange: (QuickAddWidgetAction) -> Unit = {},
    onThemeChange: (ThemePreference) -> Unit = {},
    onSwitchToSmokeFreeMode: (Long) -> Unit = {},
    onSwitchToTrackingMode: () -> Unit = {},
    onUpdateQuitDateMillis: (Long) -> Unit = {},
    onFontPresetChange: (FontPreset) -> Unit = {},
    onUpdatePackDetails: (Float, Int, String) -> Unit = { _, _, _ -> },
    onBackupData: (Uri, () -> Unit, () -> Unit) -> Unit = { _, _, _ -> },
    onRestoreData: (Uri, () -> Unit, () -> Unit) -> Unit = { _, _, _ -> },
    onRecordLanguageChange: (String) -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    onNavigateToAchievements: () -> Unit = {},
    onNavigateToAppearance: () -> Unit = {},
    onNavigateToDailyLimit: () -> Unit = {},
    onNavigateToBaseline: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToTriggers: () -> Unit = {},
    onNavigateToWidgets: () -> Unit = {},
    onResetAllData: () -> Unit = {},
) {
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showPackDialog by rememberSaveable { mutableStateOf(false) }
    var showBackupSheet by rememberSaveable { mutableStateOf(false) }
    var showRestoreSheet by rememberSaveable { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var showAppModeSheet by rememberSaveable { mutableStateOf(false) }
    var showQuitDatePicker by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val quitDateUpdatedToast = stringResource(R.string.settings_quit_date_updated)
    var notificationAccessState by remember {
        mutableStateOf(
            if (isInspectionMode) {
                NotificationAccessState.GRANTED
            } else {
                NotificationPermissionHelper.checkOngoingNotificationAccess(context, notificationLowPriority)
            }
        )
    }

    LaunchedEffect(ongoingNotificationEnabled, notificationLowPriority) {
        if (!isInspectionMode) {
            notificationAccessState = NotificationPermissionHelper.checkOngoingNotificationAccess(
                context = context,
                lowPriority = notificationLowPriority,
            )
        }
    }

    if (!isInspectionMode) {
        LifecycleResumeEffect(context, ongoingNotificationEnabled, notificationLowPriority) {
            notificationAccessState = NotificationPermissionHelper.checkOngoingNotificationAccess(
                context = context,
                lowPriority = notificationLowPriority,
            )
            onPauseOrDispose { }
        }
    }

    if (showAppModeSheet) {
        AppModeBottomSheet(
            currentMode = appMode,
            currentQuitDateMillis = quitDateMillis,
            onSwitchToSmokeFree = onSwitchToSmokeFreeMode,
            onSwitchToTracking = onSwitchToTrackingMode,
            onDismissRequest = { showAppModeSheet = false },
            vibrationEnabled = vibrationEnabled,
        )
    }

    if (showQuitDatePicker) {
        AppDatePickerDialog(
            initialDateMillis = if (quitDateMillis > 0L) quitDateMillis else System.currentTimeMillis(),
            onDateSelected = { utcMillis ->
                val resolvedMillis = resolveQuitTimestampFromPickerMillis(
                    utcPickerMillis = utcMillis,
                    preserveNowIfToday = true,
                )
                onUpdateQuitDateMillis(resolvedMillis)
                Toast.makeText(context, quitDateUpdatedToast, Toast.LENGTH_SHORT).show()
            },
            onDismissRequest = { showQuitDatePicker = false },
        )
    }

    if (showBackupSheet) {
        BackupBottomSheet(
            onDismissRequest = {
                onResetBackupState()
                showBackupSheet = false
            },
            operationState = backupOperationState,
            onResetOperationState = onResetBackupState,
            onBackupData = { uri, onSuccess, onError ->
                onBackupData(uri, onSuccess, onError)
            }
        )
    }

    if (showRestoreSheet) {
        RestoreBottomSheet(
            onDismissRequest = {
                onResetRestoreState()
                showRestoreSheet = false
            },
            operationState = restoreOperationState,
            onResetOperationState = onResetRestoreState,
            onRestoreData = { uri, onSuccess, onError ->
                onRestoreData(uri, onSuccess, onError)
            }
        )
    }

    if (showLanguageDialog) {
        LanguageBottomSheet(
            onDismissRequest = { showLanguageDialog = false },
            onRecordLanguageChange = onRecordLanguageChange
        )
    }

    if (showPackDialog) {
        PackSettingsBottomSheet(
            packPrice = packPrice,
            packSize = packSize,
            currency = currency,
            dailyLimit = dailyLimit,
            onUpdatePackDetails = onUpdatePackDetails,
            onDismissRequest = { showPackDialog = false },
            vibrationEnabled = vibrationEnabled
        )
    }

    if (showResetDialog) {
        ResetDataDialog(
            onConfirm = onResetAllData,
            onDismissRequest = { showResetDialog = false },
            vibrationEnabled = vibrationEnabled
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            top = Spacing.lg,
            bottom = LocalBottomBarClearance.current + Spacing.lg,
        ),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        generalSettingsSection(
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            dailyLimit = dailyLimit,
            taperingPlanEnabled = taperingPlanEnabled,
            taperingIntervalDays = taperingIntervalDays,
            hasHistoricalBaseline = hasHistoricalBaseline,
            historicalStartDate = historicalStartDate,
            historicalDailyAvg = historicalDailyAvg,
            customTriggers = customTriggers,
            disabledDefaultTriggers = disabledDefaultTriggers,
            packPrice = packPrice,
            packSize = packSize,
            currency = currency,
            onAppModeClick = { showAppModeSheet = true },
            onQuitDateClick = { showQuitDatePicker = true },
            onLimitClick = onNavigateToDailyLimit,
            onBaselineClick = onNavigateToBaseline,
            onTriggersClick = onNavigateToTriggers,
            onPackParamsClick = { showPackDialog = true },
        )
        interfaceSettingsSection(
            onAppearanceClick = onNavigateToAppearance,
            onLanguageClick = { showLanguageDialog = true },
        )
        notificationSettingsSection(
            ongoingNotificationEnabled = ongoingNotificationEnabled,
            notificationLowPriority = notificationLowPriority,
            notificationAccessState = notificationAccessState,
            onNotificationClick = onNavigateToNotifications,
            onWidgetsClick = onNavigateToWidgets,
        )
        backupSettingsSection(
            onBackupClick = { showBackupSheet = true },
            onRestoreClick = { showRestoreSheet = true },
            onResetDataClick = { showResetDialog = true }
        )
        infoSettingsSection(
            onAboutClick = onNavigateToAbout,
        )
    }
}
