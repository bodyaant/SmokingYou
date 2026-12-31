package com.smokingtracker.widget

import com.smokingtracker.R
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric
import com.smokingtracker.domain.statistics.PacingState
import com.smokingtracker.domain.statistics.SavingsData
import com.smokingtracker.domain.statistics.WhoRecoveryCalculator
import com.smokingtracker.domain.statistics.WhoRecoveryProgress
import com.smokingtracker.ui.components.statistics.WhoRecoveryMilestone
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TimerWidgetFormatterTest {

    private val dayMs = TimerWidgetFormatter.DAY_MILLIS
    private val hourMs = 60L * 60L * 1000L
    private val minMs = 60L * 1000L

    @Test
    fun `selectLayoutVariant prioritizes expanded height then compact width then standard`() {
        assertEquals(TimerWidgetLayoutVariant.EXPANDED, TimerWidgetFormatter.selectLayoutVariant(120, 100))
        assertEquals(TimerWidgetLayoutVariant.EXPANDED, TimerWidgetFormatter.selectLayoutVariant(250, 140))
        assertEquals(TimerWidgetLayoutVariant.COMPACT, TimerWidgetFormatter.selectLayoutVariant(174, 99))
        assertEquals(TimerWidgetLayoutVariant.COMPACT, TimerWidgetFormatter.selectLayoutVariant(140, 40))
        assertEquals(TimerWidgetLayoutVariant.STANDARD, TimerWidgetFormatter.selectLayoutVariant(175, 99))
        assertEquals(
            TimerWidgetLayoutVariant.STANDARD,
            TimerWidgetFormatter.selectLayoutVariant(
                TimerWidgetFormatter.DEFAULT_MIN_WIDTH_DP,
                TimerWidgetFormatter.DEFAULT_MIN_HEIGHT_DP,
            ),
        )
    }

    @Test
    fun `calculateNextDayRolloverMillis handles null zero future mid day and exact boundary`() {
        val ref = 1_000_000L
        assertNull(TimerWidgetFormatter.calculateNextDayRolloverMillis(null, ref))
        assertEquals(ref + dayMs, TimerWidgetFormatter.calculateNextDayRolloverMillis(ref, ref))
        assertEquals(ref + dayMs, TimerWidgetFormatter.calculateNextDayRolloverMillis(ref, ref - 5 * hourMs))
        assertEquals(ref + dayMs, TimerWidgetFormatter.calculateNextDayRolloverMillis(ref, ref + 12 * hourMs))
        assertEquals(ref + 3L * dayMs, TimerWidgetFormatter.calculateNextDayRolloverMillis(ref, ref + 2L * dayMs))
    }

    @Test
    fun `resolveTimerDisplaySpec handles unregistered null anchor short elapsed and multi day modes`() {
        val ref = 5_000_000L
        val elapsedRealtime = 900_000_000L

        assertEquals(
            TimerWidgetDisplaySpec.NoEntries,
            TimerWidgetFormatter.resolveTimerDisplaySpec(
                isRegistered = false,
                referenceTimestamp = ref,
                nowMillis = ref + hourMs,
                nowElapsedRealtime = elapsedRealtime,
                showSeconds = false,
            ),
        )
        assertEquals(
            TimerWidgetDisplaySpec.NoEntries,
            TimerWidgetFormatter.resolveTimerDisplaySpec(
                isRegistered = true,
                referenceTimestamp = null,
                nowMillis = ref + hourMs,
                nowElapsedRealtime = elapsedRealtime,
                showSeconds = true,
            ),
        )

        // Future timestamp clamps to zero elapsed
        assertEquals(
            TimerWidgetDisplaySpec.LiveChronometer(baseElapsedRealtime = elapsedRealtime, daysPrefix = null),
            TimerWidgetFormatter.resolveTimerDisplaySpec(
                isRegistered = true,
                referenceTimestamp = ref + 10 * minMs,
                nowMillis = ref,
                nowElapsedRealtime = elapsedRealtime,
                showSeconds = false,
            ),
        )

        // Under 24h always uses live chronometer
        val shortElapsed = 5 * hourMs + 15 * minMs
        assertEquals(
            TimerWidgetDisplaySpec.LiveChronometer(
                baseElapsedRealtime = elapsedRealtime - shortElapsed,
                daysPrefix = null,
            ),
            TimerWidgetFormatter.resolveTimerDisplaySpec(
                isRegistered = true,
                referenceTimestamp = ref,
                nowMillis = ref + shortElapsed,
                nowElapsedRealtime = elapsedRealtime,
                showSeconds = false,
            ),
        )

        // Multi-day without seconds renders static compact text
        val multiDayElapsed = 2L * dayMs + 4L * hourMs + 30L * minMs
        assertEquals(
            TimerWidgetDisplaySpec.CompactStatic(elapsedMs = multiDayElapsed),
            TimerWidgetFormatter.resolveTimerDisplaySpec(
                isRegistered = true,
                referenceTimestamp = ref,
                nowMillis = ref + multiDayElapsed,
                nowElapsedRealtime = elapsedRealtime,
                showSeconds = false,
            ),
        )

        // Multi-day with seconds uses live chronometer with days prefix and remainder base
        val remainder = 4L * hourMs + 30L * minMs
        assertEquals(
            TimerWidgetDisplaySpec.LiveChronometer(
                baseElapsedRealtime = elapsedRealtime - remainder,
                daysPrefix = 2L,
            ),
            TimerWidgetFormatter.resolveTimerDisplaySpec(
                isRegistered = true,
                referenceTimestamp = ref,
                nowMillis = ref + multiDayElapsed,
                nowElapsedRealtime = elapsedRealtime,
                showSeconds = true,
            ),
        )

        assertEquals("2d %s", TimerWidgetFormatter.formatChronometerDaysPattern(2L, "d"))
    }

    @Test
    fun `resolveSecondaryLineSpec covers today count savings who milestone and all pacing states`() {
        val trackingNormal = WidgetDataSnapshot(
            isRegistered = true,
            appMode = AppMode.TRACKING,
            dailyLimit = 10,
            todayCount = 4,
            todayResistedCount = 2,
            savingsData = SavingsData(totalMoneySaved = 14.5f),
            currencySymbol = "€",
        )
        assertEquals(
            TimerSecondaryLineSpec.TodayCount(
                isSmokeFree = false,
                todayCount = 4,
                dailyLimit = 10,
                todayResistedCount = 2,
                tone = TimerWidgetTone.ACCENT,
            ),
            TimerWidgetFormatter.resolveSecondaryLineSpec(trackingNormal, WidgetTimerSecondaryMetric.TODAY_COUNT),
        )
        assertEquals(
            TimerSecondaryLineSpec.Savings(amount = 14.5f, currencySymbol = "€", tone = TimerWidgetTone.RESIST),
            TimerWidgetFormatter.resolveSecondaryLineSpec(trackingNormal, WidgetTimerSecondaryMetric.SAVINGS),
        )

        val trackingAtLimit = trackingNormal.copy(todayCount = 10)
        assertEquals(
            TimerWidgetTone.ACCENT,
            TimerWidgetFormatter.resolveSecondaryLineSpec(trackingAtLimit, WidgetTimerSecondaryMetric.TODAY_COUNT).tone,
        )

        val trackingExceeded = trackingNormal.copy(todayCount = 11)
        assertEquals(
            TimerWidgetTone.LIMIT_EXCEEDED,
            TimerWidgetFormatter.resolveSecondaryLineSpec(trackingExceeded, WidgetTimerSecondaryMetric.TODAY_COUNT).tone,
        )

        val trackingNoLimit = trackingNormal.copy(dailyLimit = 0, todayCount = 20)
        assertEquals(
            TimerWidgetTone.ACCENT,
            TimerWidgetFormatter.resolveSecondaryLineSpec(trackingNoLimit, WidgetTimerSecondaryMetric.TODAY_COUNT).tone,
        )

        val smokeFreeWithHighCount = trackingNormal.copy(
            appMode = AppMode.SMOKE_FREE,
            todayCount = 15,
            dailyLimit = 5,
            todayResistedCount = 7,
        )
        assertEquals(
            TimerSecondaryLineSpec.TodayCount(
                isSmokeFree = true,
                todayCount = 15,
                dailyLimit = 5,
                todayResistedCount = 7,
                tone = TimerWidgetTone.RESIST,
            ),
            TimerWidgetFormatter.resolveSecondaryLineSpec(smokeFreeWithHighCount, WidgetTimerSecondaryMetric.TODAY_COUNT),
        )

        // WHO milestone precedence: null nextMilestone falls back even if allCompleted is true
        val nullMilestoneAllDone = trackingExceeded.copy(
            whoProgress = WhoRecoveryProgress(
                completedCount = 12,
                totalCount = 12,
                overallPercent = 100,
                nextMilestone = null,
                nextStageProgress = 1f,
                remainingMinutes = 0,
                allCompleted = true,
            ),
        )
        assertEquals(
            TimerSecondaryLineSpec.TodayCount(
                isSmokeFree = false,
                todayCount = 11,
                dailyLimit = 10,
                todayResistedCount = 2,
                tone = TimerWidgetTone.LIMIT_EXCEEDED,
            ),
            TimerWidgetFormatter.resolveSecondaryLineSpec(nullMilestoneAllDone, WidgetTimerSecondaryMetric.NEXT_MILESTONE),
        )

        val sampleMilestone = WhoRecoveryMilestone(R.string.who_bp_desc, R.string.who_bp_time, 20f)
        val whoAllDone = trackingNormal.copy(
            whoProgress = WhoRecoveryProgress(
                completedCount = 12,
                totalCount = 12,
                overallPercent = 100,
                nextMilestone = sampleMilestone,
                nextStageProgress = 1f,
                remainingMinutes = 0,
                allCompleted = true,
            ),
        )
        assertEquals(
            TimerSecondaryLineSpec.WhoAllDone(),
            TimerWidgetFormatter.resolveSecondaryLineSpec(whoAllDone, WidgetTimerSecondaryMetric.NEXT_MILESTONE),
        )

        val whoInProgress = trackingNormal.copy(
            whoProgress = WhoRecoveryCalculator.calculateProgress(elapsedMinutes = 10f, hasAnchor = true),
        )
        assertEquals(
            TimerSecondaryLineSpec.WhoNextMilestone(remainingMinutes = 10),
            TimerWidgetFormatter.resolveSecondaryLineSpec(whoInProgress, WidgetTimerSecondaryMetric.NEXT_MILESTONE),
        )

        // Pacing states
        val waiting = PacingState.Waiting(
            nextAllowedMillis = 123_456L,
            effectiveIntervalMs = 2 * hourMs,
            baseIntervalMs = hourMs,
            isExtended = true,
            extensionMillis = hourMs,
            remainingToday = 4,
            windowEndMillis = 999_999L,
        )
        assertEquals(
            TimerSecondaryLineSpec.PacingWaiting(
                nextAllowedMillis = 123_456L,
                isExtended = true,
                extensionMillis = hourMs,
            ),
            TimerWidgetFormatter.resolveSecondaryLineSpec(
                trackingNormal.copy(pacingState = waiting),
                WidgetTimerSecondaryMetric.NEXT_PACING,
            ),
        )
        assertEquals(
            TimerSecondaryLineSpec.PacingReady(),
            TimerWidgetFormatter.resolveSecondaryLineSpec(
                trackingNormal.copy(
                    pacingState = PacingState.Ready(
                        baseIntervalMs = hourMs,
                        remainingToday = 3,
                        isFirstOfDay = false,
                        extraWaitMillis = 0L,
                        windowEndMillis = 999_999L,
                    ),
                ),
                WidgetTimerSecondaryMetric.NEXT_PACING,
            ),
        )
        assertEquals(
            TimerSecondaryLineSpec.PacingDayComplete(nextWakeMillis = 777L),
            TimerWidgetFormatter.resolveSecondaryLineSpec(
                trackingNormal.copy(
                    pacingState = PacingState.DayComplete(
                        nextWakeMillis = 777L,
                        baseIntervalMs = hourMs,
                        remainingToday = 0,
                    ),
                ),
                WidgetTimerSecondaryMetric.NEXT_PACING,
            ),
        )
        assertEquals(
            TimerSecondaryLineSpec.PacingOutsideHours(nextWakeMillis = 888L),
            TimerWidgetFormatter.resolveSecondaryLineSpec(
                trackingNormal.copy(
                    pacingState = PacingState.OutsideWakingHours(
                        nextWakeMillis = 888L,
                        baseIntervalMs = hourMs,
                    ),
                ),
                WidgetTimerSecondaryMetric.NEXT_PACING,
            ),
        )
        assertEquals(
            TimerSecondaryLineSpec.TodayCount(
                isSmokeFree = false,
                todayCount = 11,
                dailyLimit = 10,
                todayResistedCount = 2,
                tone = TimerWidgetTone.LIMIT_EXCEEDED,
            ),
            TimerWidgetFormatter.resolveSecondaryLineSpec(
                trackingExceeded.copy(
                    pacingState = PacingState.LimitReached(
                        nextWakeMillis = 999L,
                        baseIntervalMs = hourMs,
                    ),
                ),
                WidgetTimerSecondaryMetric.NEXT_PACING,
            ),
        )
        assertEquals(
            TimerSecondaryLineSpec.TodayCount(
                isSmokeFree = false,
                todayCount = 4,
                dailyLimit = 10,
                todayResistedCount = 2,
                tone = TimerWidgetTone.ACCENT,
            ),
            TimerWidgetFormatter.resolveSecondaryLineSpec(
                trackingNormal.copy(pacingState = PacingState.Disabled),
                WidgetTimerSecondaryMetric.NEXT_PACING,
            ),
        )
    }

    @Test
    fun `resolveExpandedBadgeSpec handles smoke free tracking limit and no limit`() {
        assertEquals(
            TimerExpandedBadgeSpec.SmokeFreeResisted(todayResistedCount = 6),
            TimerWidgetFormatter.resolveExpandedBadgeSpec(
                WidgetDataSnapshot(appMode = AppMode.SMOKE_FREE, todayResistedCount = 6, dailyLimit = 5, todayCount = 9),
            ),
        )
        assertEquals(
            TimerExpandedBadgeSpec.TrackingLimit(todayCount = 10, dailyLimit = 10, tone = TimerWidgetTone.ACCENT),
            TimerWidgetFormatter.resolveExpandedBadgeSpec(
                WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 10, todayCount = 10),
            ),
        )
        assertEquals(
            TimerExpandedBadgeSpec.TrackingLimit(todayCount = 12, dailyLimit = 10, tone = TimerWidgetTone.LIMIT_EXCEEDED),
            TimerWidgetFormatter.resolveExpandedBadgeSpec(
                WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 10, todayCount = 12),
            ),
        )
        assertEquals(
            TimerExpandedBadgeSpec.TrackingCount(todayCount = 3),
            TimerWidgetFormatter.resolveExpandedBadgeSpec(
                WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 0, todayCount = 3),
            ),
        )
        assertEquals("4 / 10", TimerWidgetFormatter.formatExpandedRatioBadge(4, 10))
    }

    @Test
    fun `resolveExpandedProgressSpec clamps limit progress and falls back to who progress`() {
        val trackingUnder = TimerWidgetFormatter.resolveExpandedProgressSpec(
            WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 10, todayCount = 4),
        )
        assertEquals(0.4f, trackingUnder.progress, 0.0001f)
        assertFalse(trackingUnder.isLimitExceeded)
        assertEquals(TimerExpandedProgressLabelSpec.DailyLimit(4, 10), trackingUnder.labelSpec)

        val trackingOver = TimerWidgetFormatter.resolveExpandedProgressSpec(
            WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 10, todayCount = 15),
        )
        assertEquals(1f, trackingOver.progress, 0.0001f)
        assertTrue(trackingOver.isLimitExceeded)
        assertEquals(TimerExpandedProgressLabelSpec.DailyLimit(15, 10), trackingOver.labelSpec)

        val noAnchorWho = TimerWidgetFormatter.resolveExpandedProgressSpec(
            WidgetDataSnapshot(appMode = AppMode.TRACKING, dailyLimit = 0, whoProgress = WhoRecoveryProgress.EMPTY),
        )
        assertEquals(0f, noAnchorWho.progress, 0.0001f)
        assertFalse(noAnchorWho.isLimitExceeded)
        assertEquals(TimerExpandedProgressLabelSpec.WhoFallbackTitle, noAnchorWho.labelSpec)

        val whoActive = WhoRecoveryCalculator.calculateProgress(elapsedMinutes = 10f, hasAnchor = true)
        val smokeFreeActive = TimerWidgetFormatter.resolveExpandedProgressSpec(
            WidgetDataSnapshot(appMode = AppMode.SMOKE_FREE, dailyLimit = 10, todayCount = 12, whoProgress = whoActive),
        )
        assertEquals(0.5f, smokeFreeActive.progress, 0.0001f)
        assertFalse(smokeFreeActive.isLimitExceeded)
        assertEquals(
            TimerExpandedProgressLabelSpec.WhoNextMilestone(R.string.who_bp_desc, 10),
            smokeFreeActive.labelSpec,
        )

        val whoComplete = WhoRecoveryCalculator.calculateProgress(elapsedMinutes = 600_000f, hasAnchor = true)
        val smokeFreeDone = TimerWidgetFormatter.resolveExpandedProgressSpec(
            WidgetDataSnapshot(appMode = AppMode.SMOKE_FREE, whoProgress = whoComplete),
        )
        assertEquals(1f, smokeFreeDone.progress, 0.0001f)
        assertFalse(smokeFreeDone.isLimitExceeded)
        assertEquals(TimerExpandedProgressLabelSpec.WhoAllComplete, smokeFreeDone.labelSpec)
    }

    @Test
    fun `resolveActionsSpec covers unregistered smoke free and tracking resist flag combinations`() {
        assertEquals(
            TimerWidgetActionsSpec(
                compactPrimaryAction = CompactPrimaryAction.NONE,
                showStandardResist = false,
                showStandardAdd = false,
                showStandardPause = false,
                showExpandedPause = false,
                showExpandedResist = false,
                showExpandedAdd = false,
            ),
            TimerWidgetFormatter.resolveActionsSpec(isRegistered = false, isSmokeFreeMode = false, showResistButton = true),
        )
        assertEquals(
            TimerWidgetActionsSpec(
                compactPrimaryAction = CompactPrimaryAction.RESIST,
                showStandardResist = true,
                showStandardAdd = false,
                showStandardPause = true,
                showExpandedPause = true,
                showExpandedResist = true,
                showExpandedAdd = false,
            ),
            TimerWidgetFormatter.resolveActionsSpec(isRegistered = true, isSmokeFreeMode = true, showResistButton = false),
        )
        assertEquals(
            TimerWidgetActionsSpec(
                compactPrimaryAction = CompactPrimaryAction.QUICK_ADD,
                showStandardResist = false,
                showStandardAdd = true,
                showStandardPause = false,
                showExpandedPause = true,
                showExpandedResist = false,
                showExpandedAdd = true,
            ),
            TimerWidgetFormatter.resolveActionsSpec(isRegistered = true, isSmokeFreeMode = false, showResistButton = false),
        )
        assertEquals(
            TimerWidgetActionsSpec(
                compactPrimaryAction = CompactPrimaryAction.QUICK_ADD,
                showStandardResist = true,
                showStandardAdd = true,
                showStandardPause = false,
                showExpandedPause = true,
                showExpandedResist = true,
                showExpandedAdd = true,
            ),
            TimerWidgetFormatter.resolveActionsSpec(isRegistered = true, isSmokeFreeMode = false, showResistButton = true),
        )
    }

    @Test
    fun `resolveToneColor maps each tone to the matching palette color`() {
        val palette = WidgetResolvedPalette(
            containerBg = 0,
            subContainerBg = 0,
            primaryText = 0,
            secondaryText = 0xFF444444.toInt(),
            accentBg = 0,
            accentContent = 0xFF111111.toInt(),
            resistBg = 0,
            resistContent = 0xFF222222.toInt(),
            secondaryActionBg = 0,
            secondaryActionContent = 0,
            limitExceededText = 0xFF333333.toInt(),
            progressTrack = 0,
            progressFill = 0,
            chartBar = 0,
            chartBarToday = 0,
            chartLimitLine = 0,
            opacityPercent = 100,
            backgroundAlpha = 255,
            isTransparent = false,
            isDark = false,
        )
        assertEquals(0xFF111111.toInt(), TimerWidgetFormatter.resolveToneColor(TimerWidgetTone.ACCENT, palette))
        assertEquals(0xFF222222.toInt(), TimerWidgetFormatter.resolveToneColor(TimerWidgetTone.RESIST, palette))
        assertEquals(0xFF333333.toInt(), TimerWidgetFormatter.resolveToneColor(TimerWidgetTone.LIMIT_EXCEEDED, palette))
        assertEquals(0xFF444444.toInt(), TimerWidgetFormatter.resolveToneColor(TimerWidgetTone.SECONDARY, palette))
    }
}
