package com.smokingtracker

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.NotificationPreferences
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.notification.OngoingNotificationManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class NotificationSettingsUiState(
    val enabled: Boolean = false,
    val lowPriority: Boolean = true,
    val showTimer: Boolean = true,
    val showProgress: Boolean = true,
    val showAddButton: Boolean = true,
    val showResistButton: Boolean = false,
    val showPacing: Boolean = true,
    val pacingTimerEnabled: Boolean = false,
    val dailyLimit: Int = 0,
    val appMode: AppMode = AppMode.TRACKING,
    val vibrationEnabled: Boolean = true,
)

class NotificationSettingsViewModel(
    private val notificationPreferences: NotificationPreferences,
    private val userPreferences: UserPreferences,
    private val themePreferences: ThemePreferences,
    private val ongoingNotificationManager: OngoingNotificationManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val coreSlice = combine(
        notificationPreferences.ongoingNotificationEnabled,
        notificationPreferences.notificationLowPriority,
        notificationPreferences.notificationShowTimer,
        notificationPreferences.notificationShowProgress,
        notificationPreferences.notificationShowAddButton,
    ) { enabled, lowPriority, showTimer, showProgress, showAddButton ->
        CoreSlice(enabled, lowPriority, showTimer, showProgress, showAddButton)
    }

    private val actionSlice = combine(
        notificationPreferences.notificationShowResistButton,
        notificationPreferences.notificationShowPacing,
        userPreferences.pacingTimerEnabled,
        userPreferences.dailyLimit,
    ) { showResistButton, showPacing, pacingTimerEnabled, dailyLimit ->
        ActionSlice(showResistButton, showPacing, pacingTimerEnabled, dailyLimit)
    }

    val uiState: StateFlow<NotificationSettingsUiState> = combine(
        coreSlice,
        actionSlice,
        userPreferences.appMode,
        themePreferences.vibrationEnabled,
    ) { core, actions, appMode, vibrationEnabled ->
        NotificationSettingsUiState(
            enabled = core.enabled,
            lowPriority = core.lowPriority,
            showTimer = core.showTimer,
            showProgress = core.showProgress,
            showAddButton = core.showAddButton,
            showResistButton = actions.showResistButton,
            showPacing = actions.showPacing,
            pacingTimerEnabled = actions.pacingTimerEnabled,
            dailyLimit = actions.dailyLimit,
            appMode = appMode,
            vibrationEnabled = vibrationEnabled,
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = NotificationSettingsUiState(),
        )

    fun updateOngoingNotificationEnabled(enabled: Boolean) = updateAndRefresh {
        notificationPreferences.saveOngoingNotificationEnabled(enabled)
    }

    fun updateNotificationLowPriority(lowPriority: Boolean) = updateAndRefresh {
        notificationPreferences.saveNotificationLowPriority(lowPriority)
    }

    fun updateNotificationShowTimer(show: Boolean) = updateAndRefresh {
        notificationPreferences.saveNotificationShowTimer(show)
    }

    fun updateNotificationShowProgress(show: Boolean) = updateAndRefresh {
        notificationPreferences.saveNotificationShowProgress(show)
    }

    fun updateNotificationShowAddButton(show: Boolean) = updateAndRefresh {
        notificationPreferences.saveNotificationShowAddButton(show)
    }

    fun updateNotificationShowResistButton(show: Boolean) = updateAndRefresh {
        notificationPreferences.saveNotificationShowResistButton(show)
    }

    fun updateNotificationShowPacing(show: Boolean) = updateAndRefresh {
        notificationPreferences.saveNotificationShowPacing(show)
    }

    fun refreshOngoingNotification(refreshChannels: Boolean = false) {
        ongoingNotificationManager.update(refreshChannels = refreshChannels)
    }

    private fun updateAndRefresh(block: suspend () -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            try {
                block()
                ongoingNotificationManager.update()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error updating notification setting", e)
            }
        }
    }

    private data class CoreSlice(
        val enabled: Boolean,
        val lowPriority: Boolean,
        val showTimer: Boolean,
        val showProgress: Boolean,
        val showAddButton: Boolean,
    )

    private data class ActionSlice(
        val showResistButton: Boolean,
        val showPacing: Boolean,
        val pacingTimerEnabled: Boolean,
        val dailyLimit: Int,
    )

    companion object {
        private const val TAG = "NotificationSettingsVM"
    }
}
