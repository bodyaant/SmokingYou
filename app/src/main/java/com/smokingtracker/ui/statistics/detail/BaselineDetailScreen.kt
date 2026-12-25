package com.smokingtracker.ui.statistics.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.SmokingRooms
import kotlin.math.abs
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.PackYearsRiskLevel
import com.smokingtracker.domain.statistics.SmokingBaselineAnalytics
import com.smokingtracker.ui.designsystem.AppTopBarIconButton
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.statistics.sections.BaselineBannerCard
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BaselineDetailScreen(
    baselineAnalytics: SmokingBaselineAnalytics?,
    currencySymbol: String,
    onEditBaseline: () -> Unit,
    onBack: () -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    val colorScheme = MaterialTheme.colorScheme

    StatDetailScaffold(
        title = stringResource(R.string.baseline_stats_card_title),
        onBack = onBack,
        actions = {
            AppTopBarIconButton(
                onClick = onEditBaseline,
                icon = Icons.Filled.Edit,
                contentDescription = stringResource(R.string.baseline_edit),
            )
        },
    ) {
        if (baselineAnalytics == null) {
            item(key = "baseline_empty") {
                BaselineBannerCard(onOpenBaselineSettings = onEditBaseline)
            }
            return@StatDetailScaffold
        }

        val isReduced = baselineAnalytics.reductionPercentage > 0
        val isIncreased = baselineAnalytics.reductionPercentage < 0
        val (riskColor, riskContainer, riskOnContainer) = when (baselineAnalytics.riskLevel) {
            PackYearsRiskLevel.LOW -> Triple(
                colorScheme.primary,
                colorScheme.primaryContainer,
                colorScheme.onPrimaryContainer,
            )
            PackYearsRiskLevel.MODERATE -> Triple(
                colorScheme.tertiary,
                colorScheme.tertiaryContainer,
                colorScheme.onTertiaryContainer,
            )
            PackYearsRiskLevel.HIGH -> Triple(
                colorScheme.error,
                colorScheme.errorContainer,
                colorScheme.onErrorContainer,
            )
        }
        val (riskTitleRes, riskDescRes) = when (baselineAnalytics.riskLevel) {
            PackYearsRiskLevel.LOW -> R.string.baseline_risk_low to R.string.baseline_risk_low_desc
            PackYearsRiskLevel.MODERATE -> R.string.baseline_risk_moderate to R.string.baseline_risk_moderate_desc
            PackYearsRiskLevel.HIGH -> R.string.baseline_risk_high to R.string.baseline_risk_high_desc
        }

        item(key = "baseline_comparison") {
            StatPillBarChartCard(
                title = stringResource(R.string.stats_detail_baseline_comparison_title),
                icon = Icons.Filled.AutoGraph,
                trailing = {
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
                                        text = stringResource(
                                            R.string.baseline_stats_reduction_badge,
                                            baselineAnalytics.reductionPercentage,
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
                                        text = stringResource(
                                            R.string.baseline_stats_increase_badge,
                                            abs(baselineAnalytics.reductionPercentage),
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
                },
                bars = listOf(
                    StatPillBarEntry(
                        label = stringResource(R.string.baseline_stats_was_label),
                        valueText = stringResource(
                            R.string.history_cigs_count_format,
                            baselineAnalytics.baselineDailyAvg.toString(),
                        ),
                        value = baselineAnalytics.baselineDailyAvg.toFloat(),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        icon = Icons.Filled.SmokingRooms,
                    ),
                    StatPillBarEntry(
                        label = stringResource(R.string.baseline_stats_now_label),
                        valueText = stringResource(
                            R.string.baseline_stats_pcs_day,
                            baselineAnalytics.currentAvg7Days,
                        ),
                        value = baselineAnalytics.currentAvg7Days,
                        color = when {
                            isReduced -> MaterialTheme.colorScheme.primary
                            isIncreased -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.tertiary
                        },
                        highlighted = true,
                        icon = if (isIncreased) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                    ),
                ),
            )
        }

        if (baselineAnalytics.totalAvoidedCigarettes > 0) {
            item(key = "baseline_avoided_pair") {
                StatMetricPairRow(
                    firstValue = String.format(locale, "%,d", baselineAnalytics.totalAvoidedCigarettes),
                    firstLabel = stringResource(R.string.baseline_stats_avoided_title),
                    secondValue = com.smokingtracker.util.CurrencyFormatter.formatMoney(
                        amount = baselineAnalytics.totalAvoidedMoney,
                        symbol = currencySymbol,
                        locale = locale,
                        decimals = 0,
                        grouping = true,
                    ),
                    secondLabel = stringResource(R.string.stats_money_saved),
                    firstColor = MaterialTheme.colorScheme.primary,
                    secondColor = MaterialTheme.colorScheme.secondary,
                )
            }
        }

        item(key = "baseline_pack_years_hero") {
            StatHeroCard(
                value = String.format(locale, "%.1f", baselineAnalytics.packYears),
                label = stringResource(R.string.baseline_pack_years_title),
                icon = Icons.Filled.MedicalServices,
                badgeText = stringResource(riskTitleRes),
                accentColor = riskColor,
                accentContainerColor = riskContainer,
                onAccentContainerColor = riskOnContainer,
                iconShape = MaterialShapes.Cookie9Sided.toShape(),
            ) {
                Text(
                    text = stringResource(riskDescRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "baseline_pack_years_scale") {
            StatScaleCard(
                title = stringResource(R.string.stats_detail_scale_title),
                items = listOf(
                    StatScaleItem(
                        title = stringResource(R.string.baseline_risk_low),
                        trailingText = stringResource(R.string.stats_detail_pack_years_low_range),
                        dotColor = MaterialTheme.colorScheme.primary,
                        isActive = baselineAnalytics.riskLevel == PackYearsRiskLevel.LOW,
                    ),
                    StatScaleItem(
                        title = stringResource(R.string.baseline_risk_moderate),
                        trailingText = stringResource(R.string.stats_detail_pack_years_mod_range),
                        dotColor = MaterialTheme.colorScheme.tertiary,
                        isActive = baselineAnalytics.riskLevel == PackYearsRiskLevel.MODERATE,
                    ),
                    StatScaleItem(
                        title = stringResource(R.string.baseline_risk_high),
                        trailingText = stringResource(R.string.stats_detail_pack_years_high_range),
                        dotColor = MaterialTheme.colorScheme.error,
                        isActive = baselineAnalytics.riskLevel == PackYearsRiskLevel.HIGH,
                    ),
                ),
            )
        }

        item(key = "baseline_past_history") {
            StatDetailCard {
                StatDetailCardHeader(
                    title = stringResource(R.string.stats_detail_baseline_past_title),
                    icon = Icons.Filled.History,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                        Text(
                            text = stringResource(R.string.history_preview_total_cigs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = String.format(locale, "%,d", baselineAnalytics.pastCigarettes),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                    ) {
                        Text(
                            text = stringResource(R.string.history_preview_total_cost),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = com.smokingtracker.util.CurrencyFormatter.formatMoney(
                                amount = baselineAnalytics.pastMoneySpent,
                                symbol = currencySymbol,
                                locale = locale,
                                decimals = 0,
                                grouping = true,
                            ),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Text(
                    text = stringResource(
                        R.string.baseline_years_months_format,
                        baselineAnalytics.totalYearsInt,
                        baselineAnalytics.totalMonthsInt,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        item(key = "baseline_about") {
            SheetHint(
                text = stringResource(R.string.stats_sheet_pack_years_calc_desc),
                secondaryText = stringResource(R.string.medical_disclaimer_short_hint),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun BaselineDetailScreenPreview() {
    AppTheme {
        BaselineDetailScreen(
            baselineAnalytics = SmokingBaselineAnalytics(
                baselineDailyAvg = 15,
                smokingYears = 5.5f,
                totalYearsInt = 5,
                totalMonthsInt = 6,
                packYears = 4.1f,
                riskLevel = PackYearsRiskLevel.LOW,
                pastCigarettes = 30112,
                pastMoneySpent = 301120.0,
                currentAvg7Days = 2.4f,
                reductionPercentage = 84,
                totalAvoidedCigarettes = 1240,
                totalAvoidedMoney = 12400.0,
            ),
            currencySymbol = "₽",
            onEditBaseline = {},
            onBack = {},
        )
    }
}
