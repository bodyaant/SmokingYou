package com.smokingtracker.domain.statistics

import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.DailyWakingWindow
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.toLocalDate
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.roundToInt

enum class EntryPacingStatus {
    ON_PACE,
    EARLY,
}

data class PacingAdherenceSummary(
    val totalEvaluated: Int,
    val onPaceCount: Int,
    val earlyCount: Int,
    val adherencePercent: Int,
    val targetBaseIntervalMinutes: Int,
) {
    companion object {
        val EMPTY = PacingAdherenceSummary(
            totalEvaluated = 0,
            onPaceCount = 0,
            earlyCount = 0,
            adherencePercent = 0,
            targetBaseIntervalMinutes = 0,
        )
    }
}

data class ActiveWakingWindow(
    val logicalDate: LocalDate,
    val startMillis: Long,
    val endMillis: Long,
    val window: DailyWakingWindow,
    val isCurrentlyInside: Boolean,
    val nextWakeMillis: Long,
)

sealed interface PacingState {
    data object Disabled : PacingState

    data class OutsideWakingHours(
        val nextWakeMillis: Long,
        val baseIntervalMs: Long,
    ) : PacingState

    data class LimitReached(
        val nextWakeMillis: Long,
        val baseIntervalMs: Long,
    ) : PacingState

    data class DayComplete(
        val nextWakeMillis: Long,
        val baseIntervalMs: Long,
        val remainingToday: Int,
    ) : PacingState

    data class Ready(
        val baseIntervalMs: Long,
        val remainingToday: Int,
        val isFirstOfDay: Boolean,
        val extraWaitMillis: Long,
        val windowEndMillis: Long,
    ) : PacingState

    data class Waiting(
        val nextAllowedMillis: Long,
        val effectiveIntervalMs: Long,
        val baseIntervalMs: Long,
        val isExtended: Boolean,
        val extensionMillis: Long,
        val remainingToday: Int,
        val windowEndMillis: Long,
    ) : PacingState
}

object PacingCalculator {
    const val EXTENSION_TOLERANCE_MS = 60_000L

    private fun toEpochMillis(
        date: LocalDate,
        minuteOfDay: Int,
        zoneId: ZoneId,
    ): Long {
        val normalized = DailyWakingWindow.normalizeMinuteOfDay(minuteOfDay)
        val localTime = LocalTime.of(normalized / 60, normalized % 60)
        return date.atTime(localTime).atZone(zoneId).toInstant().toEpochMilli()
    }

    private fun windowBoundsMillis(
        date: LocalDate,
        window: DailyWakingWindow,
        zoneId: ZoneId,
    ): Pair<Long, Long> {
        val safe = window.sanitized()
        val start = toEpochMillis(date, safe.wakeMinutes, zoneId)
        val endDate = if (safe.crossesMidnight) date.plusDays(1) else date
        val end = toEpochMillis(endDate, safe.sleepMinutes, zoneId)
        return start to end
    }

    fun resolveActiveWindow(
        schedule: WakingSchedule,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ActiveWakingWindow {
        val safeSchedule = schedule.sanitized()
        val today = toLocalDate(nowMillis, zoneId)
        val yesterday = today.minusDays(1)
        val tomorrow = today.plusDays(1)

        val yWindow = safeSchedule.windowForDay(yesterday.dayOfWeek)
        val (yStart, yEnd) = windowBoundsMillis(yesterday, yWindow, zoneId)

        val tWindow = safeSchedule.windowForDay(today.dayOfWeek)
        val (tStart, tEnd) = windowBoundsMillis(today, tWindow, zoneId)

        val tmWindow = safeSchedule.windowForDay(tomorrow.dayOfWeek)
        val (tmStart, _) = windowBoundsMillis(tomorrow, tmWindow, zoneId)

        if (yWindow.crossesMidnight && nowMillis in yStart until yEnd) {
            val nextWake = if (tStart > yEnd) tStart else tmStart
            return ActiveWakingWindow(
                logicalDate = yesterday,
                startMillis = yStart,
                endMillis = yEnd,
                window = yWindow,
                isCurrentlyInside = true,
                nextWakeMillis = nextWake,
            )
        }

        return when {
            nowMillis < tStart -> ActiveWakingWindow(
                logicalDate = today,
                startMillis = tStart,
                endMillis = tEnd,
                window = tWindow,
                isCurrentlyInside = false,
                nextWakeMillis = tStart,
            )
            nowMillis < tEnd -> ActiveWakingWindow(
                logicalDate = today,
                startMillis = tStart,
                endMillis = tEnd,
                window = tWindow,
                isCurrentlyInside = true,
                nextWakeMillis = tmStart,
            )
            else -> ActiveWakingWindow(
                logicalDate = today,
                startMillis = tStart,
                endMillis = tEnd,
                window = tWindow,
                isCurrentlyInside = false,
                nextWakeMillis = tmStart,
            )
        }
    }

    fun resolveSessionEntryStartMillis(
        schedule: WakingSchedule,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val safeSchedule = schedule.sanitized()
        val today = toLocalDate(nowMillis, zoneId)
        val yesterday = today.minusDays(1)
        val active = resolveActiveWindow(safeSchedule, nowMillis, zoneId)
        if (active.logicalDate == yesterday) {
            return active.startMillis
        }

        val todayStartOfDay = startOfDayMillis(today, zoneId)
        val yWindow = safeSchedule.windowForDay(yesterday.dayOfWeek)
        val boundary = if (yWindow.crossesMidnight) {
            val (_, yEnd) = windowBoundsMillis(yesterday, yWindow, zoneId)
            maxOf(todayStartOfDay, yEnd)
        } else {
            todayStartOfDay
        }
        return boundary.coerceAtMost(active.startMillis)
    }

    fun calculateBaseIntervalMillis(
        window: DailyWakingWindow,
        dailyLimit: Int,
    ): Long {
        if (dailyLimit <= 0) return 0L
        return (window.sanitized().durationMinutes * 60_000L) / dailyLimit.toLong()
    }

    fun calculateFromSessionSummary(
        enabled: Boolean,
        appMode: AppMode,
        dailyLimit: Int,
        schedule: WakingSchedule,
        sessionSmokedCount: Int,
        lastSessionSmokedMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): PacingState {
        if (!enabled || appMode != AppMode.TRACKING || dailyLimit <= 0) {
            return PacingState.Disabled
        }

        val active = resolveActiveWindow(schedule, nowMillis, zoneId)
        val minDurationMs = DailyWakingWindow.MIN_WAKING_MINUTES * 60_000L
        val windowDurationMs = (active.endMillis - active.startMillis).coerceAtLeast(minDurationMs)
        val baseIntervalMs = windowDurationMs / dailyLimit.toLong()

        if (!active.isCurrentlyInside) {
            return PacingState.OutsideWakingHours(
                nextWakeMillis = active.nextWakeMillis,
                baseIntervalMs = baseIntervalMs,
            )
        }

        if (sessionSmokedCount >= dailyLimit) {
            return PacingState.LimitReached(
                nextWakeMillis = active.nextWakeMillis,
                baseIntervalMs = baseIntervalMs,
            )
        }

        if (sessionSmokedCount <= 0 || lastSessionSmokedMillis == null) {
            return PacingState.Ready(
                baseIntervalMs = baseIntervalMs,
                remainingToday = dailyLimit,
                isFirstOfDay = true,
                extraWaitMillis = 0L,
                windowEndMillis = active.endMillis,
            )
        }

        val remainingToday = dailyLimit - sessionSmokedCount
        val remainingWakingFromLast = (active.endMillis - lastSessionSmokedMillis).coerceAtLeast(0L)
        val adaptiveIntervalMs = remainingWakingFromLast / (remainingToday + 1L)
        val effectiveIntervalMs = maxOf(baseIntervalMs, adaptiveIntervalMs)
        val nextAllowedMillis = lastSessionSmokedMillis + effectiveIntervalMs
        val extensionMillis = (effectiveIntervalMs - baseIntervalMs).coerceAtLeast(0L)
        val isExtended = extensionMillis >= EXTENSION_TOLERANCE_MS

        if (nextAllowedMillis >= active.endMillis) {
            return PacingState.DayComplete(
                nextWakeMillis = active.nextWakeMillis,
                baseIntervalMs = baseIntervalMs,
                remainingToday = remainingToday,
            )
        }

        return if (nowMillis < nextAllowedMillis) {
            PacingState.Waiting(
                nextAllowedMillis = nextAllowedMillis,
                effectiveIntervalMs = effectiveIntervalMs,
                baseIntervalMs = baseIntervalMs,
                isExtended = isExtended,
                extensionMillis = extensionMillis,
                remainingToday = remainingToday,
                windowEndMillis = active.endMillis,
            )
        } else {
            PacingState.Ready(
                baseIntervalMs = baseIntervalMs,
                remainingToday = remainingToday,
                isFirstOfDay = false,
                extraWaitMillis = nowMillis - nextAllowedMillis,
                windowEndMillis = active.endMillis,
            )
        }
    }

    fun calculate(
        enabled: Boolean,
        appMode: AppMode,
        dailyLimit: Int,
        schedule: WakingSchedule,
        smokedTimestamps: List<Long>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): PacingState {
        if (!enabled || appMode != AppMode.TRACKING || dailyLimit <= 0) {
            return PacingState.Disabled
        }

        val sessionStart = resolveSessionEntryStartMillis(schedule, nowMillis, zoneId)
        var count = 0
        var lastTimestamp: Long? = null
        for (ts in smokedTimestamps) {
            if (ts in sessionStart..nowMillis) {
                count++
                if (lastTimestamp == null || ts > lastTimestamp) {
                    lastTimestamp = ts
                }
            }
        }

        return calculateFromSessionSummary(
            enabled = true,
            appMode = appMode,
            dailyLimit = dailyLimit,
            schedule = schedule,
            sessionSmokedCount = count,
            lastSessionSmokedMillis = lastTimestamp,
            nowMillis = nowMillis,
            zoneId = zoneId,
        )
    }

    fun nextTransitionMillis(state: PacingState): Long? = when (state) {
        PacingState.Disabled -> null
        is PacingState.Waiting -> state.nextAllowedMillis
        is PacingState.Ready -> state.windowEndMillis
        is PacingState.OutsideWakingHours -> state.nextWakeMillis
        is PacingState.LimitReached -> state.nextWakeMillis
        is PacingState.DayComplete -> state.nextWakeMillis
    }

    fun resolveLogicalDate(
        timestampMillis: Long,
        schedule: WakingSchedule,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): LocalDate {
        val safeSchedule = schedule.sanitized()
        val date = toLocalDate(timestampMillis, zoneId)
        val yesterday = date.minusDays(1)
        val yWindow = safeSchedule.windowForDay(yesterday.dayOfWeek)
        if (yWindow.crossesMidnight) {
            val (yStart, yEnd) = windowBoundsMillis(yesterday, yWindow, zoneId)
            if (timestampMillis in yStart until yEnd) {
                return yesterday
            }
        }
        return date
    }

    fun evaluateDayEntries(
        dayEntriesAsc: List<Long>,
        date: LocalDate,
        dailyLimit: Int,
        schedule: WakingSchedule,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Map<Long, EntryPacingStatus> {
        if (dailyLimit <= 0 || dayEntriesAsc.size < 2) {
            return emptyMap()
        }
        val safeSchedule = schedule.sanitized()
        val window = safeSchedule.windowForDay(date.dayOfWeek)
        val (startMs, endMs) = windowBoundsMillis(date, window, zoneId)
        val minDurationMs = DailyWakingWindow.MIN_WAKING_MINUTES * 60_000L
        val windowDurationMs = (endMs - startMs).coerceAtLeast(minDurationMs)
        val baseIntervalMs = windowDurationMs / dailyLimit.toLong()

        val result = LinkedHashMap<Long, EntryPacingStatus>(dayEntriesAsc.size - 1)
        for (i in 1 until dayEntriesAsc.size) {
            val prevCount = i
            val prevTs = dayEntriesAsc[i - 1]
            val currentTs = dayEntriesAsc[i]
            val status = if (prevCount >= dailyLimit) {
                EntryPacingStatus.EARLY
            } else {
                val remainingAfterPrev = dailyLimit - prevCount
                val remainingWakingFromPrev = (endMs - prevTs).coerceAtLeast(0L)
                val adaptiveIntervalMs = remainingWakingFromPrev / (remainingAfterPrev + 1L)
                val effectiveIntervalMs = maxOf(baseIntervalMs, adaptiveIntervalMs)
                val expectedNextMs = prevTs + effectiveIntervalMs
                if (currentTs >= expectedNextMs) {
                    EntryPacingStatus.ON_PACE
                } else {
                    EntryPacingStatus.EARLY
                }
            }
            result[currentTs] = status
        }
        return result
    }

    fun calculateAdherenceSummary(
        entries: List<Long>,
        dailyLimit: Int,
        schedule: WakingSchedule,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        windowDays: Int = 30,
    ): PacingAdherenceSummary {
        if (dailyLimit <= 0) {
            return PacingAdherenceSummary.EMPTY
        }
        val safeSchedule = schedule.sanitized()
        val today = toLocalDate(nowMillis, zoneId)
        val targetBaseMin = (calculateBaseIntervalMillis(safeSchedule.windowForDay(today.dayOfWeek), dailyLimit) / 60_000L).toInt()
        val windowStartMs = startOfDayMillis(today.minusDays((windowDays - 1).coerceAtLeast(0).toLong()), zoneId)

        val entriesByLogicalDate = LinkedHashMap<LocalDate, MutableList<Long>>()
        for (ts in entries) {
            if (ts in windowStartMs..nowMillis && ts > 0L) {
                val logicalDate = resolveLogicalDate(ts, safeSchedule, zoneId)
                entriesByLogicalDate.getOrPut(logicalDate) { mutableListOf() }.add(ts)
            }
        }

        var onPaceCount = 0
        var earlyCount = 0
        for ((logicalDate, dayList) in entriesByLogicalDate) {
            if (dayList.size < 2) continue
            dayList.sort()
            val statuses = evaluateDayEntries(
                dayEntriesAsc = dayList,
                date = logicalDate,
                dailyLimit = dailyLimit,
                schedule = safeSchedule,
                zoneId = zoneId,
            )
            for (i in 1 until dayList.size) {
                when (statuses[dayList[i]]) {
                    EntryPacingStatus.ON_PACE -> onPaceCount++
                    EntryPacingStatus.EARLY -> earlyCount++
                    null -> Unit
                }
            }
        }

        val total = onPaceCount + earlyCount
        val percent = if (total > 0) {
            ((onPaceCount * 100.0) / total).roundToInt().coerceIn(0, 100)
        } else {
            0
        }
        return PacingAdherenceSummary(
            totalEvaluated = total,
            onPaceCount = onPaceCount,
            earlyCount = earlyCount,
            adherencePercent = percent,
            targetBaseIntervalMinutes = targetBaseMin,
        )
    }
}
