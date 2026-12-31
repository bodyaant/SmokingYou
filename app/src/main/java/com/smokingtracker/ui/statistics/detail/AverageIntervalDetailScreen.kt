package com.smokingtracker.ui.statistics.detail

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.domain.statistics.DailyIntervalPoint
import com.smokingtracker.domain.statistics.IntervalBucket
import com.smokingtracker.domain.statistics.IntervalBucketKind
import com.smokingtracker.domain.statistics.IntervalDetailAnalytics
import com.smokingtracker.domain.statistics.PacingAdherenceSummary
import com.smokingtracker.domain.statistics.SmokingIntervalData
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.ui.designsystem.AppLinearWavyProgressIndicator
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.time.LocalDate

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AverageIntervalDetailScreen(
    intervalData: StatisticsManager.SmokingIntervalData,
    analytics: IntervalDetailAnalytics,
    isSmokeFreeMode: Boolean,
    pacingAdherence: PacingAdherenceSummary? = null,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale

    val avgText = if (intervalData.avgIntervalMinutes > 0) {
        formatMinutesShort(intervalData.avgIntervalMinutes, context)
    } else {
        "—"
    }
    val todayText = if (intervalData.todayAvgMinutes != null && intervalData.todayAvgMinutes > 0) {
        formatMinutesShort(intervalData.todayAvgMinutes, context)
    } else {
        "—"
    }
    val minText = if (intervalData.minIntervalMinutes > 0) {
        formatMinutesShort(intervalData.minIntervalMinutes, context)
    } else {
        "—"
    }
    val maxText = if (intervalData.maxIntervalMinutes > 0) {
        formatMinutesShort(intervalData.maxIntervalMinutes, context)
    } else {
        "—"
    }

    StatDetailScaffold(
        title = stringResource(
            if (isSmokeFreeMode) {
                R.string.stats_sheet_craving_interval_title
            } else {
                R.string.stats_sheet_interval_title
            },
        ),
        onBack = onBack,
    ) {
        item(key = "interval_hero") {
            StatHeroCard(
                value = avgText,
                label = stringResource(R.string.stats_sheet_interval_overall_avg),
                icon = Icons.Filled.HourglassEmpty,
                badgeText = if (intervalData.totalIntervalsCount > 0) {
                    stringResource(R.string.stats_sheet_interval_total_measured, intervalData.totalIntervalsCount)
                } else null,
                iconShape = MaterialShapes.Arch.toShape(),
            )
        }

        item(key = "interval_pair") {
            StatMetricPairRow(
                firstValue = todayText,
                firstLabel = stringResource(R.string.stats_sheet_interval_today_avg),
                secondValue = maxText,
                secondLabel = stringResource(R.string.stats_sheet_interval_max_label),
                firstColor = MaterialTheme.colorScheme.tertiary,
                secondColor = MaterialTheme.colorScheme.primary,
            )
        }

        if (!isSmokeFreeMode && pacingAdherence != null && pacingAdherence.targetBaseIntervalMinutes > 0) {
            item(key = "interval_pacing_adherence") {
                val targetStr = formatMinutesShort(pacingAdherence.targetBaseIntervalMinutes, context)
                StatDetailCard {
                    StatDetailCardHeader(
                        title = stringResource(R.string.stats_detail_pacing_title),
                        icon = Icons.Filled.Schedule,
                        trailing = if (pacingAdherence.totalEvaluated > 0) {
                            {
                                Text(
                                    text = "${pacingAdherence.adherencePercent}%",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        } else {
                            null
                        },
                    )
                    if (pacingAdherence.totalEvaluated > 0) {
                        AppLinearWavyProgressIndicator(
                            progress = { pacingAdherence.adherencePercent / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(
                                R.string.stats_detail_pacing_summary,
                                pacingAdherence.onPaceCount,
                                pacingAdherence.totalEvaluated,
                                targetStr,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.stats_detail_pacing_target_only, targetStr),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (intervalData.maxIntervalMinutes > 0) {
            item(key = "interval_range") {
                val spread = (intervalData.maxIntervalMinutes - intervalData.minIntervalMinutes).coerceAtLeast(1).toFloat()
                val avgFraction = if (intervalData.maxIntervalMinutes > intervalData.minIntervalMinutes) {
                    ((intervalData.avgIntervalMinutes - intervalData.minIntervalMinutes) / spread).coerceIn(0f, 1f)
                } else {
                    0.5f
                }
                val todayFraction = intervalData.todayAvgMinutes?.takeIf { it > 0 }?.let { today ->
                    if (intervalData.maxIntervalMinutes > intervalData.minIntervalMinutes) {
                        ((today - intervalData.minIntervalMinutes) / spread).coerceIn(0f, 1f)
                    } else {
                        0.5f
                    }
                }
                StatRangeGaugeCard(
                    title = stringResource(
                        if (isSmokeFreeMode) {
                            R.string.stats_sheet_craving_interval_title
                        } else {
                            R.string.stats_sheet_interval_title
                        },
                    ),
                    icon = Icons.Filled.Tune,
                    minLabel = stringResource(R.string.stats_sheet_interval_min_label),
                    minValueText = minText,
                    avgLabel = stringResource(R.string.stats_detail_daily_range_avg),
                    avgValueText = avgText,
                    maxLabel = stringResource(R.string.stats_sheet_interval_max_label),
                    maxValueText = maxText,
                    avgFraction = avgFraction,
                    secondaryFraction = todayFraction,
                )
            }
        }

        if (analytics.buckets.isNotEmpty()) {
            item(key = "interval_distribution") {
                val primary = MaterialTheme.colorScheme.primary
                val tertiary = MaterialTheme.colorScheme.tertiary
                val ramp = statBarRamp(MaterialTheme.colorScheme.primaryContainer, primary, 4)
                val maxBucketCount = analytics.buckets.maxOfOrNull { it.count } ?: 0

                StatPillBarChartCard(
                    title = stringResource(R.string.stats_detail_interval_distribution_title),
                    icon = Icons.Filled.BarChart,
                    bars = analytics.buckets.map { bucket ->
                        val labelRes = when (bucket.kind) {
                            IntervalBucketKind.UNDER_30M -> R.string.stats_detail_interval_bucket_lt30
                            IntervalBucketKind.M30_TO_60 -> R.string.stats_detail_interval_bucket_30_60
                            IntervalBucketKind.H1_TO_2 -> R.string.stats_detail_interval_bucket_1_2h
                            IntervalBucketKind.H2_TO_4 -> R.string.stats_detail_interval_bucket_2_4h
                            IntervalBucketKind.OVER_4H -> R.string.stats_detail_interval_bucket_gt4h
                        }
                        val barColor = when (bucket.kind) {
                            IntervalBucketKind.UNDER_30M -> ramp[0]
                            IntervalBucketKind.M30_TO_60 -> ramp[1]
                            IntervalBucketKind.H1_TO_2 -> ramp[2]
                            IntervalBucketKind.H2_TO_4 -> ramp[3]
                            IntervalBucketKind.OVER_4H -> tertiary
                        }
                        StatPillBarEntry(
                            label = stringResource(labelRes),
                            valueText = "${bucket.count}",
                            value = bucket.count.toFloat(),
                            color = barColor,
                            highlighted = maxBucketCount > 0 && bucket.count == maxBucketCount,
                            icon = Icons.Filled.Timer,
                        )
                    },
                    emptyText = stringResource(R.string.stats_no_data_desc),
                )
            }
        }

        if (analytics.recentDailyAverages.size >= 2) {
            item(key = "interval_recent_days") {
                val primary = MaterialTheme.colorScheme.primary
                val lastIdx = analytics.recentDailyAverages.lastIndex
                StatPillBarChartCard(
                    title = stringResource(R.string.stats_detail_interval_recent_title),
                    icon = Icons.Filled.Timeline,
                    bars = analytics.recentDailyAverages.mapIndexed { idx, pt ->
                        StatPillBarEntry(
                            label = LocalizedDateTimeFormatter.formatShortDayMonth(pt.date, locale),
                            valueText = formatMinutesShort(pt.avgMinutes, context),
                            value = pt.avgMinutes.toFloat(),
                            color = if (idx == lastIdx) primary else MaterialTheme.colorScheme.primaryContainer,
                            highlighted = idx == lastIdx,
                            icon = Icons.Filled.Timeline,
                        )
                    },
                )
            }
        }

        item(key = "interval_about") {
            SheetHint(
                text = stringResource(
                    if (isSmokeFreeMode) {
                        R.string.stats_sheet_craving_tip_desc
                    } else {
                        R.string.stats_sheet_interval_tip_desc
                    },
                ),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun AverageIntervalDetailScreenPreview() {
    AppTheme {
        val today = LocalDate.of(2026, 6, 20)
        AverageIntervalDetailScreen(
            intervalData = SmokingIntervalData(
                avgIntervalMinutes = 105,
                minIntervalMinutes = 25,
                maxIntervalMinutes = 290,
                todayAvgMinutes = 140,
                totalIntervalsCount = 68,
            ),
            analytics = IntervalDetailAnalytics(
                buckets = listOf(
                    IntervalBucket(IntervalBucketKind.UNDER_30M, 4),
                    IntervalBucket(IntervalBucketKind.M30_TO_60, 14),
                    IntervalBucket(IntervalBucketKind.H1_TO_2, 26),
                    IntervalBucket(IntervalBucketKind.H2_TO_4, 18),
                    IntervalBucket(IntervalBucketKind.OVER_4H, 6),
                ),
                recentDailyAverages = listOf(
                    DailyIntervalPoint(today.minusDays(4), 75),
                    DailyIntervalPoint(today.minusDays(3), 90),
                    DailyIntervalPoint(today.minusDays(2), 110),
                    DailyIntervalPoint(today.minusDays(1), 125),
                    DailyIntervalPoint(today, 140),
                ),
            ),
            isSmokeFreeMode = false,
            onBack = {},
        )
    }
}
