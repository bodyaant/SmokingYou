package com.smokingtracker.ui.graph.models

import kotlin.math.ceil

data class GraphPeriodMetrics(
    val totalCount: Int,
    val elapsedCount: Int,
    val averagePerUnit: Float,
    val peakCount: Int,
    val inLimitCount: Int,
    val inLimitTotal: Int,
)

data class ChartYScale(
    val gridLevels: Int,
    val stepValue: Int,
    val maxGridValue: Int,
)

fun calculatePeriodMetrics(
    dataPoints: List<Int>,
    todayIndex: Int?,
    dailyLimit: Int,
    startIndex: Int = 0,
): GraphPeriodMetrics {
    if (dataPoints.isEmpty()) {
        return GraphPeriodMetrics(
            totalCount = 0,
            elapsedCount = 0,
            averagePerUnit = 0f,
            peakCount = 0,
            inLimitCount = 0,
            inLimitTotal = 0,
        )
    }
    val effectiveStart = startIndex.coerceIn(0, dataPoints.size)
    val effectiveEnd = if (todayIndex != null) {
        (todayIndex + 1).coerceIn(effectiveStart, dataPoints.size)
    } else {
        dataPoints.size
    }
    val activeSlice = if (effectiveStart < effectiveEnd) {
        dataPoints.subList(effectiveStart, effectiveEnd)
    } else {
        emptyList()
    }
    val elapsedCount = activeSlice.size
    val totalCount = dataPoints.sum()
    val averagePerUnit = if (elapsedCount > 0) {
        activeSlice.sum().toFloat() / elapsedCount.toFloat()
    } else {
        0f
    }
    val peakCount = activeSlice.maxOrNull() ?: 0
    val inLimitCount = activeSlice.count { it <= dailyLimit }

    return GraphPeriodMetrics(
        totalCount = totalCount,
        elapsedCount = elapsedCount,
        averagePerUnit = averagePerUnit,
        peakCount = peakCount,
        inLimitCount = inLimitCount,
        inLimitTotal = elapsedCount,
    )
}

fun computeYAxisScale(
    dataPoints: List<Int>,
    dailyLimit: Int,
    showLimit: Boolean,
    gridLevels: Int = 3,
): ChartYScale {
    val safeLevels = gridLevels.coerceAtLeast(1)
    val isLimitApplicable = showLimit && dailyLimit > 0
    val rawMax = (dataPoints.maxOrNull() ?: 0).coerceAtLeast(if (isLimitApplicable) dailyLimit else 1)
    val maxY = (rawMax * 1.25f).coerceAtLeast(4f)
    val stepValue = ceil(maxY / safeLevels).toInt().coerceAtLeast(1)
    val maxGridValue = stepValue * safeLevels
    return ChartYScale(
        gridLevels = safeLevels,
        stepValue = stepValue,
        maxGridValue = maxGridValue,
    )
}

fun computeVisibleXLabelIndices(
    count: Int,
    period: ChartPeriod,
): Set<Int> {
    if (count <= 0) return emptySet()
    return when (period) {
        ChartPeriod.WEEK, ChartPeriod.YEAR -> (0 until count).toSet()
        ChartPeriod.DAY -> setOf(0, 6, 12, 18, count - 1).filterTo(linkedSetOf()) { it in 0 until count }
        ChartPeriod.MONTH -> {
            if (count <= 12) {
                (0 until count).toSet()
            } else {
                setOf(0, 7, 14, 21, count - 1).filterTo(linkedSetOf()) { it in 0 until count }
            }
        }
    }
}

fun resolveLastSelectableIndex(
    dataPointsSize: Int,
    todayIndex: Int?,
): Int {
    if (dataPointsSize <= 0) return -1
    return todayIndex?.coerceIn(0, dataPointsSize - 1) ?: (dataPointsSize - 1)
}
