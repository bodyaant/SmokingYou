package com.smokingtracker

import com.google.gson.Gson
import com.smokingtracker.data.backup.BackupData
import com.smokingtracker.data.backup.BackupEntry
import com.smokingtracker.data.backup.BackupSanitizer
import com.smokingtracker.data.backup.BackupSnapshot
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.AppIconPreset
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.ColorPreset
import com.smokingtracker.data.preferences.FontPreset
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.data.preferences.ThemePreference
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.data.preferences.WidgetColorSource
import com.smokingtracker.data.preferences.WidgetShapeStyle
import com.smokingtracker.data.preferences.WidgetThemeMode
import com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric
import com.smokingtracker.notification.NotificationAccessState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class BackupManagerTest {

    @Test
    fun `parseBackupData parses current json with language and pre-1970 historicalStartDate`() {
        val pre1970 = -143_769_600_000L // 1965-06-12 UTC
        val json = """
            {
              "version": 4,
              "isRegistered": true,
              "entries": [
                {"timestamp": 1700000000000, "trigger": "stress", "isResisted": false},
                {"timestamp": 1700003600000, "trigger": "Custom Pause", "isResisted": true}
              ],
              "appTheme": "DARK",
              "dailyLimit": 8,
              "appLanguageTag": "ru",
              "hasHistoricalBaseline": true,
              "historicalStartDate": $pre1970,
              "historicalDailyAvg": 15
            }
        """.trimIndent()

        val data = BackupSanitizer.parseBackupData(json)
        assertEquals(4, data.version)
        assertEquals("ru", data.appLanguageTag)
        assertEquals(pre1970, data.historicalStartDate)
        assertEquals(2, data.entries?.size)
    }

    @Test
    fun `parseBackupData supports legacy smokingEntries, entryTriggers, and removed historicalPack fields`() {
        val json = """
            {
              "version": 2,
              "isRegistered": true,
              "smokingEntries": [1700005000000, 1700001000000],
              "entryTriggers": {
                "1700005000000": "coffee",
                "1700001000000": "stress"
              },
              "dailyLimit": 10,
              "historicalPackPrice": 250.0,
              "historicalPackSize": 20,
              "historicalTriggerPriorities": ["Stress", "Routine"]
            }
        """.trimIndent()

        val data = BackupSanitizer.parseBackupData(json)
        val entries = BackupSanitizer.sanitizeBackupEntries(data, nowMillis = 1_700_010_000_000L)

        assertEquals(2, entries.size)
        // Sorted ascending
        assertEquals(1_700_001_000_000L, entries[0].timestamp)
        assertEquals("Stress", entries[0].trigger)
        assertFalse(entries[0].isResisted)

        assertEquals(1_700_005_000_000L, entries[1].timestamp)
        assertEquals("coffee", entries[1].trigger)
    }

    @Test
    fun `parseBackupData rejects malformed json`() {
        assertThrows<IllegalArgumentException> {
            BackupSanitizer.parseBackupData("{not valid json")
        }
    }

    @Test
    fun `parseBackupData rejects json array root`() {
        assertThrows<IllegalArgumentException> {
            BackupSanitizer.parseBackupData("[1, 2, 3]")
        }
    }

    @Test
    fun `parseBackupData rejects json missing entries and smokingEntries`() {
        assertThrows<IllegalArgumentException> {
            BackupSanitizer.parseBackupData("""{"version": 4, "isRegistered": true}""")
        }
    }

    @Test
    fun `parseBackupData rejects json missing core metadata`() {
        assertThrows<IllegalArgumentException> {
            BackupSanitizer.parseBackupData("""{"entries": []}""")
        }
    }

    @Test
    fun `parseBackupData rejects unsupported future version`() {
        assertThrows<IllegalArgumentException> {
            BackupSanitizer.parseBackupData("""{"version": 999, "isRegistered": true, "entries": []}""")
        }
    }

    @Test
    fun `sanitizeBackupEntries filters invalid timestamps, normalizes built-in triggers, deduplicates, and sorts`() {
        val now = 1_700_000_000_000L
        val tooFarFuture = now + 48L * 60L * 60L * 1000L
        val data = BackupData(
            version = 4,
            isRegistered = true,
            entries = listOf(
                BackupEntry(timestamp = -50L, trigger = "Stress", isResisted = false),
                BackupEntry(timestamp = 0L, trigger = "Stress", isResisted = false),
                BackupEntry(timestamp = tooFarFuture, trigger = "Stress", isResisted = false),
                BackupEntry(timestamp = 1_699_000_005_000L, trigger = "  stress ", isResisted = false),
                BackupEntry(timestamp = 1_699_000_005_000L, trigger = "STRESS", isResisted = false),
                BackupEntry(timestamp = 1_699_000_005_000L, trigger = "stress", isResisted = true),
                BackupEntry(timestamp = 1_699_000_001_000L, trigger = "   ", isResisted = false),
            ),
        )

        val result = BackupSanitizer.sanitizeBackupEntries(data, nowMillis = now)

        assertEquals(3, result.size)
        assertEquals(1_699_000_001_000L, result[0].timestamp)
        assertNull(result[0].trigger)

        assertEquals(1_699_000_005_000L, result[1].timestamp)
        assertEquals("Stress", result[1].trigger)
        assertFalse(result[1].isResisted)

        assertEquals(1_699_000_005_000L, result[2].timestamp)
        assertEquals("Stress", result[2].trigger)
        assertTrue(result[2].isResisted)
    }

    @Test
    fun `sanitizeHistoricalStartDateOrZero preserves valid pre-1970 dates and clamps invalid or future dates`() {
        val now = 1_700_000_000_000L
        val validPre1970 = -143_769_600_000L // 1965
        val tooOld = MIN_VALID_HISTORICAL_MILLIS - 86_400_000L

        assertEquals(validPre1970, BackupSanitizer.sanitizeHistoricalStartDateOrZero(validPre1970, now))
        assertEquals(0L, BackupSanitizer.sanitizeHistoricalStartDateOrZero(0L, now))
        assertEquals(0L, BackupSanitizer.sanitizeHistoricalStartDateOrZero(tooOld, now))
        assertEquals(0L, BackupSanitizer.sanitizeHistoricalStartDateOrZero(null, now))
        assertEquals(now - 1L, BackupSanitizer.sanitizeHistoricalStartDateOrZero(now + 100_000_000_000L, now))
        val clampedDrift = BackupSanitizer.sanitizeHistoricalStartDateOrZero(now + 60_000L, now)
        assertEquals(now - 1L, clampedDrift)
        assertTrue(isValidHistoricalStartDate(clampedDrift, now))
        assertEquals(now, BackupSanitizer.sanitizeTimestampOrZero(now + 60_000L, now))
    }

    @Test
    fun `parseBackupData handles new widget fields and legacy backups omitting them`() {
        val newJson = """
            {
              "version": 4,
              "isRegistered": true,
              "entries": [],
              "widgetColorSource": "APP_THEME",
              "widgetThemeMode": "DARK",
              "widgetBackgroundOpacity": 75,
              "widgetShapeStyle": "COOKIE_12",
              "widgetTimerShowSeconds": true,
              "widgetTimerSecondaryMetric": "SAVINGS",
              "widgetQuickAddShowCounter": false,
              "widgetQuickAddShowLabel": true,
              "widgetQuickAddFullShape": false,
              "widgetDailySummaryShowActions": false,
              "widgetSavingsShowGoal": false
            }
        """.trimIndent()
        val parsed = BackupSanitizer.parseBackupData(newJson)
        assertEquals("APP_THEME", parsed.widgetColorSource)
        assertEquals("DARK", parsed.widgetThemeMode)
        assertEquals(75, parsed.widgetBackgroundOpacity)
        assertEquals("COOKIE_12", parsed.widgetShapeStyle)
        assertEquals(true, parsed.widgetTimerShowSeconds)
        assertEquals("SAVINGS", parsed.widgetTimerSecondaryMetric)
        assertEquals(false, parsed.widgetQuickAddShowCounter)
        assertEquals(true, parsed.widgetQuickAddShowLabel)
        assertEquals(false, parsed.widgetQuickAddFullShape)
        assertEquals(false, parsed.widgetDailySummaryShowActions)
        assertEquals(false, parsed.widgetSavingsShowGoal)

        val legacyJson = """{"version": 4, "isRegistered": true, "entries": []}"""
        val legacy = BackupSanitizer.parseBackupData(legacyJson)
        assertNull(legacy.widgetColorSource)
        assertNull(legacy.widgetBackgroundOpacity)
        assertNull(legacy.widgetShapeStyle)
    }

    @Test
    fun `sanitizeNonNegativeFloat rejects NaN, Infinity, and negatives`() {
        assertEquals(12.5f, BackupSanitizer.sanitizeNonNegativeFloat(12.5f, 0f), 0.001f)
        assertEquals(0f, BackupSanitizer.sanitizeNonNegativeFloat(0f, 5f), 0.001f)
        assertEquals(7f, BackupSanitizer.sanitizeNonNegativeFloat(-1f, 7f), 0.001f)
        assertEquals(7f, BackupSanitizer.sanitizeNonNegativeFloat(Float.NaN, 7f), 0.001f)
        assertEquals(7f, BackupSanitizer.sanitizeNonNegativeFloat(Float.POSITIVE_INFINITY, 7f), 0.001f)
        assertEquals(7f, BackupSanitizer.sanitizeNonNegativeFloat(Float.NEGATIVE_INFINITY, 7f), 0.001f)
        assertEquals(7f, BackupSanitizer.sanitizeNonNegativeFloat(null, 7f), 0.001f)
    }

    @Test
    fun `parseBackupData parses seasonalDecorEnabled and defaults to true when omitted`() {
        val disabledJson = """{"version": 4, "isRegistered": true, "entries": [], "seasonalDecorEnabled": false}"""
        val parsedDisabled = BackupSanitizer.parseBackupData(disabledJson)
        assertEquals(false, parsedDisabled.seasonalDecorEnabled)

        val omittedJson = """{"version": 4, "isRegistered": true, "entries": []}"""
        val parsedOmitted = BackupSanitizer.parseBackupData(omittedJson)
        assertEquals(true, parsedOmitted.seasonalDecorEnabled ?: true)
    }

    @Test
    fun `resolveRestoredNotificationState keeps disabled and suppresses prompt when backup has notification off`() {
        for (state in NotificationAccessState.entries) {
            val decision = BackupSanitizer.resolveRestoredNotificationState(
                backupNotificationEnabled = false,
                accessState = state,
            )
            assertFalse(decision.effectiveEnabled, "Expected disabled for $state")
            assertFalse(decision.needsPermissionPrompt, "Expected no prompt for $state")
        }
    }

    @Test
    fun `resolveRestoredNotificationState enables immediately when access is granted`() {
        val decision = BackupSanitizer.resolveRestoredNotificationState(
            backupNotificationEnabled = true,
            accessState = NotificationAccessState.GRANTED,
        )
        assertTrue(decision.effectiveEnabled)
        assertFalse(decision.needsPermissionPrompt)
    }

    @Test
    fun `resolveRestoredNotificationState disables and requests prompt when access is missing`() {
        val missingStates = listOf(
            NotificationAccessState.RUNTIME_PERMISSION_REQUIRED,
            NotificationAccessState.APP_NOTIFICATIONS_DISABLED,
            NotificationAccessState.CHANNEL_DISABLED,
        )
        for (state in missingStates) {
            val decision = BackupSanitizer.resolveRestoredNotificationState(
                backupNotificationEnabled = true,
                accessState = state,
            )
            assertFalse(decision.effectiveEnabled, "Expected disabled until granted for $state")
            assertTrue(decision.needsPermissionPrompt, "Expected permission prompt for $state")
        }
    }

    @Test
    fun `parseBackupData handles pacing fields and legacy backups omitting them`() {
        val pacingJson = """
            {
              "version": 4,
              "isRegistered": true,
              "entries": [],
              "pacingTimerEnabled": true,
              "wakingSchedule": "{\"defaultWindow\":{\"wakeMinutes\":480,\"sleepMinutes\":1320},\"perDayEnabled\":true,\"dayOverrides\":{}}",
              "notificationShowPacing": false
            }
        """.trimIndent()

        val parsed = BackupSanitizer.parseBackupData(pacingJson)
        assertEquals(true, parsed.pacingTimerEnabled)
        assertEquals(false, parsed.notificationShowPacing)
        assertTrue(parsed.wakingSchedule!!.contains("480"))

        val legacyJson = """{"version": 4, "isRegistered": true, "entries": []}"""
        val legacy = BackupSanitizer.parseBackupData(legacyJson)
        assertNull(legacy.pacingTimerEnabled)
        assertNull(legacy.wakingSchedule)
        assertNull(legacy.notificationShowPacing)
        assertEquals(
            WidgetTimerSecondaryMetric.NEXT_PACING,
            WidgetTimerSecondaryMetric.fromName("NEXT_PACING"),
        )
    }

    @Test
    fun `sanitizeToSnapshot clamps bounds, falls back on unknown enums, forces isRegistered, and normalizes wakingSchedule`() {
        val gson = Gson()
        val now = 1_700_000_000_000L
        val raw = BackupData(
            isRegistered = false,
            appTheme = "UNKNOWN_THEME",
            colorPreset = "NOPE",
            fontPreset = "NOPE",
            appIcon = "NOPE",
            appMode = "NOPE",
            quickAddWidgetAction = "NOPE",
            customFontWeight = 5000,
            customFontWidth = Float.NaN,
            customFontRoundness = -10f,
            dailyLimit = 9999,
            packPrice = -5f,
            packSize = 5000,
            currency = "   ",
            taperingIntervalDays = 999,
            historicalDailyAvg = 999,
            savingsGoalTitle = "  Trip  ",
            savingsGoalAmount = Float.POSITIVE_INFINITY,
            wakingSchedule = "{bad json",
            appLanguageTag = "   ",
            themeLangChangeCount = -3,
            analyticsVisitCount = -2,
            widgetColorSource = "NOPE",
            widgetThemeMode = "NOPE",
            widgetBackgroundOpacity = 150,
            widgetShapeStyle = "NOPE",
            widgetTimerSecondaryMetric = "NOPE",
            customTriggers = listOf("Morning", null, "Evening"),
            disabledDefaultTriggers = setOf("Stress", null),
        )

        val snapshot = BackupSanitizer.sanitizeToSnapshot(
            data = raw,
            entries = emptyList(),
            notificationEffectiveEnabled = true,
            nowMillis = now,
            gson = gson,
            validAchievementIds = emptySet(),
        )

        assertTrue(snapshot.isRegistered)
        assertTrue(snapshot.notificationEnabled)
        assertEquals(ThemePreference.fromName("UNKNOWN_THEME").name, snapshot.appTheme)
        assertEquals(ColorPreset.fromName("NOPE").name, snapshot.colorPreset)
        assertEquals(FontPreset.fromName("NOPE").name, snapshot.fontPreset)
        assertEquals(AppIconPreset.fromName("NOPE").name, snapshot.appIcon)
        assertEquals(AppMode.fromName("NOPE").name, snapshot.appMode)
        assertEquals(QuickAddWidgetAction.fromName("NOPE").name, snapshot.quickAddWidgetAction)
        assertEquals(1000, snapshot.customFontWeight)
        assertEquals(100f, snapshot.customFontWidth, 0.001f)
        assertEquals(0f, snapshot.customFontRoundness, 0.001f)
        assertEquals(BackupSanitizer.MAX_DAILY_LIMIT, snapshot.dailyLimit)
        assertEquals(0f, snapshot.packPrice, 0.001f)
        assertEquals(UserPreferences.DEFAULT_PACK_SIZE, snapshot.packSize)
        assertEquals(UserPreferences.DEFAULT_CURRENCY, snapshot.currency)
        assertEquals(UserPreferences.DEFAULT_TAPERING_INTERVAL_DAYS, snapshot.taperingIntervalDays)
        assertEquals(BackupSanitizer.MAX_DAILY_LIMIT, snapshot.historicalDailyAvg)
        assertEquals("Trip", snapshot.savingsGoalTitle)
        assertEquals(0f, snapshot.savingsGoalAmount, 0.001f)
        assertNull(snapshot.appLanguageTag)
        assertEquals(0, snapshot.themeLangChangeCount)
        assertEquals(0, snapshot.analyticsVisitCount)
        assertEquals(WakingSchedule.DEFAULT.toJson(gson), snapshot.wakingScheduleJson)
        assertEquals(WidgetColorSource.fromName("NOPE").name, snapshot.widgetColorSource)
        assertEquals(WidgetThemeMode.fromName("NOPE").name, snapshot.widgetThemeMode)
        assertEquals(100, snapshot.widgetBackgroundOpacity)
        assertEquals(WidgetShapeStyle.fromName("NOPE").name, snapshot.widgetShapeStyle)
        assertEquals(WidgetTimerSecondaryMetric.fromName("NOPE").name, snapshot.widgetTimerSecondaryMetric)
        assertEquals(listOf("Morning", "Evening"), snapshot.customTriggers)
        assertEquals(setOf("Stress"), snapshot.disabledDefaultTriggers)

        val snapshotWithNullSchedule = BackupSanitizer.sanitizeToSnapshot(
            data = BackupData(wakingSchedule = null),
            entries = emptyList(),
            notificationEffectiveEnabled = false,
            nowMillis = now,
            gson = gson,
            validAchievementIds = emptySet(),
        )
        assertNull(snapshotWithNullSchedule.wakingScheduleJson)
    }

    @Test
    fun `sanitizeToSnapshot filters unknown achievements and invalid unlock or launch dates`() {
        val now = 1_700_000_000_000L
        val validFutureWithinDrift = now + 60_000L
        val tooFarFuture = now + BackupSanitizer.MAX_FUTURE_DRIFT_MS + 60_000L
        val raw = BackupData(
            unlockedAchievements = setOf("  ach_1 ", "unknown", null, ""),
            achievementUnlockDates = mapOf(
                " ach_1 " to 1_699_000_000_000L,
                "ach_2" to 0L,
                "ach_3" to tooFarFuture,
                "unknown" to 1_699_000_000_000L,
                null to 1_699_000_000_000L,
                "ach_4" to null,
                "ach_5" to validFutureWithinDrift,
            ),
            appLaunchDates = listOf(0L, -10L, 1_699_000_000_000L, null, validFutureWithinDrift, tooFarFuture),
        )

        val snapshot = BackupSanitizer.sanitizeToSnapshot(
            data = raw,
            entries = emptyList(),
            notificationEffectiveEnabled = false,
            nowMillis = now,
            validAchievementIds = setOf("ach_1", "ach_2", "ach_3", "ach_4", "ach_5"),
        )

        assertEquals(setOf("ach_1"), snapshot.unlockedAchievements)
        assertEquals(
            mapOf("ach_1" to 1_699_000_000_000L, "ach_5" to validFutureWithinDrift),
            snapshot.achievementUnlockDates,
        )
        assertEquals(listOf(1_699_000_000_000L, validFutureWithinDrift), snapshot.appLaunchDates)
    }

    @Test
    fun `BackupSnapshot toBackupData round-trips through Gson and parseBackupData`() {
        val gson = Gson()
        val wakingJson = WakingSchedule.DEFAULT.toJson(gson)
        val snapshot = BackupSnapshot(
            entries = listOf(
                SmokingEntryEntity(timestamp = 1_700_000_000_000L, trigger = "Stress", isResisted = false),
                SmokingEntryEntity(timestamp = 1_700_000_060_000L, trigger = "Custom", isResisted = true),
            ),
            isRegistered = true,
            unlockedAchievements = setOf("first_step"),
            achievementUnlockDates = mapOf("first_step" to 1_700_000_000_000L),
            hasMadeBackup = true,
            hasChangedPackPrice = false,
            hasCancelledWithin10s = true,
            hasCompletedMindfulPause = true,
            appLaunchDates = listOf(1_700_000_000_000L),
            checkUpdatesOnStart = false,
            themeLangChangeCount = 2,
            themeLangChangeDate = 1_700_000_000_000L,
            analyticsVisitCount = 3,
            analyticsVisitDate = 1_700_000_000_000L,
            appTheme = ThemePreference.DARK.name,
            colorPreset = ColorPreset.OCEAN_DEEP.name,
            fontPreset = FontPreset.SYSTEM.name,
            amoledTheme = true,
            expressiveNavBar = true,
            seasonalDecorEnabled = false,
            vibrationEnabled = true,
            useCustomVariableFont = false,
            customFontWeight = 500,
            customFontWidth = 100f,
            customFontRoundness = 0f,
            appIcon = AppIconPreset.DEFAULT.name,
            appLanguageTag = "ru",
            dailyLimit = 10,
            packPrice = 200f,
            packSize = 20,
            currency = "RUB",
            taperingPlanEnabled = true,
            taperingIntervalDays = 7,
            lastTaperingCheckinDate = 1_700_000_000_000L,
            hasHistoricalBaseline = true,
            historicalStartDate = -143_769_600_000L,
            historicalDailyAvg = 15,
            savingsGoalTitle = "Laptop",
            savingsGoalAmount = 50_000f,
            widgetShowResistButton = true,
            showLimitOnGraph = true,
            showTimerMilestone = true,
            pacingTimerEnabled = true,
            wakingScheduleJson = wakingJson,
            appMode = AppMode.TRACKING.name,
            quitDateMillis = 0L,
            quickAddWidgetAction = QuickAddWidgetAction.LOG_SMOKE.name,
            customTriggers = listOf("Commute"),
            disabledDefaultTriggers = setOf("Alcohol"),
            notificationEnabled = true,
            notificationLowPriority = false,
            notificationShowTimer = true,
            notificationShowProgress = true,
            notificationShowAddButton = true,
            notificationShowResistButton = true,
            notificationShowPacing = false,
            widgetColorSource = WidgetColorSource.APP_THEME.name,
            widgetThemeMode = WidgetThemeMode.DARK.name,
            widgetBackgroundOpacity = 80,
            widgetShapeStyle = WidgetShapeStyle.COOKIE_12.name,
            widgetTimerShowSeconds = true,
            widgetTimerSecondaryMetric = WidgetTimerSecondaryMetric.NEXT_PACING.name,
            widgetQuickAddShowCounter = false,
            widgetQuickAddShowLabel = true,
            widgetQuickAddFullShape = false,
            widgetDailySummaryShowActions = false,
            widgetSavingsShowGoal = false,
        )

        val json = gson.toJson(snapshot.toBackupData())
        val parsed = BackupSanitizer.parseBackupData(json, gson)

        assertEquals(BackupManager.CURRENT_BACKUP_VERSION, parsed.version)
        assertEquals(2, parsed.entries?.size)
        assertEquals("ru", parsed.appLanguageTag)
        assertEquals(false, parsed.seasonalDecorEnabled)
        assertEquals(true, parsed.pacingTimerEnabled)
        assertEquals(wakingJson, parsed.wakingSchedule)
        assertEquals(false, parsed.notificationShowPacing)
        assertEquals(listOf("Commute"), parsed.customTriggers)
        assertEquals(setOf("Alcohol"), parsed.disabledDefaultTriggers)
        assertEquals("APP_THEME", parsed.widgetColorSource)
        assertEquals(80, parsed.widgetBackgroundOpacity)
        assertEquals("NEXT_PACING", parsed.widgetTimerSecondaryMetric)
    }
}
