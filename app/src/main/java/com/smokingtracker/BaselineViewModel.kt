package com.smokingtracker

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.widget.WidgetUpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId

@Immutable
data class BaselineUiState(
    val hasHistoricalBaseline: Boolean = false,
    val historicalStartDate: Long = 0L,
    val historicalDailyAvg: Int = 0,
    val packPrice: Float = 0.0f,
    val packSize: Int = UserPreferences.DEFAULT_PACK_SIZE,
    val currency: String = UserPreferences.DEFAULT_CURRENCY,
    val appMode: AppMode = AppMode.TRACKING,
    val quitDateMillis: Long = 0L,
    val vibrationEnabled: Boolean = true,
)

class BaselineViewModel(
    private val userPreferences: UserPreferences,
    private val themePreferences: ThemePreferences,
    private val achievementsCoordinator: AchievementsCoordinator,
    private val widgetUpdateManager: WidgetUpdateManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val baselineSlice = combine(
        userPreferences.hasHistoricalBaseline,
        userPreferences.historicalStartDate,
        userPreferences.historicalDailyAvg,
        userPreferences.packPrice,
        userPreferences.packSize,
    ) { hasBaseline, startDate, dailyAvg, packPrice, packSize ->
        BaselineSlice(hasBaseline, startDate, dailyAvg, packPrice, packSize)
    }

    private val modeSlice = combine(
        userPreferences.currency,
        userPreferences.appMode,
        userPreferences.quitDateMillis,
        themePreferences.vibrationEnabled,
    ) { currency, appMode, quitDateMillis, vibrationEnabled ->
        ModeSlice(currency, appMode, quitDateMillis, vibrationEnabled)
    }

    val uiState: StateFlow<BaselineUiState> = combine(baselineSlice, modeSlice) { baseline, mode ->
        BaselineUiState(
            hasHistoricalBaseline = baseline.hasHistoricalBaseline,
            historicalStartDate = baseline.historicalStartDate,
            historicalDailyAvg = baseline.historicalDailyAvg,
            packPrice = baseline.packPrice,
            packSize = baseline.packSize,
            currency = mode.currency,
            appMode = mode.appMode,
            quitDateMillis = mode.quitDateMillis,
            vibrationEnabled = mode.vibrationEnabled,
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = BaselineUiState(),
        )

    fun saveBaseline(startDate: Long, dailyAvg: Int) {
        val now = System.currentTimeMillis()
        if (!isValidHistoricalStartDate(startDate, now) || dailyAvg <= 0) {
            Log.w(TAG, "Ignoring invalid baseline: startDate=$startDate, dailyAvg=$dailyAvg")
            return
        }
        viewModelScope.launch(ioDispatcher) {
            try {
                val mode = userPreferences.appMode.first()
                val quitDate = userPreferences.quitDateMillis.first()
                if (!isValidBaselineInput(startDate, dailyAvg, mode, quitDate, now)) {
                    Log.w(TAG, "Ignoring baseline startDate after quitDateMillis: startDate=$startDate, quitDate=$quitDate")
                    return@launch
                }
                userPreferences.saveHistoricalBaseline(startDate = startDate, dailyAvg = dailyAvg)
                achievementsCoordinator.checkAndUpdateSuspend()
                widgetUpdateManager.updateAllAsync()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error saving baseline", e)
            }
        }
    }

    fun clearHistoricalBaseline() {
        viewModelScope.launch(ioDispatcher) {
            try {
                userPreferences.clearHistoricalBaseline()
                achievementsCoordinator.checkAndUpdateSuspend()
                widgetUpdateManager.updateAllAsync()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error clearing baseline", e)
            }
        }
    }

    private data class BaselineSlice(
        val hasHistoricalBaseline: Boolean,
        val historicalStartDate: Long,
        val historicalDailyAvg: Int,
        val packPrice: Float,
        val packSize: Int,
    )

    private data class ModeSlice(
        val currency: String,
        val appMode: AppMode,
        val quitDateMillis: Long,
        val vibrationEnabled: Boolean,
    )

    internal companion object {
        private const val TAG = "BaselineViewModel"

        internal fun isValidBaselineInput(
            startDate: Long,
            dailyAvg: Int,
            appMode: AppMode,
            quitDateMillis: Long,
            nowMillis: Long = System.currentTimeMillis(),
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): Boolean {
            if (!isValidHistoricalStartDate(startDate, nowMillis) || dailyAvg <= 0) return false
            if (appMode == AppMode.SMOKE_FREE &&
                quitDateMillis in 1L..nowMillis &&
                startDate >= startOfDayMillis(quitDateMillis, zoneId)
            ) {
                return false
            }
            return true
        }
    }
}
