package com.smokingtracker.util

import android.text.format.DateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object LocalizedDateTimeFormatter {

    private val formatterCache = ConcurrentHashMap<String, DateTimeFormatter>()

    private fun bestPattern(
        locale: Locale,
        skeleton: String,
        jvmFallback: () -> String,
    ): String {
        val fromAndroid = try {
            DateFormat.getBestDateTimePattern(locale, skeleton)?.takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
        return fromAndroid ?: jvmFallback()
    }

    private fun formatter(
        locale: Locale,
        skeleton: String,
        jvmFallback: () -> String,
    ): DateTimeFormatter {
        val key = "${locale.toLanguageTag()}|$skeleton"
        return formatterCache.getOrPut(key) {
            val pattern = bestPattern(locale, skeleton, jvmFallback)
            DateTimeFormatter.ofPattern(pattern, locale)
        }
    }

    private fun isCjk(locale: Locale): Boolean =
        locale.language.lowercase(Locale.ROOT) in setOf("zh", "ja", "ko")

    private fun isMonthFirst(locale: Locale): Boolean =
        locale.language.equals("en", ignoreCase = true) &&
            locale.country.equals("US", ignoreCase = true)

    private fun capitalizeFirst(text: String, locale: Locale): String =
        text.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }

    private fun toLocalDate(epochMillis: Long, zoneId: ZoneId): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()

    fun formatFullDate(date: LocalDate, locale: Locale): String {
        val fmt = formatter(locale, "yMMMMd") {
            when {
                isCjk(locale) -> "yyyy年M月d日"
                isMonthFirst(locale) -> "MMMM d, yyyy"
                else -> "d MMMM yyyy"
            }
        }
        return fmt.format(date)
    }

    fun formatFullDate(
        epochMillis: Long,
        locale: Locale,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = formatFullDate(toLocalDate(epochMillis, zoneId), locale)

    fun formatMediumDate(date: LocalDate, locale: Locale): String {
        val fmt = formatter(locale, "yMMMd") {
            when {
                isCjk(locale) -> "yyyy年M月d日"
                isMonthFirst(locale) -> "MMM d, yyyy"
                else -> "d MMM yyyy"
            }
        }
        return fmt.format(date)
    }

    fun formatMediumDate(
        epochMillis: Long,
        locale: Locale,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = formatMediumDate(toLocalDate(epochMillis, zoneId), locale)

    fun formatLongDayMonth(date: LocalDate, locale: Locale): String {
        val fmt = formatter(locale, "MMMMd") {
            when {
                isCjk(locale) -> "M月d日"
                isMonthFirst(locale) -> "MMMM d"
                else -> "d MMMM"
            }
        }
        return fmt.format(date)
    }

    fun formatLongDayMonth(
        epochMillis: Long,
        locale: Locale,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = formatLongDayMonth(toLocalDate(epochMillis, zoneId), locale)

    fun formatShortDayMonth(date: LocalDate, locale: Locale): String {
        val fmt = formatter(locale, "MMMd") {
            when {
                isCjk(locale) -> "M月d日"
                isMonthFirst(locale) -> "MMM d"
                else -> "d MMM"
            }
        }
        return fmt.format(date)
    }

    fun formatShortDayMonth(
        epochMillis: Long,
        locale: Locale,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = formatShortDayMonth(toLocalDate(epochMillis, zoneId), locale)

    fun formatShortDayMonthYear(
        date: LocalDate,
        locale: Locale,
        shortYear: Boolean = false,
    ): String {
        val skeleton = if (shortYear) "yyMMMd" else "yMMMd"
        val fmt = formatter(locale, skeleton) {
            val yearToken = if (shortYear) "yy" else "yyyy"
            when {
                isCjk(locale) -> "${yearToken}年M月d日"
                isMonthFirst(locale) -> "MMM d, $yearToken"
                else -> "d MMM $yearToken"
            }
        }
        return fmt.format(date)
    }

    fun formatWeekdayDayMonth(date: LocalDate, locale: Locale): String {
        val fmt = formatter(locale, "EEEEMMMMd") {
            when {
                isCjk(locale) -> "M月d日 EEEE"
                isMonthFirst(locale) -> "EEEE, MMMM d"
                else -> "EEEE, d MMMM"
            }
        }
        return capitalizeFirst(fmt.format(date), locale)
    }

    fun formatWeekdayDayMonth(
        epochMillis: Long,
        locale: Locale,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = formatWeekdayDayMonth(toLocalDate(epochMillis, zoneId), locale)

    fun formatMonthYear(date: LocalDate, locale: Locale): String {
        val fmt = formatter(locale, "yLLLL") {
            if (isCjk(locale)) "yyyy年M月" else "LLLL yyyy"
        }
        return capitalizeFirst(fmt.format(date), locale)
    }

    fun formatMonthYear(
        epochMillis: Long,
        locale: Locale,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = formatMonthYear(toLocalDate(epochMillis, zoneId), locale)

    fun formatYear(date: LocalDate, locale: Locale): String {
        val fmt = formatter(locale, "y") {
            if (isCjk(locale)) "yyyy年" else "yyyy"
        }
        return fmt.format(date)
    }

    fun formatYear(
        epochMillis: Long,
        locale: Locale,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = formatYear(toLocalDate(epochMillis, zoneId), locale)

    fun formatShortWeekday(date: LocalDate, locale: Locale): String =
        capitalizeFirst(date.dayOfWeek.getDisplayName(TextStyle.SHORT_STANDALONE, locale), locale)

    fun formatTargetDate(
        targetDate: LocalDate,
        locale: Locale,
        fromDate: LocalDate = LocalDate.now(),
    ): String = if (targetDate.year != fromDate.year) {
        formatMediumDate(targetDate, locale)
    } else {
        formatLongDayMonth(targetDate, locale)
    }

    fun formatLocalTime(time: LocalTime, locale: Locale, is24Hour: Boolean): String {
        val skeleton = if (is24Hour) "Hm" else "hm"
        val fmt = formatter(locale, skeleton) {
            if (is24Hour) "HH:mm" else "h:mm a"
        }
        return fmt.format(time)
    }

    fun formatTime(
        epochMillis: Long,
        locale: Locale,
        is24Hour: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val localTime = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalTime()
        return formatLocalTime(localTime, locale, is24Hour)
    }

    fun formatHourTick(hour: Int, locale: Locale, is24Hour: Boolean): String {
        val normalized = Math.floorMod(hour, 24)
        return if (is24Hour) {
            String.format(locale, "%02d:00", normalized)
        } else {
            val fmt = formatter(locale, "ha") { "h a" }
            fmt.format(LocalTime.of(normalized, 0))
        }
    }

    fun formatHourRange(
        startHour: Int,
        endHour: Int,
        locale: Locale,
        is24Hour: Boolean,
    ): String {
        val s = Math.floorMod(startHour, 24)
        val e = Math.floorMod(endHour, 24)
        return if (is24Hour) {
            String.format(locale, "%02d:00–%02d:00", s, e)
        } else {
            "${formatHourTick(s, locale, false)}–${formatHourTick(e, locale, false)}"
        }
    }
}
