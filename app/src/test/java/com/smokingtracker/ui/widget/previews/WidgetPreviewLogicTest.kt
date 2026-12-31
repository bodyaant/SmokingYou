package com.smokingtracker.ui.widget.previews

import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric
import com.smokingtracker.domain.statistics.PacingState
import com.smokingtracker.domain.statistics.SavingsData
import com.smokingtracker.domain.statistics.WhoRecoveryCalculator
import com.smokingtracker.domain.statistics.WhoRecoveryProgress
import com.smokingtracker.widget.WidgetDataSnapshot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Locale

class WidgetPreviewLogicTest {

    @Test
    fun `TimerWidgetPreviewLogic formats elapsed millis with seconds and clamps negatives`() {
        assertEquals("00:00:00", TimerWidgetPreviewLogic.formatTimerWithSeconds(-5000L, Locale.US))
        assertEquals("00:00:00", TimerWidgetPreviewLogic.formatTimerWithSeconds(0L, Locale.US))
        assertEquals("01:02:03", TimerWidgetPreviewLogic.formatTimerWithSeconds((3600 + 120 + 3) * 1000L, Locale.US))
        assertEquals("25:59:59", TimerWidgetPreviewLogic.formatTimerWithSeconds((25 * 3600 + 59 * 60 + 59) * 1000L, Locale.US))
    }

    @Test
    fun `TimerWidgetPreviewLogic resolves limit exceeded and expanded progress`() {
        val trackingWithin = WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 10, todayCount = 5)
        assertFalse(TimerWidgetPreviewLogic.isLimitExceeded(trackingWithin))
        assertEquals(0.5f, TimerWidgetPreviewLogic.resolveExpandedProgress(trackingWithin), 0.0001f)

        val trackingAtLimit = trackingWithin.copy(todayCount = 10)
        assertFalse(TimerWidgetPreviewLogic.isLimitExceeded(trackingAtLimit))
        assertEquals(1.0f, TimerWidgetPreviewLogic.resolveExpandedProgress(trackingAtLimit), 0.0001f)

        val trackingExceeded = trackingWithin.copy(todayCount = 12)
        assertTrue(TimerWidgetPreviewLogic.isLimitExceeded(trackingExceeded))
        assertEquals(1.0f, TimerWidgetPreviewLogic.resolveExpandedProgress(trackingExceeded), 0.0001f)

        val who = WhoRecoveryCalculator.calculateProgress(elapsedMinutes = 85f, hasAnchor = true)
        val trackingNoLimit = WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 0, todayCount = 4, whoProgress = who)
        assertFalse(TimerWidgetPreviewLogic.isLimitExceeded(trackingNoLimit))
        assertEquals(who.nextStageProgress, TimerWidgetPreviewLogic.resolveExpandedProgress(trackingNoLimit), 0.0001f)

        val smokeFree = WidgetDataSnapshot(appMode = AppMode.SMOKE_FREE, dailyLimit = 5, todayCount = 10, whoProgress = who)
        assertFalse(TimerWidgetPreviewLogic.isLimitExceeded(smokeFree))
        assertEquals(who.nextStageProgress, TimerWidgetPreviewLogic.resolveExpandedProgress(smokeFree), 0.0001f)
    }

    @Test
    fun `TimerWidgetPreviewLogic resolves secondary line specs across all metrics and pacing states`() {
        val whoInProgress = WhoRecoveryCalculator.calculateProgress(elapsedMinutes = 85f, hasAnchor = true)
        val whoAllDone = WhoRecoveryCalculator.calculateProgress(elapsedMinutes = 1_000_000f, hasAnchor = true)
        val base = WidgetDataSnapshot(
            appMode = AppMode.TRACKING,
            dailyLimit = 10,
            todayCount = 4,
            todayResistedCount = 2,
            savingsData = SavingsData(totalMoneySaved = 18.5f),
            currencySymbol = "$",
            whoProgress = whoInProgress,
        )

        val savings = TimerWidgetPreviewLogic.resolveSecondaryLineSpec(base, WidgetTimerSecondaryMetric.SAVINGS)
        assertEquals(
            TimerPreviewSecondaryLineSpec.Savings(18.5f, "$", TimerPreviewTone.RESIST),
            savings,
        )

        val milestoneDone = TimerWidgetPreviewLogic.resolveSecondaryLineSpec(
            base.copy(whoProgress = whoAllDone),
            WidgetTimerSecondaryMetric.NEXT_MILESTONE,
        )
        assertEquals(TimerPreviewSecondaryLineSpec.WhoAllDone(tone = TimerPreviewTone.RESIST), milestoneDone)
        assertEquals(TimerPreviewTone.RESIST, milestoneDone.tone)

        val milestoneNext = TimerWidgetPreviewLogic.resolveSecondaryLineSpec(
            base,
            WidgetTimerSecondaryMetric.NEXT_MILESTONE,
        )
        assertEquals(
            TimerPreviewSecondaryLineSpec.WhoNextMilestone(whoInProgress.remainingMinutes, tone = TimerPreviewTone.RESIST),
            milestoneNext,
        )
        assertEquals(TimerPreviewTone.RESIST, milestoneNext.tone)

        val milestoneEmpty = TimerWidgetPreviewLogic.resolveSecondaryLineSpec(
            base.copy(whoProgress = WhoRecoveryProgress.EMPTY),
            WidgetTimerSecondaryMetric.NEXT_MILESTONE,
        )
        assertEquals(
            TimerPreviewSecondaryLineSpec.WhoFallbackTodayCount(4, TimerPreviewTone.ACCENT),
            milestoneEmpty,
        )

        val waiting = PacingState.Waiting(
            nextAllowedMillis = 123456L,
            effectiveIntervalMs = 7200_000L,
            baseIntervalMs = 3600_000L,
            isExtended = true,
            extensionMillis = 3600_000L,
            remainingToday = 5,
            windowEndMillis = 999999L,
        )
        val waitingSpec = TimerWidgetPreviewLogic.resolveSecondaryLineSpec(
            base.copy(pacingState = waiting),
            WidgetTimerSecondaryMetric.NEXT_PACING,
        )
        assertEquals(
            TimerPreviewSecondaryLineSpec.PacingWaiting(123456L, true, 3600_000L, tone = TimerPreviewTone.ACCENT),
            waitingSpec,
        )
        assertEquals(TimerPreviewTone.ACCENT, waitingSpec.tone)
        val readySpec = TimerWidgetPreviewLogic.resolveSecondaryLineSpec(
            base.copy(
                pacingState = PacingState.Ready(
                    baseIntervalMs = 3600_000L,
                    remainingToday = 3,
                    isFirstOfDay = false,
                    extraWaitMillis = 0L,
                    windowEndMillis = 999999L,
                ),
            ),
            WidgetTimerSecondaryMetric.NEXT_PACING,
        )
        assertEquals(
            TimerPreviewSecondaryLineSpec.PacingReady(tone = TimerPreviewTone.RESIST),
            readySpec,
        )
        assertEquals(TimerPreviewTone.RESIST, readySpec.tone)
        assertEquals(
            TimerPreviewSecondaryLineSpec.PacingDayComplete(nextWakeMillis = 555L, tone = TimerPreviewTone.SECONDARY),
            TimerWidgetPreviewLogic.resolveSecondaryLineSpec(
                base.copy(
                    pacingState = PacingState.DayComplete(
                        nextWakeMillis = 555L,
                        baseIntervalMs = 3600_000L,
                        remainingToday = 0,
                    ),
                ),
                WidgetTimerSecondaryMetric.NEXT_PACING,
            ),
        )
        assertEquals(
            TimerPreviewSecondaryLineSpec.PacingOutsideHours(nextWakeMillis = 777L, tone = TimerPreviewTone.SECONDARY),
            TimerWidgetPreviewLogic.resolveSecondaryLineSpec(
                base.copy(
                    pacingState = PacingState.OutsideWakingHours(
                        nextWakeMillis = 777L,
                        baseIntervalMs = 3600_000L,
                    ),
                ),
                WidgetTimerSecondaryMetric.NEXT_PACING,
            ),
        )
        assertEquals(
            TimerPreviewSecondaryLineSpec.TodayCount(false, 12, 10, 2, TimerPreviewTone.ERROR),
            TimerWidgetPreviewLogic.resolveSecondaryLineSpec(
                base.copy(
                    todayCount = 12,
                    pacingState = PacingState.LimitReached(
                        nextWakeMillis = 888L,
                        baseIntervalMs = 3600_000L,
                    ),
                ),
                WidgetTimerSecondaryMetric.NEXT_PACING,
            ),
        )
        assertEquals(
            TimerPreviewSecondaryLineSpec.TodayCount(true, 0, 10, 5, TimerPreviewTone.RESIST),
            TimerWidgetPreviewLogic.resolveSecondaryLineSpec(
                base.copy(appMode = AppMode.SMOKE_FREE, todayCount = 0, todayResistedCount = 5, pacingState = PacingState.Disabled),
                WidgetTimerSecondaryMetric.NEXT_PACING,
            ),
        )
        assertEquals(
            TimerPreviewSecondaryLineSpec.TodayCount(false, 4, 10, 2, TimerPreviewTone.ACCENT),
            TimerWidgetPreviewLogic.resolveSecondaryLineSpec(base, WidgetTimerSecondaryMetric.TODAY_COUNT),
        )
        assertEquals(
            TimerPreviewSecondaryLineSpec.TodayCount(false, 12, 10, 2, TimerPreviewTone.ERROR),
            TimerWidgetPreviewLogic.resolveSecondaryLineSpec(base.copy(todayCount = 12), WidgetTimerSecondaryMetric.TODAY_COUNT),
        )
        assertEquals(
            TimerPreviewSecondaryLineSpec.TodayCount(true, 0, 10, 5, TimerPreviewTone.RESIST),
            TimerWidgetPreviewLogic.resolveSecondaryLineSpec(
                base.copy(appMode = AppMode.SMOKE_FREE, todayCount = 0, todayResistedCount = 5),
                WidgetTimerSecondaryMetric.TODAY_COUNT,
            ),
        )
    }

    @Test
    fun `QuickAddWidgetPreviewLogic resolves badge precedence and full shape alpha`() {
        assertEquals(
            QuickAddBadgeSpec.Counter(7),
            QuickAddWidgetPreviewLogic.resolveBadgeSpec(showCounter = true, showLabel = true, countValue = 7, labelRes = 42),
        )
        assertEquals(
            QuickAddBadgeSpec.Counter(7),
            QuickAddWidgetPreviewLogic.resolveBadgeSpec(showCounter = true, showLabel = false, countValue = 7, labelRes = 42),
        )
        assertEquals(
            QuickAddBadgeSpec.Label(42),
            QuickAddWidgetPreviewLogic.resolveBadgeSpec(showCounter = false, showLabel = true, countValue = 7, labelRes = 42),
        )
        assertEquals(
            QuickAddBadgeSpec.Label(null),
            QuickAddWidgetPreviewLogic.resolveBadgeSpec(showCounter = false, showLabel = true, countValue = 7, labelRes = null),
        )
        assertEquals(
            QuickAddBadgeSpec.Empty,
            QuickAddWidgetPreviewLogic.resolveBadgeSpec(showCounter = false, showLabel = false, countValue = 7, labelRes = 42),
        )

        assertEquals(1.0f, QuickAddWidgetPreviewLogic.resolveFullShapeAlpha(0), 0.0001f)
        assertEquals(1.0f, QuickAddWidgetPreviewLogic.resolveFullShapeAlpha(-10), 0.0001f)
        assertEquals(0.7f, QuickAddWidgetPreviewLogic.resolveFullShapeAlpha(1), 0.0001f)
        assertEquals(0.7f, QuickAddWidgetPreviewLogic.resolveFullShapeAlpha(20), 0.0001f)
        assertEquals(0.7f, QuickAddWidgetPreviewLogic.resolveFullShapeAlpha(70), 0.0001f)
        assertEquals(0.85f, QuickAddWidgetPreviewLogic.resolveFullShapeAlpha(85), 0.0001f)
        assertEquals(1.0f, QuickAddWidgetPreviewLogic.resolveFullShapeAlpha(100), 0.0001f)
    }

    @Test
    fun `DailySummaryWidgetPreviewLogic resolves progress limit state and 7 day counts`() {
        val who = WhoRecoveryCalculator.calculateProgress(elapsedMinutes = 85f, hasAnchor = true)
        assertEquals(
            0f,
            DailySummaryWidgetPreviewLogic.resolveProgress(
                WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 0, todayCount = 5, whoProgress = who),
            ),
            0.0001f,
        )
        assertEquals(
            0.6f,
            DailySummaryWidgetPreviewLogic.resolveProgress(
                WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 10, todayCount = 6, whoProgress = who),
            ),
            0.0001f,
        )
        assertEquals(
            1.0f,
            DailySummaryWidgetPreviewLogic.resolveProgress(
                WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 10, todayCount = 15, whoProgress = who),
            ),
            0.0001f,
        )
        assertEquals(
            who.nextStageProgress,
            DailySummaryWidgetPreviewLogic.resolveProgress(
                WidgetDataSnapshot(appMode = AppMode.SMOKE_FREE, dailyLimit = 10, todayCount = 6, whoProgress = who),
            ),
            0.0001f,
        )

        assertFalse(DailySummaryWidgetPreviewLogic.isLimitExceeded(WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 0, todayCount = 6)))
        assertFalse(DailySummaryWidgetPreviewLogic.isLimitExceeded(WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 5, todayCount = 4)))
        assertFalse(DailySummaryWidgetPreviewLogic.isLimitExceeded(WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 5, todayCount = 5)))
        assertTrue(DailySummaryWidgetPreviewLogic.isLimitExceeded(WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 5, todayCount = 6)))
        assertFalse(DailySummaryWidgetPreviewLogic.isLimitExceeded(WidgetDataSnapshot(appMode = AppMode.SMOKE_FREE, dailyLimit = 5, todayCount = 6)))

        assertEquals(
            listOf(0, 0, 0, 0, 0, 0, 0),
            DailySummaryWidgetPreviewLogic.normalizeSevenDayCounts(emptyList()),
        )
        assertEquals(
            listOf(1, 2, 3, 0, 0, 0, 0),
            DailySummaryWidgetPreviewLogic.normalizeSevenDayCounts(listOf(1, 2, 3)),
        )
        assertEquals(
            listOf(1, 2, 3, 4, 5, 6, 7),
            DailySummaryWidgetPreviewLogic.normalizeSevenDayCounts(listOf(1, 2, 3, 4, 5, 6, 7)),
        )
        assertEquals(
            listOf(1, 2, 3, 4, 5, 6, 7),
            DailySummaryWidgetPreviewLogic.normalizeSevenDayCounts(listOf(1, 2, 3, 4, 5, 6, 7, 8, 9)),
        )
    }

    @Test
    fun `Savings and HealthRecovery preview helpers clamp percentages and toggle goal visibility`() {
        assertEquals(0, SavingsWidgetPreviewLogic.goalPercent(-0.2f))
        assertEquals(38, SavingsWidgetPreviewLogic.goalPercent(0.376f))
        assertEquals(100, SavingsWidgetPreviewLogic.goalPercent(1.4f))
        assertFalse(SavingsWidgetPreviewLogic.shouldShowGoalSection(savingsShowGoal = false, savingsGoalAmount = 50f))
        assertFalse(SavingsWidgetPreviewLogic.shouldShowGoalSection(savingsShowGoal = true, savingsGoalAmount = 0f))
        assertTrue(SavingsWidgetPreviewLogic.shouldShowGoalSection(savingsShowGoal = true, savingsGoalAmount = 50f))

        assertEquals(0, HealthRecoveryWidgetPreviewLogic.progressPercent(-1f))
        assertEquals(67, HealthRecoveryWidgetPreviewLogic.progressPercent(0.666f))
        assertEquals(100, HealthRecoveryWidgetPreviewLogic.progressPercent(2.5f))
    }
}
