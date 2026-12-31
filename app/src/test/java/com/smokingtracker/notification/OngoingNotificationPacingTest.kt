package com.smokingtracker.notification

import com.smokingtracker.domain.statistics.PacingState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OngoingNotificationPacingTest {

    private val refTs = 1_700_000_000_000L
    private val nextAllowedTs = refTs + 2 * 3_600_000L

    @Test
    fun `keeps countdown chronometer active when showTimer is false during Waiting`() {
        val waiting = PacingState.Waiting(
            nextAllowedMillis = nextAllowedTs,
            effectiveIntervalMs = 2 * 3_600_000L,
            baseIntervalMs = 2 * 3_600_000L,
            isExtended = false,
            extensionMillis = 0L,
            remainingToday = 4,
            windowEndMillis = refTs + 8 * 3_600_000L,
        )
        val config = OngoingNotificationManager.resolveNotificationChronometer(
            showTimer = false,
            timerReferenceTimestamp = refTs,
            pacingState = waiting,
        )
        assertTrue(config.useChronometer)
        assertTrue(config.countDown)
        assertEquals(nextAllowedTs, config.whenMillis)
    }

    @Test
    fun `disables chronometer when showTimer is false and not Waiting`() {
        val config = OngoingNotificationManager.resolveNotificationChronometer(
            showTimer = false,
            timerReferenceTimestamp = refTs,
            pacingState = PacingState.Ready(
                baseIntervalMs = 2 * 3_600_000L,
                remainingToday = 4,
                isFirstOfDay = false,
                extraWaitMillis = 5 * 60_000L,
                windowEndMillis = refTs + 8 * 3_600_000L,
            ),
        )
        assertFalse(config.useChronometer)
        assertFalse(config.countDown)
        assertNull(config.whenMillis)
    }

    @Test
    fun `uses countdown chronometer when pacing state is Waiting`() {
        val waiting = PacingState.Waiting(
            nextAllowedMillis = nextAllowedTs,
            effectiveIntervalMs = 2 * 3_600_000L,
            baseIntervalMs = 2 * 3_600_000L,
            isExtended = true,
            extensionMillis = 15 * 60_000L,
            remainingToday = 3,
            windowEndMillis = refTs + 8 * 3_600_000L,
        )
        val config = OngoingNotificationManager.resolveNotificationChronometer(
            showTimer = true,
            timerReferenceTimestamp = refTs,
            pacingState = waiting,
        )
        assertTrue(config.useChronometer)
        assertTrue(config.countDown)
        assertEquals(nextAllowedTs, config.whenMillis)
    }

    @Test
    fun `falls back to elapsed count-up chronometer for non-Waiting states`() {
        val nonWaitingStates = listOf(
            PacingState.Disabled,
            PacingState.Ready(
                baseIntervalMs = 2 * 3_600_000L,
                remainingToday = 4,
                isFirstOfDay = false,
                extraWaitMillis = 5 * 60_000L,
                windowEndMillis = refTs + 8 * 3_600_000L,
            ),
            PacingState.OutsideWakingHours(nextWakeMillis = refTs + 6 * 3_600_000L, baseIntervalMs = 2 * 3_600_000L),
            PacingState.LimitReached(nextWakeMillis = refTs + 6 * 3_600_000L, baseIntervalMs = 2 * 3_600_000L),
            PacingState.DayComplete(nextWakeMillis = refTs + 6 * 3_600_000L, baseIntervalMs = 2 * 3_600_000L, remainingToday = 1),
        )

        for (state in nonWaitingStates) {
            val config = OngoingNotificationManager.resolveNotificationChronometer(
                showTimer = true,
                timerReferenceTimestamp = refTs,
                pacingState = state,
            )
            assertTrue(config.useChronometer, "Expected chronometer enabled for $state")
            assertFalse(config.countDown, "Expected count-up chronometer for $state")
            assertEquals(refTs, config.whenMillis, "Expected reference timestamp for $state")
        }
    }

    @Test
    fun `disables chronometer when no reference timestamp and not Waiting`() {
        val config = OngoingNotificationManager.resolveNotificationChronometer(
            showTimer = true,
            timerReferenceTimestamp = null,
            pacingState = PacingState.Ready(
                baseIntervalMs = 2 * 3_600_000L,
                remainingToday = 8,
                isFirstOfDay = true,
                extraWaitMillis = 0L,
                windowEndMillis = refTs + 16 * 3_600_000L,
            ),
        )
        assertFalse(config.useChronometer)
        assertFalse(config.countDown)
        assertNull(config.whenMillis)
    }
}
