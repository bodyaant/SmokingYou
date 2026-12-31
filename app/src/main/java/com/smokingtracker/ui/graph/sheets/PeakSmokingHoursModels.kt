package com.smokingtracker.ui.graph.sheets

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.smokingtracker.StatisticsManager
import kotlin.math.roundToInt

internal const val PEAK_HOURS_PER_DAY = 24
internal const val PEAK_HOURS_PER_QUADRANT = 6
internal const val PEAK_HOURS_MIN_BAR_FRACTION = 0.04f
internal const val PEAK_HOURS_MIN_NONZERO_BAR_FRACTION = 0.08f

data class QuadPart(
    val index: Int,
    val title: String,
    val hours: String,
    val count: Int,
    val icon: ImageVector,
    val color: Color,
)

@Immutable
internal data class PeakHoursSelection(
    val selectedHour: Int? = null,
    val selectedQuadrant: Int? = null,
) {
    companion object {
        val Saver: Saver<PeakHoursSelection, Any> = listSaver<PeakHoursSelection, Any>(
            save = { state ->
                listOf(
                    state.selectedHour ?: -1,
                    state.selectedQuadrant ?: -1,
                )
            },
            restore = { saved ->
                if (saved.size < 2) {
                    PeakHoursSelection()
                } else {
                    val rawHour = saved[0] as? Int
                    val rawQuadrant = saved[1] as? Int
                    PeakHoursSelection(
                        selectedHour = rawHour?.takeIf { it in 0 until PEAK_HOURS_PER_DAY },
                        selectedQuadrant = rawQuadrant?.takeIf { it in 0..3 },
                    )
                }
            },
        )
    }
}

@Immutable
internal sealed interface PeakHoursSummary {
    data class SelectedHour(val hour: Int, val count: Int) : PeakHoursSummary
    data class SelectedQuadrant(val quadrantIndex: Int, val count: Int, val percent: Int) : PeakHoursSummary
    data class OverallPeak(
        val peakPeriod: StatisticsManager.DayPeriod,
        val peakPeriodPercent: Int,
    ) : PeakHoursSummary
    data object NoData : PeakHoursSummary
}

@Immutable
internal data class PeakHoursQuadrantSummary(
    val index: Int,
    val count: Int,
    val percent: Int,
)

@Immutable
internal data class PeakHoursScrubResult(
    val selection: PeakHoursSelection,
    val hourChanged: Boolean,
)

internal object PeakHoursLogic {

    fun totalCount(distribution: StatisticsManager.HourlyDistributionData): Int =
        distribution.nightCount +
            distribution.morningCount +
            distribution.afternoonCount +
            distribution.eveningCount

    fun maxHourlyCount(distribution: StatisticsManager.HourlyDistributionData): Int =
        distribution.hourlyCounts.maxOrNull()?.coerceAtLeast(1) ?: 1

    fun quadrantCount(
        distribution: StatisticsManager.HourlyDistributionData,
        quadrantIndex: Int,
    ): Int = when (quadrantIndex) {
        0 -> distribution.nightCount
        1 -> distribution.morningCount
        2 -> distribution.afternoonCount
        3 -> distribution.eveningCount
        else -> 0
    }

    fun quadrantPercent(
        distribution: StatisticsManager.HourlyDistributionData,
        quadrantIndex: Int,
    ): Int {
        val rawTotal = totalCount(distribution)
        if (rawTotal <= 0) return 0
        return ((quadrantCount(distribution, quadrantIndex).toFloat() / rawTotal) * 100f).roundToInt()
    }

    fun buildQuadrants(
        distribution: StatisticsManager.HourlyDistributionData,
    ): List<PeakHoursQuadrantSummary> = (0..3).map { index ->
        PeakHoursQuadrantSummary(
            index = index,
            count = quadrantCount(distribution, index),
            percent = quadrantPercent(distribution, index),
        )
    }

    fun isHourInQuadrant(hour: Int, quadrantIndex: Int): Boolean =
        quadrantIndex in 0..3 &&
            hour in (quadrantIndex * PEAK_HOURS_PER_QUADRANT until (quadrantIndex + 1) * PEAK_HOURS_PER_QUADRANT)

    fun toggleQuadrant(
        current: PeakHoursSelection,
        quadrantIndex: Int,
    ): PeakHoursSelection {
        if (quadrantIndex !in 0..3) return current
        val nextQuadrant = if (current.selectedQuadrant == quadrantIndex) null else quadrantIndex
        val nextHour = if (
            nextQuadrant != null &&
            current.selectedHour != null &&
            !isHourInQuadrant(current.selectedHour, nextQuadrant)
        ) {
            null
        } else {
            current.selectedHour
        }
        return PeakHoursSelection(selectedHour = nextHour, selectedQuadrant = nextQuadrant)
    }

    fun toggleHour(
        current: PeakHoursSelection,
        hour: Int,
    ): PeakHoursSelection {
        if (hour !in 0 until PEAK_HOURS_PER_DAY) return current
        val nextHour = if (current.selectedHour == hour) null else hour
        val nextQuadrant = if (
            nextHour != null &&
            current.selectedQuadrant != null &&
            !isHourInQuadrant(nextHour, current.selectedQuadrant)
        ) {
            null
        } else {
            current.selectedQuadrant
        }
        return PeakHoursSelection(selectedHour = nextHour, selectedQuadrant = nextQuadrant)
    }

    fun scrubToHour(
        current: PeakHoursSelection,
        hour: Int,
    ): PeakHoursScrubResult {
        if (hour !in 0 until PEAK_HOURS_PER_DAY) {
            return PeakHoursScrubResult(selection = current, hourChanged = false)
        }
        val nextQuadrant = if (
            current.selectedQuadrant != null &&
            !isHourInQuadrant(hour, current.selectedQuadrant)
        ) {
            null
        } else {
            current.selectedQuadrant
        }
        val hourChanged = current.selectedHour != hour
        return PeakHoursScrubResult(
            selection = PeakHoursSelection(
                selectedHour = hour,
                selectedQuadrant = nextQuadrant,
            ),
            hourChanged = hourChanged,
        )
    }

    fun resolveHourIndexForX(
        x: Float,
        widthPx: Float,
        hourCount: Int = PEAK_HOURS_PER_DAY,
    ): Int? {
        if (!x.isFinite() || !widthPx.isFinite() || widthPx <= 0f || hourCount <= 0) return null
        val maxHour = hourCount.coerceAtMost(PEAK_HOURS_PER_DAY) - 1
        return ((x / widthPx) * PEAK_HOURS_PER_DAY)
            .toInt()
            .coerceIn(0, maxHour)
    }

    fun resolveSummary(
        distribution: StatisticsManager.HourlyDistributionData,
        selection: PeakHoursSelection,
    ): PeakHoursSummary {
        val selectedHour = selection.selectedHour
        if (selectedHour != null && selectedHour in distribution.hourlyCounts.indices) {
            return PeakHoursSummary.SelectedHour(
                hour = selectedHour,
                count = distribution.hourlyCounts[selectedHour],
            )
        }
        val selectedQuadrant = selection.selectedQuadrant
        if (selectedQuadrant != null && selectedQuadrant in 0..3) {
            return PeakHoursSummary.SelectedQuadrant(
                quadrantIndex = selectedQuadrant,
                count = quadrantCount(distribution, selectedQuadrant),
                percent = quadrantPercent(distribution, selectedQuadrant),
            )
        }
        val rawTotal = totalCount(distribution)
        val peakPeriod = distribution.peakPeriod
        return if (rawTotal == 0 || peakPeriod == null) {
            PeakHoursSummary.NoData
        } else {
            PeakHoursSummary.OverallPeak(
                peakPeriod = peakPeriod,
                peakPeriodPercent = distribution.peakPeriodPercent,
            )
        }
    }

    fun computeBarTargetFraction(count: Int, maxHourlyCount: Int): Float =
        if (count <= 0) {
            PEAK_HOURS_MIN_BAR_FRACTION
        } else {
            (count.toFloat() / maxHourlyCount.coerceAtLeast(1))
                .coerceIn(PEAK_HOURS_MIN_NONZERO_BAR_FRACTION, 1.0f)
        }
}
