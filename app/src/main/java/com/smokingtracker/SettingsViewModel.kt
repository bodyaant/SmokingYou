package com.smokingtracker

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.AppMode
import com.smokingtracker.data.FontPreset
import com.smokingtracker.data.QuickAddWidgetAction
import com.smokingtracker.data.ThemePreference
import com.smokingtracker.data.manager.GitHubUpdateManager
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.NotificationPreferences
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.data.repository.TriggerRepository
import com.smokingtracker.notification.OngoingNotificationManager
import com.smokingtracker.widget.WidgetUpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    private val repository: SmokingRepository,
    private val triggerRepository: TriggerRepository,
    private val themePreferences: ThemePreferences,
    private val userPreferences: UserPreferences,
    private val notificationPreferences: NotificationPreferences,
    private val appMetaPreferences: AppMetaPreferences,
    private val updateManager: GitHubUpdateManager,
    private val achievementsCoordinator: AchievementsCoordinator,
    private val backupManager: BackupManager,
    private val ongoingNotificationManager: OngoingNotificationManager,
    private val widgetUpdateManager: WidgetUpdateManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    private val backupRestoreMutex = Mutex()
    private val resetMutex = Mutex()
    private val languageChangeMutex = Mutex()

    @Volatile
    private var lastRecordedLanguageTag: String? = null

    private val _backupOperationState = MutableStateFlow<BackupRestoreUiState>(BackupRestoreUiState.Idle)
    val backupOperationState: StateFlow<BackupRestoreUiState> = _backupOperationState.asStateFlow()

    private val _restoreOperationState = MutableStateFlow<BackupRestoreUiState>(BackupRestoreUiState.Idle)
    val restoreOperationState: StateFlow<BackupRestoreUiState> = _restoreOperationState.asStateFlow()

    private val _pendingPostRestoreNotificationPrompt = MutableStateFlow(false)
    val pendingPostRestoreNotificationPrompt: StateFlow<Boolean> = _pendingPostRestoreNotificationPrompt.asStateFlow()

    val themePreference: StateFlow<ThemePreference> = themePreferences.appTheme.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ThemePreference.SYSTEM
    )

    val fontPreset: StateFlow<FontPreset> = themePreferences.fontPreset.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FontPreset.SYSTEM
    )

    val vibrationEnabled: StateFlow<Boolean> = themePreferences.vibrationEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val dailyLimit: StateFlow<Int> = userPreferences.dailyLimit.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val packPrice: StateFlow<Float> = userPreferences.packPrice.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0.0f
    )

    val packSize: StateFlow<Int> = userPreferences.packSize.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences.DEFAULT_PACK_SIZE
    )

    val currency: StateFlow<String> = userPreferences.currency.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences.DEFAULT_CURRENCY
    )

    val checkUpdatesOnStart: StateFlow<Boolean> = appMetaPreferences.checkUpdatesOnStart.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val updateCheckState: StateFlow<UpdateCheckState> = updateManager.updateCheckState

    val taperingPlanEnabled: StateFlow<Boolean> = userPreferences.taperingPlanEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val taperingIntervalDays: StateFlow<Int> = userPreferences.taperingIntervalDays.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences.DEFAULT_TAPERING_INTERVAL_DAYS
    )

    val pacingTimerEnabled: StateFlow<Boolean> = userPreferences.pacingTimerEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val wakingSchedule: StateFlow<WakingSchedule> = userPreferences.wakingSchedule.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WakingSchedule.DEFAULT
    )

    val hasHistoricalBaseline: StateFlow<Boolean> = userPreferences.hasHistoricalBaseline.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val historicalStartDate: StateFlow<Long> = userPreferences.historicalStartDate.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0L
    )

    val historicalDailyAvg: StateFlow<Int> = userPreferences.historicalDailyAvg.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val customTriggers: StateFlow<List<String>> = triggerRepository.customTriggers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val disabledDefaultTriggers: StateFlow<Set<String>> = triggerRepository.disabledDefaultTriggers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val ongoingNotificationEnabled: StateFlow<Boolean> = notificationPreferences.ongoingNotificationEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val notificationLowPriority: StateFlow<Boolean> = notificationPreferences.notificationLowPriority.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val notificationShowTimer: StateFlow<Boolean> = notificationPreferences.notificationShowTimer.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val notificationShowProgress: StateFlow<Boolean> = notificationPreferences.notificationShowProgress.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val notificationShowAddButton: StateFlow<Boolean> = notificationPreferences.notificationShowAddButton.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val notificationShowResistButton: StateFlow<Boolean> = notificationPreferences.notificationShowResistButton.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val notificationShowPacing: StateFlow<Boolean> = notificationPreferences.notificationShowPacing.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val widgetShowResistButton: StateFlow<Boolean> = userPreferences.widgetShowResistButton.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val showLimitOnGraph: StateFlow<Boolean> = userPreferences.showLimitOnGraph.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val appMode: StateFlow<AppMode> = userPreferences.appMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppMode.TRACKING
    )

    val quitDateMillis: StateFlow<Long> = userPreferences.quitDateMillis.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0L
    )

    val quickAddWidgetAction: StateFlow<QuickAddWidgetAction> = userPreferences.quickAddWidgetAction.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = QuickAddWidgetAction.LOG_SMOKE
    )

    private fun safeLaunch(
        dispatcher: CoroutineDispatcher = ioDispatcher,
        block: suspend CoroutineScope.() -> Unit
    ): Job = viewModelScope.launch(dispatcher) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error in SettingsViewModel coroutine", e)
        }
    }

    suspend fun addCustomTriggerSuspend(name: String): String? = withContext(ioDispatcher) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return@withContext null
        triggerRepository.addCustomTrigger(cleanName)
    }

    fun addCustomTrigger(name: String, onResult: (String?) -> Unit = {}) {
        safeLaunch(ioDispatcher) {
            val cleanName = name.trim()
            if (cleanName.isEmpty()) {
                withContext(mainDispatcher) {
                    onResult(null)
                }
                return@safeLaunch
            }
            val added = triggerRepository.addCustomTrigger(cleanName)
            withContext(mainDispatcher) {
                onResult(added)
            }
        }
    }

    fun removeCustomTrigger(name: String) {
        safeLaunch(ioDispatcher) {
            triggerRepository.removeCustomTrigger(name)
        }
    }

    fun toggleDefaultTrigger(key: String, isEnabled: Boolean) {
        safeLaunch(ioDispatcher) {
            triggerRepository.toggleDefaultTrigger(key, isEnabled)
        }
    }

    fun setTaperingPlanSettings(enabled: Boolean, intervalDays: Int) {
        val safeIntervalDays = com.smokingtracker.domain.statistics.TaperingCalculator.validateIntervalDays(intervalDays)
        safeLaunch(ioDispatcher) {
            val wasEnabled = userPreferences.taperingPlanEnabled.first()
            userPreferences.setTaperingPlanEnabled(enabled)
            userPreferences.setTaperingIntervalDays(safeIntervalDays)
            val now = System.currentTimeMillis()
            val lastCheckin = userPreferences.lastTaperingCheckinDate.first()
            if (enabled) {
                if (!wasEnabled || lastCheckin <= 0L || lastCheckin > now) {
                    userPreferences.updateLastTaperingCheckinDate(now)
                    userPreferences.updateTaperingSnoozeUntil(0L)
                }
            } else {
                userPreferences.updateTaperingSnoozeUntil(0L)
            }
        }
    }

    fun updateOngoingNotificationEnabled(enabled: Boolean) {
        safeLaunch(ioDispatcher) {
            notificationPreferences.saveOngoingNotificationEnabled(enabled)
            ongoingNotificationManager.update()
        }
    }

    fun dismissPostRestoreNotificationPrompt() {
        _pendingPostRestoreNotificationPrompt.value = false
    }

    fun refreshOngoingNotification(refreshChannels: Boolean = false) {
        ongoingNotificationManager.update(refreshChannels = refreshChannels)
    }

    fun enableRestoredOngoingNotification() {
        _pendingPostRestoreNotificationPrompt.value = false
        safeLaunch(ioDispatcher) {
            notificationPreferences.saveOngoingNotificationEnabled(true)
            ongoingNotificationManager.updateSuspend(refreshChannels = true)
        }
    }

    fun updateNotificationLowPriority(lowPriority: Boolean) {
        safeLaunch(ioDispatcher) {
            notificationPreferences.saveNotificationLowPriority(lowPriority)
            ongoingNotificationManager.update()
        }
    }

    fun updateNotificationShowTimer(show: Boolean) {
        safeLaunch(ioDispatcher) {
            notificationPreferences.saveNotificationShowTimer(show)
            ongoingNotificationManager.update()
        }
    }

    fun updateNotificationShowProgress(show: Boolean) {
        safeLaunch(ioDispatcher) {
            notificationPreferences.saveNotificationShowProgress(show)
            ongoingNotificationManager.update()
        }
    }

    fun updateNotificationShowAddButton(show: Boolean) {
        safeLaunch(ioDispatcher) {
            notificationPreferences.saveNotificationShowAddButton(show)
            ongoingNotificationManager.update()
        }
    }

    fun updateNotificationShowResistButton(show: Boolean) {
        safeLaunch(ioDispatcher) {
            notificationPreferences.saveNotificationShowResistButton(show)
            ongoingNotificationManager.update()
        }
    }

    fun updateNotificationShowPacing(show: Boolean) {
        safeLaunch(ioDispatcher) {
            notificationPreferences.saveNotificationShowPacing(show)
            ongoingNotificationManager.update()
        }
    }

    fun updateWidgetShowResistButton(show: Boolean) {
        safeLaunch(ioDispatcher) {
            userPreferences.saveWidgetShowResistButton(show)
            widgetUpdateManager.updateAllAsync()
        }
    }

    fun updateQuickAddWidgetAction(action: QuickAddWidgetAction) {
        safeLaunch(ioDispatcher) {
            userPreferences.setQuickAddWidgetAction(action)
            widgetUpdateManager.updateAllAsync(forceStaticWidgets = true)
        }
    }

    fun switchToSmokeFreeMode(
        quitDateMillis: Long = System.currentTimeMillis(),
        suppressAchievementAlerts: Boolean = true
    ) {
        val now = System.currentTimeMillis()
        val validQuit = quitDateMillis.takeIf { it in 1L..now } ?: now
        safeLaunch(ioDispatcher) {
            userPreferences.switchToSmokeFreeMode(
                quitDateMillis = validQuit,
                defaultWidgetAction = QuickAddWidgetAction.LOG_RESIST
            )
            achievementsCoordinator.checkAndUpdateSuspend(suppressAlerts = suppressAchievementAlerts)
            ongoingNotificationManager.update()
            widgetUpdateManager.updateAllAsync(forceStaticWidgets = true)
        }
    }

    fun switchToTrackingMode() {
        safeLaunch(ioDispatcher) {
            userPreferences.switchToTrackingMode(defaultWidgetAction = QuickAddWidgetAction.LOG_SMOKE)
            achievementsCoordinator.checkAndUpdateSuspend()
            ongoingNotificationManager.update()
            widgetUpdateManager.updateAllAsync(forceStaticWidgets = true)
        }
    }

    fun updateQuitDateMillis(
        timestamp: Long,
        suppressAchievementAlerts: Boolean = true
    ) {
        val now = System.currentTimeMillis()
        if (timestamp <= 0L || timestamp > now) return
        safeLaunch(ioDispatcher) {
            userPreferences.setQuitDateMillis(timestamp)
            achievementsCoordinator.checkAndUpdateSuspend(suppressAlerts = suppressAchievementAlerts)
            ongoingNotificationManager.update()
            widgetUpdateManager.updateAllAsync()
        }
    }

    fun updateThemePreference(theme: ThemePreference) {
        safeLaunch(ioDispatcher) {
            val currentTheme = themePreferences.appTheme.first()
            if (currentTheme == theme) return@safeLaunch
            themePreferences.saveThemePreference(theme)
            appMetaPreferences.recordThemeOrLangChange()
            achievementsCoordinator.checkAndUpdateSuspend()
            widgetUpdateManager.updateAllAsync(forceStaticWidgets = true)
        }
    }

    fun setShowLimitOnGraph(enabled: Boolean) {
        safeLaunch(ioDispatcher) {
            userPreferences.setShowLimitOnGraph(enabled)
        }
    }

    fun setDailyLimit(limit: Int) {
        if (limit < 0) {
            Log.w(TAG, "Ignoring negative daily limit: $limit")
            return
        }
        safeLaunch(ioDispatcher) {
            val oldLimit = userPreferences.dailyLimit.first()
            userPreferences.setDailyLimit(limit)
            if (limit == 0) {
                userPreferences.setTaperingPlanEnabled(false)
                userPreferences.updateTaperingSnoozeUntil(0L)
                userPreferences.setPacingTimerEnabled(false)
            } else if (oldLimit != limit && userPreferences.taperingPlanEnabled.first()) {
                userPreferences.updateLastTaperingCheckinDate(System.currentTimeMillis())
                userPreferences.updateTaperingSnoozeUntil(0L)
            }
            ongoingNotificationManager.update()
            widgetUpdateManager.updateAllAsync()
            achievementsCoordinator.checkAndUpdateSuspend()
        }
    }

    fun saveDailyLimitSettings(
        limit: Int,
        taperingEnabled: Boolean,
        taperingIntervalDays: Int,
        showLimitOnGraph: Boolean,
        pacingEnabled: Boolean,
        wakingSchedule: WakingSchedule,
    ) {
        if (limit < 0) {
            Log.w(TAG, "Ignoring negative daily limit: $limit")
            return
        }
        val safeIntervalDays = com.smokingtracker.domain.statistics.TaperingCalculator.validateIntervalDays(taperingIntervalDays)
        val safeSchedule = wakingSchedule.sanitized()
        val finalTapering = limit > 0 && taperingEnabled
        val finalPacing = limit > 0 && pacingEnabled
        safeLaunch(ioDispatcher) {
            val oldLimit = userPreferences.dailyLimit.first()
            val wasTaperingEnabled = userPreferences.taperingPlanEnabled.first()
            userPreferences.setDailyLimit(limit)
            userPreferences.setTaperingPlanEnabled(finalTapering)
            userPreferences.setTaperingIntervalDays(safeIntervalDays)
            val now = System.currentTimeMillis()
            val lastCheckin = userPreferences.lastTaperingCheckinDate.first()
            if (finalTapering) {
                if (!wasTaperingEnabled || oldLimit != limit || lastCheckin <= 0L || lastCheckin > now) {
                    userPreferences.updateLastTaperingCheckinDate(now)
                    userPreferences.updateTaperingSnoozeUntil(0L)
                }
            } else {
                userPreferences.updateTaperingSnoozeUntil(0L)
            }
            userPreferences.setShowLimitOnGraph(showLimitOnGraph)
            userPreferences.setPacingSettings(enabled = finalPacing, schedule = safeSchedule)
            ongoingNotificationManager.update()
            widgetUpdateManager.updateAllAsync()
            achievementsCoordinator.checkAndUpdateSuspend()
        }
    }

    fun updateFontPreset(preset: FontPreset) {
        safeLaunch(ioDispatcher) {
            themePreferences.saveFontPreset(preset)
        }
    }

    fun updatePackDetails(price: Float, size: Int, curr: String) {
        if (!price.isFinite() || price < 0f || size <= 0) {
            Log.w(TAG, "Ignoring invalid pack details: price=$price, size=$size")
            return
        }
        val safeCurrency = curr.trim().ifEmpty { UserPreferences.DEFAULT_CURRENCY }
        safeLaunch(ioDispatcher) {
            val oldPrice = userPreferences.packPrice.first()
            userPreferences.savePackDetails(price, size, safeCurrency)
            if (oldPrice > 0f && price > 0f && price != oldPrice) {
                appMetaPreferences.setHasChangedPackPrice(true)
            }
            achievementsCoordinator.checkAndUpdateSuspend()
            widgetUpdateManager.updateAllAsync()
        }
    }

    fun updateCheckUpdatesOnStart(enabled: Boolean) {
        safeLaunch(ioDispatcher) {
            appMetaPreferences.saveCheckUpdatesOnStart(enabled)
        }
    }

    fun checkForUpdates(isManual: Boolean) {
        safeLaunch(ioDispatcher) {
            updateManager.checkForUpdatesWithState(isManual)
        }
    }

    fun resetUpdateCheckState() {
        updateManager.resetUpdateCheckState()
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
        onError: () -> Unit = {}
    ) {
        viewModelScope.launch(ioDispatcher) {
            if (!backupRestoreMutex.tryLock()) {
                Log.w(TAG, "Backup or restore operation already in progress")
                withContext(mainDispatcher) {
                    onError()
                }
                return@launch
            }
            _backupOperationState.value = BackupRestoreUiState.Loading
            try {
                backupManager.backup(uri)
                _backupOperationState.value = BackupRestoreUiState.Done()
                withContext(mainDispatcher) {
                    onSuccess()
                }
            } catch (e: CancellationException) {
                _backupOperationState.value = BackupRestoreUiState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Backup failed for uri=$uri", e)
                val errorMessage = e.localizedMessage ?: e.message
                _backupOperationState.value = BackupRestoreUiState.Error(errorMessage)
                withContext(mainDispatcher) {
                    onError()
                }
            } finally {
                backupRestoreMutex.unlock()
            }
        }
    }

    fun restoreData(
        uri: Uri,
        onSuccess: () -> Unit = {},
        onError: () -> Unit = {}
    ) {
        viewModelScope.launch(ioDispatcher) {
            if (!backupRestoreMutex.tryLock()) {
                Log.w(TAG, "Backup or restore operation already in progress")
                withContext(mainDispatcher) {
                    onError()
                }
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
                withContext(mainDispatcher) {
                    onSuccess()
                }
            } catch (e: CancellationException) {
                _restoreOperationState.value = BackupRestoreUiState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Restore failed for uri=$uri", e)
                val errorMessage = e.localizedMessage ?: e.message
                _restoreOperationState.value = BackupRestoreUiState.Error(errorMessage)
                withContext(mainDispatcher) {
                    onError()
                }
            } finally {
                backupRestoreMutex.unlock()
            }
        }
    }

    fun recordLanguageChange(languageTag: String) {
        val cleanTag = languageTag.trim()
        safeLaunch(ioDispatcher) {
            languageChangeMutex.withLock {
                val previousStoredTag = themePreferences.appLanguageTag.first()?.trim().orEmpty()
                val previousInMemoryTag = lastRecordedLanguageTag
                if (cleanTag.equals(previousStoredTag, ignoreCase = true) ||
                    (previousInMemoryTag != null && cleanTag.equals(previousInMemoryTag, ignoreCase = true))
                ) {
                    return@withLock
                }
                lastRecordedLanguageTag = cleanTag
                themePreferences.saveAppLanguageTag(cleanTag)
                appMetaPreferences.recordThemeOrLangChange()
                achievementsCoordinator.checkAndUpdateSuspend()
                ongoingNotificationManager.update(refreshChannels = true)
                widgetUpdateManager.updateAllAsync(forceStaticWidgets = true)
            }
        }
    }

    fun saveBaseline(
        startDate: Long,
        dailyAvg: Int
    ) {
        val now = System.currentTimeMillis()
        if (!isValidHistoricalStartDate(startDate, now) || dailyAvg <= 0) {
            Log.w(TAG, "Ignoring invalid baseline: startDate=$startDate, dailyAvg=$dailyAvg")
            return
        }
        safeLaunch(ioDispatcher) {
            val mode = userPreferences.appMode.first()
            val quitDate = userPreferences.quitDateMillis.first()
            if (mode == AppMode.SMOKE_FREE && quitDate in 1L..now && startDate >= startOfDayMillis(quitDate)) {
                Log.w(TAG, "Ignoring baseline startDate after quitDateMillis: startDate=$startDate, quitDate=$quitDate")
                return@safeLaunch
            }
            userPreferences.saveHistoricalBaseline(
                startDate = startDate,
                dailyAvg = dailyAvg
            )
            achievementsCoordinator.checkAndUpdateSuspend()
            widgetUpdateManager.updateAllAsync()
        }
    }

    fun clearHistoricalBaseline() {
        safeLaunch(ioDispatcher) {
            userPreferences.clearHistoricalBaseline()
            achievementsCoordinator.checkAndUpdateSuspend()
            widgetUpdateManager.updateAllAsync()
        }
    }

    fun resetAllSmokingData() {
        safeLaunch(ioDispatcher) {
            resetMutex.withLock {
                val cleared = repository.clearAllEntries()
                if (!cleared) {
                    Log.e(TAG, "Aborting resetAllSmokingData because repository.clearAllEntries() failed")
                    return@withLock
                }
                userPreferences.resetUserData()
                appMetaPreferences.resetAppMeta()
                notificationPreferences.resetNotificationPreferences()
                triggerRepository.clearTriggers()
                ongoingNotificationManager.update()
                widgetUpdateManager.updateAllAsync(forceStaticWidgets = true)
            }
        }
    }

    companion object {
        private const val TAG = "SettingsViewModel"
    }
}
