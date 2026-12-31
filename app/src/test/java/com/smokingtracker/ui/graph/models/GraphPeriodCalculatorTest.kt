package com.smokingtracker.ui.graph.models

import com.smokingtracker.ui.components.charts.ChartViewStyle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

class GraphPeriodCalculatorTest {

    private val zone = ZoneId.of("UTC")

    private fun at(date: LocalDate, hour: Int = 12, minute: Int = 0): Long =
        date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `resolvePeriodFromScrollTarget maps known targets and rejects unknown`() {
        assertEquals(ChartPeriod.DAY, GraphPeriodCalculator.resolvePeriodFromScrollTarget("daily"))
        assertEquals(ChartPeriod.WEEK, GraphPeriodCalculator.resolvePeriodFromScrollTarget("weekly"))
        assertEquals(ChartPeriod.MONTH, GraphPeriodCalculator.resolvePeriodFromScrollTarget("monthly"))
        assertEquals(ChartPeriod.YEAR, GraphPeriodCalculator.resolvePeriodFromScrollTarget("yearly"))
        assertNull(GraphPeriodCalculator.resolvePeriodFromScrollTarget("other"))
        assertNull(GraphPeriodCalculator.resolvePeriodFromScrollTarget(null))
    }

    @Test
    fun `resolveFirstTrackedDate distinguishes modes, ignores future, and clamps`() {
        val today = LocalDate.of(2026, 6, 15)
        val now = at(today, 12)
        val smoked = at(today.minusDays(5))
        val resisted = at(today.minusDays(3))
        val launch = at(today.minusDays(10))
        val quit = at(today.minusDays(7))

        assertEquals(
            today.minusDays(5),
            GraphPeriodCalculator.resolveFirstTrackedDate(
                nonFutureEntries = listOf(smoked),
                nonFutureResisted = listOf(resisted),
                isSmokeFreeMode = false,
                quitDateMillis = quit,
                trackingStartMillis = launch,
                todayLocalDate = today,
                nowMillis = now,
                zoneId = zone,
            ),
        )
        assertEquals(
            today.minusDays(10),
            GraphPeriodCalculator.resolveFirstTrackedDate(
                nonFutureEntries = listOf(smoked),
                nonFutureResisted = listOf(resisted),
                isSmokeFreeMode = true,
                quitDateMillis = quit,
                trackingStartMillis = launch,
                todayLocalDate = today,
                nowMillis = now,
                zoneId = zone,
            ),
        )
        assertNull(
            GraphPeriodCalculator.resolveFirstTrackedDate(
                nonFutureEntries = emptyList(),
                nonFutureResisted = emptyList(),
                isSmokeFreeMode = true,
                quitDateMillis = at(today.plusDays(1)),
                trackingStartMillis = at(today.plusDays(2)),
                todayLocalDate = today,
                nowMillis = now,
                zoneId = zone,
            ),
        )
        // Entry at nowMillis on tomorrow in another timezone is clamped to todayLocalDate
        assertEquals(
            today,
            GraphPeriodCalculator.resolveFirstTrackedDate(
                nonFutureEntries = listOf(at(today.plusDays(1), 0)),
                nonFutureResisted = emptyList(),
                isSmokeFreeMode = false,
                quitDateMillis = 0L,
                trackingStartMillis = null,
                todayLocalDate = today,
                nowMillis = at(today.plusDays(1), 0),
                zoneId = zone,
            ),
        )
    }

    @Test
    fun `canGoNext respects period boundaries and week start day`() {
        // Sunday 2026-06-14
        val sunday = LocalDate.of(2026, 6, 14)
        val saturday = LocalDate.of(2026, 6, 13)

        assertTrue(GraphPeriodCalculator.canGoNext(ChartPeriod.DAY, at(saturday), sunday, DayOfWeek.MONDAY, zone))
        assertFalse(GraphPeriodCalculator.canGoNext(ChartPeriod.DAY, at(sunday), sunday, DayOfWeek.MONDAY, zone))

        // Monday week start: Sat Jun 13 and Sun Jun 14 are in the same week
        assertFalse(GraphPeriodCalculator.canGoNext(ChartPeriod.WEEK, at(saturday), sunday, DayOfWeek.MONDAY, zone))
        // Sunday week start: Sat Jun 13 is previous week relative to Sun Jun 14
        assertTrue(GraphPeriodCalculator.canGoNext(ChartPeriod.WEEK, at(saturday), sunday, DayOfWeek.SUNDAY, zone))

        assertTrue(GraphPeriodCalculator.canGoNext(ChartPeriod.MONTH, at(LocalDate.of(2026, 5, 31)), sunday, DayOfWeek.MONDAY, zone))
        assertFalse(GraphPeriodCalculator.canGoNext(ChartPeriod.MONTH, at(LocalDate.of(2026, 6, 1)), sunday, DayOfWeek.MONDAY, zone))

        assertTrue(GraphPeriodCalculator.canGoNext(ChartPeriod.YEAR, at(LocalDate.of(2025, 12, 31)), sunday, DayOfWeek.MONDAY, zone))
        assertFalse(GraphPeriodCalculator.canGoNext(ChartPeriod.YEAR, at(LocalDate.of(2026, 1, 1)), sunday, DayOfWeek.MONDAY, zone))
    }

    @Test
    fun `shiftPeriodDateMillis shifts all periods cleanly including month clamping`() {
        val mar31 = at(LocalDate.of(2026, 3, 31), 15)
        val feb = java.time.Instant.ofEpochMilli(
            GraphPeriodCalculator.shiftPeriodDateMillis(ChartPeriod.MONTH, mar31, -1, zone),
        ).atZone(zone).toLocalDate()
        assertEquals(LocalDate.of(2026, 2, 28), feb)

        val leapMar31 = at(LocalDate.of(2024, 3, 31), 15)
        val leapFeb = java.time.Instant.ofEpochMilli(
            GraphPeriodCalculator.shiftPeriodDateMillis(ChartPeriod.MONTH, leapMar31, -1, zone),
        ).atZone(zone).toLocalDate()
        assertEquals(LocalDate.of(2024, 2, 29), leapFeb)

        val nextDay = java.time.Instant.ofEpochMilli(
            GraphPeriodCalculator.shiftPeriodDateMillis(ChartPeriod.DAY, mar31, 1, zone),
        ).atZone(zone).toLocalDate()
        assertEquals(LocalDate.of(2026, 4, 1), nextDay)

        val prevWeek = java.time.Instant.ofEpochMilli(
            GraphPeriodCalculator.shiftPeriodDateMillis(ChartPeriod.WEEK, mar31, -1, zone),
        ).atZone(zone).toLocalDate()
        assertEquals(LocalDate.of(2026, 3, 24), prevWeek)

        val nextYear = java.time.Instant.ofEpochMilli(
            GraphPeriodCalculator.shiftPeriodDateMillis(ChartPeriod.YEAR, mar31, 1, zone),
        ).atZone(zone).toLocalDate()
        assertEquals(LocalDate.of(2027, 3, 31), nextYear)
    }

    @Test
    fun `resolveTodayIndex and resolveFirstTrackedIndexInPeriod handle active and past periods`() {
        val today = LocalDate.of(2026, 6, 17) // Wednesday
        val todayMs = at(today, 14)

        assertEquals(14, GraphPeriodCalculator.resolveTodayIndex(ChartPeriod.DAY, todayMs, today, 14, DayOfWeek.MONDAY, zone))
        assertNull(GraphPeriodCalculator.resolveTodayIndex(ChartPeriod.DAY, at(today.minusDays(1)), today, 14, DayOfWeek.MONDAY, zone))

        assertEquals(2, GraphPeriodCalculator.resolveTodayIndex(ChartPeriod.WEEK, todayMs, today, 14, DayOfWeek.MONDAY, zone))
        assertNull(GraphPeriodCalculator.resolveTodayIndex(ChartPeriod.WEEK, at(today.minusDays(7)), today, 14, DayOfWeek.MONDAY, zone))

        assertEquals(16, GraphPeriodCalculator.resolveTodayIndex(ChartPeriod.MONTH, todayMs, today, 14, DayOfWeek.MONDAY, zone))
        assertNull(GraphPeriodCalculator.resolveTodayIndex(ChartPeriod.MONTH, at(LocalDate.of(2026, 5, 17)), today, 14, DayOfWeek.MONDAY, zone))

        assertEquals(5, GraphPeriodCalculator.resolveTodayIndex(ChartPeriod.YEAR, todayMs, today, 14, DayOfWeek.MONDAY, zone))
        assertNull(GraphPeriodCalculator.resolveTodayIndex(ChartPeriod.YEAR, at(LocalDate.of(2025, 6, 17)), today, 14, DayOfWeek.MONDAY, zone))

        val firstTracked = LocalDate.of(2026, 6, 16) // Tuesday (index 1 in Mon-start week)
        assertEquals(0, GraphPeriodCalculator.resolveFirstTrackedIndexInPeriod(ChartPeriod.DAY, firstTracked, todayMs, 24, DayOfWeek.MONDAY, zone))
        assertEquals(1, GraphPeriodCalculator.resolveFirstTrackedIndexInPeriod(ChartPeriod.WEEK, firstTracked, todayMs, 7, DayOfWeek.MONDAY, zone))
        assertEquals(7, GraphPeriodCalculator.resolveFirstTrackedIndexInPeriod(ChartPeriod.WEEK, firstTracked, at(today.minusDays(7)), 7, DayOfWeek.MONDAY, zone))
        assertEquals(15, GraphPeriodCalculator.resolveFirstTrackedIndexInPeriod(ChartPeriod.MONTH, firstTracked, todayMs, 30, DayOfWeek.MONDAY, zone))
        assertEquals(5, GraphPeriodCalculator.resolveFirstTrackedIndexInPeriod(ChartPeriod.YEAR, firstTracked, todayMs, 12, DayOfWeek.MONDAY, zone))
        assertEquals(12, GraphPeriodCalculator.resolveFirstTrackedIndexInPeriod(ChartPeriod.YEAR, firstTracked, at(LocalDate.of(2025, 6, 1)), 12, DayOfWeek.MONDAY, zone))
        assertEquals(0, GraphPeriodCalculator.resolveFirstTrackedIndexInPeriod(ChartPeriod.WEEK, null, todayMs, 7, DayOfWeek.MONDAY, zone))
    }

    @Test
    fun `resolveCleanDayIndices excludes pre-tracking, future, non-zero, and smoke-free mode`() {
        val today = LocalDate.of(2026, 6, 17) // Wed (idx 2, week starts Mon Jun 15)
        val weekData = listOf(0, 0, 0, 0, 0, 0, 0)
        // First tracked Tuesday (idx 1): idx 0 is pre-tracking, idx 1 & 2 are clean, idx 3..6 are future
        assertEquals(
            setOf(1, 2),
            GraphPeriodCalculator.resolveCleanDayIndices(
                currentData = weekData,
                period = ChartPeriod.WEEK,
                todayIndex = 2,
                firstTrackedDate = LocalDate.of(2026, 6, 16),
                firstTrackedIndexInPeriod = 1,
                periodDateMillis = at(today),
                todayLocalDate = today,
                weekStartDay = DayOfWeek.MONDAY,
                isSmokeFreeMode = false,
                zoneId = zone,
            ),
        )
        // Non-zero excluded
        assertEquals(
            setOf(2),
            GraphPeriodCalculator.resolveCleanDayIndices(
                currentData = listOf(0, 3, 0, 0, 0, 0, 0),
                period = ChartPeriod.WEEK,
                todayIndex = 2,
                firstTrackedDate = LocalDate.of(2026, 6, 16),
                firstTrackedIndexInPeriod = 1,
                periodDateMillis = at(today),
                todayLocalDate = today,
                weekStartDay = DayOfWeek.MONDAY,
                isSmokeFreeMode = false,
                zoneId = zone,
            ),
        )
        // Smoke-free mode returns empty set
        assertTrue(
            GraphPeriodCalculator.resolveCleanDayIndices(
                currentData = weekData,
                period = ChartPeriod.WEEK,
                todayIndex = 2,
                firstTrackedDate = LocalDate.of(2026, 6, 16),
                firstTrackedIndexInPeriod = 1,
                periodDateMillis = at(today),
                todayLocalDate = today,
                weekStartDay = DayOfWeek.MONDAY,
                isSmokeFreeMode = true,
                zoneId = zone,
            ).isEmpty(),
        )
    }

    @Test
    fun `selection, style, limit, and current month helpers behave as expected`() {
        assertEquals(2, GraphPeriodCalculator.resolveEffectiveSelection(2, 7, 3))
        assertNull(GraphPeriodCalculator.resolveEffectiveSelection(4, 7, 3))
        assertNull(GraphPeriodCalculator.resolveEffectiveSelection(-1, 7, null))
        assertEquals(6, GraphPeriodCalculator.resolveEffectiveSelection(6, 7, null))

        assertEquals(ChartViewStyle.CALENDAR, GraphPeriodCalculator.resolveEffectiveChartStyle(ChartPeriod.MONTH, ChartViewStyle.LINE, isCalendarMode = true))
        assertEquals(ChartViewStyle.LINE, GraphPeriodCalculator.resolveEffectiveChartStyle(ChartPeriod.WEEK, ChartViewStyle.LINE, isCalendarMode = true))
        assertEquals(ChartViewStyle.BARS, GraphPeriodCalculator.resolveEffectiveChartStyle(ChartPeriod.MONTH, ChartViewStyle.BARS, isCalendarMode = false))

        assertTrue(GraphPeriodCalculator.hasDailyLimitForPeriod(false, 10, ChartPeriod.WEEK))
        assertTrue(GraphPeriodCalculator.hasDailyLimitForPeriod(false, 10, ChartPeriod.MONTH))
        assertFalse(GraphPeriodCalculator.hasDailyLimitForPeriod(false, 10, ChartPeriod.DAY))
        assertFalse(GraphPeriodCalculator.hasDailyLimitForPeriod(false, 10, ChartPeriod.YEAR))
        assertFalse(GraphPeriodCalculator.hasDailyLimitForPeriod(true, 10, ChartPeriod.WEEK))
        assertFalse(GraphPeriodCalculator.hasDailyLimitForPeriod(false, 0, ChartPeriod.WEEK))

        assertTrue(GraphPeriodCalculator.isCurrentMonth(at(LocalDate.of(2026, 6, 1)), LocalDate.of(2026, 6, 30), zone))
        assertFalse(GraphPeriodCalculator.isCurrentMonth(at(LocalDate.of(2025, 6, 1)), LocalDate.of(2026, 6, 30), zone))
    }

    @Test
    fun `GraphPeriodFormatter formats headers, axis labels, and slice tooltips`() {
        val date = LocalDate.of(2026, 6, 17)
        val dateMs = at(date)
        val locale = Locale.US
        val yearLabels = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")

        assertTrue(GraphPeriodFormatter.formatPeriodHeader(ChartPeriod.DAY, dateMs, locale, DayOfWeek.MONDAY, zone).contains("2026"))
        assertTrue(GraphPeriodFormatter.formatPeriodHeader(ChartPeriod.WEEK, dateMs, locale, DayOfWeek.MONDAY, zone).contains(" - "))
        assertTrue(GraphPeriodFormatter.formatPeriodHeader(ChartPeriod.MONTH, dateMs, locale, DayOfWeek.MONDAY, zone).contains("2026"))
        assertEquals("2026", GraphPeriodFormatter.formatPeriodHeader(ChartPeriod.YEAR, dateMs, locale, DayOfWeek.MONDAY, zone))

        assertEquals(24, GraphPeriodFormatter.buildXAxisLabels(ChartPeriod.DAY, dateMs, 30, yearLabels, locale, DayOfWeek.MONDAY, true, zone).size)
        assertEquals(7, GraphPeriodFormatter.buildXAxisLabels(ChartPeriod.WEEK, dateMs, 30, yearLabels, locale, DayOfWeek.MONDAY, true, zone).size)
        assertEquals(listOf("1", "2", "3"), GraphPeriodFormatter.buildXAxisLabels(ChartPeriod.MONTH, dateMs, 3, yearLabels, locale, DayOfWeek.MONDAY, true, zone))
        assertEquals(yearLabels, GraphPeriodFormatter.buildXAxisLabels(ChartPeriod.YEAR, dateMs, 30, yearLabels, locale, DayOfWeek.MONDAY, true, zone))

        assertEquals("09:00–10:00", GraphPeriodFormatter.formatSliceTooltip(ChartPeriod.DAY, 9, dateMs, dateMs, dateMs, locale, DayOfWeek.MONDAY, true, zone))
        assertTrue(GraphPeriodFormatter.formatSliceTooltip(ChartPeriod.WEEK, 0, dateMs, dateMs, dateMs, locale, DayOfWeek.MONDAY, true, zone).isNotBlank())
        assertTrue(GraphPeriodFormatter.formatSliceTooltip(ChartPeriod.MONTH, 35, dateMs, dateMs, dateMs, locale, DayOfWeek.MONDAY, true, zone).isNotBlank())
        assertTrue(GraphPeriodFormatter.formatSliceTooltip(ChartPeriod.YEAR, 15, dateMs, dateMs, dateMs, locale, DayOfWeek.MONDAY, true, zone).contains("2026"))
    }
}
