package com.smokingtracker.domain.statistics

import com.smokingtracker.data.preferences.AppMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SmokeFreeAnchorResolverTest {

    private val dayMs = SmokeFreeAnchorResolver.DAY_MILLIS

    @Test
    fun `tracking mode returns null without smoked entries even if quitDate or launch is set`() {
        val now = 1_700_000_000_000L
        assertNull(
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.TRACKING,
                quitDateMillis = now - 5 * dayMs,
                lastSmokedTimestamp = null,
                firstAppLaunchMillis = now - 10 * dayMs,
                nowMillis = now,
            ),
        )
    }

    @Test
    fun `tracking mode uses lastSmokedTimestamp and ignores future timestamps`() {
        val now = 1_700_000_000_000L
        val smoked = now - 2 * dayMs
        assertEquals(
            smoked,
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.TRACKING,
                quitDateMillis = 0L,
                lastSmokedTimestamp = smoked,
                nowMillis = now,
            ),
        )
        assertNull(
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.TRACKING,
                quitDateMillis = 0L,
                lastSmokedTimestamp = now + 60_000L,
                nowMillis = now,
            ),
        )
    }

    @Test
    fun `smoke free mode respects quitDate and only shifts anchor for slips after quitDate`() {
        val now = 1_700_000_000_000L
        val quitDate = now - 5 * dayMs
        val beforeQuitSlip = quitDate - dayMs
        val afterQuitSlip = quitDate + 2 * dayMs

        // No slip -> quitDate
        assertEquals(
            quitDate,
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = quitDate,
                lastSmokedTimestamp = null,
                nowMillis = now,
            ),
        )

        // Slip before quitDate -> still quitDate
        assertEquals(
            quitDate,
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = quitDate,
                lastSmokedTimestamp = beforeQuitSlip,
                nowMillis = now,
            ),
        )

        // Slip after quitDate -> slip overrides anchor
        assertEquals(
            afterQuitSlip,
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = quitDate,
                lastSmokedTimestamp = afterQuitSlip,
                nowMillis = now,
            ),
        )
    }

    @Test
    fun `smoke free mode falls back to lastSmoked then firstAppLaunch then null`() {
        val now = 1_700_000_000_000L
        val smoked = now - 3 * dayMs
        val launch = now - 7 * dayMs

        assertEquals(
            smoked,
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = 0L,
                lastSmokedTimestamp = smoked,
                firstAppLaunchMillis = launch,
                nowMillis = now,
            ),
        )

        assertEquals(
            launch,
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = 0L,
                lastSmokedTimestamp = null,
                firstAppLaunchMillis = launch,
                nowMillis = now,
            ),
        )

        assertNull(
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = 0L,
                lastSmokedTimestamp = null,
                firstAppLaunchMillis = null,
                nowMillis = now,
            ),
        )
    }

    @Test
    fun `resolveCurrentStreakDays uses exact 24h blocks`() {
        val anchor = 1_700_000_000_000L

        assertEquals(
            0,
            SmokeFreeAnchorResolver.resolveCurrentStreakDays(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = anchor,
                lastSmokedTimestamp = null,
                nowMillis = anchor + dayMs - 1_000L,
            ),
        )
        assertEquals(
            1,
            SmokeFreeAnchorResolver.resolveCurrentStreakDays(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = anchor,
                lastSmokedTimestamp = null,
                nowMillis = anchor + dayMs,
            ),
        )
        assertEquals(
            1,
            SmokeFreeAnchorResolver.resolveCurrentStreakDays(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = anchor,
                lastSmokedTimestamp = null,
                nowMillis = anchor + 2 * dayMs - 1_000L,
            ),
        )
        assertEquals(
            2,
            SmokeFreeAnchorResolver.resolveCurrentStreakDays(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = anchor,
                lastSmokedTimestamp = null,
                nowMillis = anchor + 2 * dayMs,
            ),
        )
    }
}
