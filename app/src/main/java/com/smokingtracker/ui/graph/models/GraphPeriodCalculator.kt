package com.smokingtracker.ui.graph.models

import com.smokingtracker.daysBetween
import com.smokingtracker.startOfWeek
import com.smokingtracker.toLocalDate
import com.smokingtracker.ui.components.charts.ChartViewStyle
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal object GraphPeriodCalculator {

    fun resolvePeriodFromScrollTarget(target: String?): ChartPeriod? = when (target) {
        "daily" -> ChartPeriod.DAY
        "weekly" -> ChartPeriod.WEEK
        "monthly" -> ChartPeriod.MONTH
        "yearly" -> ChartPeriod.YEAR
        else -> null
    }

    fun resolveFirstTrackedDate(
        nonFutureEntries: List<Long>,
        nonFutureResisted: List<Long>,
        isSmokeFreeMode: Boolean,
        quitDateMillis: Long,
        trackingStartMillis: Long?,
        todayLocalDate: LocalDate,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): LocalDate? {
        val earliestActivity = if (isSmokeFreeMode) {
            listOfNotNull(
                quitDateMillis.takeIf { it in 1L..nowMillis },
                nonFutureEntries.minOrNull(),
                nonFutureResisted.minOrNull(),
                trackingStartMillis?.takeIf { it in 1L..nowMillis },
            ).minOrNull()
        } else {
            listOfNotNull(
                nonFutureEntries.minOrNull(),
                nonFutureResisted.minOrNull(),
            ).minOrNull()
        }
        return earliestActivity?.let { ts ->
            val date = toLocalDate(ts, zoneId)
            if (date.isAfter(todayLocalDate)) todayLocalDate else date
        }
    }

    fun canGoNext(
        period: ChartPeriod,
        periodDateMillis: Long,
        todayLocalDate: LocalDate,
        weekStartDay: DayOfWeek,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        val selectedDate = toLocalDate(periodDateMillis, zoneId)
        return when (period) {
            ChartPeriod.DAY -> selectedDate.isBefore(todayLocalDate)
            ChartPeriod.WEEK -> startOfWeek(selectedDate, weekStartDay).isBefore(startOfWeek(todayLocalDate, weekStartDay))
            ChartPeriod.MONTH -> selectedDate.withDayOfMonth(1).isBefore(todayLocalDate.withDayOfMonth(1))
            ChartPeriod.YEAR -> selectedDate.year < todayLocalDate.year
        }
    }

    fun shiftPeriodDateMillis(
        period: ChartPeriod,
        currentMillis: Long,
        delta: Int,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val zoned = Instant.ofEpochMilli(currentMillis).atZone(zoneId)
        val shifted = when (period) {
            ChartPeriod.DAY -> zoned.plusDays(delta.toLong())
            ChartPeriod.WEEK -> zoned.plusWeeks(delta.toLong())
            ChartPeriod.MONTH -> zoned.plusMonths(delta.toLong())
            ChartPeriod.YEAR -> zoned.plusYears(delta.toLong())
        }
        return shifted.toInstant().toEpochMilli()
    }

    fun resolveTodayIndex(
        period: ChartPeriod,
        periodDateMillis: Long,
        todayLocalDate: LocalDate,
        todayHourOfDay: Int,
        weekStartDay: DayOfWeek,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Int? {
        val selectedDate = toLocalDate(periodDateMillis, zoneId)
        return when (period) {
            ChartPeriod.DAY -> if (selectedDate == todayLocalDate) todayHourOfDay else null
            ChartPeriod.WEEK -> {
                val weekStart = startOfWeek(selectedDate, weekStartDay)
                if (!todayLocalDate.isBefore(weekStart) && !todayLocalDate.isAfter(weekStart.plusDays(6))) {
                    daysBetween(weekStart, todayLocalDate).toInt()
                } else {
                    null
                }
            }
            ChartPeriod.MONTH -> {
                if (selectedDate.year == todayLocalDate.year && selectedDate.month == todayLocalDate.month) {
                    todayLocalDate.dayOfMonth - 1
                } else {
                    null
                }
            }
            ChartPeriod.YEAR -> {
                if (selectedDate.year == todayLocalDate.year) {
                    todayLocalDate.monthValue - 1
                } else {
                    null
                }
            }
        }
    }

    fun resolveFirstTrackedIndexInPeriod(
        period: ChartPeriod,
        firstTrackedDate: LocalDate?,
        periodDateMillis: Long,
        dataSize: Int,
        weekStartDay: DayOfWeek,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Int {
        val firstDate = firstTrackedDate ?: return 0
        val selectedDate = toLocalDate(periodDateMillis, zoneId)
        return when (period) {
            ChartPeriod.DAY -> 0
            ChartPeriod.WEEK -> {
                val weekStart = startOfWeek(selectedDate, weekStartDay)
                val weekEnd = weekStart.plusDays(6)
                when {
                    weekEnd.isBefore(firstDate) -> dataSize
                    firstDate.isAfter(weekStart) -> daysBetween(weekStart, firstDate).toInt().coerceIn(0, dataSize)
                    else -> 0
                }
            }
            ChartPeriod.MONTH -> {
                val monthStart = selectedDate.withDayOfMonth(1)
                val monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth())
                when {
                    monthEnd.isBefore(firstDate) -> dataSize
                    firstDate.year == monthStart.year && firstDate.month == monthStart.month ->
                        (firstDate.dayOfMonth - 1).coerceIn(0, dataSize)
                    else -> 0
                }
            }
            ChartPeriod.YEAR -> {
                when {
                    selectedDate.year < firstDate.year -> dataSize
                    selectedDate.year == firstDate.year -> (firstDate.monthValue - 1).coerceIn(0, dataSize)
                    else -> 0
                }
            }
        }
    }

    fun resolveCleanDayIndices(
        currentData: List<Int>,
        period: ChartPeriod,
        todayIndex: Int?,
        firstTrackedDate: LocalDate?,
        firstTrackedIndexInPeriod: Int,
        periodDateMillis: Long,
        todayLocalDate: LocalDate,
        weekStartDay: DayOfWeek,
        isSmokeFreeMode: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Set<Int> {
        if (isSmokeFreeMode || firstTrackedDate == null ||
            (period != ChartPeriod.WEEK && period != ChartPeriod.MONTH)
        ) {
            return emptySet()
        }
        val selectedDate = toLocalDate(periodDateMillis, zoneId)
        val periodStart = if (period == ChartPeriod.WEEK) {
            startOfWeek(selectedDate, weekStartDay)
        } else {
            selectedDate.withDayOfMonth(1)
        }
        return currentData.indices.filter { idx ->
            val afterStart = idx >= firstTrackedIndexInPeriod
            val isZero = currentData[idx] == 0
            val sliceDate = periodStart.plusDays(idx.toLong())
            val notFuture = if (todayIndex != null) {
                idx <= todayIndex
            } else {
                sliceDate.isBefore(todayLocalDate)
            }
            afterStart && isZero && notFuture
        }.toSet()
    }

    fun resolveEffectiveSelection(
        selectedIndex: Int?,
        dataSize: Int,
        todayIndex: Int?,
    ): Int? = selectedIndex?.takeIf {
        it in 0 until dataSize && (todayIndex == null || it <= todayIndex)
    }

    fun resolveEffectiveChartStyle(
        selectedPeriod: ChartPeriod,
        preferredChartStyle: ChartViewStyle,
        isCalendarMode: Boolean,
    ): ChartViewStyle = if (selectedPeriod == ChartPeriod.MONTH && isCalendarMode) {
        ChartViewStyle.CALENDAR
    } else {
        preferredChartStyle
    }

    fun hasDailyLimitForPeriod(
        isSmokeFreeMode: Boolean,
        dailyLimit: Int,
        selectedPeriod: ChartPeriod,
    ): Boolean = !isSmokeFreeMode && dailyLimit > 0 &&
        (selectedPeriod == ChartPeriod.WEEK || selectedPeriod == ChartPeriod.MONTH)

    fun isCurrentMonth(
        monthlyDateMillis: Long,
        todayLocalDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        val selectedMonth = toLocalDate(monthlyDateMillis, zoneId)
        return selectedMonth.year == todayLocalDate.year && selectedMonth.month == todayLocalDate.month
    }
}
