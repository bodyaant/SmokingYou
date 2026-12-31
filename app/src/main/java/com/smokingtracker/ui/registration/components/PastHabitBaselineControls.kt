package com.smokingtracker.ui.registration.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.registration.BASELINE_AVG_PRESETS
import com.smokingtracker.ui.registration.BASELINE_YEARS_PRESETS
import com.smokingtracker.ui.registration.MAX_BASELINE_AVG
import com.smokingtracker.ui.registration.MAX_BASELINE_YEARS
import com.smokingtracker.ui.registration.MIN_BASELINE_AVG
import com.smokingtracker.ui.registration.MIN_BASELINE_YEARS
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing
import kotlin.math.roundToInt

@Composable
internal fun PastHabitBaselineControls(
    dailyAvg: Int,
    onDailyAvgChange: (Int) -> Unit,
    yearsSmoked: Int,
    onYearsSmokedChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        BaselineDailyAverageCard(
            dailyAvg = dailyAvg,
            onDailyAvgChange = onDailyAvgChange,
        )
        BaselineYearsCard(
            yearsSmoked = yearsSmoked,
            onYearsSmokedChange = onYearsSmokedChange,
        )
        BaselinePackYearsRow(
            dailyAvg = dailyAvg,
            yearsSmoked = yearsSmoked,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BaselineDailyAverageCard(
    dailyAvg: Int,
    onDailyAvgChange: (Int) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.largeIncreased,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.baseline_daily_label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(
                    onClick = {
                        if (dailyAvg > MIN_BASELINE_AVG) {
                            onDailyAvgChange(dailyAvg - 1)
                        }
                    },
                    enabled = dailyAvg > MIN_BASELINE_AVG,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = stringResource(R.string.btn_decrease),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = Spacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.history_daily_avg_unit, dailyAvg),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                    )
                }

                FilledTonalIconButton(
                    onClick = {
                        if (dailyAvg < MAX_BASELINE_AVG) {
                            onDailyAvgChange(dailyAvg + 1)
                        }
                    },
                    enabled = dailyAvg < MAX_BASELINE_AVG,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.btn_increase),
                    )
                }
            }

            SegmentedSelector(
                options = BASELINE_AVG_PRESETS,
                selected = dailyAvg,
                onSelect = onDailyAvgChange,
                label = { it.toString() },
            )
        }
    }
}

@Composable
private fun BaselineYearsCard(
    yearsSmoked: Int,
    onYearsSmokedChange: (Int) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.largeIncreased,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.onboarding_baseline_years_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.baseline_years_plural, yearsSmoked, yearsSmoked),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                    )
                }
            }

            Slider(
                value = yearsSmoked.toFloat().coerceIn(MIN_BASELINE_YEARS.toFloat(), MAX_BASELINE_YEARS.toFloat()),
                onValueChange = { value ->
                    val next = value.roundToInt().coerceIn(MIN_BASELINE_YEARS, MAX_BASELINE_YEARS)
                    if (next != yearsSmoked) {
                        onYearsSmokedChange(next)
                        HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                    }
                },
                valueRange = MIN_BASELINE_YEARS.toFloat()..MAX_BASELINE_YEARS.toFloat(),
            )

            SegmentedSelector(
                options = BASELINE_YEARS_PRESETS,
                selected = yearsSmoked,
                onSelect = onYearsSmokedChange,
                label = { it.toString() },
            )
        }
    }
}

@Composable
private fun BaselinePackYearsRow(
    dailyAvg: Int,
    yearsSmoked: Int,
) {
    val packYears = (dailyAvg / 20f) * yearsSmoked
    Surface(
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.baseline_pack_years_title),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
            Text(
                text = stringResource(R.string.baseline_pack_years_value, packYears),
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}
