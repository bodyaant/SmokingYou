package com.smokingtracker.ui.statistics.detail

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.SavingsData
import com.smokingtracker.domain.statistics.SavingsProjectionAnalytics
import com.smokingtracker.domain.statistics.StatDetailAnalyticsCalculator
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.AppTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LifeReclaimedDetailScreen(
    savingsData: SavingsData,
    projections: SavingsProjectionAnalytics,
    isSmokeFreeMode: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val formattedTotal = remember(savingsData.totalLifeMinutes, context) {
        formatMinutesShort(savingsData.totalLifeMinutes, context)
    }
    val dailyPaceBadge = if (projections.dailyLifeMinutesRate >= 1f) {
        stringResource(
            R.string.stats_detail_daily_pace,
            formatMinutesShort(projections.dailyLifeMinutesRate.roundToInt(), context),
        )
    } else {
        null
    }

    StatDetailScaffold(
        title = stringResource(R.string.stats_sheet_life_title),
        onBack = onBack,
    ) {
        item(key = "life_hero") {
            StatHeroCard(
                value = formattedTotal,
                label = pluralStringResource(
                    R.plurals.stats_sheet_life_cigs_not_smoked,
                    savingsData.totalAvoidedCigarettes,
                    savingsData.totalAvoidedCigarettes,
                ),
                icon = Icons.Filled.Favorite,
                badgeText = dailyPaceBadge,
                accentColor = MaterialTheme.colorScheme.tertiary,
                accentContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                onAccentContainerColor = MaterialTheme.colorScheme.onTertiaryContainer,
                iconShape = MaterialShapes.Cookie4Sided.toShape(),
            )
        }

        item(key = "life_forecast") {
            val tertiary = MaterialTheme.colorScheme.tertiary
            val ramp = statBarRamp(MaterialTheme.colorScheme.tertiaryContainer, tertiary, 4)
            StatPillBarChartCard(
                title = stringResource(R.string.stats_detail_life_forecast_title),
                icon = Icons.Filled.BarChart,
                headerTint = tertiary,
                bars = listOf(
                    StatPillBarEntry(
                        label = stringResource(R.string.stats_detail_horizon_1m),
                        valueText = formatMinutesShort(projections.monthLifeMinutes, context),
                        value = projections.monthLifeMinutes.toFloat(),
                        color = ramp[0],
                        icon = Icons.Filled.Favorite,
                    ),
                    StatPillBarEntry(
                        label = stringResource(R.string.stats_detail_horizon_3m),
                        valueText = formatMinutesShort(projections.quarterLifeMinutes, context),
                        value = projections.quarterLifeMinutes.toFloat(),
                        color = ramp[1],
                        icon = Icons.Filled.Favorite,
                    ),
                    StatPillBarEntry(
                        label = stringResource(R.string.stats_detail_horizon_6m),
                        valueText = formatMinutesShort(projections.halfYearLifeMinutes, context),
                        value = projections.halfYearLifeMinutes.toFloat(),
                        color = ramp[2],
                        icon = Icons.Filled.Favorite,
                    ),
                    StatPillBarEntry(
                        label = stringResource(R.string.stats_detail_horizon_1y),
                        valueText = formatMinutesShort(projections.yearLifeMinutes, context),
                        value = projections.yearLifeMinutes.toFloat(),
                        color = ramp[3],
                        highlighted = true,
                        icon = Icons.Filled.Favorite,
                    ),
                ),
                emptyText = stringResource(R.string.stats_no_data_desc),
            )
        }

        if (!isSmokeFreeMode && (savingsData.streakLifeMinutesSaved > 0 || savingsData.resistedLifeMinutes > 0)) {
            item(key = "life_breakdown") {
                StatSegmentedRatioCard(
                    title = stringResource(R.string.stats_detail_savings_breakdown_title),
                    icon = Icons.Filled.PieChart,
                    headerTint = MaterialTheme.colorScheme.tertiary,
                    segments = listOf(
                        StatRatioSegment(
                            label = stringResource(R.string.stats_detail_from_reduction),
                            valueText = formatMinutesShort(savingsData.streakLifeMinutesSaved, context),
                            value = savingsData.streakLifeMinutesSaved.toFloat(),
                            color = MaterialTheme.colorScheme.tertiary,
                        ),
                        StatRatioSegment(
                            label = stringResource(R.string.stats_detail_from_resisted),
                            valueText = formatMinutesShort(savingsData.resistedLifeMinutes, context),
                            value = savingsData.resistedLifeMinutes.toFloat(),
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    ),
                )
            }
        }

        item(key = "life_about") {
            SheetHint(stringResource(R.string.stats_sheet_life_fact_desc))
        }
    }
}

@PreviewLightDark
@Composable
private fun LifeReclaimedDetailScreenPreview() {
    AppTheme {
        val sampleSavings = SavingsData(
            currentStreakDays = 14,
            streakCigarettesSaved = 210,
            streakLifeMinutesSaved = 2310,
            resistedCount = 35,
            resistedLifeMinutes = 385,
            totalLifeMinutes = 2695,
            totalAvoidedCigarettes = 245,
        )
        LifeReclaimedDetailScreen(
            savingsData = sampleSavings,
            projections = StatDetailAnalyticsCalculator.calculateProjections(
                moneySaved = 2450f,
                lifeMinutesSaved = 2695,
                packPrice = 200f,
                packSize = 20,
                dailyAvg = 2f,
                dailyLimit = 15,
                baselineDailyAvg = 15,
                trackingDays = 30,
                savingsGoalAmount = 0f,
            ),
            isSmokeFreeMode = false,
            onBack = {},
        )
    }
}
