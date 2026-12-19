package com.smokingtracker.ui.graph.cards

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.components.charts.rememberChartColorPalette
import com.smokingtracker.ui.graph.models.ChartPeriod
import com.smokingtracker.ui.graph.models.GraphPeriodMetrics
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GraphKpiRow(
    metrics: GraphPeriodMetrics,
    isLimitApplicable: Boolean,
    isSmokeFreeMode: Boolean,
    modifier: Modifier = Modifier,
    selectedPeriod: ChartPeriod = ChartPeriod.WEEK,
) {
    val locale = LocalLocale.current.platformLocale
    val chartPalette = rememberChartColorPalette()
    val unitText = if (isSmokeFreeMode) {
        stringResource(R.string.graph_resisted_unit_short)
    } else {
        stringResource(R.string.history_cigs_count_format, "").trim()
    }
    val avgUnitText = when (selectedPeriod) {
        ChartPeriod.DAY -> stringResource(R.string.graph_avg_unit_hour, unitText)
        ChartPeriod.WEEK, ChartPeriod.MONTH -> stringResource(R.string.graph_avg_unit_day, unitText)
        ChartPeriod.YEAR -> stringResource(R.string.graph_avg_unit_month, unitText)
    }

    val secondTitle = if (isLimitApplicable) {
        stringResource(R.string.graph_metric_in_limit)
    } else {
        stringResource(R.string.graph_metric_peak)
    }
    val secondValue = if (isLimitApplicable) {
        "${metrics.inLimitCount}/${metrics.inLimitTotal}"
    } else {
        "${metrics.peakCount}"
    }
    val secondUnit = if (isLimitApplicable) {
        pluralStringResource(R.plurals.stats_days_unit_only, metrics.inLimitTotal)
    } else {
        unitText
    }
    val secondIcon = if (isLimitApplicable) Icons.Filled.Shield else Icons.Filled.Bolt
    val secondTint = if (isLimitApplicable) {
        if (metrics.inLimitTotal > 0 && metrics.inLimitCount == metrics.inLimitTotal) {
            chartPalette.cleanDay
        } else {
            chartPalette.primary
        }
    } else {
        chartPalette.primary
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        MetricKpiCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            title = stringResource(R.string.graph_metric_avg),
            value = String.format(locale, "%.1f", metrics.averagePerUnit),
            unit = avgUnitText,
            icon = Icons.AutoMirrored.Filled.TrendingDown,
            tint = MaterialTheme.colorScheme.primary,
        )

        MetricKpiCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            title = secondTitle,
            value = secondValue,
            unit = secondUnit,
            icon = secondIcon,
            tint = secondTint,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MetricKpiCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    unit: String,
    icon: ImageVector,
    tint: Color,
) {
    val motion = MaterialTheme.motionScheme
    val animatedTint by animateColorAsState(
        targetValue = tint,
        animationSpec = motion.defaultEffectsSpec(),
        label = "kpiTint",
    )

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                AnimatedContent(
                    targetState = icon,
                    transitionSpec = {
                        (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec()))
                            .togetherWith(fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.8f))
                    },
                    label = "kpiIconAnim",
                ) { animIcon ->
                    Icon(
                        imageVector = animIcon,
                        contentDescription = null,
                        tint = animatedTint,
                        modifier = Modifier.size(16.dp),
                    )
                }
                AnimatedContent(
                    targetState = title,
                    transitionSpec = {
                        (fadeIn(motion.defaultEffectsSpec()) + slideInVertically(motion.defaultSpatialSpec()) { it / 3 })
                            .togetherWith(fadeOut(motion.fastEffectsSpec()) + slideOutVertically(motion.fastSpatialSpec()) { -it / 3 })
                    },
                    label = "kpiTitleAnim",
                ) { animTitle ->
                    Text(
                        text = animTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            AnimatedContent(
                targetState = Pair(value, unit),
                contentAlignment = Alignment.BottomStart,
                transitionSpec = {
                    (fadeIn(animationSpec = motion.defaultEffectsSpec()) +
                        slideInVertically(animationSpec = motion.defaultSpatialSpec()) { it / 2 })
                        .togetherWith(
                            fadeOut(animationSpec = motion.fastEffectsSpec()) +
                                slideOutVertically(animationSpec = motion.fastSpatialSpec()) { -it / 2 },
                        )
                },
                label = "kpiValueUnitAnim",
            ) { (animValue, animUnit) ->
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(
                        text = animValue,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (animUnit.isNotEmpty()) {
                        Text(
                            text = animUnit,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = Spacing.xxs),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
