package com.smokingtracker.data.backup

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.smokingtracker.AchievementsManager
import com.smokingtracker.MIN_VALID_HISTORICAL_MILLIS
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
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

internal object BackupSanitizer {
    const val MAX_FUTURE_DRIFT_MS = 24L * 60L * 60L * 1000L // Allow up to 24h timezone drift
    const val MAX_DAILY_LIMIT = 500
    const val MAX_PACK_SIZE = 1000
    const val MAX_TAPERING_DAYS = 365

    private val defaultValidAchievementIds: Set<String> by lazy {
        AchievementsManager().achievementsList.map { it.id }.toSet()
    }

    fun resolveRestoredNotificationState(
        backupNotificationEnabled: Boolean,
        accessState: NotificationAccessState,
    ): RestoredNotificationDecision {
        if (!backupNotificationEnabled) {
            return RestoredNotificationDecision(
                effectiveEnabled = false,
                needsPermissionPrompt = false,
            )
        }
        return if (accessState == NotificationAccessState.GRANTED) {
            RestoredNotificationDecision(
                effectiveEnabled = true,
                needsPermissionPrompt = false,
            )
        } else {
            RestoredNotificationDecision(
                effectiveEnabled = false,
                needsPermissionPrompt = true,
            )
        }
    }

    fun parseBackupData(json: String, gson: Gson = Gson()): BackupData {
        val trimmed = json.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("Backup file is empty")
        }

        val jsonElement = try {
            JsonParser.parseString(trimmed)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid JSON format in backup file", e)
        }

        if (!jsonElement.isJsonObject) {
            throw IllegalArgumentException("Backup root must be a JSON object")
        }

        val jsonObj: JsonObject = jsonElement.asJsonObject
        val hasEntriesField = jsonObj.has("entries") && !jsonObj.get("entries").isJsonNull
        val hasLegacyEntriesField = jsonObj.has("smokingEntries") && !jsonObj.get("smokingEntries").isJsonNull
        if (!hasEntriesField && !hasLegacyEntriesField) {
            throw IllegalArgumentException("Backup JSON is missing required 'entries' or 'smokingEntries' field")
        }

        val hasKnownMetadata = jsonObj.has("isRegistered") ||
            jsonObj.has("appTheme") ||
            jsonObj.has("unlockedAchievements") ||
            jsonObj.has("dailyLimit") ||
            jsonObj.has("packPrice") ||
            jsonObj.has("version")
        if (!hasKnownMetadata) {
            throw IllegalArgumentException("Unrecognized backup schema: missing core application metadata")
        }

        val data = try {
            gson.fromJson(jsonObj, BackupData::class.java)
        } catch (e: Exception) {
            throw IllegalArgumentException("Failed to deserialize BackupData", e)
        } ?: throw IllegalArgumentException("Backup data is null")

        val version = data.version ?: CURRENT_BACKUP_VERSION
        if (version !in 1..CURRENT_BACKUP_VERSION) {
            throw IllegalArgumentException("Unsupported backup version: $version (max supported: $CURRENT_BACKUP_VERSION)")
        }

        return data
    }

    fun sanitizeBackupEntries(
        data: BackupData,
        nowMillis: Long = System.currentTimeMillis()
    ): List<SmokingEntryEntity> {
        val maxAllowedTimestamp = nowMillis + MAX_FUTURE_DRIFT_MS

        val parsedLegacyTriggers: Map<Long, String> = data.entryTriggers
            ?.entries
            ?.mapNotNull { (k, v) ->
                val ts = k?.trim()?.toLongOrNull()
                val sanitizedTrigger = sanitizeTriggerValue(v)
                if (ts != null && ts in 1L..maxAllowedTimestamp && sanitizedTrigger != null) {
                    ts to sanitizedTrigger
                } else {
                    null
                }
            }
            ?.toMap()
            ?: emptyMap()

        val rawEntries: List<BackupEntry> = when {
            data.entries != null -> data.entries.filterNotNull()
            data.smokingEntries != null -> data.smokingEntries.filterNotNull().map { ts ->
                BackupEntry(
                    timestamp = ts,
                    trigger = parsedLegacyTriggers[ts],
                    isResisted = false
                )
            }
            else -> throw IllegalArgumentException("Backup contains neither 'entries' nor 'smokingEntries'")
        }

        return rawEntries
            .asSequence()
            .mapNotNull { entry ->
                val ts = entry.timestamp ?: return@mapNotNull null
                if (ts !in 1L..maxAllowedTimestamp) return@mapNotNull null
                val cleanTrigger = sanitizeTriggerValue(entry.trigger)
                val resisted = entry.isResisted ?: false
                SmokingEntryEntity(
                    timestamp = ts,
                    trigger = cleanTrigger,
                    isResisted = resisted
                )
            }
            .distinctBy { Triple(it.timestamp, it.isResisted, it.trigger) }
            .sortedBy { it.timestamp }
            .toList()
    }

    fun sanitizeToSnapshot(
        data: BackupData,
        entries: List<SmokingEntryEntity>,
        notificationEffectiveEnabled: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        gson: Gson = Gson(),
        validAchievementIds: Set<String> = defaultValidAchievementIds,
    ): BackupSnapshot = BackupSnapshot(
        entries = entries,
        isRegistered = true,
        unlockedAchievements = sanitizeUnlockedAchievements(data.unlockedAchievements, validAchievementIds),
        achievementUnlockDates = sanitizeAchievementUnlockDates(data.achievementUnlockDates, validAchievementIds, nowMillis),
        hasMadeBackup = data.hasMadeBackup ?: false,
        hasChangedPackPrice = data.hasChangedPackPrice ?: false,
        hasCancelledWithin10s = data.hasCancelledWithin10s ?: false,
        hasCompletedMindfulPause = data.hasCompletedMindfulPause ?: false,
        appLaunchDates = sanitizeAppLaunchDates(data.appLaunchDates, nowMillis),
        checkUpdatesOnStart = data.checkUpdatesOnStart ?: false,
        themeLangChangeCount = (data.themeLangChangeCount ?: 0).coerceAtLeast(0),
        themeLangChangeDate = sanitizeTimestampOrZero(data.themeLangChangeDate, nowMillis),
        analyticsVisitCount = (data.analyticsVisitCount ?: 0).coerceAtLeast(0),
        analyticsVisitDate = sanitizeTimestampOrZero(data.analyticsVisitDate, nowMillis),
        appTheme = ThemePreference.fromName(data.appTheme).name,
        colorPreset = ColorPreset.fromName(data.colorPreset).name,
        fontPreset = FontPreset.fromName(data.fontPreset).name,
        amoledTheme = data.amoledTheme ?: false,
        expressiveNavBar = data.expressiveNavBar ?: false,
        seasonalDecorEnabled = data.seasonalDecorEnabled ?: true,
        vibrationEnabled = data.vibrationEnabled ?: true,
        useCustomVariableFont = data.useCustomVariableFont ?: false,
        customFontWeight = (data.customFontWeight ?: 500).coerceIn(100, 1000),
        customFontWidth = sanitizeFloat(data.customFontWidth, 100f).coerceIn(50f, 150f),
        customFontRoundness = sanitizeFloat(data.customFontRoundness, 0f).coerceIn(0f, 100f),
        appIcon = AppIconPreset.fromName(data.appIcon).name,
        appLanguageTag = data.appLanguageTag?.trim()?.takeIf { it.isNotEmpty() },
        dailyLimit = (data.dailyLimit ?: 0).coerceIn(0, MAX_DAILY_LIMIT),
        packPrice = sanitizeNonNegativeFloat(data.packPrice, 0.0f),
        packSize = (data.packSize ?: UserPreferences.DEFAULT_PACK_SIZE)
            .takeIf { it in 1..MAX_PACK_SIZE } ?: UserPreferences.DEFAULT_PACK_SIZE,
        currency = data.currency?.trim()?.takeIf { it.isNotEmpty() } ?: UserPreferences.DEFAULT_CURRENCY,
        taperingPlanEnabled = data.taperingPlanEnabled ?: false,
        taperingIntervalDays = (data.taperingIntervalDays ?: UserPreferences.DEFAULT_TAPERING_INTERVAL_DAYS)
            .takeIf { it in 1..MAX_TAPERING_DAYS } ?: UserPreferences.DEFAULT_TAPERING_INTERVAL_DAYS,
        lastTaperingCheckinDate = sanitizeTimestampOrZero(data.lastTaperingCheckinDate, nowMillis),
        hasHistoricalBaseline = data.hasHistoricalBaseline ?: false,
        historicalStartDate = sanitizeHistoricalStartDateOrZero(data.historicalStartDate, nowMillis),
        historicalDailyAvg = (data.historicalDailyAvg ?: 0).coerceIn(0, MAX_DAILY_LIMIT),
        savingsGoalTitle = data.savingsGoalTitle?.trim().orEmpty(),
        savingsGoalAmount = sanitizeNonNegativeFloat(data.savingsGoalAmount, 0f),
        widgetShowResistButton = data.widgetShowResistButton ?: true,
        showLimitOnGraph = data.showLimitOnGraph ?: true,
        showTimerMilestone = data.showTimerMilestone ?: true,
        pacingTimerEnabled = data.pacingTimerEnabled ?: false,
        wakingScheduleJson = data.wakingSchedule?.let {
            WakingSchedule.fromJsonOrDefault(it, gson).toJson(gson)
        },
        appMode = AppMode.fromName(data.appMode).name,
        quitDateMillis = sanitizeTimestampOrZero(data.quitDateMillis, nowMillis),
        quickAddWidgetAction = QuickAddWidgetAction.fromName(data.quickAddWidgetAction).name,
        customTriggers = (data.customTriggers ?: emptyList()).filterNotNull(),
        disabledDefaultTriggers = (data.disabledDefaultTriggers ?: emptySet()).filterNotNull().toSet(),
        notificationEnabled = notificationEffectiveEnabled,
        notificationLowPriority = data.notificationLowPriority ?: true,
        notificationShowTimer = data.notificationShowTimer ?: true,
        notificationShowProgress = data.notificationShowProgress ?: true,
        notificationShowAddButton = data.notificationShowAddButton ?: true,
        notificationShowResistButton = data.notificationShowResistButton ?: false,
        notificationShowPacing = data.notificationShowPacing ?: true,
        widgetColorSource = WidgetColorSource.fromName(data.widgetColorSource).name,
        widgetThemeMode = WidgetThemeMode.fromName(data.widgetThemeMode).name,
        widgetBackgroundOpacity = (data.widgetBackgroundOpacity ?: 100).coerceIn(0, 100),
        widgetShapeStyle = WidgetShapeStyle.fromName(data.widgetShapeStyle).name,
        widgetTimerShowSeconds = data.widgetTimerShowSeconds ?: false,
        widgetTimerSecondaryMetric = WidgetTimerSecondaryMetric.fromName(data.widgetTimerSecondaryMetric).name,
        widgetQuickAddShowCounter = data.widgetQuickAddShowCounter ?: true,
        widgetQuickAddShowLabel = data.widgetQuickAddShowLabel ?: true,
        widgetQuickAddFullShape = data.widgetQuickAddFullShape ?: true,
        widgetDailySummaryShowActions = data.widgetDailySummaryShowActions ?: true,
        widgetSavingsShowGoal = data.widgetSavingsShowGoal ?: true,
    )

    private fun sanitizeUnlockedAchievements(
        rawAchievements: Set<String?>?,
        validAchievementIds: Set<String>,
    ): Set<String> = (rawAchievements ?: emptySet())
        .mapNotNull { it?.trim()?.takeIf { id -> id in validAchievementIds } }
        .toSet()

    private fun sanitizeAchievementUnlockDates(
        rawDates: Map<out String?, Long?>?,
        validAchievementIds: Set<String>,
        nowMillis: Long,
    ): Map<String, Long> = (rawDates ?: emptyMap())
        .entries
        .mapNotNull { (k, v) ->
            val key = k?.trim()
            if (key != null && key in validAchievementIds && v != null && v in 1L..nowMillis + MAX_FUTURE_DRIFT_MS) {
                key to v
            } else {
                null
            }
        }
        .toMap()

    private fun sanitizeAppLaunchDates(
        rawDates: List<Long?>?,
        nowMillis: Long,
    ): List<Long> = (rawDates ?: emptyList())
        .mapNotNull { ts -> ts?.takeIf { it in 1L..nowMillis + MAX_FUTURE_DRIFT_MS } }

    fun sanitizeTriggerValue(raw: String?): String? {
        val normalized = raw?.let(TriggerItem::normalizeCustomName)?.takeIf { it.isNotEmpty() }
            ?: return null
        return TriggerType.fromKey(normalized)?.key ?: normalized
    }

    fun sanitizeFloat(value: Float?, defaultVal: Float): Float {
        return if (value != null && value.isFinite()) value else defaultVal
    }

    fun sanitizeNonNegativeFloat(value: Float?, defaultVal: Float): Float {
        return if (value != null && value.isFinite() && value >= 0f) value else defaultVal
    }

    fun sanitizeTimestampOrZero(value: Long?, nowMillis: Long): Long {
        if (value == null || value <= 0L) return 0L
        return value.coerceAtMost(nowMillis)
    }

    fun sanitizeHistoricalStartDateOrZero(value: Long?, nowMillis: Long): Long {
        if (value == null || value == 0L || value < MIN_VALID_HISTORICAL_MILLIS) return 0L
        val maxValid = (nowMillis - 1L).coerceAtLeast(MIN_VALID_HISTORICAL_MILLIS)
        return value.coerceAtMost(maxValid)
    }
}
