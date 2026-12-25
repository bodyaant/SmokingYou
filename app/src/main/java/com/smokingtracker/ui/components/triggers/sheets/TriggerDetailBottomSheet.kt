package com.smokingtracker.ui.components.triggers.sheets

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.ui.components.charts.rememberChartColorPalette
import com.smokingtracker.ui.components.triggers.calculateTriggerHourlyDistribution
import com.smokingtracker.ui.components.triggers.canonicalTriggerKey
import com.smokingtracker.ui.components.triggers.cards.TriggerTrendBadge
import com.smokingtracker.ui.components.triggers.getCopingStrategyTip
import com.smokingtracker.ui.components.triggers.getTriggerIcon
import com.smokingtracker.ui.components.triggers.models.TriggerQuadPart
import com.smokingtracker.ui.components.triggers.models.TriggerTrendData
import com.smokingtracker.ui.components.triggers.models.TriggerTrendType
import com.smokingtracker.ui.components.triggers.resolveTriggerLabel
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TriggerDetailBottomSheet(
    triggerKey: String,
    filteredEntities: List<SmokingEntryEntity>,
    allFilteredTotalCount: Int,
    trend: TriggerTrendData,
    vibrationEnabled: Boolean,
    onDismissRequest: () -> Unit,
    isSmokeFreeMode: Boolean = false,
) {
    val chartPalette = rememberChartColorPalette()
    val haptic = LocalHapticFeedback.current
    val locale = LocalLocale.current.platformLocale
    val context = androidx.compose.ui.platform.LocalContext.current
    val is24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }

    val triggerName = resolveTriggerLabel(triggerKey)
    val tipResId = remember(triggerKey) { getCopingStrategyTip(triggerKey) }

    val targetNormKey = remember(triggerKey) { canonicalTriggerKey(triggerKey).lowercase(Locale.ROOT) }
    val triggerEntities = remember(filteredEntities, targetNormKey) {
        filteredEntities.filter { entity ->
            val raw = entity.trigger ?: return@filter false
            canonicalTriggerKey(raw).lowercase(Locale.ROOT) == targetNormKey
        }
    }
    val triggerCount = triggerEntities.size
    val sharePercent = if (allFilteredTotalCount > 0) ((triggerCount.toFloat() / allFilteredTotalCount) * 100f).roundToInt() else 0

    val hourlyCounts = remember(triggerEntities, triggerKey) {
        calculateTriggerHourlyDistribution(triggerEntities, triggerKey)
    }
    val maxHourlyCount = hourlyCounts.maxOrNull()?.coerceAtLeast(1) ?: 1
    val peakHour = hourlyCounts.indices.maxByOrNull { hourlyCounts[it] } ?: 0
    val peakHourCount = hourlyCounts[peakHour]

    var selectedHour by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedQuadrant by rememberSaveable { mutableStateOf<Int?>(null) }

    val (nightCount, morningCount, afternoonCount, eveningCount) = remember(triggerEntities) {
        val cal = Calendar.getInstance()
        var night = 0
        var morning = 0
        var afternoon = 0
        var evening = 0
        triggerEntities.forEach { entry ->
            cal.timeInMillis = entry.timestamp
            when (cal.get(Calendar.HOUR_OF_DAY)) {
                in 0..5 -> night++
                in 6..11 -> morning++
                in 12..17 -> afternoon++
                else -> evening++
            }
        }
        listOf(night, morning, afternoon, evening)
    }

    AppBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    modifier = Modifier.weight(1f)
                ) {
                    ContainerIcon(
                        icon = getTriggerIcon(triggerKey),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        backdropColor = MaterialTheme.colorScheme.primaryContainer,
                        size = 46.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            Text(
                                text = triggerName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .semantics { heading() }
                            )
                            if (trend.type != TriggerTrendType.NONE && trend.type != TriggerTrendType.SAME) {
                                TriggerTrendBadge(trend = trend, isSmokeFreeMode = isSmokeFreeMode)
                            }
                        }
                        val timesText = pluralStringResource(R.plurals.trigger_times_plural, triggerCount, triggerCount)
                        Text(
                            text = stringResource(
                                if (isSmokeFreeMode) {
                                    R.string.trigger_detail_share_smoke_free
                                } else {
                                    R.string.trigger_detail_share_tracking
                                },
                                triggerCount,
                                sharePercent,
                                timesText,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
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
                    val (qName, qCount) = when (selectedQuadrant) {
                        0 -> stringResource(R.string.day_part_night).substringBefore(" (") to nightCount
                        1 -> stringResource(R.string.day_part_morning).substringBefore(" (") to morningCount
                        2 -> stringResource(R.string.day_part_afternoon).substringBefore(" (") to afternoonCount
                        else -> stringResource(R.string.day_part_evening).substringBefore(" (") to eveningCount
                    }
                    val qPct = if (triggerCount > 0) ((qCount.toFloat() / triggerCount) * 100f).roundToInt() else 0
                    val countFormatRes = if (isSmokeFreeMode) {
                        R.string.peak_craving_count_format
                    } else {
                        R.string.history_cigs_count_format
                    }

                    val hourHighlightText = if (selectedHour != null) {
                        val sh = selectedHour!!
                        val eh = (sh + 1) % 24
                        val selCount = hourlyCounts[sh]
                        val timeRange = com.smokingtracker.util.LocalizedDateTimeFormatter.formatHourRange(sh, eh, locale, is24Hour)
                        val countStr = stringResource(countFormatRes, selCount.toString())
                        stringResource(R.string.peak_hours_selected_format, timeRange, countStr)
                    } else if (selectedQuadrant != null) {
                        val countStr = stringResource(countFormatRes, qCount.toString())
                        stringResource(R.string.peak_hours_quadrant_format, qName, countStr, qPct)
                    } else if (peakHourCount > 0) {
                        val peakRange = com.smokingtracker.util.LocalizedDateTimeFormatter.formatHourRange(
                            peakHour,
                            (peakHour + 1) % 24,
                            locale,
                            is24Hour,
                        )
                        val peakTimesStr = pluralStringResource(R.plurals.trigger_times_plural, peakHourCount, peakHourCount)
                        stringResource(R.string.trigger_detail_peak_hour_plural_format, peakRange, peakTimesStr)
                    } else {
                        stringResource(R.string.trigger_detail_no_peak)
                    }
                    Text(
                        text = hourHighlightText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = chartPalette.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val quadrants = listOf(
                TriggerQuadPart(0, stringResource(R.string.day_part_night).substringBefore(" ("), "00–06", nightCount, Icons.Filled.Bedtime, chartPalette.tertiary),
                TriggerQuadPart(1, stringResource(R.string.day_part_morning).substringBefore(" ("), "06–12", morningCount, Icons.Filled.WbTwilight, chartPalette.primary.copy(alpha = 0.75f)),
                TriggerQuadPart(2, stringResource(R.string.day_part_afternoon).substringBefore(" ("), "12–18", afternoonCount, Icons.Filled.WbSunny, chartPalette.primary),
                TriggerQuadPart(3, stringResource(R.string.day_part_evening).substringBefore(" ("), "18–24", eveningCount, Icons.Filled.NightsStay, chartPalette.cleanDay)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                quadrants.forEach { q ->
                    val isSelected = selectedQuadrant == q.index
                    val pct = if (triggerCount > 0) ((q.count.toFloat() / triggerCount) * 100f).roundToInt() else 0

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
                        border = if (isSelected) BorderStroke(2.dp, chartPalette.primary) else null
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = Spacing.md, horizontal = Spacing.xs),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            Icon(
                                imageVector = q.icon,
                                contentDescription = null,
                                tint = if (isSelected) chartPalette.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = q.title,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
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
                                text = "$pct%",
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
                Text(
                    text = stringResource(R.string.trigger_hourly_distribution_title),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .pointerInput(hourlyCounts) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    val hourIndex = ((offset.x / size.width) * 24).toInt().coerceIn(0, 23)
                                    if (selectedHour != hourIndex) {
                                        selectedHour = hourIndex
                                        if (selectedQuadrant != null && hourIndex !in (selectedQuadrant!! * 6 until (selectedQuadrant!! + 1) * 6)) {
                                            selectedQuadrant = null
                                        }
                                        HapticFeedbackHelper.performLightTick(vibrationEnabled, haptic)
                                    }
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val hourIndex = ((change.position.x / size.width) * 24).toInt().coerceIn(0, 23)
                                    if (selectedHour != hourIndex) {
                                        selectedHour = hourIndex
                                        if (selectedQuadrant != null && hourIndex !in (selectedQuadrant!! * 6 until (selectedQuadrant!! + 1) * 6)) {
                                            selectedQuadrant = null
                                        }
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
                        hourlyCounts.forEachIndexed { hour, count ->
                            val isPeak = isGeneralView && hour == peakHour && count > 0
                            val isSelected = hour == selectedHour
                            val inSelectedQuadrant = selectedQuadrant == null || hour in (selectedQuadrant!! * 6 until (selectedQuadrant!! + 1) * 6)

                            val animFraction = remember { Animatable(0.04f) }
                            LaunchedEffect(count, maxHourlyCount) {
                                kotlinx.coroutines.delay(hour * 6L)
                                val target = if (count == 0) 0.04f else (count.toFloat() / maxHourlyCount).coerceIn(0.08f, 1.0f)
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
                                            .height(108.dp * animFraction.value)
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

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(Spacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.Top
                ) {
                    ContainerIcon(
                        icon = Icons.Filled.Lightbulb,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        backdropColor = MaterialTheme.colorScheme.primaryContainer,
                        size = 36.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Text(
                            text = stringResource(R.string.trigger_strategy_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(tipResId),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
