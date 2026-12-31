package com.smokingtracker.domain.home

import com.smokingtracker.AchievementsCoordinator
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.widget.WidgetUpdateManager
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class HomeEntryMutator(
    private val repository: SmokingRepository,
    private val appMetaPreferences: AppMetaPreferences,
    private val achievementsCoordinator: AchievementsCoordinator,
    private val widgetUpdateManager: WidgetUpdateManager,
) {
    private val entryMutationMutex = Mutex()
    private val lastEntryActionTimestampNs = AtomicLong(0L)
    internal val recentSmokedEntryCreationTimesMs = ConcurrentHashMap<Long, Long>()

    suspend fun addSmokedEntry(
        timestamp: Long = System.currentTimeMillis(),
        trigger: String?,
    ): Boolean {
        if (!allowEntryAddAction()) return false
        val validTimestamp = sanitizeTimestamp(timestamp) ?: return false
        val cleanTrigger = sanitizeTrigger(trigger)

        return entryMutationMutex.withLock {
            val insertedId = repository.addEntry(validTimestamp, cleanTrigger)
            if (insertedId <= 0L) return@withLock false

            recordSmokedEntryCreationTime(insertedId)
            achievementsCoordinator.checkAndUpdateSuspend()
            widgetUpdateManager.updateAllAsync()
            true
        }
    }

    suspend fun addResistedEntry(
        trigger: String?,
        timestamp: Long = System.currentTimeMillis(),
        markMindfulPauseCompleted: Boolean = false,
    ): Boolean {
        if (!allowEntryAddAction()) return false
        val validTimestamp = sanitizeTimestamp(timestamp) ?: return false
        val cleanTrigger = sanitizeTrigger(trigger)

        return entryMutationMutex.withLock {
            val insertedId = repository.addResistedEntry(validTimestamp, cleanTrigger)
            if (insertedId <= 0L) return@withLock false

            if (markMindfulPauseCompleted) {
                appMetaPreferences.setHasCompletedMindfulPause(true)
            }
            achievementsCoordinator.checkAndUpdateSuspend()
            widgetUpdateManager.updateAllAsync()
            true
        }
    }

    suspend fun removeEntry(id: Long, timestamp: Long, isResisted: Boolean): Boolean {
        if (id <= 0L) return false
        return entryMutationMutex.withLock {
            val now = System.currentTimeMillis()
            val cancelledWithin10s = determineHesitantCancellation(
                id = id,
                timestamp = timestamp,
                isResisted = isResisted,
                recentSmokedEntryCreationTimesMs = recentSmokedEntryCreationTimesMs,
                now = now,
            )

            val removed = repository.removeEntryById(id)
            if (!removed) return@withLock false

            if (cancelledWithin10s) {
                appMetaPreferences.setHasCancelledWithin10s(true)
            }
            achievementsCoordinator.checkAndUpdateSuspend()
            widgetUpdateManager.updateAllAsync()
            true
        }
    }

    suspend fun editEntryTimestamp(id: Long, oldTimestamp: Long, newTimestamp: Long): Boolean {
        if (id <= 0L) return false
        val validNewTimestamp = sanitizeTimestamp(newTimestamp) ?: return false
        if (validNewTimestamp == oldTimestamp) return false

        return entryMutationMutex.withLock {
            val updated = repository.updateEntryTimestampById(id, validNewTimestamp)
            if (!updated) return@withLock false

            achievementsCoordinator.checkAndUpdateSuspend()
            widgetUpdateManager.updateAllAsync()
            true
        }
    }

    suspend fun updateEntryTrigger(id: Long, trigger: String?): Boolean {
        if (id <= 0L) return false
        val cleanTrigger = sanitizeTrigger(trigger)

        return entryMutationMutex.withLock {
            val updated = repository.updateEntryTriggerById(id, cleanTrigger)
            if (!updated) return@withLock false

            achievementsCoordinator.checkAndUpdateSuspend()
            widgetUpdateManager.updateAllAsync()
            true
        }
    }

    suspend fun recordRelapse(
        timestamp: Long = System.currentTimeMillis(),
        trigger: String? = null,
        switchToTracking: Boolean = false,
        onSwitchToTracking: suspend () -> Unit = {},
    ): Boolean {
        if (!allowEntryAddAction()) return false
        val validTimestamp = sanitizeTimestamp(timestamp) ?: return false
        val cleanTrigger = sanitizeTrigger(trigger)

        return entryMutationMutex.withLock {
            val insertedId = repository.addEntry(validTimestamp, cleanTrigger)
            if (insertedId <= 0L) return@withLock false

            recordSmokedEntryCreationTime(insertedId)
            if (switchToTracking) {
                onSwitchToTracking()
            }
            achievementsCoordinator.checkAndUpdateSuspend()
            widgetUpdateManager.updateAllAsync(forceStaticWidgets = switchToTracking)
            true
        }
    }

    suspend fun refreshState() {
        achievementsCoordinator.checkAndUpdateSuspend()
        widgetUpdateManager.updateAllAsync()
    }

    private fun recordSmokedEntryCreationTime(entryId: Long) {
        val now = System.currentTimeMillis()
        recentSmokedEntryCreationTimesMs[entryId] = now
        if (recentSmokedEntryCreationTimesMs.size > 64) {
            val cutoff = now - CREATION_TRACKING_TTL_MS
            val iterator = recentSmokedEntryCreationTimesMs.entries.iterator()
            while (iterator.hasNext()) {
                if (iterator.next().value < cutoff) {
                    iterator.remove()
                }
            }
        }
    }

    private fun allowEntryAddAction(): Boolean {
        val nowNs = System.nanoTime()
        val prevNs = lastEntryActionTimestampNs.get()
        if (prevNs != 0L && (nowNs - prevNs) in 0L until ENTRY_ACTION_DEBOUNCE_NS) {
            return false
        }
        return lastEntryActionTimestampNs.compareAndSet(prevNs, nowNs)
    }

    companion object {
        const val CANCEL_WINDOW_MS = 10_000L
        const val ENTRY_ACTION_DEBOUNCE_NS = 350_000_000L
        const val CREATION_TRACKING_TTL_MS = 60_000L
        const val FUTURE_CLOCK_SKEW_TOLERANCE_MS = 60_000L

        internal fun sanitizeTimestamp(
            timestamp: Long,
            nowMillis: Long = System.currentTimeMillis(),
        ): Long? {
            if (timestamp <= 0L) return null
            if (timestamp > nowMillis + FUTURE_CLOCK_SKEW_TOLERANCE_MS) return null
            return timestamp.coerceAtMost(nowMillis)
        }

        internal fun sanitizeTrigger(trigger: String?): String? {
            val normalized = trigger?.let(TriggerItem::normalizeCustomName)?.takeIf { it.isNotEmpty() }
                ?: return null
            return TriggerType.fromKey(normalized)?.key ?: normalized
        }

        internal fun determineHesitantCancellation(
            id: Long,
            timestamp: Long,
            isResisted: Boolean,
            recentSmokedEntryCreationTimesMs: MutableMap<Long, Long>,
            now: Long = System.currentTimeMillis(),
        ): Boolean {
            if (isResisted) {
                recentSmokedEntryCreationTimesMs.remove(id)
                return false
            }
            val createdAt = recentSmokedEntryCreationTimesMs.remove(id)
            return if (createdAt != null) {
                (now - createdAt) in 0L..CANCEL_WINDOW_MS
            } else {
                timestamp > 0L && (now - timestamp) in 0L..CANCEL_WINDOW_MS
            }
        }
    }
}
