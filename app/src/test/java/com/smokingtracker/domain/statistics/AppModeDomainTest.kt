package com.smokingtracker.domain.statistics

import com.google.gson.Gson
import com.smokingtracker.AchievementContext
import com.smokingtracker.AchievementsManager
import com.smokingtracker.BackupManager
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.daysBetween
import com.smokingtracker.isUtcPickerDatePastOrToday
import com.smokingtracker.localMillisToUtcDatePickerMillis
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.subtractYearsMillis
import com.smokingtracker.ui.detectDefaultCurrency
import com.smokingtracker.ui.sanitizePriceInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import java.util.concurrent.TimeUnit

class AppModeDomainTest {

    private val dayMs = TimeUnit.DAYS.toMillis(1)

    @Test
    fun enumParsing_handlesCaseWhitespaceAndInvalid() {
        assertEquals(AppMode.TRACKING, AppMode.fromName(null))
        assertEquals(AppMode.TRACKING, AppMode.fromName("   "))
        assertEquals(AppMode.TRACKING, AppMode.fromName("unknown"))
        assertEquals(AppMode.SMOKE_FREE, AppMode.fromName(" smoke_free "))

        assertEquals(QuickAddWidgetAction.LOG_SMOKE, QuickAddWidgetAction.fromName(null))
        assertEquals(QuickAddWidgetAction.LOG_SMOKE, QuickAddWidgetAction.fromName("invalid"))
        assertEquals(QuickAddWidgetAction.LOG_RESIST, QuickAddWidgetAction.fromName("log_resist"))
    }

    @Test
    fun anchorResolver_trackingIgnoresLaunchAndQuitDate() {
        val now = 1_765_000_000_000L
        assertNull(
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.TRACKING,
                quitDateMillis = now - 10 * dayMs,
                lastSmokedTimestamp = null,
                firstAppLaunchMillis = now - 5 * dayMs,
                nowMillis = now
            )
        )
        assertNull(
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.TRACKING,
                quitDateMillis = 0L,
                lastSmokedTimestamp = now + 10_000L,
                nowMillis = now
            )
        )
        val lastSmoke = now - 3 * dayMs
        assertEquals(
            lastSmoke,
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.TRACKING,
                quitDateMillis = now - 10 * dayMs,
                lastSmokedTimestamp = lastSmoke,
                nowMillis = now
            )
        )
    }

    @Test
    fun anchorResolver_smokeFreeUsesQuitDateAndResetsOnPostQuitRelapse() {
        val now = 1_765_000_000_000L
        val quitDate = now - 30 * dayMs
        val preQuitSmoke = now - 45 * dayMs
        val postQuitRelapse = now - 2 * dayMs

        assertEquals(
            quitDate,
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = quitDate,
                lastSmokedTimestamp = preQuitSmoke,
                nowMillis = now
            )
        )
        assertEquals(
            postQuitRelapse,
            SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = quitDate,
                lastSmokedTimestamp = postQuitRelapse,
                nowMillis = now
            )
        )
    }

    @Test
    fun streakCalculator_smokeFreeDoesNotInflateWithUnloggedPreQuitGap() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 3)
        val now = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        val smoke50dAgo = today.minusDays(50).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val smoke45dAgo = today.minusDays(45).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val quit10dAgo = today.minusDays(10).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()

        val stats = StreakCalculator.calculateStats(
            entries = listOf(smoke50dAgo, smoke45dAgo),
            zoneId = zone,
            nowMillis = now,
            appMode = AppMode.SMOKE_FREE,
            quitDateMillis = quit10dAgo
        )
        assertEquals(10, stats.longestStreakDays)
        assertEquals(
            10,
            StreakCalculator.currentSmokeFreeStreakDays(
                entries = listOf(smoke50dAgo, smoke45dAgo),
                zoneId = zone,
                nowMillis = now,
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = quit10dAgo
            )
        )

        val relapse3dAgo = today.minusDays(3).atTime(15, 0).atZone(zone).toInstant().toEpochMilli()
        val statsAfterRelapse = StreakCalculator.calculateStats(
            entries = listOf(smoke50dAgo, smoke45dAgo, relapse3dAgo),
            zoneId = zone,
            nowMillis = now,
            appMode = AppMode.SMOKE_FREE,
            quitDateMillis = quit10dAgo
        )
        // Gap between quit10dAgo and relapse3dAgo is 7 days; current streak after relapse is 3 days.
        assertEquals(7, statsAfterRelapse.longestStreakDays)
        assertEquals(
            3,
            StreakCalculator.currentSmokeFreeStreakDays(
                entries = listOf(smoke50dAgo, smoke45dAgo, relapse3dAgo),
                zoneId = zone,
                nowMillis = now,
                appMode = AppMode.SMOKE_FREE,
                quitDateMillis = quit10dAgo
            )
        )
    }

    @Test
    fun savingsCalculator_smokeFreeUsesHistoricalAvgWithoutDoubleCountingResists() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 3)
        val now = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val quit10dAgo = today.minusDays(10).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        val savings = SavingsCalculator.calculateSavings(
            entries = emptyList(),
            resistedCount = 15,
            dailyLimit = 0,
            packPrice = 200f,
            packSize = 20,
            zoneId = zone,
            nowMillis = now,
            appMode = AppMode.SMOKE_FREE,
            historicalDailyAvg = 20,
            quitDateMillis = quit10dAgo
        )

        assertEquals(10, savings.currentStreakDays)
        assertEquals(200, savings.streakCigarettesSaved)
        assertEquals(200, savings.totalAvoidedCigarettes)
        assertEquals(2000f, savings.totalMoneySaved, 0.01f)
        assertEquals(200 * 11, savings.totalLifeMinutes)
        assertEquals(15, savings.resistedCount)
        assertEquals(150f, savings.resistedMoneySaved, 0.01f)
    }

    @Test
    fun achievements_trackingEmptyEntriesDoesNotUnlockFromLaunch_andSmokeFreeHidesSmokingSecrets() {
        val manager = AchievementsManager()
        val zone = ZoneId.of("UTC")
        val baseDate = LocalDate.of(2026, 12, 3)
        val now = baseDate.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val launch10dAgo = now - 10 * dayMs

        // Tracking mode with zero logged cigarettes should NOT unlock nosmoke achievements
        val trackingCtx = AchievementContext(
            timeWithoutSmoking = 0L,
            entries = emptyList(),
            launches = listOf(launch10dAgo, now),
            nowMillis = now,
            zoneId = zone,
            appMode = AppMode.TRACKING,
            useLaunchFallbackWhenEmpty = false
        )
        val trackingUnlocked = manager.calculateUnlockedAchievements(trackingCtx)
        assertTrue(trackingUnlocked.contains("login_1"))
        assertFalse(trackingUnlocked.contains("nosmoke_1d"))

        // Smoke-free mode with quitDate 180d ago + nocturnal relapse must unlock nosmoke_1d..6m
        // and MUST NOT unlock smoking-only secrets like night_owl or double_damage.
        val quit180dAgo = now - 180 * dayMs
        val relapseAt330Am = baseDate.minusDays(2).atTime(3, 30).atZone(zone).toInstant().toEpochMilli()
        val relapse2At335Am = relapseAt330Am + 5 * 60_000L
        val smokeFreeCtx = AchievementContext(
            timeWithoutSmoking = 2 * dayMs,
            entries = listOf(relapseAt330Am, relapse2At335Am),
            launches = listOf(now),
            dailyLimit = 2,
            hasChangedPackPrice = true,
            nowMillis = now,
            zoneId = zone,
            appMode = AppMode.SMOKE_FREE,
            quitDateMillis = quit180dAgo,
            useLaunchFallbackWhenEmpty = false
        )
        val smokeFreeUnlocked = manager.calculateUnlockedAchievements(smokeFreeCtx)
        assertTrue(smokeFreeUnlocked.contains("nosmoke_1m"))
        assertTrue(smokeFreeUnlocked.contains("nosmoke_3m"))
        assertFalse(smokeFreeUnlocked.contains("nosmoke_6m"))
        assertTrue(smokeFreeUnlocked.contains("secret_inflation"))
        assertFalse(smokeFreeUnlocked.contains("secret_night_owl"))
        assertFalse(smokeFreeUnlocked.contains("secret_double_damage"))

        val estimated1m = manager.estimateHistoricalUnlockTimestamp(
            achievementId = "nosmoke_1m",
            entries = emptyList(),
            launches = listOf(now),
            nowMillis = now,
            appMode = AppMode.SMOKE_FREE,
            quitDateMillis = quit180dAgo,
            useLaunchFallbackWhenEmpty = false
        )
        assertEquals(quit180dAgo + 30 * dayMs, estimated1m)
    }

    @Test
    fun backupData_appModeAndQuitDateRoundTripAndDefaultSafely() {
        val gson = Gson()
        val data = BackupManager.BackupData(
            version = BackupManager.CURRENT_BACKUP_VERSION,
            entries = emptyList(),
            appMode = AppMode.SMOKE_FREE.name,
            quitDateMillis = 1_750_000_000_000L,
            quickAddWidgetAction = QuickAddWidgetAction.LOG_RESIST.name
        )
        val parsed = gson.fromJson(gson.toJson(data), BackupManager.BackupData::class.java)
        assertEquals(AppMode.SMOKE_FREE, AppMode.fromName(parsed.appMode))
        assertEquals(1_750_000_000_000L, parsed.quitDateMillis)
        assertEquals(QuickAddWidgetAction.LOG_RESIST, QuickAddWidgetAction.fromName(parsed.quickAddWidgetAction))

        val legacyJson = """{"version": 3, "entries": [{"timestamp": 1700000000000}]}"""
        val parsedLegacy = gson.fromJson(legacyJson, BackupManager.BackupData::class.java)
        assertEquals(AppMode.TRACKING, AppMode.fromName(parsedLegacy.appMode))
        assertEquals(0L, parsedLegacy.quitDateMillis ?: 0L)
        assertEquals(QuickAddWidgetAction.LOG_SMOKE, QuickAddWidgetAction.fromName(parsedLegacy.quickAddWidgetAction))
    }

    @Test
    fun baselineAnalytics_smokeFreeCapsSmokingYearsAtQuitDateAndMatchesSavings() {
        val zone = ZoneId.of("Europe/Moscow")
        val today = LocalDate.of(2026, 12, 7)
        val now = today.atTime(15, 0).atZone(zone).toInstant().toEpochMilli()
        val quit2YearsAgo = startOfDayMillis(today.minusYears(2), zone)
        val started5YearsBeforeQuit = subtractYearsMillis(quit2YearsAgo, 5, zone)

        val analytics = SavingsCalculator.calculateBaselineAnalytics(
            startDate = started5YearsBeforeQuit,
            dailyAvg = 20,
            packPrice = 200f,
            packSize = 20,
            entries = emptyList(),
            trackingStartMillis = now,
            zoneId = zone,
            nowMillis = now,
            appMode = AppMode.SMOKE_FREE,
            quitDateMillis = quit2YearsAgo
        )
        assertNotNull(analytics)
        assertEquals(5, analytics!!.totalYearsInt)
        assertEquals(0, analytics.totalMonthsInt)
        assertEquals(5.0f, analytics.packYears, 0.01f)
        assertEquals(PackYearsRiskLevel.LOW, analytics.riskLevel)

        val expectedSmokingDays = daysBetween(today.minusYears(7), today.minusYears(2))
        assertEquals(expectedSmokingDays * 20L, analytics.pastCigarettes)

        val savings = SavingsCalculator.calculateSavings(
            entries = emptyList(),
            resistedCount = 4,
            dailyLimit = 0,
            packPrice = 200f,
            packSize = 20,
            trackingStartMillis = now,
            zoneId = zone,
            nowMillis = now,
            appMode = AppMode.SMOKE_FREE,
            historicalDailyAvg = 20,
            quitDateMillis = quit2YearsAgo
        )
        assertEquals(savings.totalAvoidedCigarettes, analytics.totalAvoidedCigarettes)
        assertEquals(savings.totalMoneySaved.toDouble(), analytics.totalAvoidedMoney, 0.5)

        // Quit today -> 0 avoided cigarettes on day 0 (no advance daily credit)
        val quitTodayAnalytics = SavingsCalculator.calculateBaselineAnalytics(
            startDate = subtractYearsMillis(now, 3, zone),
            dailyAvg = 20,
            packPrice = 200f,
            packSize = 20,
            entries = emptyList(),
            trackingStartMillis = now,
            zoneId = zone,
            nowMillis = now,
            appMode = AppMode.SMOKE_FREE,
            quitDateMillis = now
        )
        assertEquals(0, quitTodayAnalytics!!.totalAvoidedCigarettes)
    }

    @Test
    fun baselineAnalytics_trackingFirstWeekDoesNotInflateReductionOrTodayAvoided() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 7)
        val nowMorning = today.atTime(9, 30).atZone(zone).toInstant().toEpochMilli()
        val startDate10Years = subtractYearsMillis(nowMorning, 10, zone)

        // Day 0 right after onboarding (0 smoked): 10.0 pack-years MODERATE, 0% reduction, 0 avoided
        val day0Empty = SavingsCalculator.calculateBaselineAnalytics(
            startDate = startDate10Years,
            dailyAvg = 20,
            packPrice = 200f,
            packSize = 20,
            entries = emptyList(),
            trackingStartMillis = nowMorning,
            zoneId = zone,
            nowMillis = nowMorning,
            appMode = AppMode.TRACKING
        )
        assertNotNull(day0Empty)
        assertEquals(10, day0Empty!!.totalYearsInt)
        assertEquals(10.0f, day0Empty.packYears, 0.001f)
        assertEquals(PackYearsRiskLevel.MODERATE, day0Empty.riskLevel)
        assertEquals(0, day0Empty.reductionPercentage)
        assertEquals(0, day0Empty.totalAvoidedCigarettes)

        // Day 0 after 1 morning cigarette: must not claim -95% reduction
        val day0OneSmoke = SavingsCalculator.calculateBaselineAnalytics(
            startDate = startDate10Years,
            dailyAvg = 20,
            packPrice = 200f,
            packSize = 20,
            entries = listOf(nowMorning - 60_000L),
            trackingStartMillis = nowMorning - 120_000L,
            zoneId = zone,
            nowMillis = nowMorning,
            appMode = AppMode.TRACKING
        )
        assertEquals(1.0f, day0OneSmoke!!.currentAvg7Days, 0.001f)
        assertEquals(0, day0OneSmoke.reductionPercentage)
        assertEquals(0, day0OneSmoke.totalAvoidedCigarettes)

        // 2 completed days with 15 cigs/day + 3 partial cigs today -> avg over 2 completed days = 15.0 (-25%), avoided = 10
        val twoDaysAgoStart = startOfDayMillis(today.minusDays(2), zone)
        val dayMinus2Entries = (1..15).map { twoDaysAgoStart + it * 60_000L }
        val dayMinus1Start = startOfDayMillis(today.minusDays(1), zone)
        val dayMinus1Entries = (1..15).map { dayMinus1Start + it * 60_000L }
        val todayPartial = (1..3).map { nowMorning - it * 60_000L }

        val day2Analytics = SavingsCalculator.calculateBaselineAnalytics(
            startDate = startDate10Years,
            dailyAvg = 20,
            packPrice = 200f,
            packSize = 20,
            entries = dayMinus2Entries + dayMinus1Entries + todayPartial,
            trackingStartMillis = twoDaysAgoStart,
            zoneId = zone,
            nowMillis = nowMorning,
            appMode = AppMode.TRACKING
        )
        assertEquals(15.0f, day2Analytics!!.currentAvg7Days, 0.001f)
        assertEquals(25, day2Analytics.reductionPercentage)
        assertEquals(10, day2Analytics.totalAvoidedCigarettes)
    }

    @Test
    fun datePickerHelpers_handlePositiveAndNegativeUtcOffsetsWithoutDrift() {
        // Moscow UTC+3 at 01:30 AM on Dec 8 -> UTC is still Dec 7 22:30Z
        val moscow = ZoneId.of("Europe/Moscow")
        val dec8Local = LocalDate.of(2026, 12, 8)
        val nowMoscowEarlyMorning = dec8Local.atTime(1, 30).atZone(moscow).toInstant().toEpochMilli()
        val dec8UtcMidnight = dec8Local.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val dec9UtcMidnight = dec8Local.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        assertTrue(isUtcPickerDatePastOrToday(dec8UtcMidnight, nowMoscowEarlyMorning, moscow))
        assertFalse(isUtcPickerDatePastOrToday(dec9UtcMidnight, nowMoscowEarlyMorning, moscow))

        // Round-trip Dec 5 local start-of-day (Dec 4 21:00Z) -> must stay Dec 5 in UTC picker
        val dec5LocalStart = startOfDayMillis(LocalDate.of(2026, 12, 5), moscow)
        val pickerInitial = localMillisToUtcDatePickerMillis(dec5LocalStart, nowMoscowEarlyMorning, moscow)
        val dec5UtcMidnight = LocalDate.of(2026, 12, 5).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        assertEquals(dec5UtcMidnight, pickerInitial)
        assertEquals(dec5LocalStart, resolveQuitTimestampFromPickerMillis(pickerInitial, nowMoscowEarlyMorning, moscow))

        // New York UTC-5 at 20:00 on Dec 7 -> UTC is already Dec 8 01:00Z; Dec 8 must be blocked
        val newYork = ZoneId.of("America/New_York")
        val dec7Local = LocalDate.of(2026, 12, 7)
        val nowNyEvening = dec7Local.atTime(20, 0).atZone(newYork).toInstant().toEpochMilli()
        val dec7UtcMidnight = dec7Local.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        assertTrue(isUtcPickerDatePastOrToday(dec7UtcMidnight, nowNyEvening, newYork))
        assertFalse(isUtcPickerDatePastOrToday(dec8UtcMidnight, nowNyEvening, newYork))
        assertEquals(dec7UtcMidnight, localMillisToUtcDatePickerMillis(nowNyEvening, nowNyEvening, newYork))
    }

    @Test
    fun onboardingPriceSanitizerAndCurrencyDetection_behavePredictably() {
        assertEquals("250.50", sanitizePriceInput("250,509"))
        assertEquals("0.5", sanitizePriceInput(",5"))
        assertEquals("1234567", sanitizePriceInput("123456789"))
        assertEquals("RUB", detectDefaultCurrency(Locale.forLanguageTag("ru-RU")))
        assertEquals("BYN", detectDefaultCurrency(Locale.forLanguageTag("ru-BY")))
        assertEquals("EUR", detectDefaultCurrency(Locale.forLanguageTag("de-DE")))
        assertEquals("USD", detectDefaultCurrency(Locale.US))
    }
}
