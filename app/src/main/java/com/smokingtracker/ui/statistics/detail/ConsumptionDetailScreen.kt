package com.smokingtracker.ui.statistics.detail

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.R
import com.smokingtracker.StatisticsData
import com.smokingtracker.domain.statistics.ConsumptionDetailAnalytics
import com.smokingtracker.domain.statistics.WeeklyBarPoint
import com.smokingtracker.ui.components.charts.rememberChartColorPalette
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.time.LocalDate

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConsumptionDetailScreen(
    stats: StatisticsData,
    analytics: ConsumptionDetailAnalytics,
    dailyLimit: Int,
    trackingSince: String,
    isSmokeFreeMode: Boolean,
    avoidedCigarettes: Int,
    resistedCount: Int,
    smokeFreeDays: Int,
    postQuitSlipsCount: Int = stats.totalCount,
    onBack: () -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    val chartPalette = rememberChartColorPalette()

    val effectiveDays = if (isSmokeFreeMode) {
        smokeFreeDays
    } else {
        stats.totalTrackingDays
    }

    StatDetailScaffold(
        title = stringResource(
            if (isSmokeFreeMode) {
                R.string.stats_sheet_smoke_free_overview_title
            } else {
                R.string.stats_sheet_consumption_title
            },
        ),
        onBack = onBack,
    ) {
        item(key = "consumption_hero") {
            StatHeroCard(
                value = if (isSmokeFreeMode) "$avoidedCigarettes" else "${stats.totalCount}",
                label = stringResource(
                    if (isSmokeFreeMode) {
                        R.string.stats_sheet_smoke_free_avoided_label
                    } else {
                        R.string.stats_sheet_consumption_total_label
                    },
                ),
                icon = Icons.Filled.BarChart,
                badgeText = stringResource(R.string.stats_tracking_since, trackingSince),
                iconShape = MaterialShapes.Sunny.toShape(),
            )
        }

        item(key = "consumption_pair") {
            StatMetricPairRow(
                firstValue = if (isSmokeFreeMode) "$smokeFreeDays" else String.format(locale, "%.1f", stats.avgPerDay),
                firstLabel = stringResource(
                    if (isSmokeFreeMode) {
                        R.string.stats_sheet_smoke_free_days_label
                    } else {
                        R.string.stats_sheet_consumption_avg_label
                    },
                ),
                secondValue = if (isSmokeFreeMode) "$resistedCount" else "$effectiveDays",
                secondLabel = stringResource(
                    if (isSmokeFreeMode) {
                        R.string.stats_resisted_short
                    } else {
                        R.string.stats_days_tracked_label
                    },
                ),
                firstColor = MaterialTheme.colorScheme.primary,
                secondColor = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (analytics.weeklyBars.isNotEmpty()) {
            item(key = "consumption_weekly") {
                StatPillBarChartCard(
                    title = stringResource(R.string.stats_detail_consumption_weekly_title),
                    icon = Icons.Filled.BarChart,
                    bars = analytics.weeklyBars.map { point ->
                        StatPillBarEntry(
                            label = LocalizedDateTimeFormatter.formatShortDayMonth(point.weekStart, locale),
                            valueText = "${point.totalCount}",
                            value = point.totalCount.toFloat(),
                            color = when {
                                point.totalCount == 0 -> chartPalette.cleanDayContainer
                                point.isCurrentWeek -> chartPalette.primary
                                else -> chartPalette.primaryContainer
                            },
                            highlighted = point.isCurrentWeek,
                            icon = if (point.totalCount == 0) Icons.Filled.Check else Icons.Filled.SmokingRooms,
                        )
                    },
                    emptyText = stringResource(R.string.stats_no_data),
                    showZeroBars = stats.trackingSince != null,
                )
            }
        }

        val totalCategorized = analytics.cleanDays + analytics.inLimitDays + analytics.overLimitDays
        if (totalCategorized > 0) {
            val effectiveLimit = if (isSmokeFreeMode) 0 else dailyLimit
            item(key = "consumption_breakdown") {
                val segments = buildList {
                    add(
                        StatRatioSegment(
                            label = stringResource(R.string.stats_detail_clean_days),
                            valueText = "${analytics.cleanDays}",
                            value = analytics.cleanDays.toFloat(),
                            color = chartPalette.cleanDay,
                        ),
                    )
                    add(
                        StatRatioSegment(
                            label = if (effectiveLimit > 0) {
                                stringResource(R.string.graph_within_limit_badge)
                            } else {
                                stringResource(R.string.stats_detail_smoked_days)
                            },
                            valueText = "${analytics.inLimitDays}",
                            value = analytics.inLimitDays.toFloat(),
                            color = chartPalette.primary,
                        ),
                    )
                    if (effectiveLimit > 0 && analytics.overLimitDays > 0) {
                        add(
                            StatRatioSegment(
                                label = stringResource(R.string.stats_detail_over_limit_days),
                                valueText = "${analytics.overLimitDays}",
                                value = analytics.overLimitDays.toFloat(),
                                color = chartPalette.error,
                            ),
                        )
                    }
                }
                StatSegmentedRatioCard(
                    title = stringResource(R.string.stats_detail_consumption_days_breakdown),
                    icon = Icons.Filled.DonutLarge,
                    segments = segments,
                )
            }
        }

        if (!isSmokeFreeMode && stats.totalTrackingDays > 0) {
            item(key = "consumption_range") {
                val span = (stats.maxPerDay - stats.minPerDay).coerceAtLeast(1).toFloat()
                val avgFraction = if (stats.maxPerDay > stats.minPerDay) {
                    ((stats.avgPerDay - stats.minPerDay) / span).coerceIn(0f, 1f)
                } else {
                    0.5f
                }
                StatRangeGaugeCard(
                    title = stringResource(R.string.stats_sheet_consumption_range_label),
                    icon = Icons.Filled.Tune,
                    minLabel = stringResource(R.string.stats_detail_daily_range_min),
                    minValueText = "${stats.minPerDay}",
                    avgLabel = stringResource(R.string.stats_detail_daily_range_avg),
                    avgValueText = String.format(locale, "%.1f", stats.avgPerDay),
                    maxLabel = stringResource(R.string.stats_detail_daily_range_max),
                    maxValueText = "${stats.maxPerDay}",
                    avgFraction = avgFraction,
                    subtitle = pluralStringResource(
                        R.plurals.stats_sheet_consumption_tracking_days,
                        stats.totalTrackingDays,
                        stats.totalTrackingDays,
                    ),
                )
            }
        } else if (isSmokeFreeMode) {
            item(key = "consumption_slips") {
                StatDetailCard {
                    StatDetailCardHeader(
                        title = stringResource(R.string.stats_sheet_smoke_free_overview_title),
                        icon = Icons.Filled.Shield,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.stats_sheet_smoke_free_slips_val, postQuitSlipsCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun ConsumptionDetailScreenPreview() {
    AppTheme {
        val today = LocalDate.of(2026, 6, 15)
        ConsumptionDetailScreen(
            stats = StatisticsData(
                maxPerDay = 9,
                minPerDay = 0,
                avgPerDay = 2.3f,
                totalCount = 62,
                trackingSince = 0L,
                longestStreakDays = 14,
                totalTrackingDays = 42,
            ),
            analytics = ConsumptionDetailAnalytics(
                cleanDays = 18,
                inLimitDays = 19,
                overLimitDays = 5,
                weeklyBars = listOf(
                    WeeklyBarPoint(today.minusWeeks(5), 24, 3.4f, false),
                    WeeklyBarPoint(today.minusWeeks(4), 19, 2.7f, false),
                    WeeklyBarPoint(today.minusWeeks(3), 14, 2.0f, false),
                    WeeklyBarPoint(today.minusWeeks(2), 11, 1.6f, false),
                    WeeklyBarPoint(today.minusWeeks(1), 6, 0.9f, false),
                    WeeklyBarPoint(today, 3, 0.6f, true),
                ),
            ),
            dailyLimit = 5,
            trackingSince = "24 October 2025",
            isSmokeFreeMode = false,
            avoidedCigarettes = 0,
            resistedCount = 12,
            smokeFreeDays = 0,
            onBack = {},
        )
    }
}
