package com.smokingtracker.ui.graph.sheets

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smokingtracker.StatisticsManager
import com.smokingtracker.ui.components.charts.ChartColorPalette
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter
import kotlinx.coroutines.delay

@Composable
internal fun PeakHoursHourlyChart(
    distribution: StatisticsManager.HourlyDistributionData,
    selection: PeakHoursSelection,
    chartPalette: ChartColorPalette,
    is24Hour: Boolean,
    onScrubHour: (Int) -> Unit,
    onTapHour: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnScrubHour = rememberUpdatedState(onScrubHour)
    val maxCount = remember(distribution.hourlyCounts) {
        PeakHoursLogic.maxHourlyCount(distribution)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .peakHoursScrubPointerInput(
                    hourCount = distribution.hourlyCounts.size,
                    currentOnScrubHour = currentOnScrubHour,
                ),
        ) {
            val isGeneralView = selection.selectedQuadrant == null && selection.selectedHour == null
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
                verticalAlignment = Alignment.Bottom,
            ) {
                distribution.hourlyCounts.forEachIndexed { hour, count ->
                    val isPeak = isGeneralView && hour == distribution.peakHour && count > 0
                    val isSelected = hour == selection.selectedHour
                    val inSelectedQuadrant = selection.selectedQuadrant == null ||
                        PeakHoursLogic.isHourInQuadrant(hour, selection.selectedQuadrant)

                    PeakHourlyBar(
                        hour = hour,
                        count = count,
                        maxCount = maxCount,
                        isPeak = isPeak,
                        isSelected = isSelected,
                        inSelectedQuadrant = inSelectedQuadrant,
                        hasSelectedQuadrant = selection.selectedQuadrant != null,
                        chartPalette = chartPalette,
                        is24Hour = is24Hour,
                        onClick = { onTapHour(hour) },
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("00:00", "06:00", "12:00", "18:00", "23:00").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun Modifier.peakHoursScrubPointerInput(
    hourCount: Int,
    currentOnScrubHour: State<(Int) -> Unit>,
): Modifier = pointerInput(hourCount) {
    detectHorizontalDragGestures(
        onDragStart = { offset ->
            val hourIndex = PeakHoursLogic.resolveHourIndexForX(offset.x, size.width.toFloat(), hourCount)
                ?: return@detectHorizontalDragGestures
            currentOnScrubHour.value(hourIndex)
        },
        onHorizontalDrag = { change, _ ->
            change.consume()
            val hourIndex = PeakHoursLogic.resolveHourIndexForX(change.position.x, size.width.toFloat(), hourCount)
                ?: return@detectHorizontalDragGestures
            currentOnScrubHour.value(hourIndex)
        },
    )
}

@Composable
private fun RowScope.PeakHourlyBar(
    hour: Int,
    count: Int,
    maxCount: Int,
    isPeak: Boolean,
    isSelected: Boolean,
    inSelectedQuadrant: Boolean,
    hasSelectedQuadrant: Boolean,
    chartPalette: ChartColorPalette,
    is24Hour: Boolean,
    onClick: () -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    val animFraction = remember { Animatable(PEAK_HOURS_MIN_BAR_FRACTION) }

    LaunchedEffect(count, maxCount) {
        delay(hour * 6L)
        val target = PeakHoursLogic.computeBarTargetFraction(count, maxCount)
        animFraction.animateTo(
            targetValue = target,
            // custom: chart bar growth, staggered
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = 650f,
            ),
        )
    }

    val barColor = resolvePeakHourBarColor(
        hour = hour,
        count = count,
        isSelected = isSelected,
        isPeak = isPeak,
        inSelectedQuadrant = inSelectedQuadrant,
        hasSelectedQuadrant = hasSelectedQuadrant,
        chartPalette = chartPalette,
    )

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .semantics(mergeDescendants = true) {
                contentDescription = "${LocalizedDateTimeFormatter.formatHourRange(hour, hour + 1, locale, is24Hour)}: $count"
                selected = isSelected
            }
            // no ripple: the bar recolors on selection, which is the feedback
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
        ) {
            if (isPeak) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = chartPalette.primary,
                    modifier = Modifier
                        .size(14.dp)
                        .padding(bottom = Spacing.xxs),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp * animFraction.value.coerceAtLeast(0f))
                    .clip(CircleShape)
                    .background(barColor),
            )
        }
    }
}

private fun resolvePeakHourBarColor(
    hour: Int,
    count: Int,
    isSelected: Boolean,
    isPeak: Boolean,
    inSelectedQuadrant: Boolean,
    hasSelectedQuadrant: Boolean,
    chartPalette: ChartColorPalette,
): Color {
    val baseColor = when (hour) {
        in 0..5 -> chartPalette.tertiary
        in 6..11 -> chartPalette.primary.copy(alpha = 0.75f)
        in 12..17 -> chartPalette.primary
        else -> chartPalette.cleanDay
    }
    return when {
        isSelected -> chartPalette.primary
        !inSelectedQuadrant -> baseColor.copy(alpha = 0.15f)
        isPeak -> chartPalette.primary
        count > 0 -> if (hasSelectedQuadrant) baseColor else baseColor.copy(alpha = 0.75f)
        else -> chartPalette.surfaceContainerHighest.copy(alpha = 0.6f)
    }
}
