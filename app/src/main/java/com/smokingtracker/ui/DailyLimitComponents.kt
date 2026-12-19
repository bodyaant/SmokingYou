package com.smokingtracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DailyLimitCounterCard(
    limitValue: Int,
    onLimitChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    vibrationEnabled: Boolean = LocalVibrationEnabled.current,
    haptic: HapticFeedback = LocalHapticFeedback.current,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = stringResource(R.string.home_daily_limit),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(
                    onClick = {
                        if (limitValue > TaperingCalculator.MIN_DAILY_LIMIT) {
                            onLimitChanged(limitValue - 1)
                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                        }
                    },
                    enabled = limitValue > TaperingCalculator.MIN_DAILY_LIMIT,
                    modifier = Modifier.size(48.dp),
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = stringResource(R.string.btn_decrease),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = Spacing.sm),
                ) {
                    Text(
                        text = limitValue.toString(),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.daily_limit_cigs_per_day),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                FilledTonalIconButton(
                    onClick = {
                        if (limitValue < TaperingCalculator.MAX_DAILY_LIMIT) {
                            onLimitChanged(limitValue + 1)
                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                        }
                    },
                    enabled = limitValue < TaperingCalculator.MAX_DAILY_LIMIT,
                    modifier = Modifier.size(48.dp),
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.btn_increase),
                    )
                }
            }

            Slider(
                value = limitValue.toFloat().coerceIn(
                    TaperingCalculator.MIN_DAILY_LIMIT.toFloat(),
                    TaperingCalculator.MAX_DAILY_LIMIT.toFloat(),
                ),
                onValueChange = {
                    val rounded = it.roundToInt().coerceIn(
                        TaperingCalculator.MIN_DAILY_LIMIT,
                        TaperingCalculator.MAX_DAILY_LIMIT,
                    )
                    if (rounded != limitValue) {
                        onLimitChanged(rounded)
                        HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                    }
                },
                valueRange = TaperingCalculator.MIN_DAILY_LIMIT.toFloat()..TaperingCalculator.MAX_DAILY_LIMIT.toFloat(),
                modifier = Modifier.fillMaxWidth(),
            )

            SegmentedSelector(
                options = TaperingCalculator.PRESET_LIMITS,
                selected = limitValue,
                onSelect = onLimitChanged,
                label = { it.toString() },
                vibrationEnabled = vibrationEnabled,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TaperingIntervalSelector(
    taperingInterval: Int,
    onIntervalChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    vibrationEnabled: Boolean = LocalVibrationEnabled.current,
    haptic: HapticFeedback = LocalHapticFeedback.current,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = stringResource(R.string.tapering_plan_pace_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(
                    onClick = {
                        if (taperingInterval > TaperingCalculator.MIN_INTERVAL_DAYS) {
                            onIntervalChanged(taperingInterval - 1)
                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                        }
                    },
                    enabled = taperingInterval > TaperingCalculator.MIN_INTERVAL_DAYS,
                    modifier = Modifier.size(48.dp),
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
                        text = stringResource(R.string.tapering_plan_pace_days, taperingInterval),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                    )
                }

                FilledTonalIconButton(
                    onClick = {
                        if (taperingInterval < TaperingCalculator.MAX_INTERVAL_DAYS) {
                            onIntervalChanged(taperingInterval + 1)
                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                        }
                    },
                    enabled = taperingInterval < TaperingCalculator.MAX_INTERVAL_DAYS,
                    modifier = Modifier.size(48.dp),
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.btn_increase),
                    )
                }
            }

            Slider(
                value = taperingInterval.toFloat().coerceIn(
                    TaperingCalculator.MIN_INTERVAL_DAYS.toFloat(),
                    TaperingCalculator.MAX_INTERVAL_DAYS.toFloat(),
                ),
                onValueChange = {
                    val rounded = it.roundToInt().coerceIn(
                        TaperingCalculator.MIN_INTERVAL_DAYS,
                        TaperingCalculator.MAX_INTERVAL_DAYS,
                    )
                    if (rounded != taperingInterval) {
                        onIntervalChanged(rounded)
                        HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                    }
                },
                valueRange = TaperingCalculator.MIN_INTERVAL_DAYS.toFloat()..TaperingCalculator.MAX_INTERVAL_DAYS.toFloat(),
                modifier = Modifier.fillMaxWidth(),
            )

            // A slider value between presets leaves no segment checked.
            SegmentedSelector(
                options = TaperingCalculator.PRESET_INTERVALS,
                selected = taperingInterval,
                onSelect = onIntervalChanged,
                label = { stringResource(R.string.tapering_plan_pace_days, it) },
                vibrationEnabled = vibrationEnabled,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun DailyLimitCounterCardPreview() {
    AppTheme {
        DailyLimitCounterCard(
            limitValue = 15,
            onLimitChanged = {},
            vibrationEnabled = false,
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}

@PreviewLightDark
@Composable
private fun TaperingIntervalSelectorPreview() {
    AppTheme {
        TaperingIntervalSelector(
            taperingInterval = 6,
            onIntervalChanged = {},
            vibrationEnabled = false,
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}
