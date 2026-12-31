package com.smokingtracker.ui.graph.models

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GraphMetricsCalculatorTest {

    @Test
    fun `calculatePeriodMetrics excludes future zero slots on current week`() {
        val weekData = listOf(10, 8, 0, 0, 0, 0, 0)

        val limitTen = calculatePeriodMetrics(dataPoints = weekData, todayIndex = 1, dailyLimit = 10)
        assertEquals(18, limitTen.totalCount)
        assertEquals(2, limitTen.elapsedCount)
        assertEquals(9.0f, limitTen.averagePerUnit, 0.001f)
        assertEquals(10, limitTen.peakCount)
        assertEquals(2, limitTen.inLimitCount)
        assertEquals(2, limitTen.inLimitTotal)

        val limitEight = calculatePeriodMetrics(dataPoints = weekData, todayIndex = 1, dailyLimit = 8)
        assertEquals(1, limitEight.inLimitCount)
        assertEquals(2, limitEight.inLimitTotal)
    }

    @Test
    fun `calculatePeriodMetrics uses full period when todayIndex is null`() {
        val pastWeek = listOf(10, 8, 6, 4, 2, 0, 5)
        val metrics = calculatePeriodMetrics(dataPoints = pastWeek, todayIndex = null, dailyLimit = 6)

        assertEquals(35, metrics.totalCount)
        assertEquals(7, metrics.elapsedCount)
        assertEquals(5.0f, metrics.averagePerUnit, 0.001f)
        assertEquals(10, metrics.peakCount)
        assertEquals(5, metrics.inLimitCount)
        assertEquals(7, metrics.inLimitTotal)
    }

    @Test
    fun `calculatePeriodMetrics excludes future zeros on current month`() {
        val monthData = List(31) { idx -> if (idx <= 8) 4 else 0 }
        val metrics = calculatePeriodMetrics(dataPoints = monthData, todayIndex = 8, dailyLimit = 5)

        assertEquals(36, metrics.totalCount)
        assertEquals(9, metrics.elapsedCount)
        assertEquals(4.0f, metrics.averagePerUnit, 0.001f)
        assertEquals(9, metrics.inLimitCount)
        assertEquals(9, metrics.inLimitTotal)
    }

    @Test
    fun `calculatePeriodMetrics handles empty list`() {
        val metrics = calculatePeriodMetrics(dataPoints = emptyList(), todayIndex = null, dailyLimit = 10)

        assertEquals(0, metrics.totalCount)
        assertEquals(0, metrics.elapsedCount)
        assertEquals(0f, metrics.averagePerUnit, 0.001f)
        assertEquals(0, metrics.peakCount)
        assertEquals(0, metrics.inLimitCount)
        assertEquals(0, metrics.inLimitTotal)
    }

    @Test
    fun `computeVisibleXLabelIndices returns sparse landmarks for dense periods and all for week or year`() {
        assertEquals(setOf(0, 6, 12, 18, 23), computeVisibleXLabelIndices(24, ChartPeriod.DAY))
        assertEquals(setOf(0, 7, 14, 21, 27), computeVisibleXLabelIndices(28, ChartPeriod.MONTH))
        assertEquals(setOf(0, 7, 14, 21, 29), computeVisibleXLabelIndices(30, ChartPeriod.MONTH))
        assertEquals(setOf(0, 7, 14, 21, 30), computeVisibleXLabelIndices(31, ChartPeriod.MONTH))
        assertEquals((0..6).toSet(), computeVisibleXLabelIndices(7, ChartPeriod.WEEK))
        assertEquals((0..11).toSet(), computeVisibleXLabelIndices(12, ChartPeriod.YEAR))
        assertEquals(emptySet<Int>(), computeVisibleXLabelIndices(0, ChartPeriod.DAY))
    }

    @Test
    fun `computeYAxisScale handles zero, small, large yearly, and limit-dominated datasets`() {
        val zeros = computeYAxisScale(listOf(0, 0, 0), dailyLimit = 0, showLimit = false)
        assertEquals(3, zeros.gridLevels)
        assertEquals(2, zeros.stepValue)
        assertEquals(6, zeros.maxGridValue)

        val small = computeYAxisScale(listOf(1, 2, 1), dailyLimit = 0, showLimit = false)
        assertEquals(2, small.stepValue)
        assertEquals(6, small.maxGridValue)

        val yearly = computeYAxisScale(listOf(120, 450, 310), dailyLimit = 10, showLimit = true)
        assertEquals(188, yearly.stepValue)
        assertEquals(564, yearly.maxGridValue)

        val limitDominated = computeYAxisScale(listOf(2, 3, 1), dailyLimit = 15, showLimit = true)
        assertEquals(7, limitDominated.stepValue)
        assertEquals(21, limitDominated.maxGridValue)
    }

    @Test
    fun `resolveLastSelectableIndex clamps to today or last index`() {
        assertEquals(-1, resolveLastSelectableIndex(0, null))
        assertEquals(6, resolveLastSelectableIndex(7, null))
        assertEquals(2, resolveLastSelectableIndex(7, 2))
        assertEquals(6, resolveLastSelectableIndex(7, 10))
    }

    @Test
    fun `calculatePeriodMetrics respects startIndex to exclude pre-tracking zero days`() {
        // Week data where days 0..2 are before tracking started, day 3 (startIndex=3) = 4, day 4 (todayIndex=4) = 2
        val data = listOf(0, 0, 0, 4, 2, 0, 0)
        val metrics = calculatePeriodMetrics(
            dataPoints = data,
            todayIndex = 4,
            dailyLimit = 5,
            startIndex = 3,
        )

        assertEquals(6, metrics.totalCount)
        assertEquals(2, metrics.elapsedCount)
        assertEquals(3f, metrics.averagePerUnit, 0.01f)
        assertEquals(4, metrics.peakCount)
        assertEquals(2, metrics.inLimitCount)
        assertEquals(2, metrics.inLimitTotal)
    }
}
