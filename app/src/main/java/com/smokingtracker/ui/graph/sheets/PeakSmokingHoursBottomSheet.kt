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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.ui.components.charts.rememberChartColorPalette
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeakSmokingHoursBottomSheet(
    distribution: StatisticsManager.HourlyDistributionData,
    vibrationEnabled: Boolean,
    onDismissRequest: () -> Unit,
    isSmokeFreeMode: Boolean = false
) {
    val chartPalette = rememberChartColorPalette()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    var selectedHour by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedQuadrant by rememberSaveable { mutableStateOf<Int?>(null) }

    val nightCount = distribution.nightCount
    val morningCount = distribution.morningCount
    val afternoonCount = distribution.afternoonCount
    val eveningCount = distribution.eveningCount
    val rawTotal = nightCount + morningCount + afternoonCount + eveningCount
    val total = rawTotal.coerceAtLeast(1)

    val periodText = distribution.peakPeriod.toDisplayString()
    val maxCount = distribution.hourlyCounts.maxOrNull()?.coerceAtLeast(1) ?: 1

    AppBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(if (isSmokeFreeMode) R.string.peak_craving_hours_title else R.string.peak_hours_title)
    ) {
        val locale = LocalLocale.current.platformLocale
        val context = androidx.compose.ui.platform.LocalContext.current
        val is24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            val summaryText = if (selectedHour != null) {
                val selCount = distribution.hourlyCounts[selectedHour!!]
                val startH = selectedHour!!
                val endH = (selectedHour!! + 1) % 24
                val formatTime = com.smokingtracker.util.LocalizedDateTimeFormatter.formatHourRange(startH, endH, locale, is24Hour)
                val countStr = stringResource(
                    if (isSmokeFreeMode) R.string.peak_craving_count_format else R.string.history_cigs_count_format,
                    selCount.toString()
                )
                stringResource(R.string.peak_hours_selected_format, formatTime, countStr)
            } else if (selectedQuadrant != null) {
                val (qName, qCount) = when (selectedQuadrant) {
                    0 -> stringResource(R.string.day_part_night).substringBefore(" (") to nightCount
                    1 -> stringResource(R.string.day_part_morning).substringBefore(" (") to morningCount
                    2 -> stringResource(R.string.day_part_afternoon).substringBefore(" (") to afternoonCount
                    else -> stringResource(R.string.day_part_evening).substringBefore(" (") to eveningCount
                }
                val qPct = if (rawTotal > 0) ((qCount.toFloat() / total) * 100).roundToInt() else 0
                val countFormatted = stringResource(
                    if (isSmokeFreeMode) R.string.peak_craving_count_format else R.string.history_cigs_count_format,
                    qCount.toString()
                )
                stringResource(R.string.peak_hours_quadrant_format, qName, countFormatted, qPct)
            } else if (rawTotal == 0 || distribution.peakPeriod == null) {
                stringResource(R.string.peak_hours_no_data)
            } else {
                stringResource(
                    if (isSmokeFreeMode) R.string.peak_craving_hours_summary else R.string.peak_hours_summary,
                    periodText,
                    distribution.peakPeriodPercent
                )
            }

            Surface(
                shape = androidx.compose.foundation.shape.CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    text = stringResource(R.string.trigger_period_all),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                )
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = chartPalette.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Icon(
                        imageVector = if (selectedHour != null) Icons.Filled.AccessTime else Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = chartPalette.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = chartPalette.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val quadrants = listOf(
                QuadPart(0, stringResource(R.string.day_part_night).substringBefore(" ("), "00-06", nightCount, Icons.Filled.Bedtime, chartPalette.tertiary),
                QuadPart(1, stringResource(R.string.day_part_morning).substringBefore(" ("), "06-12", morningCount, Icons.Filled.WbTwilight, chartPalette.primary.copy(alpha = 0.75f)),
                QuadPart(2, stringResource(R.string.day_part_afternoon).substringBefore(" ("), "12-18", afternoonCount, Icons.Filled.WbSunny, chartPalette.primary),
                QuadPart(3, stringResource(R.string.day_part_evening).substringBefore(" ("), "18-24", eveningCount, Icons.Filled.NightsStay, chartPalette.cleanDay)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                quadrants.forEach { q ->
                    val isSelected = selectedQuadrant == q.index
                    val percent = if (rawTotal > 0) ((q.count.toFloat() / total) * 100).roundToInt() else 0

                    Surface(
                        selected = isSelected,
                        onClick = {
                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                            selectedQuadrant = if (selectedQuadrant == q.index) null else q.index
                            if (selectedQuadrant != null && selectedHour != null && selectedHour !in (selectedQuadrant!! * 6 until (selectedQuadrant!! + 1) * 6)) {
                                selectedHour = null
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = MaterialTheme.shapes.large,
                        color = if (isSelected) chartPalette.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, chartPalette.primary) else null
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = Spacing.sm, vertical = Spacing.md),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            Icon(
                                imageVector = q.icon,
                                contentDescription = null,
                                tint = if (isSelected) chartPalette.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = q.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSelected) chartPalette.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${q.count}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isSelected) chartPalette.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$percent%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) chartPalette.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .pointerInput(distribution.hourlyCounts) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    val hourIndex = ((offset.x / size.width) * 24).toInt().coerceIn(0, 23)
                                    if (selectedQuadrant != null && hourIndex !in (selectedQuadrant!! * 6 until (selectedQuadrant!! + 1) * 6)) {
                                        selectedQuadrant = null
                                    }
                                    if (selectedHour != hourIndex) {
                                        selectedHour = hourIndex
                                        HapticFeedbackHelper.performLightTick(vibrationEnabled, haptic)
                                    }
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val hourIndex = ((change.position.x / size.width) * 24).toInt().coerceIn(0, 23)
                                    if (selectedQuadrant != null && hourIndex !in (selectedQuadrant!! * 6 until (selectedQuadrant!! + 1) * 6)) {
                                        selectedQuadrant = null
                                    }
                                    if (selectedHour != hourIndex) {
                                        selectedHour = hourIndex
                                        HapticFeedbackHelper.performLightTick(vibrationEnabled, haptic)
                                    }
                                }
                            )
                        }
                ) {
                    val isGeneralView = selectedQuadrant == null && selectedHour == null
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        distribution.hourlyCounts.forEachIndexed { hour, count ->
                            val isPeak = isGeneralView && hour == distribution.peakHour && count > 0
                            val isSelected = hour == selectedHour
                            val inSelectedQuadrant = selectedQuadrant == null || hour in (selectedQuadrant!! * 6 until (selectedQuadrant!! + 1) * 6)

                            val animFraction = remember { Animatable(0.04f) }
                            LaunchedEffect(count, maxCount) {
                                kotlinx.coroutines.delay(hour * 6L)
                                val target = if (count == 0) 0.04f else (count.toFloat() / maxCount).coerceIn(0.08f, 1.0f)
                                animFraction.animateTo(
                                    targetValue = target,
                                    // custom: chart bar growth, staggered
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = 650f
                                    )
                                )
                            }

                            val baseColor = when (hour) {
                                in 0..5 -> chartPalette.tertiary
                                in 6..11 -> chartPalette.primary.copy(alpha = 0.75f)
                                in 12..17 -> chartPalette.primary
                                else -> chartPalette.cleanDay
                            }

                            val barColor = when {
                                isSelected -> chartPalette.primary
                                !inSelectedQuadrant -> baseColor.copy(alpha = 0.15f)
                                isPeak -> chartPalette.primary
                                count > 0 -> if (selectedQuadrant != null) baseColor else baseColor.copy(alpha = 0.75f)
                                else -> chartPalette.surfaceContainerHighest.copy(alpha = 0.6f)
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = "${com.smokingtracker.util.LocalizedDateTimeFormatter.formatHourRange(hour, hour + 1, locale, is24Hour)}: $count"
                                        selected = isSelected
                                    }
                                    // no ripple: the bar recolors on selection, which is the feedback
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button
                                    ) {
                                        val nextHour = if (selectedHour == hour) null else hour
                                        selectedHour = nextHour
                                        if (nextHour != null && selectedQuadrant != null && nextHour !in (selectedQuadrant!! * 6 until (selectedQuadrant!! + 1) * 6)) {
                                            selectedQuadrant = null
                                        }
                                        HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                                    },
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    if (isPeak) {
                                        Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = chartPalette.primary,
                                            modifier = Modifier
                                                .size(14.dp)
                                                .padding(bottom = Spacing.xxs)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(136.dp * animFraction.value)
                                            .clip(CircleShape)
                                            .background(barColor)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("00:00", "06:00", "12:00", "18:00", "23:00").forEach { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

data class QuadPart(
    val index: Int,
    val title: String,
    val hours: String,
    val count: Int,
    val icon: ImageVector,
    val color: Color
)
