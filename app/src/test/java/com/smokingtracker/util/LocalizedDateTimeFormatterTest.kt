package com.smokingtracker.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class LocalizedDateTimeFormatterTest {

    @Test
    fun `formatFullDate respects locale date ordering`() {
        val date = LocalDate.of(2026, 12, 25)

        val enUs = LocalizedDateTimeFormatter.formatFullDate(date, Locale.US)
        assertTrue("Expected US month-first date, got '$enUs'", enUs.startsWith("December") && enUs.contains("25") && enUs.contains("2026"))

        val zhCn = LocalizedDateTimeFormatter.formatFullDate(date, Locale.SIMPLIFIED_CHINESE)
        assertEquals("2026年12月25日", zhCn)

        val ru = LocalizedDateTimeFormatter.formatFullDate(date, Locale.forLanguageTag("ru-RU"))
        assertTrue("Expected Russian day-month-year, got '$ru'", ru.contains("25") && ru.contains("2026"))

        val de = LocalizedDateTimeFormatter.formatFullDate(date, Locale.GERMANY)
        assertTrue("Expected German day-month-year, got '$de'", de.contains("25") && de.contains("2026"))
    }

    @Test
    fun `formatTargetDate omits year when same year and includes year across boundary`() {
        val from = LocalDate.of(2026, 5, 1)
        val sameYear = LocalizedDateTimeFormatter.formatTargetDate(LocalDate.of(2026, 8, 15), Locale.US, from)
        val nextYear = LocalizedDateTimeFormatter.formatTargetDate(LocalDate.of(2027, 2, 10), Locale.US, from)

        assertFalse(sameYear.contains("2026"))
        assertTrue(nextYear.contains("2027"))
    }

    @Test
    fun `formatLocalTime, formatHourTick, and formatHourRange honor 12h and 24h`() {
        val time = LocalTime.of(14, 5)

        assertEquals("14:05", LocalizedDateTimeFormatter.formatLocalTime(time, Locale.US, is24Hour = true))
        val time12 = LocalizedDateTimeFormatter.formatLocalTime(time, Locale.US, is24Hour = false)
        assertTrue("Expected 12-hour format with PM, got '$time12'", time12.contains("2:05") && time12.uppercase(Locale.US).contains("PM"))

        assertEquals("14:00", LocalizedDateTimeFormatter.formatHourTick(14, Locale.US, is24Hour = true))
        val tick12 = LocalizedDateTimeFormatter.formatHourTick(14, Locale.US, is24Hour = false)
        assertTrue("Expected 2 PM, got '$tick12'", tick12.contains("2") && tick12.uppercase(Locale.US).contains("PM"))

        assertEquals("14:00–15:00", LocalizedDateTimeFormatter.formatHourRange(14, 15, Locale.US, is24Hour = true))
        val range12 = LocalizedDateTimeFormatter.formatHourRange(14, 15, Locale.US, is24Hour = false)
        assertTrue("Expected 12h range, got '$range12'", range12.contains("2") && range12.contains("3") && range12.contains("–"))
    }
}
