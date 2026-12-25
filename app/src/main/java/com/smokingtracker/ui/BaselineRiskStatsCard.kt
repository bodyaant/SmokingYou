package com.smokingtracker.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.BaselinePreviewData
import com.smokingtracker.domain.statistics.PackYearsRiskLevel
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.Spacing
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BaselineRiskStatsCard(
    preview: BaselinePreviewData,
    currencySymbol: String,
    locale: Locale,
    modifier: Modifier = Modifier,
    hasPackPrice: Boolean = true,
) {
    val motion = MaterialTheme.motionScheme

    val targetRiskColor = when (preview.riskLevel) {
        PackYearsRiskLevel.LOW -> MaterialTheme.colorScheme.primary
        PackYearsRiskLevel.MODERATE -> MaterialTheme.colorScheme.tertiary
        PackYearsRiskLevel.HIGH -> MaterialTheme.colorScheme.error
    }
    val targetRiskContainer = when (preview.riskLevel) {
        PackYearsRiskLevel.LOW -> MaterialTheme.colorScheme.primaryContainer
        PackYearsRiskLevel.MODERATE -> MaterialTheme.colorScheme.tertiaryContainer
        PackYearsRiskLevel.HIGH -> MaterialTheme.colorScheme.errorContainer
    }
    val targetRiskOnContainer = when (preview.riskLevel) {
        PackYearsRiskLevel.LOW -> MaterialTheme.colorScheme.onPrimaryContainer
        PackYearsRiskLevel.MODERATE -> MaterialTheme.colorScheme.onTertiaryContainer
        PackYearsRiskLevel.HIGH -> MaterialTheme.colorScheme.onErrorContainer
    }

    val riskColor by animateColorAsState(
        targetValue = targetRiskColor,
        animationSpec = motion.defaultEffectsSpec(),
        label = "baselineRiskColor",
    )
    val riskContainer by animateColorAsState(
        targetValue = targetRiskContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "baselineRiskContainer",
    )
    val riskOnContainer by animateColorAsState(
        targetValue = targetRiskOnContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "baselineRiskOnContainer",
    )

    val riskText = when (preview.riskLevel) {
        PackYearsRiskLevel.LOW -> stringResource(R.string.baseline_risk_low)
        PackYearsRiskLevel.MODERATE -> stringResource(R.string.baseline_risk_moderate)
        PackYearsRiskLevel.HIGH -> stringResource(R.string.baseline_risk_high)
    }
    val riskDesc = when (preview.riskLevel) {
        PackYearsRiskLevel.LOW -> stringResource(R.string.baseline_risk_low_desc)
        PackYearsRiskLevel.MODERATE -> stringResource(R.string.baseline_risk_moderate_desc)
        PackYearsRiskLevel.HIGH -> stringResource(R.string.baseline_risk_high_desc)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ListItemDefaults.segmentedShapes(index = 0, count = 2).shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ContainerIcon(
                        icon = Icons.Filled.MedicalServices,
                        tint = riskOnContainer,
                        backdropColor = riskContainer,
                        size = 48.dp,
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Text(
                            text = stringResource(R.string.baseline_pack_years_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.baseline_pack_years_value, preview.packYears),
                                style = MaterialTheme.typography.headlineSmall,
                                color = riskColor,
                            )
                            Surface(
                                shape = CircleShape,
                                color = riskContainer,
                                contentColor = riskOnContainer,
                            ) {
                                Text(
                                    text = riskText,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                                )
                            }
                        }
                    }
                }

                Text(
                    text = riskDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ListItemDefaults.segmentedShapes(index = 1, count = 2).shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Text(
                        text = stringResource(R.string.history_preview_total_cigs),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(
                            R.string.history_cigs_count_format,
                            String.format(locale, "%,d", preview.estimatedPastCigarettes),
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Text(
                        text = stringResource(R.string.history_preview_total_cost),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                    )
                    Text(
                        text = if (hasPackPrice) {
                            com.smokingtracker.util.CurrencyFormatter.formatMoney(
                                amount = preview.estimatedPastCost,
                                symbol = currencySymbol,
                                locale = locale,
                                decimals = 0,
                                grouping = true,
                            )
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun BaselineRiskStatsCardPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            BaselineRiskStatsCard(
                preview = BaselinePreviewData(
                    totalDays = 1826,
                    yearsSmokedFloat = 5f,
                    yearsInt = 5,
                    monthsInt = 0,
                    packYears = 3.75f,
                    riskLevel = PackYearsRiskLevel.LOW,
                    estimatedPastCigarettes = 27390L,
                    estimatedPastCost = 273900.0,
                ),
                currencySymbol = "₽",
                locale = Locale.US,
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}
