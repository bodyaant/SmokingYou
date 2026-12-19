package com.smokingtracker.ui.statistics.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.ui.components.statistics.WhoRecoveryMilestone
import com.smokingtracker.ui.components.statistics.cards.AverageIntervalBentoCard
import com.smokingtracker.ui.components.statistics.cards.LifeReclaimedBentoCard
import com.smokingtracker.ui.components.statistics.cards.MoneySavedBentoCard
import com.smokingtracker.ui.components.statistics.cards.ResistedBentoCard
import com.smokingtracker.ui.components.statistics.cards.StreakBentoCard
import com.smokingtracker.ui.components.statistics.cards.WhoRecoveryBentoCard
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.ui.theme.Spacing

@Composable
fun BaselineBannerCard(
    onOpenBaselineSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.largeIncreased,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoGraph,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.baseline_banner_title),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Text(
                text = stringResource(R.string.baseline_banner_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = onOpenBaselineSettings,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.baseline_banner_button))
            }
        }
    }
}

@Composable
fun SavingsSetupWarningCard(
    onNavigateToSettings: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isSmokeFreeMode: Boolean = false,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(
                        if (isSmokeFreeMode) {
                            R.string.stats_smoke_free_setup_warning
                        } else {
                            R.string.stats_savings_setup_warning
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
            if (onNavigateToSettings != null) {
                Button(
                    onClick = onNavigateToSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(text = stringResource(R.string.stats_go_to_settings))
                }
            }
        }
    }
}

@Composable
fun HealthAndStreakSection(
    currentStreakDays: Int,
    longestStreakDays: Int,
    completedMilestonesCount: Int,
    totalMilestonesCount: Int,
    onStreakClick: () -> Unit,
    onWhoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        StreakBentoCard(
            currentStreakDays = currentStreakDays,
            longestStreakDays = longestStreakDays,
            onClick = onStreakClick,
            modifier = Modifier.weight(1f),
        )
        WhoRecoveryBentoCard(
            completedCount = completedMilestonesCount,
            totalCount = totalMilestonesCount,
            onClick = onWhoClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun SavingsAndLifeSection(
    totalMoneySaved: Float,
    currencySymbol: String,
    savingsGoalTitle: String,
    savingsGoalAmount: Float,
    totalLifeMinutes: Int,
    onMoneyClick: () -> Unit,
    onLifeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        MoneySavedBentoCard(
            moneySaved = totalMoneySaved,
            currencySymbol = currencySymbol,
            savingsGoalTitle = savingsGoalTitle,
            savingsGoalAmount = savingsGoalAmount,
            onClick = onMoneyClick,
            modifier = Modifier.weight(1f),
        )
        LifeReclaimedBentoCard(
            lifeMinutes = totalLifeMinutes,
            onClick = onLifeClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun IntervalsAndResistedSection(
    intervalData: StatisticsManager.SmokingIntervalData,
    resistedCount: Int,
    onIntervalClick: () -> Unit,
    onResistedClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSmokeFreeMode: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        AverageIntervalBentoCard(
            intervalData = intervalData,
            onClick = onIntervalClick,
            isSmokeFreeMode = isSmokeFreeMode,
            modifier = Modifier.weight(1f),
        )
        ResistedBentoCard(
            resistedCount = resistedCount,
            onClick = onResistedClick,
            modifier = Modifier.weight(1f),
        )
    }
}

val DEFAULT_WHO_MILESTONES = com.smokingtracker.domain.statistics.WhoRecoveryCalculator.DEFAULT_MILESTONES

fun getCurrencySymbol(currency: String): String = currencySymbol(currency)
