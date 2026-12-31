package com.smokingtracker.ui.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.hapticfeedback.HapticFeedback
import com.smokingtracker.HomeFabUiAction
import com.smokingtracker.data.AppMode
import com.smokingtracker.domain.home.HomeDayMetricsCalculator
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.startOfTodayMillis
import com.smokingtracker.ui.home.dialogs.TriggerSheetMode
import com.smokingtracker.ui.home.models.AppSnackbarVisuals
import com.smokingtracker.ui.home.models.HomeDialogState
import com.smokingtracker.ui.home.models.TriggerSubDialog
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Stable
internal class HomeScreenState(
    private val currentDateMillisState: MutableLongState,
    private val todayStartMsState: MutableLongState,
    private val resumeTickState: MutableIntState,
    private val dialogStateHolder: MutableState<HomeDialogState>,
    private val isProcessingAddState: MutableState<Boolean>,
    val snackbarHostState: SnackbarHostState,
) {
    private var lastAddActionTimeMs: Long = 0L
    private var undoSnackbarJob: Job? = null

    val currentDateMillis: Long
        get() = currentDateMillisState.longValue

    val todayStartMs: Long
        get() = todayStartMsState.longValue

    val resumeTick: Int
        get() = resumeTickState.intValue

    val dialogState: HomeDialogState
        get() = dialogStateHolder.value

    val isProcessingAdd: Boolean
        get() = isProcessingAddState.value

    val canGoNext: Boolean
        get() = startOfDayMillis(currentDateMillis) < todayStartMs

    fun onResume() {
        resumeTickState.intValue++
        refreshTodayIfRolledOver()
    }

    fun onMidnightRollover() {
        refreshTodayIfRolledOver()
    }

    private fun refreshTodayIfRolledOver() {
        val freshTodayStart = startOfTodayMillis()
        if (freshTodayStart != todayStartMs) {
            if (startOfDayMillis(currentDateMillis) == todayStartMs) {
                currentDateMillisState.longValue = System.currentTimeMillis()
            }
            todayStartMsState.longValue = freshTodayStart
        }
    }

    fun onPreviousDay() {
        currentDateMillisState.longValue = HomeDayMetricsCalculator.shiftSelectedDateByDays(
            currentDateMillis = currentDateMillis,
            deltaDays = -1,
        )
    }

    fun onNextDay() {
        if (canGoNext) {
            currentDateMillisState.longValue = HomeDayMetricsCalculator.shiftSelectedDateByDays(
                currentDateMillis = currentDateMillis,
                deltaDays = 1,
            )
        }
    }

    fun onDatePicked(utcMillis: Long) {
        currentDateMillisState.longValue = resolveQuitTimestampFromPickerMillis(
            utcPickerMillis = utcMillis,
            preserveNowIfToday = true,
        )
    }

    fun onFabAction(action: HomeFabUiAction, appMode: AppMode) {
        val pendingLogTime = HomeDayMetricsCalculator.resolveSelectedDateTimestamp(currentDateMillis)
        dialogStateHolder.value = when (action) {
            is HomeFabUiAction.OpenSmokedDialog -> if (appMode == AppMode.SMOKE_FREE) {
                HomeDialogState.Relapse(pendingLogTime = pendingLogTime, initialTrigger = null)
            } else {
                HomeDialogState.TriggerSheet(
                    mode = TriggerSheetMode.SMOKED,
                    pendingLogTime = pendingLogTime,
                    startInMindfulPause = false,
                )
            }
            is HomeFabUiAction.OpenResistedTriggerDialog -> HomeDialogState.TriggerSheet(
                mode = TriggerSheetMode.RESISTED,
                pendingLogTime = pendingLogTime,
                startInMindfulPause = false,
            )
            is HomeFabUiAction.OpenMindfulPauseDialog -> HomeDialogState.TriggerSheet(
                mode = TriggerSheetMode.SMOKED,
                pendingLogTime = pendingLogTime,
                startInMindfulPause = true,
                mindfulPauseTrigger = null,
            )
        }
    }

    fun resolveEffectiveLogTime(pendingLogTime: Long): Long =
        if (pendingLogTime > 0L) pendingLogTime else HomeDayMetricsCalculator.resolveSelectedDateTimestamp(currentDateMillis)

    fun openDatePicker() {
        dialogStateHolder.value = HomeDialogState.DatePicker
    }

    fun dismissDialog() {
        dialogStateHolder.value = HomeDialogState.None
        isProcessingAddState.value = false
    }

    fun openAddCustomTrigger() {
        val current = dialogStateHolder.value
        if (current is HomeDialogState.TriggerSheet) {
            dialogStateHolder.value = current.copy(subDialog = TriggerSubDialog.AddCustomTrigger)
        }
    }

    fun dismissSubDialog() {
        val current = dialogStateHolder.value
        if (current is HomeDialogState.TriggerSheet) {
            dialogStateHolder.value = current.copy(subDialog = TriggerSubDialog.None)
        }
    }

    fun openRelapse(pendingLogTime: Long, trigger: String?) {
        dialogStateHolder.value = HomeDialogState.Relapse(
            pendingLogTime = pendingLogTime,
            initialTrigger = trigger,
        )
        isProcessingAddState.value = false
    }

    fun openLimitWarning(trigger: String?, clearMindfulPause: Boolean = false) {
        val current = dialogStateHolder.value
        if (current is HomeDialogState.TriggerSheet) {
            dialogStateHolder.value = current.copy(
                startInMindfulPause = if (clearMindfulPause) false else current.startInMindfulPause,
                mindfulPauseTrigger = if (clearMindfulPause) null else current.mindfulPauseTrigger,
                subDialog = TriggerSubDialog.DailyLimitWarning(pendingTrigger = trigger),
            )
        }
    }

    fun resetProcessingAdd() {
        isProcessingAddState.value = false
    }

    fun canRunDebouncedAdd(nowMs: Long = System.currentTimeMillis()): Boolean =
        !isProcessingAdd && (nowMs - lastAddActionTimeMs) >= ADD_ACTION_DEBOUNCE_MS

    fun tryRunDebouncedAdd(block: () -> Unit): Boolean {
        val nowMs = System.currentTimeMillis()
        if (!canRunDebouncedAdd(nowMs)) return false
        isProcessingAddState.value = true
        lastAddActionTimeMs = nowMs
        try {
            block()
        } finally {
            isProcessingAddState.value = false
        }
        return true
    }

    fun showResistedFeedback(
        scope: CoroutineScope,
        message: String,
        vibrationEnabled: Boolean,
        haptic: HapticFeedback,
    ) {
        HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic)
        scope.launch {
            snackbarHostState.showSnackbar(
                AppSnackbarVisuals(
                    message = message,
                    duration = SnackbarDuration.Short,
                    icon = Icons.Filled.Shield,
                    isError = false,
                ),
            )
        }
    }

    fun showUndoDeleteSnackbar(
        scope: CoroutineScope,
        message: String,
        actionLabel: String,
        onUndo: () -> Unit,
    ) {
        undoSnackbarJob?.cancel()
        snackbarHostState.currentSnackbarData?.dismiss()
        undoSnackbarJob = scope.launch {
            val result = snackbarHostState.showSnackbar(
                AppSnackbarVisuals(
                    message = message,
                    actionLabel = actionLabel,
                    duration = SnackbarDuration.Short,
                    icon = Icons.Filled.Delete,
                    isError = true,
                ),
            )
            if (result == SnackbarResult.ActionPerformed) {
                onUndo()
            }
        }
    }

    companion object {
        private const val ADD_ACTION_DEBOUNCE_MS = 400L
    }
}

@Composable
internal fun rememberHomeScreenState(): HomeScreenState {
    val currentDateMillisState = rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    val todayStartMsState = remember { mutableLongStateOf(startOfTodayMillis()) }
    val resumeTickState = remember { mutableIntStateOf(0) }
    val dialogStateHolder = rememberSaveable(stateSaver = HomeDialogState.Saver) {
        mutableStateOf(HomeDialogState.None)
    }
    val isProcessingAddState = remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    return remember(
        currentDateMillisState,
        todayStartMsState,
        resumeTickState,
        dialogStateHolder,
        isProcessingAddState,
        snackbarHostState,
    ) {
        HomeScreenState(
            currentDateMillisState = currentDateMillisState,
            todayStartMsState = todayStartMsState,
            resumeTickState = resumeTickState,
            dialogStateHolder = dialogStateHolder,
            isProcessingAddState = isProcessingAddState,
            snackbarHostState = snackbarHostState,
        )
    }
}
