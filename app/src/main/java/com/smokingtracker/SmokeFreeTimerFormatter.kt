package com.smokingtracker

import android.content.Context
import android.content.res.Resources
import java.util.Locale

sealed interface ElapsedTimerFormat {
    data object InvalidFuture : ElapsedTimerFormat
    data class MinutesSeconds(val minutes: Long, val seconds: Long) : ElapsedTimerFormat
    data class HoursMinutesSeconds(val hours: Long, val minutes: Long, val seconds: Long) : ElapsedTimerFormat
    data class DaysHours(val days: Long, val hours: Long) : ElapsedTimerFormat
    data class YearsDays(val years: Long, val days: Long) : ElapsedTimerFormat
}

sealed interface CompactDurationFormat {
    data class Minutes(val minutes: Long) : CompactDurationFormat
    data class HoursMinutes(val hours: Long, val minutes: Long) : CompactDurationFormat
    data class DaysHours(val days: Long, val hours: Long) : CompactDurationFormat
    data class YearsDays(val years: Long, val days: Long) : CompactDurationFormat
}

object SmokeFreeTimerFormatter {
    const val MINUTE_MILLIS = 60_000L
    const val HOUR_MILLIS = 60L * MINUTE_MILLIS
    const val DAY_MILLIS = 24L * HOUR_MILLIS
    const val DAYS_PER_YEAR = 365L

    fun decomposeElapsed(elapsedMillis: Long): ElapsedTimerFormat {
        if (elapsedMillis < 0L) return ElapsedTimerFormat.InvalidFuture

        val totalSeconds = elapsedMillis / 1_000L
        val totalMinutes = totalSeconds / 60L
        val totalHours = totalMinutes / 60L
        val totalDays = totalHours / 24L

        return when {
            totalHours == 0L -> ElapsedTimerFormat.MinutesSeconds(
                minutes = totalMinutes,
                seconds = totalSeconds % 60L
            )
            totalHours < 24L -> ElapsedTimerFormat.HoursMinutesSeconds(
                hours = totalHours,
                minutes = totalMinutes % 60L,
                seconds = totalSeconds % 60L
            )
            totalDays < DAYS_PER_YEAR -> ElapsedTimerFormat.DaysHours(
                days = totalDays,
                hours = totalHours % 24L
            )
            else -> ElapsedTimerFormat.YearsDays(
                years = totalDays / DAYS_PER_YEAR,
                days = totalDays % DAYS_PER_YEAR
            )
        }
    }

    fun decomposeRemaining(remainingMillis: Long): CompactDurationFormat? {
        if (remainingMillis <= 0L) return null

        val totalMinutes = remainingMillis / MINUTE_MILLIS
        val totalHours = totalMinutes / 60L
        val totalDays = totalHours / 24L

        return when {
            totalHours == 0L -> CompactDurationFormat.Minutes(
                minutes = totalMinutes.coerceAtLeast(1L)
            )
            totalHours < 24L -> CompactDurationFormat.HoursMinutes(
                hours = totalHours,
                minutes = totalMinutes % 60L
            )
            totalDays < DAYS_PER_YEAR -> CompactDurationFormat.DaysHours(
                days = totalDays,
                hours = totalHours % 24L
            )
            else -> CompactDurationFormat.YearsDays(
                years = totalDays / DAYS_PER_YEAR,
                days = totalDays % DAYS_PER_YEAR
            )
        }
    }

    fun nextTickDelayMillis(elapsedMillis: Long): Long {
        if (elapsedMillis < 0L) return 1_000L
        if (elapsedMillis < DAY_MILLIS) {
            return (1_000L - (elapsedMillis % 1_000L)).coerceIn(50L, 1_000L)
        }
        return (MINUTE_MILLIS - (elapsedMillis % MINUTE_MILLIS)).coerceIn(200L, MINUTE_MILLIS)
    }

    fun formatElapsed(
        elapsedMillis: Long,
        resources: Resources,
        locale: Locale
    ): String = when (val parts = decomposeElapsed(elapsedMillis)) {
        ElapsedTimerFormat.InvalidFuture -> resources.getString(R.string.invalid_future_entry)
        is ElapsedTimerFormat.MinutesSeconds -> String.format(
            locale,
            resources.getString(R.string.duration_ms),
            parts.minutes,
            parts.seconds
        )
        is ElapsedTimerFormat.HoursMinutesSeconds -> String.format(
            locale,
            resources.getString(R.string.duration_hms),
            parts.hours,
            parts.minutes,
            parts.seconds
        )
        is ElapsedTimerFormat.DaysHours -> String.format(
            locale,
            resources.getString(R.string.duration_dh),
            parts.days,
            parts.hours
        )
        is ElapsedTimerFormat.YearsDays -> String.format(
            locale,
            resources.getString(R.string.duration_yd),
            parts.years,
            parts.days
        )
    }

    fun formatRemaining(
        remainingMillis: Long,
        context: Context,
        locale: Locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    ): String? = formatRemaining(remainingMillis, context.resources, locale)

    fun formatRemaining(
        remainingMillis: Long,
        resources: Resources,
        locale: Locale
    ): String? {
        val parts = decomposeRemaining(remainingMillis) ?: return null
        return when (parts) {
            is CompactDurationFormat.Minutes -> resources.getString(
                R.string.minutes_format_min,
                parts.minutes.toInt()
            ).trim()
            is CompactDurationFormat.HoursMinutes -> {
                val hoursText = resources.getString(R.string.minutes_format_hour, parts.hours.toInt()).trim()
                if (parts.minutes > 0L) {
                    val minutesText = resources.getString(R.string.minutes_format_min, parts.minutes.toInt()).trim()
                    "$hoursText $minutesText"
                } else {
                    hoursText
                }
            }
            is CompactDurationFormat.DaysHours -> String.format(
                locale,
                resources.getString(R.string.duration_dh),
                parts.days,
                parts.hours
            )
            is CompactDurationFormat.YearsDays -> String.format(
                locale,
                resources.getString(R.string.duration_yd),
                parts.years,
                parts.days
            )
        }
    }
}
