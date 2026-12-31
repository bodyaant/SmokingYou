package com.smokingtracker.ui.components.triggers.sheets

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.ui.components.charts.rememberChartColorPalette
import com.smokingtracker.ui.components.triggers.getCopingStrategyTip
import com.smokingtracker.ui.components.triggers.models.TriggerTrendData
import com.smokingtracker.ui.components.triggers.resolveTriggerLabel
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TriggerDetailBottomSheet(
    triggerKey: String,
    filteredEntities: List<SmokingEntryEntity>,
    allFilteredTotalCount: Int,
    trend: TriggerTrendData,
    vibrationEnabled: Boolean,
    onDismissRequest: () -> Unit,
    isSmokeFreeMode: Boolean = false,
) {
    val chartPalette = rememberChartColorPalette()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    val triggerName = resolveTriggerLabel(triggerKey)
    val tipResId = remember(triggerKey) { getCopingStrategyTip(triggerKey) }
    val stats = remember(triggerKey, filteredEntities, allFilteredTotalCount) {
        TriggerDetailAnalytics.computeStats(
            triggerKey = triggerKey,
            filteredEntities = filteredEntities,
            allFilteredTotalCount = allFilteredTotalCount,
        )
    }

    var selection by rememberSaveable(stateSaver = TriggerDetailSelection.Saver) {
        mutableStateOf(TriggerDetailSelection())
    }
    val highlight = remember(stats, selection) {
        TriggerDetailAnalytics.resolveHighlight(stats, selection)
    }

    AppBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            TriggerDetailHeader(
                triggerKey = triggerKey,
                triggerName = triggerName,
                triggerCount = stats.triggerCount,
                sharePercent = stats.sharePercent,
                trend = trend,
                isSmokeFreeMode = isSmokeFreeMode,
            )

            TriggerDetailHighlightBanner(
                highlight = highlight,
                chartPalette = chartPalette,
                is24Hour = is24Hour,
                isSmokeFreeMode = isSmokeFreeMode,
            )

            TriggerDetailQuadrantRow(
                stats = stats,
                selectedQuadrant = selection.selectedQuadrant,
                chartPalette = chartPalette,
                onQuadrantClick = { quadrantIndex ->
                    HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                    selection = TriggerDetailAnalytics.toggleQuadrant(selection, quadrantIndex)
                },
            )

            TriggerDetailHourlyChart(
                stats = stats,
                selection = selection,
                chartPalette = chartPalette,
                is24Hour = is24Hour,
                onScrubHour = { hour ->
                    val next = TriggerDetailAnalytics.scrubToHour(selection, hour)
                    if (next != null) {
                        selection = next
                        HapticFeedbackHelper.performLightTick(vibrationEnabled, haptic)
                    }
                },
                onTapHour = { hour ->
                    selection = TriggerDetailAnalytics.toggleHour(selection, hour)
                    HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                },
            )

            TriggerDetailCopingCard(tipResId = tipResId)
        }
    }
}
