package com.smokingtracker.ui.graph.sheets

import androidx.compose.runtime.Immutable
import com.smokingtracker.StatisticsManager
import com.smokingtracker.firstDayOfWeek
import com.smokingtracker.startOfWeek
import com.smokingtracker.toLocalDate
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs

internal const val WEEKLY_BAR_INITIAL_FRACTION = 0.04f

internal enum class WeeklyTrendTone {
    NEUTRAL,
    POSITIVE,
    ACCENT,
    WARNING,
}

internal enum class WeeklyTrendIconKind {
    FLAT,
    TRENDING_DOWN,
    TRENDING_UP,
}

internal enum class WeeklyTrendKind {
    NO_PREVIOUS_DATA,
    DECREASED,
    INCREASED,
    NO_CHANGE,
}

@Immutable
internal data class WeeklyTrendBadgeSpec(
    val kind: WeeklyTrendKind,
    val tone: WeeklyTrendTone,
    val iconKind: WeeklyTrendIconKind,
    val percentChange: Int,
    val absDiffDailyAvg: Float,
    val highlightThisWeekAsWarning: Boolean,
)

@Immutable
internal data class WeeklyComparisonDateRanges(
    val thisWeekStart: LocalDate,
    val thisWeekEnd: LocalDate,
    val previousWeekStart: LocalDate,
    val previousWeekEnd: LocalDate,
    val thisWeekFormatted: String,
    val previousWeekFormatted: String,
)

@Immutable
internal data class WeeklyBarFractions(
    val thisWeekFraction: Float,
    val lastWeekFraction: Float,
)

internal object WeeklyComparisonLogic {

    fun resolveDateRanges(
        referenceMillis: Long,
        zoneId: ZoneId,
        locale: Locale,
        weekStartDay: DayOfWeek = firstDayOfWeek(locale),
    ): WeeklyComparisonDateRanges {
        val refDate = toLocalDate(referenceMillis, zoneId)
        val thisStartDate = startOfWeek(refDate, weekStartDay)
        val prevStartDate = thisStartDate.minusDays(7)
        val thisEndDate = thisStartDate.plusDays(6)
        val prevEndDate = prevStartDate.plusDays(6)

        val thisWeekFormatted =
            "${LocalizedDateTimeFormatter.formatShortDayMonth(thisStartDate, locale)} – ${LocalizedDateTimeFormatter.formatShortDayMonth(thisEndDate, locale)}"
        val previousWeekFormatted =
            "${LocalizedDateTimeFormatter.formatShortDayMonth(prevStartDate, locale)} – ${LocalizedDateTimeFormatter.formatShortDayMonth(prevEndDate, locale)}"

        return WeeklyComparisonDateRanges(
            thisWeekStart = thisStartDate,
            thisWeekEnd = thisEndDate,
            previousWeekStart = prevStartDate,
            previousWeekEnd = prevEndDate,
            thisWeekFormatted = thisWeekFormatted,
            previousWeekFormatted = previousWeekFormatted,
        )
    }

    fun resolveTrendBadge(
        comparison: StatisticsManager.WeeklyComparisonData,
        isSmokeFreeMode: Boolean,
    ): WeeklyTrendBadgeSpec {
        val (kind, tone, iconKind) = when {
            !comparison.hasPreviousWeekData -> Triple(
                WeeklyTrendKind.NO_PREVIOUS_DATA,
                WeeklyTrendTone.NEUTRAL,
                WeeklyTrendIconKind.FLAT,
            )
            comparison.trend == StatisticsManager.ComparisonTrend.DECREASED -> Triple(
                WeeklyTrendKind.DECREASED,
                WeeklyTrendTone.POSITIVE,
                WeeklyTrendIconKind.TRENDING_DOWN,
            )
            comparison.trend == StatisticsManager.ComparisonTrend.INCREASED -> Triple(
                WeeklyTrendKind.INCREASED,
                if (isSmokeFreeMode) WeeklyTrendTone.ACCENT else WeeklyTrendTone.WARNING,
                WeeklyTrendIconKind.TRENDING_UP,
            )
            else -> Triple(
                WeeklyTrendKind.NO_CHANGE,
                WeeklyTrendTone.NEUTRAL,
                WeeklyTrendIconKind.FLAT,
            )
        }
        return WeeklyTrendBadgeSpec(
            kind = kind,
            tone = tone,
            iconKind = iconKind,
            percentChange = comparison.percentChange,
            absDiffDailyAvg = abs(comparison.diffDailyAvg),
            highlightThisWeekAsWarning = tone == WeeklyTrendTone.WARNING,
        )
    }

    fun computeBarFractions(
        thisWeekDailyAvg: Float,
        lastWeekDailyAvg: Float,
    ): WeeklyBarFractions {
        val maxAvg = maxOf(thisWeekDailyAvg, lastWeekDailyAvg).coerceAtLeast(0.1f)
        return WeeklyBarFractions(
            thisWeekFraction = (thisWeekDailyAvg / maxAvg).coerceIn(0f, 1f),
            lastWeekFraction = (lastWeekDailyAvg / maxAvg).coerceIn(0f, 1f),
        )
    }

    fun formatDailyAverage(value: Float, locale: Locale): String =
        String.format(locale, "%.1f", value)
}
