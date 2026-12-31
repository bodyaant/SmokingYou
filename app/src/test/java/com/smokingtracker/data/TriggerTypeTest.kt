package com.smokingtracker.data

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TriggerTypeTest {

    @Test
    fun `normalizeCustomName trims and collapses internal whitespace`() {
        assertEquals("", TriggerItem.normalizeCustomName("   \t\n  "))
        assertEquals("After work", TriggerItem.normalizeCustomName("  After   work \n "))
        assertEquals("Coffee break", TriggerItem.normalizeCustomName("Coffee\t\tbreak"))
    }

    @Test
    fun `canonicalKey resolves built-in triggers case-insensitively and strips empty custom prefix`() {
        assertEquals("Stress", TriggerItem.canonicalKey("  stress "))
        assertEquals("Food/Coffee", TriggerItem.canonicalKey("food_coffee"))
        assertEquals("Food/Coffee", TriggerItem.canonicalKey("FOOD/COFFEE"))
        assertEquals("My trigger", TriggerItem.canonicalKey("  My   trigger "))

        assertEquals("", TriggerItem.canonicalKey("custom:"))
        assertEquals("", TriggerItem.canonicalKey("  custom:   "))
        assertEquals("custom:Work", TriggerItem.canonicalKey("custom:  Work  "))
    }

    @Test
    fun `TriggerType fromKey matches keys and enum names case-insensitively`() {
        assertEquals(TriggerType.STRESS, TriggerType.fromKey("stress"))
        assertEquals(TriggerType.BOREDOM, TriggerType.fromKey("BOREDOM"))
        assertEquals(TriggerType.FOOD_COFFEE, TriggerType.fromKey("food_coffee"))
        assertEquals(TriggerType.FOOD_COFFEE, TriggerType.fromKey("food/coffee"))
        assertNull(TriggerType.fromKey("unknown_trigger"))
        assertNull(TriggerType.fromKey("   "))
        assertNull(TriggerType.fromKey(null))
    }
}
