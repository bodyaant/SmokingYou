package com.smokingtracker.ui.home.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import com.smokingtracker.HomeViewModel
import com.smokingtracker.R
import com.smokingtracker.data.AppMode
import com.smokingtracker.ui.AddTriggerDialog
import com.smokingtracker.ui.TaperingCheckInBottomSheet
import com.smokingtracker.ui.designsystem.AppDatePickerDialog
import com.smokingtracker.ui.home.HomeScreenState
import com.smokingtracker.ui.home.models.HomeDialogState
import com.smokingtracker.ui.home.models.HomeUiState
import com.smokingtracker.ui.home.models.TriggerSubDialog
import com.smokingtracker.ui.theme.HapticFeedbackHelper

@Composable
internal fun HomeDialogsHost(
    screenState: HomeScreenState,
    uiState: HomeUiState,
    selectedDateSmokedCount: Int,
    viewModel: HomeViewModel?,
    vibrationEnabled: Boolean,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val resistedSuccessMsg = stringResource(R.string.resisted_craving_success)
    val latestAppMode by rememberUpdatedState(uiState.appMode)

    val triggerSheet = screenState.dialogState as? HomeDialogState.TriggerSheet
    val relapseDialog = screenState.dialogState as? HomeDialogState.Relapse
    val limitWarning = triggerSheet?.subDialog as? TriggerSubDialog.DailyLimitWarning
    val showAddTrigger = triggerSheet?.subDialog is TriggerSubDialog.AddCustomTrigger

    val attemptLogSmoking: (String?, Boolean) -> Unit = { triggerKey, clearMindfulPause ->
        val pendingTime = triggerSheet?.pendingLogTime ?: 0L
        if (latestAppMode == AppMode.SMOKE_FREE) {
            screenState.openRelapse(pendingTime, triggerKey)
        } else if (screenState.canRunDebouncedAdd()) {
            if (uiState.dailyLimit in 1..selectedDateSmokedCount) {
                HapticFeedbackHelper.performError(vibrationEnabled, haptic)
                screenState.openLimitWarning(triggerKey, clearMindfulPause = clearMindfulPause)
            } else {
                screenState.tryRunDebouncedAdd {
                    HapticFeedbackHelper.performNeutralLog(vibrationEnabled, haptic, context)
                    val targetLogTime = screenState.resolveEffectiveLogTime(pendingTime)
                    viewModel?.addSmokingEntryWithTrigger(targetLogTime, triggerKey)
                    screenState.dismissDialog()
                }
            }
        }
    }

    if (showAddTrigger) {
        AddTriggerDialog(
            customTriggers = uiState.customTriggers,
            vibrationEnabled = vibrationEnabled,
            playSuccessHaptic = false,
            onDismiss = screenState::dismissSubDialog,
            onConfirm = { name ->
                viewModel?.addCustomTrigger(name) { added ->
                    if (added != null) {
                        screenState.dismissSubDialog()
                        if (triggerSheet.mode == TriggerSheetMode.RESISTED) {
                            val targetLogTime = screenState.resolveEffectiveLogTime(triggerSheet.pendingLogTime)
                            viewModel.addResistedEntry(added, targetLogTime)
                            screenState.dismissDialog()
                            screenState.showResistedFeedback(scope, resistedSuccessMsg, vibrationEnabled, haptic)
                        } else {
                            attemptLogSmoking(added, false)
                        }
                    }
                }
            },
        )
    }

    DailyLimitWarningDialog(
        visible = limitWarning != null,
        isProcessingAdd = screenState.isProcessingAdd,
        vibrationEnabled = vibrationEnabled,
        onConfirm = {
            val pendingTime = triggerSheet?.pendingLogTime ?: 0L
            val pendingTrigger = limitWarning?.pendingTrigger
            screenState.tryRunDebouncedAdd {
                val targetLogTime = screenState.resolveEffectiveLogTime(pendingTime)
                viewModel?.addSmokingEntryWithTrigger(targetLogTime, pendingTrigger)
                screenState.dismissDialog()
            }
        },
        onDismiss = {
            screenState.dismissSubDialog()
            screenState.resetProcessingAdd()
        },
    )

    if (screenState.dialogState is HomeDialogState.DatePicker) {
        AppDatePickerDialog(
            initialDateMillis = screenState.currentDateMillis,
            onDateSelected = screenState::onDatePicked,
            onDismissRequest = screenState::dismissDialog,
        )
    }

    HomeTriggerBottomSheet(
        visible = triggerSheet != null,
        activeTriggers = uiState.activeTriggers,
        startInMindfulPause = triggerSheet?.startInMindfulPause ?: false,
        mindfulPauseTrigger = triggerSheet?.mindfulPauseTrigger,
        mode = triggerSheet?.mode ?: TriggerSheetMode.SMOKED,
        vibrationEnabled = vibrationEnabled,
        onDismiss = screenState::dismissDialog,
        onSelectTrigger = { triggerKey ->
            val currentSheet = triggerSheet ?: return@HomeTriggerBottomSheet
            if (currentSheet.mode == TriggerSheetMode.RESISTED) {
                val targetLogTime = screenState.resolveEffectiveLogTime(currentSheet.pendingLogTime)
                viewModel?.addResistedEntry(triggerKey, targetLogTime)
                screenState.dismissDialog()
                screenState.showResistedFeedback(scope, resistedSuccessMsg, vibrationEnabled, haptic)
            } else {
                attemptLogSmoking(triggerKey, false)
            }
        },
        onAddCustomTrigger = screenState::openAddCustomTrigger,
        onMindfulPauseSuccess = { trigger ->
            val targetLogTime = screenState.resolveEffectiveLogTime(triggerSheet?.pendingLogTime ?: 0L)
            viewModel?.recordMindfulPauseResisted(trigger, targetLogTime)
            screenState.dismissDialog()
            screenState.showResistedFeedback(scope, resistedSuccessMsg, vibrationEnabled, haptic)
        },
        onMindfulPauseFailure = { trigger ->
            attemptLogSmoking(trigger, true)
        },
    )

    RelapseConfirmationBottomSheet(
        visible = relapseDialog != null,
        activeTriggers = uiState.activeTriggers,
        initialTrigger = relapseDialog?.initialTrigger,
        vibrationEnabled = vibrationEnabled,
        onOneTimeSlip = { chosenTrigger ->
            val targetLogTime = screenState.resolveEffectiveLogTime(relapseDialog?.pendingLogTime ?: 0L)
            viewModel?.recordRelapse(
                timestamp = targetLogTime,
                trigger = chosenTrigger,
                switchToTracking = false,
            )
            screenState.dismissDialog()
        },
        onSwitchToTracking = { chosenTrigger ->
            val targetLogTime = screenState.resolveEffectiveLogTime(relapseDialog?.pendingLogTime ?: 0L)
            viewModel?.recordRelapse(
                timestamp = targetLogTime,
                trigger = chosenTrigger,
                switchToTracking = true,
            )
            screenState.dismissDialog()
        },
        onDismiss = screenState::dismissDialog,
    )

    if (uiState.showTaperingCheckIn) {
        TaperingCheckInBottomSheet(
            currentLimit = uiState.dailyLimit,
            intervalDays = uiState.taperingIntervalDays,
            compliance = uiState.taperingCompliance,
            onReduceLimit = { viewModel?.acceptTaperingReduction() },
            onKeepLimit = { viewModel?.keepTaperingLimit() },
            onSnooze = { viewModel?.snoozeTaperingCheckIn() },
            onDismiss = { viewModel?.dismissTaperingCheckIn() },
            vibrationEnabled = vibrationEnabled,
        )
    }
}
