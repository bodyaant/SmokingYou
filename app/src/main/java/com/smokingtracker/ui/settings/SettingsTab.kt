package com.smokingtracker.ui.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItemDefaults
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.smokingtracker.R
import com.smokingtracker.notification.NotificationAccessState
import com.smokingtracker.notification.NotificationPermissionHelper
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.ui.BackupBottomSheet
import com.smokingtracker.ui.PackSettingsBottomSheet
import com.smokingtracker.ui.RestoreBottomSheet
import com.smokingtracker.ui.designsystem.AppDatePickerDialog
import com.smokingtracker.ui.navigation.LocalBottomBarClearance
import com.smokingtracker.ui.settings.dialogs.AppModeBottomSheet
import com.smokingtracker.ui.settings.dialogs.LanguageBottomSheet
import com.smokingtracker.ui.settings.dialogs.ResetDataDialog
import com.smokingtracker.ui.settings.models.SettingsDialogState
import com.smokingtracker.ui.settings.models.SettingsHubCallbacks
import com.smokingtracker.ui.settings.models.SettingsUiState
import com.smokingtracker.ui.settings.sections.backupSettingsSection
import com.smokingtracker.ui.settings.sections.generalSettingsSection
import com.smokingtracker.ui.settings.sections.infoSettingsSection
import com.smokingtracker.ui.settings.sections.interfaceSettingsSection
import com.smokingtracker.ui.settings.sections.notificationSettingsSection
import com.smokingtracker.ui.theme.Spacing

@Composable
internal fun SettingsTab(
    uiState: SettingsUiState,
    callbacks: SettingsHubCallbacks,
    modifier: Modifier = Modifier,
) {
    var activeDialog by rememberSaveable(stateSaver = SettingsDialogState.Saver) {
        mutableStateOf<SettingsDialogState>(SettingsDialogState.None)
    }
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    var notificationAccessState by remember {
        mutableStateOf(
            if (isInspectionMode) {
                NotificationAccessState.GRANTED
            } else {
                NotificationPermissionHelper.checkOngoingNotificationAccess(context, uiState.notificationLowPriority)
            },
        )
    }

    LaunchedEffect(uiState.ongoingNotificationEnabled, uiState.notificationLowPriority) {
        if (!isInspectionMode) {
            notificationAccessState = NotificationPermissionHelper.checkOngoingNotificationAccess(
                context = context,
                lowPriority = uiState.notificationLowPriority,
            )
        }
    }

    if (!isInspectionMode) {
        LifecycleResumeEffect(context, uiState.ongoingNotificationEnabled, uiState.notificationLowPriority) {
            notificationAccessState = NotificationPermissionHelper.checkOngoingNotificationAccess(
                context = context,
                lowPriority = uiState.notificationLowPriority,
            )
            onPauseOrDispose { }
        }
    }

    SettingsTabDialogs(
        activeDialog = activeDialog,
        uiState = uiState,
        callbacks = callbacks,
        onDismiss = { activeDialog = SettingsDialogState.None },
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            top = Spacing.lg,
            bottom = LocalBottomBarClearance.current + Spacing.lg,
        ),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        generalSettingsSection(
            appMode = uiState.appMode,
            quitDateMillis = uiState.quitDateMillis,
            dailyLimit = uiState.dailyLimit,
            taperingPlanEnabled = uiState.taperingPlanEnabled,
            taperingIntervalDays = uiState.taperingIntervalDays,
            hasHistoricalBaseline = uiState.hasHistoricalBaseline,
            historicalStartDate = uiState.historicalStartDate,
            historicalDailyAvg = uiState.historicalDailyAvg,
            customTriggers = uiState.customTriggers,
            disabledDefaultTriggers = uiState.disabledDefaultTriggers,
            packPrice = uiState.packPrice,
            packSize = uiState.packSize,
            currency = uiState.currency,
            onAppModeClick = { activeDialog = SettingsDialogState.AppMode },
            onQuitDateClick = { activeDialog = SettingsDialogState.QuitDatePicker },
            onLimitClick = callbacks.onNavigateToDailyLimit,
            onBaselineClick = callbacks.onNavigateToBaseline,
            onTriggersClick = callbacks.onNavigateToTriggers,
            onPackParamsClick = { activeDialog = SettingsDialogState.Pack },
        )
        interfaceSettingsSection(
            onAppearanceClick = callbacks.onNavigateToAppearance,
            onLanguageClick = { activeDialog = SettingsDialogState.Language },
        )
        notificationSettingsSection(
            ongoingNotificationEnabled = uiState.ongoingNotificationEnabled,
            notificationLowPriority = uiState.notificationLowPriority,
            notificationAccessState = notificationAccessState,
            onNotificationClick = callbacks.onNavigateToNotifications,
            onWidgetsClick = callbacks.onNavigateToWidgets,
        )
        backupSettingsSection(
            onBackupClick = { activeDialog = SettingsDialogState.Backup },
            onRestoreClick = { activeDialog = SettingsDialogState.Restore },
            onResetDataClick = { activeDialog = SettingsDialogState.ResetData },
        )
        infoSettingsSection(
            onAboutClick = callbacks.onNavigateToAbout,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsTabDialogs(
    activeDialog: SettingsDialogState,
    uiState: SettingsUiState,
    callbacks: SettingsHubCallbacks,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val quitDateUpdatedToast = stringResource(R.string.settings_quit_date_updated)

    when (activeDialog) {
        SettingsDialogState.None -> Unit
        SettingsDialogState.AppMode -> AppModeBottomSheet(
            currentMode = uiState.appMode,
            currentQuitDateMillis = uiState.quitDateMillis,
            onSwitchToSmokeFree = callbacks.onSwitchToSmokeFreeMode,
            onSwitchToTracking = callbacks.onSwitchToTrackingMode,
            onDismissRequest = onDismiss,
            vibrationEnabled = uiState.vibrationEnabled,
        )
        SettingsDialogState.QuitDatePicker -> AppDatePickerDialog(
            initialDateMillis = if (uiState.quitDateMillis > 0L) uiState.quitDateMillis else System.currentTimeMillis(),
            onDateSelected = { utcMillis ->
                val resolvedMillis = resolveQuitTimestampFromPickerMillis(
                    utcPickerMillis = utcMillis,
                    preserveNowIfToday = true,
                )
                callbacks.onUpdateQuitDateMillis(resolvedMillis)
                Toast.makeText(context, quitDateUpdatedToast, Toast.LENGTH_SHORT).show()
            },
            onDismissRequest = onDismiss,
        )
        SettingsDialogState.Backup -> BackupBottomSheet(
            onDismissRequest = {
                callbacks.onResetBackupState()
                onDismiss()
            },
            operationState = uiState.backupOperationState,
            onResetOperationState = callbacks.onResetBackupState,
            onBackupData = callbacks.onBackupData,
        )
        SettingsDialogState.Restore -> RestoreBottomSheet(
            onDismissRequest = {
                callbacks.onResetRestoreState()
                onDismiss()
            },
            operationState = uiState.restoreOperationState,
            onResetOperationState = callbacks.onResetRestoreState,
            onRestoreData = callbacks.onRestoreData,
        )
        SettingsDialogState.Language -> LanguageBottomSheet(
            onDismissRequest = onDismiss,
            onRecordLanguageChange = callbacks.onRecordLanguageChange,
        )
        SettingsDialogState.Pack -> PackSettingsBottomSheet(
            packPrice = uiState.packPrice,
            packSize = uiState.packSize,
            currency = uiState.currency,
            dailyLimit = uiState.dailyLimit,
            onUpdatePackDetails = callbacks.onUpdatePackDetails,
            onDismissRequest = onDismiss,
            vibrationEnabled = uiState.vibrationEnabled,
        )
        SettingsDialogState.ResetData -> ResetDataDialog(
            onConfirm = callbacks.onResetAllData,
            onDismissRequest = onDismiss,
            vibrationEnabled = uiState.vibrationEnabled,
        )
    }
}
