package com.smokingtracker.domain.statistics

import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.daysBetween
import com.smokingtracker.groupCountByDay
import com.smokingtracker.hourOfDay
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.startOfWeek
import com.smokingtracker.toLocalDate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

data class WeeklyBarPoint(
    val weekStart: LocalDate,
    val totalCount: Int,
    val dailyAverage: Float,
    val isCurrentWeek: Boolean,
)

data class ConsumptionDetailAnalytics(
    val cleanDays: Int,
    val inLimitDays: Int,
    val overLimitDays: Int,
    val weeklyBars: List<WeeklyBarPoint>,
)

data class DayCleanStatus(
    val date: LocalDate,
    val count: Int,
    val isClean: Boolean,
    val isTracked: Boolean,
)

data class StreakSegment(
    val days: Int,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val isCurrent: Boolean,
)

data class StreakDetailAnalytics(
    val recentDays: List<DayCleanStatus>,
    val cleanDaysInWindow: Int,
    val trackedDaysInWindow: Int,
    val topStreaks: List<StreakSegment>,
)

enum class IntervalBucketKind {
    UNDER_30M,
    M30_TO_60,
    H1_TO_2,
    H2_TO_4,
    OVER_4H,
}

data class IntervalBucket(
    val kind: IntervalBucketKind,
    val count: Int,
)

data class DailyIntervalPoint(
    val date: LocalDate,
    val avgMinutes: Int,
)

data class IntervalDetailAnalytics(
    val buckets: List<IntervalBucket>,
    val recentDailyAverages: List<DailyIntervalPoint>,
)

data class TriggerCount(
    val key: String,
    val count: Int,
)

data class DailyCountPoint(
    val date: LocalDate,
    val count: Int,
)

data class ResistedDetailAnalytics(
    val nightCount: Int,
    val morningCount: Int,
    val afternoonCount: Int,
    val eveningCount: Int,
    val last7Days: List<DailyCountPoint>,
    val topTriggers: List<TriggerCount>,
)

data class SavingsProjectionAnalytics(
    val dailyMoneyRate: Float,
    val monthMoney: Float,
    val quarterMoney: Float,
    val halfYearMoney: Float,
    val yearMoney: Float,
    val estimatedDaysToGoal: Int?,
    val dailyLifeMinutesRate: Float,
    val monthLifeMinutes: Int,
    val quarterLifeMinutes: Int,
    val halfYearLifeMinutes: Int,
    val yearLifeMinutes: Int,
)

object StatDetailAnalyticsCalculator {

    private const val RECENT_STREAK_WINDOW_DAYS = 28
    private const val WEEKLY_TREND_COUNT = 6

    fun calculateConsumptionDetail(
        entries: List<Long>,
        trackingSinceMillis: Long?,
        dailyLimit: Int,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
        appMode: AppMode = AppMode.TRACKING,
        quitDateMillis: Long = 0L,
    ): ConsumptionDetailAnalytics {
        val today = toLocalDate(nowMillis, zoneId)
        val isSmokeFree = appMode == AppMode.SMOKE_FREE
        val effectiveLimit = if (isSmokeFree) 0 else dailyLimit.coerceAtLeast(0)
        val validQuitMillis = if (isSmokeFree) quitDateMillis.takeIf { it in 1L..nowMillis } else null
        val validEntries = if (validQuitMillis != null) {
            entries.filter { it in validQuitMillis..nowMillis }
        } else {
            entries.filter { it in 1L..nowMillis }
        }
        val countsByDay = groupCountByDay(validEntries, zoneId)

        val firstDate = if (validQuitMillis != null) {
            toLocalDate(validQuitMillis, zoneId).let { if (it.isAfter(today)) today else it }
        } else {
            listOfNotNull(
                trackingSinceMillis?.takeIf { it in 1L..nowMillis }?.let { toLocalDate(it, zoneId) },
                countsByDay.keys.minOrNull(),
            ).minOrNull()?.let { if (it.isAfter(today)) today else it }
        }

        var cleanDays = 0
        var inLimitDays = 0
        var overLimitDays = 0
        if (firstDate != null) {
            var cursor: LocalDate = firstDate
            while (!cursor.isAfter(today)) {
                val c = countsByDay[cursor] ?: 0
                when {
                    c == 0 -> cleanDays++
                    effectiveLimit > 0 && c > effectiveLimit -> overLimitDays++
                    else -> inLimitDays++
                }
                cursor = cursor.plusDays(1)
            }
        }

        val currentWeekStart = startOfWeek(today, firstDayOfWeek)
        val weeklyBars = (WEEKLY_TREND_COUNT - 1 downTo 0).map { weeksAgo ->
            val weekStart = currentWeekStart.minusWeeks(weeksAgo.toLong())
            val isCurrent = weeksAgo == 0
            val daysInSpan = if (isCurrent) {
                (daysBetween(weekStart, today).toInt() + 1).coerceIn(1, 7)
            } else {
                7
            }
            var sum = 0
            for (d in 0 until daysInSpan) {
                sum += countsByDay[weekStart.plusDays(d.toLong())] ?: 0
            }
            WeeklyBarPoint(
                weekStart = weekStart,
                totalCount = sum,
                dailyAverage = sum.toFloat() / daysInSpan.toFloat(),
                isCurrentWeek = isCurrent,
            )
        }

        return ConsumptionDetailAnalytics(
            cleanDays = cleanDays,
            inLimitDays = inLimitDays,
            overLimitDays = overLimitDays,
            weeklyBars = weeklyBars,
        )
    }

    fun calculateStreakDetail(
        entries: List<Long>,
        trackingSinceMillis: Long?,
        appMode: AppMode = AppMode.TRACKING,
        quitDateMillis: Long = 0L,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
    ): StreakDetailAnalytics {
        val today = toLocalDate(nowMillis, zoneId)
        val validEntries = entries.filter { it in 1L..nowMillis }.sorted()

        val validQuitMillis = if (appMode == AppMode.SMOKE_FREE) {
            quitDateMillis.takeIf { it in 1L..nowMillis }
        } else {
            null
        }
        val validQuitDate = validQuitMillis?.let { toLocalDate(it, zoneId) }

        // On quit day itself, pre-quit cigarettes earlier in the day must not mark the smoke-free day dirty.
        val entriesForCleanGrid = if (validQuitMillis != null) {
            val quitDayStart = validQuitDate?.let { startOfDayMillis(it, zoneId) } ?: 0L
            validEntries.filter { ts ->
                ts !in quitDayStart until validQuitMillis
            }
        } else {
            validEntries
        }
        val countsByDay = groupCountByDay(entriesForCleanGrid, zoneId)

        val firstTrackedDate = listOfNotNull(
            validQuitDate,
            trackingSinceMillis?.takeIf { it in 1L..nowMillis }?.let { toLocalDate(it, zoneId) },
            validEntries.firstOrNull()?.let { toLocalDate(it, zoneId) },
        ).minOrNull()?.let { if (it.isAfter(today)) today else it }

        val windowStart = today.minusDays((RECENT_STREAK_WINDOW_DAYS - 1).toLong())
        val recentDays = (0 until RECENT_STREAK_WINDOW_DAYS).map { offset ->
            val date = windowStart.plusDays(offset.toLong())
            val isTracked = firstTrackedDate != null && !date.isBefore(firstTrackedDate)
            val count = countsByDay[date] ?: 0
            DayCleanStatus(
                date = date,
                count = count,
                isClean = isTracked && count == 0,
                isTracked = isTracked,
            )
        }
        val trackedInWindow = recentDays.count { it.isTracked }
        val cleanInWindow = recentDays.count { it.isClean }

        val segments = mutableListOf<StreakSegment>()
        fun appendSegment(startMs: Long, endMs: Long, isCurrent: Boolean) {
            val elapsedMs = (endMs - startMs).coerceAtLeast(0L)
            val days = (elapsedMs / SmokeFreeAnchorResolver.DAY_MILLIS)
                .coerceIn(0L, Int.MAX_VALUE.toLong())
                .toInt()
            if (days > 0) {
                segments += StreakSegment(
                    days = days,
                    startDate = toLocalDate(startMs, zoneId),
                    endDate = toLocalDate(endMs, zoneId),
                    isCurrent = isCurrent,
                )
            }
        }

        if (validQuitMillis != null) {
            val preQuitEntries = validEntries.filter { it < validQuitMillis }
            val postQuitEntries = validEntries.filter { it >= validQuitMillis }
            for (i in 0 until preQuitEntries.size - 1) {
                appendSegment(preQuitEntries[i], preQuitEntries[i + 1], isCurrent = false)
            }
            if (postQuitEntries.isNotEmpty()) {
                appendSegment(validQuitMillis, postQuitEntries.first(), isCurrent = false)
                for (i in 0 until postQuitEntries.size - 1) {
                    appendSegment(postQuitEntries[i], postQuitEntries[i + 1], isCurrent = false)
                }
                appendSegment(postQuitEntries.last(), nowMillis, isCurrent = true)
            } else {
                appendSegment(validQuitMillis, nowMillis, isCurrent = true)
            }
        } else if (appMode == AppMode.SMOKE_FREE) {
            for (i in 0 until validEntries.size - 1) {
                appendSegment(validEntries[i], validEntries[i + 1], isCurrent = false)
            }
            val anchor = SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = quitDateMillis,
                lastSmokedTimestamp = validEntries.lastOrNull(),
                firstAppLaunchMillis = trackingSinceMillis,
                nowMillis = nowMillis,
            )
            if (anchor != null) {
                appendSegment(anchor, nowMillis, isCurrent = true)
            }
        } else if (validEntries.isNotEmpty()) {
            for (i in 0 until validEntries.size - 1) {
                appendSegment(validEntries[i], validEntries[i + 1], isCurrent = false)
            }
            appendSegment(validEntries.last(), nowMillis, isCurrent = true)
        }

        val topStreaks = segments
            .sortedWith(compareByDescending<StreakSegment> { it.days }.thenByDescending { it.endDate })
            .take(3)

        return StreakDetailAnalytics(
            recentDays = recentDays,
            cleanDaysInWindow = cleanInWindow,
            trackedDaysInWindow = trackedInWindow,
            topStreaks = topStreaks,
        )
    }

    fun calculateIntervalDetail(
        entries: List<Long>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
        applySleepFilter: Boolean = true,
    ): IntervalDetailAnalytics {
        val sorted = entries.filter { it in 1L..nowMillis }.sorted()
        val bucketCounts = IntArray(IntervalBucketKind.entries.size)
        val perDayIntervals = mutableMapOf<LocalDate, MutableList<Int>>()

        for (i in 0 until sorted.size - 1) {
            val diffMs = sorted[i + 1] - sorted[i]
            if (diffMs <= 0L) continue
            if (applySleepFilter && diffMs >= TimeDistributionCalculator.SLEEP_THRESHOLD_MS) continue
            val minutes = (diffMs / 60_000L).coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
            val bucketIdx = when {
                minutes < 30 -> IntervalBucketKind.UNDER_30M.ordinal
                minutes < 60 -> IntervalBucketKind.M30_TO_60.ordinal
                minutes < 120 -> IntervalBucketKind.H1_TO_2.ordinal
                minutes < 240 -> IntervalBucketKind.H2_TO_4.ordinal
                else -> IntervalBucketKind.OVER_4H.ordinal
            }
            bucketCounts[bucketIdx]++
            val day = toLocalDate(sorted[i + 1], zoneId)
            perDayIntervals.getOrPut(day) { mutableListOf() }.add(minutes)
        }

        val buckets = IntervalBucketKind.entries.map { kind ->
            IntervalBucket(kind = kind, count = bucketCounts[kind.ordinal])
        }
        val recentDailyAverages = perDayIntervals.entries
            .sortedBy { it.key }
            .takeLast(7)
            .map { (date, list) ->
                DailyIntervalPoint(
                    date = date,
                    avgMinutes = list.average().roundToInt(),
                )
            }

        return IntervalDetailAnalytics(
            buckets = buckets,
            recentDailyAverages = recentDailyAverages,
        )
    }

    fun calculateResistedDetail(
        resistedEntities: List<SmokingEntryEntity>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
    ): ResistedDetailAnalytics {
        val valid = resistedEntities.filter { it.timestamp in 1L..nowMillis }
        var night = 0
        var morning = 0
        var afternoon = 0
        var evening = 0

        val triggerCountsByNormalized = mutableMapOf<String, Int>()
        val canonicalKeysByNormalized = mutableMapOf<String, String>()
        val countsByDay = mutableMapOf<LocalDate, Int>()

        for (entry in valid) {
            when (hourOfDay(entry.timestamp, zoneId)) {
                in 0..5 -> night++
                in 6..11 -> morning++
                in 12..17 -> afternoon++
                else -> evening++
            }
            val date = toLocalDate(entry.timestamp, zoneId)
            countsByDay[date] = (countsByDay[date] ?: 0) + 1

            val rawTrig = entry.trigger ?: continue
            val canonical = TriggerItem.canonicalKey(rawTrig)
            if (canonical.isNotEmpty()) {
                val normKey = canonical.lowercase(Locale.ROOT)
                canonicalKeysByNormalized.putIfAbsent(normKey, canonical)
                triggerCountsByNormalized[normKey] = (triggerCountsByNormalized[normKey] ?: 0) + 1
            }
        }

        val today = toLocalDate(nowMillis, zoneId)
        val last7Days = (6 downTo 0).map { daysAgo ->
            val date = today.minusDays(daysAgo.toLong())
            DailyCountPoint(date = date, count = countsByDay[date] ?: 0)
        }

        val topTriggers = triggerCountsByNormalized.entries
            .map { (normKey, count) ->
                TriggerCount(key = canonicalKeysByNormalized.getValue(normKey), count = count)
            }
            .sortedWith(compareByDescending<TriggerCount> { it.count }.thenBy { it.key.lowercase(Locale.ROOT) })
            .take(4)

        return ResistedDetailAnalytics(
            nightCount = night,
            morningCount = morning,
            afternoonCount = afternoon,
            eveningCount = evening,
            last7Days = last7Days,
            topTriggers = topTriggers,
        )
    }

    fun resolveEffectiveDailyAvgForProjections(
        appMode: AppMode,
        quitDateMillis: Long,
        entries: List<Long>,
        baselineCurrentAvg7Days: Float?,
        overallAvgPerDay: Float,
        nowMillis: Long = System.currentTimeMillis(),
    ): Float = if (appMode == AppMode.SMOKE_FREE) {
        val validQuit = quitDateMillis.takeIf { it in 1L..nowMillis }
        if (validQuit != null) {
            val fullDays = ((nowMillis - validQuit) / SmokeFreeAnchorResolver.DAY_MILLIS).coerceAtLeast(1L)
            entries.count { it in validQuit..nowMillis }.toFloat() / fullDays.toFloat()
        } else {
            0f
        }
    } else {
        baselineCurrentAvg7Days ?: overallAvgPerDay
    }

    fun calculateProjections(
        moneySaved: Float,
        lifeMinutesSaved: Int,
        packPrice: Float,
        packSize: Int,
        dailyAvg: Float,
        dailyLimit: Int,
        baselineDailyAvg: Int,
        trackingDays: Int,
        savingsGoalAmount: Float,
        @Suppress("UNUSED_PARAMETER") appMode: AppMode = AppMode.TRACKING,
    ): SavingsProjectionAnalytics {
        val pricePerCig = SavingsCalculator.sanitizePricePerCigarette(packPrice, packSize).toFloat()
        val referenceDailyTarget = SavingsCalculator.resolveEffectiveDailyNorm(
            dailyLimit = dailyLimit,
            historicalDailyAvg = baselineDailyAvg,
        ).toFloat()
        val targetBasedRate = if (referenceDailyTarget > 0f) {
            (referenceDailyTarget - dailyAvg.coerceAtLeast(0f)).coerceAtLeast(0f)
        } else {
            0f
        }
        val historicalFallbackRate = if (trackingDays > 0 && lifeMinutesSaved > 0) {
            (lifeMinutesSaved.toFloat() / SavingsCalculator.MINUTES_PER_CIGARETTE.toFloat()) /
                trackingDays.coerceAtLeast(1).toFloat()
        } else {
            0f
        }
        val effectiveAvoidedRate = if (targetBasedRate > 0f) targetBasedRate else historicalFallbackRate
        val dailyMoneyRate = when {
            effectiveAvoidedRate > 0f && pricePerCig > 0f -> effectiveAvoidedRate * pricePerCig
            trackingDays > 0 && moneySaved > 0f -> moneySaved / trackingDays.coerceAtLeast(1).toFloat()
            else -> 0f
        }
        val dailyLifeRate = effectiveAvoidedRate * SavingsCalculator.MINUTES_PER_CIGARETTE.toFloat()

        val estimatedDaysToGoal = if (
            savingsGoalAmount > 0f &&
            moneySaved < savingsGoalAmount &&
            dailyMoneyRate > 0.01f
        ) {
            ceil(((savingsGoalAmount - moneySaved) / dailyMoneyRate).toDouble())
                .toLong()
                .coerceIn(1L, 36_500L)
                .toInt()
        } else {
            null
        }

        return SavingsProjectionAnalytics(
            dailyMoneyRate = dailyMoneyRate,
            monthMoney = dailyMoneyRate * 30f,
            quarterMoney = dailyMoneyRate * 91.25f,
            halfYearMoney = dailyMoneyRate * 182.5f,
            yearMoney = dailyMoneyRate * 365f,
            estimatedDaysToGoal = estimatedDaysToGoal,
            dailyLifeMinutesRate = dailyLifeRate,
            monthLifeMinutes = (dailyLifeRate * 30f).roundToInt(),
            quarterLifeMinutes = (dailyLifeRate * 91.25f).roundToInt(),
            halfYearLifeMinutes = (dailyLifeRate * 182.5f).roundToInt(),
            yearLifeMinutes = (dailyLifeRate * 365f).roundToInt(),
        )
    }
}
