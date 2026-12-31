package com.smokingtracker.ui.components.triggers.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.components.charts.ChartColorPalette
import com.smokingtracker.ui.components.triggers.cards.TriggerTrendBadge
import com.smokingtracker.ui.components.triggers.getTriggerIcon
import com.smokingtracker.ui.components.triggers.models.TriggerQuadPart
import com.smokingtracker.ui.components.triggers.models.TriggerTrendData
import com.smokingtracker.ui.components.triggers.models.TriggerTrendType
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter

@Composable
internal fun TriggerDetailHeader(
    triggerKey: String,
    triggerName: String,
    triggerCount: Int,
    sharePercent: Int,
    trend: TriggerTrendData,
    isSmokeFreeMode: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            modifier = Modifier.weight(1f),
        ) {
            ContainerIcon(
                icon = getTriggerIcon(triggerKey),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                backdropColor = MaterialTheme.colorScheme.primaryContainer,
                size = 46.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(
                        text = triggerName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .semantics { heading() },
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
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun TriggerDetailHighlightBanner(
    highlight: TriggerDetailHighlight,
    chartPalette: ChartColorPalette,
    is24Hour: Boolean,
    isSmokeFreeMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    val countFormatRes = if (isSmokeFreeMode) {
        R.string.peak_craving_count_format
    } else {
        R.string.history_cigs_count_format
    }

    val hourHighlightText = when (highlight) {
        is TriggerDetailHighlight.SelectedHour -> {
            val timeRange = LocalizedDateTimeFormatter.formatHourRange(
                highlight.hour,
                (highlight.hour + 1) % TRIGGER_DETAIL_HOURS_PER_DAY,
                locale,
                is24Hour,
            )
            val countStr = stringResource(countFormatRes, highlight.count.toString())
            stringResource(R.string.peak_hours_selected_format, timeRange, countStr)
        }
        is TriggerDetailHighlight.SelectedQuadrant -> {
            val qNameRes = when (highlight.quadrantIndex) {
                0 -> R.string.day_part_night
                1 -> R.string.day_part_morning
                2 -> R.string.day_part_afternoon
                else -> R.string.day_part_evening
            }
            val qName = stringResource(qNameRes).substringBefore(" (")
            val countStr = stringResource(countFormatRes, highlight.count.toString())
            stringResource(R.string.peak_hours_quadrant_format, qName, countStr, highlight.percent)
        }
        is TriggerDetailHighlight.PeakHour -> {
            val peakRange = LocalizedDateTimeFormatter.formatHourRange(
                highlight.hour,
                (highlight.hour + 1) % TRIGGER_DETAIL_HOURS_PER_DAY,
                locale,
                is24Hour,
            )
            val peakTimesStr = pluralStringResource(R.plurals.trigger_times_plural, highlight.count, highlight.count)
            stringResource(R.string.trigger_detail_peak_hour_plural_format, peakRange, peakTimesStr)
        }
        TriggerDetailHighlight.NoPeak -> stringResource(R.string.trigger_detail_no_peak)
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = chartPalette.primaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Icon(
                imageVector = if (highlight is TriggerDetailHighlight.SelectedHour) {
                    Icons.Filled.AccessTime
                } else {
                    Icons.Filled.Bolt
                },
                contentDescription = null,
                tint = chartPalette.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = hourHighlightText,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = chartPalette.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun TriggerDetailQuadrantRow(
    stats: TriggerDetailStats,
    selectedQuadrant: Int?,
    chartPalette: ChartColorPalette,
    onQuadrantClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val quadrants = listOf(
        TriggerQuadPart(0, stringResource(R.string.day_part_night).substringBefore(" ("), "00–06", stats.nightCount, Icons.Filled.Bedtime, chartPalette.tertiary),
        TriggerQuadPart(1, stringResource(R.string.day_part_morning).substringBefore(" ("), "06–12", stats.morningCount, Icons.Filled.WbTwilight, chartPalette.primary.copy(alpha = 0.75f)),
        TriggerQuadPart(2, stringResource(R.string.day_part_afternoon).substringBefore(" ("), "12–18", stats.afternoonCount, Icons.Filled.WbSunny, chartPalette.primary),
        TriggerQuadPart(3, stringResource(R.string.day_part_evening).substringBefore(" ("), "18–24", stats.eveningCount, Icons.Filled.NightsStay, chartPalette.cleanDay),
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        quadrants.forEach { q ->
            val isSelected = selectedQuadrant == q.index
            val pct = stats.quadrantSharePercent(q.index)

            Surface(
                selected = isSelected,
                onClick = { onQuadrantClick(q.index) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = MaterialTheme.shapes.large,
                color = if (isSelected) chartPalette.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                border = if (isSelected) BorderStroke(2.dp, chartPalette.primary) else null,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = Spacing.md, horizontal = Spacing.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Icon(
                        imageVector = q.icon,
                        contentDescription = null,
                        tint = if (isSelected) chartPalette.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = q.title,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = if (isSelected) chartPalette.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${q.count}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isSelected) chartPalette.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) {
                            chartPalette.onPrimaryContainer.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        },
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
internal fun TriggerDetailCopingCard(
    tipResId: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.Top,
        ) {
            ContainerIcon(
                icon = Icons.Filled.Lightbulb,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                backdropColor = MaterialTheme.colorScheme.primaryContainer,
                size = 36.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = stringResource(R.string.trigger_strategy_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(tipResId),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
