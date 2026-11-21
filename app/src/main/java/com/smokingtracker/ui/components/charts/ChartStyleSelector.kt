package com.smokingtracker.ui.components.charts

import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.SegmentedSelector

@Composable
fun ChartStyleSelector(
    selectedStyle: ChartViewStyle,
    onStyleSelected: (ChartViewStyle) -> Unit,
    modifier: Modifier = Modifier,
    showCalendarOption: Boolean = false,
    vibrationEnabled: Boolean = true
) {
    val options = if (showCalendarOption) ChartViewStyle.entries else listOf(ChartViewStyle.BARS, ChartViewStyle.LINE)
    SegmentedSelector(
        options = options,
        // Calendar style stays selected in state when hidden; show Bars as before.
        selected = if (selectedStyle in options) selectedStyle else ChartViewStyle.BARS,
        onSelect = onStyleSelected,
        label = {
            stringResource(
                when (it) {
                    ChartViewStyle.BARS -> R.string.chart_view_bars
                    ChartViewStyle.LINE -> R.string.chart_view_line
                    ChartViewStyle.CALENDAR -> R.string.chart_view_calendar
                }
            )
        },
        icon = {
            when (it) {
                ChartViewStyle.BARS -> Icons.Filled.BarChart
                ChartViewStyle.LINE -> Icons.AutoMirrored.Filled.TrendingUp
                ChartViewStyle.CALENDAR -> Icons.Filled.CalendarMonth
            }
        },
        iconOnly = true,
        vibrationEnabled = vibrationEnabled,
        modifier = modifier.width(56.dp * options.size),
    )
}
