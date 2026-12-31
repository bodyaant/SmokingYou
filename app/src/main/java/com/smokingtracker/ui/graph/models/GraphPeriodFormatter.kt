package com.smokingtracker.ui.graph.models

import com.smokingtracker.startOfWeek
import com.smokingtracker.toLocalDate
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

internal object GraphPeriodFormatter {

    fun formatPeriodHeader(
        period: ChartPeriod,
        periodDateMillis: Long,
        locale: Locale,
        weekStartDay: DayOfWeek,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val localDate = toLocalDate(periodDateMillis, zoneId)
        return when (period) {
            ChartPeriod.DAY -> LocalizedDateTimeFormatter.formatFullDate(localDate, locale)
            ChartPeriod.WEEK -> {
                val weekStartDate = startOfWeek(localDate, weekStartDay)
                val weekEndDate = weekStartDate.plusDays(6)
                "${LocalizedDateTimeFormatter.formatShortDayMonth(weekStartDate, locale)} - ${
                    LocalizedDateTimeFormatter.formatShortDayMonth(weekEndDate, locale)
                }"
            }
            ChartPeriod.MONTH -> LocalizedDateTimeFormatter.formatMonthYear(localDate, locale)
            ChartPeriod.YEAR -> LocalizedDateTimeFormatter.formatYear(localDate, locale)
        }
    }

    fun buildXAxisLabels(
        period: ChartPeriod,
        weeklyDateMillis: Long,
        monthlyDaysCount: Int,
        yearMonthLabels: List<String>,
        locale: Locale,
        weekStartDay: DayOfWeek,
        is24Hour: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<String> = when (period) {
        ChartPeriod.DAY -> (0..23).map { LocalizedDateTimeFormatter.formatHourTick(it, locale, is24Hour) }
        ChartPeriod.WEEK -> {
            val weekStart = startOfWeek(toLocalDate(weeklyDateMillis, zoneId), weekStartDay)
            (0..6).map { offset ->
                LocalizedDateTimeFormatter.formatShortWeekday(weekStart.plusDays(offset.toLong()), locale)
            }
        }
        ChartPeriod.MONTH -> {
            val daysInMonth = monthlyDaysCount.coerceAtLeast(1)
            (1..daysInMonth).map { "$it" }
        }
        ChartPeriod.YEAR -> yearMonthLabels
    }

    fun formatSliceTooltip(
        period: ChartPeriod,
        index: Int,
        weeklyDateMillis: Long,
        monthlyDateMillis: Long,
        yearlyDateMillis: Long,
        locale: Locale,
        weekStartDay: DayOfWeek,
        is24Hour: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = when (period) {
        ChartPeriod.DAY -> LocalizedDateTimeFormatter.formatHourRange(index, index + 1, locale, is24Hour)
        ChartPeriod.WEEK -> {
            val dayDate = startOfWeek(toLocalDate(weeklyDateMillis, zoneId), weekStartDay)
                .plusDays(index.toLong())
            LocalizedDateTimeFormatter.formatWeekdayDayMonth(dayDate, locale)
        }
        ChartPeriod.MONTH -> {
            val monthStart = toLocalDate(monthlyDateMillis, zoneId).withDayOfMonth(1)
            val targetDate = monthStart.withDayOfMonth((index + 1).coerceIn(1, monthStart.lengthOfMonth()))
            LocalizedDateTimeFormatter.formatLongDayMonth(targetDate, locale)
        }
        ChartPeriod.YEAR -> {
            val year = toLocalDate(yearlyDateMillis, zoneId).year
            val targetDate = LocalDate.of(year, (index + 1).coerceIn(1, 12), 1)
            LocalizedDateTimeFormatter.formatMonthYear(targetDate, locale)
        }
    }
}
