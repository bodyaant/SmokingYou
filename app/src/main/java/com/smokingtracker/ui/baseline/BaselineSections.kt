package com.smokingtracker.ui.baseline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.BaselinePreviewData
import com.smokingtracker.ui.BaselineRiskStatsCard
import com.smokingtracker.ui.designsystem.AppAlertDialog
import com.smokingtracker.ui.designsystem.AppDatePickerDialog
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BaselineDailyAvgCard(
    formState: BaselineFormState,
    vibrationEnabled: Boolean,
    haptic: HapticFeedback,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = stringResource(R.string.baseline_daily_label),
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
                        if (formState.decrementDailyAvg()) {
                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                        }
                    },
                    enabled = formState.dailyAvg > BaselineFormState.MIN_DAILY_AVG,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(48.dp),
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
                        text = formState.dailyAvg.toString(),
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
                        if (formState.incrementDailyAvg()) {
                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                        }
                    },
                    enabled = formState.dailyAvg < BaselineFormState.MAX_DAILY_AVG,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.btn_increase),
                    )
                }
            }

            Slider(
                value = formState.dailyAvg.toFloat().coerceIn(
                    BaselineFormState.MIN_DAILY_AVG.toFloat(),
                    BaselineFormState.MAX_DAILY_AVG.toFloat(),
                ),
                onValueChange = { value ->
                    if (formState.onDailyAvgSliderChange(value)) {
                        HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                    }
                },
                valueRange = BaselineFormState.MIN_DAILY_AVG.toFloat()..BaselineFormState.MAX_DAILY_AVG.toFloat(),
                modifier = Modifier.fillMaxWidth(),
            )

            SegmentedSelector(
                options = BaselineFormState.DAILY_AVG_PRESETS,
                selected = formState.dailyAvg,
                onSelect = formState::onDailyAvgSelect,
                label = { it.toString() },
                vibrationEnabled = vibrationEnabled,
            )
        }
    }
}

@Composable
internal fun BaselineStartDateCard(
    selectedStartDate: Long,
    selectedPresetYears: Int?,
    preview: BaselinePreviewData,
    locale: Locale,
    vibrationEnabled: Boolean,
    onOpenDatePicker: () -> Unit,
    onSelectPresetYears: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        shape = MaterialTheme.shapes.largeIncreased,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            val durationBadgeText = if (
                BaselineFormState.shouldUseYearsOnlyDurationBadge(preview.yearsInt, preview.monthsInt)
            ) {
                stringResource(R.string.baseline_years_short_format, preview.yearsInt)
            } else {
                stringResource(
                    R.string.baseline_years_months_format,
                    preview.yearsInt,
                    preview.monthsInt,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.baseline_start_date_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Text(
                        text = durationBadgeText,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                    )
                }
            }

            Surface(
                onClick = onOpenDatePicker,
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = LocalizedDateTimeFormatter.formatFullDate(selectedStartDate, locale),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            SegmentedSelector(
                options = BaselineFormState.DURATION_YEAR_PRESETS,
                selected = selectedPresetYears,
                onSelect = onSelectPresetYears,
                label = { stringResource(R.string.baseline_years_short_format, it) },
                vibrationEnabled = vibrationEnabled,
            )
        }
    }
}

@Composable
internal fun BaselinePreviewSection(
    preview: BaselinePreviewData,
    currencySymbol: String,
    locale: Locale,
    hasPackPrice: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionHeader(
            text = stringResource(R.string.baseline_preview_section_title),
            first = true,
        )
        BaselineRiskStatsCard(
            preview = preview,
            currencySymbol = currencySymbol,
            locale = locale,
            hasPackPrice = hasPackPrice,
        )
    }
}

@Composable
internal fun BaselineDialogsHost(
    dialogState: BaselineDialogState,
    selectedStartDate: Long,
    maxAllowedExclusiveMillis: Long,
    vibrationEnabled: Boolean,
    onDatePicked: (Long) -> Unit,
    onConfirmReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (dialogState) {
        BaselineDialogState.None -> Unit
        BaselineDialogState.DatePicker -> {
            AppDatePickerDialog(
                initialDateMillis = selectedStartDate,
                onDateSelected = onDatePicked,
                onDismissRequest = onDismiss,
                maxDateMillis = BaselineFormState.resolveDatePickerMaxDateMillis(maxAllowedExclusiveMillis),
            )
        }
        BaselineDialogState.ResetConfirmation -> {
            AppAlertDialog(
                onDismissRequest = onDismiss,
                title = stringResource(R.string.baseline_reset_dialog_title),
                text = stringResource(R.string.baseline_reset_dialog_desc),
                confirmText = stringResource(R.string.history_reset_button),
                onConfirm = onConfirmReset,
                icon = Icons.Filled.RestartAlt,
                destructive = true,
                vibrationEnabled = vibrationEnabled,
            )
        }
    }
}
