package com.smokingtracker.ui.home.components

import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class EntryItemHelpersTest {

    private val zone = ZoneId.of("UTC")

    @Test
    fun `resolveEditedEntryTimestamp preserves date, zeroes seconds and millis, and rejects future`() {
        val date = LocalDate.of(2026, 6, 15)
        val entryTime = date.atTime(LocalTime.of(10, 25, 47, 890)).atZone(zone).toInstant().toEpochMilli()
        val now = date.atTime(LocalTime.of(14, 0, 0, 0)).atZone(zone).toInstant().toEpochMilli()

        val past = EntryItemHelpers.resolveEditedEntryTimestamp(entryTime, 9, 15, now, zone)
        assertEquals(
            date.atTime(LocalTime.of(9, 15, 0, 0)).atZone(zone).toInstant().toEpochMilli(),
            past,
        )

        val exactNow = EntryItemHelpers.resolveEditedEntryTimestamp(entryTime, 14, 0, now, zone)
        assertEquals(now, exactNow)

        assertNull(EntryItemHelpers.resolveEditedEntryTimestamp(entryTime, 14, 1, now, zone))
    }

    @Test
    fun `resolveDisplayTriggers preserves list for blank or existing trigger and appends disabled custom fallback`() {
        val base = listOf(TriggerItem.fromBuiltIn(TriggerType.STRESS))

        assertEquals(base, EntryItemHelpers.resolveDisplayTriggers(base, null))
        assertEquals(base, EntryItemHelpers.resolveDisplayTriggers(base, "   "))
        assertEquals(base, EntryItemHelpers.resolveDisplayTriggers(base, "stress"))

        val withPrefixed = EntryItemHelpers.resolveDisplayTriggers(base, "  ${TriggerItem.CUSTOM_KEY_PREFIX}Night walk  ")
        assertEquals(2, withPrefixed.size)
        val addedPrefixed = withPrefixed.last()
        assertEquals("${TriggerItem.CUSTOM_KEY_PREFIX}Night walk", addedPrefixed.key)
        assertEquals("Night walk", addedPrefixed.customName)
        assertTrue(addedPrefixed.isCustom)
        assertFalse(addedPrefixed.isEnabled)

        val withPlain = EntryItemHelpers.resolveDisplayTriggers(base, "Balcony")
        assertEquals(2, withPlain.size)
        assertEquals("Balcony", withPlain.last().customName)
    }

    @Test
    fun `resolveNextTriggerSelection toggles matching key case-insensitively`() {
        assertNull(EntryItemHelpers.resolveNextTriggerSelection("Stress", "stress"))
        assertEquals("Coffee", EntryItemHelpers.resolveNextTriggerSelection("Stress", "Coffee"))
        assertEquals("Stress", EntryItemHelpers.resolveNextTriggerSelection(null, "Stress"))
    }

    @Test
    fun `decomposeIntervalHoursMinutes splits elapsed milliseconds into hours and remaining minutes`() {
        val t0 = Instant.parse("2026-06-15T10:00:00Z").toEpochMilli()
        assertEquals(0L to 45L, EntryItemHelpers.decomposeIntervalHoursMinutes(t0 + 45L * 60_000L, t0))
        assertEquals(2L to 0L, EntryItemHelpers.decomposeIntervalHoursMinutes(t0 + 120L * 60_000L, t0))
        assertEquals(2L to 17L, EntryItemHelpers.decomposeIntervalHoursMinutes(t0 + 137L * 60_000L, t0))
    }
}
