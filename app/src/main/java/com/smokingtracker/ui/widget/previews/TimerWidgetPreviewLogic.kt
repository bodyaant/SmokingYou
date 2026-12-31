package com.smokingtracker.ui.widget.previews

import com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric
import com.smokingtracker.domain.statistics.PacingState
import com.smokingtracker.widget.WidgetDataSnapshot
import java.util.Locale

internal enum class TimerPreviewTone {
    ACCENT,
    RESIST,
    ERROR,
    SECONDARY,
}

internal sealed interface TimerPreviewSecondaryLineSpec {
    val tone: TimerPreviewTone

    data class Savings(
        val amount: Float,
        val currencySymbol: String,
        override val tone: TimerPreviewTone = TimerPreviewTone.RESIST,
    ) : TimerPreviewSecondaryLineSpec

    data class WhoAllDone(
        override val tone: TimerPreviewTone = TimerPreviewTone.RESIST,
    ) : TimerPreviewSecondaryLineSpec

    data class WhoNextMilestone(
        val remainingMinutes: Int,
        override val tone: TimerPreviewTone = TimerPreviewTone.RESIST,
    ) : TimerPreviewSecondaryLineSpec

    data class WhoFallbackTodayCount(
        val todayCount: Int,
        override val tone: TimerPreviewTone = TimerPreviewTone.ACCENT,
    ) : TimerPreviewSecondaryLineSpec

    data class PacingWaiting(
        val nextAllowedMillis: Long,
        val isExtended: Boolean,
        val extensionMillis: Long,
        override val tone: TimerPreviewTone = TimerPreviewTone.ACCENT,
    ) : TimerPreviewSecondaryLineSpec

    data class PacingReady(
        override val tone: TimerPreviewTone = TimerPreviewTone.RESIST,
    ) : TimerPreviewSecondaryLineSpec

    data class PacingDayComplete(
        val nextWakeMillis: Long,
        override val tone: TimerPreviewTone = TimerPreviewTone.SECONDARY,
    ) : TimerPreviewSecondaryLineSpec

    data class PacingOutsideHours(
        val nextWakeMillis: Long,
        override val tone: TimerPreviewTone = TimerPreviewTone.SECONDARY,
    ) : TimerPreviewSecondaryLineSpec

    data class TodayCount(
        val isSmokeFree: Boolean,
        val todayCount: Int,
        val dailyLimit: Int,
        val todayResistedCount: Int,
        override val tone: TimerPreviewTone,
    ) : TimerPreviewSecondaryLineSpec
}

internal object TimerWidgetPreviewLogic {

    fun formatTimerWithSeconds(elapsedMillis: Long, locale: Locale): String {
        val totalSec = (elapsedMillis / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return String.format(locale, "%02d:%02d:%02d", h, m, s)
    }

    fun isLimitExceeded(snapshot: WidgetDataSnapshot): Boolean =
        !snapshot.isSmokeFreeMode && snapshot.dailyLimit > 0 && snapshot.todayCount > snapshot.dailyLimit

    fun resolveExpandedProgress(snapshot: WidgetDataSnapshot): Float =
        if (snapshot.isSmokeFreeMode || snapshot.dailyLimit <= 0) {
            snapshot.whoProgress.nextStageProgress
        } else {
            (snapshot.todayCount.toFloat() / snapshot.dailyLimit.toFloat()).coerceIn(0f, 1f)
        }

    fun resolveSecondaryLineSpec(
        snapshot: WidgetDataSnapshot,
        metric: WidgetTimerSecondaryMetric,
    ): TimerPreviewSecondaryLineSpec {
        val isSmokeFree = snapshot.isSmokeFreeMode
        val isExceeded = isLimitExceeded(snapshot)
        val todayCountTone = when {
            isExceeded -> TimerPreviewTone.ERROR
            isSmokeFree -> TimerPreviewTone.RESIST
            else -> TimerPreviewTone.ACCENT
        }
        val todayCountSpec = TimerPreviewSecondaryLineSpec.TodayCount(
            isSmokeFree = isSmokeFree,
            todayCount = snapshot.todayCount,
            dailyLimit = snapshot.dailyLimit,
            todayResistedCount = snapshot.todayResistedCount,
            tone = todayCountTone,
        )

        return when (metric) {
            WidgetTimerSecondaryMetric.SAVINGS -> TimerPreviewSecondaryLineSpec.Savings(
                amount = snapshot.savingsData.totalMoneySaved,
                currencySymbol = snapshot.currencySymbol,
            )
            WidgetTimerSecondaryMetric.NEXT_MILESTONE -> when {
                snapshot.whoProgress.allCompleted -> TimerPreviewSecondaryLineSpec.WhoAllDone()
                snapshot.whoProgress.nextMilestone != null -> TimerPreviewSecondaryLineSpec.WhoNextMilestone(
                    remainingMinutes = snapshot.whoProgress.remainingMinutes,
                )
                else -> TimerPreviewSecondaryLineSpec.WhoFallbackTodayCount(snapshot.todayCount)
            }
            WidgetTimerSecondaryMetric.NEXT_PACING -> when (val state = snapshot.pacingState) {
                is PacingState.Waiting -> TimerPreviewSecondaryLineSpec.PacingWaiting(
                    nextAllowedMillis = state.nextAllowedMillis,
                    isExtended = state.isExtended,
                    extensionMillis = state.extensionMillis,
                )
                is PacingState.Ready -> TimerPreviewSecondaryLineSpec.PacingReady()
                is PacingState.DayComplete -> TimerPreviewSecondaryLineSpec.PacingDayComplete(state.nextWakeMillis)
                is PacingState.OutsideWakingHours -> TimerPreviewSecondaryLineSpec.PacingOutsideHours(state.nextWakeMillis)
                is PacingState.LimitReached, PacingState.Disabled -> todayCountSpec
            }
            WidgetTimerSecondaryMetric.TODAY_COUNT -> todayCountSpec
        }
    }
}
