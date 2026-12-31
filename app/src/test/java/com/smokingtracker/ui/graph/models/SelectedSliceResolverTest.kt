package com.smokingtracker.ui.graph.models

import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import com.smokingtracker.data.local.SmokingEntryEntity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Calendar
import java.util.TimeZone

class SelectedSliceResolverTest {

    private val utcZone = ZoneId.of("UTC")
    private val utcTimeZone = TimeZone.getTimeZone("UTC")
    // 2026-06-17 is a Wednesday.
    private val wednesday = LocalDate.of(2026, 6, 17)

    private fun calAt(date: LocalDate, hour: Int = 12, minute: Int = 0): Calendar =
        Calendar.getInstance(utcTimeZone).apply {
            clear()
            set(date.year, date.monthValue - 1, date.dayOfMonth, hour, minute, 0)
        }

    private fun millisAt(date: LocalDate, hour: Int, minute: Int = 0): Long =
        date.atTime(LocalTime.of(hour, minute)).atZone(utcZone).toInstant().toEpochMilli()

    @Test
    fun `returns null when selection is missing, out of bounds, or in future`() {
        val data = listOf(1, 2, 3, 4)
        val cal = calAt(wednesday)

        assertNull(
            resolveSelectedSliceData(
                selectedIndex = null,
                todayIndex = 2,
                selectedPeriod = ChartPeriod.WEEK,
                currentData = data,
                triggerEntities = emptyList(),
                periodDate = cal,
                packPrice = 200f,
                packSize = 20,
                tooltipFormatter = { "s$it" },
            ),
        )
        assertNull(
            resolveSelectedSliceData(
                selectedIndex = -1,
                todayIndex = 2,
                selectedPeriod = ChartPeriod.WEEK,
                currentData = data,
                triggerEntities = emptyList(),
                periodDate = cal,
                packPrice = 200f,
                packSize = 20,
                tooltipFormatter = { "s$it" },
            ),
        )
        assertNull(
            resolveSelectedSliceData(
                selectedIndex = 4,
                todayIndex = null,
                selectedPeriod = ChartPeriod.WEEK,
                currentData = data,
                triggerEntities = emptyList(),
                periodDate = cal,
                packPrice = 200f,
                packSize = 20,
                tooltipFormatter = { "s$it" },
            ),
        )
        assertNull(
            resolveSelectedSliceData(
                selectedIndex = 3,
                todayIndex = 2,
                selectedPeriod = ChartPeriod.WEEK,
                currentData = data,
                triggerEntities = emptyList(),
                periodDate = cal,
                packPrice = 200f,
                packSize = 20,
                tooltipFormatter = { "s$it" },
            ),
        )
    }

    @Test
    fun `computes cost when packSize is positive and returns zero otherwise`() {
        val cal = calAt(wednesday)
        val positive = resolveSelectedSliceData(
            selectedIndex = 0,
            todayIndex = 0,
            selectedPeriod = ChartPeriod.MONTH,
            currentData = listOf(5),
            triggerEntities = emptyList(),
            periodDate = cal,
            packPrice = 200f,
            packSize = 20,
            tooltipFormatter = { "June 1" },
        )
        assertNotNull(positive)
        assertEquals("June 1", positive!!.dateFormatted)
        assertEquals(5, positive.count)
        assertEquals(50f, positive.cost, 0.001f)
        assertNull(positive.avgInterval)
        assertNull(positive.topTriggerKey)

        val zeroPack = resolveSelectedSliceData(
            selectedIndex = 0,
            todayIndex = 0,
            selectedPeriod = ChartPeriod.MONTH,
            currentData = listOf(5),
            triggerEntities = emptyList(),
            periodDate = cal,
            packPrice = 200f,
            packSize = 0,
            tooltipFormatter = { "June 1" },
        )
        assertEquals(0f, zeroPack!!.cost, 0.001f)
    }

    @Test
    fun `filters half-open bounds accurately for DAY, WEEK, MONTH, and YEAR`() {
        val cal = calAt(wednesday)

        // DAY: hour 14 is [14:00, 15:00)
        val dayEntities = listOf(
            SmokingEntryEntity(timestamp = millisAt(wednesday, 13, 59), trigger = "Boredom"),
            SmokingEntryEntity(timestamp = millisAt(wednesday, 14, 0), trigger = "Stress"),
            SmokingEntryEntity(timestamp = millisAt(wednesday, 14, 30), trigger = "Stress"),
            SmokingEntryEntity(timestamp = millisAt(wednesday, 15, 0), trigger = "Alcohol"),
        )
        val dayResult = resolveSelectedSliceData(
            selectedIndex = 14,
            todayIndex = 23,
            selectedPeriod = ChartPeriod.DAY,
            currentData = List(24) { if (it == 14) 2 else 0 },
            triggerEntities = dayEntities,
            periodDate = cal,
            packPrice = 100f,
            packSize = 20,
            tooltipFormatter = { "14:00" },
        )!!
        assertEquals(30, dayResult.avgInterval)
        assertEquals(TriggerType.STRESS.key, dayResult.topTriggerKey)

        // WEEK with MONDAY start: index 0 is 2026-06-15; with SUNDAY start: index 0 is 2026-06-14
        val monday = LocalDate.of(2026, 6, 15)
        val sunday = LocalDate.of(2026, 6, 14)
        val weekEntities = listOf(
            SmokingEntryEntity(timestamp = millisAt(sunday, 10), trigger = "Social"),
            SmokingEntryEntity(timestamp = millisAt(monday, 10), trigger = "Routine"),
            SmokingEntryEntity(timestamp = millisAt(monday, 11), trigger = "Routine"),
        )
        val weekMon = resolveSelectedSliceData(
            selectedIndex = 0,
            todayIndex = 6,
            selectedPeriod = ChartPeriod.WEEK,
            currentData = List(7) { 1 },
            triggerEntities = weekEntities,
            periodDate = cal,
            packPrice = 100f,
            packSize = 20,
            tooltipFormatter = { "Mon" },
            firstDayOfWeek = DayOfWeek.MONDAY,
        )!!
        assertEquals(60, weekMon.avgInterval)
        assertEquals(TriggerType.ROUTINE.key, weekMon.topTriggerKey)

        val weekSun = resolveSelectedSliceData(
            selectedIndex = 0,
            todayIndex = 6,
            selectedPeriod = ChartPeriod.WEEK,
            currentData = List(7) { 1 },
            triggerEntities = weekEntities,
            periodDate = cal,
            packPrice = 100f,
            packSize = 20,
            tooltipFormatter = { "Sun" },
            firstDayOfWeek = DayOfWeek.SUNDAY,
        )!!
        assertNull(weekSun.avgInterval)
        assertEquals(TriggerType.SOCIAL.key, weekSun.topTriggerKey)

        // MONTH: index 16 is June 17
        val monthEntities = listOf(
            SmokingEntryEntity(timestamp = millisAt(LocalDate.of(2026, 6, 16), 23, 59), trigger = "Alcohol"),
            SmokingEntryEntity(timestamp = millisAt(wednesday, 8, 0), trigger = "Food/Coffee"),
            SmokingEntryEntity(timestamp = millisAt(LocalDate.of(2026, 6, 18), 0, 0), trigger = "Alcohol"),
        )
        val monthResult = resolveSelectedSliceData(
            selectedIndex = 16,
            todayIndex = 29,
            selectedPeriod = ChartPeriod.MONTH,
            currentData = List(30) { 1 },
            triggerEntities = monthEntities,
            periodDate = cal,
            packPrice = 100f,
            packSize = 20,
            tooltipFormatter = { "Jun 17" },
        )!!
        assertEquals(TriggerType.FOOD_COFFEE.key, monthResult.topTriggerKey)

        // YEAR: index 5 is June [2026-06-01, 2026-07-01)
        val yearEntities = listOf(
            SmokingEntryEntity(timestamp = millisAt(LocalDate.of(2026, 5, 31), 23, 59), trigger = "Alcohol"),
            SmokingEntryEntity(timestamp = millisAt(LocalDate.of(2026, 6, 1), 0, 0), trigger = "Boredom"),
            SmokingEntryEntity(timestamp = millisAt(LocalDate.of(2026, 7, 1), 0, 0), trigger = "Alcohol"),
        )
        val yearResult = resolveSelectedSliceData(
            selectedIndex = 5,
            todayIndex = 11,
            selectedPeriod = ChartPeriod.YEAR,
            currentData = List(12) { 1 },
            triggerEntities = yearEntities,
            periodDate = cal,
            packPrice = 100f,
            packSize = 20,
            tooltipFormatter = { "Jun" },
        )!!
        assertEquals(TriggerType.BOREDOM.key, yearResult.topTriggerKey)
    }

    @Test
    fun `switches resisted filter and sleep filter by mode`() {
        val cal = calAt(wednesday)
        val entities = listOf(
            // Smoked entries 10h apart -> filtered out by sleep filter in TRACKING
            SmokingEntryEntity(timestamp = millisAt(wednesday, 1, 0), trigger = "Stress", isResisted = false),
            SmokingEntryEntity(timestamp = millisAt(wednesday, 11, 0), trigger = "Stress", isResisted = false),
            // Resisted entries 10h apart -> sleep filter disabled in SMOKE_FREE
            SmokingEntryEntity(timestamp = millisAt(wednesday, 1, 0), trigger = "Routine", isResisted = true),
            SmokingEntryEntity(timestamp = millisAt(wednesday, 11, 0), trigger = "Routine", isResisted = true),
        )

        val tracking = resolveSelectedSliceData(
            selectedIndex = 16,
            todayIndex = 29,
            selectedPeriod = ChartPeriod.MONTH,
            currentData = List(30) { 2 },
            triggerEntities = entities,
            periodDate = cal,
            packPrice = 200f,
            packSize = 20,
            tooltipFormatter = { "Jun 17" },
            isSmokeFreeMode = false,
        )!!
        assertNull(tracking.avgInterval)
        assertEquals(TriggerType.STRESS.key, tracking.topTriggerKey)

        val smokeFree = resolveSelectedSliceData(
            selectedIndex = 16,
            todayIndex = 29,
            selectedPeriod = ChartPeriod.MONTH,
            currentData = List(30) { 2 },
            triggerEntities = entities,
            periodDate = cal,
            packPrice = 200f,
            packSize = 20,
            tooltipFormatter = { "Jun 17" },
            isSmokeFreeMode = true,
        )!!
        assertEquals(600, smokeFree.avgInterval)
        assertEquals(TriggerType.ROUTINE.key, smokeFree.topTriggerKey)
    }

    @Test
    fun `normalizes built-in and custom trigger keys ignoring blanks`() {
        val cal = calAt(wednesday)
        val entities = listOf(
            SmokingEntryEntity(timestamp = millisAt(wednesday, 9, 0), trigger = null),
            SmokingEntryEntity(timestamp = millisAt(wednesday, 9, 10), trigger = "   "),
            SmokingEntryEntity(timestamp = millisAt(wednesday, 9, 20), trigger = "stress"),
            SmokingEntryEntity(timestamp = millisAt(wednesday, 9, 30), trigger = "STRESS"),
            SmokingEntryEntity(timestamp = millisAt(wednesday, 9, 40), trigger = "custom:Walk"),
        )
        val builtIn = resolveSelectedSliceData(
            selectedIndex = 9,
            todayIndex = 23,
            selectedPeriod = ChartPeriod.DAY,
            currentData = List(24) { 5 },
            triggerEntities = entities,
            periodDate = cal,
            packPrice = 200f,
            packSize = 20,
            tooltipFormatter = { "09:00" },
        )!!
        assertEquals(TriggerType.STRESS.key, builtIn.topTriggerKey)

        val customEntities = listOf(
            SmokingEntryEntity(timestamp = millisAt(wednesday, 9, 0), trigger = "custom: Coffee  Break "),
            SmokingEntryEntity(timestamp = millisAt(wednesday, 9, 10), trigger = "custom:coffee break"),
            SmokingEntryEntity(timestamp = millisAt(wednesday, 9, 20), trigger = "Stress"),
        )
        val custom = resolveSelectedSliceData(
            selectedIndex = 9,
            todayIndex = 23,
            selectedPeriod = ChartPeriod.DAY,
            currentData = List(24) { 3 },
            triggerEntities = customEntities,
            periodDate = cal,
            packPrice = 200f,
            packSize = 20,
            tooltipFormatter = { "09:00" },
        )!!
        assertEquals("${TriggerItem.CUSTOM_KEY_PREFIX}Coffee Break", custom.topTriggerKey)
    }
}
