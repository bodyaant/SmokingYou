package com.smokingtracker

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.NotificationPreferences
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.repository.TriggerRepository
import com.smokingtracker.domain.settings.SettingsDataResetter
import com.smokingtracker.domain.settings.SettingsMutationCoordinator
import com.smokingtracker.ui.settings.models.SettingsUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

sealed interface BackupRestoreUiState {
    data object Idle : BackupRestoreUiState
    data object Loading : BackupRestoreUiState
    data class Done(
        val requiresActivityRecreate: Boolean = false,
        val needsNotificationPermission: Boolean = false,
    ) : BackupRestoreUiState
    data class Error(val message: String? = null) : BackupRestoreUiState
}

class SettingsViewModel(
    userPreferences: UserPreferences,
    triggerRepository: TriggerRepository,
    themePreferences: ThemePreferences,
    notificationPreferences: NotificationPreferences,
    appMetaPreferences: AppMetaPreferences,
    private val backupManager: BackupManager,
    private val mutationCoordinator: SettingsMutationCoordinator,
    private val dataResetter: SettingsDataResetter,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
) : ViewModel() {

    private val backupRestoreMutex = Mutex()

    private val _backupOperationState = MutableStateFlow<BackupRestoreUiState>(BackupRestoreUiState.Idle)
    private val _restoreOperationState = MutableStateFlow<BackupRestoreUiState>(BackupRestoreUiState.Idle)
    private val _pendingPostRestoreNotificationPrompt = MutableStateFlow(false)

    private val modePackSlice: Flow<ModePackSlice> = combine(
        userPreferences.appMode,
        userPreferences.quitDateMillis,
        userPreferences.dailyLimit,
        userPreferences.packPrice,
        combine(userPreferences.packSize, userPreferences.currency) { size, currency -> size to currency },
    ) { appMode, quitDateMillis, dailyLimit, packPrice, (packSize, currency) ->
        ModePackSlice(appMode, quitDateMillis, dailyLimit, packPrice, packSize, currency)
    }

    private val goalsSlice: Flow<GoalsSlice> = combine(
        userPreferences.taperingPlanEnabled,
        userPreferences.taperingIntervalDays,
        userPreferences.hasHistoricalBaseline,
        userPreferences.historicalStartDate,
        userPreferences.historicalDailyAvg,
    ) { taperingEnabled, taperingIntervalDays, hasBaseline, startDate, dailyAvg ->
        GoalsSlice(taperingEnabled, taperingIntervalDays, hasBaseline, startDate, dailyAvg)
    }

    private val triggersMetaSlice: Flow<TriggersMetaSlice> = combine(
        triggerRepository.customTriggers,
        triggerRepository.disabledDefaultTriggers,
        notificationPreferences.ongoingNotificationEnabled,
        notificationPreferences.notificationLowPriority,
        combine(themePreferences.vibrationEnabled, appMetaPreferences.checkUpdatesOnStart) { vib, updates ->
            vib to updates
        },
    ) { customTriggers, disabledDefaults, notifEnabled, lowPriority, (vibrationEnabled, checkUpdatesOnStart) ->
        TriggersMetaSlice(customTriggers, disabledDefaults, notifEnabled, lowPriority, vibrationEnabled, checkUpdatesOnStart)
    }

    private val operationSlice: Flow<OperationSlice> = combine(
        _backupOperationState,
        _restoreOperationState,
        _pendingPostRestoreNotificationPrompt,
    ) { backupState, restoreState, pendingPrompt ->
        OperationSlice(backupState, restoreState, pendingPrompt)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        modePackSlice,
        goalsSlice,
        triggersMetaSlice,
        operationSlice,
    ) { modePack, goals, triggersMeta, ops ->
        SettingsUiState(
            appMode = modePack.appMode,
            quitDateMillis = modePack.quitDateMillis,
            dailyLimit = modePack.dailyLimit,
            packPrice = modePack.packPrice,
            packSize = modePack.packSize,
            currency = modePack.currency,
            taperingPlanEnabled = goals.taperingPlanEnabled,
            taperingIntervalDays = goals.taperingIntervalDays,
            hasHistoricalBaseline = goals.hasHistoricalBaseline,
            historicalStartDate = goals.historicalStartDate,
            historicalDailyAvg = goals.historicalDailyAvg,
            customTriggers = triggersMeta.customTriggers,
            disabledDefaultTriggers = triggersMeta.disabledDefaultTriggers,
            ongoingNotificationEnabled = triggersMeta.ongoingNotificationEnabled,
            notificationLowPriority = triggersMeta.notificationLowPriority,
            vibrationEnabled = triggersMeta.vibrationEnabled,
            checkUpdatesOnStart = triggersMeta.checkUpdatesOnStart,
            backupOperationState = ops.backupState,
            restoreOperationState = ops.restoreState,
            pendingPostRestoreNotificationPrompt = ops.pendingPostRestoreNotificationPrompt,
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SettingsUiState(),
        )

    fun dismissPostRestoreNotificationPrompt() {
        _pendingPostRestoreNotificationPrompt.value = false
    }

    fun refreshOngoingNotification(refreshChannels: Boolean = false) {
        mutationCoordinator.refreshOngoingNotification(refreshChannels = refreshChannels)
    }

    fun enableRestoredOngoingNotification() {
        _pendingPostRestoreNotificationPrompt.value = false
        safeLaunch {
            mutationCoordinator.enableRestoredOngoingNotification()
        }
    }

    fun switchToSmokeFreeMode(
        quitDateMillis: Long = System.currentTimeMillis(),
        suppressAchievementAlerts: Boolean = true,
    ) {
        safeLaunch {
            mutationCoordinator.switchToSmokeFreeMode(quitDateMillis, suppressAchievementAlerts)
        }
    }

    fun switchToTrackingMode() {
        safeLaunch {
            mutationCoordinator.switchToTrackingMode()
        }
    }

    fun updateQuitDateMillis(
        timestamp: Long,
        suppressAchievementAlerts: Boolean = true,
    ) {
        safeLaunch {
            mutationCoordinator.updateQuitDateMillis(timestamp, suppressAchievementAlerts)
        }
    }

    fun updatePackDetails(price: Float, size: Int, curr: String) {
        safeLaunch {
            val updated = mutationCoordinator.updatePackDetails(price, size, curr)
            if (!updated) {
                Log.w(TAG, "Ignoring invalid pack details: price=$price, size=$size")
            }
        }
    }

    fun updateCheckUpdatesOnStart(enabled: Boolean) {
        safeLaunch {
            mutationCoordinator.updateCheckUpdatesOnStart(enabled)
        }
    }

    fun recordLanguageChange(languageTag: String) {
        safeLaunch {
            mutationCoordinator.recordLanguageChange(languageTag)
        }
    }

    fun resetBackupOperationState() {
        _backupOperationState.value = BackupRestoreUiState.Idle
    }

    fun resetRestoreOperationState() {
        _restoreOperationState.value = BackupRestoreUiState.Idle
    }

    fun backupData(
        uri: Uri,
        onSuccess: () -> Unit = {},
        onError: () -> Unit = {},
    ) {
        viewModelScope.launch(ioDispatcher) {
            if (!backupRestoreMutex.tryLock()) {
                Log.w(TAG, "Backup or restore operation already in progress")
                withContext(mainDispatcher) { onError() }
                return@launch
            }
            _backupOperationState.value = BackupRestoreUiState.Loading
            try {
                backupManager.backup(uri)
                _backupOperationState.value = BackupRestoreUiState.Done()
                withContext(mainDispatcher) { onSuccess() }
            } catch (e: CancellationException) {
                _backupOperationState.value = BackupRestoreUiState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Backup failed for uri=$uri", e)
                _backupOperationState.value = BackupRestoreUiState.Error(e.localizedMessage ?: e.message)
                withContext(mainDispatcher) { onError() }
            } finally {
                backupRestoreMutex.unlock()
            }
        }
    }

    fun restoreData(
        uri: Uri,
        onSuccess: () -> Unit = {},
        onError: () -> Unit = {},
    ) {
        viewModelScope.launch(ioDispatcher) {
            if (!backupRestoreMutex.tryLock()) {
                Log.w(TAG, "Backup or restore operation already in progress")
                withContext(mainDispatcher) { onError() }
                return@launch
            }
            _restoreOperationState.value = BackupRestoreUiState.Loading
            try {
                val result = backupManager.restore(uri)
                _restoreOperationState.value = BackupRestoreUiState.Done(
                    requiresActivityRecreate = result.requiresActivityRecreate,
                    needsNotificationPermission = result.needsNotificationPermission,
                )
                if (result.needsNotificationPermission) {
                    _pendingPostRestoreNotificationPrompt.value = true
                }
                withContext(mainDispatcher) { onSuccess() }
            } catch (e: CancellationException) {
                _restoreOperationState.value = BackupRestoreUiState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Restore failed for uri=$uri", e)
                _restoreOperationState.value = BackupRestoreUiState.Error(e.localizedMessage ?: e.message)
                withContext(mainDispatcher) { onError() }
            } finally {
                backupRestoreMutex.unlock()
            }
        }
    }

    fun resetAllSmokingData() {
        safeLaunch {
            dataResetter.resetAllSmokingData()
        }
    }

    private fun safeLaunch(
        dispatcher: CoroutineDispatcher = ioDispatcher,
        block: suspend CoroutineScope.() -> Unit,
    ): Job = viewModelScope.launch(dispatcher) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error in SettingsViewModel coroutine", e)
        }
    }

    private data class ModePackSlice(
        val appMode: AppMode,
        val quitDateMillis: Long,
        val dailyLimit: Int,
        val packPrice: Float,
        val packSize: Int,
        val currency: String,
    )

    private data class GoalsSlice(
        val taperingPlanEnabled: Boolean,
        val taperingIntervalDays: Int,
        val hasHistoricalBaseline: Boolean,
        val historicalStartDate: Long,
        val historicalDailyAvg: Int,
    )

    private data class TriggersMetaSlice(
        val customTriggers: List<String>,
        val disabledDefaultTriggers: Set<String>,
        val ongoingNotificationEnabled: Boolean,
        val notificationLowPriority: Boolean,
        val vibrationEnabled: Boolean,
        val checkUpdatesOnStart: Boolean,
    )

    private data class OperationSlice(
        val backupState: BackupRestoreUiState,
        val restoreState: BackupRestoreUiState,
        val pendingPostRestoreNotificationPrompt: Boolean,
    )

    companion object {
        private const val TAG = "SettingsViewModel"
    }
}
