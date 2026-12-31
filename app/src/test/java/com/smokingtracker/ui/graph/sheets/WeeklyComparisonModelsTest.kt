package com.smokingtracker.ui.graph.sheets

import com.smokingtracker.StatisticsManager
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class WeeklyComparisonModelsTest {

    private val utc = ZoneId.of("UTC")

    private fun utcMillis(date: LocalDate, hour: Int = 12): Long =
        date.atTime(hour, 0).atZone(utc).toInstant().toEpochMilli()

    private fun comparisonData(
        trend: StatisticsManager.ComparisonTrend = StatisticsManager.ComparisonTrend.NO_CHANGE,
        hasPreviousWeekData: Boolean = true,
        percentChange: Int = 25,
        diffDailyAvg: Float = -1.5f,
    ): StatisticsManager.WeeklyComparisonData = StatisticsManager.WeeklyComparisonData(
        thisWeekCount = 14,
        lastWeekCount = if (hasPreviousWeekData) 21 else 0,
        difference = -7,
        percentChange = percentChange,
        trend = trend,
        thisWeekDailyAvg = 2.0f,
        lastWeekDailyAvg = 3.0f,
        diffDailyAvg = diffDailyAvg,
        isCurrentWeek = true,
        daysElapsedThisWeek = 7,
        hasPreviousWeekData = hasPreviousWeekData,
    )

    @Test
    fun `resolveDateRanges respects MONDAY vs SUNDAY firstDayOfWeek and timezone rollovers`() {
        // 2027-01-01 is a Friday
        val refDate = LocalDate.of(2027, 1, 1)
        val refMillis = utcMillis(refDate)

        val mondayRanges = WeeklyComparisonLogic.resolveDateRanges(
            referenceMillis = refMillis,
            zoneId = utc,
            locale = Locale.forLanguageTag("ru"),
            weekStartDay = DayOfWeek.MONDAY,
        )
        assertEquals(LocalDate.of(2026, 12, 28), mondayRanges.thisWeekStart)
        assertEquals(LocalDate.of(2027, 1, 3), mondayRanges.thisWeekEnd)
        assertEquals(LocalDate.of(2026, 12, 21), mondayRanges.previousWeekStart)
        assertEquals(LocalDate.of(2026, 12, 27), mondayRanges.previousWeekEnd)
        assertTrue(mondayRanges.thisWeekFormatted.contains("28"))
        assertTrue(mondayRanges.thisWeekFormatted.contains("3"))
        assertTrue(mondayRanges.thisWeekFormatted.contains("–"))
        assertTrue(mondayRanges.previousWeekFormatted.contains("21"))
        assertTrue(mondayRanges.previousWeekFormatted.contains("27"))
        assertTrue(mondayRanges.previousWeekFormatted.contains("–"))

        // Sunday start on Sunday itself (2026-12-27) starts new week
        val sundayRef = LocalDate.of(2026, 12, 27)
        val sundayRanges = WeeklyComparisonLogic.resolveDateRanges(
            referenceMillis = utcMillis(sundayRef),
            zoneId = utc,
            locale = Locale.US,
            weekStartDay = DayOfWeek.SUNDAY,
        )
        assertEquals(LocalDate.of(2026, 12, 27), sundayRanges.thisWeekStart)
        assertEquals(LocalDate.of(2027, 1, 2), sundayRanges.thisWeekEnd)
        assertEquals(LocalDate.of(2026, 12, 20), sundayRanges.previousWeekStart)
        assertEquals(LocalDate.of(2026, 12, 26), sundayRanges.previousWeekEnd)
        assertEquals("Dec 27 – Jan 2", sundayRanges.thisWeekFormatted)
        assertEquals("Dec 20 – Dec 26", sundayRanges.previousWeekFormatted)

        // Negative timezone offset: Mon 2027-01-04 02:00 UTC is Sun 2027-01-03 21:00 America/New_York
        val nyZone = ZoneId.of("America/New_York")
        val monEarlyUtc = utcMillis(LocalDate.of(2027, 1, 4), hour = 2)
        val nyRanges = WeeklyComparisonLogic.resolveDateRanges(
            referenceMillis = monEarlyUtc,
            zoneId = nyZone,
            locale = Locale.US,
            weekStartDay = DayOfWeek.MONDAY,
        )
        assertEquals(LocalDate.of(2026, 12, 28), nyRanges.thisWeekStart)
        assertEquals(LocalDate.of(2027, 1, 3), nyRanges.thisWeekEnd)

        // Positive timezone offset: Sun 2027-01-03 16:00 UTC is Mon 2027-01-04 01:00 Asia/Tokyo
        val tokyoZone = ZoneId.of("Asia/Tokyo")
        val sunLateUtc = utcMillis(LocalDate.of(2027, 1, 3), hour = 16)
        val tokyoRanges = WeeklyComparisonLogic.resolveDateRanges(
            referenceMillis = sunLateUtc,
            zoneId = tokyoZone,
            locale = Locale.US,
            weekStartDay = DayOfWeek.MONDAY,
        )
        assertEquals(LocalDate.of(2027, 1, 4), tokyoRanges.thisWeekStart)
        assertEquals(LocalDate.of(2027, 1, 10), tokyoRanges.thisWeekEnd)
    }

    @Test
    fun `resolveTrendBadge maps all 8 branch and mode combinations consistently`() {
        // !hasPreviousWeekData overrides INCREASED/DECREASED and keeps highlightThisWeekAsWarning false
        val noPrevTracking = WeeklyComparisonLogic.resolveTrendBadge(
            comparisonData(trend = StatisticsManager.ComparisonTrend.INCREASED, hasPreviousWeekData = false, percentChange = 0, diffDailyAvg = 2.0f),
            isSmokeFreeMode = false,
        )
        assertEquals(WeeklyTrendKind.NO_PREVIOUS_DATA, noPrevTracking.kind)
        assertEquals(WeeklyTrendTone.NEUTRAL, noPrevTracking.tone)
        assertEquals(WeeklyTrendIconKind.FLAT, noPrevTracking.iconKind)
        assertEquals(2.0f, noPrevTracking.absDiffDailyAvg, 0.001f)
        assertFalse(noPrevTracking.highlightThisWeekAsWarning)

        val noPrevSmokeFree = WeeklyComparisonLogic.resolveTrendBadge(
            comparisonData(trend = StatisticsManager.ComparisonTrend.DECREASED, hasPreviousWeekData = false, percentChange = 0, diffDailyAvg = -1.0f),
            isSmokeFreeMode = true,
        )
        assertEquals(WeeklyTrendKind.NO_PREVIOUS_DATA, noPrevSmokeFree.kind)
        assertEquals(WeeklyTrendTone.NEUTRAL, noPrevSmokeFree.tone)
        assertEquals(WeeklyTrendIconKind.FLAT, noPrevSmokeFree.iconKind)
        assertEquals(1.0f, noPrevSmokeFree.absDiffDailyAvg, 0.001f)
        assertFalse(noPrevSmokeFree.highlightThisWeekAsWarning)

        val decreasedTracking = WeeklyComparisonLogic.resolveTrendBadge(
            comparisonData(trend = StatisticsManager.ComparisonTrend.DECREASED, percentChange = 30, diffDailyAvg = -2.4f),
            isSmokeFreeMode = false,
        )
        assertEquals(WeeklyTrendKind.DECREASED, decreasedTracking.kind)
        assertEquals(WeeklyTrendTone.POSITIVE, decreasedTracking.tone)
        assertEquals(WeeklyTrendIconKind.TRENDING_DOWN, decreasedTracking.iconKind)
        assertEquals(30, decreasedTracking.percentChange)
        assertEquals(2.4f, decreasedTracking.absDiffDailyAvg, 0.001f)
        assertFalse(decreasedTracking.highlightThisWeekAsWarning)

        val decreasedSmokeFree = WeeklyComparisonLogic.resolveTrendBadge(
            comparisonData(trend = StatisticsManager.ComparisonTrend.DECREASED, percentChange = 15, diffDailyAvg = -0.8f),
            isSmokeFreeMode = true,
        )
        assertEquals(WeeklyTrendKind.DECREASED, decreasedSmokeFree.kind)
        assertEquals(WeeklyTrendTone.POSITIVE, decreasedSmokeFree.tone)
        assertEquals(WeeklyTrendIconKind.TRENDING_DOWN, decreasedSmokeFree.iconKind)
        assertEquals(15, decreasedSmokeFree.percentChange)
        assertEquals(0.8f, decreasedSmokeFree.absDiffDailyAvg, 0.001f)
        assertFalse(decreasedSmokeFree.highlightThisWeekAsWarning)

        val increasedTracking = WeeklyComparisonLogic.resolveTrendBadge(
            comparisonData(trend = StatisticsManager.ComparisonTrend.INCREASED, percentChange = 40, diffDailyAvg = 1.8f),
            isSmokeFreeMode = false,
        )
        assertEquals(WeeklyTrendKind.INCREASED, increasedTracking.kind)
        assertEquals(WeeklyTrendTone.WARNING, increasedTracking.tone)
        assertEquals(WeeklyTrendIconKind.TRENDING_UP, increasedTracking.iconKind)
        assertEquals(40, increasedTracking.percentChange)
        assertEquals(1.8f, increasedTracking.absDiffDailyAvg, 0.001f)
        assertTrue(increasedTracking.highlightThisWeekAsWarning)

        val increasedSmokeFree = WeeklyComparisonLogic.resolveTrendBadge(
            comparisonData(trend = StatisticsManager.ComparisonTrend.INCREASED, percentChange = 40, diffDailyAvg = 1.8f),
            isSmokeFreeMode = true,
        )
        assertEquals(WeeklyTrendKind.INCREASED, increasedSmokeFree.kind)
        assertEquals(WeeklyTrendTone.ACCENT, increasedSmokeFree.tone)
        assertEquals(WeeklyTrendIconKind.TRENDING_UP, increasedSmokeFree.iconKind)
        assertEquals(40, increasedSmokeFree.percentChange)
        assertEquals(1.8f, increasedSmokeFree.absDiffDailyAvg, 0.001f)
        assertFalse(increasedSmokeFree.highlightThisWeekAsWarning)

        val noChangeTracking = WeeklyComparisonLogic.resolveTrendBadge(
            comparisonData(trend = StatisticsManager.ComparisonTrend.NO_CHANGE, percentChange = 0, diffDailyAvg = 0f),
            isSmokeFreeMode = false,
        )
        assertEquals(WeeklyTrendKind.NO_CHANGE, noChangeTracking.kind)
        assertEquals(WeeklyTrendTone.NEUTRAL, noChangeTracking.tone)
        assertEquals(WeeklyTrendIconKind.FLAT, noChangeTracking.iconKind)
        assertFalse(noChangeTracking.highlightThisWeekAsWarning)

        val noChangeSmokeFree = WeeklyComparisonLogic.resolveTrendBadge(
            comparisonData(trend = StatisticsManager.ComparisonTrend.NO_CHANGE, percentChange = 0, diffDailyAvg = 0f),
            isSmokeFreeMode = true,
        )
        assertEquals(WeeklyTrendKind.NO_CHANGE, noChangeSmokeFree.kind)
        assertEquals(WeeklyTrendTone.NEUTRAL, noChangeSmokeFree.tone)
        assertEquals(WeeklyTrendIconKind.FLAT, noChangeSmokeFree.iconKind)
        assertFalse(noChangeSmokeFree.highlightThisWeekAsWarning)
    }

    @Test
    fun `computeBarFractions and formatDailyAverage handle zeros ratios floor and locales`() {
        val zeroFractions = WeeklyComparisonLogic.computeBarFractions(0f, 0f)
        assertEquals(0f, zeroFractions.thisWeekFraction, 0.0001f)
        assertEquals(0f, zeroFractions.lastWeekFraction, 0.0001f)

        val lastHigher = WeeklyComparisonLogic.computeBarFractions(2.5f, 5.0f)
        assertEquals(0.5f, lastHigher.thisWeekFraction, 0.0001f)
        assertEquals(1.0f, lastHigher.lastWeekFraction, 0.0001f)

        val thisHigher = WeeklyComparisonLogic.computeBarFractions(6.0f, 3.0f)
        assertEquals(1.0f, thisHigher.thisWeekFraction, 0.0001f)
        assertEquals(0.5f, thisHigher.lastWeekFraction, 0.0001f)

        val equalNonZero = WeeklyComparisonLogic.computeBarFractions(4.0f, 4.0f)
        assertEquals(1.0f, equalNonZero.thisWeekFraction, 0.0001f)
        assertEquals(1.0f, equalNonZero.lastWeekFraction, 0.0001f)

        val subFloor = WeeklyComparisonLogic.computeBarFractions(0.05f, 0.02f)
        assertEquals(0.5f, subFloor.thisWeekFraction, 0.0001f)
        assertEquals(0.2f, subFloor.lastWeekFraction, 0.0001f)

        val negativeClamped = WeeklyComparisonLogic.computeBarFractions(-1f, 2f)
        assertEquals(0f, negativeClamped.thisWeekFraction, 0.0001f)
        assertEquals(1f, negativeClamped.lastWeekFraction, 0.0001f)

        assertEquals("0.0", WeeklyComparisonLogic.formatDailyAverage(0f, Locale.US))
        assertEquals("2.5", WeeklyComparisonLogic.formatDailyAverage(2.54f, Locale.US))
        assertEquals("2.6", WeeklyComparisonLogic.formatDailyAverage(2.56f, Locale.US))
        assertEquals("2,5", WeeklyComparisonLogic.formatDailyAverage(2.54f, Locale.forLanguageTag("ru")))
    }
}
