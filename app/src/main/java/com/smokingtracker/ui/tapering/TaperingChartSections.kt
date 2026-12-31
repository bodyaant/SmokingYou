package com.smokingtracker.ui.tapering

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.domain.statistics.TaperingPlan
import com.smokingtracker.domain.statistics.TaperingPoint
import com.smokingtracker.ui.components.charts.ChartColorPalette
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.CurrencyFormatter
import java.util.Locale

@Composable
internal fun taperingPointTitle(
    point: TaperingPoint,
    index: Int,
    lastIndex: Int,
    startYear: Int,
    locale: Locale,
    todayLabel: String,
): String = when (TaperingChartProjection.resolvePointKind(index, lastIndex)) {
    TaperingPointKind.START -> stringResource(R.string.tapering_chart_start_label, todayLabel)
    TaperingPointKind.GOAL -> stringResource(
        R.string.tapering_chart_goal_label,
        TaperingChartProjection.formatHeaderDate(point.date, startYear, locale),
    )
    TaperingPointKind.STEP -> stringResource(
        R.string.tapering_chart_step_label,
        index,
        TaperingChartProjection.formatHeaderDate(point.date, startYear, locale),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TaperingChartHeader(
    plan: TaperingPlan,
    selectedIndex: Int?,
    palette: ChartColorPalette,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme
    val startYear = TaperingChartProjection.resolveStartYear(plan)
    val todayLabel = stringResource(R.string.settings_quit_date_today)
    val cigsPerDayUnit = stringResource(R.string.daily_limit_cigs_per_day)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContainerIcon(
            icon = Icons.Default.EmojiEvents,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            backdropColor = MaterialTheme.colorScheme.primaryContainer,
            size = 40.dp,
        )

        AnimatedContent(
            targetState = TaperingChartProjection.resolveActivePointIndex(
                selectedIndex = selectedIndex,
                pointCount = plan.points.size,
            ),
            transitionSpec = {
                fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
            },
            label = "taperingHeader",
            modifier = Modifier.weight(1f),
        ) { activeIdx ->
            if (activeIdx == null) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    Text(
                        text = stringResource(R.string.tapering_plan_forecast_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.tapering_plan_forecast_desc,
                            plan.totalDaysToZero,
                            plan.totalDaysToZero,
                            plan.formattedTargetDate,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.primary,
                    )
                }
            } else {
                val pt = plan.points[activeIdx]
                val stepTitle = taperingPointTitle(
                    point = pt,
                    index = activeIdx,
                    lastIndex = plan.points.lastIndex,
                    startYear = startYear,
                    locale = locale,
                    todayLabel = todayLabel,
                )
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    Text(
                        text = stepTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${pt.limit} $cigsPerDayUnit",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (pt.limit == 0) palette.cleanDay else palette.primary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TaperingChartSummaryCard(
    plan: TaperingPlan,
    packPrice: Float,
    packSize: Int,
    currencySymbol: String,
    palette: ChartColorPalette,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    val estimatedSavings = remember(plan.cigarettesAvoided, packPrice, packSize) {
        TaperingCalculator.calculateEstimatedMoneySaved(
            cigarettesAvoided = plan.cigarettesAvoided,
            packPrice = packPrice,
            packSize = packSize,
        )
    }
    val showMoneySavings = estimatedSavings > 0.0 && currencySymbol.isNotEmpty()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ListItemDefaults.segmentedShapes(index = 1, count = 2).shape,
        color = containerColor,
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
                    text = stringResource(R.string.tapering_chart_duration_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.tapering_chart_duration_value, plan.totalDaysToZero),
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
                if (showMoneySavings) {
                    Text(
                        text = stringResource(R.string.tapering_chart_savings_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                    )
                    Text(
                        text = "~${CurrencyFormatter.formatMoney(estimatedSavings, currencySymbol, locale, decimals = 0, grouping = true)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primary,
                        textAlign = TextAlign.End,
                    )
                    Text(
                        text = "−${
                            stringResource(
                                R.string.history_cigs_count_format,
                                String.format(locale, "%,d", plan.cigarettesAvoided),
                            )
                        }",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.tapering_chart_cigs_avoided_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                    )
                    Text(
                        text = stringResource(
                            R.string.history_cigs_count_format,
                            String.format(locale, "%,d", plan.cigarettesAvoided),
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
    }
}
