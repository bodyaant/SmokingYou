package com.smokingtracker.ui.components.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smokingtracker.R
import com.smokingtracker.ui.graph.models.ChartPeriod
import com.smokingtracker.ui.graph.models.computeVisibleXLabelIndices
import com.smokingtracker.ui.graph.models.computeYAxisScale

@Composable
fun SmoothSplineLineChart(
    dataPoints: List<Int>,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    dailyLimit: Int,
    showLimit: Boolean,
    xAxisLabels: List<String>,
    modifier: Modifier = Modifier,
    period: ChartPeriod = ChartPeriod.WEEK,
    todayIndex: Int? = null,
    limitLabel: String? = null,
    vibrationEnabled: Boolean = true,
    chartHeight: Dp = 190.dp,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val palette = rememberChartColorPalette()
    val primaryColor = palette.primary
    val cleanDayColor = palette.cleanDay
    val errorColor = palette.error
    val outlineVariant = palette.outlineVariant
    val onSurfaceVariant = palette.onSurfaceVariant
    val limitBackdropColor = MaterialTheme.colorScheme.surfaceContainer

    val isLimitApplicable = showLimit && dailyLimit > 0
    val yScale = remember(dataPoints, dailyLimit, isLimitApplicable) {
        computeYAxisScale(
            dataPoints = dataPoints,
            dailyLimit = dailyLimit,
            showLimit = isLimitApplicable,
        )
    }

    // custom: chart line draw-in
    val lineAnimProgress = remember(dataPoints) { Animatable(0f) }
    LaunchedEffect(dataPoints) {
        lineAnimProgress.snapTo(0f)
        lineAnimProgress.animateTo(
            targetValue = 1f,
            // custom: chart line draw-in
            animationSpec = tween(750, easing = FastOutSlowInEasing),
        )
    }

    val animatedLimitRatio by animateFloatAsState(
        targetValue = if (isLimitApplicable) {
            (dailyLimit.toFloat() / yScale.maxGridValue).coerceIn(0f, 1f)
        } else {
            0f
        },
        animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "limitLineRatio",
    )

    val visibleLabelIndices = remember(dataPoints.size, period) {
        computeVisibleXLabelIndices(dataPoints.size, period)
    }

    val axisBaseStyle = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.Medium,
        letterSpacing = if (xAxisLabels.size > 7) (-0.3).sp else 0.sp,
    )
    val axisBoldStyle = axisBaseStyle.copy(fontWeight = FontWeight.ExtraBold)
    val yAxisStyle = MaterialTheme.typography.labelSmall.copy(
        color = onSurfaceVariant.copy(alpha = 0.55f),
    )
    val limitLabelStyle = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.SemiBold,
    )

    val splinePath = remember { Path() }
    val fillPath = remember { Path() }
    val geometryHolder = remember { ChartGeometryHolder() }

    val currentTodayIndex = rememberUpdatedState(todayIndex)
    val currentSelectedIndex = rememberUpdatedState(selectedIndex)
    val currentOnSelectIndex = rememberUpdatedState(onSelectIndex)
    val currentVibrationEnabled = rememberUpdatedState(vibrationEnabled)

    val chartDescription = if (selectedIndex != null && selectedIndex in dataPoints.indices) {
        val count = dataPoints[selectedIndex]
        val label = xAxisLabels.getOrElse(selectedIndex) { "${selectedIndex + 1}" }
        val overSuffix = if (isLimitApplicable && count > dailyLimit) {
            ", " + stringResource(R.string.graph_over_limit_badge, count - dailyLimit)
        } else {
            ""
        }
        pluralStringResource(R.plurals.chart_point_description, count, label, count) + overSuffix
    } else {
        stringResource(R.string.chart_view_line)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(chartHeight)
            .semantics { contentDescription = chartDescription }
            .chartScrubPointerInput(
                dataCount = dataPoints.size,
                geometryHolder = geometryHolder,
                currentTodayIndex = currentTodayIndex,
                currentSelectedIndex = currentSelectedIndex,
                currentOnSelectIndex = currentOnSelectIndex,
                currentVibrationEnabled = currentVibrationEnabled,
                haptic = haptic,
            ),
    ) {
        val geometry = computeChartGeometry(
            canvasWidth = size.width,
            canvasHeight = size.height,
            maxGridValue = yScale.maxGridValue,
            textMeasurer = textMeasurer,
            axisLabelStyle = yAxisStyle,
            density = density,
        )
        geometryHolder.plotLeft = geometry.plotLeft
        geometryHolder.plotWidth = geometry.plotWidth

        drawChartGridAndYAxis(
            geometry = geometry,
            yScale = yScale,
            textMeasurer = textMeasurer,
            labelStyle = yAxisStyle,
            gridColor = outlineVariant.copy(alpha = 0.2f),
        )

        val n = dataPoints.size
        val activeCount = if (todayIndex != null) {
            (todayIndex + 1).coerceIn(0, n)
        } else {
            n
        }

        if (n > 0 && activeCount > 0) {
            val slotWidth = geometry.plotWidth / n.toFloat()
            val progress = lineAnimProgress.value

            val points = (0 until activeCount).map { index ->
                val value = dataPoints[index]
                val x = geometry.plotLeft + (index + 0.5f) * slotWidth
                val ratio = (value.toFloat() / yScale.maxGridValue.toFloat()).coerceIn(0f, 1f)
                val targetY = geometry.plotBottom - geometry.plotHeight * ratio
                val animatedY = geometry.plotBottom - (geometry.plotBottom - targetY) * progress
                Offset(x, animatedY)
            }

            if (activeCount >= 2) {
                splinePath.rewind()
                fillPath.rewind()

                splinePath.moveTo(points[0].x, points[0].y)
                fillPath.moveTo(points[0].x, geometry.plotBottom)
                fillPath.lineTo(points[0].x, points[0].y)

                for (i in 0 until activeCount - 1) {
                    val p0 = if (i > 0) points[i - 1] else points[i]
                    val p1 = points[i]
                    val p2 = points[i + 1]
                    val p3 = if (i + 2 < activeCount) points[i + 2] else p2

                    val minSegY = minOf(p1.y, p2.y).coerceIn(geometry.plotTop, geometry.plotBottom)
                    val maxSegY = maxOf(p1.y, p2.y).coerceIn(geometry.plotTop, geometry.plotBottom)
                    val cp1x = p1.x + (p2.x - p0.x) / 6f
                    val cp1y = (p1.y + (p2.y - p0.y) / 6f).coerceIn(minSegY, maxSegY)
                    val cp2x = p2.x - (p3.x - p1.x) / 6f
                    val cp2y = (p2.y - (p3.y - p1.y) / 6f).coerceIn(minSegY, maxSegY)

                    splinePath.cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
                    fillPath.cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
                }

                fillPath.lineTo(points.last().x, geometry.plotBottom)
                fillPath.close()

                val strokeStyle = Stroke(
                    width = 2.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )

                val primaryFillBrush = Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.34f * progress),
                        primaryColor.copy(alpha = 0.02f),
                    ),
                    startY = geometry.plotTop,
                    endY = geometry.plotBottom,
                )

                if (isLimitApplicable) {
                    val limitY = (geometry.plotBottom - geometry.plotHeight * animatedLimitRatio)
                        .coerceIn(geometry.plotTop, geometry.plotBottom)

                    // Below or at limit
                    clipRect(
                        left = geometry.plotLeft,
                        top = limitY,
                        right = geometry.plotRight,
                        bottom = geometry.plotBottom,
                    ) {
                        drawPath(path = fillPath, brush = primaryFillBrush)
                        drawPath(path = splinePath, color = primaryColor, style = strokeStyle)
                    }

                    // Above limit
                    if (limitY > geometry.plotTop) {
                        val errorFillBrush = Brush.verticalGradient(
                            colors = listOf(
                                errorColor.copy(alpha = 0.28f * progress),
                                errorColor.copy(alpha = 0.05f),
                            ),
                            startY = geometry.plotTop,
                            endY = limitY,
                        )
                        clipRect(
                            left = geometry.plotLeft,
                            top = 0f,
                            right = geometry.plotRight,
                            bottom = limitY,
                        ) {
                            drawPath(path = fillPath, brush = errorFillBrush)
                            drawPath(path = splinePath, color = errorColor, style = strokeStyle)
                        }
                    }
                } else {
                    drawPath(path = fillPath, brush = primaryFillBrush)
                    drawPath(path = splinePath, color = primaryColor, style = strokeStyle)
                }
            }

            if (isLimitApplicable) {
                drawLimitLineWithLabel(
                    geometry = geometry,
                    limitRatio = animatedLimitRatio,
                    limitColor = errorColor,
                    labelText = limitLabel,
                    labelStyle = limitLabelStyle,
                    labelBackdropColor = limitBackdropColor,
                    textMeasurer = textMeasurer,
                )
            }

            points.forEachIndexed { index, pt ->
                val isSelected = selectedIndex == index
                val count = dataPoints[index]
                val dotColor = when {
                    isLimitApplicable && count > dailyLimit -> errorColor
                    isSelected && count == 0 && (period == ChartPeriod.WEEK || period == ChartPeriod.MONTH) -> cleanDayColor
                    else -> primaryColor
                }

                if (isSelected) {
                    drawLine(
                        color = dotColor.copy(alpha = 0.45f),
                        start = Offset(pt.x, geometry.plotTop),
                        end = Offset(pt.x, geometry.plotBottom),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = SelectionDashPathEffect,
                    )
                    drawCircle(
                        color = dotColor.copy(alpha = 0.24f),
                        radius = 8.dp.toPx(),
                        center = pt,
                    )
                    drawCircle(
                        color = limitBackdropColor,
                        radius = 5.5.dp.toPx(),
                        center = pt,
                    )
                    drawCircle(
                        color = dotColor,
                        radius = 4.dp.toPx(),
                        center = pt,
                    )
                } else if (activeCount <= 14) {
                    drawCircle(
                        color = dotColor,
                        radius = if (activeCount == 1) 4.5.dp.toPx() else 2.5.dp.toPx(),
                        center = pt,
                    )
                }
            }
        } else if (isLimitApplicable) {
            drawLimitLineWithLabel(
                geometry = geometry,
                limitRatio = animatedLimitRatio,
                limitColor = errorColor,
                labelText = limitLabel,
                labelStyle = limitLabelStyle,
                labelBackdropColor = limitBackdropColor,
                textMeasurer = textMeasurer,
            )
        }

        drawSparseXAxisLabels(
            geometry = geometry,
            labels = xAxisLabels,
            visibleIndices = visibleLabelIndices,
            selectedIndex = selectedIndex,
            todayIndex = todayIndex,
            textMeasurer = textMeasurer,
            baseStyle = axisBaseStyle,
            boldStyle = axisBoldStyle,
            defaultColor = onSurfaceVariant.copy(alpha = 0.7f),
            activeColor = primaryColor,
            todayColor = primaryColor.copy(alpha = 0.88f),
            futureColor = onSurfaceVariant.copy(alpha = 0.3f),
        )
    }
}
