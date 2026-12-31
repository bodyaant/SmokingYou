package com.smokingtracker.ui.statistics.detail

import kotlin.math.roundToInt
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.SavingsData
import com.smokingtracker.domain.statistics.SavingsProjectionAnalytics
import com.smokingtracker.domain.statistics.StatDetailAnalyticsCalculator
import com.smokingtracker.ui.components.MoneySavedSupportBanner
import com.smokingtracker.ui.components.SupportBottomSheet
import com.smokingtracker.ui.designsystem.AppLinearWavyProgressIndicator
import com.smokingtracker.ui.designsystem.AppTopBarIconButton
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.statistics.dialogs.SavingsGoalDialog
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MoneySavedDetailScreen(
    savingsData: SavingsData,
    projections: SavingsProjectionAnalytics,
    currencySymbol: String,
    savingsGoalTitle: String,
    savingsGoalAmount: Float,
    isSmokeFreeMode: Boolean,
    vibrationEnabled: Boolean,
    onSaveSavingsGoal: (String, Float) -> Unit,
    onSupportEngaged: () -> Unit = {},
    onBack: () -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    var showGoalDialog by rememberSaveable { mutableStateOf(false) }
    var showSupportSheet by rememberSaveable { mutableStateOf(false) }

    val hasGoal = savingsGoalAmount > 0f && savingsGoalTitle.isNotBlank()
    val goalProgress = if (savingsGoalAmount > 0f) {
        (savingsData.totalMoneySaved / savingsGoalAmount).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedGoalProgress by animateFloatAsState(
        targetValue = goalProgress,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "moneyGoalProgress",
    )
    val goalPercent = (goalProgress * 100f).roundToInt()

    val formattedSaved = remember(savingsData.totalMoneySaved, currencySymbol, locale) {
        com.smokingtracker.util.CurrencyFormatter.formatMoney(savingsData.totalMoneySaved, currencySymbol, locale, decimals = 2)
    }
    val dailyPaceBadge = if (projections.dailyMoneyRate > 0.01f) {
        stringResource(
            R.string.stats_detail_daily_pace,
            com.smokingtracker.util.CurrencyFormatter.formatMoney(projections.dailyMoneyRate, currencySymbol, locale, decimals = 1),
        )
    } else {
        null
    }

    StatDetailScaffold(
        title = stringResource(R.string.stats_sheet_money_title),
        onBack = onBack,
        actions = {
            AppTopBarIconButton(
                onClick = { showGoalDialog = true },
                icon = Icons.Filled.Flag,
                contentDescription = stringResource(
                    if (hasGoal) R.string.stats_detail_goal_edit_btn else R.string.stats_detail_goal_set_btn,
                ),
            )
        },
    ) {
        item(key = "money_hero") {
            StatHeroCard(
                value = formattedSaved,
                label = stringResource(R.string.stats_sheet_money_current),
                icon = Icons.Filled.AttachMoney,
                badgeText = dailyPaceBadge,
                accentColor = MaterialTheme.colorScheme.secondary,
                accentContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                onAccentContainerColor = MaterialTheme.colorScheme.onSecondaryContainer,
                iconShape = MaterialShapes.Burst.toShape(),
            )
        }

        item(key = "money_goal") {
            StatDetailCard {
                StatDetailCardHeader(
                    title = stringResource(R.string.stats_financial_goal_title),
                    icon = Icons.Filled.Flag,
                    tint = MaterialTheme.colorScheme.secondary,
                    trailing = if (hasGoal) {
                        {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = "$goalPercent%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                                )
                            }
                        }
                    } else null,
                )

                if (hasGoal) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text(
                            text = savingsGoalTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        AppLinearWavyProgressIndicator(
                            progress = { animatedGoalProgress },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (savingsData.totalMoneySaved >= savingsGoalAmount) {
                                    stringResource(R.string.stats_goal_reached)
                                } else {
                                    val remaining = (savingsGoalAmount - savingsData.totalMoneySaved).coerceAtLeast(0f)
                                    stringResource(
                                        R.string.stats_goal_remaining_format,
                                        com.smokingtracker.util.CurrencyFormatter.formatMoney(
                                            amount = remaining,
                                            symbol = currencySymbol,
                                            locale = locale,
                                            decimals = if (remaining < 10f) 2 else 0,
                                        ),
                                    )
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (savingsData.totalMoneySaved >= savingsGoalAmount) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = com.smokingtracker.util.CurrencyFormatter.formatMoney(
                                    amount = savingsGoalAmount,
                                    symbol = currencySymbol,
                                    locale = locale,
                                    decimals = 2,
                                    trimZeroDecimals = true,
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        projections.estimatedDaysToGoal?.let { daysLeft ->
                            Text(
                                text = stringResource(
                                    R.string.stats_detail_goal_eta,
                                    pluralStringResource(R.plurals.stats_days_plural, daysLeft, daysLeft),
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }

                        FilledTonalButton(
                            onClick = { showGoalDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(ButtonDefaults.IconSize),
                            )
                            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                            Text(stringResource(R.string.stats_detail_goal_edit_btn))
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.stats_financial_goal_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { showGoalDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.stats_detail_goal_set_btn))
                    }
                }
            }
        }

        item(key = "money_forecast") {
            val secondary = MaterialTheme.colorScheme.secondary
            val ramp = statBarRamp(MaterialTheme.colorScheme.secondaryContainer, secondary, 4)
            StatPillBarChartCard(
                title = stringResource(R.string.stats_sheet_money_projections_title),
                icon = Icons.Filled.BarChart,
                headerTint = secondary,
                bars = listOf(
                    StatPillBarEntry(
                        label = stringResource(R.string.stats_detail_horizon_1m),
                        valueText = formatCompactCurrency(projections.monthMoney, currencySymbol, locale),
                        value = projections.monthMoney,
                        color = ramp[0],
                        icon = Icons.Filled.Savings,
                    ),
                    StatPillBarEntry(
                        label = stringResource(R.string.stats_detail_horizon_3m),
                        valueText = formatCompactCurrency(projections.quarterMoney, currencySymbol, locale),
                        value = projections.quarterMoney,
                        color = ramp[1],
                        icon = Icons.Filled.Savings,
                    ),
                    StatPillBarEntry(
                        label = stringResource(R.string.stats_detail_horizon_6m),
                        valueText = formatCompactCurrency(projections.halfYearMoney, currencySymbol, locale),
                        value = projections.halfYearMoney,
                        color = ramp[2],
                        icon = Icons.Filled.Savings,
                    ),
                    StatPillBarEntry(
                        label = stringResource(R.string.stats_detail_horizon_1y),
                        valueText = formatCompactCurrency(projections.yearMoney, currencySymbol, locale),
                        value = projections.yearMoney,
                        color = ramp[3],
                        highlighted = true,
                        icon = Icons.Filled.Savings,
                    ),
                ),
                emptyText = stringResource(R.string.stats_no_data_desc),
            )
        }

        if (!isSmokeFreeMode && (savingsData.streakMoneySaved > 0f || savingsData.resistedMoneySaved > 0f)) {
            item(key = "money_breakdown") {
                StatSegmentedRatioCard(
                    title = stringResource(R.string.stats_detail_savings_breakdown_title),
                    icon = Icons.Filled.PieChart,
                    headerTint = MaterialTheme.colorScheme.secondary,
                    segments = listOf(
                        StatRatioSegment(
                            label = stringResource(R.string.stats_detail_from_reduction),
                            valueText = com.smokingtracker.util.CurrencyFormatter.formatMoney(savingsData.streakMoneySaved, currencySymbol, locale, decimals = 0),
                            value = savingsData.streakMoneySaved,
                            color = MaterialTheme.colorScheme.secondary,
                        ),
                        StatRatioSegment(
                            label = stringResource(R.string.stats_detail_from_resisted),
                            valueText = com.smokingtracker.util.CurrencyFormatter.formatMoney(savingsData.resistedMoneySaved, currencySymbol, locale, decimals = 0),
                            value = savingsData.resistedMoneySaved,
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    ),
                )
            }
        }

        if (savingsData.totalMoneySaved > 0f) {
            item(key = "money_support") {
                MoneySavedSupportBanner(
                    moneySavedFormatted = formattedSaved,
                    onTreatClick = { showSupportSheet = true },
                )
            }
        }

        item(key = "money_about") {
            SheetHint(stringResource(R.string.stats_sheet_money_tip_desc))
        }
    }

    if (showGoalDialog) {
        SavingsGoalDialog(
            savingsGoalTitle = savingsGoalTitle,
            savingsGoalAmount = savingsGoalAmount,
            currencySymbol = currencySymbol,
            currentSaved = savingsData.totalMoneySaved,
            onSaveGoal = onSaveSavingsGoal,
            onDismissRequest = { showGoalDialog = false },
        )
    }

    if (showSupportSheet) {
        SupportBottomSheet(
            onDismissRequest = { showSupportSheet = false },
            vibrationEnabled = vibrationEnabled,
            onSupportEngaged = onSupportEngaged,
        )
    }
}

private fun formatCompactCurrency(amount: Float, symbol: String, locale: Locale): String =
    com.smokingtracker.util.CurrencyFormatter.formatCompactMoney(amount, symbol, locale)

@PreviewLightDark
@Composable
private fun MoneySavedDetailScreenPreview() {
    AppTheme {
        val sampleSavings = SavingsData(
            currentStreakDays = 14,
            streakCigarettesSaved = 210,
            streakMoneySaved = 2100f,
            resistedCount = 35,
            resistedMoneySaved = 350f,
            totalMoneySaved = 2450f,
            totalLifeMinutes = 2695,
            totalAvoidedCigarettes = 245,
        )
        MoneySavedDetailScreen(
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
                savingsGoalAmount = 15000f,
            ),
            currencySymbol = "₽",
            savingsGoalTitle = "Weekend trip",
            savingsGoalAmount = 15000f,
            isSmokeFreeMode = false,
            vibrationEnabled = true,
            onSaveSavingsGoal = { _, _ -> },
            onBack = {},
        )
    }
}
