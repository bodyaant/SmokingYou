package com.smokingtracker.ui.components.triggers.sheets

import androidx.compose.runtime.saveable.SaverScope
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.local.SmokingEntryEntity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Calendar
import java.util.TimeZone

class TriggerDetailModelsTest {

    private val utc = TimeZone.getTimeZone("UTC")
    private val scope = SaverScope { true }

    private fun utcMillis(hour: Int, minute: Int = 15, day: Int = 10): Long =
        Calendar.getInstance(utc).apply {
            set(2026, Calendar.DECEMBER, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun `computeStats handles empty input and zero total count`() {
        val stats = TriggerDetailAnalytics.computeStats(
            triggerKey = "Stress",
            filteredEntities = emptyList(),
            allFilteredTotalCount = 0,
            timeZone = utc,
        )
        assertEquals(0, stats.triggerCount)
        assertEquals(0, stats.sharePercent)
        assertEquals(List(24) { 0 }, stats.hourlyCounts)
        assertEquals(1, stats.maxHourlyCount)
        assertEquals(0, stats.peakHour)
        assertEquals(0, stats.peakHourCount)
        assertEquals(0, stats.nightCount)
        assertEquals(0, stats.morningCount)
        assertEquals(0, stats.afternoonCount)
        assertEquals(0, stats.eveningCount)
        for (q in 0..3) {
            assertEquals(0, stats.quadrantCount(q))
            assertEquals(0, stats.quadrantSharePercent(q))
        }
    }

    @Test
    fun `computeStats filters canonical and custom keys and aggregates hours and quadrants`() {
        val entities = listOf(
            // Night (0..5)
            SmokingEntryEntity(id = 1, timestamp = utcMillis(hour = 0), trigger = "Stress"),
            SmokingEntryEntity(id = 2, timestamp = utcMillis(hour = 5), trigger = "stress"),
            // Morning (6..11)
            SmokingEntryEntity(id = 3, timestamp = utcMillis(hour = 9), trigger = "STRESS"),
            // Afternoon (12..17) - tie peak at hour 14 and 15 (2 each), earliest hour wins
            SmokingEntryEntity(id = 4, timestamp = utcMillis(hour = 14), trigger = "Stress"),
            SmokingEntryEntity(id = 5, timestamp = utcMillis(hour = 14, minute = 40), trigger = "stress"),
            // Evening (18..23)
            SmokingEntryEntity(id = 6, timestamp = utcMillis(hour = 18), trigger = "Stress"),
            SmokingEntryEntity(id = 7, timestamp = utcMillis(hour = 23), trigger = "Stress"),
            // Ignored: other trigger and null trigger
            SmokingEntryEntity(id = 8, timestamp = utcMillis(hour = 14), trigger = "Boredom"),
            SmokingEntryEntity(id = 9, timestamp = utcMillis(hour = 14), trigger = null),
            SmokingEntryEntity(id = 10, timestamp = utcMillis(hour = 23), trigger = "${TriggerItem.CUSTOM_KEY_PREFIX}Coffee"),
        )

        val stats = TriggerDetailAnalytics.computeStats(
            triggerKey = "Stress",
            filteredEntities = entities,
            allFilteredTotalCount = 10,
            timeZone = utc,
        )

        assertEquals(7, stats.triggerCount)
        assertEquals(70, stats.sharePercent)
        assertEquals(2, stats.nightCount)
        assertEquals(1, stats.morningCount)
        assertEquals(2, stats.afternoonCount)
        assertEquals(2, stats.eveningCount)
        assertEquals(2, stats.maxHourlyCount)
        assertEquals(14, stats.peakHour)
        assertEquals(2, stats.peakHourCount)
        assertEquals(29, stats.quadrantSharePercent(0))
        assertEquals(14, stats.quadrantSharePercent(1))
        assertEquals(29, stats.quadrantSharePercent(2))
        assertEquals(29, stats.quadrantSharePercent(3))

        val customStats = TriggerDetailAnalytics.computeStats(
            triggerKey = "${TriggerItem.CUSTOM_KEY_PREFIX}coffee",
            filteredEntities = entities,
            allFilteredTotalCount = 10,
            timeZone = utc,
        )
        assertEquals(1, customStats.triggerCount)
        assertEquals(10, customStats.sharePercent)
        assertEquals(23, customStats.peakHour)
        assertEquals(1, customStats.eveningCount)

        val unprefixedCustomStats = TriggerDetailAnalytics.computeStats(
            triggerKey = "coffee",
            filteredEntities = entities,
            allFilteredTotalCount = 10,
            timeZone = utc,
        )
        assertEquals(0, unprefixedCustomStats.triggerCount)
    }

    @Test
    fun `isHourInQuadrant validates boundaries and invalid quadrants`() {
        assertTrue(TriggerDetailAnalytics.isHourInQuadrant(0, 0))
        assertTrue(TriggerDetailAnalytics.isHourInQuadrant(5, 0))
        assertFalse(TriggerDetailAnalytics.isHourInQuadrant(6, 0))

        assertTrue(TriggerDetailAnalytics.isHourInQuadrant(6, 1))
        assertTrue(TriggerDetailAnalytics.isHourInQuadrant(11, 1))
        assertFalse(TriggerDetailAnalytics.isHourInQuadrant(12, 1))

        assertTrue(TriggerDetailAnalytics.isHourInQuadrant(12, 2))
        assertTrue(TriggerDetailAnalytics.isHourInQuadrant(17, 2))
        assertFalse(TriggerDetailAnalytics.isHourInQuadrant(18, 2))

        assertTrue(TriggerDetailAnalytics.isHourInQuadrant(18, 3))
        assertTrue(TriggerDetailAnalytics.isHourInQuadrant(23, 3))
        assertFalse(TriggerDetailAnalytics.isHourInQuadrant(24, 3))
        assertFalse(TriggerDetailAnalytics.isHourInQuadrant(10, -1))
        assertFalse(TriggerDetailAnalytics.isHourInQuadrant(10, 4))
    }

    @Test
    fun `toggleQuadrant and toggleHour preserve in-quadrant selections and clear cross-quadrant`() {
        // Select quadrant 1 while hour 8 is inside quadrant 1 -> keeps hour 8
        val keepHour = TriggerDetailAnalytics.toggleQuadrant(
            TriggerDetailSelection(selectedHour = 8, selectedQuadrant = null),
            quadrantIndex = 1,
        )
        assertEquals(TriggerDetailSelection(selectedHour = 8, selectedQuadrant = 1), keepHour)

        // Switch to quadrant 2 while hour 8 is outside -> clears hour
        val clearHour = TriggerDetailAnalytics.toggleQuadrant(keepHour, quadrantIndex = 2)
        assertEquals(TriggerDetailSelection(selectedHour = null, selectedQuadrant = 2), clearHour)

        // Tapping same quadrant deselects it
        val deselectQuad = TriggerDetailAnalytics.toggleQuadrant(clearHour, quadrantIndex = 2)
        assertEquals(TriggerDetailSelection(selectedHour = null, selectedQuadrant = null), deselectQuad)

        // Tapping hour inside selected quadrant keeps quadrant
        val keepQuad = TriggerDetailAnalytics.toggleHour(
            TriggerDetailSelection(selectedHour = null, selectedQuadrant = 2),
            hour = 15,
        )
        assertEquals(TriggerDetailSelection(selectedHour = 15, selectedQuadrant = 2), keepQuad)

        // Tapping hour outside selected quadrant clears quadrant
        val clearQuad = TriggerDetailAnalytics.toggleHour(keepQuad, hour = 3)
        assertEquals(TriggerDetailSelection(selectedHour = 3, selectedQuadrant = null), clearQuad)

        // Tapping same hour deselects it
        val deselectHour = TriggerDetailAnalytics.toggleHour(clearQuad, hour = 3)
        assertEquals(TriggerDetailSelection(selectedHour = null, selectedQuadrant = null), deselectHour)
    }

    @Test
    fun `scrubToHour returns null when unchanged and updates quadrant compatibility`() {
        val current = TriggerDetailSelection(selectedHour = 9, selectedQuadrant = 1)
        assertNull(TriggerDetailAnalytics.scrubToHour(current, 9))

        val inSameQuadrant = TriggerDetailAnalytics.scrubToHour(current, 11)
        assertEquals(TriggerDetailSelection(selectedHour = 11, selectedQuadrant = 1), inSameQuadrant)

        val inOtherQuadrant = TriggerDetailAnalytics.scrubToHour(current, 20)
        assertEquals(TriggerDetailSelection(selectedHour = 20, selectedQuadrant = null), inOtherQuadrant)
    }

    @Test
    fun `resolveHourIndexForX maps width into 0 to 23 and rejects invalid geometry`() {
        assertNull(TriggerDetailAnalytics.resolveHourIndexForX(10f, 0f))
        assertNull(TriggerDetailAnalytics.resolveHourIndexForX(10f, -100f))
        assertNull(TriggerDetailAnalytics.resolveHourIndexForX(Float.NaN, 240f))
        assertNull(TriggerDetailAnalytics.resolveHourIndexForX(10f, Float.POSITIVE_INFINITY))

        assertEquals(0, TriggerDetailAnalytics.resolveHourIndexForX(-50f, 240f))
        assertEquals(0, TriggerDetailAnalytics.resolveHourIndexForX(0f, 240f))
        assertEquals(0, TriggerDetailAnalytics.resolveHourIndexForX(9.9f, 240f))
        assertEquals(1, TriggerDetailAnalytics.resolveHourIndexForX(10f, 240f))
        assertEquals(12, TriggerDetailAnalytics.resolveHourIndexForX(120f, 240f))
        assertEquals(23, TriggerDetailAnalytics.resolveHourIndexForX(239.9f, 240f))
        assertEquals(23, TriggerDetailAnalytics.resolveHourIndexForX(500f, 240f))
    }

    @Test
    fun `resolveHighlight follows priority SelectedHour over SelectedQuadrant over PeakHour over NoPeak`() {
        val emptyStats = TriggerDetailAnalytics.computeStats("Stress", emptyList(), 0, utc)
        assertEquals(
            TriggerDetailHighlight.NoPeak,
            TriggerDetailAnalytics.resolveHighlight(emptyStats, TriggerDetailSelection()),
        )

        val stats = TriggerDetailAnalytics.computeStats(
            triggerKey = "Stress",
            filteredEntities = listOf(
                SmokingEntryEntity(id = 1, timestamp = utcMillis(hour = 14), trigger = "Stress"),
                SmokingEntryEntity(id = 2, timestamp = utcMillis(hour = 14), trigger = "Stress"),
                SmokingEntryEntity(id = 3, timestamp = utcMillis(hour = 20), trigger = "Stress"),
            ),
            allFilteredTotalCount = 3,
            timeZone = utc,
        )

        assertEquals(
            TriggerDetailHighlight.PeakHour(hour = 14, count = 2),
            TriggerDetailAnalytics.resolveHighlight(stats, TriggerDetailSelection()),
        )
        assertEquals(
            TriggerDetailHighlight.SelectedQuadrant(quadrantIndex = 3, count = 1, percent = 33),
            TriggerDetailAnalytics.resolveHighlight(stats, TriggerDetailSelection(selectedQuadrant = 3)),
        )
        assertEquals(
            TriggerDetailHighlight.SelectedHour(hour = 20, count = 1),
            TriggerDetailAnalytics.resolveHighlight(
                stats,
                TriggerDetailSelection(selectedHour = 20, selectedQuadrant = 3),
            ),
        )
        // Invalid indices fall through cleanly
        assertEquals(
            TriggerDetailHighlight.PeakHour(hour = 14, count = 2),
            TriggerDetailAnalytics.resolveHighlight(
                stats,
                TriggerDetailSelection(selectedHour = 99, selectedQuadrant = 9),
            ),
        )
    }

    @Test
    fun `computeBarTargetFraction clamps zero, minimum non-zero, and maximum values`() {
        assertEquals(0.04f, TriggerDetailAnalytics.computeBarTargetFraction(0, 10), 0.0001f)
        assertEquals(0.04f, TriggerDetailAnalytics.computeBarTargetFraction(-2, 10), 0.0001f)
        assertEquals(0.08f, TriggerDetailAnalytics.computeBarTargetFraction(1, 100), 0.0001f)
        assertEquals(0.5f, TriggerDetailAnalytics.computeBarTargetFraction(5, 10), 0.0001f)
        assertEquals(1.0f, TriggerDetailAnalytics.computeBarTargetFraction(15, 10), 0.0001f)
        assertEquals(1.0f, TriggerDetailAnalytics.computeBarTargetFraction(3, 0), 0.0001f)
    }

    @Test
    fun `TriggerDetailSelection Saver round-trips all combinations and falls back safely`() {
        val cases = listOf(
            TriggerDetailSelection(selectedHour = null, selectedQuadrant = null),
            TriggerDetailSelection(selectedHour = 0, selectedQuadrant = 0),
            TriggerDetailSelection(selectedHour = 23, selectedQuadrant = 3),
            TriggerDetailSelection(selectedHour = 14, selectedQuadrant = null),
            TriggerDetailSelection(selectedHour = null, selectedQuadrant = 2),
        )

        for (case in cases) {
            val restored = with(TriggerDetailSelection.Saver) {
                val saved = with(scope) { save(case) }!!
                restore(saved)
            }!!
            assertEquals(case, restored)
        }

        val malformed = with(TriggerDetailSelection.Saver) { restore(listOf(5)) }!!
        assertEquals(TriggerDetailSelection(), malformed)

        val outOfRange = with(TriggerDetailSelection.Saver) { restore(listOf(24, 4)) }!!
        assertEquals(TriggerDetailSelection(), outOfRange)
    }
}
