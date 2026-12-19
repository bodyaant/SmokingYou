package com.smokingtracker.domain.statistics

import com.smokingtracker.daysBetween
import com.smokingtracker.groupCountByDay
import com.smokingtracker.toLocalDate
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

data class TaperingPoint(
    val dayOffset: Int,
    val limit: Int,
    val date: LocalDate
)

data class TaperingStep(
    val stepIndex: Int,
    val dailyLimit: Int,
    val startDayOffset: Int,
    val endDayOffset: Int,
    val startDate: LocalDate,
    val endDate: LocalDate
)

data class TaperingPlan(
    val initialLimit: Int,
    val intervalDays: Int,
    val totalDaysToZero: Int,
    val targetDate: LocalDate,
    val formattedTargetDate: String,
    val points: List<TaperingPoint>,
    val steps: List<TaperingStep>,
    val cigarettesAvoided: Int = 0
)

data class TaperingComplianceResult(
    val isEligible: Boolean,
    val daysPassed: Int,
    val daysEvaluated: Int,
    val daysInLimit: Int,
    val adherencePercent: Int,
    val isSuccess: Boolean,
)

object TaperingCalculator {

    const val ADHERENCE_SUCCESS_THRESHOLD_PERCENT = 70

    const val MIN_DAILY_LIMIT = 1
    const val MAX_DAILY_LIMIT = 60
    const val DEFAULT_DAILY_LIMIT = 10

    const val MIN_INTERVAL_DAYS = 3
    const val MAX_INTERVAL_DAYS = 14
    const val DEFAULT_INTERVAL_DAYS = 7

    val PRESET_LIMITS: List<Int> = listOf(5, 10, 15, 20, 25)
    val PRESET_INTERVALS: List<Int> = listOf(3, 5, 7, 10, 14)

    fun validateDailyLimit(limit: Int): Int {
        return limit.coerceIn(MIN_DAILY_LIMIT, MAX_DAILY_LIMIT)
    }

    fun validateIntervalDays(intervalDays: Int): Int {
        return intervalDays.coerceIn(MIN_INTERVAL_DAYS, MAX_INTERVAL_DAYS)
    }

    fun calculateTotalDaysToZero(initialLimit: Int, intervalDays: Int): Int {
        if (initialLimit <= 0) return 0
        val safeLimit = validateDailyLimit(initialLimit)
        val safeInterval = validateIntervalDays(intervalDays)
        return (safeLimit * safeInterval).coerceAtLeast(safeInterval)
    }

    fun calculateTargetDate(
        totalDaysToZero: Int,
        fromDate: LocalDate = LocalDate.now()
    ): LocalDate {
        val safeDays = totalDaysToZero.coerceAtLeast(0)
        return fromDate.plusDays(safeDays.toLong())
    }

    fun calculateCigarettesAvoided(initialLimit: Int, intervalDays: Int): Int {
        if (initialLimit <= 1) return 0
        val safeLimit = validateDailyLimit(initialLimit)
        val safeInterval = validateIntervalDays(intervalDays)
        return (safeInterval * safeLimit * (safeLimit - 1)) / 2
    }

    fun calculateEstimatedMoneySaved(
        cigarettesAvoided: Int,
        packPrice: Float,
        packSize: Int,
    ): Double {
        if (cigarettesAvoided <= 0 || !packPrice.isFinite() || packPrice <= 0f || packSize <= 0) return 0.0
        return (cigarettesAvoided.toDouble() / packSize.toDouble()) * packPrice.toDouble()
    }

    fun formatTargetDate(
        targetDate: LocalDate,
        locale: Locale = Locale.getDefault(),
        fromDate: LocalDate = LocalDate.now(),
    ): String {
        val pattern = if (targetDate.year != fromDate.year) "d MMM yyyy" else "d MMMM"
        return DateTimeFormatter.ofPattern(pattern, locale).format(targetDate)
    }

    fun generateReductionPoints(
        initialLimit: Int,
        intervalDays: Int,
        fromDate: LocalDate = LocalDate.now()
    ): List<TaperingPoint> {
        if (initialLimit <= 0) return emptyList()

        val safeLimit = validateDailyLimit(initialLimit)
        val safeInterval = validateIntervalDays(intervalDays)
        val points = ArrayList<TaperingPoint>(safeLimit + 1)

        var currentDayOffset = 0
        var currentLimit = safeLimit

        points.add(TaperingPoint(currentDayOffset, currentLimit, fromDate))

        while (currentLimit > 0) {
            currentDayOffset += safeInterval
            currentLimit--
            points.add(
                TaperingPoint(
                    dayOffset = currentDayOffset,
                    limit = currentLimit,
                    date = fromDate.plusDays(currentDayOffset.toLong())
                )
            )
        }

        return points
    }

    fun generateScheduleSteps(
        initialLimit: Int,
        intervalDays: Int,
        fromDate: LocalDate = LocalDate.now()
    ): List<TaperingStep> {
        if (initialLimit <= 0) return emptyList()

        val safeLimit = validateDailyLimit(initialLimit)
        val safeInterval = validateIntervalDays(intervalDays)
        val steps = ArrayList<TaperingStep>(safeLimit)

        for (step in 0 until safeLimit) {
            val stepLimit = safeLimit - step
            val startOffset = step * safeInterval
            val endOffset = (step + 1) * safeInterval - 1
            steps.add(
                TaperingStep(
                    stepIndex = step + 1,
                    dailyLimit = stepLimit,
                    startDayOffset = startOffset,
                    endDayOffset = endOffset,
                    startDate = fromDate.plusDays(startOffset.toLong()),
                    endDate = fromDate.plusDays(endOffset.toLong())
                )
            )
        }

        return steps
    }

    fun calculatePlan(
        initialLimit: Int,
        intervalDays: Int,
        locale: Locale = Locale.getDefault(),
        fromDate: LocalDate = LocalDate.now()
    ): TaperingPlan {
        val safeLimit = validateDailyLimit(initialLimit)
        val safeInterval = validateIntervalDays(intervalDays)
        val totalDays = calculateTotalDaysToZero(safeLimit, safeInterval)
        val targetDate = calculateTargetDate(totalDays, fromDate)
        val formattedDate = formatTargetDate(targetDate, locale, fromDate)
        val points = generateReductionPoints(safeLimit, safeInterval, fromDate)
        val steps = generateScheduleSteps(safeLimit, safeInterval, fromDate)
        val cigarettesAvoided = calculateCigarettesAvoided(safeLimit, safeInterval)

        return TaperingPlan(
            initialLimit = safeLimit,
            intervalDays = safeInterval,
            totalDaysToZero = totalDays,
            targetDate = targetDate,
            formattedTargetDate = formattedDate,
            points = points,
            steps = steps,
            cigarettesAvoided = cigarettesAvoided
        )
    }

    fun isEligibleForCheckin(
        lastCheckinMillis: Long,
        intervalDays: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (lastCheckinMillis <= 0L || lastCheckinMillis > nowMillis) return false
        val safeInterval = validateIntervalDays(intervalDays)
        val daysPassed = daysBetween(toLocalDate(lastCheckinMillis, zoneId), toLocalDate(nowMillis, zoneId))
        return daysPassed >= safeInterval.toLong()
    }

    fun evaluateCompliance(
        entries: List<Long>,
        currentLimit: Int,
        lastCheckinMillis: Long,
        intervalDays: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TaperingComplianceResult {
        if (currentLimit <= 0 || lastCheckinMillis !in 1L..nowMillis) {
            return TaperingComplianceResult(
                isEligible = false,
                daysPassed = 0,
                daysEvaluated = 0,
                daysInLimit = 0,
                adherencePercent = 0,
                isSuccess = false,
            )
        }
        val safeInterval = validateIntervalDays(intervalDays)
        val startDay = toLocalDate(lastCheckinMillis, zoneId)
        val today = toLocalDate(nowMillis, zoneId)
        val daysPassed = daysBetween(startDay, today).toInt().coerceAtLeast(0)
        if (daysPassed < safeInterval) {
            return TaperingComplianceResult(
                isEligible = false,
                daysPassed = daysPassed,
                daysEvaluated = 0,
                daysInLimit = 0,
                adherencePercent = 0,
                isSuccess = false,
            )
        }

        val validEntries = entries.filter { it in 1L..nowMillis }
        val countsByDay = groupCountByDay(validEntries, zoneId)
        var daysInLimit = 0
        var d = startDay
        while (d.isBefore(today)) {
            val count = countsByDay[d] ?: 0
            if (count <= currentLimit) {
                daysInLimit++
            }
            d = d.plusDays(1)
        }
        val adherencePercent = if (daysPassed > 0) {
            ((daysInLimit.toFloat() / daysPassed.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        } else {
            100
        }
        return TaperingComplianceResult(
            isEligible = true,
            daysPassed = daysPassed,
            daysEvaluated = daysPassed,
            daysInLimit = daysInLimit,
            adherencePercent = adherencePercent,
            isSuccess = adherencePercent >= ADHERENCE_SUCCESS_THRESHOLD_PERCENT,
        )
    }
}
