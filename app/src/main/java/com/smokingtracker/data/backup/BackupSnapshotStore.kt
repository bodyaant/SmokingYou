package com.smokingtracker.data.backup

import com.google.gson.Gson
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.NotificationPreferences
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WidgetColorSource
import com.smokingtracker.data.preferences.WidgetPreferences
import com.smokingtracker.data.preferences.WidgetShapeStyle
import com.smokingtracker.data.preferences.WidgetThemeMode
import com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.data.repository.TriggerRepository
import kotlinx.coroutines.flow.first
import java.io.IOException

class BackupSnapshotStore(
    private val repository: SmokingRepository,
    private val triggerRepository: TriggerRepository,
    private val themePreferences: ThemePreferences,
    private val userPreferences: UserPreferences,
    private val notificationPreferences: NotificationPreferences,
    private val appMetaPreferences: AppMetaPreferences,
    private val widgetPreferences: WidgetPreferences? = null,
    private val gson: Gson = Gson(),
) {

    internal suspend fun capture(fallbackLanguageTagProvider: () -> String?): BackupSnapshot {
        val entries = repository.getAllEntries()
        val meta = appMetaPreferences.getAchievementMetaSnapshot()
        val widgetGlobal = widgetPreferences?.globalConfig?.first()
        return BackupSnapshot(
            entries = entries,
            isRegistered = meta.isRegistered,
            unlockedAchievements = meta.unlockedAchievements,
            achievementUnlockDates = meta.achievementUnlockDates,
            hasMadeBackup = meta.hasMadeBackup,
            hasChangedPackPrice = meta.hasChangedPackPrice,
            hasCancelledWithin10s = meta.hasCancelledWithin10s,
            hasCompletedMindfulPause = meta.hasCompletedMindfulPause,
            appLaunchDates = meta.appLaunchDates,
            checkUpdatesOnStart = appMetaPreferences.checkUpdatesOnStart.first(),
            themeLangChangeCount = meta.themeLangChangeCount,
            themeLangChangeDate = meta.themeLangChangeDate,
            analyticsVisitCount = meta.analyticsVisitCount,
            analyticsVisitDate = meta.analyticsVisitDate,
            appTheme = themePreferences.appTheme.first().name,
            colorPreset = themePreferences.colorPreset.first().name,
            fontPreset = themePreferences.fontPreset.first().name,
            amoledTheme = themePreferences.amoledTheme.first(),
            expressiveNavBar = themePreferences.expressiveNavBar.first(),
            seasonalDecorEnabled = themePreferences.seasonalDecorEnabled.first(),
            vibrationEnabled = themePreferences.vibrationEnabled.first(),
            useCustomVariableFont = themePreferences.useCustomVariableFont.first(),
            customFontWeight = themePreferences.customFontWeight.first(),
            customFontWidth = themePreferences.customFontWidth.first(),
            customFontRoundness = themePreferences.customFontRoundness.first(),
            appIcon = themePreferences.appIcon.first().name,
            appLanguageTag = themePreferences.appLanguageTag.first()
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: fallbackLanguageTagProvider(),
            dailyLimit = userPreferences.dailyLimit.first(),
            packPrice = userPreferences.packPrice.first(),
            packSize = userPreferences.packSize.first(),
            currency = userPreferences.currency.first(),
            taperingPlanEnabled = userPreferences.taperingPlanEnabled.first(),
            taperingIntervalDays = userPreferences.taperingIntervalDays.first(),
            lastTaperingCheckinDate = userPreferences.lastTaperingCheckinDate.first(),
            hasHistoricalBaseline = userPreferences.hasHistoricalBaseline.first(),
            historicalStartDate = userPreferences.historicalStartDate.first(),
            historicalDailyAvg = userPreferences.historicalDailyAvg.first(),
            savingsGoalTitle = userPreferences.savingsGoalTitle.first(),
            savingsGoalAmount = userPreferences.savingsGoalAmount.first(),
            widgetShowResistButton = userPreferences.widgetShowResistButton.first(),
            showLimitOnGraph = userPreferences.showLimitOnGraph.first(),
            showTimerMilestone = userPreferences.showTimerMilestone.first(),
            pacingTimerEnabled = userPreferences.pacingTimerEnabled.first(),
            wakingScheduleJson = userPreferences.wakingSchedule.first().toJson(gson),
            appMode = userPreferences.appMode.first().name,
            quitDateMillis = userPreferences.quitDateMillis.first(),
            quickAddWidgetAction = userPreferences.quickAddWidgetAction.first().name,
            customTriggers = triggerRepository.customTriggers.first(),
            disabledDefaultTriggers = triggerRepository.disabledDefaultTriggers.first(),
            notificationEnabled = notificationPreferences.ongoingNotificationEnabled.first(),
            notificationLowPriority = notificationPreferences.notificationLowPriority.first(),
            notificationShowTimer = notificationPreferences.notificationShowTimer.first(),
            notificationShowProgress = notificationPreferences.notificationShowProgress.first(),
            notificationShowAddButton = notificationPreferences.notificationShowAddButton.first(),
            notificationShowResistButton = notificationPreferences.notificationShowResistButton.first(),
            notificationShowPacing = notificationPreferences.notificationShowPacing.first(),
            widgetColorSource = widgetGlobal?.colorSource?.name ?: WidgetColorSource.SYSTEM_DYNAMIC.name,
            widgetThemeMode = widgetGlobal?.themeMode?.name ?: WidgetThemeMode.FOLLOW_SYSTEM.name,
            widgetBackgroundOpacity = widgetGlobal?.backgroundOpacity ?: 100,
            widgetShapeStyle = widgetGlobal?.shapeStyle?.name ?: WidgetShapeStyle.COOKIE_9.name,
            widgetTimerShowSeconds = widgetGlobal?.timerShowSeconds ?: false,
            widgetTimerSecondaryMetric = widgetGlobal?.timerSecondaryMetric?.name ?: WidgetTimerSecondaryMetric.TODAY_COUNT.name,
            widgetQuickAddShowCounter = widgetGlobal?.quickAddShowCounter ?: true,
            widgetQuickAddShowLabel = widgetGlobal?.quickAddShowLabel ?: true,
            widgetQuickAddFullShape = widgetGlobal?.quickAddFullShape ?: true,
            widgetDailySummaryShowActions = widgetGlobal?.dailySummaryShowActions ?: true,
            widgetSavingsShowGoal = widgetGlobal?.savingsShowGoal ?: true,
        )
    }

    internal suspend fun apply(snapshot: BackupSnapshot, strictPersistence: Boolean) {
        val entriesReplaced = repository.clearAndInsertEntries(snapshot.entries)
        if (strictPersistence && !entriesReplaced) {
            throw IOException("Failed to write backup entries to database")
        }

        val triggersRestored = triggerRepository.restoreTriggers(
            customTriggersVal = snapshot.customTriggers,
            disabledDefaultTriggersVal = snapshot.disabledDefaultTriggers,
        )
        if (strictPersistence && !triggersRestored) {
            throw IOException("Failed to restore triggers")
        }

        applyThemePreferences(snapshot)
        applyUserPreferences(snapshot)
        applyNotificationPreferences(snapshot)
        applyWidgetPreferences(snapshot)
        applyAppMetaPreferences(snapshot)
    }

    suspend fun markBackupCompleted() {
        appMetaPreferences.setHasMadeBackup(true)
    }

    private suspend fun applyThemePreferences(snapshot: BackupSnapshot) {
        themePreferences.restoreThemePreferences(
            theme = snapshot.appTheme,
            colorPresetVal = snapshot.colorPreset,
            fontPresetVal = snapshot.fontPreset,
            amoledThemeVal = snapshot.amoledTheme,
            expressiveNavBarVal = snapshot.expressiveNavBar,
            seasonalDecorEnabledVal = snapshot.seasonalDecorEnabled,
            vibrationEnabledVal = snapshot.vibrationEnabled,
            useCustomVariableFontVal = snapshot.useCustomVariableFont,
            customFontWeightVal = snapshot.customFontWeight,
            customFontWidthVal = snapshot.customFontWidth,
            customFontRoundnessVal = snapshot.customFontRoundness,
            appIconVal = snapshot.appIcon,
            appLanguageTagVal = snapshot.appLanguageTag,
        )
    }

    private suspend fun applyUserPreferences(snapshot: BackupSnapshot) {
        userPreferences.restoreUserPreferences(
            limit = snapshot.dailyLimit,
            price = snapshot.packPrice,
            size = snapshot.packSize,
            curr = snapshot.currency,
            taperingPlanEnabledVal = snapshot.taperingPlanEnabled,
            taperingIntervalDaysVal = snapshot.taperingIntervalDays,
            lastTaperingCheckinDateVal = snapshot.lastTaperingCheckinDate,
            hasHistoricalBaselineVal = snapshot.hasHistoricalBaseline,
            historicalStartDateVal = snapshot.historicalStartDate,
            historicalDailyAvgVal = snapshot.historicalDailyAvg,
            savingsGoalTitleVal = snapshot.savingsGoalTitle,
            savingsGoalAmountVal = snapshot.savingsGoalAmount,
            widgetShowResistButtonVal = snapshot.widgetShowResistButton,
            showLimitOnGraphVal = snapshot.showLimitOnGraph,
            showTimerMilestoneVal = snapshot.showTimerMilestone,
            pacingTimerEnabledVal = snapshot.pacingTimerEnabled,
            wakingScheduleJsonVal = snapshot.wakingScheduleJson,
            appModeVal = snapshot.appMode,
            quitDateMillisVal = snapshot.quitDateMillis,
            quickAddWidgetActionVal = snapshot.quickAddWidgetAction,
        )
    }

    private suspend fun applyNotificationPreferences(snapshot: BackupSnapshot) {
        notificationPreferences.restoreNotificationPreferences(
            notificationEnabledVal = snapshot.notificationEnabled,
            notificationLowPriorityVal = snapshot.notificationLowPriority,
            notificationShowTimerVal = snapshot.notificationShowTimer,
            notificationShowProgressVal = snapshot.notificationShowProgress,
            notificationShowAddButtonVal = snapshot.notificationShowAddButton,
            notificationShowResistButtonVal = snapshot.notificationShowResistButton,
            notificationShowPacingVal = snapshot.notificationShowPacing,
            widgetShowResistButtonVal = snapshot.widgetShowResistButton,
            showLimitOnGraphVal = snapshot.showLimitOnGraph,
        )
    }

    private suspend fun applyWidgetPreferences(snapshot: BackupSnapshot) {
        widgetPreferences?.restoreWidgetPreferences(
            colorSourceVal = snapshot.widgetColorSource,
            themeModeVal = snapshot.widgetThemeMode,
            backgroundOpacityVal = snapshot.widgetBackgroundOpacity,
            shapeStyleVal = snapshot.widgetShapeStyle,
            timerShowSecondsVal = snapshot.widgetTimerShowSeconds,
            timerSecondaryMetricVal = snapshot.widgetTimerSecondaryMetric,
            quickAddShowCounterVal = snapshot.widgetQuickAddShowCounter,
            quickAddShowLabelVal = snapshot.widgetQuickAddShowLabel,
            quickAddFullShapeVal = snapshot.widgetQuickAddFullShape,
            dailySummaryShowActionsVal = snapshot.widgetDailySummaryShowActions,
            savingsShowGoalVal = snapshot.widgetSavingsShowGoal,
        )
    }

    private suspend fun applyAppMetaPreferences(snapshot: BackupSnapshot) {
        appMetaPreferences.restoreAppMetaPreferences(
            isReg = snapshot.isRegistered,
            achievements = snapshot.unlockedAchievements,
            achievementUnlockDatesVal = snapshot.achievementUnlockDates,
            hasBackupVal = snapshot.hasMadeBackup,
            hasPriceChangedVal = snapshot.hasChangedPackPrice,
            hasCancelled10sVal = snapshot.hasCancelledWithin10s,
            hasCompletedMindfulPauseVal = snapshot.hasCompletedMindfulPause,
            launchesVal = snapshot.appLaunchDates,
            checkUpdatesOnStartVal = snapshot.checkUpdatesOnStart,
            themeLangChangeCountVal = snapshot.themeLangChangeCount,
            themeLangChangeDateVal = snapshot.themeLangChangeDate,
            analyticsVisitCountVal = snapshot.analyticsVisitCount,
            analyticsVisitDateVal = snapshot.analyticsVisitDate,
        )
    }
}
