package com.smokingtracker.domain.statistics

import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.daysBetween
import com.smokingtracker.toLocalDate
import java.time.ZoneId

/**
 * Single source of truth for resolving when the user's current smoke-free period started.
 *
 * In [AppMode.TRACKING], the timer only runs from an actual smoked entry (returning `null` before
 * the user starts logging cigarettes). In [AppMode.SMOKE_FREE], it anchors on `quitDateMillis` or
 * the latest relapse timestamp if a slip occurred after quitting.
 */
object SmokeFreeAnchorResolver {

    fun resolveTimerAnchorMillis(
        appMode: AppMode,
        quitDateMillis: Long,
        lastSmokedTimestamp: Long?,
        firstAppLaunchMillis: Long? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (nowMillis <= 0L) return null
        val validLastSmoked = lastSmokedTimestamp?.takeIf { it in 1L..nowMillis }
        return when (appMode) {
            AppMode.TRACKING -> validLastSmoked
            AppMode.SMOKE_FREE -> {
                val validQuitDate = quitDateMillis.takeIf { it in 1L..nowMillis }
                val validLaunch = firstAppLaunchMillis?.takeIf { it in 1L..nowMillis }
                when {
                    validQuitDate != null && validLastSmoked != null -> maxOf(validQuitDate, validLastSmoked)
                    validQuitDate != null -> validQuitDate
                    validLastSmoked != null -> validLastSmoked
                    else -> validLaunch
                }
            }
        }
    }

    fun resolveElapsedSmokeFreeMillis(
        appMode: AppMode,
        quitDateMillis: Long,
        lastSmokedTimestamp: Long?,
        firstAppLaunchMillis: Long? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val anchor = resolveTimerAnchorMillis(
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            lastSmokedTimestamp = lastSmokedTimestamp,
            firstAppLaunchMillis = firstAppLaunchMillis,
            nowMillis = nowMillis
        ) ?: return 0L
        return (nowMillis - anchor).coerceAtLeast(0L)
    }

    fun resolveCurrentStreakDays(
        appMode: AppMode,
        quitDateMillis: Long,
        lastSmokedTimestamp: Long?,
        firstAppLaunchMillis: Long? = null,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val anchor = resolveTimerAnchorMillis(
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            lastSmokedTimestamp = lastSmokedTimestamp,
            firstAppLaunchMillis = firstAppLaunchMillis,
            nowMillis = nowMillis
        ) ?: return 0
        val anchorDate = toLocalDate(anchor, zoneId)
        val today = toLocalDate(nowMillis, zoneId)
        if (anchorDate.isAfter(today)) return 0
        return daysBetween(anchorDate, today).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    }
}
