package com.smokingtracker.data.preferences

import androidx.annotation.Keep
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.time.DayOfWeek
import java.time.LocalTime

@Keep
internal data class DailyWakingWindowJsonDto(
    @SerializedName("wakeMinutes") val wakeMinutes: Int? = null,
    @SerializedName("sleepMinutes") val sleepMinutes: Int? = null,
)

@Keep
internal data class WakingScheduleJsonDto(
    @SerializedName("defaultWindow") val defaultWindow: DailyWakingWindowJsonDto? = null,
    @SerializedName("perDayEnabled") val perDayEnabled: Boolean? = null,
    @SerializedName("dayOverrides") val dayOverrides: Map<out String?, DailyWakingWindowJsonDto?>? = null,
)

@Keep
data class DailyWakingWindow(
    @SerializedName("wakeMinutes") val wakeMinutes: Int = DEFAULT_WAKE_MINUTES,
    @SerializedName("sleepMinutes") val sleepMinutes: Int = DEFAULT_SLEEP_MINUTES,
) {
    val durationMinutes: Int
        get() {
            val w = normalizeMinuteOfDay(wakeMinutes)
            val s = normalizeMinuteOfDay(sleepMinutes)
            return if (s > w) s - w else (MINUTES_PER_DAY - w) + s
        }

    val crossesMidnight: Boolean
        get() = normalizeMinuteOfDay(sleepMinutes) <= normalizeMinuteOfDay(wakeMinutes)

    val wakeLocalTime: LocalTime
        get() {
            val w = normalizeMinuteOfDay(wakeMinutes)
            return LocalTime.of(w / 60, w % 60)
        }

    val sleepLocalTime: LocalTime
        get() {
            val s = normalizeMinuteOfDay(sleepMinutes)
            return LocalTime.of(s / 60, s % 60)
        }

    fun sanitized(): DailyWakingWindow {
        val w = normalizeMinuteOfDay(wakeMinutes)
        val s = normalizeMinuteOfDay(sleepMinutes)
        return if (isValidDuration(w, s)) {
            DailyWakingWindow(wakeMinutes = w, sleepMinutes = s)
        } else {
            DEFAULT
        }
    }

    companion object {
        const val MINUTES_PER_DAY = 1440
        const val DEFAULT_WAKE_MINUTES = 7 * 60 // 07:00
        const val DEFAULT_SLEEP_MINUTES = 23 * 60 // 23:00
        const val MIN_WAKING_MINUTES = 60 // 1h
        const val MAX_WAKING_MINUTES = 23 * 60 // 23h

        val DEFAULT = DailyWakingWindow(
            wakeMinutes = DEFAULT_WAKE_MINUTES,
            sleepMinutes = DEFAULT_SLEEP_MINUTES,
        )

        fun normalizeMinuteOfDay(minutes: Int): Int =
            Math.floorMod(minutes, MINUTES_PER_DAY)

        fun isValidDuration(wakeMinutes: Int, sleepMinutes: Int): Boolean {
            val w = normalizeMinuteOfDay(wakeMinutes)
            val s = normalizeMinuteOfDay(sleepMinutes)
            val duration = if (s > w) s - w else (MINUTES_PER_DAY - w) + s
            return duration in MIN_WAKING_MINUTES..MAX_WAKING_MINUTES
        }
    }
}

@Keep
data class WakingSchedule(
    @SerializedName("defaultWindow") val defaultWindow: DailyWakingWindow = DailyWakingWindow.DEFAULT,
    @SerializedName("perDayEnabled") val perDayEnabled: Boolean = false,
    @SerializedName("dayOverrides") val dayOverrides: Map<String, DailyWakingWindow> = emptyMap(),
) {
    fun windowForDay(day: DayOfWeek): DailyWakingWindow {
        if (!perDayEnabled) return defaultWindow.sanitized()
        return (dayOverrides[day.value.toString()] ?: defaultWindow).sanitized()
    }

    fun withDayWindow(day: DayOfWeek, window: DailyWakingWindow): WakingSchedule {
        val safeWindow = window.sanitized()
        val updatedOverrides = dayOverrides.toMutableMap().apply {
            put(day.value.toString(), safeWindow)
        }
        return copy(dayOverrides = updatedOverrides).sanitized()
    }

    fun withAllDays(window: DailyWakingWindow): WakingSchedule {
        val safeWindow = window.sanitized()
        return copy(
            defaultWindow = safeWindow,
            dayOverrides = emptyMap(),
        )
    }

    fun sanitized(): WakingSchedule {
        val safeDefault = defaultWindow.sanitized()
        val safeOverrides = dayOverrides.entries
            .mapNotNull { (key, value) ->
                val dayInt = key.toIntOrNull()
                if (dayInt != null && dayInt in 1..7) {
                    dayInt.toString() to value.sanitized()
                } else {
                    null
                }
            }
            .sortedBy { it.first.toInt() }
            .toMap(LinkedHashMap())
        return WakingSchedule(
            defaultWindow = safeDefault,
            perDayEnabled = perDayEnabled,
            dayOverrides = safeOverrides,
        )
    }

    fun toJson(gson: Gson = Gson()): String =
        gson.toJson(sanitized())

    companion object {
        val DEFAULT = WakingSchedule()

        fun fromJsonOrDefault(json: String?, gson: Gson = Gson()): WakingSchedule {
            if (json.isNullOrBlank()) return DEFAULT
            val dto = gson.fromJsonOrNull<WakingScheduleJsonDto>(json, WakingScheduleJsonDto::class.java)
                ?: return DEFAULT
            val parsedDefault = dto.defaultWindow?.toWindowOrNull()?.sanitized() ?: DailyWakingWindow.DEFAULT
            val parsedOverrides = dto.dayOverrides
                ?.entries
                ?.mapNotNull { (rawKey, rawWindow) ->
                    val key = rawKey?.trim()?.toIntOrNull()
                    val window = rawWindow?.toWindowOrNull()?.sanitized()
                    if (key != null && key in 1..7 && window != null) {
                        key.toString() to window
                    } else {
                        null
                    }
                }
                ?.sortedBy { it.first.toInt() }
                ?.toMap(LinkedHashMap())
                ?: emptyMap()
            return WakingSchedule(
                defaultWindow = parsedDefault,
                perDayEnabled = dto.perDayEnabled ?: false,
                dayOverrides = parsedOverrides,
            )
        }

        private fun DailyWakingWindowJsonDto.toWindowOrNull(): DailyWakingWindow? {
            val w = wakeMinutes ?: return null
            val s = sleepMinutes ?: return null
            return DailyWakingWindow(wakeMinutes = w, sleepMinutes = s)
        }
    }
}
