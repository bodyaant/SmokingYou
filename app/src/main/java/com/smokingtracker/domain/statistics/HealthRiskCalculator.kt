package com.smokingtracker.domain.statistics

import com.smokingtracker.daysBetween
import com.smokingtracker.toLocalDate
import java.time.Period
import java.time.ZoneId
import kotlin.math.round

enum class PackYearsRiskLevel {
    LOW,
    MODERATE,
    HIGH
}

data class SmokingDuration(
    val totalDays: Int,
    val yearsFloat: Float,
    val yearsInt: Int,
    val monthsInt: Int
)

object HealthRiskCalculator {

    fun calculateSmokingDuration(
        startDateMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): SmokingDuration {
        val safeEndMillis = nowMillis.coerceAtLeast(startDateMillis)
        val startLocalDate = toLocalDate(startDateMillis, zoneId)
        val rawEndLocalDate = toLocalDate(safeEndMillis, zoneId)
        val endLocalDate = if (rawEndLocalDate.isBefore(startLocalDate)) startLocalDate else rawEndLocalDate

        val totalDays = daysBetween(startLocalDate, endLocalDate)
            .coerceIn(1L, Int.MAX_VALUE.toLong())
            .toInt()
        val period = Period.between(startLocalDate, endLocalDate)
        val yearsInt = period.years.coerceAtLeast(0)
        val monthsInt = period.months.coerceAtLeast(0)
        val yearsFloat = if (yearsInt > 0 && monthsInt == 0 && period.days == 0) {
            yearsInt.toFloat()
        } else {
            (totalDays / 365.25f).coerceAtLeast(0f)
        }
        return SmokingDuration(totalDays, yearsFloat, yearsInt, monthsInt)
    }

    fun calculatePackYears(dailyAvg: Int, smokingYears: Float): Float {
        return (dailyAvg.toFloat() / 20f) * smokingYears
    }

    fun calculateRiskLevel(packYears: Float): PackYearsRiskLevel {
        val rounded = round(packYears * 10f) / 10f
        return when {
            rounded < 10f -> PackYearsRiskLevel.LOW
            rounded < 20f -> PackYearsRiskLevel.MODERATE
            else -> PackYearsRiskLevel.HIGH
        }
    }
}
