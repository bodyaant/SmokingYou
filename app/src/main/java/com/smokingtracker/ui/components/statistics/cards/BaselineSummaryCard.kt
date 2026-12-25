package com.smokingtracker.ui.components.statistics.cards

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoGraph
import kotlin.math.abs
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.domain.statistics.PackYearsRiskLevel
import com.smokingtracker.domain.statistics.SmokingBaselineAnalytics
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BaselineSummaryCard(
    baselineAnalytics: StatisticsManager.SmokingBaselineAnalytics,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale

    val isReduced = baselineAnalytics.reductionPercentage > 0
    val isIncreased = baselineAnalytics.reductionPercentage < 0
    val riskColor = when (baselineAnalytics.riskLevel) {
        PackYearsRiskLevel.LOW -> MaterialTheme.colorScheme.primary
        PackYearsRiskLevel.MODERATE -> MaterialTheme.colorScheme.tertiary
        PackYearsRiskLevel.HIGH -> MaterialTheme.colorScheme.error
    }
    val riskText = when (baselineAnalytics.riskLevel) {
        PackYearsRiskLevel.LOW -> stringResource(R.string.baseline_risk_low)
        PackYearsRiskLevel.MODERATE -> stringResource(R.string.baseline_risk_moderate)
        PackYearsRiskLevel.HIGH -> stringResource(R.string.baseline_risk_high)
    }

    val rawRatio = if (baselineAnalytics.baselineDailyAvg > 0) {
        (baselineAnalytics.currentAvg7Days / baselineAnalytics.baselineDailyAvg.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val animatedRatio by animateFloatAsState(
        targetValue = rawRatio,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "baselineSummaryRatio",
    )

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoGraph,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.baseline_stats_card_title),
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = when {
                            isReduced -> MaterialTheme.colorScheme.primaryContainer
                            isIncreased -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            when {
                                isReduced -> {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "−${baselineAnalytics.reductionPercentage}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                isIncreased -> {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "+${abs(baselineAnalytics.reductionPercentage)}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                                else -> {
                                    Text(
                                        text = stringResource(R.string.baseline_stats_no_reduction_badge),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Text(
                        text = stringResource(R.string.baseline_stats_was_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            R.string.history_cigs_count_format,
                            baselineAnalytics.baselineDailyAvg.toString(),
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .padding(horizontal = Spacing.sm)
                        .size(18.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Text(
                        text = stringResource(R.string.baseline_stats_now_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isReduced -> MaterialTheme.colorScheme.primary
                            isIncreased -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.baseline_stats_pcs_day, baselineAnalytics.currentAvg7Days),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = when {
                            isReduced -> MaterialTheme.colorScheme.primary
                            isIncreased -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                val barFraction = animatedRatio.coerceIn(0.05f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            when {
                                isReduced -> MaterialTheme.colorScheme.primary
                                isIncreased -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.tertiary
                            },
                        ),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(riskColor),
                    )
                    Text(
                        text = "${stringResource(R.string.baseline_pack_years_title)}: ${String.format(locale, "%.1f", baselineAnalytics.packYears)} • $riskText",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (baselineAnalytics.totalAvoidedCigarettes > 0) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.stats_baseline_avoided_short,
                            baselineAnalytics.totalAvoidedCigarettes,
                            baselineAnalytics.totalAvoidedCigarettes,
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        modifier = Modifier.padding(start = Spacing.sm),
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun BaselineSummaryCardReducedPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            BaselineSummaryCard(
                baselineAnalytics = SmokingBaselineAnalytics(
                    baselineDailyAvg = 15,
                    smokingYears = 5.5f,
                    totalYearsInt = 5,
                    totalMonthsInt = 6,
                    packYears = 4.1f,
                    riskLevel = PackYearsRiskLevel.LOW,
                    pastCigarettes = 30112,
                    pastMoneySpent = 301120.0,
                    currentAvg7Days = 0.2f,
                    reductionPercentage = 98,
                    totalAvoidedCigarettes = 1240,
                    totalAvoidedMoney = 12400.0,
                ),
                onClick = {},
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun BaselineSummaryCardAtBaselineHighRiskPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            BaselineSummaryCard(
                baselineAnalytics = SmokingBaselineAnalytics(
                    baselineDailyAvg = 25,
                    smokingYears = 18f,
                    totalYearsInt = 18,
                    totalMonthsInt = 0,
                    packYears = 22.5f,
                    riskLevel = PackYearsRiskLevel.HIGH,
                    pastCigarettes = 164250,
                    pastMoneySpent = 1642500.0,
                    currentAvg7Days = 25.0f,
                    reductionPercentage = 0,
                    totalAvoidedCigarettes = 0,
                    totalAvoidedMoney = 0.0,
                ),
                onClick = {},
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}
