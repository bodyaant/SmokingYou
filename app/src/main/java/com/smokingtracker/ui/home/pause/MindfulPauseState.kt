package com.smokingtracker.ui.home.pause

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.smokingtracker.R
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.MindfulBreathStep
import kotlinx.coroutines.delay

@Stable
internal class MindfulPauseState(
    initialTrigger: String? = null,
    initialTotalSeconds: Int = INITIAL_DURATION_SECONDS,
    initialSecondsRemaining: Int = initialTotalSeconds,
    initialElapsedTimeMs: Long = 0L,
    initialIsTimerRunning: Boolean = true,
    initialIsTimerFinished: Boolean = false,
    initialIsActionHandled: Boolean = false,
    initialTipIndex: Int = 0,
) {
    var chosenTrigger by mutableStateOf(initialTrigger)
        private set
    var totalSeconds by mutableIntStateOf(initialTotalSeconds)
        private set
    var secondsRemaining by mutableIntStateOf(initialSecondsRemaining)
        private set
    var elapsedTimeMs by mutableLongStateOf(initialElapsedTimeMs)
        private set
    var isTimerRunning by mutableStateOf(initialIsTimerRunning)
        private set
    var isTimerFinished by mutableStateOf(initialIsTimerFinished)
        private set
    var isActionHandled by mutableStateOf(initialIsActionHandled)
        private set
    var tipIndex by mutableIntStateOf(initialTipIndex)
        private set

    var isResumed by mutableStateOf(true)
        private set
    var resumeBreathToken by mutableIntStateOf(0)
        private set
    private var lastHandledResumeToken: Int = 0

    val elapsedSeconds: Int
        get() = (totalSeconds - secondsRemaining).coerceAtLeast(0)

    val breathStep: MindfulBreathStep
        get() = HapticFeedbackHelper.resolveMindfulBreathStep(elapsedSeconds)

    val progress: Float
        get() = computeProgress(elapsedTimeMs, totalSeconds)

    val currentTipResId: Int
        get() = MOTIVATIONAL_TIP_RES_IDS[tipIndex.coerceIn(0, MOTIVATIONAL_TIP_RES_IDS.lastIndex)]

    fun onLifecycleResume() {
        if (!isResumed) {
            isResumed = true
            resumeBreathToken++
        }
    }

    fun onLifecyclePause() {
        isResumed = false
    }

    fun consumeBreathHapticTrigger(): Boolean {
        val isResumeTrigger = resumeBreathToken != lastHandledResumeToken
        lastHandledResumeToken = resumeBreathToken
        return isResumeTrigger
    }

    fun onTick(newElapsedMs: Long, tipCount: Int = MOTIVATIONAL_TIP_RES_IDS.size) {
        elapsedTimeMs = newElapsedMs
        val currentSecondsRemaining = computeSecondsRemaining(totalSeconds, elapsedTimeMs)
        if (currentSecondsRemaining != secondsRemaining) {
            secondsRemaining = currentSecondsRemaining
            if (shouldRotateTip(secondsRemaining)) {
                tipIndex = (tipIndex + 1) % tipCount.coerceAtLeast(1)
            }
        }
    }

    fun markFinished() {
        elapsedTimeMs = totalSeconds * 1000L
        secondsRemaining = 0
        isTimerRunning = false
        isTimerFinished = true
    }

    fun extendBy15Seconds() {
        totalSeconds += EXTENSION_SECONDS
        secondsRemaining += EXTENSION_SECONDS
        resumeBreathToken++
    }

    fun toggleTrigger(triggerKey: String) {
        val isSelected = chosenTrigger != null && chosenTrigger.equals(triggerKey, ignoreCase = true)
        chosenTrigger = if (isSelected) null else triggerKey
    }

    fun tryConsumeAction(): Boolean {
        if (isActionHandled) return false
        isActionHandled = true
        return true
    }

    companion object {
        const val INITIAL_DURATION_SECONDS = 15
        const val EXTENSION_SECONDS = 15
        const val TIP_ROTATION_INTERVAL_SECONDS = 5
        const val TICK_INTERVAL_MS = 16L
        const val RESUME_MID_PHASE_DELAY_MS = 80L

        val MOTIVATIONAL_TIP_RES_IDS: List<Int> = listOf(
            R.string.mindful_pause_tip_1,
            R.string.mindful_pause_tip_2,
            R.string.mindful_pause_tip_3,
            R.string.mindful_pause_tip_4,
            R.string.mindful_pause_tip_5,
        )

        fun computeSecondsRemaining(totalSeconds: Int, elapsedTimeMs: Long): Int =
            (totalSeconds - (elapsedTimeMs / 1000L)).toInt().coerceAtLeast(0)

        fun computeProgress(elapsedTimeMs: Long, totalSeconds: Int): Float {
            val totalMs = (totalSeconds * 1000f).coerceAtLeast(1f)
            return (elapsedTimeMs.toFloat() / totalMs).coerceIn(0f, 1f)
        }

        fun shouldRotateTip(secondsRemaining: Int): Boolean =
            secondsRemaining > 0 && secondsRemaining % TIP_ROTATION_INTERVAL_SECONDS == 0

        val Saver: Saver<MindfulPauseState, Any> = listSaver(
            save = { state ->
                listOf(
                    state.chosenTrigger != null,
                    state.chosenTrigger.orEmpty(),
                    state.totalSeconds,
                    state.secondsRemaining,
                    state.elapsedTimeMs,
                    state.isTimerRunning,
                    state.isTimerFinished,
                    state.isActionHandled,
                    state.tipIndex,
                )
            },
            restore = { saved ->
                if (saved.size < 9) {
                    MindfulPauseState(initialTrigger = null)
                } else {
                    val hasTrigger = saved[0] as? Boolean ?: false
                    val triggerValue = saved[1] as? String ?: ""
                    val safeTotal = (saved[2] as? Int ?: INITIAL_DURATION_SECONDS).coerceAtLeast(1)
                    val safeRemaining = (saved[3] as? Int ?: safeTotal).coerceIn(0, safeTotal)
                    val safeElapsed = (saved[4] as? Long ?: 0L).coerceAtLeast(0L)
                    val isRunning = saved[5] as? Boolean ?: true
                    val isFinished = saved[6] as? Boolean ?: false
                    val isHandled = saved[7] as? Boolean ?: false
                    val safeTipIndex = (saved[8] as? Int ?: 0).coerceIn(0, MOTIVATIONAL_TIP_RES_IDS.lastIndex)
                    MindfulPauseState(
                        initialTrigger = if (hasTrigger) triggerValue else null,
                        initialTotalSeconds = safeTotal,
                        initialSecondsRemaining = safeRemaining,
                        initialElapsedTimeMs = safeElapsed,
                        initialIsTimerRunning = isRunning,
                        initialIsTimerFinished = isFinished,
                        initialIsActionHandled = isHandled,
                        initialTipIndex = safeTipIndex,
                    )
                }
            },
        )
    }
}

@Composable
internal fun rememberMindfulPauseState(selectedTrigger: String?): MindfulPauseState =
    rememberSaveable(selectedTrigger, saver = MindfulPauseState.Saver) {
        MindfulPauseState(initialTrigger = selectedTrigger)
    }

@Composable
internal fun MindfulPauseEffects(
    state: MindfulPauseState,
    vibrationEnabled: Boolean,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isInspectionMode = LocalInspectionMode.current
    val latestVibrationEnabled by rememberUpdatedState(vibrationEnabled)

    if (!isInspectionMode) {
        LifecycleResumeEffect(Unit) {
            state.onLifecycleResume()
            onPauseOrDispose {
                state.onLifecyclePause()
                HapticFeedbackHelper.cancel(context)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            HapticFeedbackHelper.cancel(context)
        }
    }

    val elapsedSeconds = state.elapsedSeconds
    val breathStep = state.breathStep
    LaunchedEffect(state.isTimerRunning, state.isResumed, elapsedSeconds, vibrationEnabled, state.resumeBreathToken) {
        if (!state.isTimerRunning || !state.isResumed || !vibrationEnabled || state.secondsRemaining <= 0) {
            if (!vibrationEnabled) {
                HapticFeedbackHelper.cancel(context)
            }
            return@LaunchedEffect
        }
        val isResumeTrigger = state.consumeBreathHapticTrigger()
        if (isResumeTrigger && breathStep.stepInPhase > 0) {
            delay(MindfulPauseState.RESUME_MID_PHASE_DELAY_MS)
        }
        HapticFeedbackHelper.performMindfulBreathStep(
            isVibrationEnabled = vibrationEnabled,
            phase = breathStep.phase,
            stepInPhase = breathStep.stepInPhase,
            context = context,
            forceResumeMidPhase = isResumeTrigger,
        )
    }

    LaunchedEffect(state.isTimerRunning, state.totalSeconds) {
        if (state.isTimerRunning) {
            val startTime = System.currentTimeMillis() - state.elapsedTimeMs
            while (state.elapsedTimeMs < state.totalSeconds * 1000L) {
                delay(MindfulPauseState.TICK_INTERVAL_MS)
                state.onTick(System.currentTimeMillis() - startTime)
            }
            state.markFinished()
            HapticFeedbackHelper.cancel(context)
            HapticFeedbackHelper.performMindfulComplete(latestVibrationEnabled, haptic, context)
        }
    }
}
