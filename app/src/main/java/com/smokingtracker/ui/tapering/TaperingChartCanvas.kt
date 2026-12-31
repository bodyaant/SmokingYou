package com.smokingtracker.ui.tapering

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.TaperingPlan
import com.smokingtracker.ui.components.charts.ChartColorPalette
import com.smokingtracker.ui.components.charts.ChartGeometryHolder
import com.smokingtracker.ui.components.charts.LimitDashPathEffect
import com.smokingtracker.ui.components.charts.SelectionDashPathEffect
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
internal fun TaperingChartCanvas(
    plan: TaperingPlan,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    drawProgressProvider: () -> Float,
    palette: ChartColorPalette,
    cardContainerColor: Color,
    vibrationEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val locale = LocalLocale.current.platformLocale
    val textMeasurer = rememberTextMeasurer()

    val startYear = TaperingChartProjection.resolveStartYear(plan)
    val todayLabel = stringResource(R.string.settings_quit_date_today)
    val cigsPerDayUnit = stringResource(R.string.daily_limit_cigs_per_day)

    val yAxisStyle = MaterialTheme.typography.labelSmall.copy(
        color = palette.onSurfaceVariant.copy(alpha = 0.6f),
    )
    val xAxisStyle = MaterialTheme.typography.labelSmall.copy(
        color = palette.onSurfaceVariant.copy(alpha = 0.75f),
    )
    val xAxisGoalStyle = MaterialTheme.typography.labelSmall.copy(
        color = palette.cleanDay,
    )

    val stepPath = remember { Path() }
    val fillPath = remember { Path() }
    val geometryHolder = remember { ChartGeometryHolder() }

    val currentSelectedIndex = rememberUpdatedState(selectedIndex)
    val currentOnSelectIndex = rememberUpdatedState(onSelectIndex)
    val currentVibrationEnabled = rememberUpdatedState(vibrationEnabled)
    val currentPointCount = rememberUpdatedState(plan.points.size)

    val activeIdx = TaperingChartProjection.resolveActivePointIndex(selectedIndex, plan.points.size)
    val chartDescription = if (activeIdx != null) {
        val activePoint = plan.points[activeIdx]
        val label = taperingPointTitle(
            point = activePoint,
            index = activeIdx,
            lastIndex = plan.points.lastIndex,
            startYear = startYear,
            locale = locale,
            todayLabel = todayLabel,
        )
        "$label, ${activePoint.limit} $cigsPerDayUnit"
    } else {
        pluralStringResource(
            R.plurals.tapering_chart_a11y_desc,
            plan.totalDaysToZero,
            plan.initialLimit,
            plan.totalDaysToZero,
            plan.formattedTargetDate,
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .semantics { contentDescription = chartDescription }
            .taperingChartScrubPointerInput(
                pointCount = plan.points.size,
                geometryHolder = geometryHolder,
                currentSelectedIndex = currentSelectedIndex,
                currentOnSelectIndex = currentOnSelectIndex,
                currentVibrationEnabled = currentVibrationEnabled,
                currentPointCount = currentPointCount,
                haptic = haptic,
            ),
    ) {
        val maxWidthSample = textMeasurer.measure("${plan.initialLimit}", yAxisStyle).size.width.toFloat()
        val minWidthSample = textMeasurer.measure("00", yAxisStyle).size.width.toFloat()
        val yLabelWidth = maxOf(maxWidthSample, minWidthSample)
        val sampleXHeight = textMeasurer.measure("00", xAxisStyle).size.height.toFloat()
        val markerPad = 7.dp.toPx()

        val geometry = TaperingChartProjection.computePlotGeometry(
            canvasWidth = size.width,
            canvasHeight = size.height,
            yLabelWidth = yLabelWidth,
            xLabelHeight = sampleXHeight,
            markerPadPx = markerPad,
            horizontalGapPx = Spacing.sm.toPx(),
            minPlotRightMarginPx = 24.dp.toPx(),
            topPadPx = Spacing.xs.toPx(),
            bottomAxisTopGapPx = Spacing.sm.toPx(),
            bottomAxisEndGapPx = Spacing.xxs.toPx(),
        )
        geometryHolder.plotLeft = geometry.plotLeft
        geometryHolder.plotWidth = geometry.plotWidth

        drawTaperingGridAndYAxis(
            initialLimit = plan.initialLimit,
            geometry = geometry,
            markerPad = markerPad,
            palette = palette,
            textMeasurer = textMeasurer,
            yAxisStyle = yAxisStyle,
        )

        val projectedPoints = TaperingChartProjection.projectPoints(plan, geometry)
        val progress = drawProgressProvider().coerceIn(0f, 1f)

        drawTaperingStepSeries(
            projectedPoints = projectedPoints,
            geometry = geometry,
            markerPad = markerPad,
            progress = progress,
            palette = palette,
            stepPath = stepPath,
            fillPath = fillPath,
        )

        drawTaperingMarkers(
            plan = plan,
            projectedPoints = projectedPoints,
            geometry = geometry,
            selectedIndex = selectedIndex,
            progress = progress,
            palette = palette,
            cardContainerColor = cardContainerColor,
        )

        drawTaperingXAxisLabels(
            plan = plan,
            geometry = geometry,
            markerPad = markerPad,
            startYear = startYear,
            locale = locale,
            todayLabel = todayLabel,
            textMeasurer = textMeasurer,
            xAxisStyle = xAxisStyle,
            xAxisGoalStyle = xAxisGoalStyle,
        )
    }
}

private fun Modifier.taperingChartScrubPointerInput(
    pointCount: Int,
    geometryHolder: ChartGeometryHolder,
    currentSelectedIndex: State<Int?>,
    currentOnSelectIndex: State<(Int?) -> Unit>,
    currentVibrationEnabled: State<Boolean>,
    currentPointCount: State<Int>,
    haptic: HapticFeedback,
): Modifier = pointerInput(pointCount) {
    coroutineScope {
        launch {
            detectTapGestures(
                onTap = { offset ->
                    val idx = TaperingChartProjection.resolveIndexForX(
                        x = offset.x,
                        plotLeft = geometryHolder.plotLeft,
                        plotWidth = geometryHolder.plotWidth,
                        pointCount = currentPointCount.value,
                    ) ?: return@detectTapGestures
                    val next = TaperingChartProjection.resolveTapSelection(
                        currentSelectedIndex = currentSelectedIndex.value,
                        tappedIndex = idx,
                    )
                    currentOnSelectIndex.value(next)
                    if (next != null) {
                        HapticFeedbackHelper.performTick(currentVibrationEnabled.value, haptic)
                    }
                },
            )
        }
        launch {
            detectHorizontalDragGestures(
                onDragStart = { offset ->
                    val idx = TaperingChartProjection.resolveIndexForX(
                        x = offset.x,
                        plotLeft = geometryHolder.plotLeft,
                        plotWidth = geometryHolder.plotWidth,
                        pointCount = currentPointCount.value,
                    ) ?: return@detectHorizontalDragGestures
                    currentOnSelectIndex.value(idx)
                    HapticFeedbackHelper.performLightTick(currentVibrationEnabled.value, haptic)
                },
                onHorizontalDrag = { change, _ ->
                    change.consume()
                    val idx = TaperingChartProjection.resolveIndexForX(
                        x = change.position.x,
                        plotLeft = geometryHolder.plotLeft,
                        plotWidth = geometryHolder.plotWidth,
                        pointCount = currentPointCount.value,
                    ) ?: return@detectHorizontalDragGestures
                    if (TaperingChartProjection.shouldSelectOnDrag(currentSelectedIndex.value, idx)) {
                        currentOnSelectIndex.value(idx)
                        HapticFeedbackHelper.performLightTick(currentVibrationEnabled.value, haptic)
                    }
                },
            )
        }
    }
}

private fun DrawScope.drawTaperingGridAndYAxis(
    initialLimit: Int,
    geometry: TaperingChartGeometry,
    markerPad: Float,
    palette: ChartColorPalette,
    textMeasurer: TextMeasurer,
    yAxisStyle: TextStyle,
) {
    val yTicks = TaperingChartProjection.computeYAxisTicks(initialLimit)
    yTicks.forEach { tick ->
        val y = TaperingChartProjection.computeTickY(tick, initialLimit, geometry)
        if (tick == 0) {
            drawLine(
                color = palette.cleanDay.copy(alpha = 0.55f),
                start = Offset(geometry.plotLeft - markerPad, y),
                end = Offset(geometry.plotRight + markerPad, y),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = LimitDashPathEffect,
            )
        } else {
            drawLine(
                color = palette.outlineVariant.copy(alpha = 0.22f),
                start = Offset(geometry.plotLeft - markerPad, y),
                end = Offset(geometry.plotRight + markerPad, y),
                strokeWidth = 0.8.dp.toPx(),
            )
        }

        val measured = textMeasurer.measure("$tick", yAxisStyle)
        val textX = (geometry.yLabelWidth - measured.size.width).coerceAtLeast(0f)
        val maxTextY = (geometry.plotBottom - measured.size.height).coerceAtLeast(0f)
        val textY = (y - measured.size.height / 2f).coerceIn(0f, maxTextY)
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(textX, textY),
        )
    }
}

private fun DrawScope.drawTaperingStepSeries(
    projectedPoints: List<TaperingProjectedPoint>,
    geometry: TaperingChartGeometry,
    markerPad: Float,
    progress: Float,
    palette: ChartColorPalette,
    stepPath: Path,
    fillPath: Path,
) {
    val stepVertices = TaperingChartProjection.buildStepVertices(projectedPoints)
    if (stepVertices.isEmpty()) return

    stepPath.rewind()
    fillPath.rewind()

    val first = stepVertices.first()
    stepPath.moveTo(first.x, first.y)
    fillPath.moveTo(first.x, geometry.plotBottom)
    fillPath.lineTo(first.x, first.y)

    for (i in 1 until stepVertices.size) {
        val vertex = stepVertices[i]
        stepPath.lineTo(vertex.x, vertex.y)
        fillPath.lineTo(vertex.x, vertex.y)
    }

    val last = stepVertices.last()
    fillPath.lineTo(last.x, geometry.plotBottom)
    fillPath.close()

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(
            palette.primary.copy(alpha = 0.28f),
            palette.primary.copy(alpha = 0.02f),
        ),
        startY = geometry.plotTop,
        endY = geometry.plotBottom,
    )

    clipRect(
        left = geometry.plotLeft - markerPad,
        top = 0f,
        right = geometry.plotLeft + geometry.plotWidth * progress + markerPad,
        bottom = size.height,
    ) {
        drawPath(path = fillPath, brush = gradientBrush)
        drawPath(
            path = stepPath,
            color = palette.primary,
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Miter,
            ),
        )
    }
}

private fun DrawScope.drawTaperingMarkers(
    plan: TaperingPlan,
    projectedPoints: List<TaperingProjectedPoint>,
    geometry: TaperingChartGeometry,
    selectedIndex: Int?,
    progress: Float,
    palette: ChartColorPalette,
    cardContainerColor: Color,
) {
    if (projectedPoints.isEmpty()) return

    val firstPt = projectedPoints.first()
    val firstCenter = Offset(firstPt.x, firstPt.y)
    drawCircle(color = palette.primary.copy(alpha = 0.16f), radius = 7.dp.toPx(), center = firstCenter)
    drawCircle(color = cardContainerColor, radius = 4.5.dp.toPx(), center = firstCenter)
    drawCircle(color = palette.primary, radius = 3.dp.toPx(), center = firstCenter)

    if (TaperingChartProjection.shouldDrawFinishMarker(progress)) {
        val lastPt = projectedPoints.last()
        val lastCenter = Offset(lastPt.x, lastPt.y)
        drawCircle(color = palette.cleanDay.copy(alpha = 0.22f), radius = 9.dp.toPx(), center = lastCenter)
        drawCircle(color = cardContainerColor, radius = 5.5.dp.toPx(), center = lastCenter)
        drawCircle(color = palette.cleanDay, radius = 3.5.dp.toPx(), center = lastCenter)
    }

    val selIdx = TaperingChartProjection.resolveActivePointIndex(selectedIndex, projectedPoints.size)
    if (selIdx != null) {
        val selPt = projectedPoints[selIdx]
        val selCenter = Offset(selPt.x, selPt.y)
        val dotColor = if (plan.points[selIdx].limit == 0) palette.cleanDay else palette.primary
        drawLine(
            color = dotColor.copy(alpha = 0.45f),
            start = Offset(selCenter.x, geometry.plotTop),
            end = Offset(selCenter.x, geometry.plotBottom),
            strokeWidth = 1.dp.toPx(),
            pathEffect = SelectionDashPathEffect,
        )
        drawCircle(color = dotColor.copy(alpha = 0.22f), radius = 10.dp.toPx(), center = selCenter)
        drawCircle(color = cardContainerColor, radius = 6.dp.toPx(), center = selCenter)
        drawCircle(color = dotColor, radius = 4.dp.toPx(), center = selCenter)
    }
}

private fun DrawScope.drawTaperingXAxisLabels(
    plan: TaperingPlan,
    geometry: TaperingChartGeometry,
    markerPad: Float,
    startYear: Int,
    locale: Locale,
    todayLabel: String,
    textMeasurer: TextMeasurer,
    xAxisStyle: TextStyle,
    xAxisGoalStyle: TextStyle,
) {
    val xLabelTop = geometry.plotBottom + Spacing.sm.toPx()
    val leftMeasured = textMeasurer.measure(todayLabel, xAxisStyle)
    val rightLabel = TaperingChartProjection.formatAxisDate(plan.targetDate, startYear, locale)
    val rightMeasured = textMeasurer.measure(rightLabel, xAxisGoalStyle)

    val midIdx = TaperingChartProjection.resolveMidLabelPointIndex(plan.points.size)
    val midPoint = midIdx?.let { plan.points[it] }
    val midMeasured = midPoint?.let {
        textMeasurer.measure(
            TaperingChartProjection.formatAxisDate(it.date, startYear, locale),
            xAxisStyle,
        )
    }

    val layout = TaperingChartProjection.computeXAxisLayout(
        geometry = geometry,
        markerPadPx = markerPad,
        leftLabelWidth = leftMeasured.size.width.toFloat(),
        rightLabelWidth = rightMeasured.size.width.toFloat(),
        minRightGapPx = Spacing.xs.toPx(),
        midPointDayOffset = midPoint?.dayOffset,
        totalDaysToZero = plan.totalDaysToZero,
        midLabelWidth = midMeasured?.size?.width?.toFloat(),
        minMidGapPx = Spacing.sm.toPx(),
    )

    drawText(
        textLayoutResult = leftMeasured,
        topLeft = Offset(layout.leftLabelLeft, xLabelTop),
    )
    if (layout.showRightLabel) {
        drawText(
            textLayoutResult = rightMeasured,
            topLeft = Offset(layout.rightLabelLeft, xLabelTop),
        )
    }
    if (layout.showMidLabel && midMeasured != null) {
        drawText(
            textLayoutResult = midMeasured,
            topLeft = Offset(layout.midLabelLeft, xLabelTop),
        )
    }
}
