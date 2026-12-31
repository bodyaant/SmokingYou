package com.smokingtracker.ui.graph

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaverScope
import com.smokingtracker.StatisticsViewModel
import com.smokingtracker.ui.components.charts.ChartViewStyle
import com.smokingtracker.ui.graph.models.ChartPeriod
import com.smokingtracker.ui.graph.models.GraphControlsState
import com.smokingtracker.ui.graph.models.GraphOverlayState
import com.smokingtracker.ui.statistics.models.GraphScrollRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class GraphScreenStateTest {

    private val scope = SaverScope { true }
    private val zone = ZoneId.of("UTC")

    @Test
    fun `GraphControlsState Saver round-trips all periods, styles, selections, and calendar flag`() {
        val cases = buildList {
            for (period in ChartPeriod.entries) {
                for (style in ChartViewStyle.entries) {
                    add(
                        GraphControlsState(
                            selectedPeriod = period,
                            preferredChartStyle = style,
                            isCalendarMode = style == ChartViewStyle.CALENDAR,
                            selectedIndex = when (period) {
                                ChartPeriod.DAY -> null
                                ChartPeriod.WEEK -> 0
                                ChartPeriod.MONTH -> 14
                                ChartPeriod.YEAR -> 11
                            },
                            dailyDateMillis = 1_700_000_001_000L,
                            weeklyDateMillis = 1_700_000_002_000L,
                            monthlyDateMillis = 1_700_000_003_000L,
                            yearlyDateMillis = 1_700_000_004_000L,
                        ),
                    )
                }
            }
        }

        for (case in cases) {
            val restored = with(GraphControlsState.Saver) {
                val saved = with(scope) { save(case) }!!
                restore(saved)
            }
            assertEquals(case, restored, "Round-trip failed for $case")
        }
    }

    @Test
    fun `GraphControlsState Saver safely falls back on truncated or unknown tokens`() {
        val truncated = with(GraphControlsState.Saver) { restore(listOf("day")) }!!
        assertEquals(ChartPeriod.WEEK, truncated.selectedPeriod)
        assertEquals(ChartViewStyle.BARS, truncated.preferredChartStyle)
        assertNull(truncated.selectedIndex)

        val unknown = with(GraphControlsState.Saver) {
            restore(listOf("decade", "pie", true, false, 99, 10L, 20L, 30L, 40L))
        }!!
        assertEquals(ChartPeriod.WEEK, unknown.selectedPeriod)
        assertEquals(ChartViewStyle.BARS, unknown.preferredChartStyle)
        assertEquals(true, unknown.isCalendarMode)
        assertNull(unknown.selectedIndex)
        assertEquals(10L, unknown.dailyDateMillis)
        assertEquals(40L, unknown.yearlyDateMillis)
    }

    @Test
    fun `GraphOverlayState Saver round-trips all variants and handles unknown tokens`() {
        val cases = listOf(
            GraphOverlayState.None,
            GraphOverlayState.DatePicker(ChartPeriod.DAY),
            GraphOverlayState.DatePicker(ChartPeriod.WEEK),
            GraphOverlayState.DatePicker(ChartPeriod.MONTH),
            GraphOverlayState.DatePicker(ChartPeriod.YEAR),
            GraphOverlayState.WeeklyComparison,
            GraphOverlayState.PeakHours,
            GraphOverlayState.Support,
        )

        for (case in cases) {
            val restored = with(GraphOverlayState.Saver) {
                val saved = with(scope) { save(case) }!!
                restore(saved)
            }
            assertEquals(case, restored, "Round-trip failed for $case")
        }

        assertEquals(GraphOverlayState.None, with(GraphOverlayState.Saver) { restore(listOf("bogus")) })
        assertEquals(
            GraphOverlayState.DatePicker(ChartPeriod.WEEK),
            with(GraphOverlayState.Saver) { restore(listOf("date_picker", "bogus")) },
        )
    }

    @Test
    fun `GraphScreenState manages controls, overlays, scroll requests, and pause-resume ticks`() {
        val start = LocalDate.of(2026, 6, 15).atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli()
        val state = GraphScreenState(
            controlsState = mutableStateOf(GraphControlsState.initial(start)),
            overlayState = mutableStateOf(GraphOverlayState.None),
            clockTickState = mutableIntStateOf(0),
        )

        // Resume without prior pause does not bump tick
        state.onResume()
        assertEquals(0, state.clockTick)
        state.onPause()
        state.onResume()
        assertEquals(1, state.clockTick)
        state.onMinuteTick()
        assertEquals(2, state.clockTick)

        state.selectIndex(3)
        state.selectPeriod(ChartPeriod.MONTH)
        assertEquals(ChartPeriod.MONTH, state.controls.selectedPeriod)
        assertNull(state.controls.selectedIndex)

        state.selectChartStyle(ChartViewStyle.CALENDAR)
        assertEquals(true, state.controls.isCalendarMode)
        assertEquals(ChartViewStyle.BARS, state.controls.preferredChartStyle)

        state.selectChartStyle(ChartViewStyle.LINE)
        assertEquals(false, state.controls.isCalendarMode)
        assertEquals(ChartViewStyle.LINE, state.controls.preferredChartStyle)

        state.selectIndex(5)
        state.shiftCurrentPeriod(-1, zone)
        assertNull(state.controls.selectedIndex)
        assertEquals(
            LocalDate.of(2026, 5, 15),
            java.time.Instant.ofEpochMilli(state.controls.monthlyDateMillis).atZone(zone).toLocalDate(),
        )

        val targetMillis = LocalDate.of(2025, 12, 10).atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli()
        state.applyScrollRequest(GraphScrollRequest("yearly", targetMillis))
        assertEquals(ChartPeriod.YEAR, state.controls.selectedPeriod)
        assertEquals(targetMillis, state.controls.yearlyDateMillis)
        assertNull(state.controls.selectedIndex)

        state.selectIndex(2)
        state.applyScrollRequest(GraphScrollRequest("unknown", targetMillis))
        assertEquals(ChartPeriod.YEAR, state.controls.selectedPeriod)
        assertNull(state.controls.selectedIndex)

        state.jumpToToday(start)
        assertEquals(start, state.controls.yearlyDateMillis)

        state.openDatePicker()
        assertEquals(GraphOverlayState.DatePicker(ChartPeriod.YEAR), state.overlay)
        state.openWeeklyComparison()
        assertEquals(GraphOverlayState.WeeklyComparison, state.overlay)
        state.openPeakHours()
        assertEquals(GraphOverlayState.PeakHours, state.overlay)
        state.openSupport()
        assertEquals(GraphOverlayState.Support, state.overlay)
        state.dismissOverlay()
        assertEquals(GraphOverlayState.None, state.overlay)
    }

    @Test
    fun `sanitizeSavingsGoal clears empty zero, clamps max, and rejects invalid input`() {
        assertEquals("" to 0f, StatisticsViewModel.sanitizeSavingsGoal("", 0f))
        assertEquals("" to 0f, StatisticsViewModel.sanitizeSavingsGoal("   ", -5f))
        assertEquals("" to 0f, StatisticsViewModel.sanitizeSavingsGoal("", Float.NaN))
        assertNull(StatisticsViewModel.sanitizeSavingsGoal("Bike", 0f))
        assertNull(StatisticsViewModel.sanitizeSavingsGoal("Bike", -10f))
        assertNull(StatisticsViewModel.sanitizeSavingsGoal("Bike", Float.POSITIVE_INFINITY))
        assertNull(StatisticsViewModel.sanitizeSavingsGoal("   ", 100f))
        assertEquals("Bike" to 500f, StatisticsViewModel.sanitizeSavingsGoal("  Bike  ", 500f))
        assertEquals(
            "House" to StatisticsViewModel.MAX_SAVINGS_GOAL_AMOUNT,
            StatisticsViewModel.sanitizeSavingsGoal("House", 999_999_999f),
        )
    }
}
