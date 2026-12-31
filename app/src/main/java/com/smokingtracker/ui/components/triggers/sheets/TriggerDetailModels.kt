package com.smokingtracker.ui.components.triggers.sheets

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.ui.components.triggers.canonicalTriggerKey
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

internal const val TRIGGER_DETAIL_HOURS_PER_DAY = 24
internal const val TRIGGER_DETAIL_HOURS_PER_QUADRANT = 6
internal const val TRIGGER_DETAIL_MIN_BAR_FRACTION = 0.04f
internal const val TRIGGER_DETAIL_MIN_NONZERO_BAR_FRACTION = 0.08f

@Immutable
internal data class TriggerDetailStats(
    val triggerCount: Int,
    val sharePercent: Int,
    val hourlyCounts: List<Int>,
    val maxHourlyCount: Int,
    val peakHour: Int,
    val peakHourCount: Int,
    val nightCount: Int,
    val morningCount: Int,
    val afternoonCount: Int,
    val eveningCount: Int,
) {
    fun quadrantCount(quadrantIndex: Int): Int = when (quadrantIndex) {
        0 -> nightCount
        1 -> morningCount
        2 -> afternoonCount
        else -> eveningCount
    }

    fun quadrantSharePercent(quadrantIndex: Int): Int =
        if (triggerCount <= 0) 0 else ((quadrantCount(quadrantIndex).toFloat() / triggerCount) * 100f).roundToInt()
}

@Immutable
internal data class TriggerDetailSelection(
    val selectedHour: Int? = null,
    val selectedQuadrant: Int? = null,
) {
    companion object {
        val Saver: Saver<TriggerDetailSelection, Any> = listSaver(
            save = { state ->
                listOf(
                    state.selectedHour ?: -1,
                    state.selectedQuadrant ?: -1,
                )
            },
            restore = { saved ->
                if (saved.size < 2) {
                    TriggerDetailSelection()
                } else {
                    val rawHour = saved[0]
                    val rawQuadrant = saved[1]
                    TriggerDetailSelection(
                        selectedHour = rawHour.takeIf { it in 0 until TRIGGER_DETAIL_HOURS_PER_DAY },
                        selectedQuadrant = rawQuadrant.takeIf { it in 0..3 },
                    )
                }
            },
        )
    }
}

internal sealed interface TriggerDetailHighlight {
    data class SelectedHour(val hour: Int, val count: Int) : TriggerDetailHighlight
    data class SelectedQuadrant(val quadrantIndex: Int, val count: Int, val percent: Int) : TriggerDetailHighlight
    data class PeakHour(val hour: Int, val count: Int) : TriggerDetailHighlight
    data object NoPeak : TriggerDetailHighlight
}

internal object TriggerDetailAnalytics {

    fun computeStats(
        triggerKey: String,
        filteredEntities: List<SmokingEntryEntity>,
        allFilteredTotalCount: Int,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): TriggerDetailStats {
        val targetNormKey = canonicalTriggerKey(triggerKey).lowercase(Locale.ROOT)
        val hourly = IntArray(TRIGGER_DETAIL_HOURS_PER_DAY)
        val cal = Calendar.getInstance(timeZone)
        var triggerCount = 0

        for (entity in filteredEntities) {
            val raw = entity.trigger ?: continue
            if (canonicalTriggerKey(raw).lowercase(Locale.ROOT) == targetNormKey) {
                triggerCount++
                cal.timeInMillis = entity.timestamp
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                if (hour in 0 until TRIGGER_DETAIL_HOURS_PER_DAY) {
                    hourly[hour]++
                }
            }
        }

        val hourlyCounts = hourly.toList()
        val sharePercent = if (allFilteredTotalCount > 0) {
            ((triggerCount.toFloat() / allFilteredTotalCount) * 100f).roundToInt()
        } else {
            0
        }
        val maxHourlyCount = hourlyCounts.maxOrNull()?.coerceAtLeast(1) ?: 1
        val peakHour = hourlyCounts.indices.maxByOrNull { hourlyCounts[it] } ?: 0
        val peakHourCount = hourlyCounts[peakHour]

        var nightCount = 0
        var morningCount = 0
        var afternoonCount = 0
        var eveningCount = 0
        for (hour in 0 until TRIGGER_DETAIL_HOURS_PER_DAY) {
            when (hour) {
                in 0..5 -> nightCount += hourly[hour]
                in 6..11 -> morningCount += hourly[hour]
                in 12..17 -> afternoonCount += hourly[hour]
                else -> eveningCount += hourly[hour]
            }
        }

        return TriggerDetailStats(
            triggerCount = triggerCount,
            sharePercent = sharePercent,
            hourlyCounts = hourlyCounts,
            maxHourlyCount = maxHourlyCount,
            peakHour = peakHour,
            peakHourCount = peakHourCount,
            nightCount = nightCount,
            morningCount = morningCount,
            afternoonCount = afternoonCount,
            eveningCount = eveningCount,
        )
    }

    fun isHourInQuadrant(hour: Int, quadrantIndex: Int): Boolean =
        quadrantIndex in 0..3 &&
            hour in (quadrantIndex * TRIGGER_DETAIL_HOURS_PER_QUADRANT until (quadrantIndex + 1) * TRIGGER_DETAIL_HOURS_PER_QUADRANT)

    fun toggleQuadrant(current: TriggerDetailSelection, quadrantIndex: Int): TriggerDetailSelection {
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
        return TriggerDetailSelection(selectedHour = nextHour, selectedQuadrant = nextQuadrant)
    }

    fun toggleHour(current: TriggerDetailSelection, hour: Int): TriggerDetailSelection {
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
        return TriggerDetailSelection(selectedHour = nextHour, selectedQuadrant = nextQuadrant)
    }

    fun scrubToHour(current: TriggerDetailSelection, hour: Int): TriggerDetailSelection? {
        if (current.selectedHour == hour) return null
        val nextQuadrant = if (
            current.selectedQuadrant != null &&
            !isHourInQuadrant(hour, current.selectedQuadrant)
        ) {
            null
        } else {
            current.selectedQuadrant
        }
        return TriggerDetailSelection(selectedHour = hour, selectedQuadrant = nextQuadrant)
    }

    fun resolveHourIndexForX(x: Float, widthPx: Float): Int? {
        if (!x.isFinite() || !widthPx.isFinite() || widthPx <= 0f) return null
        return ((x / widthPx) * TRIGGER_DETAIL_HOURS_PER_DAY)
            .toInt()
            .coerceIn(0, TRIGGER_DETAIL_HOURS_PER_DAY - 1)
    }

    fun resolveHighlight(
        stats: TriggerDetailStats,
        selection: TriggerDetailSelection,
    ): TriggerDetailHighlight {
        val selectedHour = selection.selectedHour
        if (selectedHour != null && selectedHour in stats.hourlyCounts.indices) {
            return TriggerDetailHighlight.SelectedHour(
                hour = selectedHour,
                count = stats.hourlyCounts[selectedHour],
            )
        }
        val selectedQuadrant = selection.selectedQuadrant
        if (selectedQuadrant != null && selectedQuadrant in 0..3) {
            return TriggerDetailHighlight.SelectedQuadrant(
                quadrantIndex = selectedQuadrant,
                count = stats.quadrantCount(selectedQuadrant),
                percent = stats.quadrantSharePercent(selectedQuadrant),
            )
        }
        return if (stats.peakHourCount > 0) {
            TriggerDetailHighlight.PeakHour(
                hour = stats.peakHour,
                count = stats.peakHourCount,
            )
        } else {
            TriggerDetailHighlight.NoPeak
        }
    }

    fun computeBarTargetFraction(count: Int, maxHourlyCount: Int): Float =
        if (count <= 0) {
            TRIGGER_DETAIL_MIN_BAR_FRACTION
        } else {
            (count.toFloat() / maxHourlyCount.coerceAtLeast(1))
                .coerceIn(TRIGGER_DETAIL_MIN_NONZERO_BAR_FRACTION, 1.0f)
        }
}
