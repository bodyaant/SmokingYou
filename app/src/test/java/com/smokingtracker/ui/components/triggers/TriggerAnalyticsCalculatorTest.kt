package com.smokingtracker.ui.components.triggers

import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.ui.components.triggers.models.TriggerTrendType
import com.smokingtracker.ui.graph.models.TriggerPeriod
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.Calendar

class TriggerAnalyticsCalculatorTest {

    private val dayMillis = 24L * 60L * 60L * 1000L

    private fun millisAt(hour: Int, daysAgo: Int = 0, baseNow: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = baseNow - daysAgo * dayMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 15)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    @Test
    fun `calculateTriggerPeriodAnalytics computes week window, coverage, and trends`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 10, 20, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val entries = listOf(
            // Current 7 days (daysAgo = 0..6): 4 entries, 3 tagged
            SmokingEntryEntity(id = 1, timestamp = now - 1 * dayMillis, trigger = "Stress"),
            SmokingEntryEntity(id = 2, timestamp = now - 2 * dayMillis, trigger = "Stress"),
            SmokingEntryEntity(id = 3, timestamp = now - 3 * dayMillis, trigger = "Social"),
            SmokingEntryEntity(id = 4, timestamp = now - 4 * dayMillis, trigger = null),
            // Previous 7 days (7..13 days ago): Stress x1, Boredom x2, Social x1
            SmokingEntryEntity(id = 5, timestamp = now - 8 * dayMillis, trigger = "Stress"),
            SmokingEntryEntity(id = 6, timestamp = now - 9 * dayMillis, trigger = "Boredom"),
            SmokingEntryEntity(id = 7, timestamp = now - 10 * dayMillis, trigger = "Boredom"),
            SmokingEntryEntity(id = 8, timestamp = now - 11 * dayMillis, trigger = "Social"),
            // Older entry (outside 14 days)
            SmokingEntryEntity(id = 9, timestamp = now - 25 * dayMillis, trigger = "Alcohol"),
        )

        val week = calculateTriggerPeriodAnalytics(entries, TriggerPeriod.WEEK, nowMillis = now)

        assertEquals(4, week.totalEntriesInPeriod)
        assertEquals(3, week.taggedEntriesCount)
        assertEquals(75, week.coveragePercent)
        assertEquals(2, week.sortedTriggers.size)

        val first = week.sortedTriggers[0]
        assertEquals("Stress", first.key)
        assertEquals(2, first.count)
        assertEquals(67, first.percent)
        assertEquals(TriggerTrendType.INCREASED, first.trend.type)
        assertEquals(1, first.trend.delta)

        val second = week.sortedTriggers[1]
        assertEquals("Social", second.key)
        assertEquals(1, second.count)
        assertEquals(33, second.percent)
        assertEquals(TriggerTrendType.SAME, second.trend.type)
        assertEquals(0, second.trend.delta)

        assertEquals("Stress", week.topTrigger?.key)
    }

    @Test
    fun `calculateTriggerPeriodAnalytics handles month NEW and DECREASED trends and ALL_TIME NONE`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 10, 20, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val entries = listOf(
            // Current 30d: Food/Coffee x1, Stress x1
            SmokingEntryEntity(id = 1, timestamp = now - 5 * dayMillis, trigger = "Food/Coffee"),
            SmokingEntryEntity(id = 2, timestamp = now - 10 * dayMillis, trigger = "Stress"),
            // Previous 30d (30..60d ago): Stress x3
            SmokingEntryEntity(id = 3, timestamp = now - 35 * dayMillis, trigger = "Stress"),
            SmokingEntryEntity(id = 4, timestamp = now - 40 * dayMillis, trigger = "Stress"),
            SmokingEntryEntity(id = 5, timestamp = now - 45 * dayMillis, trigger = "Stress"),
        )

        val month = calculateTriggerPeriodAnalytics(entries, TriggerPeriod.MONTH, nowMillis = now)
        assertEquals(2, month.sortedTriggers.size)
        // Tie-break: Food/Coffee before Stress alphabetically
        assertEquals("Food/Coffee", month.sortedTriggers[0].key)
        assertEquals(TriggerTrendType.NEW, month.sortedTriggers[0].trend.type)
        assertEquals(1, month.sortedTriggers[0].trend.delta)

        assertEquals("Stress", month.sortedTriggers[1].key)
        assertEquals(TriggerTrendType.DECREASED, month.sortedTriggers[1].trend.type)
        assertEquals(2, month.sortedTriggers[1].trend.delta)

        val allTime = calculateTriggerPeriodAnalytics(entries, TriggerPeriod.ALL_TIME, nowMillis = now)
        assertEquals(5, allTime.totalEntriesInPeriod)
        assertEquals(5, allTime.taggedEntriesCount)
        assertEquals(100, allTime.coveragePercent)
        assertEquals("Stress", allTime.topTrigger?.key)
        assertEquals(TriggerTrendType.NONE, allTime.topTrigger?.trend?.type)
    }

    @Test
    fun `calculateTriggerPeriodAnalytics handles empty dataset`() {
        val result = calculateTriggerPeriodAnalytics(emptyList(), TriggerPeriod.WEEK, nowMillis = 1_000_000L)

        assertEquals(0, result.totalEntriesInPeriod)
        assertEquals(0, result.taggedEntriesCount)
        assertEquals(0, result.coveragePercent)
        assertEquals(0, result.sortedTriggers.size)
        assertNull(result.topTrigger)
        assertNull(result.topTriggerPeakPeriodResId)
        assertEquals(4, result.quadrantDominants.size)
    }

    @Test
    fun `calculateQuadrantDominantTriggers tie breaks deterministically`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 10, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val entries = listOf(
            SmokingEntryEntity(id = 1, timestamp = millisAt(hour = 9, baseNow = now), trigger = "Stress"),
            SmokingEntryEntity(id = 2, timestamp = millisAt(hour = 10, baseNow = now), trigger = "Boredom"),
            SmokingEntryEntity(id = 3, timestamp = millisAt(hour = 20, baseNow = now), trigger = "Social"),
        )

        val dominants = calculateQuadrantDominantTriggers(entries)
        assertEquals(4, dominants.size)
        assertNull(dominants[0].triggerKey)
        // Morning tie between Boredom (1) and Stress (1) -> "Boredom" wins alphabetically
        assertEquals("Boredom", dominants[1].triggerKey)
        assertEquals(1, dominants[1].count)
        assertEquals(2, dominants[1].totalInQuadrant)
        assertNull(dominants[2].triggerKey)
        assertEquals("Social", dominants[3].triggerKey)
    }

    @Test
    fun `resolveTriggerDisplayName handles built-in, custom, and prefixed custom keys`() {
        val builtInNames = mapOf(TriggerType.STRESS to "Localized Stress")

        assertEquals(
            "Localized Stress",
            resolveTriggerDisplayName("Stress") { builtInNames[it] ?: it.key },
        )
        assertEquals(
            "Traffic",
            resolveTriggerDisplayName("Traffic") { builtInNames[it] ?: it.key },
        )
        assertEquals(
            "Stress",
            resolveTriggerDisplayName("${TriggerItem.CUSTOM_KEY_PREFIX}Stress") { builtInNames[it] ?: it.key },
        )
    }

    @Test
    fun `calculateTriggerPeriodAnalytics merges case variants into a single trigger group`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 10, 20, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val entries = listOf(
            SmokingEntryEntity(id = 1, timestamp = now - 1 * dayMillis, trigger = "Coffee"),
            SmokingEntryEntity(id = 2, timestamp = now - 2 * dayMillis, trigger = "coffee"),
            SmokingEntryEntity(id = 3, timestamp = now - 3 * dayMillis, trigger = "COFfEe"),
            SmokingEntryEntity(id = 4, timestamp = now + 5 * dayMillis, trigger = "Coffee"), // future ignored
        )

        val result = calculateTriggerPeriodAnalytics(entries, TriggerPeriod.ALL_TIME, nowMillis = now)
        assertEquals(1, result.sortedTriggers.size)
        assertEquals(3, result.sortedTriggers.first().count)
        assertEquals(3, result.taggedEntriesCount)
    }

    @Test
    fun `calculateTriggerPeriodAnalytics includes single resisted craving across all periods`() {
        val dec27 = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 27, 15, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val dec28Now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 28, 17, 42, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val entries = listOf(
            SmokingEntryEntity(id = 1, timestamp = dec27, trigger = "Boredom", isResisted = true),
        )

        listOf(TriggerPeriod.ALL_TIME, TriggerPeriod.MONTH, TriggerPeriod.WEEK).forEach { period ->
            val result = calculateTriggerPeriodAnalytics(entries, period, nowMillis = dec28Now)
            assertEquals(1, result.totalEntriesInPeriod, "period=$period total")
            assertEquals(1, result.taggedEntriesCount, "period=$period tagged")
            assertEquals(100, result.coveragePercent, "period=$period coverage")
            assertEquals(1, result.sortedTriggers.size, "period=$period size")
            assertEquals("Boredom", result.topTrigger?.key, "period=$period top")
        }
    }
}
