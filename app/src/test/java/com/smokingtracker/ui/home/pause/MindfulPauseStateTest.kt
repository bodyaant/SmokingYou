package com.smokingtracker.ui.home.pause

import androidx.compose.runtime.saveable.SaverScope
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MindfulPauseStateTest {

    private val scope = SaverScope { true }

    @Test
    fun `computeSecondsRemaining and computeProgress handle boundaries and clamping`() {
        assertEquals(15, MindfulPauseState.computeSecondsRemaining(15, 0L))
        assertEquals(15, MindfulPauseState.computeSecondsRemaining(15, 999L))
        assertEquals(14, MindfulPauseState.computeSecondsRemaining(15, 1000L))
        assertEquals(0, MindfulPauseState.computeSecondsRemaining(15, 15_000L))
        assertEquals(0, MindfulPauseState.computeSecondsRemaining(15, 25_000L))

        assertEquals(0f, MindfulPauseState.computeProgress(0L, 15), 0.0001f)
        assertEquals(0.5f, MindfulPauseState.computeProgress(7_500L, 15), 0.0001f)
        assertEquals(1f, MindfulPauseState.computeProgress(15_000L, 15), 0.0001f)
        assertEquals(1f, MindfulPauseState.computeProgress(30_000L, 15), 0.0001f)
        assertEquals(0f, MindfulPauseState.computeProgress(-500L, 15), 0.0001f)
        assertEquals(1f, MindfulPauseState.computeProgress(500L, 0), 0.0001f)
    }

    @Test
    fun `shouldRotateTip triggers only on positive multiples of five`() {
        assertTrue(MindfulPauseState.shouldRotateTip(15))
        assertTrue(MindfulPauseState.shouldRotateTip(10))
        assertTrue(MindfulPauseState.shouldRotateTip(5))
        assertFalse(MindfulPauseState.shouldRotateTip(0))
        assertFalse(MindfulPauseState.shouldRotateTip(14))
        assertFalse(MindfulPauseState.shouldRotateTip(1))
        assertFalse(MindfulPauseState.shouldRotateTip(-5))
    }

    @Test
    fun `onTick updates remaining seconds and wraps tipIndex only on multiples of five`() {
        val state = MindfulPauseState(initialTipIndex = 4)

        state.onTick(500L, tipCount = 5)
        assertEquals(15, state.secondsRemaining)
        assertEquals(4, state.tipIndex)

        state.onTick(4_000L, tipCount = 5)
        assertEquals(11, state.secondsRemaining)
        assertEquals(4, state.tipIndex)

        state.onTick(5_000L, tipCount = 5)
        assertEquals(10, state.secondsRemaining)
        assertEquals(0, state.tipIndex)

        // Same second tick must not advance tipIndex twice.
        state.onTick(5_500L, tipCount = 5)
        assertEquals(10, state.secondsRemaining)
        assertEquals(0, state.tipIndex)

        state.onTick(10_000L, tipCount = 5)
        assertEquals(5, state.secondsRemaining)
        assertEquals(1, state.tipIndex)

        state.onTick(15_000L, tipCount = 5)
        assertEquals(0, state.secondsRemaining)
        assertEquals(1, state.tipIndex)
    }

    @Test
    fun `extendBy15Seconds and markFinished update timer state accurately`() {
        val state = MindfulPauseState()
        state.onTick(3_000L)
        assertEquals(12, state.secondsRemaining)
        assertEquals(0, state.resumeBreathToken)

        state.extendBy15Seconds()
        assertEquals(30, state.totalSeconds)
        assertEquals(27, state.secondsRemaining)
        assertEquals(1, state.resumeBreathToken)

        state.markFinished()
        assertEquals(30_000L, state.elapsedTimeMs)
        assertEquals(0, state.secondsRemaining)
        assertFalse(state.isTimerRunning)
        assertTrue(state.isTimerFinished)
    }

    @Test
    fun `toggleTrigger is case-insensitive and tryConsumeAction fires once`() {
        val state = MindfulPauseState(initialTrigger = "Stress")
        state.toggleTrigger("STRESS")
        assertNull(state.chosenTrigger)

        state.toggleTrigger("Routine")
        assertEquals("Routine", state.chosenTrigger)

        assertTrue(state.tryConsumeAction())
        assertTrue(state.isActionHandled)
        assertFalse(state.tryConsumeAction())
    }

    @Test
    fun `lifecycle pause and resume bump breath token once and consume returns true once`() {
        val state = MindfulPauseState()
        assertFalse(state.consumeBreathHapticTrigger())

        // Duplicate resume while already resumed is a no-op.
        state.onLifecycleResume()
        assertEquals(0, state.resumeBreathToken)
        assertFalse(state.consumeBreathHapticTrigger())

        state.onLifecyclePause()
        assertFalse(state.isResumed)

        state.onLifecycleResume()
        assertTrue(state.isResumed)
        assertEquals(1, state.resumeBreathToken)
        assertTrue(state.consumeBreathHapticTrigger())
        assertFalse(state.consumeBreathHapticTrigger())
    }

    @Test
    fun `Saver round-trips null, empty, and non-empty triggers across states and falls back safely`() {
        val cases = listOf(
            MindfulPauseState(
                initialTrigger = null,
                initialTotalSeconds = 15,
                initialSecondsRemaining = 12,
                initialElapsedTimeMs = 3_400L,
                initialIsTimerRunning = true,
                initialIsTimerFinished = false,
                initialIsActionHandled = false,
                initialTipIndex = 1,
            ),
            MindfulPauseState(
                initialTrigger = "",
                initialTotalSeconds = 30,
                initialSecondsRemaining = 20,
                initialElapsedTimeMs = 10_000L,
                initialIsTimerRunning = true,
                initialIsTimerFinished = false,
                initialIsActionHandled = false,
                initialTipIndex = 3,
            ),
            MindfulPauseState(
                initialTrigger = "Stress",
                initialTotalSeconds = 30,
                initialSecondsRemaining = 0,
                initialElapsedTimeMs = 30_000L,
                initialIsTimerRunning = false,
                initialIsTimerFinished = true,
                initialIsActionHandled = true,
                initialTipIndex = 4,
            ),
        )

        for (case in cases) {
            val restored = with(MindfulPauseState.Saver) {
                val saved = with(scope) { save(case) }!!
                restore(saved)
            }!!
            assertEquals(case.chosenTrigger, restored.chosenTrigger)
            assertEquals(case.totalSeconds, restored.totalSeconds)
            assertEquals(case.secondsRemaining, restored.secondsRemaining)
            assertEquals(case.elapsedTimeMs, restored.elapsedTimeMs)
            assertEquals(case.isTimerRunning, restored.isTimerRunning)
            assertEquals(case.isTimerFinished, restored.isTimerFinished)
            assertEquals(case.isActionHandled, restored.isActionHandled)
            assertEquals(case.tipIndex, restored.tipIndex)
        }

        val fallback = with(MindfulPauseState.Saver) { restore(listOf(true, "bad")) }!!
        assertNull(fallback.chosenTrigger)
        assertEquals(MindfulPauseState.INITIAL_DURATION_SECONDS, fallback.totalSeconds)
        assertEquals(MindfulPauseState.INITIAL_DURATION_SECONDS, fallback.secondsRemaining)
        assertTrue(fallback.isTimerRunning)
        assertFalse(fallback.isTimerFinished)
    }
}
