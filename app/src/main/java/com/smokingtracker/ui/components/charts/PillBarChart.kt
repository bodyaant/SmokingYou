package com.smokingtracker.ui.components.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
fun PillBarChart(
    dataPoints: List<Int>,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    dailyLimit: Int,
    showLimit: Boolean,
    xAxisLabels: List<String>,
    modifier: Modifier = Modifier,
    period: ChartPeriod = ChartPeriod.WEEK,
    todayIndex: Int? = null,
    cleanDayIndices: Set<Int> = emptySet(),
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
    val surfaceContainerHighest = palette.surfaceContainerHighest
    val limitBackdropColor = MaterialTheme.colorScheme.surfaceContainer

    val isLimitApplicable = showLimit && dailyLimit > 0
    val yScale = remember(dataPoints, dailyLimit, isLimitApplicable) {
        computeYAxisScale(
            dataPoints = dataPoints,
            dailyLimit = dailyLimit,
            showLimit = isLimitApplicable,
        )
    }

    // custom: staggered chart bar spring
    val masterProgress = remember(dataPoints) { Animatable(0f) }
    LaunchedEffect(dataPoints) {
        masterProgress.snapTo(0f)
        masterProgress.animateTo(
            targetValue = 1f,
            // custom: staggered chart bar spring
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = 420f,
            ),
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

    val geometryHolder = remember { ChartGeometryHolder() }
    val currentTodayIndex = rememberUpdatedState(todayIndex)
    val currentSelectedIndex = rememberUpdatedState(selectedIndex)
    val currentOnSelectIndex = rememberUpdatedState(onSelectIndex)
    val currentVibrationEnabled = rememberUpdatedState(vibrationEnabled)

    val cleanDayLabel = stringResource(R.string.chart_clean_day)
    val chartDescription = if (selectedIndex != null && selectedIndex in dataPoints.indices) {
        val count = dataPoints[selectedIndex]
        val label = xAxisLabels.getOrElse(selectedIndex) { "${selectedIndex + 1}" }
        val isOverLimit = isLimitApplicable && count > dailyLimit
        val suffix = when {
            isOverLimit -> ", " + stringResource(R.string.graph_over_limit_badge, count - dailyLimit)
            selectedIndex in cleanDayIndices -> ", $cleanDayLabel"
            else -> ""
        }
        pluralStringResource(R.plurals.chart_point_description, count, label, count) + suffix
    } else {
        stringResource(R.string.chart_view_bars)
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
            gridColor = outlineVariant.copy(alpha = 0.22f),
        )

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

        val n = dataPoints.size
        if (n > 0) {
            val slotWidth = geometry.plotWidth / n.toFloat()
            val barWidth = when {
                n <= 7 -> (slotWidth * 0.48f).coerceAtMost(24.dp.toPx())
                n <= 12 -> (slotWidth * 0.56f).coerceAtMost(16.dp.toPx())
                n <= 24 -> (slotWidth * 0.66f).coerceIn(4.dp.toPx(), 10.dp.toPx())
                else -> (slotWidth * 0.68f).coerceIn(3.5.dp.toPx(), 8.dp.toPx())
            }
            val barRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            val gapPx = (if (n > 12) 3.5.dp else 5.dp).toPx()
            val minPillHeightPx = 4.dp.toPx()
            val limitHeightPx = geometry.plotHeight * animatedLimitRatio
            val validSelectedIndex = selectedIndex?.takeIf { it in dataPoints.indices }
            val hasSelection = validSelectedIndex != null
            val progressVal = masterProgress.value

            if (validSelectedIndex != null) {
                val selX = geometry.plotLeft + (validSelectedIndex + 0.5f) * slotWidth
                drawLine(
                    color = primaryColor.copy(alpha = 0.35f),
                    start = Offset(selX, geometry.plotTop),
                    end = Offset(selX, geometry.plotBottom),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = SelectionDashPathEffect,
                )
            }

            dataPoints.forEachIndexed { index, count ->
                val isSelected = selectedIndex == index
                val isToday = todayIndex == index
                val isFuture = todayIndex != null && index > todayIndex
                val isOverLimit = !isFuture && isLimitApplicable && count > dailyLimit
                val isCleanDay = index in cleanDayIndices

                val staggerOffset = if (n > 1) (index.toFloat() / (n - 1).toFloat()) * 0.25f else 0f
                val localAnim = ((progressVal - staggerOffset) / (1f - staggerOffset))
                    .coerceAtLeast(0.04f)

                val fullHeight = if (count > 0) {
                    geometry.plotHeight * (count.toFloat() / yScale.maxGridValue.toFloat()).coerceIn(0.06f, 1f)
                } else {
                    minPillHeightPx
                }
                val animatedHeight = (fullHeight * localAnim).coerceAtLeast(minPillHeightPx)

                val xLeft = geometry.plotLeft + (index + 0.5f) * slotWidth - barWidth / 2f
                val dimFactor = if (hasSelection && !isSelected) 0.52f else 1f

                val baseColor = when {
                    isFuture -> surfaceContainerHighest.copy(alpha = 0.28f)
                    isCleanDay -> cleanDayColor.copy(alpha = if (isSelected) 1f else 0.72f * dimFactor)
                    isSelected && isOverLimit -> errorColor.copy(alpha = 0.65f)
                    isSelected -> primaryColor
                    isOverLimit -> errorColor.copy(alpha = 0.45f * dimFactor)
                    isToday -> primaryColor.copy(alpha = 0.9f * dimFactor)
                    count > 0 -> primaryColor.copy(alpha = 0.68f * dimFactor)
                    else -> surfaceContainerHighest.copy(alpha = 0.65f * dimFactor)
                }
                val excessColor = if (isSelected) errorColor else errorColor.copy(alpha = 0.92f * dimFactor)

                if (isOverLimit && animatedHeight > limitHeightPx + gapPx / 2f) {
                    val baseHeight = (limitHeightPx - gapPx / 2f).coerceAtLeast(minPillHeightPx)
                    val excessHeight = (animatedHeight - limitHeightPx - gapPx / 2f).coerceAtLeast(minPillHeightPx)
                    val baseTop = geometry.plotBottom - baseHeight
                    val excessTop = baseTop - gapPx - excessHeight

                    drawRoundRect(
                        color = baseColor,
                        topLeft = Offset(xLeft, baseTop),
                        size = Size(barWidth, baseHeight),
                        cornerRadius = barRadius,
                    )
                    drawRoundRect(
                        color = excessColor,
                        topLeft = Offset(xLeft, excessTop),
                        size = Size(barWidth, excessHeight),
                        cornerRadius = barRadius,
                    )
                } else {
                    val top = geometry.plotBottom - animatedHeight
                    drawRoundRect(
                        color = baseColor,
                        topLeft = Offset(xLeft, top),
                        size = Size(barWidth, animatedHeight),
                        cornerRadius = barRadius,
                    )
                }
            }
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
