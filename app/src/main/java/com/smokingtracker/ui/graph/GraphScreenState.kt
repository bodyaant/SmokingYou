package com.smokingtracker.ui.graph

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.ui.components.charts.ChartViewStyle
import com.smokingtracker.ui.graph.models.ChartPeriod
import com.smokingtracker.ui.graph.models.GraphControlsState
import com.smokingtracker.ui.graph.models.GraphOverlayState
import com.smokingtracker.ui.graph.models.GraphPeriodCalculator
import com.smokingtracker.ui.statistics.models.GraphScrollRequest
import java.time.ZoneId

@Stable
internal class GraphScreenState(
    private val controlsState: MutableState<GraphControlsState>,
    private val overlayState: MutableState<GraphOverlayState>,
    private val clockTickState: MutableIntState,
) {
    private var wasPaused: Boolean = false

    val controls: GraphControlsState
        get() = controlsState.value

    val overlay: GraphOverlayState
        get() = overlayState.value

    val clockTick: Int
        get() = clockTickState.intValue

    fun onResume() {
        if (wasPaused) {
            wasPaused = false
            clockTickState.intValue++
        }
    }

    fun onPause() {
        wasPaused = true
    }

    fun onMinuteTick() {
        clockTickState.intValue++
    }

    fun selectPeriod(period: ChartPeriod) {
        controlsState.value = controls.copy(
            selectedPeriod = period,
            selectedIndex = null,
        )
    }

    fun shiftCurrentPeriod(delta: Int, zoneId: ZoneId = ZoneId.systemDefault()) {
        val current = controls
        val shiftedMillis = GraphPeriodCalculator.shiftPeriodDateMillis(
            period = current.selectedPeriod,
            currentMillis = current.dateMillisFor(current.selectedPeriod),
            delta = delta,
            zoneId = zoneId,
        )
        controlsState.value = current
            .withDateFor(current.selectedPeriod, shiftedMillis)
            .copy(selectedIndex = null)
    }

    fun jumpToToday(nowMillis: Long = System.currentTimeMillis()) {
        val current = controls
        controlsState.value = current
            .withDateFor(current.selectedPeriod, nowMillis)
            .copy(selectedIndex = null)
    }

    fun selectIndex(index: Int?) {
        controlsState.value = controls.copy(selectedIndex = index)
    }

    fun selectChartStyle(style: ChartViewStyle) {
        controlsState.value = if (style == ChartViewStyle.CALENDAR) {
            controls.copy(
                selectedIndex = null,
                isCalendarMode = true,
            )
        } else {
            controls.copy(
                selectedIndex = null,
                isCalendarMode = false,
                preferredChartStyle = style,
            )
        }
    }

    fun applyScrollRequest(request: GraphScrollRequest) {
        val targetPeriod = GraphPeriodCalculator.resolvePeriodFromScrollTarget(request.target)
        var updated = controls.copy(selectedIndex = null)
        if (targetPeriod != null) {
            updated = updated.copy(selectedPeriod = targetPeriod)
            val targetDate = request.targetDateMillis
            if (targetDate != null && targetDate > 0L) {
                updated = updated.withDateFor(targetPeriod, targetDate)
            }
        }
        controlsState.value = updated
    }

    fun openDatePicker() {
        overlayState.value = GraphOverlayState.DatePicker(controls.selectedPeriod)
    }

    fun onDatePicked(period: ChartPeriod, utcPickerMillis: Long) {
        val resolvedMillis = resolveQuitTimestampFromPickerMillis(
            utcPickerMillis = utcPickerMillis,
            preserveNowIfToday = true,
        )
        controlsState.value = controls
            .withDateFor(period, resolvedMillis)
            .copy(selectedIndex = null)
    }

    fun openWeeklyComparison() {
        overlayState.value = GraphOverlayState.WeeklyComparison
    }

    fun openPeakHours() {
        overlayState.value = GraphOverlayState.PeakHours
    }

    fun openSupport() {
        overlayState.value = GraphOverlayState.Support
    }

    fun dismissOverlay() {
        overlayState.value = GraphOverlayState.None
    }
}

@Composable
internal fun rememberGraphScreenState(): GraphScreenState {
    val controlsState = rememberSaveable(stateSaver = GraphControlsState.Saver) {
        androidx.compose.runtime.mutableStateOf(GraphControlsState.initial())
    }
    val overlayState = rememberSaveable(stateSaver = GraphOverlayState.Saver) {
        androidx.compose.runtime.mutableStateOf<GraphOverlayState>(GraphOverlayState.None)
    }
    val clockTickState = remember { mutableIntStateOf(0) }
    return remember(controlsState, overlayState, clockTickState) {
        GraphScreenState(
            controlsState = controlsState,
            overlayState = overlayState,
            clockTickState = clockTickState,
        )
    }
}
