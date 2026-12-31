package com.smokingtracker.ui.home.components

import com.smokingtracker.data.TriggerItem
import java.time.ZoneId
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

internal object EntryItemHelpers {

    fun resolveEditedEntryTimestamp(
        entryTime: Long,
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        val editedCal = Calendar.getInstance(TimeZone.getTimeZone(zoneId)).apply {
            timeInMillis = entryTime
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return editedCal.timeInMillis.takeIf { it <= nowMillis }
    }

    fun resolveDisplayTriggers(
        allTriggers: List<TriggerItem>,
        currentTrigger: String?,
    ): List<TriggerItem> {
        val cleanTrigger = currentTrigger?.trim()?.takeIf { it.isNotEmpty() } ?: return allTriggers
        val hasExisting = allTriggers.any { it.key.equals(cleanTrigger, ignoreCase = true) }
        if (hasExisting) return allTriggers
        return allTriggers + TriggerItem(
            key = cleanTrigger,
            labelResId = null,
            customName = cleanTrigger.removePrefix(TriggerItem.CUSTOM_KEY_PREFIX),
            isCustom = true,
            isEnabled = false,
        )
    }

    fun resolveNextTriggerSelection(
        currentTrigger: String?,
        clickedKey: String,
    ): String? = if (currentTrigger != null && currentTrigger.equals(clickedKey, ignoreCase = true)) {
        null
    } else {
        clickedKey
    }

    fun decomposeIntervalHoursMinutes(
        entryTime: Long,
        prevEntryTime: Long,
    ): Pair<Long, Long> {
        val diffMs = entryTime - prevEntryTime
        val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMs) % 60
        return hours to minutes
    }
}
