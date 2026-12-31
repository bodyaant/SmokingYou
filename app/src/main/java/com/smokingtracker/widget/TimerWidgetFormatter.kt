package com.smokingtracker.widget

import android.content.Context
import android.text.format.DateFormat
import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import com.smokingtracker.R
import com.smokingtracker.SmokeFreeTimerFormatter
import com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric
import com.smokingtracker.domain.statistics.PacingState
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.util.LocaleHelper
import com.smokingtracker.util.LocalizedDateTimeFormatter

internal enum class TimerWidgetLayoutVariant {
    COMPACT,
    STANDARD,
    EXPANDED,
}

internal enum class TimerWidgetTone {
    ACCENT,
    RESIST,
    LIMIT_EXCEEDED,
    SECONDARY,
}

internal enum class CompactPrimaryAction {
    NONE,
    QUICK_ADD,
    RESIST,
}

internal sealed interface TimerWidgetDisplaySpec {
    data object NoEntries : TimerWidgetDisplaySpec
    data class CompactStatic(val elapsedMs: Long) : TimerWidgetDisplaySpec
    data class LiveChronometer(
        val baseElapsedRealtime: Long,
        val daysPrefix: Long?,
    ) : TimerWidgetDisplaySpec
}

internal sealed interface TimerSecondaryLineSpec {
    val tone: TimerWidgetTone

    data class TodayCount(
        val isSmokeFree: Boolean,
        val todayCount: Int,
        val dailyLimit: Int,
        val todayResistedCount: Int,
        override val tone: TimerWidgetTone,
    ) : TimerSecondaryLineSpec

    data class Savings(
        val amount: Float,
        val currencySymbol: String,
        override val tone: TimerWidgetTone = TimerWidgetTone.RESIST,
    ) : TimerSecondaryLineSpec

    data class WhoAllDone(
        override val tone: TimerWidgetTone = TimerWidgetTone.RESIST,
    ) : TimerSecondaryLineSpec

    data class WhoNextMilestone(
        val remainingMinutes: Int,
        override val tone: TimerWidgetTone = TimerWidgetTone.RESIST,
    ) : TimerSecondaryLineSpec

    data class PacingWaiting(
        val nextAllowedMillis: Long,
        val isExtended: Boolean,
        val extensionMillis: Long,
        override val tone: TimerWidgetTone = TimerWidgetTone.ACCENT,
    ) : TimerSecondaryLineSpec

    data class PacingReady(
        override val tone: TimerWidgetTone = TimerWidgetTone.RESIST,
    ) : TimerSecondaryLineSpec

    data class PacingDayComplete(
        val nextWakeMillis: Long,
        override val tone: TimerWidgetTone = TimerWidgetTone.SECONDARY,
    ) : TimerSecondaryLineSpec

    data class PacingOutsideHours(
        val nextWakeMillis: Long,
        override val tone: TimerWidgetTone = TimerWidgetTone.SECONDARY,
    ) : TimerSecondaryLineSpec
}

internal sealed interface TimerExpandedBadgeSpec {
    val tone: TimerWidgetTone

    data class SmokeFreeResisted(
        val todayResistedCount: Int,
        override val tone: TimerWidgetTone = TimerWidgetTone.RESIST,
    ) : TimerExpandedBadgeSpec

    data class TrackingLimit(
        val todayCount: Int,
        val dailyLimit: Int,
        override val tone: TimerWidgetTone,
    ) : TimerExpandedBadgeSpec

    data class TrackingCount(
        val todayCount: Int,
        override val tone: TimerWidgetTone = TimerWidgetTone.ACCENT,
    ) : TimerExpandedBadgeSpec
}

internal sealed interface TimerExpandedProgressLabelSpec {
    data object WhoAllComplete : TimerExpandedProgressLabelSpec
    data class WhoNextMilestone(
        @StringRes val labelResId: Int,
        val remainingMinutes: Int,
    ) : TimerExpandedProgressLabelSpec
    data object WhoFallbackTitle : TimerExpandedProgressLabelSpec
    data class DailyLimit(
        val todayCount: Int,
        val dailyLimit: Int,
    ) : TimerExpandedProgressLabelSpec
}

internal data class TimerExpandedProgressSpec(
    val progress: Float,
    val isLimitExceeded: Boolean,
    val labelSpec: TimerExpandedProgressLabelSpec,
)

internal data class TimerWidgetActionsSpec(
    val compactPrimaryAction: CompactPrimaryAction,
    val showStandardResist: Boolean,
    val showStandardAdd: Boolean,
    val showStandardPause: Boolean,
    val showExpandedPause: Boolean,
    val showExpandedResist: Boolean,
    val showExpandedAdd: Boolean,
)

internal object TimerWidgetFormatter {
    const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    const val DEFAULT_MIN_WIDTH_DP = 210
    const val DEFAULT_MIN_HEIGHT_DP = 60
    const val COMPACT_WIDTH_THRESHOLD_DP = 175
    const val EXPANDED_HEIGHT_THRESHOLD_DP = 100

    fun selectLayoutVariant(minWidthDp: Int, minHeightDp: Int): TimerWidgetLayoutVariant = when {
        minHeightDp >= EXPANDED_HEIGHT_THRESHOLD_DP -> TimerWidgetLayoutVariant.EXPANDED
        minWidthDp < COMPACT_WIDTH_THRESHOLD_DP -> TimerWidgetLayoutVariant.COMPACT
        else -> TimerWidgetLayoutVariant.STANDARD
    }

    fun calculateNextDayRolloverMillis(
        referenceTimestamp: Long?,
        nowMillis: Long,
    ): Long? {
        if (referenceTimestamp == null) return null
        val elapsedMs = (nowMillis - referenceTimestamp).coerceAtLeast(0L)
        val days = elapsedMs / DAY_MILLIS
        return referenceTimestamp + (days + 1L) * DAY_MILLIS
    }

    fun resolveTimerDisplaySpec(
        isRegistered: Boolean,
        referenceTimestamp: Long?,
        nowMillis: Long,
        nowElapsedRealtime: Long,
        showSeconds: Boolean,
    ): TimerWidgetDisplaySpec {
        if (!isRegistered || referenceTimestamp == null) {
            return TimerWidgetDisplaySpec.NoEntries
        }
        val elapsedMs = (nowMillis - referenceTimestamp).coerceAtLeast(0L)
        val days = elapsedMs / DAY_MILLIS
        return if (days > 0L && !showSeconds) {
            TimerWidgetDisplaySpec.CompactStatic(elapsedMs)
        } else if (days > 0L) {
            val remainderMs = elapsedMs % DAY_MILLIS
            TimerWidgetDisplaySpec.LiveChronometer(
                baseElapsedRealtime = nowElapsedRealtime - remainderMs,
                daysPrefix = days,
            )
        } else {
            TimerWidgetDisplaySpec.LiveChronometer(
                baseElapsedRealtime = nowElapsedRealtime - elapsedMs,
                daysPrefix = null,
            )
        }
    }

    fun formatChronometerDaysPattern(days: Long, dayUnit: String): String =
        "${days}${dayUnit} %s"

    fun formatExpandedRatioBadge(todayCount: Int, dailyLimit: Int): String =
        "$todayCount / $dailyLimit"

    fun resolveSecondaryLineSpec(
        snapshot: WidgetDataSnapshot,
        metric: WidgetTimerSecondaryMetric,
    ): TimerSecondaryLineSpec {
        val isSmokeFree = snapshot.isSmokeFreeMode
        val isLimitExceeded = !isSmokeFree && snapshot.dailyLimit > 0 && snapshot.todayCount > snapshot.dailyLimit
        val defaultTone = when {
            isLimitExceeded -> TimerWidgetTone.LIMIT_EXCEEDED
            isSmokeFree -> TimerWidgetTone.RESIST
            else -> TimerWidgetTone.ACCENT
        }
        val todayCountSpec = TimerSecondaryLineSpec.TodayCount(
            isSmokeFree = isSmokeFree,
            todayCount = snapshot.todayCount,
            dailyLimit = snapshot.dailyLimit,
            todayResistedCount = snapshot.todayResistedCount,
            tone = defaultTone,
        )

        return when (metric) {
            WidgetTimerSecondaryMetric.SAVINGS -> TimerSecondaryLineSpec.Savings(
                amount = snapshot.savingsData.totalMoneySaved,
                currencySymbol = snapshot.currencySymbol,
            )
            WidgetTimerSecondaryMetric.NEXT_MILESTONE -> when {
                snapshot.whoProgress.nextMilestone == null -> todayCountSpec
                snapshot.whoProgress.allCompleted -> TimerSecondaryLineSpec.WhoAllDone()
                else -> TimerSecondaryLineSpec.WhoNextMilestone(snapshot.whoProgress.remainingMinutes)
            }
            WidgetTimerSecondaryMetric.NEXT_PACING -> when (val state = snapshot.pacingState) {
                is PacingState.Waiting -> TimerSecondaryLineSpec.PacingWaiting(
                    nextAllowedMillis = state.nextAllowedMillis,
                    isExtended = state.isExtended,
                    extensionMillis = state.extensionMillis,
                )
                is PacingState.Ready -> TimerSecondaryLineSpec.PacingReady()
                is PacingState.DayComplete -> TimerSecondaryLineSpec.PacingDayComplete(state.nextWakeMillis)
                is PacingState.OutsideWakingHours -> TimerSecondaryLineSpec.PacingOutsideHours(state.nextWakeMillis)
                is PacingState.LimitReached, is PacingState.Disabled -> todayCountSpec
            }
            WidgetTimerSecondaryMetric.TODAY_COUNT -> todayCountSpec
        }
    }

    fun resolveExpandedBadgeSpec(snapshot: WidgetDataSnapshot): TimerExpandedBadgeSpec {
        val isSmokeFree = snapshot.isSmokeFreeMode
        return when {
            isSmokeFree -> TimerExpandedBadgeSpec.SmokeFreeResisted(snapshot.todayResistedCount)
            snapshot.dailyLimit > 0 -> TimerExpandedBadgeSpec.TrackingLimit(
                todayCount = snapshot.todayCount,
                dailyLimit = snapshot.dailyLimit,
                tone = if (snapshot.todayCount > snapshot.dailyLimit) {
                    TimerWidgetTone.LIMIT_EXCEEDED
                } else {
                    TimerWidgetTone.ACCENT
                },
            )
            else -> TimerExpandedBadgeSpec.TrackingCount(snapshot.todayCount)
        }
    }

    fun resolveExpandedProgressSpec(snapshot: WidgetDataSnapshot): TimerExpandedProgressSpec {
        return if (snapshot.isSmokeFreeMode || snapshot.dailyLimit <= 0) {
            val who = snapshot.whoProgress
            val labelSpec = when {
                who.allCompleted -> TimerExpandedProgressLabelSpec.WhoAllComplete
                who.nextMilestone != null -> TimerExpandedProgressLabelSpec.WhoNextMilestone(
                    labelResId = who.nextMilestone.labelResId,
                    remainingMinutes = who.remainingMinutes,
                )
                else -> TimerExpandedProgressLabelSpec.WhoFallbackTitle
            }
            TimerExpandedProgressSpec(
                progress = who.nextStageProgress,
                isLimitExceeded = false,
                labelSpec = labelSpec,
            )
        } else {
            val progress = (snapshot.todayCount.toFloat() / snapshot.dailyLimit.toFloat()).coerceIn(0f, 1f)
            TimerExpandedProgressSpec(
                progress = progress,
                isLimitExceeded = snapshot.todayCount > snapshot.dailyLimit,
                labelSpec = TimerExpandedProgressLabelSpec.DailyLimit(
                    todayCount = snapshot.todayCount,
                    dailyLimit = snapshot.dailyLimit,
                ),
            )
        }
    }

    fun resolveActionsSpec(
        isRegistered: Boolean,
        isSmokeFreeMode: Boolean,
        showResistButton: Boolean,
    ): TimerWidgetActionsSpec {
        if (!isRegistered) {
            return TimerWidgetActionsSpec(
                compactPrimaryAction = CompactPrimaryAction.NONE,
                showStandardResist = false,
                showStandardAdd = false,
                showStandardPause = false,
                showExpandedPause = false,
                showExpandedResist = false,
                showExpandedAdd = false,
            )
        }
        return TimerWidgetActionsSpec(
            compactPrimaryAction = if (isSmokeFreeMode) {
                CompactPrimaryAction.RESIST
            } else {
                CompactPrimaryAction.QUICK_ADD
            },
            showStandardResist = isSmokeFreeMode || showResistButton,
            showStandardAdd = !isSmokeFreeMode,
            showStandardPause = isSmokeFreeMode,
            showExpandedPause = true,
            showExpandedResist = isSmokeFreeMode || showResistButton,
            showExpandedAdd = !isSmokeFreeMode,
        )
    }

    @ColorInt
    fun resolveToneColor(tone: TimerWidgetTone, palette: WidgetResolvedPalette): Int = when (tone) {
        TimerWidgetTone.ACCENT -> palette.accentContent
        TimerWidgetTone.RESIST -> palette.resistContent
        TimerWidgetTone.LIMIT_EXCEEDED -> palette.limitExceededText
        TimerWidgetTone.SECONDARY -> palette.secondaryText
    }

    fun formatSecondaryLine(context: Context, spec: TimerSecondaryLineSpec): String = when (spec) {
        is TimerSecondaryLineSpec.TodayCount -> formatTodayCount(context, spec)
        is TimerSecondaryLineSpec.Savings -> {
            val money = WidgetLayoutBinder.formatMoney(
                amount = spec.amount,
                symbol = spec.currencySymbol,
                locale = LocaleHelper.currentLocale(context),
            )
            context.getString(R.string.widget_saved_short_format, money)
        }
        is TimerSecondaryLineSpec.WhoAllDone -> context.getString(R.string.widget_health_all_done_short)
        is TimerSecondaryLineSpec.WhoNextMilestone -> {
            val rem = formatMinutesShort(spec.remainingMinutes, context)
            context.getString(R.string.widget_health_next_short_format, rem)
        }
        is TimerSecondaryLineSpec.PacingWaiting -> {
            val locale = LocaleHelper.currentLocale(context)
            val is24Hour = DateFormat.is24HourFormat(context)
            val timeStr = LocalizedDateTimeFormatter.formatTime(spec.nextAllowedMillis, locale, is24Hour)
            if (spec.isExtended) {
                val extStr = SmokeFreeTimerFormatter.formatRemaining(spec.extensionMillis, context, locale)
                    ?: context.getString(R.string.minutes_format_min, 1)
                context.getString(R.string.pacing_notif_next_at_extended, timeStr, extStr)
            } else {
                context.getString(R.string.pacing_notif_next_at, timeStr)
            }
        }
        is TimerSecondaryLineSpec.PacingReady -> context.getString(R.string.pacing_notif_ready)
        is TimerSecondaryLineSpec.PacingDayComplete -> {
            val locale = LocaleHelper.currentLocale(context)
            val is24Hour = DateFormat.is24HourFormat(context)
            val wakeStr = LocalizedDateTimeFormatter.formatTime(spec.nextWakeMillis, locale, is24Hour)
            context.getString(R.string.pacing_notif_next_at, wakeStr)
        }
        is TimerSecondaryLineSpec.PacingOutsideHours -> {
            val locale = LocaleHelper.currentLocale(context)
            val is24Hour = DateFormat.is24HourFormat(context)
            val wakeStr = LocalizedDateTimeFormatter.formatTime(spec.nextWakeMillis, locale, is24Hour)
            context.getString(R.string.pacing_notif_outside_hours, wakeStr)
        }
    }

    fun formatExpandedBadge(context: Context, spec: TimerExpandedBadgeSpec): String = when (spec) {
        is TimerExpandedBadgeSpec.SmokeFreeResisted ->
            context.getString(R.string.widget_today_resisted_count, spec.todayResistedCount)
        is TimerExpandedBadgeSpec.TrackingLimit ->
            formatExpandedRatioBadge(spec.todayCount, spec.dailyLimit)
        is TimerExpandedBadgeSpec.TrackingCount ->
            context.getString(R.string.widget_today_count, spec.todayCount)
    }

    fun formatExpandedProgressLabel(
        context: Context,
        spec: TimerExpandedProgressLabelSpec,
    ): String = when (spec) {
        TimerExpandedProgressLabelSpec.WhoAllComplete ->
            context.getString(R.string.stats_detail_who_all_complete)
        is TimerExpandedProgressLabelSpec.WhoNextMilestone -> {
            val rem = formatMinutesShort(spec.remainingMinutes, context)
            "${context.getString(spec.labelResId)} • ${context.getString(R.string.stats_detail_who_remaining, rem)}"
        }
        TimerExpandedProgressLabelSpec.WhoFallbackTitle ->
            context.getString(R.string.widget_health_title)
        is TimerExpandedProgressLabelSpec.DailyLimit ->
            context.getString(R.string.widget_today_limit_format, spec.todayCount, spec.dailyLimit)
    }

    private fun formatTodayCount(
        context: Context,
        spec: TimerSecondaryLineSpec.TodayCount,
    ): String {
        if (spec.isSmokeFree) {
            return context.getString(R.string.widget_today_resisted_count, spec.todayResistedCount)
        }
        val base = if (spec.dailyLimit > 0) {
            context.getString(R.string.widget_today_limit_format, spec.todayCount, spec.dailyLimit)
        } else {
            context.getString(R.string.widget_today_count, spec.todayCount)
        }
        return if (spec.todayResistedCount > 0) {
            base + context.getString(R.string.notification_content_resisted_count, spec.todayResistedCount)
        } else {
            base
        }
    }
}
