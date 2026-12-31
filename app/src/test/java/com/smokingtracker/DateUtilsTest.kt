package com.smokingtracker

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.util.Locale

class DateUtilsTest {

    @Test
    fun `respects explicit unicode fw extension on app locale`() {
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(Locale.forLanguageTag("en-US-u-fw-mon"), systemLocale = Locale.forLanguageTag("en-US")))
        assertEquals(DayOfWeek.SUNDAY, firstDayOfWeek(Locale.forLanguageTag("ru-RU-u-fw-sun"), systemLocale = Locale.forLanguageTag("ru-RU")))
        assertEquals(DayOfWeek.SATURDAY, firstDayOfWeek(Locale.forLanguageTag("en-GB-u-fw-sat"), systemLocale = Locale.forLanguageTag("en-GB")))
    }

    @Test
    fun `inherits unicode fw extension from system locale when app locale has none`() {
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(Locale.forLanguageTag("en"), systemLocale = Locale.forLanguageTag("en-US-u-fw-mon")))
        assertEquals(DayOfWeek.SUNDAY, firstDayOfWeek(Locale.forLanguageTag("ru"), systemLocale = Locale.forLanguageTag("ru-RU-u-fw-sun")))
    }

    @Test
    fun `bare english falls back to system region or ISO monday`() {
        val bareEn = Locale.forLanguageTag("en")
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(bareEn, systemLocale = Locale.forLanguageTag("ru-RU")))
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(bareEn, systemLocale = Locale.forLanguageTag("de-DE")))
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(bareEn, systemLocale = Locale.forLanguageTag("en-GB")))
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(bareEn, systemLocale = Locale.forLanguageTag("fr-FR")))
        assertEquals(DayOfWeek.SUNDAY, firstDayOfWeek(bareEn, systemLocale = Locale.forLanguageTag("en-US")))
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(bareEn, systemLocale = null))
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(bareEn, systemLocale = Locale.forLanguageTag("en")))
    }

    @Test
    fun `bare portuguese uses system region when available`() {
        val barePt = Locale.forLanguageTag("pt")
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(barePt, systemLocale = Locale.forLanguageTag("de-DE")))
        assertEquals(DayOfWeek.SUNDAY, firstDayOfWeek(barePt, systemLocale = Locale.forLanguageTag("pt-BR")))
        assertEquals(
            java.time.temporal.WeekFields.of(Locale.forLanguageTag("pt-PT")).firstDayOfWeek,
            firstDayOfWeek(barePt, systemLocale = Locale.forLanguageTag("pt-PT")),
        )
    }

    @Test
    fun `bare monday-default locale stays monday on US system`() {
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(Locale.forLanguageTag("ru"), systemLocale = Locale.forLanguageTag("en-US")))
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(Locale.forLanguageTag("de"), systemLocale = Locale.forLanguageTag("en-US")))
    }

    @Test
    fun `explicit region locales use their own CLDR week start`() {
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(Locale.forLanguageTag("en-GB"), systemLocale = Locale.forLanguageTag("en-US")))
        assertEquals(DayOfWeek.SUNDAY, firstDayOfWeek(Locale.forLanguageTag("en-US"), systemLocale = Locale.forLanguageTag("de-DE")))
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(Locale.forLanguageTag("de-DE"), systemLocale = Locale.forLanguageTag("en-US")))
    }
}
