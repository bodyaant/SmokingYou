package com.smokingtracker.ui.graph.sheets

import androidx.compose.runtime.saveable.SaverScope
import com.smokingtracker.StatisticsManager
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PeakSmokingHoursModelsTest {

    private val saverScope = SaverScope { true }

    private fun sampleDistribution(): StatisticsManager.HourlyDistributionData {
        val counts = MutableList(24) { 0 }
        counts[2] = 1
        counts[8] = 2
        counts[14] = 4
        counts[15] = 1
        counts[20] = 2
        return StatisticsManager.HourlyDistributionData(
            hourlyCounts = counts,
            peakHour = 14,
            peakHourCount = 4,
            peakPeriod = StatisticsManager.DayPeriod.AFTERNOON,
            peakPeriodPercent = 50,
            nightCount = 1,
            morningCount = 2,
            afternoonCount = 5,
            eveningCount = 2,
        )
    }

    @Test
    fun `totals max and quadrant summaries handle empty and populated distributions`() {
        val empty = StatisticsManager.HourlyDistributionData.EMPTY
        assertEquals(0, PeakHoursLogic.totalCount(empty))
        assertEquals(1, PeakHoursLogic.maxHourlyCount(empty))
        for (q in 0..3) {
            assertEquals(0, PeakHoursLogic.quadrantCount(empty, q))
            assertEquals(0, PeakHoursLogic.quadrantPercent(empty, q))
        }

        val sample = sampleDistribution()
        assertEquals(10, PeakHoursLogic.totalCount(sample))
        assertEquals(4, PeakHoursLogic.maxHourlyCount(sample))
        assertEquals(
            listOf(
                PeakHoursQuadrantSummary(index = 0, count = 1, percent = 10),
                PeakHoursQuadrantSummary(index = 1, count = 2, percent = 20),
                PeakHoursQuadrantSummary(index = 2, count = 5, percent = 50),
                PeakHoursQuadrantSummary(index = 3, count = 2, percent = 20),
            ),
            PeakHoursLogic.buildQuadrants(sample),
        )
        assertEquals(0, PeakHoursLogic.quadrantCount(sample, -1))
        assertEquals(0, PeakHoursLogic.quadrantCount(sample, 4))
        assertEquals(0, PeakHoursLogic.quadrantPercent(sample, -1))
        assertEquals(0, PeakHoursLogic.quadrantPercent(sample, 4))
        assertEquals(1, PeakHoursLogic.maxHourlyCount(empty.copy(hourlyCounts = emptyList())))

        // Rounding check: 1/3 -> 33%, 2/3 -> 67%
        val roundedDist = StatisticsManager.HourlyDistributionData(
            hourlyCounts = List(24) { if (it == 1) 1 else if (it == 13) 2 else 0 },
            peakHour = 13,
            peakHourCount = 2,
            peakPeriod = StatisticsManager.DayPeriod.AFTERNOON,
            peakPeriodPercent = 67,
            nightCount = 1,
            morningCount = 0,
            afternoonCount = 2,
            eveningCount = 0,
        )
        assertEquals(33, PeakHoursLogic.quadrantPercent(roundedDist, 0))
        assertEquals(67, PeakHoursLogic.quadrantPercent(roundedDist, 2))
    }

    @Test
    fun `isHourInQuadrant validates boundaries and invalid quadrants`() {
        assertTrue(PeakHoursLogic.isHourInQuadrant(0, 0))
        assertTrue(PeakHoursLogic.isHourInQuadrant(5, 0))
        assertFalse(PeakHoursLogic.isHourInQuadrant(6, 0))

        assertTrue(PeakHoursLogic.isHourInQuadrant(6, 1))
        assertTrue(PeakHoursLogic.isHourInQuadrant(11, 1))
        assertFalse(PeakHoursLogic.isHourInQuadrant(12, 1))

        assertTrue(PeakHoursLogic.isHourInQuadrant(12, 2))
        assertTrue(PeakHoursLogic.isHourInQuadrant(17, 2))
        assertFalse(PeakHoursLogic.isHourInQuadrant(18, 2))

        assertTrue(PeakHoursLogic.isHourInQuadrant(18, 3))
        assertTrue(PeakHoursLogic.isHourInQuadrant(23, 3))
        assertFalse(PeakHoursLogic.isHourInQuadrant(24, 3))
        assertFalse(PeakHoursLogic.isHourInQuadrant(10, -1))
        assertFalse(PeakHoursLogic.isHourInQuadrant(10, 4))
    }

    @Test
    fun `toggleQuadrant and toggleHour maintain quadrant compatibility`() {
        val keepHour = PeakHoursLogic.toggleQuadrant(
            PeakHoursSelection(selectedHour = 9, selectedQuadrant = null),
            quadrantIndex = 1,
        )
        assertEquals(PeakHoursSelection(selectedHour = 9, selectedQuadrant = 1), keepHour)

        val clearHour = PeakHoursLogic.toggleQuadrant(keepHour, quadrantIndex = 2)
        assertEquals(PeakHoursSelection(selectedHour = null, selectedQuadrant = 2), clearHour)

        val deselectQuad = PeakHoursLogic.toggleQuadrant(clearHour, quadrantIndex = 2)
        assertEquals(PeakHoursSelection(), deselectQuad)

        val keepQuad = PeakHoursLogic.toggleHour(
            PeakHoursSelection(selectedHour = null, selectedQuadrant = 2),
            hour = 15,
        )
        assertEquals(PeakHoursSelection(selectedHour = 15, selectedQuadrant = 2), keepQuad)

        val clearQuad = PeakHoursLogic.toggleHour(keepQuad, hour = 2)
        assertEquals(PeakHoursSelection(selectedHour = 2, selectedQuadrant = null), clearQuad)

        val deselectHour = PeakHoursLogic.toggleHour(clearQuad, hour = 2)
        assertEquals(PeakHoursSelection(), deselectHour)

        // Deselecting quadrant preserves in-quadrant hour; deselecting hour preserves quadrant
        assertEquals(
            PeakHoursSelection(selectedHour = 9, selectedQuadrant = null),
            PeakHoursLogic.toggleQuadrant(PeakHoursSelection(selectedHour = 9, selectedQuadrant = 1), quadrantIndex = 1),
        )
        assertEquals(
            PeakHoursSelection(selectedHour = null, selectedQuadrant = 1),
            PeakHoursLogic.toggleHour(PeakHoursSelection(selectedHour = 9, selectedQuadrant = 1), hour = 9),
        )

        // Out-of-range inputs are ignored
        val unchanged = PeakHoursSelection(selectedHour = 9, selectedQuadrant = 1)
        assertEquals(unchanged, PeakHoursLogic.toggleQuadrant(unchanged, quadrantIndex = -1))
        assertEquals(unchanged, PeakHoursLogic.toggleQuadrant(unchanged, quadrantIndex = 4))
        assertEquals(unchanged, PeakHoursLogic.toggleHour(unchanged, hour = -1))
        assertEquals(unchanged, PeakHoursLogic.toggleHour(unchanged, hour = 24))
    }

    @Test
    fun `scrubToHour reports hourChanged and clears incompatible quadrant`() {
        val current = PeakHoursSelection(selectedHour = 8, selectedQuadrant = 1)
        val unchanged = PeakHoursLogic.scrubToHour(current, hour = 8)
        assertFalse(unchanged.hourChanged)
        assertEquals(current, unchanged.selection)

        val sameQuad = PeakHoursLogic.scrubToHour(current, hour = 11)
        assertTrue(sameQuad.hourChanged)
        assertEquals(PeakHoursSelection(selectedHour = 11, selectedQuadrant = 1), sameQuad.selection)

        val otherQuad = PeakHoursLogic.scrubToHour(current, hour = 19)
        assertTrue(otherQuad.hourChanged)
        assertEquals(PeakHoursSelection(selectedHour = 19, selectedQuadrant = null), otherQuad.selection)

        // Even if selectedHour matches, incompatible quadrant is still cleared
        val incompatibleSameHour = PeakHoursLogic.scrubToHour(
            PeakHoursSelection(selectedHour = 19, selectedQuadrant = 1),
            hour = 19,
        )
        assertFalse(incompatibleSameHour.hourChanged)
        assertEquals(PeakHoursSelection(selectedHour = 19, selectedQuadrant = null), incompatibleSameHour.selection)
        // Scrubbing from initial state and from quadrant-only selection
        val fromEmpty = PeakHoursLogic.scrubToHour(PeakHoursSelection(), hour = 14)
        assertTrue(fromEmpty.hourChanged)
        assertEquals(PeakHoursSelection(selectedHour = 14, selectedQuadrant = null), fromEmpty.selection)

        val fromQuadOnly = PeakHoursLogic.scrubToHour(PeakHoursSelection(selectedHour = null, selectedQuadrant = 1), hour = 7)
        assertTrue(fromQuadOnly.hourChanged)
        assertEquals(PeakHoursSelection(selectedHour = 7, selectedQuadrant = 1), fromQuadOnly.selection)

        // Out-of-range hour is ignored
        val invalid = PeakHoursLogic.scrubToHour(current, hour = 24)
        assertFalse(invalid.hourChanged)
        assertEquals(current, invalid.selection)
    }

    @Test
    fun `resolveHourIndexForX maps width into 0 to 23 and rejects invalid geometry`() {
        assertNull(PeakHoursLogic.resolveHourIndexForX(10f, 0f))
        assertNull(PeakHoursLogic.resolveHourIndexForX(10f, -24f))
        assertNull(PeakHoursLogic.resolveHourIndexForX(Float.NaN, 240f))
        assertNull(PeakHoursLogic.resolveHourIndexForX(10f, Float.NaN))
        assertNull(PeakHoursLogic.resolveHourIndexForX(Float.POSITIVE_INFINITY, 240f))
        assertNull(PeakHoursLogic.resolveHourIndexForX(Float.NEGATIVE_INFINITY, 240f))
        assertNull(PeakHoursLogic.resolveHourIndexForX(10f, Float.POSITIVE_INFINITY))
        assertNull(PeakHoursLogic.resolveHourIndexForX(10f, 240f, hourCount = 0))

        assertEquals(0, PeakHoursLogic.resolveHourIndexForX(-10f, 240f))
        assertEquals(0, PeakHoursLogic.resolveHourIndexForX(0f, 240f))
        assertEquals(1, PeakHoursLogic.resolveHourIndexForX(10f, 240f))
        assertEquals(12, PeakHoursLogic.resolveHourIndexForX(120f, 240f))
        assertEquals(23, PeakHoursLogic.resolveHourIndexForX(239.9f, 240f))
        assertEquals(23, PeakHoursLogic.resolveHourIndexForX(240f, 240f))
        assertEquals(23, PeakHoursLogic.resolveHourIndexForX(500f, 240f))
        assertEquals(9, PeakHoursLogic.resolveHourIndexForX(200f, 240f, hourCount = 10))
    }

    @Test
    fun `resolveSummary follows priority SelectedHour over SelectedQuadrant over OverallPeak and NoData`() {
        val empty = StatisticsManager.HourlyDistributionData.EMPTY
        assertEquals(PeakHoursSummary.NoData, PeakHoursLogic.resolveSummary(empty, PeakHoursSelection()))

        val sample = sampleDistribution()
        assertEquals(
            PeakHoursSummary.OverallPeak(StatisticsManager.DayPeriod.AFTERNOON, 50),
            PeakHoursLogic.resolveSummary(sample, PeakHoursSelection()),
        )
        assertEquals(
            PeakHoursSummary.SelectedQuadrant(quadrantIndex = 1, count = 2, percent = 20),
            PeakHoursLogic.resolveSummary(sample, PeakHoursSelection(selectedQuadrant = 1)),
        )
        assertEquals(
            PeakHoursSummary.SelectedHour(hour = 14, count = 4),
            PeakHoursLogic.resolveSummary(sample, PeakHoursSelection(selectedHour = 14, selectedQuadrant = 1)),
        )
        // Out of range falls through cleanly (both invalid, and invalid hour with valid quadrant)
        assertEquals(
            PeakHoursSummary.OverallPeak(StatisticsManager.DayPeriod.AFTERNOON, 50),
            PeakHoursLogic.resolveSummary(sample, PeakHoursSelection(selectedHour = 99, selectedQuadrant = 8)),
        )
        assertEquals(
            PeakHoursSummary.SelectedQuadrant(quadrantIndex = 2, count = 5, percent = 50),
            PeakHoursLogic.resolveSummary(sample, PeakHoursSelection(selectedHour = 99, selectedQuadrant = 2)),
        )
        assertEquals(
            PeakHoursSummary.SelectedHour(hour = 0, count = 0),
            PeakHoursLogic.resolveSummary(empty, PeakHoursSelection(selectedHour = 0)),
        )
        assertEquals(
            PeakHoursSummary.SelectedQuadrant(quadrantIndex = 1, count = 0, percent = 0),
            PeakHoursLogic.resolveSummary(empty, PeakHoursSelection(selectedQuadrant = 1)),
        )
        assertEquals(
            PeakHoursSummary.NoData,
            PeakHoursLogic.resolveSummary(sample.copy(peakPeriod = null), PeakHoursSelection()),
        )
        assertEquals(
            PeakHoursSummary.NoData,
            PeakHoursLogic.resolveSummary(empty.copy(peakPeriod = StatisticsManager.DayPeriod.MORNING), PeakHoursSelection()),
        )
    }

    @Test
    fun `computeBarTargetFraction clamps zero minimum non-zero and max values`() {
        assertEquals(0.04f, PeakHoursLogic.computeBarTargetFraction(0, 10), 0.0001f)
        assertEquals(0.04f, PeakHoursLogic.computeBarTargetFraction(-3, 10), 0.0001f)
        assertEquals(0.08f, PeakHoursLogic.computeBarTargetFraction(1, 100), 0.0001f)
        assertEquals(0.5f, PeakHoursLogic.computeBarTargetFraction(5, 10), 0.0001f)
        assertEquals(1.0f, PeakHoursLogic.computeBarTargetFraction(15, 10), 0.0001f)
        assertEquals(1.0f, PeakHoursLogic.computeBarTargetFraction(2, 0), 0.0001f)
    }

    @Test
    fun `PeakHoursSelection Saver round trips combinations and falls back safely`() {
        val cases = listOf(
            PeakHoursSelection(null, null),
            PeakHoursSelection(0, 0),
            PeakHoursSelection(23, 3),
            PeakHoursSelection(14, null),
            PeakHoursSelection(null, 2),
        )
        for (case in cases) {
            val saved = with(PeakHoursSelection.Saver) {
                with(saverScope) { save(case) }
            }!!
            assertTrue(saved is List<*>)
            assertTrue((saved as List<*>).all { it is Int })
            val restored = with(PeakHoursSelection.Saver) { restore(saved) }!!
            assertEquals(case, restored)
        }

        assertEquals(PeakHoursSelection(), with(PeakHoursSelection.Saver) { restore(emptyList<Any>()) })
        assertEquals(PeakHoursSelection(), with(PeakHoursSelection.Saver) { restore(listOf("bad", "alsoBad")) })
        assertEquals(PeakHoursSelection(selectedHour = 14, selectedQuadrant = null), with(PeakHoursSelection.Saver) { restore(listOf(14, 99)) })
        assertEquals(PeakHoursSelection(selectedHour = null, selectedQuadrant = 2), with(PeakHoursSelection.Saver) { restore(listOf(99, 2)) })
        assertEquals(PeakHoursSelection(), with(PeakHoursSelection.Saver) { restore(listOf(5)) })
        assertEquals(PeakHoursSelection(), with(PeakHoursSelection.Saver) { restore(listOf(24, 4)) })
        assertEquals(PeakHoursSelection(), with(PeakHoursSelection.Saver) { restore(listOf(-5, -2)) })
    }
}
