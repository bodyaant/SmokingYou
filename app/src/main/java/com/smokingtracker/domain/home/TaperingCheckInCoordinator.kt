package com.smokingtracker.domain.home

import com.smokingtracker.AchievementsCoordinator
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.domain.statistics.TaperingComplianceResult
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.widget.WidgetUpdateManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

data class TaperingCheckInState(
    val showCheckIn: Boolean = false,
    val compliance: TaperingComplianceResult? = null,
)

class TaperingCheckInCoordinator(
    private val repository: SmokingRepository,
    private val userPreferences: UserPreferences,
    private val appMetaPreferences: AppMetaPreferences,
    private val achievementsCoordinator: AchievementsCoordinator,
    private val widgetUpdateManager: WidgetUpdateManager,
) {
    private val taperingMutex = Mutex()
    private val _state = MutableStateFlow(TaperingCheckInState())
    val state: StateFlow<TaperingCheckInState> = _state.asStateFlow()

    suspend fun observeEligibility() {
        combine(
            appMetaPreferences.isRegistered,
            userPreferences.appMode,
            userPreferences.taperingPlanEnabled,
            userPreferences.dailyLimit,
            userPreferences.taperingIntervalDays,
        ) { isRegistered, appMode, taperingEnabled, dailyLimit, intervalDays ->
            TaperingEligibilityParams(
                isRegistered = isRegistered,
                appMode = appMode,
                taperingEnabled = taperingEnabled,
                dailyLimit = dailyLimit,
                intervalDays = intervalDays,
            )
        }
            .distinctUntilChanged()
            .collect { params ->
                if (!params.isRegistered ||
                    params.appMode == AppMode.SMOKE_FREE ||
                    !params.taperingEnabled ||
                    params.dailyLimit <= MIN_TAPERING_DAILY_LIMIT
                ) {
                    taperingMutex.withLock {
                        _state.value = TaperingCheckInState()
                    }
                } else {
                    evaluateEligibility()
                }
            }
    }

    suspend fun evaluateEligibility() {
        taperingMutex.withLock {
            if (!appMetaPreferences.isRegistered.first() || userPreferences.appMode.first() == AppMode.SMOKE_FREE) {
                _state.value = TaperingCheckInState()
                return@withLock
            }
            if (!userPreferences.taperingPlanEnabled.first()) {
                _state.value = TaperingCheckInState()
                return@withLock
            }

            val limit = userPreferences.dailyLimit.first()
            if (limit <= MIN_TAPERING_DAILY_LIMIT) {
                _state.value = TaperingCheckInState()
                return@withLock
            }

            val now = System.currentTimeMillis()
            val snoozeUntil = userPreferences.taperingSnoozeUntil.first()
            if (snoozeUntil > 0L && now < snoozeUntil) {
                _state.value = TaperingCheckInState()
                return@withLock
            }

            val intervalDays = userPreferences.taperingIntervalDays.first()
            val lastCheckin = userPreferences.lastTaperingCheckinDate.first()
            if (lastCheckin <= 0L || lastCheckin > now) {
                userPreferences.updateLastTaperingCheckinDate(now)
                _state.value = TaperingCheckInState()
                return@withLock
            }

            val smokedTimestamps = repository.nonResistedTimestamps.first()
            val result = TaperingCalculator.evaluateCompliance(
                entries = smokedTimestamps,
                currentLimit = limit,
                lastCheckinMillis = lastCheckin,
                intervalDays = intervalDays,
                nowMillis = now,
            )
            _state.value = if (result.isEligible) {
                TaperingCheckInState(showCheckIn = true, compliance = result)
            } else {
                TaperingCheckInState()
            }
        }
    }

    fun dismiss() {
        _state.value = _state.value.copy(showCheckIn = false)
    }

    suspend fun acceptReduction() {
        taperingMutex.withLock {
            val now = System.currentTimeMillis()
            val currentLimit = userPreferences.dailyLimit.first()
            userPreferences.updateTaperingSnoozeUntil(0L)
            _state.value = TaperingCheckInState()
            when {
                currentLimit > 1 -> {
                    userPreferences.setDailyLimit(currentLimit - 1)
                    userPreferences.updateLastTaperingCheckinDate(now)
                    achievementsCoordinator.checkAndUpdateSuspend()
                    widgetUpdateManager.updateAllAsync()
                }
                currentLimit == 1 -> {
                    userPreferences.switchToSmokeFreeMode(
                        quitDateMillis = now,
                        defaultWidgetAction = QuickAddWidgetAction.LOG_RESIST,
                    )
                    userPreferences.setTaperingPlanEnabled(false)
                    userPreferences.updateLastTaperingCheckinDate(now)
                    achievementsCoordinator.checkAndUpdateSuspend(suppressAlerts = false)
                    widgetUpdateManager.updateAllAsync(forceStaticWidgets = true)
                }
                else -> {
                    userPreferences.updateLastTaperingCheckinDate(now)
                }
            }
        }
    }

    suspend fun keepLimit() {
        taperingMutex.withLock {
            userPreferences.updateTaperingSnoozeUntil(0L)
            userPreferences.updateLastTaperingCheckinDate(System.currentTimeMillis())
            _state.value = TaperingCheckInState()
        }
    }

    suspend fun snooze() {
        taperingMutex.withLock {
            val safeInterval = TaperingCalculator.validateIntervalDays(userPreferences.taperingIntervalDays.first())
            val snoozeDays = minOf(SNOOZE_DAYS, safeInterval.toLong())
            val snoozeUntilMillis = startOfDayMillis(LocalDate.now().plusDays(snoozeDays))
            userPreferences.updateTaperingSnoozeUntil(snoozeUntilMillis)
            _state.value = TaperingCheckInState()
        }
    }

    suspend fun switchToTrackingUnderLock() {
        taperingMutex.withLock {
            userPreferences.switchToTrackingMode(defaultWidgetAction = QuickAddWidgetAction.LOG_SMOKE)
            _state.value = TaperingCheckInState()
        }
    }

    private data class TaperingEligibilityParams(
        val isRegistered: Boolean,
        val appMode: AppMode,
        val taperingEnabled: Boolean,
        val dailyLimit: Int,
        val intervalDays: Int,
    )

    companion object {
        private const val MIN_TAPERING_DAILY_LIMIT = 0
        private const val SNOOZE_DAYS = 3L
    }
}
