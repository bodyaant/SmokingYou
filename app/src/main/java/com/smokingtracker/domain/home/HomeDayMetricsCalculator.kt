package com.smokingtracker.domain.home

import com.smokingtracker.StatisticsManager
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.domain.statistics.EntryPacingStatus
import com.smokingtracker.domain.statistics.PacingCalculator
import com.smokingtracker.toLocalDate
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.util.Calendar
import java.util.TimeZone

data class HomeDayMetrics(
    val selectedDateSmokedCount: Int = 0,
    val selectedDateAllEntities: List<SmokingEntryEntity> = emptyList(),
    val overLimitEntryIds: Set<Long> = emptySet(),
    val pacingStatusByEntryId: Map<Long, EntryPacingStatus> = emptyMap(),
    val prevSmokedTimestampByEntryId: Map<Long, Long?> = emptyMap(),
    val dailyStatCount: Int = 0,
    val weeklyStatCount: Int = 0,
    val monthlyStatCount: Int = 0,
    val heroTimestamp: Long? = null,
)

internal object HomeDayMetricsCalculator {

    fun calculate(
        entries: List<Long>,
        allEntities: List<SmokingEntryEntity>,
        dailyLimit: Int,
        appMode: AppMode,
        smokeFreeAnchorMillis: Long?,
        pacingTimerEnabled: Boolean,
        wakingSchedule: WakingSchedule,
        selectedDateMillis: Long,
        weekStartDay: DayOfWeek,
        statisticsManager: StatisticsManager,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): HomeDayMetrics {
        val selectedDate = toLocalDate(selectedDateMillis, zoneId)
        val selectedCalendar = Calendar.getInstance(TimeZone.getTimeZone(zoneId)).apply {
            timeInMillis = selectedDateMillis
        }
        val isSmokeFreeMode = appMode == AppMode.SMOKE_FREE

        val selectedDateSmokedCount = entries.count { ts ->
            toLocalDate(ts, zoneId) == selectedDate
        }
        val selectedDateAllEntities = allEntities
            .filter { entity -> toLocalDate(entity.timestamp, zoneId) == selectedDate }
            .sortedByDescending { it.timestamp }

        val nonResistedAsc = selectedDateAllEntities
            .filter { !it.isResisted }
            .sortedBy { it.timestamp }

        val overLimitEntryIds = if (!isSmokeFreeMode && dailyLimit > 0 && nonResistedAsc.size > dailyLimit) {
            nonResistedAsc.drop(dailyLimit).map { it.id }.toSet()
        } else {
            emptySet()
        }

        val pacingStatusByEntryId = if (
            !isSmokeFreeMode &&
            pacingTimerEnabled &&
            dailyLimit >= 2 &&
            nonResistedAsc.size >= 2
        ) {
            val statuses = PacingCalculator.evaluateDayEntries(
                dayEntriesAsc = nonResistedAsc.map { it.timestamp },
                date = selectedDate,
                dailyLimit = dailyLimit,
                schedule = wakingSchedule,
                zoneId = zoneId,
            )
            buildMap {
                for (item in nonResistedAsc) {
                    if (item.id !in overLimitEntryIds) {
                        statuses[item.timestamp]?.let { put(item.id, it) }
                    }
                }
            }
        } else {
            emptyMap()
        }

        val prevSmokedTimestampByEntryId = buildMap<Long, Long?> {
            var previousSmokedTimestamp: Long? = null
            for (i in selectedDateAllEntities.lastIndex downTo 0) {
                val entity = selectedDateAllEntities[i]
                if (!entity.isResisted) {
                    put(entity.id, previousSmokedTimestamp)
                    previousSmokedTimestamp = entity.timestamp
                }
            }
        }

        val statSource = if (isSmokeFreeMode) {
            allEntities.asSequence().filter { it.isResisted }.map { it.timestamp }.toList()
        } else {
            entries
        }
        val dailyStatCount = if (isSmokeFreeMode) {
            statSource.count { ts -> toLocalDate(ts, zoneId) == selectedDate }
        } else {
            selectedDateSmokedCount
        }
        val weeklyStatCount = statisticsManager.getWeeklyCount(statSource, selectedCalendar, weekStartDay)
        val monthlyStatCount = statisticsManager.getMonthlyCount(statSource, selectedCalendar)

        val lastSmokedTimestamp = entries.filter { it in 1L..nowMillis }.maxOrNull()
        val heroTimestamp = if (isSmokeFreeMode) {
            smokeFreeAnchorMillis ?: lastSmokedTimestamp
        } else {
            lastSmokedTimestamp
        }

        return HomeDayMetrics(
            selectedDateSmokedCount = selectedDateSmokedCount,
            selectedDateAllEntities = selectedDateAllEntities,
            overLimitEntryIds = overLimitEntryIds,
            pacingStatusByEntryId = pacingStatusByEntryId,
            prevSmokedTimestampByEntryId = prevSmokedTimestampByEntryId,
            dailyStatCount = dailyStatCount,
            weeklyStatCount = weeklyStatCount,
            monthlyStatCount = monthlyStatCount,
            heroTimestamp = heroTimestamp,
        )
    }

    fun resolveSelectedDateTimestamp(
        selectedDateMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val selectedDate = toLocalDate(selectedDateMillis, zoneId)
        val currentLocalTime = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalTime()
        val candidateMillis = selectedDate.atTime(currentLocalTime).atZone(zoneId).toInstant().toEpochMilli()
        return if (candidateMillis <= nowMillis) candidateMillis else nowMillis
    }

    fun shiftSelectedDateByDays(
        currentDateMillis: Long,
        deltaDays: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone(zoneId)).apply {
            timeInMillis = currentDateMillis
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        return if (deltaDays > 0) {
            calendar.timeInMillis.coerceAtMost(nowMillis)
        } else {
            calendar.timeInMillis
        }
    }
}
