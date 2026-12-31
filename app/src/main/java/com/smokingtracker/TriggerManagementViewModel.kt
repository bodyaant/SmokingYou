package com.smokingtracker

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.repository.TriggerRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class TriggerManagementUiState(
    val customTriggers: List<String> = emptyList(),
    val disabledDefaultTriggers: Set<String> = emptySet(),
    val vibrationEnabled: Boolean = true,
)

class TriggerManagementViewModel(
    private val triggerRepository: TriggerRepository,
    themePreferences: ThemePreferences,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
) : ViewModel() {

    val uiState: StateFlow<TriggerManagementUiState> = combine(
        triggerRepository.customTriggers,
        triggerRepository.disabledDefaultTriggers,
        themePreferences.vibrationEnabled,
    ) { customTriggers, disabledDefaultTriggers, vibrationEnabled ->
        TriggerManagementUiState(
            customTriggers = customTriggers,
            disabledDefaultTriggers = disabledDefaultTriggers,
            vibrationEnabled = vibrationEnabled,
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TriggerManagementUiState(),
        )

    fun addCustomTrigger(name: String, onResult: (String?) -> Unit = {}) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val cleanName = name.trim()
                if (cleanName.isEmpty()) {
                    withContext(mainDispatcher) { onResult(null) }
                    return@launch
                }
                val added = triggerRepository.addCustomTrigger(cleanName)
                withContext(mainDispatcher) { onResult(added) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error adding custom trigger", e)
            }
        }
    }

    fun removeCustomTrigger(name: String) {
        viewModelScope.launch(ioDispatcher) {
            try {
                triggerRepository.removeCustomTrigger(name)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error removing custom trigger", e)
            }
        }
    }

    fun toggleDefaultTrigger(key: String, isEnabled: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            try {
                triggerRepository.toggleDefaultTrigger(key, isEnabled)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error toggling default trigger", e)
            }
        }
    }

    companion object {
        private const val TAG = "TriggerManagementVM"
    }
}
