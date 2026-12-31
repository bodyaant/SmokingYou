package com.smokingtracker.ui.graph.models

import androidx.compose.runtime.Immutable
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.domain.statistics.TimeDistributionCalculator
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.startOfWeek
import com.smokingtracker.toLocalDate
import java.time.DayOfWeek
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale

@Immutable
data class SelectedSliceData(
    val dateFormatted: String,
    val count: Int,
    val cost: Float,
    val avgInterval: Int?,
    val topTriggerKey: String?,
)

fun resolveSelectedSliceData(
    selectedIndex: Int?,
    todayIndex: Int?,
    selectedPeriod: ChartPeriod,
    currentData: List<Int>,
    triggerEntities: List<SmokingEntryEntity>,
    periodDate: Calendar,
    packPrice: Float,
    packSize: Int,
    tooltipFormatter: (Int) -> String,
    isSmokeFreeMode: Boolean = false,
    firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
): SelectedSliceData? {
    val sel = selectedIndex ?: return null
    val isFuture = todayIndex != null && sel > todayIndex
    if (sel !in currentData.indices || isFuture) return null

    val count = currentData[sel]
    val dateLabel = tooltipFormatter(sel)
    val cost = if (packSize > 0) (count.toFloat() / packSize) * packPrice else 0f
    val zoneId = periodDate.timeZone.toZoneId()
    val (sliceStartMillis, sliceEndMillis) = resolveSliceBoundsMillis(
        selectedPeriod = selectedPeriod,
        selectedIndex = sel,
        periodDate = periodDate,
        zoneId = zoneId,
        firstDayOfWeek = firstDayOfWeek,
    )

    val sliceEntries = triggerEntities.filter {
        it.timestamp in sliceStartMillis until sliceEndMillis &&
            (if (isSmokeFreeMode) it.isResisted else !it.isResisted)
    }

    val timestamps = sliceEntries.map { it.timestamp }.sorted()
    val avgInterval = if (timestamps.size > 1) {
        TimeDistributionCalculator.calculateSmokingIntervals(
            entries = timestamps,
            zoneId = zoneId,
            applySleepFilter = !isSmokeFreeMode,
        ).avgIntervalMinutes.takeIf { it > 0 }
    } else {
        null
    }

    return SelectedSliceData(
        dateFormatted = dateLabel,
        count = count,
        cost = cost,
        avgInterval = avgInterval,
        topTriggerKey = resolveTopTriggerKey(sliceEntries),
    )
}

private fun resolveSliceBoundsMillis(
    selectedPeriod: ChartPeriod,
    selectedIndex: Int,
    periodDate: Calendar,
    zoneId: ZoneId,
    firstDayOfWeek: DayOfWeek,
): Pair<Long, Long> {
    val refDate = toLocalDate(periodDate.timeInMillis, zoneId)
    return when (selectedPeriod) {
        ChartPeriod.DAY -> {
            val cal = (periodDate.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, selectedIndex)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            cal.add(Calendar.HOUR_OF_DAY, 1)
            start to cal.timeInMillis
        }
        ChartPeriod.WEEK -> {
            val dayDate = startOfWeek(refDate, firstDayOfWeek).plusDays(selectedIndex.toLong())
            startOfDayMillis(dayDate, zoneId) to startOfDayMillis(dayDate.plusDays(1), zoneId)
        }
        ChartPeriod.MONTH -> {
            val dayDate = refDate.withDayOfMonth((selectedIndex + 1).coerceIn(1, refDate.lengthOfMonth()))
            startOfDayMillis(dayDate, zoneId) to startOfDayMillis(dayDate.plusDays(1), zoneId)
        }
        ChartPeriod.YEAR -> {
            val monthStart = refDate.withMonth((selectedIndex + 1).coerceIn(1, 12)).withDayOfMonth(1)
            startOfDayMillis(monthStart, zoneId) to startOfDayMillis(monthStart.plusMonths(1), zoneId)
        }
    }
}

private fun resolveTopTriggerKey(sliceEntries: List<SmokingEntryEntity>): String? =
    sliceEntries
        .mapNotNull { entry ->
            val trimmed = entry.trigger?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            TriggerItem.canonicalKey(trimmed).takeIf { it.isNotEmpty() }
        }
        .groupBy { it.lowercase(Locale.ROOT) }
        .maxByOrNull { it.value.size }
        ?.value
        ?.firstOrNull()
        ?.let { canonical ->
            TriggerType.fromKey(canonical)?.key ?: canonical
        }
