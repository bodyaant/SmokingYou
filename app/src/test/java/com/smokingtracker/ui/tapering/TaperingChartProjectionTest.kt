package com.smokingtracker.ui.tapering

import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.domain.statistics.TaperingPlan
import com.smokingtracker.domain.statistics.TaperingPoint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.Locale

class TaperingChartProjectionTest {

    private fun samplePlan(
        initialLimit: Int = 10,
        intervalDays: Int = 7,
        fromDate: LocalDate = LocalDate.of(2026, 5, 1),
    ): TaperingPlan = TaperingCalculator.calculatePlan(
        initialLimit = initialLimit,
        intervalDays = intervalDays,
        locale = Locale.US,
        fromDate = fromDate,
    )

    private fun emptyPlan(
        initialLimit: Int = 10,
        points: List<TaperingPoint> = emptyList(),
        targetDate: LocalDate = LocalDate.of(2027, 1, 15),
    ): TaperingPlan = TaperingPlan(
        initialLimit = initialLimit,
        intervalDays = 7,
        totalDaysToZero = 0,
        targetDate = targetDate,
        formattedTargetDate = "Jan 15, 2027",
        points = points,
        steps = emptyList(),
        cigarettesAvoided = 0,
    )

    @Test
    fun `canRenderChart requires at least two points and positive initialLimit`() {
        assertTrue(TaperingChartProjection.canRenderChart(samplePlan(initialLimit = 1)))
        assertTrue(TaperingChartProjection.canRenderChart(samplePlan(initialLimit = 15)))
        assertFalse(TaperingChartProjection.canRenderChart(emptyPlan(initialLimit = 10, points = emptyList())))
        assertFalse(
            TaperingChartProjection.canRenderChart(
                emptyPlan(
                    initialLimit = 10,
                    points = listOf(TaperingPoint(0, 10, LocalDate.of(2026, 5, 1))),
                ),
            ),
        )
        assertFalse(
            TaperingChartProjection.canRenderChart(
                emptyPlan(
                    initialLimit = 0,
                    points = listOf(
                        TaperingPoint(0, 0, LocalDate.of(2026, 5, 1)),
                        TaperingPoint(7, 0, LocalDate.of(2026, 5, 8)),
                    ),
                ),
            ),
        )
    }

    @Test
    fun `resolveStartYear uses first point year or falls back to targetDate year`() {
        assertEquals(2026, TaperingChartProjection.resolveStartYear(samplePlan(fromDate = LocalDate.of(2026, 12, 20))))
        assertEquals(2027, TaperingChartProjection.resolveStartYear(emptyPlan(targetDate = LocalDate.of(2027, 3, 1))))
    }

    @Test
    fun `formatHeaderDate and formatAxisDate include year only when crossing startYear`() {
        val usLocale = Locale.US
        val ruLocale = Locale.forLanguageTag("ru")
        val sameYearDate = LocalDate.of(2026, 8, 14)
        val nextYearDate = LocalDate.of(2027, 1, 5)

        val usHeaderSame = TaperingChartProjection.formatHeaderDate(sameYearDate, 2026, usLocale)
        val usHeaderNext = TaperingChartProjection.formatHeaderDate(nextYearDate, 2026, usLocale)
        val usAxisSame = TaperingChartProjection.formatAxisDate(sameYearDate, 2026, usLocale)
        val usAxisNext = TaperingChartProjection.formatAxisDate(nextYearDate, 2026, usLocale)

        assertFalse(usHeaderSame.contains("2026"))
        assertTrue(usHeaderNext.contains("2027"))
        assertFalse(usAxisSame.contains("2026"))
        assertTrue(usAxisNext.contains("27"))
        assertFalse(usAxisNext.contains("2027"))

        val ruHeaderSame = TaperingChartProjection.formatHeaderDate(sameYearDate, 2026, ruLocale)
        val ruHeaderNext = TaperingChartProjection.formatHeaderDate(nextYearDate, 2026, ruLocale)
        val ruAxisNext = TaperingChartProjection.formatAxisDate(nextYearDate, 2026, ruLocale)

        assertFalse(ruHeaderSame.contains("2026"))
        assertTrue(ruHeaderNext.contains("2027"))
        assertTrue(ruAxisNext.contains("27"))
    }

    @Test
    fun `resolvePointKind prioritizes START over GOAL when lastIndex is zero`() {
        assertEquals(TaperingPointKind.START, TaperingChartProjection.resolvePointKind(0, 0))
        assertEquals(TaperingPointKind.START, TaperingChartProjection.resolvePointKind(0, 5))
        assertEquals(TaperingPointKind.STEP, TaperingChartProjection.resolvePointKind(2, 5))
        assertEquals(TaperingPointKind.GOAL, TaperingChartProjection.resolvePointKind(5, 5))
    }

    @Test
    fun `resolveActivePointIndex handles null, bounds, and empty count`() {
        assertNull(TaperingChartProjection.resolveActivePointIndex(null, 5))
        assertNull(TaperingChartProjection.resolveActivePointIndex(-1, 5))
        assertNull(TaperingChartProjection.resolveActivePointIndex(5, 5))
        assertNull(TaperingChartProjection.resolveActivePointIndex(0, 0))
        assertEquals(0, TaperingChartProjection.resolveActivePointIndex(0, 5))
        assertEquals(4, TaperingChartProjection.resolveActivePointIndex(4, 5))
    }

    @Test
    fun `computeYAxisTicks returns distinct ticks matching limit thresholds`() {
        assertEquals(emptyList<Int>(), TaperingChartProjection.computeYAxisTicks(0))
        assertEquals(emptyList<Int>(), TaperingChartProjection.computeYAxisTicks(-3))
        assertEquals(listOf(0, 1), TaperingChartProjection.computeYAxisTicks(1))
        assertEquals(listOf(0, 2), TaperingChartProjection.computeYAxisTicks(2))
        assertEquals(listOf(0, 1, 3), TaperingChartProjection.computeYAxisTicks(3))
        assertEquals(listOf(0, 2, 4), TaperingChartProjection.computeYAxisTicks(4))
        assertEquals(listOf(0, 7, 15), TaperingChartProjection.computeYAxisTicks(15))
        assertEquals(listOf(0, 10, 20), TaperingChartProjection.computeYAxisTicks(20))
    }

    @Test
    fun `computePlotGeometry calculates standard bounds and clamps narrow or zero canvases`() {
        val standard = TaperingChartProjection.computePlotGeometry(
            canvasWidth = 300f,
            canvasHeight = 160f,
            yLabelWidth = 20f,
            xLabelHeight = 14f,
            markerPadPx = 7f,
            horizontalGapPx = 8f,
            minPlotRightMarginPx = 24f,
            topPadPx = 4f,
            bottomAxisTopGapPx = 8f,
            bottomAxisEndGapPx = 2f,
        )
        assertEquals(35f, standard.plotLeft, 0.001f)
        assertEquals(293f, standard.plotRight, 0.001f)
        assertEquals(11f, standard.plotTop, 0.001f)
        assertEquals(136f, standard.plotBottom, 0.001f)
        assertEquals(258f, standard.plotWidth, 0.001f)
        assertEquals(125f, standard.plotHeight, 0.001f)

        val narrow = TaperingChartProjection.computePlotGeometry(
            canvasWidth = 40f,
            canvasHeight = 20f,
            yLabelWidth = 50f,
            xLabelHeight = 30f,
            markerPadPx = 7f,
            horizontalGapPx = 8f,
            minPlotRightMarginPx = 24f,
            topPadPx = 4f,
            bottomAxisTopGapPx = 8f,
            bottomAxisEndGapPx = 2f,
        )
        assertEquals(16f, narrow.plotLeft, 0.001f)
        assertTrue(narrow.plotWidth >= 1f)
        assertTrue(narrow.plotHeight >= 1f)

        val zero = TaperingChartProjection.computePlotGeometry(
            canvasWidth = 0f,
            canvasHeight = 0f,
            yLabelWidth = 20f,
            xLabelHeight = 14f,
            markerPadPx = 7f,
            horizontalGapPx = 8f,
            minPlotRightMarginPx = 24f,
            topPadPx = 4f,
            bottomAxisTopGapPx = 8f,
            bottomAxisEndGapPx = 2f,
        )
        assertEquals(0f, zero.plotLeft, 0.001f)
        assertEquals(1f, zero.plotRight, 0.001f)
        assertEquals(1f, zero.plotWidth, 0.001f)
        assertEquals(1f, zero.plotHeight, 0.001f)
    }

    @Test
    fun `computeTickY maps ticks inside plot bounds and guards non-positive limit`() {
        val geometry = TaperingChartGeometry(
            plotLeft = 20f,
            plotRight = 220f,
            plotTop = 10f,
            plotBottom = 110f,
            yLabelWidth = 12f,
        )
        assertEquals(110f, TaperingChartProjection.computeTickY(0, 10, geometry), 0.001f)
        assertEquals(60f, TaperingChartProjection.computeTickY(5, 10, geometry), 0.001f)
        assertEquals(10f, TaperingChartProjection.computeTickY(10, 10, geometry), 0.001f)
        assertEquals(10f, TaperingChartProjection.computeTickY(20, 10, geometry), 0.001f)
        assertEquals(110f, TaperingChartProjection.computeTickY(-2, 10, geometry), 0.001f)
        assertEquals(110f, TaperingChartProjection.computeTickY(0, 0, geometry), 0.001f)
    }

    @Test
    fun `projectPoints maps endpoints to plot corners and clamps out-of-range values`() {
        val geometry = TaperingChartGeometry(
            plotLeft = 20f,
            plotRight = 220f,
            plotTop = 10f,
            plotBottom = 110f,
            yLabelWidth = 12f,
        )
        assertEquals(emptyList<TaperingProjectedPoint>(), TaperingChartProjection.projectPoints(emptyPlan(), geometry))

        val plan = samplePlan(initialLimit = 4, intervalDays = 5)
        val projected = TaperingChartProjection.projectPoints(plan, geometry)
        assertEquals(5, projected.size)
        assertEquals(20f, projected.first().x, 0.001f)
        assertEquals(10f, projected.first().y, 0.001f)
        assertEquals(220f, projected.last().x, 0.001f)
        assertEquals(110f, projected.last().y, 0.001f)
        for (i in 1 until projected.size) {
            assertTrue(projected[i].x > projected[i - 1].x)
            assertTrue(projected[i].y > projected[i - 1].y)
        }

        val outOfRange = TaperingPlan(
            initialLimit = 10,
            intervalDays = 5,
            totalDaysToZero = 10,
            targetDate = LocalDate.of(2026, 5, 11),
            formattedTargetDate = "May 11",
            points = listOf(
                TaperingPoint(-5, 15, LocalDate.of(2026, 4, 26)),
                TaperingPoint(25, -3, LocalDate.of(2026, 5, 26)),
            ),
            steps = emptyList(),
        )
        val clamped = TaperingChartProjection.projectPoints(outOfRange, geometry)
        assertEquals(TaperingProjectedPoint(20f, 10f), clamped[0])
        assertEquals(TaperingProjectedPoint(220f, 110f), clamped[1])
    }

    @Test
    fun `buildStepVertices creates horizontal-then-vertical steps`() {
        assertEquals(emptyList<TaperingProjectedPoint>(), TaperingChartProjection.buildStepVertices(emptyList()))

        val single = listOf(TaperingProjectedPoint(10f, 20f))
        assertEquals(single, TaperingChartProjection.buildStepVertices(single))

        val two = listOf(
            TaperingProjectedPoint(0f, 10f),
            TaperingProjectedPoint(50f, 40f),
        )
        assertEquals(
            listOf(
                TaperingProjectedPoint(0f, 10f),
                TaperingProjectedPoint(50f, 10f),
                TaperingProjectedPoint(50f, 40f),
            ),
            TaperingChartProjection.buildStepVertices(two),
        )

        val three = listOf(
            TaperingProjectedPoint(0f, 0f),
            TaperingProjectedPoint(10f, 5f),
            TaperingProjectedPoint(20f, 10f),
        )
        assertEquals(
            listOf(
                TaperingProjectedPoint(0f, 0f),
                TaperingProjectedPoint(10f, 0f),
                TaperingProjectedPoint(10f, 5f),
                TaperingProjectedPoint(20f, 5f),
                TaperingProjectedPoint(20f, 10f),
            ),
            TaperingChartProjection.buildStepVertices(three),
        )
    }

    @Test
    fun `shouldDrawFinishMarker respects threshold and clamps progress`() {
        assertFalse(TaperingChartProjection.shouldDrawFinishMarker(-0.5f))
        assertFalse(TaperingChartProjection.shouldDrawFinishMarker(0f))
        assertFalse(TaperingChartProjection.shouldDrawFinishMarker(0.979f))
        assertTrue(TaperingChartProjection.shouldDrawFinishMarker(0.98f))
        assertTrue(TaperingChartProjection.shouldDrawFinishMarker(1f))
        assertTrue(TaperingChartProjection.shouldDrawFinishMarker(1.5f))
    }

    @Test
    fun `resolveIndexForX maps edge-aligned tapering points and rejects invalid inputs`() {
        assertNull(TaperingChartProjection.resolveIndexForX(50f, 20f, 200f, 0))
        assertNull(TaperingChartProjection.resolveIndexForX(50f, 20f, 200f, -1))
        assertNull(TaperingChartProjection.resolveIndexForX(Float.NaN, 20f, 200f, 5))
        assertNull(TaperingChartProjection.resolveIndexForX(Float.POSITIVE_INFINITY, 20f, 200f, 5))
        assertNull(TaperingChartProjection.resolveIndexForX(50f, Float.NaN, 200f, 5))
        assertNull(TaperingChartProjection.resolveIndexForX(50f, 20f, Float.NaN, 5))

        assertEquals(0, TaperingChartProjection.resolveIndexForX(100f, 20f, 200f, 1))

        // 5 points -> indices 0..4 across [20f, 220f] (50px step)
        assertEquals(0, TaperingChartProjection.resolveIndexForX(-100f, 20f, 200f, 5))
        assertEquals(0, TaperingChartProjection.resolveIndexForX(20f, 20f, 200f, 5))
        assertEquals(0, TaperingChartProjection.resolveIndexForX(44f, 20f, 200f, 5))
        assertEquals(1, TaperingChartProjection.resolveIndexForX(46f, 20f, 200f, 5))
        assertEquals(2, TaperingChartProjection.resolveIndexForX(120f, 20f, 200f, 5))
        assertEquals(4, TaperingChartProjection.resolveIndexForX(220f, 20f, 200f, 5))
        assertEquals(4, TaperingChartProjection.resolveIndexForX(500f, 20f, 200f, 5))

        // Non-positive plotWidth is safely coerced to 1f
        assertEquals(0, TaperingChartProjection.resolveIndexForX(20f, 20f, 0f, 5))
        assertEquals(4, TaperingChartProjection.resolveIndexForX(25f, 20f, -10f, 5))
    }

    @Test
    fun `resolveTapSelection toggles same index and shouldSelectOnDrag detects changes`() {
        assertEquals(2, TaperingChartProjection.resolveTapSelection(null, 2))
        assertNull(TaperingChartProjection.resolveTapSelection(2, 2))
        assertEquals(3, TaperingChartProjection.resolveTapSelection(2, 3))

        assertTrue(TaperingChartProjection.shouldSelectOnDrag(null, 0))
        assertTrue(TaperingChartProjection.shouldSelectOnDrag(1, 2))
        assertFalse(TaperingChartProjection.shouldSelectOnDrag(2, 2))
    }

    @Test
    fun `resolveMidLabelPointIndex activates only at four or more points`() {
        assertNull(TaperingChartProjection.resolveMidLabelPointIndex(0))
        assertNull(TaperingChartProjection.resolveMidLabelPointIndex(1))
        assertNull(TaperingChartProjection.resolveMidLabelPointIndex(2))
        assertNull(TaperingChartProjection.resolveMidLabelPointIndex(3))
        assertEquals(2, TaperingChartProjection.resolveMidLabelPointIndex(4))
        assertEquals(2, TaperingChartProjection.resolveMidLabelPointIndex(5))
        assertEquals(8, TaperingChartProjection.resolveMidLabelPointIndex(16))
    }

    @Test
    fun `computeXAxisLayout hides mid and right labels when space is constrained`() {
        val wide = TaperingChartGeometry(
            plotLeft = 20f,
            plotRight = 320f,
            plotTop = 10f,
            plotBottom = 130f,
            yLabelWidth = 10f,
        )
        val wideLayout = TaperingChartProjection.computeXAxisLayout(
            geometry = wide,
            markerPadPx = 7f,
            leftLabelWidth = 40f,
            rightLabelWidth = 50f,
            minRightGapPx = 4f,
            midPointDayOffset = 35,
            totalDaysToZero = 70,
            midLabelWidth = 44f,
            minMidGapPx = 8f,
        )
        assertEquals(13f, wideLayout.leftLabelLeft, 0.001f)
        assertEquals(277f, wideLayout.rightLabelLeft, 0.001f)
        assertTrue(wideLayout.showRightLabel)
        assertEquals(148f, wideLayout.midLabelLeft, 0.001f)
        assertTrue(wideLayout.showMidLabel)

        val medium = TaperingChartGeometry(
            plotLeft = 20f,
            plotRight = 160f,
            plotTop = 10f,
            plotBottom = 130f,
            yLabelWidth = 10f,
        )
        val mediumLayout = TaperingChartProjection.computeXAxisLayout(
            geometry = medium,
            markerPadPx = 7f,
            leftLabelWidth = 45f,
            rightLabelWidth = 55f,
            minRightGapPx = 4f,
            midPointDayOffset = 35,
            totalDaysToZero = 70,
            midLabelWidth = 50f,
            minMidGapPx = 8f,
        )
        assertTrue(mediumLayout.showRightLabel)
        assertFalse(mediumLayout.showMidLabel)

        val tight = TaperingChartGeometry(
            plotLeft = 4f,
            plotRight = 90f,
            plotTop = 10f,
            plotBottom = 130f,
            yLabelWidth = 0f,
        )
        val tightLayout = TaperingChartProjection.computeXAxisLayout(
            geometry = tight,
            markerPadPx = 7f,
            leftLabelWidth = 60f,
            rightLabelWidth = 60f,
            minRightGapPx = 4f,
            midPointDayOffset = 35,
            totalDaysToZero = 70,
            midLabelWidth = 40f,
            minMidGapPx = 8f,
        )
        assertEquals(0f, tightLayout.leftLabelLeft, 0.001f)
        assertEquals(37f, tightLayout.rightLabelLeft, 0.001f)
        assertFalse(tightLayout.showRightLabel)
        assertFalse(tightLayout.showMidLabel)

        val noMidLayout = TaperingChartProjection.computeXAxisLayout(
            geometry = wide,
            markerPadPx = 7f,
            leftLabelWidth = 40f,
            rightLabelWidth = 50f,
            minRightGapPx = 4f,
            midPointDayOffset = null,
            totalDaysToZero = 70,
            midLabelWidth = null,
            minMidGapPx = 8f,
        )
        assertTrue(noMidLayout.showRightLabel)
        assertFalse(noMidLayout.showMidLabel)
        assertEquals(0f, noMidLayout.midLabelLeft, 0.001f)
    }
}
