package com.smokingtracker.ui.graph.sheets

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
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.ui.components.charts.ChartColorPalette
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter

@Composable
internal fun PeakHoursSummaryBanner(
    summary: PeakHoursSummary,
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

    val summaryText = when (summary) {
        is PeakHoursSummary.SelectedHour -> {
            val endH = (summary.hour + 1) % PEAK_HOURS_PER_DAY
            val formatTime = LocalizedDateTimeFormatter.formatHourRange(summary.hour, endH, locale, is24Hour)
            val countStr = stringResource(countFormatRes, summary.count.toString())
            stringResource(R.string.peak_hours_selected_format, formatTime, countStr)
        }
        is PeakHoursSummary.SelectedQuadrant -> {
            val qName = stringResource(quadrantTitleRes(summary.quadrantIndex)).substringBefore(" (")
            val countFormatted = stringResource(countFormatRes, summary.count.toString())
            stringResource(R.string.peak_hours_quadrant_format, qName, countFormatted, summary.percent)
        }
        is PeakHoursSummary.OverallPeak -> {
            val periodText = summary.peakPeriod.toDisplayString()
            stringResource(
                if (isSmokeFreeMode) R.string.peak_craving_hours_summary else R.string.peak_hours_summary,
                periodText,
                summary.peakPeriodPercent,
            )
        }
        PeakHoursSummary.NoData -> stringResource(R.string.peak_hours_no_data)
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
                imageVector = if (summary is PeakHoursSummary.SelectedHour) {
                    Icons.Filled.AccessTime
                } else {
                    Icons.Filled.Bolt
                },
                contentDescription = null,
                tint = chartPalette.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = summaryText,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = chartPalette.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun PeakHoursQuadrantRow(
    distribution: StatisticsManager.HourlyDistributionData,
    selectedQuadrant: Int?,
    chartPalette: ChartColorPalette,
    onQuadrantClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val quadrantSummaries = remember(distribution) {
        PeakHoursLogic.buildQuadrants(distribution)
    }
    val quadrants = listOf(
        QuadPart(
            index = 0,
            title = stringResource(R.string.day_part_night).substringBefore(" ("),
            hours = "00-06",
            count = quadrantSummaries[0].count,
            icon = Icons.Filled.Bedtime,
            color = chartPalette.tertiary,
        ),
        QuadPart(
            index = 1,
            title = stringResource(R.string.day_part_morning).substringBefore(" ("),
            hours = "06-12",
            count = quadrantSummaries[1].count,
            icon = Icons.Filled.WbTwilight,
            color = chartPalette.primary.copy(alpha = 0.75f),
        ),
        QuadPart(
            index = 2,
            title = stringResource(R.string.day_part_afternoon).substringBefore(" ("),
            hours = "12-18",
            count = quadrantSummaries[2].count,
            icon = Icons.Filled.WbSunny,
            color = chartPalette.primary,
        ),
        QuadPart(
            index = 3,
            title = stringResource(R.string.day_part_evening).substringBefore(" ("),
            hours = "18-24",
            count = quadrantSummaries[3].count,
            icon = Icons.Filled.NightsStay,
            color = chartPalette.cleanDay,
        ),
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        quadrants.forEach { q ->
            val isSelected = selectedQuadrant == q.index
            val percent = quadrantSummaries[q.index].percent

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
                        .padding(horizontal = Spacing.sm, vertical = Spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Icon(
                        imageVector = q.icon,
                        contentDescription = null,
                        tint = if (isSelected) chartPalette.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = q.title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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
                        text = "$percent%",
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

private fun quadrantTitleRes(quadrantIndex: Int): Int = when (quadrantIndex) {
    0 -> R.string.day_part_night
    1 -> R.string.day_part_morning
    2 -> R.string.day_part_afternoon
    else -> R.string.day_part_evening
}
