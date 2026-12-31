package com.smokingtracker.ui.settings.models

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.smokingtracker.BackupRestoreUiState
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.UserPreferences

@Immutable
data class SettingsUiState(
    val appMode: AppMode = AppMode.TRACKING,
    val quitDateMillis: Long = 0L,
    val dailyLimit: Int = 0,
    val packPrice: Float = 0.0f,
    val packSize: Int = UserPreferences.DEFAULT_PACK_SIZE,
    val currency: String = UserPreferences.DEFAULT_CURRENCY,
    val taperingPlanEnabled: Boolean = false,
    val taperingIntervalDays: Int = UserPreferences.DEFAULT_TAPERING_INTERVAL_DAYS,
    val hasHistoricalBaseline: Boolean = false,
    val historicalStartDate: Long = 0L,
    val historicalDailyAvg: Int = 0,
    val customTriggers: List<String> = emptyList(),
    val disabledDefaultTriggers: Set<String> = emptySet(),
    val ongoingNotificationEnabled: Boolean = false,
    val notificationLowPriority: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val checkUpdatesOnStart: Boolean = false,
    val backupOperationState: BackupRestoreUiState = BackupRestoreUiState.Idle,
    val restoreOperationState: BackupRestoreUiState = BackupRestoreUiState.Idle,
    val pendingPostRestoreNotificationPrompt: Boolean = false,
)

internal sealed interface SettingsDialogState {
    data object None : SettingsDialogState
    data object AppMode : SettingsDialogState
    data object QuitDatePicker : SettingsDialogState
    data object Backup : SettingsDialogState
    data object Restore : SettingsDialogState
    data object Language : SettingsDialogState
    data object Pack : SettingsDialogState
    data object ResetData : SettingsDialogState

    companion object {
        private const val KIND_NONE = "none"
        private const val KIND_APP_MODE = "app_mode"
        private const val KIND_QUIT_DATE_PICKER = "quit_date_picker"
        private const val KIND_BACKUP = "backup"
        private const val KIND_RESTORE = "restore"
        private const val KIND_LANGUAGE = "language"
        private const val KIND_PACK = "pack"
        private const val KIND_RESET_DATA = "reset_data"

        val Saver: Saver<SettingsDialogState, Any> = listSaver(
            save = { state ->
                val token = when (state) {
                    None -> KIND_NONE
                    AppMode -> KIND_APP_MODE
                    QuitDatePicker -> KIND_QUIT_DATE_PICKER
                    Backup -> KIND_BACKUP
                    Restore -> KIND_RESTORE
                    Language -> KIND_LANGUAGE
                    Pack -> KIND_PACK
                    ResetData -> KIND_RESET_DATA
                }
                listOf(token)
            },
            restore = { saved ->
                when (saved.firstOrNull()) {
                    KIND_APP_MODE -> AppMode
                    KIND_QUIT_DATE_PICKER -> QuitDatePicker
                    KIND_BACKUP -> Backup
                    KIND_RESTORE -> Restore
                    KIND_LANGUAGE -> Language
                    KIND_PACK -> Pack
                    KIND_RESET_DATA -> ResetData
                    else -> None
                }
            },
        )
    }
}

@Immutable
internal data class SettingsHubCallbacks(
    val onResetBackupState: () -> Unit = {},
    val onResetRestoreState: () -> Unit = {},
    val onSwitchToSmokeFreeMode: (Long) -> Unit = {},
    val onSwitchToTrackingMode: () -> Unit = {},
    val onUpdateQuitDateMillis: (Long) -> Unit = {},
    val onUpdatePackDetails: (Float, Int, String) -> Unit = { _, _, _ -> },
    val onBackupData: (Uri, () -> Unit, () -> Unit) -> Unit = { _, _, _ -> },
    val onRestoreData: (Uri, () -> Unit, () -> Unit) -> Unit = { _, _, _ -> },
    val onRecordLanguageChange: (String) -> Unit = {},
    val onNavigateToAbout: () -> Unit = {},
    val onNavigateToAppearance: () -> Unit = {},
    val onNavigateToDailyLimit: () -> Unit = {},
    val onNavigateToBaseline: () -> Unit = {},
    val onNavigateToNotifications: () -> Unit = {},
    val onNavigateToTriggers: () -> Unit = {},
    val onNavigateToWidgets: () -> Unit = {},
    val onResetAllData: () -> Unit = {},
)
