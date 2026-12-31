package com.smokingtracker.ui.graph.sheets

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.ui.components.charts.rememberChartColorPalette
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeakSmokingHoursBottomSheet(
    distribution: StatisticsManager.HourlyDistributionData,
    vibrationEnabled: Boolean,
    onDismissRequest: () -> Unit,
    isSmokeFreeMode: Boolean = false,
) {
    val chartPalette = rememberChartColorPalette()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    var selection by rememberSaveable(stateSaver = PeakHoursSelection.Saver) {
        mutableStateOf(PeakHoursSelection())
    }
    val summary = remember(distribution, selection) {
        PeakHoursLogic.resolveSummary(distribution, selection)
    }

    AppBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(if (isSmokeFreeMode) R.string.peak_craving_hours_title else R.string.peak_hours_title),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    text = stringResource(R.string.trigger_period_all),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                )
            }

            PeakHoursSummaryBanner(
                summary = summary,
                chartPalette = chartPalette,
                is24Hour = is24Hour,
                isSmokeFreeMode = isSmokeFreeMode,
            )

            PeakHoursQuadrantRow(
                distribution = distribution,
                selectedQuadrant = selection.selectedQuadrant,
                chartPalette = chartPalette,
                onQuadrantClick = { quadrantIndex ->
                    HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                    selection = PeakHoursLogic.toggleQuadrant(selection, quadrantIndex)
                },
            )

            PeakHoursHourlyChart(
                distribution = distribution,
                selection = selection,
                chartPalette = chartPalette,
                is24Hour = is24Hour,
                onScrubHour = { hour ->
                    val result = PeakHoursLogic.scrubToHour(selection, hour)
                    selection = result.selection
                    if (result.hourChanged) {
                        HapticFeedbackHelper.performLightTick(vibrationEnabled, haptic)
                    }
                },
                onTapHour = { hour ->
                    selection = PeakHoursLogic.toggleHour(selection, hour)
                    HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                },
            )
        }
    }
}
