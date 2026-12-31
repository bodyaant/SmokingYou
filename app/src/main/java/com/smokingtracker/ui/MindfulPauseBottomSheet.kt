package com.smokingtracker.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.ui.home.pause.MindfulBreathingIndicator
import com.smokingtracker.ui.home.pause.MindfulPauseCompletionActions
import com.smokingtracker.ui.home.pause.MindfulPauseEffects
import com.smokingtracker.ui.home.pause.MindfulPauseHeader
import com.smokingtracker.ui.home.pause.MindfulPauseRunningActions
import com.smokingtracker.ui.home.pause.rememberMindfulPauseState
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.MindfulBreathPhase
import com.smokingtracker.ui.theme.Spacing

@Composable
fun MindfulPauseContent(
    selectedTrigger: String?,
    activeTriggers: List<TriggerItem> = emptyList(),
    vibrationEnabled: Boolean = LocalVibrationEnabled.current,
    onDismiss: () -> Unit,
    onSuccess: (String?) -> Unit,
    onFailure: (String?) -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val state = rememberMindfulPauseState(selectedTrigger)

    MindfulPauseEffects(
        state = state,
        vibrationEnabled = vibrationEnabled,
    )

    val phaseLabel = if (state.isTimerFinished) {
        stringResource(R.string.mindful_pause_well_done)
    } else {
        when (state.breathStep.phase) {
            MindfulBreathPhase.INHALE -> stringResource(R.string.mindful_pause_breathe_in)
            MindfulBreathPhase.HOLD -> stringResource(R.string.mindful_pause_hold_breath)
            MindfulBreathPhase.EXHALE -> stringResource(R.string.mindful_pause_breathe_out)
        }
    }
    val tipText = stringResource(state.currentTipResId)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MindfulPauseHeader()
        Spacer(modifier = Modifier.height(Spacing.lg))
        MindfulBreathingIndicator(
            progressProvider = { state.progress },
            secondsRemaining = state.secondsRemaining,
            isTimerFinished = state.isTimerFinished,
            phaseLabel = phaseLabel,
            tipText = tipText,
        )
        Spacer(modifier = Modifier.height(Spacing.xl))

        if (!state.isTimerFinished) {
            MindfulPauseRunningActions(
                onAdd15Seconds = state::extendBy15Seconds,
                onFinishEarly = {
                    HapticFeedbackHelper.cancel(context)
                    HapticFeedbackHelper.performMindfulComplete(vibrationEnabled, haptic, context)
                    state.markFinished()
                },
            )
        } else {
            MindfulPauseCompletionActions(
                activeTriggers = activeTriggers,
                chosenTrigger = state.chosenTrigger,
                isActionHandled = state.isActionHandled,
                vibrationEnabled = vibrationEnabled,
                onToggleTrigger = state::toggleTrigger,
                onResisted = {
                    if (state.tryConsumeAction()) {
                        onSuccess(state.chosenTrigger)
                    }
                },
                onSmokedAfterAll = {
                    if (state.tryConsumeAction()) {
                        onFailure(state.chosenTrigger)
                    }
                },
            )
        }
    }
}
