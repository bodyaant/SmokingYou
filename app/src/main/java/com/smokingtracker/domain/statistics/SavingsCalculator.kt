package com.smokingtracker.domain.statistics

import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.daysBetween
import com.smokingtracker.groupCountByDay
import com.smokingtracker.isValidHistoricalStartDate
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

    private data class AvoidedCigarettesBreakdown(
        val reductionAvoided: Int,
        val resistedAvoided: Int,
        val totalAvoided: Int
    )

    fun resolveEffectiveDailyNorm(dailyLimit: Int, historicalDailyAvg: Int): Int {
        val safeBaseline = historicalDailyAvg.coerceAtLeast(0)
        val safeLimit = dailyLimit.coerceAtLeast(0)
        return if (safeBaseline > 0) safeBaseline else safeLimit
    }

    private fun calculateCumulativeAvoided(
        validEntries: List<Long>,
        validResisted: List<Long>,
        fallbackResistedCount: Int,
        dailyNorm: Int,
        trackingStartMillis: Long?,
        zoneId: ZoneId,
        nowMillis: Long,
        appMode: AppMode,
        quitDateMillis: Long
    ): AvoidedCigarettesBreakdown {
        val safeNorm = dailyNorm.coerceAtLeast(0)
        val safeFallbackResisted = fallbackResistedCount.coerceAtLeast(0)
        val today = toLocalDate(nowMillis, zoneId)

        if (appMode == AppMode.SMOKE_FREE) {
            val validQuit = quitDateMillis.takeIf { it in 1L..nowMillis }
            val effectiveQuit = validQuit
                ?: validEntries.minOrNull()
                ?: validResisted.minOrNull()
                ?: trackingStartMillis?.takeIf { it in 1L..nowMillis }

            var preAvoided = 0L
            var postAvoided = 0L

            if (effectiveQuit != null) {
                val preQuitEntries = validEntries.filter { it < effectiveQuit }
                val preQuitResisted = validResisted.filter { it < effectiveQuit }
                val earliestPreActivity = listOfNotNull(
                    preQuitEntries.minOrNull(),
                    preQuitResisted.minOrNull()
                ).minOrNull()

                if (earliestPreActivity != null) {
                    val preCountsByDay = groupCountByDay(preQuitEntries, zoneId)
                    val preResistedByDay = groupCountByDay(preQuitResisted, zoneId)
                    val quitDay = toLocalDate(effectiveQuit, zoneId)
                    var d = toLocalDate(earliestPreActivity, zoneId)
                    while (d.isBefore(quitDay)) {
                        val actual = preCountsByDay[d] ?: 0
                        val resOnDay = preResistedByDay[d] ?: 0
                        val baseDiff = if (safeNorm > 0) (safeNorm - actual).coerceAtLeast(0) else 0
                        preAvoided += maxOf(baseDiff, resOnDay).toLong()
                        d = d.plusDays(1)
                    }
                    preAvoided += (preResistedByDay[quitDay] ?: 0).toLong()
                }

                val fullQuitDays = (nowMillis - effectiveQuit).coerceAtLeast(0L) / SmokeFreeAnchorResolver.DAY_MILLIS
                val postQuitSlips = validEntries.count { it >= effectiveQuit }.toLong()
                val postQuitResisted = if (validResisted.isNotEmpty()) {
                    validResisted.count { it >= effectiveQuit }.toLong()
                } else {
                    safeFallbackResisted.toLong()
                }
                val rawPostAvoided = if (safeNorm > 0) {
                    (fullQuitDays * safeNorm.toLong() - postQuitSlips).coerceAtLeast(0L)
                } else {
                    0L
                }
                postAvoided = maxOf(rawPostAvoided, postQuitResisted)
            } else {
                postAvoided = safeFallbackResisted.toLong()
            }

            val totalAvoided = (preAvoided + postAvoided).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
            val resistedCount = if (validResisted.isNotEmpty()) validResisted.size else safeFallbackResisted
            return AvoidedCigarettesBreakdown(
                reductionAvoided = totalAvoided,
                resistedAvoided = resistedCount.coerceAtLeast(0),
                totalAvoided = totalAvoided
            )
        }

        val countsByDay = groupCountByDay(validEntries, zoneId)
        val resistedByDay = groupCountByDay(validResisted, zoneId)
        val resCount = if (validResisted.isNotEmpty()) validResisted.size else safeFallbackResisted
        val firstActivityMillis = listOfNotNull(
            validEntries.minOrNull(),
            validResisted.minOrNull()
        ).minOrNull()

        if (validResisted.isNotEmpty()) {
            var reductionPortion = 0L
            var resistedPortion = 0L
            if (firstActivityMillis != null) {
                var d = toLocalDate(firstActivityMillis, zoneId)
                while (d.isBefore(today)) {
                    val actual = countsByDay[d] ?: 0
                    val resOnDay = resistedByDay[d] ?: 0
                    val baseDiff = if (safeNorm > 0) (safeNorm - actual).coerceAtLeast(0) else 0
                    val dayTotal = maxOf(baseDiff, resOnDay)
                    resistedPortion += resOnDay.toLong()
                    reductionPortion += (dayTotal - resOnDay).toLong()
                    d = d.plusDays(1)
                }
            }
            resistedPortion += (resistedByDay[today] ?: 0).toLong()
            val total = (reductionPortion + resistedPortion).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
            val safeResistedPortion = resistedPortion.coerceIn(0L, total.toLong()).toInt()
            val safeReductionPortion = (total - safeResistedPortion).coerceAtLeast(0)
            return AvoidedCigarettesBreakdown(
                reductionAvoided = safeReductionPortion,
                resistedAvoided = safeResistedPortion,
                totalAvoided = total
            )
        }

        var reductionSum = 0L
        if (firstActivityMillis != null && safeNorm > 0) {
            var d = toLocalDate(firstActivityMillis, zoneId)
            while (d.isBefore(today)) {
                val actual = countsByDay[d] ?: 0
                reductionSum += (safeNorm - actual).coerceAtLeast(0).toLong()
                d = d.plusDays(1)
            }
        }
        val totalLong = if (firstActivityMillis == null || reductionSum == 0L) {
            resCount.toLong()
        } else {
            maxOf(reductionSum, resCount.toLong())
        }
        val total = totalLong.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        val safeResistedPortion = resCount.coerceAtMost(total)
        val safeReductionPortion = (total - safeResistedPortion).coerceAtLeast(0)
        return AvoidedCigarettesBreakdown(
            reductionAvoided = safeReductionPortion,
            resistedAvoided = safeResistedPortion,
            totalAvoided = total
        )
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
        quitDateMillis: Long = 0L,
        resistedEntries: List<Long> = emptyList()
    ): SavingsData {
        val pricePerCig = sanitizePricePerCigarette(packPrice, packSize).toFloat()
        val effectiveDailyNorm = resolveEffectiveDailyNorm(dailyLimit, historicalDailyAvg)
        val validEntries = entries.filter { it in 1L..nowMillis }
        val validResisted = resistedEntries.filter { it in 1L..nowMillis }

        val currentStreakDays = StreakCalculator.currentSmokeFreeStreakDays(
            entries = validEntries,
            zoneId = zoneId,
            trackingStartMillis = trackingStartMillis,
            nowMillis = nowMillis,
            appMode = appMode,
            quitDateMillis = quitDateMillis
        )

        val avoided = calculateCumulativeAvoided(
            validEntries = validEntries,
            validResisted = validResisted,
            fallbackResistedCount = resistedCount,
            dailyNorm = effectiveDailyNorm,
            trackingStartMillis = trackingStartMillis,
            zoneId = zoneId,
            nowMillis = nowMillis,
            appMode = appMode,
            quitDateMillis = quitDateMillis
        )

        val streakMoneySaved = avoided.reductionAvoided.toFloat() * pricePerCig
        val streakLifeMinutesSaved = (avoided.reductionAvoided.toLong() * MINUTES_PER_CIGARETTE)
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()

        val resistedMoneySaved = avoided.resistedAvoided.toFloat() * pricePerCig
        val resistedLifeMinutes = (avoided.resistedAvoided.toLong() * MINUTES_PER_CIGARETTE)
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()

        val totalMoneySaved = avoided.totalAvoided.toFloat() * pricePerCig
        val totalLifeMinutes = (avoided.totalAvoided.toLong() * MINUTES_PER_CIGARETTE)
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()

        return SavingsData(
            currentStreakDays = currentStreakDays,
            streakCigarettesSaved = avoided.reductionAvoided,
            streakMoneySaved = streakMoneySaved,
            streakLifeMinutesSaved = streakLifeMinutesSaved,
            resistedCount = avoided.resistedAvoided,
            resistedMoneySaved = resistedMoneySaved,
            resistedLifeMinutes = resistedLifeMinutes,
            totalMoneySaved = totalMoneySaved,
            totalLifeMinutes = totalLifeMinutes,
            totalAvoidedCigarettes = avoided.totalAvoided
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
        if (!isValidHistoricalStartDate(startDate, nowMillis) || dailyAvg <= 0) return null

        val validQuit = if (appMode == AppMode.SMOKE_FREE) {
            quitDateMillis.takeIf { it in 1L..nowMillis }
        } else {
            null
        }
        val smokingEndMillis = validQuit ?: nowMillis
        val duration = if (validQuit != null && validQuit <= startDate) {
            SmokingDuration(totalDays = 0, yearsFloat = 0f, yearsInt = 0, monthsInt = 0)
        } else {
            HealthRiskCalculator.calculateSmokingDuration(
                startDateMillis = startDate,
                nowMillis = smokingEndMillis,
                zoneId = zoneId
            )
        }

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

        val safeSmokingEndMillis = smokingEndMillis.coerceAtLeast(startDate)
        val effectiveTrackingStart = earliestAppTimestamp.coerceIn(startDate, safeSmokingEndMillis)
        val startLocalDate = toLocalDate(startDate, zoneId)
        val trackingStartDay = toLocalDate(effectiveTrackingStart, zoneId)
        val today = toLocalDate(nowMillis, zoneId)

        val priorDays = if (validQuit != null && validQuit <= startDate) {
            0L
        } else {
            daysBetween(startLocalDate, trackingStartDay).coerceAtLeast(0L)
        }
        val pastCigarettes = priorDays * dailyAvg.toLong()
        val pastMoneySpent = pastCigarettes.toDouble() * pricePerCig

        val countsByDay = groupCountByDay(validEntries, zoneId)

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

        val avoidedBreakdown = calculateCumulativeAvoided(
            validEntries = validEntries,
            validResisted = validResisted,
            fallbackResistedCount = validResisted.size,
            dailyNorm = dailyAvg,
            trackingStartMillis = trackingStartMillis,
            zoneId = zoneId,
            nowMillis = nowMillis,
            appMode = appMode,
            quitDateMillis = quitDateMillis
        )
        val totalAvoidedCigarettes = avoidedBreakdown.totalAvoided
        val totalAvoidedMoney = totalAvoidedCigarettes.toDouble() * pricePerCig
        val resistedCount = validResisted.size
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
        if (!isValidHistoricalStartDate(startDate, nowMillis) || dailyAvg <= 0) {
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
        if (!isValidHistoricalStartDate(startDate, nowMillis)) {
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
