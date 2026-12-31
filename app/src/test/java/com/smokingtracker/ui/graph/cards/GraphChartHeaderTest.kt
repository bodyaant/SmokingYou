package com.smokingtracker.ui.graph.cards

import com.smokingtracker.StatisticsManager
import com.smokingtracker.ui.graph.models.ChartPeriod
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class GraphChartHeaderTest {

    private val nonEmptyWeekly = StatisticsManager.WeeklyComparisonData(
        thisWeekCount = 10,
        lastWeekCount = 12,
        difference = -2,
        percentChange = 17,
        trend = StatisticsManager.ComparisonTrend.DECREASED,
        thisWeekDailyAvg = 1.4f,
        lastWeekDailyAvg = 1.7f,
        diffDailyAvg = -0.3f,
        isCurrentWeek = true,
        daysElapsedThisWeek = 7,
        hasPreviousWeekData = true,
    )

    private val nonEmptyHourly = StatisticsManager.HourlyDistributionData(
        hourlyCounts = List(24) { if (it == 15) 4 else 0 },
        peakHour = 15,
        peakHourCount = 4,
        peakPeriod = StatisticsManager.DayPeriod.AFTERNOON,
        peakPeriodPercent = 100,
    )

    @Test
    fun `returns null whenever an item is highlighted`() {
        assertNull(
            resolveHeaderBadgeKind(
                isItemHighlighted = true,
                selectedPeriod = ChartPeriod.WEEK,
                totalCount = 10,
                weeklyComparison = nonEmptyWeekly,
                hasWeeklyComparisonAction = true,
                hourlyDistribution = nonEmptyHourly,
                hasPeakHoursAction = true,
            ),
        )
        assertNull(
            resolveHeaderBadgeKind(
                isItemHighlighted = true,
                selectedPeriod = ChartPeriod.DAY,
                totalCount = 10,
                weeklyComparison = nonEmptyWeekly,
                hasWeeklyComparisonAction = true,
                hourlyDistribution = nonEmptyHourly,
                hasPeakHoursAction = true,
            ),
        )
    }

    @Test
    fun `returns WEEKLY_COMPARISON only for WEEK with data and action`() {
        assertEquals(
            GraphHeaderBadgeKind.WEEKLY_COMPARISON,
            resolveHeaderBadgeKind(
                isItemHighlighted = false,
                selectedPeriod = ChartPeriod.WEEK,
                totalCount = 10,
                weeklyComparison = nonEmptyWeekly,
                hasWeeklyComparisonAction = true,
                hourlyDistribution = nonEmptyHourly,
                hasPeakHoursAction = true,
            ),
        )
        assertNull(
            resolveHeaderBadgeKind(
                isItemHighlighted = false,
                selectedPeriod = ChartPeriod.WEEK,
                totalCount = 10,
                weeklyComparison = nonEmptyWeekly,
                hasWeeklyComparisonAction = false,
                hourlyDistribution = nonEmptyHourly,
                hasPeakHoursAction = true,
            ),
        )
        assertNull(
            resolveHeaderBadgeKind(
                isItemHighlighted = false,
                selectedPeriod = ChartPeriod.WEEK,
                totalCount = 0,
                weeklyComparison = StatisticsManager.WeeklyComparisonData.EMPTY,
                hasWeeklyComparisonAction = true,
                hourlyDistribution = nonEmptyHourly,
                hasPeakHoursAction = true,
            ),
        )
        assertNull(
            resolveHeaderBadgeKind(
                isItemHighlighted = false,
                selectedPeriod = ChartPeriod.WEEK,
                totalCount = 10,
                weeklyComparison = null,
                hasWeeklyComparisonAction = true,
                hourlyDistribution = nonEmptyHourly,
                hasPeakHoursAction = true,
            ),
        )
    }

    @Test
    fun `returns PEAK_HOUR only for DAY with positive total, peak count, and action`() {
        assertEquals(
            GraphHeaderBadgeKind.PEAK_HOUR,
            resolveHeaderBadgeKind(
                isItemHighlighted = false,
                selectedPeriod = ChartPeriod.DAY,
                totalCount = 4,
                weeklyComparison = nonEmptyWeekly,
                hasWeeklyComparisonAction = true,
                hourlyDistribution = nonEmptyHourly,
                hasPeakHoursAction = true,
            ),
        )
        assertNull(
            resolveHeaderBadgeKind(
                isItemHighlighted = false,
                selectedPeriod = ChartPeriod.DAY,
                totalCount = 0,
                weeklyComparison = nonEmptyWeekly,
                hasWeeklyComparisonAction = true,
                hourlyDistribution = nonEmptyHourly,
                hasPeakHoursAction = true,
            ),
        )
        assertNull(
            resolveHeaderBadgeKind(
                isItemHighlighted = false,
                selectedPeriod = ChartPeriod.DAY,
                totalCount = 4,
                weeklyComparison = nonEmptyWeekly,
                hasWeeklyComparisonAction = true,
                hourlyDistribution = StatisticsManager.HourlyDistributionData.EMPTY,
                hasPeakHoursAction = true,
            ),
        )
        assertNull(
            resolveHeaderBadgeKind(
                isItemHighlighted = false,
                selectedPeriod = ChartPeriod.DAY,
                totalCount = 4,
                weeklyComparison = nonEmptyWeekly,
                hasWeeklyComparisonAction = true,
                hourlyDistribution = nonEmptyHourly,
                hasPeakHoursAction = false,
            ),
        )
    }

    @Test
    fun `returns null for MONTH and YEAR`() {
        for (period in listOf(ChartPeriod.MONTH, ChartPeriod.YEAR)) {
            assertNull(
                resolveHeaderBadgeKind(
                    isItemHighlighted = false,
                    selectedPeriod = period,
                    totalCount = 20,
                    weeklyComparison = nonEmptyWeekly,
                    hasWeeklyComparisonAction = true,
                    hourlyDistribution = nonEmptyHourly,
                    hasPeakHoursAction = true,
                ),
            )
        }
    }
}
