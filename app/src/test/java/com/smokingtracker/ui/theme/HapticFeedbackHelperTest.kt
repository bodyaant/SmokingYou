package com.smokingtracker.ui.theme

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HapticFeedbackHelperTest {

    private class RecordingHapticFeedback : HapticFeedback {
        val events = mutableListOf<HapticFeedbackType>()
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            events += hapticFeedbackType
        }
    }

    @Test
    fun `resolveMindfulBreathStep maps first 15 second cycle across inhale hold exhale`() {
        for (sec in 0..4) {
            assertEquals(
                MindfulBreathStep(MindfulBreathPhase.INHALE, sec),
                HapticFeedbackHelper.resolveMindfulBreathStep(sec),
            )
        }
        for (sec in 5..9) {
            assertEquals(
                MindfulBreathStep(MindfulBreathPhase.HOLD, sec - 5),
                HapticFeedbackHelper.resolveMindfulBreathStep(sec),
            )
        }
        for (sec in 10..14) {
            assertEquals(
                MindfulBreathStep(MindfulBreathPhase.EXHALE, sec - 10),
                HapticFeedbackHelper.resolveMindfulBreathStep(sec),
            )
        }
    }

    @Test
    fun `resolveMindfulBreathStep wraps cleanly across extended 15s cycles`() {
        assertEquals(MindfulBreathStep(MindfulBreathPhase.INHALE, 0), HapticFeedbackHelper.resolveMindfulBreathStep(15))
        assertEquals(MindfulBreathStep(MindfulBreathPhase.HOLD, 0), HapticFeedbackHelper.resolveMindfulBreathStep(20))
        assertEquals(MindfulBreathStep(MindfulBreathPhase.EXHALE, 0), HapticFeedbackHelper.resolveMindfulBreathStep(25))
        assertEquals(MindfulBreathStep(MindfulBreathPhase.EXHALE, 4), HapticFeedbackHelper.resolveMindfulBreathStep(29))
        assertEquals(MindfulBreathStep(MindfulBreathPhase.INHALE, 0), HapticFeedbackHelper.resolveMindfulBreathStep(30))
    }

    @Test
    fun `resolveMindfulBreathStep clamps negative elapsed seconds to inhale start`() {
        assertEquals(MindfulBreathStep(MindfulBreathPhase.INHALE, 0), HapticFeedbackHelper.resolveMindfulBreathStep(-1))
        assertEquals(MindfulBreathStep(MindfulBreathPhase.INHALE, 0), HapticFeedbackHelper.resolveMindfulBreathStep(-42))
    }

    @Test
    fun `shouldEmitScrubTick allows first tick and rate limits rapid subsequent ticks`() {
        val minInterval = HapticFeedbackHelper.MIN_SCRUB_TICK_INTERVAL_NS
        assertTrue(HapticFeedbackHelper.shouldEmitScrubTick(nowNanos = 1_000L, lastTickNanos = null))
        assertFalse(HapticFeedbackHelper.shouldEmitScrubTick(nowNanos = 1_000L + minInterval - 1L, lastTickNanos = 1_000L))
        assertTrue(HapticFeedbackHelper.shouldEmitScrubTick(nowNanos = 1_000L + minInterval, lastTickNanos = 1_000L))
        assertTrue(HapticFeedbackHelper.shouldEmitScrubTick(nowNanos = 1_000L + minInterval * 2, lastTickNanos = 1_000L))
    }

    @Test
    fun `standard UI haptics route to semantic HapticFeedbackType and obey app toggle`() {
        val haptic = RecordingHapticFeedback()

        HapticFeedbackHelper.performTick(isVibrationEnabled = false, haptic = haptic)
        HapticFeedbackHelper.performToggle(isVibrationEnabled = false, checked = true, haptic = haptic)
        HapticFeedbackHelper.performSuccess(isVibrationEnabled = false, haptic = haptic)
        HapticFeedbackHelper.performError(isVibrationEnabled = false, haptic = haptic)
        HapticFeedbackHelper.performGestureThreshold(isVibrationEnabled = false, activated = true, haptic = haptic)
        assertTrue(haptic.events.isEmpty())

        HapticFeedbackHelper.performTick(isVibrationEnabled = true, haptic = haptic)
        HapticFeedbackHelper.performToggle(isVibrationEnabled = true, checked = true, haptic = haptic)
        HapticFeedbackHelper.performToggle(isVibrationEnabled = true, checked = false, haptic = haptic)
        HapticFeedbackHelper.performSuccess(isVibrationEnabled = true, haptic = haptic)
        HapticFeedbackHelper.performError(isVibrationEnabled = true, haptic = haptic)
        HapticFeedbackHelper.performGestureThreshold(isVibrationEnabled = true, activated = true, haptic = haptic)
        HapticFeedbackHelper.performGestureThreshold(isVibrationEnabled = true, activated = false, haptic = haptic)

        assertEquals(
            listOf(
                HapticFeedbackType.SegmentTick,
                HapticFeedbackType.ToggleOn,
                HapticFeedbackType.ToggleOff,
                HapticFeedbackType.Confirm,
                HapticFeedbackType.Reject,
                HapticFeedbackType.GestureThresholdActivate,
                HapticFeedbackType.GestureEnd,
            ),
            haptic.events,
        )
    }
}
