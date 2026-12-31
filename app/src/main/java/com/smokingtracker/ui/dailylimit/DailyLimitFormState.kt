package com.smokingtracker.ui.dailylimit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.ui.components.statistics.currencySymbol

@Immutable
internal data class DailyLimitFormSource(
    val dailyLimit: Int,
    val taperingPlanEnabled: Boolean,
    val taperingIntervalDays: Int,
    val showLimitOnGraph: Boolean,
    val pacingTimerEnabled: Boolean,
    val wakingSchedule: WakingSchedule,
)

@Immutable
internal data class DailyLimitSavePayload(
    val dailyLimit: Int,
    val taperingPlanEnabled: Boolean,
    val taperingIntervalDays: Int,
    val showLimitOnGraph: Boolean,
    val pacingTimerEnabled: Boolean,
    val wakingSchedule: WakingSchedule,
)

@Stable
internal class DailyLimitFormState(
    initialUserModified: Boolean = false,
    initialLimitEnabled: Boolean = false,
    initialLimitValue: Int = TaperingCalculator.DEFAULT_DAILY_LIMIT,
    initialTaperingEnabled: Boolean = false,
    initialTaperingInterval: Int = TaperingCalculator.DEFAULT_INTERVAL_DAYS,
    initialLimitOnGraphEnabled: Boolean = true,
    initialPacingEnabled: Boolean = false,
    initialWakingSchedule: WakingSchedule = WakingSchedule.DEFAULT,
) {
    var userModified by mutableStateOf(initialUserModified)
        private set
    var limitEnabled by mutableStateOf(initialLimitEnabled)
        private set
    var limitValue by mutableIntStateOf(normalizeDailyLimitValue(initialLimitValue))
        private set
    var taperingEnabled by mutableStateOf(initialTaperingEnabled)
        private set
    var taperingInterval by mutableIntStateOf(normalizeTaperingInterval(initialTaperingInterval))
        private set
    var limitOnGraphEnabled by mutableStateOf(initialLimitOnGraphEnabled)
        private set
    var pacingEnabled by mutableStateOf(initialPacingEnabled)
        private set
    var wakingSchedule by mutableStateOf(initialWakingSchedule.sanitized())
        private set

    fun onLimitEnabledChange(enabled: Boolean) {
        userModified = true
        limitEnabled = enabled
    }

    fun onLimitValueChange(value: Int) {
        userModified = true
        limitValue = value
    }

    fun onLimitOnGraphChange(enabled: Boolean) {
        userModified = true
        limitOnGraphEnabled = enabled
    }

    fun onTaperingEnabledChange(enabled: Boolean) {
        userModified = true
        taperingEnabled = enabled
    }

    fun onTaperingIntervalChange(intervalDays: Int) {
        userModified = true
        taperingInterval = normalizeTaperingInterval(intervalDays)
    }

    fun onPacingEnabledChange(enabled: Boolean) {
        userModified = true
        pacingEnabled = enabled
    }

    fun onWakingScheduleChange(updated: WakingSchedule) {
        userModified = true
        wakingSchedule = updated.sanitized()
    }

    fun syncFromSource(source: DailyLimitFormSource) {
        if (userModified) return
        limitEnabled = source.dailyLimit > 0
        limitValue = normalizeDailyLimitValue(source.dailyLimit)
        taperingEnabled = source.taperingPlanEnabled && source.dailyLimit > 0
        taperingInterval = normalizeTaperingInterval(source.taperingIntervalDays)
        limitOnGraphEnabled = source.showLimitOnGraph
        pacingEnabled = source.pacingTimerEnabled && source.dailyLimit > 0
        wakingSchedule = source.wakingSchedule.sanitized()
    }

    fun buildSavePayload(): DailyLimitSavePayload = DailyLimitSavePayload(
        dailyLimit = if (limitEnabled) limitValue else 0,
        taperingPlanEnabled = limitEnabled && taperingEnabled,
        taperingIntervalDays = normalizeTaperingInterval(taperingInterval),
        showLimitOnGraph = limitOnGraphEnabled,
        pacingTimerEnabled = limitEnabled && pacingEnabled,
        wakingSchedule = wakingSchedule.sanitized(),
    )

    companion object {
        fun normalizeDailyLimitValue(dailyLimit: Int): Int =
            if (dailyLimit > 0) dailyLimit else TaperingCalculator.DEFAULT_DAILY_LIMIT

        fun normalizeTaperingInterval(intervalDays: Int): Int =
            if (intervalDays in TaperingCalculator.MIN_INTERVAL_DAYS..TaperingCalculator.MAX_INTERVAL_DAYS) {
                intervalDays
            } else {
                TaperingCalculator.DEFAULT_INTERVAL_DAYS
            }

        fun resolveCurrencySymbol(currencyCode: String): String =
            if (currencyCode.isNotEmpty()) currencySymbol(currencyCode) else ""

        fun fromSource(source: DailyLimitFormSource): DailyLimitFormState = DailyLimitFormState(
            initialUserModified = false,
            initialLimitEnabled = source.dailyLimit > 0,
            initialLimitValue = normalizeDailyLimitValue(source.dailyLimit),
            initialTaperingEnabled = source.taperingPlanEnabled && source.dailyLimit > 0,
            initialTaperingInterval = normalizeTaperingInterval(source.taperingIntervalDays),
            initialLimitOnGraphEnabled = source.showLimitOnGraph,
            initialPacingEnabled = source.pacingTimerEnabled && source.dailyLimit > 0,
            initialWakingSchedule = source.wakingSchedule.sanitized(),
        )

        val Saver: Saver<DailyLimitFormState, Any> = listSaver(
            save = { state ->
                listOf(
                    state.userModified,
                    state.limitEnabled,
                    state.limitValue,
                    state.taperingEnabled,
                    state.taperingInterval,
                    state.limitOnGraphEnabled,
                    state.pacingEnabled,
                    state.wakingSchedule.toJson(),
                )
            },
            restore = { saved ->
                if (saved.size < 8) {
                    DailyLimitFormState()
                } else {
                    DailyLimitFormState(
                        initialUserModified = (saved[0] as? Boolean) ?: false,
                        initialLimitEnabled = (saved[1] as? Boolean) ?: false,
                        initialLimitValue = normalizeDailyLimitValue(
                            (saved[2] as? Int) ?: TaperingCalculator.DEFAULT_DAILY_LIMIT,
                        ),
                        initialTaperingEnabled = (saved[3] as? Boolean) ?: false,
                        initialTaperingInterval = normalizeTaperingInterval(
                            (saved[4] as? Int) ?: TaperingCalculator.DEFAULT_INTERVAL_DAYS,
                        ),
                        initialLimitOnGraphEnabled = (saved[5] as? Boolean) ?: true,
                        initialPacingEnabled = (saved[6] as? Boolean) ?: false,
                        initialWakingSchedule = WakingSchedule.fromJsonOrDefault(saved[7] as? String),
                    )
                }
            },
        )
    }
}

@Composable
internal fun rememberDailyLimitFormState(source: DailyLimitFormSource): DailyLimitFormState {
    val state = rememberSaveable(saver = DailyLimitFormState.Saver) {
        DailyLimitFormState.fromSource(source)
    }
    LaunchedEffect(source) {
        state.syncFromSource(source)
    }
    return state
}
