package com.smokingtracker

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.notification.OngoingNotificationManager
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

@Immutable
data class DailyLimitUiState(
    val dailyLimit: Int = 0,
    val taperingPlanEnabled: Boolean = false,
    val taperingIntervalDays: Int = UserPreferences.DEFAULT_TAPERING_INTERVAL_DAYS,
    val showLimitOnGraph: Boolean = true,
    val pacingTimerEnabled: Boolean = false,
    val wakingSchedule: WakingSchedule = WakingSchedule.DEFAULT,
    val packPrice: Float = 0.0f,
    val packSize: Int = UserPreferences.DEFAULT_PACK_SIZE,
    val currency: String = UserPreferences.DEFAULT_CURRENCY,
)

class DailyLimitViewModel(
    private val userPreferences: UserPreferences,
    private val achievementsCoordinator: AchievementsCoordinator,
    private val ongoingNotificationManager: OngoingNotificationManager,
    private val widgetUpdateManager: WidgetUpdateManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val limitSlice = combine(
        userPreferences.dailyLimit,
        userPreferences.taperingPlanEnabled,
        userPreferences.taperingIntervalDays,
        userPreferences.showLimitOnGraph,
        userPreferences.pacingTimerEnabled,
    ) { dailyLimit, taperingPlanEnabled, taperingIntervalDays, showLimitOnGraph, pacingTimerEnabled ->
        LimitSlice(dailyLimit, taperingPlanEnabled, taperingIntervalDays, showLimitOnGraph, pacingTimerEnabled)
    }

    private val packSlice = combine(
        userPreferences.wakingSchedule,
        userPreferences.packPrice,
        userPreferences.packSize,
        userPreferences.currency,
    ) { wakingSchedule, packPrice, packSize, currency ->
        PackSlice(wakingSchedule, packPrice, packSize, currency)
    }

    val uiState: StateFlow<DailyLimitUiState> = combine(limitSlice, packSlice) { limit, pack ->
        DailyLimitUiState(
            dailyLimit = limit.dailyLimit,
            taperingPlanEnabled = limit.taperingPlanEnabled,
            taperingIntervalDays = limit.taperingIntervalDays,
            showLimitOnGraph = limit.showLimitOnGraph,
            pacingTimerEnabled = limit.pacingTimerEnabled,
            wakingSchedule = pack.wakingSchedule,
            packPrice = pack.packPrice,
            packSize = pack.packSize,
            currency = pack.currency,
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DailyLimitUiState(),
        )

    fun saveDailyLimitSettings(
        limit: Int,
        taperingEnabled: Boolean,
        taperingIntervalDays: Int,
        showLimitOnGraph: Boolean,
        pacingEnabled: Boolean,
        wakingSchedule: WakingSchedule,
    ) {
        val sanitized = sanitizeDailyLimitSettings(
            limit = limit,
            taperingEnabled = taperingEnabled,
            taperingIntervalDays = taperingIntervalDays,
            showLimitOnGraph = showLimitOnGraph,
            pacingEnabled = pacingEnabled,
            wakingSchedule = wakingSchedule,
        ) ?: run {
            Log.w(TAG, "Ignoring negative daily limit: $limit")
            return
        }

        viewModelScope.launch(ioDispatcher) {
            try {
                val oldLimit = userPreferences.dailyLimit.first()
                val wasTaperingEnabled = userPreferences.taperingPlanEnabled.first()
                userPreferences.setDailyLimit(sanitized.limit)
                userPreferences.setTaperingPlanEnabled(sanitized.taperingEnabled)
                userPreferences.setTaperingIntervalDays(sanitized.taperingIntervalDays)
                val now = System.currentTimeMillis()
                val lastCheckin = userPreferences.lastTaperingCheckinDate.first()
                if (sanitized.taperingEnabled) {
                    if (shouldResetTaperingCheckIn(oldLimit, sanitized.limit, wasTaperingEnabled, true, lastCheckin, now)) {
                        userPreferences.updateLastTaperingCheckinDate(now)
                        userPreferences.updateTaperingSnoozeUntil(0L)
                    }
                } else {
                    userPreferences.updateTaperingSnoozeUntil(0L)
                }
                userPreferences.setShowLimitOnGraph(sanitized.showLimitOnGraph)
                userPreferences.setPacingSettings(enabled = sanitized.pacingEnabled, schedule = sanitized.wakingSchedule)
                ongoingNotificationManager.update()
                widgetUpdateManager.updateAllAsync()
                achievementsCoordinator.checkAndUpdateSuspend()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error saving daily limit settings", e)
            }
        }
    }

    private data class LimitSlice(
        val dailyLimit: Int,
        val taperingPlanEnabled: Boolean,
        val taperingIntervalDays: Int,
        val showLimitOnGraph: Boolean,
        val pacingTimerEnabled: Boolean,
    )

    private data class PackSlice(
        val wakingSchedule: WakingSchedule,
        val packPrice: Float,
        val packSize: Int,
        val currency: String,
    )

    internal data class SanitizedDailyLimitSettings(
        val limit: Int,
        val taperingEnabled: Boolean,
        val taperingIntervalDays: Int,
        val showLimitOnGraph: Boolean,
        val pacingEnabled: Boolean,
        val wakingSchedule: WakingSchedule,
    )

    internal companion object {
        private const val TAG = "DailyLimitViewModel"

        internal fun sanitizeDailyLimitSettings(
            limit: Int,
            taperingEnabled: Boolean,
            taperingIntervalDays: Int,
            showLimitOnGraph: Boolean,
            pacingEnabled: Boolean,
            wakingSchedule: WakingSchedule,
        ): SanitizedDailyLimitSettings? {
            if (limit < 0) return null
            return SanitizedDailyLimitSettings(
                limit = limit,
                taperingEnabled = limit > 0 && taperingEnabled,
                taperingIntervalDays = TaperingCalculator.validateIntervalDays(taperingIntervalDays),
                showLimitOnGraph = showLimitOnGraph,
                pacingEnabled = limit > 0 && pacingEnabled,
                wakingSchedule = wakingSchedule.sanitized(),
            )
        }

        internal fun shouldResetTaperingCheckIn(
            oldLimit: Int,
            newLimit: Int,
            wasTaperingEnabled: Boolean,
            finalTapering: Boolean,
            lastCheckinMillis: Long,
            nowMillis: Long,
        ): Boolean = finalTapering && (
            !wasTaperingEnabled ||
                oldLimit != newLimit ||
                lastCheckinMillis <= 0L ||
                lastCheckinMillis > nowMillis
            )
    }
}
