package com.smokingtracker.domain.statistics

import com.smokingtracker.StatisticsData
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.daysBetween
import com.smokingtracker.groupCountByDay
import com.smokingtracker.toLocalDate
import java.time.LocalDate
import java.time.ZoneId

object StreakCalculator {

    fun calculateStats(
        entries: List<Long>,
        trackingStartMillis: Long? = null,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
        appMode: AppMode = AppMode.TRACKING,
        quitDateMillis: Long = 0L
    ): StatisticsData {
        val today = toLocalDate(nowMillis, zoneId)
        val nonFutureEntries = entries.filter { it in 1L..nowMillis }

        if (nonFutureEntries.isEmpty()) {
            val validTrackingStart = if (appMode == AppMode.SMOKE_FREE) {
                SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                    appMode = AppMode.SMOKE_FREE,
                    quitDateMillis = quitDateMillis,
                    lastSmokedTimestamp = null,
                    firstAppLaunchMillis = trackingStartMillis,
                    nowMillis = nowMillis
                )
            } else {
                null
            } ?: return StatisticsData.EMPTY
            val startDay = toLocalDate(validTrackingStart, zoneId).let { if (it.isAfter(today)) today else it }
            val streakDays = SmokeFreeAnchorResolver.resolveCurrentStreakDays(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = quitDateMillis,
                lastSmokedTimestamp = null,
                firstAppLaunchMillis = trackingStartMillis,
                zoneId = zoneId,
                nowMillis = nowMillis
            )
            val trackingDays = (daysBetween(startDay, today) + 1L)
                .coerceIn(1L, Int.MAX_VALUE.toLong())
                .toInt()
            return StatisticsData(
                maxPerDay = 0,
                minPerDay = 0,
                avgPerDay = 0f,
                totalCount = 0,
                trackingSince = validTrackingStart.coerceAtMost(nowMillis),
                longestStreakDays = streakDays,
                totalTrackingDays = trackingDays
            )
        }

        val sortedEntries = nonFutureEntries.sorted()
        val totalCount = nonFutureEntries.size
        val earliestEntry = sortedEntries.first()
        val validQuitDate = if (appMode == AppMode.SMOKE_FREE) {
            quitDateMillis.takeIf { it in 1L..nowMillis }
        } else {
            null
        }
        val trackingSince = if (validQuitDate != null) minOf(earliestEntry, validQuitDate) else earliestEntry
        val effectiveStartMillis = trackingSince

        val dailyCounts = groupCountByDay(nonFutureEntries, zoneId)

        val maxPerDay = dailyCounts.values.maxOrNull() ?: 0
        val minPerDay = dailyCounts.values.minOrNull() ?: 0

        val rawFirstDate = toLocalDate(effectiveStartMillis, zoneId)
        val firstDate = if (rawFirstDate.isAfter(today)) today else rawFirstDate

        val totalTrackingDays = (daysBetween(firstDate, today) + 1L)
            .coerceIn(1L, Int.MAX_VALUE.toLong())
            .toInt()

        val avgPerDay = totalCount.toFloat() / totalTrackingDays.coerceAtLeast(1)

        val currentStreak = currentSmokeFreeStreakDays(
            entries = sortedEntries,
            zoneId = zoneId,
            trackingStartMillis = trackingStartMillis,
            nowMillis = nowMillis,
            appMode = appMode,
            quitDateMillis = quitDateMillis
        )

        val longestStreak = if (validQuitDate != null) {
            val preQuitEntries = sortedEntries.filter { it < validQuitDate }
            val postQuitEntries = sortedEntries.filter { it >= validQuitDate }
            val preQuitMax = maxInternalGapDays(preQuitEntries)
            val postQuitInitial = postQuitEntries.firstOrNull()?.let { firstPost ->
                ((firstPost - validQuitDate).coerceAtLeast(0L) / SmokeFreeAnchorResolver.DAY_MILLIS).toInt()
            } ?: 0
            val postQuitInternalMax = maxInternalGapDays(postQuitEntries)
            maxOf(preQuitMax, postQuitInitial, postQuitInternalMax, currentStreak)
        } else {
            maxOf(maxInternalGapDays(sortedEntries), currentStreak)
        }

        val effectiveMinPerDay = if (totalTrackingDays > dailyCounts.size) 0 else minPerDay

        return StatisticsData(
            maxPerDay = maxPerDay,
            minPerDay = effectiveMinPerDay,
            avgPerDay = avgPerDay,
            totalCount = totalCount,
            trackingSince = trackingSince,
            longestStreakDays = longestStreak,
            totalTrackingDays = totalTrackingDays
        )
    }

    private fun maxInternalGapDays(sortedEntries: List<Long>): Int {
        if (sortedEntries.size < 2) return 0
        var maxDays = 0
        for (i in 0 until sortedEntries.size - 1) {
            val gapDays = ((sortedEntries[i + 1] - sortedEntries[i]).coerceAtLeast(0L) / SmokeFreeAnchorResolver.DAY_MILLIS)
                .coerceIn(0L, Int.MAX_VALUE.toLong())
                .toInt()
            if (gapDays > maxDays) maxDays = gapDays
        }
        return maxDays
    }

    fun calculateLongestStreak(
        sortedEntries: List<Long>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        trackingStartMillis: Long? = null,
        today: LocalDate = LocalDate.now(zoneId),
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val validEntries = sortedEntries.filter { it in 1L..nowMillis }.sorted()
        if (validEntries.isEmpty()) {
            val validStart = trackingStartMillis?.takeIf { it in 1L..nowMillis } ?: return 0
            return ((nowMillis - validStart).coerceAtLeast(0L) / SmokeFreeAnchorResolver.DAY_MILLIS)
                .coerceIn(0L, Int.MAX_VALUE.toLong())
                .toInt()
        }
        val internalMax = maxInternalGapDays(validEntries)
        val initialGap = trackingStartMillis?.takeIf { it in 1L until validEntries.first() }?.let { start ->
            ((validEntries.first() - start) / SmokeFreeAnchorResolver.DAY_MILLIS)
                .coerceIn(0L, Int.MAX_VALUE.toLong())
                .toInt()
        } ?: 0
        val trailingGap = ((nowMillis - validEntries.last()).coerceAtLeast(0L) / SmokeFreeAnchorResolver.DAY_MILLIS)
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()
        return maxOf(internalMax, initialGap, trailingGap)
    }

    fun currentSmokeFreeStreakDays(
        entries: List<Long>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        trackingStartMillis: Long? = null,
        nowMillis: Long = System.currentTimeMillis(),
        appMode: AppMode = AppMode.TRACKING,
        quitDateMillis: Long = 0L
    ): Int {
        val validEntries = entries.filter { it in 1L..nowMillis }
        return SmokeFreeAnchorResolver.resolveCurrentStreakDays(
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            lastSmokedTimestamp = validEntries.maxOrNull(),
            firstAppLaunchMillis = if (appMode == AppMode.SMOKE_FREE) trackingStartMillis else null,
            zoneId = zoneId,
            nowMillis = nowMillis
        )
    }
}
