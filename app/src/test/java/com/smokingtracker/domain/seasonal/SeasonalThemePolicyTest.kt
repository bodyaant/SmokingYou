package com.smokingtracker.domain.seasonal

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class SeasonalThemePolicyTest {

    @Test
    fun `resolveActiveSeason and isWinterSeason respect December through January window`() {
        val nov30 = LocalDate.of(2026, 11, 30)
        val dec1 = LocalDate.of(2026, 12, 1)
        val dec25 = LocalDate.of(2026, 12, 25)
        val dec31 = LocalDate.of(2026, 12, 31)
        val jan1 = LocalDate.of(2027, 1, 1)
        val jan31 = LocalDate.of(2027, 1, 31)
        val feb1 = LocalDate.of(2027, 2, 1)
        val jul15 = LocalDate.of(2026, 7, 15)
        val leapFeb29 = LocalDate.of(2028, 2, 29)

        assertEquals(SeasonalTheme.NONE, SeasonalThemePolicy.resolveActiveSeason(nov30))
        assertFalse(SeasonalThemePolicy.isWinterSeason(nov30))

        assertEquals(SeasonalTheme.WINTER, SeasonalThemePolicy.resolveActiveSeason(dec1))
        assertTrue(SeasonalThemePolicy.isWinterSeason(dec1))
        assertTrue(SeasonalThemePolicy.isWinterSeason(dec25))
        assertTrue(SeasonalThemePolicy.isWinterSeason(dec31))
        assertTrue(SeasonalThemePolicy.isWinterSeason(jan1))
        assertTrue(SeasonalThemePolicy.isWinterSeason(jan31))

        assertEquals(SeasonalTheme.NONE, SeasonalThemePolicy.resolveActiveSeason(feb1))
        assertFalse(SeasonalThemePolicy.isWinterSeason(feb1))
        assertFalse(SeasonalThemePolicy.isWinterSeason(jul15))
        assertFalse(SeasonalThemePolicy.isWinterSeason(leapFeb29))
    }

    @Test
    fun `isWinterDecorActive requires both preference enabled and winter season`() {
        val dec25 = LocalDate.of(2026, 12, 25)
        val jul15 = LocalDate.of(2026, 7, 15)

        assertTrue(SeasonalThemePolicy.isWinterDecorActive(isPreferenceEnabled = true, date = dec25))
        assertFalse(SeasonalThemePolicy.isWinterDecorActive(isPreferenceEnabled = false, date = dec25))
        assertFalse(SeasonalThemePolicy.isWinterDecorActive(isPreferenceEnabled = true, date = jul15))
        assertFalse(SeasonalThemePolicy.isWinterDecorActive(isPreferenceEnabled = false, date = jul15))
    }

    @Test
    fun `epoch millis overload matches UTC boundaries`() {
        val utc = ZoneOffset.UTC
        val nov30End = LocalDateTime.of(2026, 11, 30, 23, 59, 59).toInstant(utc).toEpochMilli()
        val dec1Start = LocalDateTime.of(2026, 12, 1, 0, 0, 0).toInstant(utc).toEpochMilli()
        val jan31End = LocalDateTime.of(2027, 1, 31, 23, 59, 59).toInstant(utc).toEpochMilli()
        val feb1Start = LocalDateTime.of(2027, 2, 1, 0, 0, 0).toInstant(utc).toEpochMilli()

        assertFalse(SeasonalThemePolicy.isWinterSeason(nov30End, utc))
        assertTrue(SeasonalThemePolicy.isWinterSeason(dec1Start, utc))
        assertTrue(SeasonalThemePolicy.isWinterSeason(jan31End, utc))
        assertFalse(SeasonalThemePolicy.isWinterSeason(feb1Start, utc))

        assertFalse(SeasonalThemePolicy.isWinterDecorActive(true, nov30End, utc))
        assertTrue(SeasonalThemePolicy.isWinterDecorActive(true, dec1Start, utc))
        assertFalse(SeasonalThemePolicy.isWinterDecorActive(false, dec1Start, utc))
        assertTrue(SeasonalThemePolicy.isWinterDecorActive(true, jan31End, utc))
        assertFalse(SeasonalThemePolicy.isWinterDecorActive(true, feb1Start, utc))
    }
}
