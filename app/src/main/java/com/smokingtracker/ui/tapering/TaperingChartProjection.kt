package com.smokingtracker.ui.tapering

import com.smokingtracker.domain.statistics.TaperingPlan
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

internal enum class TaperingPointKind {
    START,
    STEP,
    GOAL,
}

internal data class TaperingChartGeometry(
    val plotLeft: Float,
    val plotRight: Float,
    val plotTop: Float,
    val plotBottom: Float,
    val yLabelWidth: Float,
) {
    val plotWidth: Float get() = (plotRight - plotLeft).coerceAtLeast(1f)
    val plotHeight: Float get() = (plotBottom - plotTop).coerceAtLeast(1f)
}

internal data class TaperingProjectedPoint(
    val x: Float,
    val y: Float,
)

internal data class TaperingXAxisLayout(
    val leftLabelLeft: Float,
    val rightLabelLeft: Float,
    val showRightLabel: Boolean,
    val midLabelLeft: Float,
    val showMidLabel: Boolean,
)

internal object TaperingChartProjection {

    const val FINISH_MARKER_PROGRESS_THRESHOLD = 0.98f
    const val MIN_POINTS_FOR_MID_LABEL = 4

    fun canRenderChart(plan: TaperingPlan): Boolean =
        plan.points.size >= 2 && plan.initialLimit > 0

    fun resolveStartYear(plan: TaperingPlan): Int =
        plan.points.firstOrNull()?.date?.year ?: plan.targetDate.year

    fun formatHeaderDate(date: LocalDate, startYear: Int, locale: Locale): String =
        if (date.year != startYear) {
            LocalizedDateTimeFormatter.formatShortDayMonthYear(date, locale, shortYear = false)
        } else {
            LocalizedDateTimeFormatter.formatShortDayMonth(date, locale)
        }

    fun formatAxisDate(date: LocalDate, startYear: Int, locale: Locale): String =
        if (date.year != startYear) {
            LocalizedDateTimeFormatter.formatShortDayMonthYear(date, locale, shortYear = true)
        } else {
            LocalizedDateTimeFormatter.formatShortDayMonth(date, locale)
        }

    fun resolvePointKind(index: Int, lastIndex: Int): TaperingPointKind = when (index) {
        0 -> TaperingPointKind.START
        lastIndex -> TaperingPointKind.GOAL
        else -> TaperingPointKind.STEP
    }

    fun resolveActivePointIndex(selectedIndex: Int?, pointCount: Int): Int? =
        selectedIndex?.takeIf { it in 0 until pointCount }

    fun computeYAxisTicks(initialLimit: Int): List<Int> = when {
        initialLimit <= 0 -> emptyList()
        initialLimit <= 2 -> listOf(0, initialLimit)
        else -> listOf(0, initialLimit / 2, initialLimit).distinct()
    }

    fun computePlotGeometry(
        canvasWidth: Float,
        canvasHeight: Float,
        yLabelWidth: Float,
        xLabelHeight: Float,
        markerPadPx: Float,
        horizontalGapPx: Float,
        minPlotRightMarginPx: Float,
        topPadPx: Float,
        bottomAxisTopGapPx: Float,
        bottomAxisEndGapPx: Float,
    ): TaperingChartGeometry {
        val plotLeft = (yLabelWidth + horizontalGapPx + markerPadPx)
            .coerceAtMost((canvasWidth - minPlotRightMarginPx).coerceAtLeast(0f))
        val plotRight = (canvasWidth - markerPadPx).coerceAtLeast(plotLeft + 1f)
        val plotTop = topPadPx + markerPadPx
        val bottomAxisHeight = bottomAxisTopGapPx + xLabelHeight + bottomAxisEndGapPx
        val plotBottom = (canvasHeight - bottomAxisHeight).coerceAtLeast(plotTop + 1f)

        return TaperingChartGeometry(
            plotLeft = plotLeft,
            plotRight = plotRight,
            plotTop = plotTop,
            plotBottom = plotBottom,
            yLabelWidth = yLabelWidth,
        )
    }

    fun computeTickY(
        tick: Int,
        initialLimit: Int,
        geometry: TaperingChartGeometry,
    ): Float {
        val maxLimit = initialLimit.toFloat().coerceAtLeast(1f)
        val ratio = (tick.toFloat() / maxLimit).coerceIn(0f, 1f)
        return geometry.plotBottom - geometry.plotHeight * ratio
    }

    fun projectPoints(
        plan: TaperingPlan,
        geometry: TaperingChartGeometry,
    ): List<TaperingProjectedPoint> {
        val maxLimit = plan.initialLimit.toFloat().coerceAtLeast(1f)
        val totalDays = plan.totalDaysToZero.toFloat().coerceAtLeast(1f)
        return plan.points.map { pt ->
            val x = geometry.plotLeft + (pt.dayOffset.toFloat() / totalDays).coerceIn(0f, 1f) * geometry.plotWidth
            val y = geometry.plotTop + (1f - (pt.limit.toFloat() / maxLimit)).coerceIn(0f, 1f) * geometry.plotHeight
            TaperingProjectedPoint(x = x, y = y)
        }
    }

    fun buildStepVertices(points: List<TaperingProjectedPoint>): List<TaperingProjectedPoint> {
        if (points.size <= 1) return points
        val vertices = ArrayList<TaperingProjectedPoint>(points.size * 2 - 1)
        vertices.add(points.first())
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            vertices.add(TaperingProjectedPoint(x = curr.x, y = prev.y))
            vertices.add(curr)
        }
        return vertices
    }

    fun shouldDrawFinishMarker(drawProgress: Float): Boolean =
        drawProgress.coerceIn(0f, 1f) >= FINISH_MARKER_PROGRESS_THRESHOLD

    fun resolveIndexForX(
        x: Float,
        plotLeft: Float,
        plotWidth: Float,
        pointCount: Int,
    ): Int? {
        if (pointCount <= 0 || !x.isFinite() || !plotLeft.isFinite() || !plotWidth.isFinite()) {
            return null
        }
        if (pointCount == 1) return 0
        val width = plotWidth.coerceAtLeast(1f)
        val localX = x - plotLeft
        val last = pointCount - 1
        return ((localX / width) * last).roundToInt().coerceIn(0, last)
    }

    fun resolveTapSelection(currentSelectedIndex: Int?, tappedIndex: Int): Int? =
        if (currentSelectedIndex == tappedIndex) null else tappedIndex

    fun shouldSelectOnDrag(currentSelectedIndex: Int?, draggedIndex: Int): Boolean =
        draggedIndex != currentSelectedIndex

    fun resolveMidLabelPointIndex(pointCount: Int): Int? =
        if (pointCount >= MIN_POINTS_FOR_MID_LABEL) pointCount / 2 else null

    fun computeXAxisLayout(
        geometry: TaperingChartGeometry,
        markerPadPx: Float,
        leftLabelWidth: Float,
        rightLabelWidth: Float,
        minRightGapPx: Float,
        midPointDayOffset: Int?,
        totalDaysToZero: Int,
        midLabelWidth: Float?,
        minMidGapPx: Float,
    ): TaperingXAxisLayout {
        val leftLabelLeft = (geometry.plotLeft - markerPadPx).coerceAtLeast(0f)
        val rightLabelLeft = (geometry.plotRight + markerPadPx - rightLabelWidth)
            .coerceAtLeast(geometry.plotLeft)
        val showRightLabel = rightLabelLeft >= leftLabelLeft + leftLabelWidth + minRightGapPx

        val midLeft: Float
        val showMidLabel: Boolean
        if (midPointDayOffset != null && midLabelWidth != null) {
            val totalDays = totalDaysToZero.toFloat().coerceAtLeast(1f)
            val midCenterX = geometry.plotLeft +
                (midPointDayOffset.toFloat() / totalDays).coerceIn(0f, 1f) * geometry.plotWidth
            midLeft = midCenterX - midLabelWidth / 2f
            val fitsLeft = midLeft >= leftLabelLeft + leftLabelWidth + minMidGapPx
            val fitsRight = midLeft + midLabelWidth + minMidGapPx <= rightLabelLeft
            showMidLabel = fitsLeft && fitsRight
        } else {
            midLeft = 0f
            showMidLabel = false
        }

        return TaperingXAxisLayout(
            leftLabelLeft = leftLabelLeft,
            rightLabelLeft = rightLabelLeft,
            showRightLabel = showRightLabel,
            midLabelLeft = midLeft,
            showMidLabel = showMidLabel,
        )
    }
}
