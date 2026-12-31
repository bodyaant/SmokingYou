package com.smokingtracker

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

        val data = BackupManager.parseBackupData(json)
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

        val data = BackupManager.parseBackupData(json)
        val entries = BackupManager.sanitizeBackupEntries(data, nowMillis = 1_700_010_000_000L)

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
            BackupManager.parseBackupData("{not valid json")
        }
    }

    @Test
    fun `parseBackupData rejects json array root`() {
        assertThrows<IllegalArgumentException> {
            BackupManager.parseBackupData("[1, 2, 3]")
        }
    }

    @Test
    fun `parseBackupData rejects json missing entries and smokingEntries`() {
        assertThrows<IllegalArgumentException> {
            BackupManager.parseBackupData("""{"version": 4, "isRegistered": true}""")
        }
    }

    @Test
    fun `parseBackupData rejects json missing core metadata`() {
        assertThrows<IllegalArgumentException> {
            BackupManager.parseBackupData("""{"entries": []}""")
        }
    }

    @Test
    fun `parseBackupData rejects unsupported future version`() {
        assertThrows<IllegalArgumentException> {
            BackupManager.parseBackupData("""{"version": 999, "isRegistered": true, "entries": []}""")
        }
    }

    @Test
    fun `sanitizeBackupEntries filters invalid timestamps, normalizes built-in triggers, deduplicates, and sorts`() {
        val now = 1_700_000_000_000L
        val tooFarFuture = now + 48L * 60L * 60L * 1000L
        val data = BackupManager.BackupData(
            version = 4,
            isRegistered = true,
            entries = listOf(
                BackupManager.BackupEntry(timestamp = -50L, trigger = "Stress", isResisted = false),
                BackupManager.BackupEntry(timestamp = 0L, trigger = "Stress", isResisted = false),
                BackupManager.BackupEntry(timestamp = tooFarFuture, trigger = "Stress", isResisted = false),
                BackupManager.BackupEntry(timestamp = 1_699_000_005_000L, trigger = "  stress ", isResisted = false),
                BackupManager.BackupEntry(timestamp = 1_699_000_005_000L, trigger = "STRESS", isResisted = false),
                BackupManager.BackupEntry(timestamp = 1_699_000_005_000L, trigger = "stress", isResisted = true),
                BackupManager.BackupEntry(timestamp = 1_699_000_001_000L, trigger = "   ", isResisted = false),
            ),
        )

        val result = BackupManager.sanitizeBackupEntries(data, nowMillis = now)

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

        assertEquals(validPre1970, BackupManager.sanitizeHistoricalStartDateOrZero(validPre1970, now))
        assertEquals(0L, BackupManager.sanitizeHistoricalStartDateOrZero(0L, now))
        assertEquals(0L, BackupManager.sanitizeHistoricalStartDateOrZero(tooOld, now))
        assertEquals(0L, BackupManager.sanitizeHistoricalStartDateOrZero(null, now))
        assertEquals(now - 1L, BackupManager.sanitizeHistoricalStartDateOrZero(now + 100_000_000_000L, now))
        val clampedDrift = BackupManager.sanitizeHistoricalStartDateOrZero(now + 60_000L, now)
        assertEquals(now - 1L, clampedDrift)
        assertTrue(isValidHistoricalStartDate(clampedDrift, now))
        assertEquals(now, BackupManager.sanitizeTimestampOrZero(now + 60_000L, now))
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
        val parsed = BackupManager.parseBackupData(newJson)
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
        val legacy = BackupManager.parseBackupData(legacyJson)
        assertNull(legacy.widgetColorSource)
        assertNull(legacy.widgetBackgroundOpacity)
        assertNull(legacy.widgetShapeStyle)
    }

    @Test
    fun `sanitizeNonNegativeFloat rejects NaN, Infinity, and negatives`() {
        assertEquals(12.5f, BackupManager.sanitizeNonNegativeFloat(12.5f, 0f), 0.001f)
        assertEquals(0f, BackupManager.sanitizeNonNegativeFloat(0f, 5f), 0.001f)
        assertEquals(7f, BackupManager.sanitizeNonNegativeFloat(-1f, 7f), 0.001f)
        assertEquals(7f, BackupManager.sanitizeNonNegativeFloat(Float.NaN, 7f), 0.001f)
        assertEquals(7f, BackupManager.sanitizeNonNegativeFloat(Float.POSITIVE_INFINITY, 7f), 0.001f)
        assertEquals(7f, BackupManager.sanitizeNonNegativeFloat(Float.NEGATIVE_INFINITY, 7f), 0.001f)
        assertEquals(7f, BackupManager.sanitizeNonNegativeFloat(null, 7f), 0.001f)
    }

    @Test
    fun `parseBackupData parses seasonalDecorEnabled and defaults to true when omitted`() {
        val disabledJson = """{"version": 4, "isRegistered": true, "entries": [], "seasonalDecorEnabled": false}"""
        val parsedDisabled = BackupManager.parseBackupData(disabledJson)
        assertEquals(false, parsedDisabled.seasonalDecorEnabled)

        val omittedJson = """{"version": 4, "isRegistered": true, "entries": []}"""
        val parsedOmitted = BackupManager.parseBackupData(omittedJson)
        assertEquals(true, parsedOmitted.seasonalDecorEnabled ?: true)
    }

    @Test
    fun `resolveRestoredNotificationState keeps disabled and suppresses prompt when backup has notification off`() {
        for (state in NotificationAccessState.entries) {
            val decision = BackupManager.resolveRestoredNotificationState(
                backupNotificationEnabled = false,
                accessState = state,
            )
            assertFalse(decision.effectiveEnabled, "Expected disabled for $state")
            assertFalse(decision.needsPermissionPrompt, "Expected no prompt for $state")
        }
    }

    @Test
    fun `resolveRestoredNotificationState enables immediately when access is granted`() {
        val decision = BackupManager.resolveRestoredNotificationState(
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
            val decision = BackupManager.resolveRestoredNotificationState(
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

        val parsed = BackupManager.parseBackupData(pacingJson)
        assertEquals(true, parsed.pacingTimerEnabled)
        assertEquals(false, parsed.notificationShowPacing)
        assertTrue(parsed.wakingSchedule!!.contains("480"))

        val legacyJson = """{"version": 4, "isRegistered": true, "entries": []}"""
        val legacy = BackupManager.parseBackupData(legacyJson)
        assertNull(legacy.pacingTimerEnabled)
        assertNull(legacy.wakingSchedule)
        assertNull(legacy.notificationShowPacing)
        assertEquals(
            com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric.NEXT_PACING,
            com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric.fromName("NEXT_PACING"),
        )
    }
}
