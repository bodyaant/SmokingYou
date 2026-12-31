package com.smokingtracker.ui.graph.cards

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.ui.components.charts.ChartStyleSelector
import com.smokingtracker.ui.components.charts.ChartViewStyle
import com.smokingtracker.ui.components.charts.rememberChartColorPalette
import com.smokingtracker.ui.graph.models.ChartPeriod
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter

internal enum class GraphHeaderBadgeKind {
    WEEKLY_COMPARISON,
    PEAK_HOUR,
}

private data class BadgeStyle(
    val bg: Color,
    val fg: Color,
    val text: String,
    val icon: ImageVector,
)

internal fun resolveHeaderBadgeKind(
    isItemHighlighted: Boolean,
    selectedPeriod: ChartPeriod,
    totalCount: Int,
    weeklyComparison: StatisticsManager.WeeklyComparisonData?,
    hasWeeklyComparisonAction: Boolean,
    hourlyDistribution: StatisticsManager.HourlyDistributionData?,
    hasPeakHoursAction: Boolean,
): GraphHeaderBadgeKind? = when {
    isItemHighlighted -> null
    selectedPeriod == ChartPeriod.WEEK &&
        weeklyComparison != null &&
        hasWeeklyComparisonAction &&
        (weeklyComparison.thisWeekCount > 0 || weeklyComparison.lastWeekCount > 0) ->
        GraphHeaderBadgeKind.WEEKLY_COMPARISON
    selectedPeriod == ChartPeriod.DAY &&
        totalCount > 0 &&
        hourlyDistribution != null &&
        hasPeakHoursAction &&
        hourlyDistribution.peakHourCount > 0 ->
        GraphHeaderBadgeKind.PEAK_HOUR
    else -> null
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GraphChartHeader(
    state: GraphChartSectionState,
    onChartStyleSelected: (ChartViewStyle) -> Unit,
    onShowWeeklyComparison: (() -> Unit)?,
    onShowPeakHours: (() -> Unit)?,
) {
    val isDayGranularity = state.selectedPeriod == ChartPeriod.WEEK || state.selectedPeriod == ChartPeriod.MONTH
    val highlightedIndex = state.selectedIndex?.takeIf { it in state.currentData.indices }
    val isItemHighlighted = highlightedIndex != null
    val displayCount = if (highlightedIndex != null) state.currentData[highlightedIndex] else state.totalCount
    val displaySubtitle = if (highlightedIndex != null) {
        state.tooltipFormatter(highlightedIndex)
    } else {
        stringResource(if (state.isSmokeFreeMode) R.string.stats_total_resisted else R.string.stats_total_count)
    }
    val badgeKind = resolveHeaderBadgeKind(
        isItemHighlighted = isItemHighlighted,
        selectedPeriod = state.selectedPeriod,
        totalCount = state.totalCount,
        weeklyComparison = state.weeklyComparison,
        hasWeeklyComparisonAction = onShowWeeklyComparison != null,
        hourlyDistribution = state.hourlyDistribution,
        hasPeakHoursAction = onShowPeakHours != null,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            AnimatedChartCount(
                displayCount = displayCount,
                isItemHighlighted = isItemHighlighted,
                isSmokeFreeMode = state.isSmokeFreeMode,
                isDayGranularity = isDayGranularity,
                hasDailyLimit = state.hasDailyLimit,
                dailyLimit = state.dailyLimit,
            )
            AnimatedChartSubtitle(
                subtitle = displaySubtitle,
                isItemHighlighted = isItemHighlighted,
            )
            AnimatedHeaderContextBadge(
                badgeKind = badgeKind,
                isSmokeFreeMode = state.isSmokeFreeMode,
                weeklyComparison = state.weeklyComparison,
                hourlyDistribution = state.hourlyDistribution,
                onShowWeeklyComparison = onShowWeeklyComparison,
                onShowPeakHours = onShowPeakHours,
            )
        }

        ChartStyleSelector(
            selectedStyle = state.chartViewStyle,
            onStyleSelected = onChartStyleSelected,
            showCalendarOption = state.selectedPeriod == ChartPeriod.MONTH,
            vibrationEnabled = state.vibrationEnabled,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedChartCount(
    displayCount: Int,
    isItemHighlighted: Boolean,
    isSmokeFreeMode: Boolean,
    isDayGranularity: Boolean,
    hasDailyLimit: Boolean,
    dailyLimit: Int,
) {
    val motion = MaterialTheme.motionScheme
    val chartPalette = rememberChartColorPalette()
    AnimatedContent(
        targetState = displayCount,
        transitionSpec = {
            (fadeIn(motion.defaultEffectsSpec()) + slideInVertically(motion.defaultSpatialSpec()) { it / 3 })
                .togetherWith(fadeOut(motion.fastEffectsSpec()) + slideOutVertically(motion.fastSpatialSpec()) { -it / 3 })
        },
        label = "headerCountAnim",
    ) { countVal ->
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = "$countVal",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                maxLines = 1,
                softWrap = false,
                color = when {
                    isItemHighlighted && !isSmokeFreeMode && isDayGranularity && countVal == 0 -> chartPalette.cleanDay
                    isItemHighlighted && hasDailyLimit && countVal > dailyLimit -> chartPalette.error
                    isItemHighlighted -> chartPalette.primary
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                text = if (isSmokeFreeMode) {
                    stringResource(R.string.graph_resisted_unit_short)
                } else {
                    stringResource(R.string.history_cigs_count_format, "").trim()
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(bottom = Spacing.xs),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedChartSubtitle(
    subtitle: String,
    isItemHighlighted: Boolean,
) {
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = subtitle,
        transitionSpec = {
            (fadeIn(motion.defaultEffectsSpec()) + slideInVertically(motion.defaultSpatialSpec()) { it / 3 })
                .togetherWith(fadeOut(motion.fastEffectsSpec()))
        },
        label = "headerSubtitleAnim",
    ) { sub ->
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isItemHighlighted) FontWeight.Bold else FontWeight.Normal,
            ),
            color = if (isItemHighlighted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedHeaderContextBadge(
    badgeKind: GraphHeaderBadgeKind?,
    isSmokeFreeMode: Boolean,
    weeklyComparison: StatisticsManager.WeeklyComparisonData?,
    hourlyDistribution: StatisticsManager.HourlyDistributionData?,
    onShowWeeklyComparison: (() -> Unit)?,
    onShowPeakHours: (() -> Unit)?,
) {
    val motion = MaterialTheme.motionScheme
    val chartPalette = rememberChartColorPalette()
    val locale = LocalLocale.current.platformLocale
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    AnimatedContent(
        targetState = badgeKind,
        transitionSpec = {
            (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec()))
                .togetherWith(fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.85f))
        },
        label = "headerBadgeAnim",
        modifier = Modifier.padding(top = Spacing.xs),
    ) { kind ->
        when (kind) {
            GraphHeaderBadgeKind.WEEKLY_COMPARISON -> {
                weeklyComparison?.let { comparison ->
                    val style = when {
                        !comparison.hasPreviousWeekData -> BadgeStyle(
                            chartPalette.surfaceContainerHighest,
                            MaterialTheme.colorScheme.onSurfaceVariant,
                            stringResource(R.string.weekly_comparison_no_prev_badge),
                            Icons.Filled.Remove,
                        )
                        comparison.trend == StatisticsManager.ComparisonTrend.DECREASED -> BadgeStyle(
                            chartPalette.cleanDayContainer,
                            chartPalette.onCleanDayContainer,
                            stringResource(R.string.weekly_comparison_decrease, comparison.percentChange),
                            Icons.AutoMirrored.Filled.TrendingDown,
                        )
                        comparison.trend == StatisticsManager.ComparisonTrend.INCREASED -> if (isSmokeFreeMode) {
                            BadgeStyle(
                                chartPalette.primaryContainer,
                                chartPalette.onPrimaryContainer,
                                stringResource(R.string.weekly_comparison_increase, comparison.percentChange),
                                Icons.AutoMirrored.Filled.TrendingUp,
                            )
                        } else {
                            BadgeStyle(
                                chartPalette.errorContainer,
                                chartPalette.onErrorContainer,
                                stringResource(R.string.weekly_comparison_increase, comparison.percentChange),
                                Icons.AutoMirrored.Filled.TrendingUp,
                            )
                        }
                        else -> BadgeStyle(
                            chartPalette.surfaceContainerHighest,
                            MaterialTheme.colorScheme.onSurfaceVariant,
                            stringResource(R.string.weekly_comparison_no_change),
                            Icons.Filled.Remove,
                        )
                    }
                    HeaderContextBadge(
                        style = style,
                        onClick = { onShowWeeklyComparison?.invoke() },
                    )
                }
            }
            GraphHeaderBadgeKind.PEAK_HOUR -> {
                hourlyDistribution?.let { distribution ->
                    val startH = distribution.peakHour
                    val endH = (startH + 1) % 24
                    val peakTimeStr = LocalizedDateTimeFormatter.formatHourRange(startH, endH, locale, is24Hour)
                    val peakText = "${stringResource(R.string.graph_metric_peak)}: $peakTimeStr"
                    HeaderContextBadge(
                        style = BadgeStyle(
                            chartPalette.primaryContainer,
                            chartPalette.onPrimaryContainer,
                            peakText,
                            Icons.Filled.Bolt,
                        ),
                        onClick = { onShowPeakHours?.invoke() },
                    )
                }
            }
            null -> Unit
        }
    }
}

@Composable
private fun HeaderContextBadge(
    style: BadgeStyle,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = style.bg,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = style.text,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = style.fg,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = style.text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = style.fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = style.fg.copy(alpha = 0.7f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
