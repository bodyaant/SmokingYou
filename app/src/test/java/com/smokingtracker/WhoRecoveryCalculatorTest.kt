package com.smokingtracker

import com.smokingtracker.domain.statistics.WhoRecoveryCalculator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WhoRecoveryCalculatorTest {

    @Test
    fun `no anchor returns empty progress`() {
        val progress = WhoRecoveryCalculator.calculateProgress(elapsedMinutes = 120f, hasAnchor = false)
        assertEquals(0, progress.completedCount)
        assertEquals(12, progress.totalCount)
        assertNull(progress.nextMilestone)
        assertFalse(progress.allCompleted)
    }

    @Test
    fun `mid stage calculates completed count, stage fraction, and remaining minutes`() {
        val progress = WhoRecoveryCalculator.calculateProgress(elapsedMinutes = 250f, hasAnchor = true)
        assertEquals(1, progress.completedCount)
        assertNotNull(progress.nextMilestone)
        assertEquals(480f, progress.nextMilestone!!.targetMinutes, 0.01f)
        assertEquals(250f / 480f, progress.nextStageProgress, 0.001f)
        assertEquals(230, progress.remainingMinutes)
        assertFalse(progress.allCompleted)
    }

    @Test
    fun `all milestones completed returns 100 percent`() {
        val progress = WhoRecoveryCalculator.calculateProgress(elapsedMinutes = 600_000f, hasAnchor = true)
        assertEquals(12, progress.completedCount)
        assertEquals(100, progress.overallPercent)
        assertEquals(1f, progress.nextStageProgress, 0.001f)
        assertEquals(0, progress.remainingMinutes)
        assertTrue(progress.allCompleted)
    }

    @Test
    fun `NaN and negative elapsed minutes clamp safely to zero`() {
        val nanProgress = WhoRecoveryCalculator.calculateProgress(elapsedMinutes = Float.NaN, hasAnchor = true)
        assertEquals(0, nanProgress.completedCount)
        assertEquals(0f, nanProgress.nextStageProgress, 0.001f)

        val negProgress = WhoRecoveryCalculator.calculateProgress(elapsedMinutes = -50f, hasAnchor = true)
        assertEquals(0, negProgress.completedCount)
        assertEquals(20, negProgress.remainingMinutes)
    }
}
