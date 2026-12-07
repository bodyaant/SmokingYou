package com.smokingtracker.notification

import com.smokingtracker.data.preferences.AppMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OngoingNotificationManagerTest {

    @Test
    fun resolveTimerReferenceTimestamp_returnsNullWhenNoSmokingEntries() {
        val now = 1_700_000_000_000L
        assertNull(
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = true,
                lastSmokedTimestamp = null,
                nowMillis = now
            )
        )
    }

    @Test
    fun resolveTimerReferenceTimestamp_returnsNullWhenTimerDisabled() {
        val now = 1_700_000_000_000L
        assertNull(
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = false,
                lastSmokedTimestamp = now - 60_000L,
                nowMillis = now
            )
        )
    }

    @Test
    fun resolveTimerReferenceTimestamp_returnsSmokedTimestampWhenValid() {
        val now = 1_700_000_000_000L
        val lastSmoked = now - 300_000L
        assertEquals(
            lastSmoked,
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = true,
                lastSmokedTimestamp = lastSmoked,
                nowMillis = now
            )
        )
    }

    @Test
    fun resolveTimerReferenceTimestamp_handlesInclusiveRangeBoundaries() {
        val now = 1_700_000_000_000L
        assertEquals(
            1L,
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = true,
                lastSmokedTimestamp = 1L,
                nowMillis = now
            )
        )
        assertEquals(
            now,
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = true,
                lastSmokedTimestamp = now,
                nowMillis = now
            )
        )
    }

    @Test
    fun resolveTimerReferenceTimestamp_returnsNullForNonPositiveTimestamp() {
        val now = 1_700_000_000_000L
        assertNull(
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = true,
                lastSmokedTimestamp = 0L,
                nowMillis = now
            )
        )
        assertNull(
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = true,
                lastSmokedTimestamp = -1L,
                nowMillis = now
            )
        )
        assertNull(
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = true,
                lastSmokedTimestamp = Long.MIN_VALUE,
                nowMillis = now
            )
        )
    }

    @Test
    fun resolveTimerReferenceTimestamp_returnsNullForFutureTimestamp() {
        val now = 1_700_000_000_000L
        assertNull(
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = true,
                lastSmokedTimestamp = now + 1L,
                nowMillis = now
            )
        )
        assertNull(
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = true,
                lastSmokedTimestamp = Long.MAX_VALUE,
                nowMillis = now
            )
        )
    }

    @Test
    fun resolveTimerReferenceTimestamp_returnsNullWhenClockIsNonPositive() {
        assertNull(
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = true,
                lastSmokedTimestamp = 1_000L,
                nowMillis = 0L
            )
        )
        assertNull(
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = true,
                lastSmokedTimestamp = 1_000L,
                nowMillis = -500L
            )
        )
    }

    @Test
    fun resolveTimerReferenceTimestamp_smokeFreeUsesQuitDateOrRelapseAnchor() {
        val now = 1_700_000_000_000L
        val quitDate = now - 86_400_000L * 5
        val relapseAfterQuit = now - 3_600_000L

        assertEquals(
            quitDate,
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = true,
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = quitDate,
                lastSmokedTimestamp = null,
                nowMillis = now
            )
        )
        assertEquals(
            relapseAfterQuit,
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = true,
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = quitDate,
                lastSmokedTimestamp = relapseAfterQuit,
                nowMillis = now
            )
        )
        assertNull(
            OngoingNotificationManager.resolveTimerReferenceTimestamp(
                showTimer = false,
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = quitDate,
                lastSmokedTimestamp = null,
                nowMillis = now
            )
        )
    }
}
