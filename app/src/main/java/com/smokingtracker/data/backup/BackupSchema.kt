package com.smokingtracker.data.backup

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.data.preferences.UserPreferences

const val CURRENT_BACKUP_VERSION = 4

data class RestoreResult(
    val requiresActivityRecreate: Boolean = false,
    val needsNotificationPermission: Boolean = false,
)

@Keep
data class BackupEntry(
    @SerializedName("timestamp") val timestamp: Long? = null,
    @SerializedName("trigger") val trigger: String? = null,
    @SerializedName("isResisted") val isResisted: Boolean? = false
)

@Keep
data class BackupData(
    @SerializedName("version") val version: Int? = CURRENT_BACKUP_VERSION,
    @SerializedName("isRegistered") val isRegistered: Boolean? = true,
    @SerializedName("entries") val entries: List<BackupEntry?>? = null,
    @SerializedName("smokingEntries") val smokingEntries: List<Long?>? = null,
    @SerializedName("appTheme") val appTheme: String? = "SYSTEM",
    @SerializedName("unlockedAchievements") val unlockedAchievements: Set<String?>? = emptySet(),
    @SerializedName("achievementUnlockDates") val achievementUnlockDates: Map<out String?, Long?>? = null,
    @SerializedName("dailyLimit") val dailyLimit: Int? = 0,
    @SerializedName("packPrice") val packPrice: Float? = 0.0f,
    @SerializedName("packSize") val packSize: Int? = UserPreferences.DEFAULT_PACK_SIZE,
    @SerializedName("currency") val currency: String? = UserPreferences.DEFAULT_CURRENCY,
    @SerializedName("colorPreset") val colorPreset: String? = "SYSTEM",
    @SerializedName("entryTriggers") val entryTriggers: Map<out String?, String?>? = emptyMap(),
    @SerializedName("fontPreset") val fontPreset: String? = "SYSTEM",
    @SerializedName("amoledTheme") val amoledTheme: Boolean? = false,
    @SerializedName("expressiveNavBar") val expressiveNavBar: Boolean? = false,
    @SerializedName("seasonalDecorEnabled") val seasonalDecorEnabled: Boolean? = true,
    @SerializedName("vibrationEnabled") val vibrationEnabled: Boolean? = true,
    @SerializedName("hasMadeBackup") val hasMadeBackup: Boolean? = false,
    @SerializedName("hasChangedPackPrice") val hasChangedPackPrice: Boolean? = false,
    @SerializedName("hasCancelledWithin10s") val hasCancelledWithin10s: Boolean? = false,
    @SerializedName("hasCompletedMindfulPause") val hasCompletedMindfulPause: Boolean? = false,
    @SerializedName("appLaunchDates") val appLaunchDates: List<Long?>? = emptyList(),
    @SerializedName("useCustomVariableFont") val useCustomVariableFont: Boolean? = false,
    @SerializedName("customFontWeight") val customFontWeight: Int? = 500,
    @SerializedName("customFontWidth") val customFontWidth: Float? = 100f,
    @SerializedName("customFontRoundness") val customFontRoundness: Float? = 0f,
    @SerializedName("taperingPlanEnabled") val taperingPlanEnabled: Boolean? = false,
    @SerializedName("taperingIntervalDays") val taperingIntervalDays: Int? = UserPreferences.DEFAULT_TAPERING_INTERVAL_DAYS,
    @SerializedName("lastTaperingCheckinDate") val lastTaperingCheckinDate: Long? = 0L,
    @SerializedName("hasHistoricalBaseline") val hasHistoricalBaseline: Boolean? = false,
    @SerializedName("historicalStartDate") val historicalStartDate: Long? = 0L,
    @SerializedName("historicalDailyAvg") val historicalDailyAvg: Int? = 0,
    @SerializedName("savingsGoalTitle") val savingsGoalTitle: String? = "",
    @SerializedName("savingsGoalAmount") val savingsGoalAmount: Float? = 0f,
    @SerializedName("widgetShowResistButton") val widgetShowResistButton: Boolean? = true,
    @SerializedName("showLimitOnGraph") val showLimitOnGraph: Boolean? = true,
    @SerializedName("showTimerMilestone") val showTimerMilestone: Boolean? = true,
    @SerializedName("pacingTimerEnabled") val pacingTimerEnabled: Boolean? = null,
    @SerializedName("wakingSchedule") val wakingSchedule: String? = null,
    @SerializedName("appMode") val appMode: String? = AppMode.TRACKING.name,
    @SerializedName("quitDateMillis") val quitDateMillis: Long? = 0L,
    @SerializedName("quickAddWidgetAction") val quickAddWidgetAction: String? = QuickAddWidgetAction.LOG_SMOKE.name,
    @SerializedName("appIcon") val appIcon: String? = "DEFAULT",
    @SerializedName("appLanguageTag") val appLanguageTag: String? = null,
    @SerializedName("checkUpdatesOnStart") val checkUpdatesOnStart: Boolean? = false,
    @SerializedName("themeLangChangeCount") val themeLangChangeCount: Int? = 0,
    @SerializedName("themeLangChangeDate") val themeLangChangeDate: Long? = 0L,
    @SerializedName("analyticsVisitCount") val analyticsVisitCount: Int? = 0,
    @SerializedName("analyticsVisitDate") val analyticsVisitDate: Long? = 0L,
    @SerializedName("customTriggers") val customTriggers: List<String?>? = emptyList(),
    @SerializedName("disabledDefaultTriggers") val disabledDefaultTriggers: Set<String?>? = emptySet(),
    @SerializedName("notificationEnabled") val notificationEnabled: Boolean? = false,
    @SerializedName("notificationLowPriority") val notificationLowPriority: Boolean? = true,
    @SerializedName("notificationShowTimer") val notificationShowTimer: Boolean? = true,
    @SerializedName("notificationShowProgress") val notificationShowProgress: Boolean? = true,
    @SerializedName("notificationShowAddButton") val notificationShowAddButton: Boolean? = true,
    @SerializedName("notificationShowResistButton") val notificationShowResistButton: Boolean? = false,
    @SerializedName("notificationShowPacing") val notificationShowPacing: Boolean? = null,
    @SerializedName("widgetColorSource") val widgetColorSource: String? = null,
    @SerializedName("widgetThemeMode") val widgetThemeMode: String? = null,
    @SerializedName("widgetBackgroundOpacity") val widgetBackgroundOpacity: Int? = null,
    @SerializedName("widgetShapeStyle") val widgetShapeStyle: String? = null,
    @SerializedName("widgetTimerShowSeconds") val widgetTimerShowSeconds: Boolean? = null,
    @SerializedName("widgetTimerSecondaryMetric") val widgetTimerSecondaryMetric: String? = null,
    @SerializedName("widgetQuickAddShowCounter") val widgetQuickAddShowCounter: Boolean? = null,
    @SerializedName("widgetQuickAddShowLabel") val widgetQuickAddShowLabel: Boolean? = null,
    @SerializedName("widgetQuickAddFullShape") val widgetQuickAddFullShape: Boolean? = null,
    @SerializedName("widgetDailySummaryShowActions") val widgetDailySummaryShowActions: Boolean? = null,
    @SerializedName("widgetSavingsShowGoal") val widgetSavingsShowGoal: Boolean? = null,
)

internal data class RestoredNotificationDecision(
    val effectiveEnabled: Boolean,
    val needsPermissionPrompt: Boolean,
)
