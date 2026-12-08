package com.smokingtracker.domain.statistics

import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.daysBetween
import com.smokingtracker.groupCountByDay
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.toLocalDate
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class SmokingBaselineAnalytics(
    val baselineDailyAvg: Int,
    val smokingYears: Float,
    val totalYearsInt: Int,
    val totalMonthsInt: Int,
    val packYears: Float,
    val riskLevel: PackYearsRiskLevel,
    val pastCigarettes: Long,
    val pastMoneySpent: Double,
    val currentAvg7Days: Float,
    val reductionPercentage: Int,
    val totalAvoidedCigarettes: Int,
    val totalAvoidedMoney: Double,
    val resistedCigarettes: Int = 0,
    val resistedMoneySaved: Double = 0.0,
    val resistedLifeMinutes: Int = 0
)

data class HistoricalBaselineStats(
    val totalCigarettes: Long,
    val totalMoneySpent: Double,
    val totalDays: Int,
    val estimatedTriggerCounts: Map<String, Int>
)

data class BaselinePreviewData(
    val totalDays: Int,
    val yearsSmokedFloat: Float,
    val yearsInt: Int,
    val monthsInt: Int,
    val packYears: Float,
    val riskLevel: PackYearsRiskLevel,
    val estimatedPastCigarettes: Long,
    val estimatedPastCost: Double
)

data class SavingsData(
    val currentStreakDays: Int = 0,
    val streakCigarettesSaved: Int = 0,
    val streakMoneySaved: Float = 0f,
    val streakLifeMinutesSaved: Int = 0,
    val resistedCount: Int = 0,
    val resistedMoneySaved: Float = 0f,
    val resistedLifeMinutes: Int = 0,
    val totalMoneySaved: Float = 0f,
    val totalLifeMinutes: Int = 0,
    val totalAvoidedCigarettes: Int = 0
)

object SavingsCalculator {

    const val MINUTES_PER_CIGARETTE = 11L

    fun sanitizePricePerCigarette(packPrice: Float, packSize: Int): Double {
        if (!packPrice.isFinite() || packPrice <= 0f || packSize <= 0) return 0.0
        val pricePerCig = packPrice.toDouble() / packSize.toDouble()
        return if (pricePerCig.isFinite() && pricePerCig >= 0.0) pricePerCig else 0.0
    }

    fun calculateSavings(
        entries: List<Long>,
        resistedCount: Int,
        dailyLimit: Int,
        packPrice: Float,
        packSize: Int,
        trackingStartMillis: Long? = null,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
        appMode: AppMode = AppMode.TRACKING,
        historicalDailyAvg: Int = 0,
        quitDateMillis: Long = 0L
    ): SavingsData {
        val pricePerCig = sanitizePricePerCigarette(packPrice, packSize).toFloat()
        val safeLimit = dailyLimit.coerceAtLeast(0)
        val safeBaselineAvg = historicalDailyAvg.coerceAtLeast(0)
        val safeResisted = resistedCount.coerceAtLeast(0)

        val currentStreakDays = StreakCalculator.currentSmokeFreeStreakDays(
            entries = entries,
            zoneId = zoneId,
            trackingStartMillis = trackingStartMillis,
            nowMillis = nowMillis,
            appMode = appMode,
            quitDateMillis = quitDateMillis
        )
        val effectiveDailyNorm = when (appMode) {
            AppMode.SMOKE_FREE -> if (safeBaselineAvg > 0) safeBaselineAvg else safeLimit
            AppMode.TRACKING -> if (safeLimit > 0) safeLimit else safeBaselineAvg
        }
        val streakCigarettesSaved = (currentStreakDays.toLong() * effectiveDailyNorm.toLong())
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()
        val streakMoneySaved = streakCigarettesSaved.toFloat() * pricePerCig
        val streakLifeMinutesSaved = (streakCigarettesSaved.toLong() * MINUTES_PER_CIGARETTE)
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()

        val resistedMoneySaved = safeResisted.toFloat() * pricePerCig
        val resistedLifeMinutes = (safeResisted.toLong() * MINUTES_PER_CIGARETTE)
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()

        // In smoke-free mode, clean days already account for the user's entire past daily norm,
        // so resisted cravings are tracked separately without double-counting into money/life totals.
        val totalMoneySaved = if (appMode == AppMode.SMOKE_FREE) {
            streakMoneySaved
        } else {
            streakMoneySaved + resistedMoneySaved
        }
        val totalLifeMinutes = if (appMode == AppMode.SMOKE_FREE) {
            streakLifeMinutesSaved
        } else {
            (streakLifeMinutesSaved.toLong() + resistedLifeMinutes.toLong())
                .coerceIn(0L, Int.MAX_VALUE.toLong())
                .toInt()
        }
        val totalAvoidedCigarettes = if (appMode == AppMode.SMOKE_FREE) {
            streakCigarettesSaved
        } else {
            (streakCigarettesSaved.toLong() + safeResisted.toLong())
                .coerceIn(0L, Int.MAX_VALUE.toLong())
                .toInt()
        }

        return SavingsData(
            currentStreakDays = currentStreakDays,
            streakCigarettesSaved = streakCigarettesSaved,
            streakMoneySaved = streakMoneySaved,
            streakLifeMinutesSaved = streakLifeMinutesSaved,
            resistedCount = safeResisted,
            resistedMoneySaved = resistedMoneySaved,
            resistedLifeMinutes = resistedLifeMinutes,
            totalMoneySaved = totalMoneySaved,
            totalLifeMinutes = totalLifeMinutes,
            totalAvoidedCigarettes = totalAvoidedCigarettes
        )
    }

    fun calculateBaselineAnalytics(
        startDate: Long,
        dailyAvg: Int,
        packPrice: Float,
        packSize: Int,
        entries: List<Long>,
        resistedEntries: List<Long> = emptyList(),
        trackingStartMillis: Long? = null,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
        appMode: AppMode = AppMode.TRACKING,
        quitDateMillis: Long = 0L
    ): SmokingBaselineAnalytics? {
        if (startDate <= 0L || dailyAvg <= 0) return null
        if (startDate >= nowMillis) return null

        val validQuit = if (appMode == AppMode.SMOKE_FREE) {
            quitDateMillis.takeIf { it in startDate..nowMillis }
        } else {
            null
        }
        val smokingEndMillis = validQuit ?: nowMillis
        val duration = HealthRiskCalculator.calculateSmokingDuration(
            startDateMillis = startDate,
            nowMillis = smokingEndMillis,
            zoneId = zoneId
        )

        val packYears = HealthRiskCalculator.calculatePackYears(dailyAvg, duration.yearsFloat)
        val riskLevel = HealthRiskCalculator.calculateRiskLevel(packYears)

        val pricePerCig = sanitizePricePerCigarette(packPrice, packSize)

        val validEntries = entries.filter { it in 1..nowMillis }
        val validResisted = resistedEntries.filter { it in 1..nowMillis }

        val earliestAppTimestamp = if (appMode == AppMode.SMOKE_FREE) {
            if (validQuit != null) {
                listOfNotNull(
                    validQuit,
                    validEntries.minOrNull(),
                    validResisted.minOrNull()
                ).minOrNull() ?: nowMillis
            } else {
                listOfNotNull(
                    validEntries.minOrNull(),
                    validResisted.minOrNull(),
                    trackingStartMillis?.takeIf { it in 1..nowMillis }
                ).minOrNull() ?: nowMillis
            }
        } else {
            listOfNotNull(
                validEntries.minOrNull(),
                validResisted.minOrNull()
            ).minOrNull() ?: nowMillis
        }

        val effectiveTrackingStart = earliestAppTimestamp.coerceIn(startDate, smokingEndMillis)
        val startLocalDate = toLocalDate(startDate, zoneId)
        val trackingStartDay = toLocalDate(effectiveTrackingStart, zoneId)
        val today = toLocalDate(nowMillis, zoneId)

        val priorDays = daysBetween(startLocalDate, trackingStartDay).coerceAtLeast(0L)
        val pastCigarettes = priorDays * dailyAvg.toLong()
        val pastMoneySpent = pastCigarettes.toDouble() * pricePerCig

        val countsByDay = groupCountByDay(validEntries, zoneId)
        val resistedByDay = groupCountByDay(validResisted, zoneId)

        val (currentAvg7Days, reductionPercentage) = if (appMode == AppMode.SMOKE_FREE) {
            val anchorMillis = validQuit ?: effectiveTrackingStart
            val anchorDate = toLocalDate(anchorMillis, zoneId).let { if (it.isAfter(today)) today else it }
            val windowDays = (daysBetween(anchorDate, today) + 1L).coerceIn(1L, 7L)
            val windowStartMillis = startOfDayMillis(today.minusDays(windowDays - 1L), zoneId)
            val recentCutoff = if (validQuit != null) maxOf(windowStartMillis, validQuit) else windowStartMillis
            val postQuitRecentCount = validEntries.count { it in recentCutoff..nowMillis }
            val avg = postQuitRecentCount / windowDays.toFloat()
            val pct = (((dailyAvg - avg) / dailyAvg.toFloat()) * 100f).roundToInt().coerceIn(-100, 100)
            avg to pct
        } else {
            val completedTrackingDays = daysBetween(trackingStartDay, today)
            if (completedTrackingDays <= 0L) {
                val todayCount = countsByDay[today] ?: 0
                val avg = todayCount.toFloat()
                val pct = if (todayCount > dailyAvg) {
                    (((dailyAvg - avg) / dailyAvg.toFloat()) * 100f).roundToInt().coerceIn(-100, 0)
                } else {
                    0
                }
                avg to pct
            } else {
                val windowDays = completedTrackingDays.coerceAtMost(7L)
                var dayCursor = today.minusDays(windowDays)
                var completedWindowSum = 0
                while (dayCursor.isBefore(today)) {
                    completedWindowSum += countsByDay[dayCursor] ?: 0
                    dayCursor = dayCursor.plusDays(1)
                }
                val avg = completedWindowSum / windowDays.toFloat()
                val pct = (((dailyAvg - avg) / dailyAvg.toFloat()) * 100f).roundToInt().coerceIn(-100, 100)
                avg to pct
            }
        }

        var currentDay = if (trackingStartDay.isAfter(today)) today else trackingStartDay
        var avoidedSum = 0L
        while (currentDay.isBefore(today)) {
            val actual = countsByDay[currentDay] ?: 0
            val resistedOnDay = resistedByDay[currentDay] ?: 0
            val baselineDiff = (dailyAvg - actual).coerceAtLeast(0)
            val dayAvoided = if (appMode == AppMode.SMOKE_FREE) {
                baselineDiff
            } else {
                maxOf(baselineDiff, resistedOnDay)
            }
            avoidedSum += dayAvoided.toLong()
            currentDay = currentDay.plusDays(1)
        }
        if (appMode != AppMode.SMOKE_FREE) {
            avoidedSum += (resistedByDay[today] ?: 0).toLong()
        }

        val resistedCount = validResisted.size
        val totalAvoidedCigarettes = (if (appMode == AppMode.SMOKE_FREE) {
            avoidedSum
        } else {
            maxOf(avoidedSum, resistedCount.toLong())
        })
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()
        val totalAvoidedMoney = totalAvoidedCigarettes.toDouble() * pricePerCig
        val resistedMoneySaved = resistedCount.toDouble() * pricePerCig
        val resistedLifeMinutes = (resistedCount.toLong() * MINUTES_PER_CIGARETTE)
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()

        return SmokingBaselineAnalytics(
            baselineDailyAvg = dailyAvg,
            smokingYears = duration.yearsFloat,
            totalYearsInt = duration.yearsInt,
            totalMonthsInt = duration.monthsInt,
            packYears = packYears,
            riskLevel = riskLevel,
            pastCigarettes = pastCigarettes,
            pastMoneySpent = pastMoneySpent,
            currentAvg7Days = currentAvg7Days,
            reductionPercentage = reductionPercentage,
            totalAvoidedCigarettes = totalAvoidedCigarettes,
            totalAvoidedMoney = totalAvoidedMoney,
            resistedCigarettes = resistedCount,
            resistedMoneySaved = resistedMoneySaved,
            resistedLifeMinutes = resistedLifeMinutes
        )
    }

    fun calculateHistoricalBaseline(
        startDate: Long,
        dailyAvg: Int,
        packPrice: Float,
        packSize: Int,
        rankedTriggers: List<String>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): HistoricalBaselineStats {
        if (startDate <= 0L || dailyAvg <= 0 || startDate >= nowMillis) {
            return HistoricalBaselineStats(0L, 0.0, 0, emptyMap())
        }

        val totalDaysLong = daysBetween(toLocalDate(startDate, zoneId), toLocalDate(nowMillis, zoneId))
            .coerceAtLeast(1L)
        val totalDays = totalDaysLong.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val totalCigarettes = totalDaysLong * dailyAvg.toLong()
        val pricePerCigarette = sanitizePricePerCigarette(packPrice, packSize)
        val totalMoneySpent = totalCigarettes.toDouble() * pricePerCigarette

        val triggerCounts = mutableMapOf<String, Int>()
        val distinctTriggers = rankedTriggers.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (distinctTriggers.isNotEmpty()) {
            val n = distinctTriggers.size
            val totalWeight = (n.toLong() * (n + 1L)) / 2L
            val clampedTotalForDistribution = totalCigarettes.coerceAtMost(Int.MAX_VALUE.toLong())
            var remaining = clampedTotalForDistribution

            distinctTriggers.forEachIndexed { index, triggerKey ->
                val weight = n - index
                val count = ((weight.toDouble() / totalWeight.toDouble()) * clampedTotalForDistribution.toDouble())
                    .roundToLong()
                    .coerceIn(0L, Int.MAX_VALUE.toLong())
                triggerCounts[triggerKey] = count.toInt()
                remaining -= count
            }
            if (remaining != 0L) {
                val firstKey = distinctTriggers.first()
                val adjusted = ((triggerCounts[firstKey]?.toLong() ?: 0L) + remaining)
                    .coerceIn(0L, Int.MAX_VALUE.toLong())
                    .toInt()
                triggerCounts[firstKey] = adjusted
            }
        }

        return HistoricalBaselineStats(
            totalCigarettes = totalCigarettes,
            totalMoneySpent = totalMoneySpent,
            totalDays = totalDays,
            estimatedTriggerCounts = triggerCounts
        )
    }

    fun calculateBaselinePreview(
        startDate: Long,
        dailyAvg: Int,
        packPrice: Float,
        packSize: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): BaselinePreviewData {
        if (startDate <= 0L || startDate >= nowMillis) {
            return BaselinePreviewData(
                totalDays = 0,
                yearsSmokedFloat = 0f,
                yearsInt = 0,
                monthsInt = 0,
                packYears = 0f,
                riskLevel = HealthRiskCalculator.calculateRiskLevel(0f),
                estimatedPastCigarettes = 0L,
                estimatedPastCost = 0.0
            )
        }
        val duration = HealthRiskCalculator.calculateSmokingDuration(startDate, nowMillis, zoneId)
        val safeDailyAvg = dailyAvg.coerceAtLeast(0)
        val packYears = HealthRiskCalculator.calculatePackYears(safeDailyAvg, duration.yearsFloat)
        val riskLevel = HealthRiskCalculator.calculateRiskLevel(packYears)
        val pricePerCig = sanitizePricePerCigarette(packPrice, packSize)
        val pastCigarettes = (duration.totalDays.toLong() * safeDailyAvg.toLong()).coerceAtLeast(0L)
        val pastCost = pastCigarettes.toDouble() * pricePerCig

        return BaselinePreviewData(
            totalDays = duration.totalDays,
            yearsSmokedFloat = duration.yearsFloat,
            yearsInt = duration.yearsInt,
            monthsInt = duration.monthsInt,
            packYears = packYears,
            riskLevel = riskLevel,
            estimatedPastCigarettes = pastCigarettes,
            estimatedPastCost = pastCost
        )
    }
}
