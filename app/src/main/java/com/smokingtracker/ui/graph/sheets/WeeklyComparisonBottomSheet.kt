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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.firstDayOfWeek
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.startOfWeek
import com.smokingtracker.toLocalDate
import com.smokingtracker.ui.components.charts.rememberChartColorPalette
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyComparisonBottomSheet(
    comparison: StatisticsManager.WeeklyComparisonData,
    weeklyDate: Calendar,
    vibrationEnabled: Boolean,
    isSmokeFreeMode: Boolean = false,
    onDismissRequest: () -> Unit
) {
    val chartPalette = rememberChartColorPalette()
    val locale = LocalLocale.current.platformLocale
    val weekStartDay = remember(locale) { firstDayOfWeek(locale) }

    val (thisWeekDateRange, prevWeekDateRange) = remember(weeklyDate, locale, weekStartDay) {
        val zoneId = weeklyDate.timeZone.toZoneId()
        val refDate = toLocalDate(weeklyDate.timeInMillis, zoneId)
        val thisStartDate = startOfWeek(refDate, weekStartDay)
        val prevStartDate = thisStartDate.minusDays(7)
        val thisEndDate = thisStartDate.plusDays(6)
        val prevEndDate = prevStartDate.plusDays(6)

        Pair(
            "${LocalizedDateTimeFormatter.formatShortDayMonth(thisStartDate, locale)} – ${LocalizedDateTimeFormatter.formatShortDayMonth(thisEndDate, locale)}",
            "${LocalizedDateTimeFormatter.formatShortDayMonth(prevStartDate, locale)} – ${LocalizedDateTimeFormatter.formatShortDayMonth(prevEndDate, locale)}"
        )
    }

    AppBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.weekly_comparison_title)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            val (badgeBg, badgeFg, badgeText, badgeIcon) = when {
                !comparison.hasPreviousWeekData -> Quadruple(
                    chartPalette.surfaceContainerHighest,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    stringResource(R.string.weekly_comparison_no_prev_badge),
                    Icons.Filled.Remove
                )
                comparison.trend == StatisticsManager.ComparisonTrend.DECREASED -> Quadruple(
                    chartPalette.cleanDayContainer,
                    chartPalette.onCleanDayContainer,
                    stringResource(R.string.weekly_comparison_decrease, comparison.percentChange),
                    Icons.AutoMirrored.Filled.TrendingDown
                )
                comparison.trend == StatisticsManager.ComparisonTrend.INCREASED -> if (isSmokeFreeMode) {
                    Quadruple(
                        chartPalette.primaryContainer,
                        chartPalette.onPrimaryContainer,
                        stringResource(R.string.weekly_comparison_increase, comparison.percentChange),
                        Icons.AutoMirrored.Filled.TrendingUp
                    )
                } else {
                    Quadruple(
                        chartPalette.errorContainer,
                        chartPalette.onErrorContainer,
                        stringResource(R.string.weekly_comparison_increase, comparison.percentChange),
                        Icons.AutoMirrored.Filled.TrendingUp
                    )
                }
                else -> Quadruple(
                    chartPalette.surfaceContainerHighest,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    stringResource(R.string.weekly_comparison_no_change),
                    Icons.Filled.Remove
                )
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = badgeBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(22.dp)
                    )
                    val desc = when {
                        !comparison.hasPreviousWeekData -> stringResource(R.string.weekly_comparison_no_prev_desc)
                        comparison.trend == StatisticsManager.ComparisonTrend.DECREASED -> stringResource(
                            if (isSmokeFreeMode) R.string.weekly_comparison_cravings_desc_decrease else R.string.weekly_comparison_desc_decrease,
                            String.format(locale, "%.1f", Math.abs(comparison.diffDailyAvg))
                        )
                        comparison.trend == StatisticsManager.ComparisonTrend.INCREASED -> stringResource(
                            if (isSmokeFreeMode) R.string.weekly_comparison_cravings_desc_increase else R.string.weekly_comparison_desc_increase,
                            String.format(locale, "%.1f", Math.abs(comparison.diffDailyAvg))
                        )
                        else -> stringResource(
                            if (isSmokeFreeMode) R.string.weekly_comparison_cravings_desc_no_change else R.string.weekly_comparison_desc_no_change
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeFg
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = badgeFg.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            val maxAvg = maxOf(comparison.thisWeekDailyAvg, comparison.lastWeekDailyAvg).coerceAtLeast(0.1f)
            val thisWeekFraction = (comparison.thisWeekDailyAvg / maxAvg).coerceIn(0f, 1f)
            val lastWeekFraction = (comparison.lastWeekDailyAvg / maxAvg).coerceIn(0f, 1f)

            var isAnimated by remember { mutableStateOf(false) }
            LaunchedEffect(comparison) {
                isAnimated = true
            }

            val animThisWeek by animateFloatAsState(
                targetValue = if (isAnimated) thisWeekFraction else 0.04f,
                // custom: chart bar growth
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "thisWeekProgress"
            )
            val animLastWeek by animateFloatAsState(
                targetValue = if (isAnimated) lastWeekFraction else 0.04f,
                // custom: chart bar growth
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "lastWeekProgress"
            )

            val thisWeekLabel = if (comparison.isCurrentWeek) {
                stringResource(R.string.weekly_comparison_this_week_label)
            } else {
                stringResource(R.string.weekly_comparison_selected_week_label)
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = thisWeekLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = thisWeekDateRange,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            Text(
                                text = String.format(locale, "%.1f", comparison.thisWeekDailyAvg),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (!isSmokeFreeMode && comparison.trend == StatisticsManager.ComparisonTrend.INCREASED) {
                                    chartPalette.error
                                } else {
                                    chartPalette.primary
                                }
                            )
                            Text(
                                text = stringResource(
                                    if (isSmokeFreeMode) R.string.weekly_comparison_cravings_per_day_unit else R.string.weekly_comparison_per_day_unit
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = Spacing.xxs)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(CircleShape)
                            .background(chartPalette.surfaceContainerHighest)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animThisWeek)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    if (!isSmokeFreeMode && comparison.trend == StatisticsManager.ComparisonTrend.INCREASED) {
                                        chartPalette.error
                                    } else {
                                        chartPalette.primary
                                    }
                                )
                        )
                    }
                    Text(
                        text = if (isSmokeFreeMode) {
                            pluralStringResource(
                                R.plurals.weekly_comparison_cravings_total_summary,
                                comparison.thisWeekCount,
                                comparison.thisWeekCount,
                                comparison.daysElapsedThisWeek,
                            )
                        } else {
                            stringResource(
                                R.string.weekly_comparison_total_summary,
                                comparison.thisWeekCount,
                                comparison.daysElapsedThisWeek,
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.weekly_comparison_last_week_label),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = prevWeekDateRange,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            Text(
                                text = String.format(locale, "%.1f", comparison.lastWeekDailyAvg),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(
                                    if (isSmokeFreeMode) R.string.weekly_comparison_cravings_per_day_unit else R.string.weekly_comparison_per_day_unit
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.padding(bottom = Spacing.xxs)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(chartPalette.surfaceContainerHighest)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animLastWeek)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                        )
                    }
                    Text(
                        text = if (isSmokeFreeMode) {
                            pluralStringResource(
                                R.plurals.weekly_comparison_cravings_total_summary,
                                comparison.lastWeekCount,
                                comparison.lastWeekCount,
                                7,
                            )
                        } else {
                            stringResource(
                                R.string.weekly_comparison_total_summary,
                                comparison.lastWeekCount,
                                7,
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}

data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun StatisticsManager.DayPeriod?.toDisplayString(): String {
    return when (this) {
        StatisticsManager.DayPeriod.NIGHT -> stringResource(R.string.peak_period_night)
        StatisticsManager.DayPeriod.MORNING -> stringResource(R.string.peak_period_morning)
        StatisticsManager.DayPeriod.AFTERNOON -> stringResource(R.string.peak_period_afternoon)
        StatisticsManager.DayPeriod.EVENING -> stringResource(R.string.peak_period_evening)
        null -> stringResource(R.string.peak_hours_no_data)
    }
}
