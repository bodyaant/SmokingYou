package com.smokingtracker.ui.components.charts

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.smokingtracker.ui.graph.models.ChartYScale
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

internal data class ChartCanvasGeometry(
    val plotLeft: Float,
    val plotRight: Float,
    val plotTop: Float,
    val plotBottom: Float,
    val yAxisTextEnd: Float,
) {
    val plotWidth: Float get() = (plotRight - plotLeft).coerceAtLeast(1f)
    val plotHeight: Float get() = (plotBottom - plotTop).coerceAtLeast(1f)
}

@Stable
internal class ChartGeometryHolder {
    var plotLeft: Float = 0f
    var plotWidth: Float = 1f
}

internal fun computeChartGeometry(
    canvasWidth: Float,
    canvasHeight: Float,
    maxGridValue: Int,
    textMeasurer: TextMeasurer,
    axisLabelStyle: TextStyle,
    density: Density,
): ChartCanvasGeometry = with(density) {
    val maxWidthSample = textMeasurer.measure("$maxGridValue", axisLabelStyle).size.width.toFloat()
    val minWidthSample = textMeasurer.measure("00", axisLabelStyle).size.width.toFloat()
    val yLabelWidth = maxOf(maxWidthSample, minWidthSample)
    val labelGap = Spacing.sm.toPx()

    val yAxisTextEnd = yLabelWidth
    val plotLeft = (yAxisTextEnd + labelGap).coerceAtMost((canvasWidth - 24.dp.toPx()).coerceAtLeast(0f))
    val plotRight = canvasWidth.coerceAtLeast(plotLeft + 1f)

    val sampleLabelHeight = textMeasurer.measure("00", axisLabelStyle).size.height.toFloat()
    val topPadding = Spacing.sm.toPx()
    val bottomAxisHeight = Spacing.sm.toPx() + sampleLabelHeight + Spacing.xxs.toPx() + 3.dp.toPx() + Spacing.xs.toPx()
    val plotTop = topPadding
    val plotBottom = (canvasHeight - bottomAxisHeight).coerceAtLeast(plotTop + 1f)

    ChartCanvasGeometry(
        plotLeft = plotLeft,
        plotRight = plotRight,
        plotTop = plotTop,
        plotBottom = plotBottom,
        yAxisTextEnd = yAxisTextEnd,
    )
}

internal fun DrawScope.drawChartGridAndYAxis(
    geometry: ChartCanvasGeometry,
    yScale: ChartYScale,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
    gridColor: Color,
) {
    val levels = yScale.gridLevels
    for (i in 0..levels) {
        val fraction = i.toFloat() / levels.toFloat()
        val y = geometry.plotBottom - geometry.plotHeight * fraction
        drawLine(
            color = gridColor,
            start = Offset(geometry.plotLeft, y),
            end = Offset(geometry.plotRight, y),
            strokeWidth = 0.8.dp.toPx(),
        )
        val labelVal = (yScale.maxGridValue * i) / levels
        val measured = textMeasurer.measure("$labelVal", labelStyle)
        val textX = (geometry.yAxisTextEnd - measured.size.width).coerceAtLeast(0f)
        val textY = (y - measured.size.height / 2f).coerceIn(0f, size.height - measured.size.height)
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(textX, textY),
        )
    }
}

internal fun DrawScope.drawLimitLineWithLabel(
    geometry: ChartCanvasGeometry,
    limitRatio: Float,
    limitColor: Color,
    labelText: String?,
    labelStyle: TextStyle,
    labelBackdropColor: Color,
    textMeasurer: TextMeasurer,
) {
    val limitY = (geometry.plotBottom - geometry.plotHeight * limitRatio.coerceIn(0f, 1f))
        .coerceIn(geometry.plotTop, geometry.plotBottom)

    drawLine(
        color = limitColor.copy(alpha = 0.68f),
        start = Offset(geometry.plotLeft, limitY),
        end = Offset(geometry.plotRight, limitY),
        strokeWidth = 1.6.dp.toPx(),
        pathEffect = LimitDashPathEffect,
    )

    if (!labelText.isNullOrEmpty()) {
        val measured = textMeasurer.measure(labelText, labelStyle.copy(color = limitColor))
        val hPad = Spacing.sm.toPx()
        val vPad = Spacing.xxs.toPx()
        val pillW = measured.size.width + hPad * 2f
        val pillH = measured.size.height + vPad * 2f
        val gapFromLine = Spacing.xs.toPx()

        val pillLeft = (geometry.plotRight - pillW - Spacing.xs.toPx()).coerceAtLeast(geometry.plotLeft)
        val aboveTop = limitY - pillH - gapFromLine
        val pillTop = if (aboveTop >= geometry.plotTop) {
            aboveTop
        } else {
            (limitY + gapFromLine).coerceAtMost(geometry.plotBottom - pillH)
        }

        // custom: compact limit pill corner radius inside canvas
        val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        drawRoundRect(
            color = labelBackdropColor.copy(alpha = 0.92f),
            topLeft = Offset(pillLeft, pillTop),
            size = Size(pillW, pillH),
            cornerRadius = radius,
        )
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(pillLeft + hPad, pillTop + vPad),
        )
    }
}

internal fun DrawScope.drawSparseXAxisLabels(
    geometry: ChartCanvasGeometry,
    labels: List<String>,
    visibleIndices: Set<Int>,
    selectedIndex: Int?,
    todayIndex: Int?,
    textMeasurer: TextMeasurer,
    baseStyle: TextStyle,
    boldStyle: TextStyle,
    defaultColor: Color,
    activeColor: Color,
    todayColor: Color,
    futureColor: Color,
) {
    val n = labels.size
    if (n == 0) return

    val slotWidth = geometry.plotWidth / n.toFloat()
    val labelTop = geometry.plotBottom + Spacing.sm.toPx()
    val minGap = Spacing.sm.toPx()

    data class MeasuredTick(
        val index: Int,
        val left: Float,
        val right: Float,
        val textLayout: androidx.compose.ui.text.TextLayoutResult,
    )

    fun measureTick(index: Int): MeasuredTick {
        val isSelected = selectedIndex == index
        val isToday = todayIndex == index
        val isFuture = todayIndex != null && index > todayIndex
        val color = when {
            isFuture -> futureColor
            isSelected -> activeColor
            isToday -> todayColor
            else -> defaultColor
        }
        val style = (if (isSelected || isToday) boldStyle else baseStyle).copy(color = color)
        val layout = textMeasurer.measure(labels[index], style)
        val w = layout.size.width.toFloat()
        val xCenter = geometry.plotLeft + (index + 0.5f) * slotWidth
        val clampedLeft = (xCenter - w / 2f).coerceIn(
            geometry.plotLeft,
            (geometry.plotRight - w).coerceAtLeast(geometry.plotLeft),
        )
        return MeasuredTick(
            index = index,
            left = clampedLeft,
            right = clampedLeft + w,
            textLayout = layout,
        )
    }

    val selectedTick = selectedIndex?.takeIf { it in labels.indices }?.let { measureTick(it) }
    val baseTicks = visibleIndices
        .filter { it in labels.indices && it != selectedIndex }
        .sorted()
        .map { measureTick(it) }

    val placedTicks = mutableListOf<MeasuredTick>()
    for (tick in baseTicks) {
        val collidesWithSelected = selectedTick != null &&
            !(tick.right + minGap <= selectedTick.left || tick.left >= selectedTick.right + minGap)
        if (collidesWithSelected) continue

        val lastPlaced = placedTicks.lastOrNull()
        if (lastPlaced == null || tick.left >= lastPlaced.right + minGap) {
            placedTicks += tick
        }
    }
    if (selectedTick != null) {
        placedTicks += selectedTick
    }

    var maxTextHeight = 0f
    for (tick in placedTicks) {
        drawText(
            textLayoutResult = tick.textLayout,
            topLeft = Offset(tick.left, labelTop),
        )
        if (tick.textLayout.size.height > maxTextHeight) {
            maxTextHeight = tick.textLayout.size.height.toFloat()
        }
    }

    if (todayIndex != null && todayIndex in 0 until n) {
        val indicatorWidth = 12.dp.toPx().coerceAtMost(slotWidth.coerceAtLeast(4.dp.toPx()))
        val indicatorHeight = 3.dp.toPx()
        val xCenter = geometry.plotLeft + (todayIndex + 0.5f) * slotWidth
        val indicatorLeft = (xCenter - indicatorWidth / 2f).coerceIn(
            geometry.plotLeft,
            (geometry.plotRight - indicatorWidth).coerceAtLeast(geometry.plotLeft),
        )
        val indicatorTop = labelTop + maxTextHeight + Spacing.xxs.toPx()
        // custom: chart indicator corner radius
        val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        drawRoundRect(
            color = todayColor,
            topLeft = Offset(indicatorLeft, indicatorTop),
            size = Size(indicatorWidth, indicatorHeight),
            cornerRadius = radius,
        )
    }
}

internal fun Modifier.chartScrubPointerInput(
    dataCount: Int,
    geometryHolder: ChartGeometryHolder,
    currentTodayIndex: State<Int?>,
    currentSelectedIndex: State<Int?>,
    currentOnSelectIndex: State<(Int?) -> Unit>,
    currentVibrationEnabled: State<Boolean>,
    haptic: HapticFeedback,
): Modifier = pointerInput(dataCount) {
    if (dataCount <= 0) return@pointerInput

    fun resolveIndex(x: Float): Int {
        val width = geometryHolder.plotWidth.coerceAtLeast(1f)
        val localX = x - geometryHolder.plotLeft
        return ((localX / width) * dataCount).toInt().coerceIn(0, dataCount - 1)
    }

    coroutineScope {
        launch {
            detectTapGestures(
                onTap = { offset ->
                    val idx = resolveIndex(offset.x)
                    val tIdx = currentTodayIndex.value
                    if (tIdx == null || idx <= tIdx) {
                        val newSel = if (currentSelectedIndex.value == idx) null else idx
                        currentOnSelectIndex.value(newSel)
                        if (newSel != null) {
                            HapticFeedbackHelper.performTick(currentVibrationEnabled.value, haptic)
                        }
                    }
                },
            )
        }
        launch {
            detectHorizontalDragGestures(
                onDragStart = { offset ->
                    val idx = resolveIndex(offset.x)
                    val tIdx = currentTodayIndex.value
                    if (tIdx == null || idx <= tIdx) {
                        currentOnSelectIndex.value(idx)
                        HapticFeedbackHelper.performLightTick(currentVibrationEnabled.value, haptic)
                    }
                },
                onHorizontalDrag = { change, _ ->
                    change.consume()
                    val idx = resolveIndex(change.position.x)
                    val tIdx = currentTodayIndex.value
                    if ((tIdx == null || idx <= tIdx) && idx != currentSelectedIndex.value) {
                        currentOnSelectIndex.value(idx)
                        HapticFeedbackHelper.performLightTick(currentVibrationEnabled.value, haptic)
                    }
                },
            )
        }
    }
}
