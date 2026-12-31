package com.smokingtracker.ui.graph.sheets

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.ui.components.charts.ChartColorPalette
import com.smokingtracker.ui.theme.Spacing
import java.util.Locale

@Composable
internal fun WeeklyComparisonTrendBanner(
    badgeSpec: WeeklyTrendBadgeSpec,
    chartPalette: ChartColorPalette,
    isSmokeFreeMode: Boolean,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val (badgeBg, badgeFg) = when (badgeSpec.tone) {
        WeeklyTrendTone.NEUTRAL -> chartPalette.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
        WeeklyTrendTone.POSITIVE -> chartPalette.cleanDayContainer to chartPalette.onCleanDayContainer
        WeeklyTrendTone.ACCENT -> chartPalette.primaryContainer to chartPalette.onPrimaryContainer
        WeeklyTrendTone.WARNING -> chartPalette.errorContainer to chartPalette.onErrorContainer
    }
    val badgeIcon = when (badgeSpec.iconKind) {
        WeeklyTrendIconKind.FLAT -> Icons.Filled.Remove
        WeeklyTrendIconKind.TRENDING_DOWN -> Icons.AutoMirrored.Filled.TrendingDown
        WeeklyTrendIconKind.TRENDING_UP -> Icons.AutoMirrored.Filled.TrendingUp
    }
    val badgeText = when (badgeSpec.kind) {
        WeeklyTrendKind.NO_PREVIOUS_DATA -> stringResource(R.string.weekly_comparison_no_prev_badge)
        WeeklyTrendKind.DECREASED -> stringResource(R.string.weekly_comparison_decrease, badgeSpec.percentChange)
        WeeklyTrendKind.INCREASED -> stringResource(R.string.weekly_comparison_increase, badgeSpec.percentChange)
        WeeklyTrendKind.NO_CHANGE -> stringResource(R.string.weekly_comparison_no_change)
    }
    val formattedDiff = WeeklyComparisonLogic.formatDailyAverage(badgeSpec.absDiffDailyAvg, locale)
    val desc = when (badgeSpec.kind) {
        WeeklyTrendKind.NO_PREVIOUS_DATA -> stringResource(R.string.weekly_comparison_no_prev_desc)
        WeeklyTrendKind.DECREASED -> stringResource(
            if (isSmokeFreeMode) R.string.weekly_comparison_cravings_desc_decrease else R.string.weekly_comparison_desc_decrease,
            formattedDiff,
        )
        WeeklyTrendKind.INCREASED -> stringResource(
            if (isSmokeFreeMode) R.string.weekly_comparison_cravings_desc_increase else R.string.weekly_comparison_desc_increase,
            formattedDiff,
        )
        WeeklyTrendKind.NO_CHANGE -> stringResource(
            if (isSmokeFreeMode) R.string.weekly_comparison_cravings_desc_no_change else R.string.weekly_comparison_desc_no_change,
        )
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = badgeBg,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Icon(
                imageVector = badgeIcon,
                contentDescription = null,
                tint = badgeFg,
                modifier = Modifier.size(22.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = badgeFg,
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = badgeFg.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
internal fun WeeklyComparisonBarsSection(
    comparison: StatisticsManager.WeeklyComparisonData,
    dateRanges: WeeklyComparisonDateRanges,
    fractions: WeeklyBarFractions,
    highlightThisWeekAsWarning: Boolean,
    chartPalette: ChartColorPalette,
    isSmokeFreeMode: Boolean,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    var isAnimated by remember { mutableStateOf(false) }
    LaunchedEffect(comparison) {
        isAnimated = true
    }

    val animThisWeek by animateFloatAsState(
        targetValue = if (isAnimated) fractions.thisWeekFraction else WEEKLY_BAR_INITIAL_FRACTION,
        // custom: chart bar growth
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "thisWeekProgress",
    )
    val animLastWeek by animateFloatAsState(
        targetValue = if (isAnimated) fractions.lastWeekFraction else WEEKLY_BAR_INITIAL_FRACTION,
        // custom: chart bar growth
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "lastWeekProgress",
    )

    val thisWeekLabel = if (comparison.isCurrentWeek) {
        stringResource(R.string.weekly_comparison_this_week_label)
    } else {
        stringResource(R.string.weekly_comparison_selected_week_label)
    }
    val thisWeekAccent = if (highlightThisWeekAsWarning) chartPalette.error else chartPalette.primary
    val perDayUnit = stringResource(
        if (isSmokeFreeMode) R.string.weekly_comparison_cravings_per_day_unit else R.string.weekly_comparison_per_day_unit,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        WeeklyComparisonBarBlock(
            content = WeeklyComparisonBarContent(
                title = thisWeekLabel,
                dateRange = dateRanges.thisWeekFormatted,
                averageText = WeeklyComparisonLogic.formatDailyAverage(comparison.thisWeekDailyAvg, locale),
                perDayUnit = perDayUnit,
                summaryText = resolveWeeklySummaryText(
                    isSmokeFreeMode = isSmokeFreeMode,
                    totalCount = comparison.thisWeekCount,
                    daysCount = comparison.daysElapsedThisWeek,
                ),
            ),
            barFraction = animThisWeek,
            style = WeeklyComparisonBarStyle(
                barHeight = 12.dp,
                trackColor = chartPalette.surfaceContainerHighest,
                barColor = thisWeekAccent,
                titleStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                titleColor = MaterialTheme.colorScheme.onSurface,
                valueStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                valueColor = thisWeekAccent,
                unitColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )

        WeeklyComparisonBarBlock(
            content = WeeklyComparisonBarContent(
                title = stringResource(R.string.weekly_comparison_last_week_label),
                dateRange = dateRanges.previousWeekFormatted,
                averageText = WeeklyComparisonLogic.formatDailyAverage(comparison.lastWeekDailyAvg, locale),
                perDayUnit = perDayUnit,
                summaryText = resolveWeeklySummaryText(
                    isSmokeFreeMode = isSmokeFreeMode,
                    totalCount = comparison.lastWeekCount,
                    daysCount = 7,
                ),
            ),
            barFraction = animLastWeek,
            style = WeeklyComparisonBarStyle(
                barHeight = 10.dp,
                trackColor = chartPalette.surfaceContainerHighest,
                barColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                titleStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                titleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                valueStyle = MaterialTheme.typography.titleMedium,
                valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unitColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            ),
        )
    }
}

@Immutable
private data class WeeklyComparisonBarContent(
    val title: String,
    val dateRange: String,
    val averageText: String,
    val perDayUnit: String,
    val summaryText: String,
)

@Immutable
private data class WeeklyComparisonBarStyle(
    val barHeight: Dp,
    val trackColor: Color,
    val barColor: Color,
    val titleStyle: TextStyle,
    val titleColor: Color,
    val valueStyle: TextStyle,
    val valueColor: Color,
    val unitColor: Color,
)

@Composable
private fun resolveWeeklySummaryText(
    isSmokeFreeMode: Boolean,
    totalCount: Int,
    daysCount: Int,
): String = if (isSmokeFreeMode) {
    pluralStringResource(
        R.plurals.weekly_comparison_cravings_total_summary,
        totalCount,
        totalCount,
        daysCount,
    )
} else {
    stringResource(
        R.string.weekly_comparison_total_summary,
        totalCount,
        daysCount,
    )
}

@Composable
private fun WeeklyComparisonBarBlock(
    content: WeeklyComparisonBarContent,
    barFraction: Float,
    style: WeeklyComparisonBarStyle,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = content.title,
                    style = style.titleStyle,
                    color = style.titleColor,
                )
                Text(
                    text = content.dateRange,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = content.averageText,
                    style = style.valueStyle,
                    color = style.valueColor,
                )
                Text(
                    text = content.perDayUnit,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = style.unitColor,
                    modifier = Modifier.padding(bottom = Spacing.xxs),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(style.barHeight)
                .clip(CircleShape)
                .background(style.trackColor),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(barFraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(style.barColor),
            )
        }
        Text(
            text = content.summaryText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        )
    }
}
