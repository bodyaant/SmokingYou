package com.smokingtracker.domain.seasonal

import com.smokingtracker.toLocalDate
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId

enum class SeasonalTheme {
    NONE,
    WINTER,
}

object SeasonalThemePolicy {
    fun resolveActiveSeason(date: LocalDate = LocalDate.now()): SeasonalTheme =
        when (date.month) {
            Month.DECEMBER, Month.JANUARY -> SeasonalTheme.WINTER
            else -> SeasonalTheme.NONE
        }

    fun isWinterSeason(date: LocalDate = LocalDate.now()): Boolean =
        resolveActiveSeason(date) == SeasonalTheme.WINTER

    fun isWinterSeason(
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Boolean = isWinterSeason(toLocalDate(nowMillis, zoneId))

    fun isWinterDecorActive(
        isPreferenceEnabled: Boolean,
        date: LocalDate = LocalDate.now(),
    ): Boolean = isPreferenceEnabled && isWinterSeason(date)

    fun isWinterDecorActive(
        isPreferenceEnabled: Boolean,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Boolean = isPreferenceEnabled && isWinterSeason(nowMillis, zoneId)
}
