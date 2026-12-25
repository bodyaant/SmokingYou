package com.smokingtracker.ui

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.domain.statistics.TaperingPlan
import com.smokingtracker.ui.components.charts.ChartGeometryHolder
import com.smokingtracker.ui.components.charts.LimitDashPathEffect
import com.smokingtracker.ui.components.charts.SelectionDashPathEffect
import com.smokingtracker.ui.components.charts.rememberChartColorPalette
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.CurrencyFormatter
import com.smokingtracker.util.LocalizedDateTimeFormatter
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TaperingChartPreview(
    plan: TaperingPlan,
    modifier: Modifier = Modifier,
    packPrice: Float = 0f,
    packSize: Int = 20,
    currencySymbol: String = "",
    vibrationEnabled: Boolean = LocalVibrationEnabled.current,
) {
    val haptic = LocalHapticFeedback.current
    val locale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme
    val palette = rememberChartColorPalette()
    val cardContainerColor = MaterialTheme.colorScheme.surfaceContainer
    val textMeasurer = rememberTextMeasurer()

    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(plan.initialLimit, plan.intervalDays) {
        selectedIndex = null
    }

    val drawProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        drawProgress.animateTo(
            targetValue = 1f,
            // custom: chart line draw-in
            animationSpec = tween(650, easing = FastOutSlowInEasing),
        )
    }

    val startYear = plan.points.firstOrNull()?.date?.year ?: plan.targetDate.year

    fun formatHeaderDate(date: LocalDate): String =
        if (date.year != startYear) {
            LocalizedDateTimeFormatter.formatShortDayMonthYear(date, locale, shortYear = false)
        } else {
            LocalizedDateTimeFormatter.formatShortDayMonth(date, locale)
        }

    fun formatAxisDate(date: LocalDate): String =
        if (date.year != startYear) {
            LocalizedDateTimeFormatter.formatShortDayMonthYear(date, locale, shortYear = true)
        } else {
            LocalizedDateTimeFormatter.formatShortDayMonth(date, locale)
        }

    val todayLabel = stringResource(R.string.settings_quit_date_today)
    val cigsPerDayUnit = stringResource(R.string.daily_limit_cigs_per_day)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ListItemDefaults.segmentedShapes(index = 0, count = 2).shape,
            color = cardContainerColor,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ContainerIcon(
                    icon = Icons.Default.EmojiEvents,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    backdropColor = MaterialTheme.colorScheme.primaryContainer,
                    size = 40.dp,
                )

                AnimatedContent(
                    targetState = selectedIndex?.takeIf { it in plan.points.indices },
                    transitionSpec = {
                        fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                    },
                    label = "taperingHeader",
                    modifier = Modifier.weight(1f),
                ) { activeIdx ->
                    if (activeIdx == null) {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                            Text(
                                text = stringResource(R.string.tapering_plan_forecast_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = pluralStringResource(
                                    R.plurals.tapering_plan_forecast_desc,
                                    plan.totalDaysToZero,
                                    plan.totalDaysToZero,
                                    plan.formattedTargetDate,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.primary,
                            )
                        }
                    } else {
                        val pt = plan.points[activeIdx]
                        val stepTitle = when (activeIdx) {
                            0 -> stringResource(R.string.tapering_chart_start_label, todayLabel)
                            plan.points.lastIndex -> stringResource(
                                R.string.tapering_chart_goal_label,
                                formatHeaderDate(pt.date),
                            )
                            else -> stringResource(
                                R.string.tapering_chart_step_label,
                                activeIdx,
                                formatHeaderDate(pt.date),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                            Text(
                                text = stepTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${pt.limit} $cigsPerDayUnit",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pt.limit == 0) palette.cleanDay else palette.primary,
                            )
                        }
                    }
                }
            }

            if (plan.points.size >= 2 && plan.initialLimit > 0) {
                val points = plan.points
                val maxLimit = plan.initialLimit.toFloat().coerceAtLeast(1f)
                val totalDays = plan.totalDaysToZero.toFloat().coerceAtLeast(1f)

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
                val currentVibrationEnabled = rememberUpdatedState(vibrationEnabled)
                val currentLastIndex = rememberUpdatedState(points.lastIndex)

                val activePoint = selectedIndex?.let { points.getOrNull(it) }
                val chartDescription = if (activePoint != null && selectedIndex != null) {
                    val label = when (selectedIndex) {
                        0 -> stringResource(R.string.tapering_chart_start_label, todayLabel)
                        points.lastIndex -> stringResource(
                            R.string.tapering_chart_goal_label,
                            formatHeaderDate(activePoint.date),
                        )
                        else -> stringResource(
                            R.string.tapering_chart_step_label,
                            selectedIndex!!,
                            formatHeaderDate(activePoint.date),
                        )
                    }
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .semantics { contentDescription = chartDescription }
                        .pointerInput(points.size) {
                            fun resolveIndex(x: Float): Int {
                                val width = geometryHolder.plotWidth.coerceAtLeast(1f)
                                val localX = x - geometryHolder.plotLeft
                                val last = currentLastIndex.value.coerceAtLeast(1)
                                return ((localX / width) * last).roundToInt().coerceIn(0, last)
                            }

                            coroutineScope {
                                launch {
                                    detectTapGestures(
                                        onTap = { offset ->
                                            val idx = resolveIndex(offset.x)
                                            val next = if (currentSelectedIndex.value == idx) null else idx
                                            selectedIndex = next
                                            if (next != null) {
                                                HapticFeedbackHelper.performTick(
                                                    currentVibrationEnabled.value,
                                                    haptic,
                                                )
                                            }
                                        },
                                    )
                                }
                                launch {
                                    detectHorizontalDragGestures(
                                        onDragStart = { offset ->
                                            val idx = resolveIndex(offset.x)
                                            selectedIndex = idx
                                            HapticFeedbackHelper.performLightTick(
                                                currentVibrationEnabled.value,
                                                haptic,
                                            )
                                        },
                                        onHorizontalDrag = { change, _ ->
                                            change.consume()
                                            val idx = resolveIndex(change.position.x)
                                            if (idx != currentSelectedIndex.value) {
                                                selectedIndex = idx
                                                HapticFeedbackHelper.performLightTick(
                                                    currentVibrationEnabled.value,
                                                    haptic,
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        },
                ) {
                    val maxWidthSample = textMeasurer.measure("${plan.initialLimit}", yAxisStyle).size.width.toFloat()
                    val minWidthSample = textMeasurer.measure("00", yAxisStyle).size.width.toFloat()
                    val yLabelWidth = maxOf(maxWidthSample, minWidthSample)
                    val sampleXHeight = textMeasurer.measure("00", xAxisStyle).size.height.toFloat()

                    val markerPad = 7.dp.toPx()
                    val plotLeft = (yLabelWidth + Spacing.sm.toPx() + markerPad)
                        .coerceAtMost((size.width - 24.dp.toPx()).coerceAtLeast(0f))
                    val plotRight = (size.width - markerPad).coerceAtLeast(plotLeft + 1f)
                    val plotWidth = (plotRight - plotLeft).coerceAtLeast(1f)
                    val plotTop = Spacing.xs.toPx() + markerPad
                    val bottomAxisHeight = Spacing.sm.toPx() + sampleXHeight + Spacing.xxs.toPx()
                    val plotBottom = (size.height - bottomAxisHeight).coerceAtLeast(plotTop + 1f)
                    val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)

                    geometryHolder.plotLeft = plotLeft
                    geometryHolder.plotWidth = plotWidth

                    val yTicks = if (plan.initialLimit <= 2) {
                        listOf(0, plan.initialLimit)
                    } else {
                        listOf(0, plan.initialLimit / 2, plan.initialLimit).distinct()
                    }

                    yTicks.forEach { tick ->
                        val ratio = (tick.toFloat() / maxLimit).coerceIn(0f, 1f)
                        val y = plotBottom - plotHeight * ratio
                        if (tick == 0) {
                            drawLine(
                                color = palette.cleanDay.copy(alpha = 0.55f),
                                start = Offset(plotLeft - markerPad, y),
                                end = Offset(plotRight + markerPad, y),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = LimitDashPathEffect,
                            )
                        } else {
                            drawLine(
                                color = palette.outlineVariant.copy(alpha = 0.22f),
                                start = Offset(plotLeft - markerPad, y),
                                end = Offset(plotRight + markerPad, y),
                                strokeWidth = 0.8.dp.toPx(),
                            )
                        }

                        val measured = textMeasurer.measure("$tick", yAxisStyle)
                        val textX = (yLabelWidth - measured.size.width).coerceAtLeast(0f)
                        val textY = (y - measured.size.height / 2f).coerceIn(0f, plotBottom - measured.size.height)
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(textX, textY),
                        )
                    }

                    val ptOffsets = points.map { pt ->
                        val x = plotLeft + (pt.dayOffset.toFloat() / totalDays).coerceIn(0f, 1f) * plotWidth
                        val y = plotTop + (1f - (pt.limit.toFloat() / maxLimit)).coerceIn(0f, 1f) * plotHeight
                        Offset(x, y)
                    }

                    stepPath.rewind()
                    fillPath.rewind()

                    val firstPt = ptOffsets.first()
                    stepPath.moveTo(firstPt.x, firstPt.y)
                    fillPath.moveTo(firstPt.x, plotBottom)
                    fillPath.lineTo(firstPt.x, firstPt.y)

                    for (i in 1 until ptOffsets.size) {
                        val prev = ptOffsets[i - 1]
                        val curr = ptOffsets[i]
                        stepPath.lineTo(curr.x, prev.y)
                        fillPath.lineTo(curr.x, prev.y)
                        stepPath.lineTo(curr.x, curr.y)
                        fillPath.lineTo(curr.x, curr.y)
                    }

                    val lastPt = ptOffsets.last()
                    fillPath.lineTo(lastPt.x, plotBottom)
                    fillPath.close()

                    val progress = drawProgress.value.coerceIn(0f, 1f)
                    val gradientBrush = Brush.verticalGradient(
                        colors = listOf(
                            palette.primary.copy(alpha = 0.28f),
                            palette.primary.copy(alpha = 0.02f),
                        ),
                        startY = plotTop,
                        endY = plotBottom,
                    )

                    clipRect(
                        left = plotLeft - markerPad,
                        top = 0f,
                        right = plotLeft + plotWidth * progress + markerPad,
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

                    // Start marker
                    drawCircle(
                        color = palette.primary.copy(alpha = 0.16f),
                        radius = 7.dp.toPx(),
                        center = firstPt,
                    )
                    drawCircle(
                        color = cardContainerColor,
                        radius = 4.5.dp.toPx(),
                        center = firstPt,
                    )
                    drawCircle(
                        color = palette.primary,
                        radius = 3.dp.toPx(),
                        center = firstPt,
                    )

                    // Finish marker
                    if (progress >= 0.98f) {
                        drawCircle(
                            color = palette.cleanDay.copy(alpha = 0.22f),
                            radius = 9.dp.toPx(),
                            center = lastPt,
                        )
                        drawCircle(
                            color = cardContainerColor,
                            radius = 5.5.dp.toPx(),
                            center = lastPt,
                        )
                        drawCircle(
                            color = palette.cleanDay,
                            radius = 3.5.dp.toPx(),
                            center = lastPt,
                        )
                    }

                    // Selected point marker & guide
                    val selIdx = selectedIndex
                    if (selIdx != null && selIdx in ptOffsets.indices) {
                        val selOffset = ptOffsets[selIdx]
                        val dotColor = if (points[selIdx].limit == 0) palette.cleanDay else palette.primary
                        drawLine(
                            color = dotColor.copy(alpha = 0.45f),
                            start = Offset(selOffset.x, plotTop),
                            end = Offset(selOffset.x, plotBottom),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = SelectionDashPathEffect,
                        )
                        drawCircle(
                            color = dotColor.copy(alpha = 0.22f),
                            radius = 10.dp.toPx(),
                            center = selOffset,
                        )
                        drawCircle(
                            color = cardContainerColor,
                            radius = 6.dp.toPx(),
                            center = selOffset,
                        )
                        drawCircle(
                            color = dotColor,
                            radius = 4.dp.toPx(),
                            center = selOffset,
                        )
                    }

                    // X-axis labels
                    val xLabelTop = plotBottom + Spacing.sm.toPx()
                    val leftMeasured = textMeasurer.measure(todayLabel, xAxisStyle)
                    val rightLabel = formatAxisDate(plan.targetDate)
                    val rightMeasured = textMeasurer.measure(rightLabel, xAxisGoalStyle)

                    val leftLabelLeft = (plotLeft - markerPad).coerceAtLeast(0f)
                    val rightLabelLeft = (plotRight + markerPad - rightMeasured.size.width).coerceAtLeast(plotLeft)

                    drawText(
                        textLayoutResult = leftMeasured,
                        topLeft = Offset(leftLabelLeft, xLabelTop),
                    )
                    if (rightLabelLeft >= leftLabelLeft + leftMeasured.size.width + Spacing.xs.toPx()) {
                        drawText(
                            textLayoutResult = rightMeasured,
                            topLeft = Offset(rightLabelLeft, xLabelTop),
                        )
                    }

                    if (points.size >= 4) {
                        val midIdx = points.size / 2
                        val midPoint = points[midIdx]
                        val midMeasured = textMeasurer.measure(formatAxisDate(midPoint.date), xAxisStyle)
                        val midCenterX = plotLeft + (midPoint.dayOffset.toFloat() / totalDays).coerceIn(0f, 1f) * plotWidth
                        val midLeft = midCenterX - midMeasured.size.width / 2f
                        val minGap = Spacing.sm.toPx()
                        val fitsLeft = midLeft >= leftLabelLeft + leftMeasured.size.width + minGap
                        val fitsRight = midLeft + midMeasured.size.width + minGap <= rightLabelLeft
                        if (fitsLeft && fitsRight) {
                            drawText(
                                textLayoutResult = midMeasured,
                                topLeft = Offset(midLeft, xLabelTop),
                            )
                        }
                    }
                }
            }
        }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ListItemDefaults.segmentedShapes(index = 1, count = 2).shape,
            color = cardContainerColor,
        ) {
            val estimatedSavings = remember(plan.cigarettesAvoided, packPrice, packSize) {
                TaperingCalculator.calculateEstimatedMoneySaved(
                    cigarettesAvoided = plan.cigarettesAvoided,
                    packPrice = packPrice,
                    packSize = packSize,
                )
            }
            val showMoneySavings = estimatedSavings > 0.0 && currencySymbol.isNotEmpty()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Text(
                        text = stringResource(R.string.tapering_chart_duration_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.tapering_chart_duration_value, plan.totalDaysToZero),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    if (showMoneySavings) {
                        Text(
                            text = stringResource(R.string.tapering_chart_savings_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                        )
                        Text(
                            text = "~${CurrencyFormatter.formatMoney(estimatedSavings, currencySymbol, locale, decimals = 0, grouping = true)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primary,
                            textAlign = TextAlign.End,
                        )
                        Text(
                            text = "−${
                                stringResource(
                                    R.string.history_cigs_count_format,
                                    String.format(locale, "%,d", plan.cigarettesAvoided),
                                )
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.tapering_chart_cigs_avoided_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                        )
                        Text(
                            text = stringResource(
                                R.string.history_cigs_count_format,
                                String.format(locale, "%,d", plan.cigarettesAvoided),
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun TaperingChartWithSavingsPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            val plan = TaperingCalculator.calculatePlan(
                initialLimit = 15,
                intervalDays = 7,
                locale = Locale.US,
                fromDate = LocalDate.of(2026, 5, 1),
            )
            TaperingChartPreview(
                plan = plan,
                packPrice = 200f,
                packSize = 20,
                currencySymbol = "₽",
                vibrationEnabled = false,
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun TaperingChartNoPackPricePreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            val plan = TaperingCalculator.calculatePlan(
                initialLimit = 20,
                intervalDays = 10,
                locale = Locale.US,
                fromDate = LocalDate.of(2026, 5, 1),
            )
            TaperingChartPreview(
                plan = plan,
                vibrationEnabled = false,
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}

@Preview(name = "Compact Large Font", widthDp = 320, fontScale = 1.3f, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TaperingChartCompactLargeFontPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            val plan = TaperingCalculator.calculatePlan(
                initialLimit = 12,
                intervalDays = 7,
                locale = Locale.US,
                fromDate = LocalDate.of(2026, 5, 1),
            )
            TaperingChartPreview(
                plan = plan,
                packPrice = 250f,
                packSize = 20,
                currencySymbol = "₽",
                vibrationEnabled = false,
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}
