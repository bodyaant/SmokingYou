package com.smokingtracker.data.preferences

import android.content.Context
import androidx.annotation.Keep
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.smokingtracker.MIN_VALID_HISTORICAL_MILLIS
import com.smokingtracker.isValidHistoricalStartDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Keep
enum class AppMode {
    TRACKING,
    SMOKE_FREE;

    companion object {
        fun fromName(name: String?): AppMode {
            val trimmed = name?.trim().orEmpty()
            if (trimmed.isEmpty()) return TRACKING
            return entries.firstOrNull { it.name.equals(trimmed, ignoreCase = true) } ?: TRACKING
        }
    }
}

@Keep
enum class QuickAddWidgetAction {
    LOG_SMOKE,
    LOG_RESIST,
    OPEN_MINDFUL_PAUSE,
    LOG_WITH_TRIGGER;

    companion object {
        fun fromName(name: String?): QuickAddWidgetAction {
            val trimmed = name?.trim().orEmpty()
            if (trimmed.isEmpty()) return LOG_SMOKE
            return entries.firstOrNull { it.name.equals(trimmed, ignoreCase = true) } ?: LOG_SMOKE
        }
    }
}

class UserPreferences(
    private val context: Context
) {
    private val dataFlow: Flow<Preferences> = context.dataStore.safeData

    companion object {
        const val DEFAULT_PACK_SIZE = 20
        const val DEFAULT_TAPERING_INTERVAL_DAYS = 7
        const val DEFAULT_CURRENCY = "USD"

        val PACK_PRICE = floatPreferencesKey("pack_price")
        val PACK_SIZE = intPreferencesKey("pack_size")
        val CURRENCY = stringPreferencesKey("currency")
        val DAILY_LIMIT = intPreferencesKey("daily_limit")
        val SAVINGS_GOAL_TITLE = stringPreferencesKey("savings_goal_title")
        val SAVINGS_GOAL_AMOUNT = floatPreferencesKey("savings_goal_amount")
        val HAS_HISTORICAL_BASELINE = booleanPreferencesKey("has_historical_baseline")
        val HISTORICAL_START_DATE = longPreferencesKey("historical_start_date")
        val HISTORICAL_DAILY_AVG = intPreferencesKey("historical_daily_avg")
        private val LEGACY_HISTORICAL_PACK_PRICE = floatPreferencesKey("historical_pack_price")
        private val LEGACY_HISTORICAL_PACK_SIZE = intPreferencesKey("historical_pack_size")
        private val LEGACY_HISTORICAL_TRIGGER_PRIORITIES = stringPreferencesKey("historical_trigger_priorities")
        val TAPERING_PLAN_ENABLED = booleanPreferencesKey("tapering_plan_enabled")
        val TAPERING_INTERVAL_DAYS = intPreferencesKey("tapering_interval_days")
        val LAST_TAPERING_CHECKIN_DATE = longPreferencesKey("last_tapering_checkin_date")
        val TAPERING_SNOOZE_UNTIL = longPreferencesKey("tapering_snooze_until")
        val WIDGET_SHOW_RESIST_BUTTON = booleanPreferencesKey("widget_show_resist_button")
        val SHOW_LIMIT_ON_GRAPH = booleanPreferencesKey("show_limit_on_graph")
        val SHOW_TIMER_MILESTONE = booleanPreferencesKey("show_timer_milestone")
        val PACING_TIMER_ENABLED = booleanPreferencesKey("pacing_timer_enabled")
        val WAKING_SCHEDULE_JSON = stringPreferencesKey("waking_schedule_json")
        val APP_MODE = stringPreferencesKey("app_mode")
        val QUIT_DATE_MILLIS = longPreferencesKey("quit_date_millis")
        val QUICK_ADD_WIDGET_ACTION = stringPreferencesKey("quick_add_widget_action")
    }

    val packPrice: Flow<Float> = dataFlow.map { preferences ->
        val price = preferences[PACK_PRICE] ?: 0.0f
        if (price.isFinite() && price >= 0f) price else 0.0f
    }.distinctUntilChanged()

    val packSize: Flow<Int> = dataFlow.map { preferences ->
        (preferences[PACK_SIZE] ?: DEFAULT_PACK_SIZE).takeIf { it > 0 } ?: DEFAULT_PACK_SIZE
    }.distinctUntilChanged()

    val currency: Flow<String> = dataFlow.map { preferences ->
        preferences[CURRENCY]?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_CURRENCY
    }.distinctUntilChanged()

    val dailyLimit: Flow<Int> = dataFlow.map { preferences ->
        (preferences[DAILY_LIMIT] ?: 0).coerceAtLeast(0)
    }.distinctUntilChanged()

    val savingsGoalTitle: Flow<String> = dataFlow.map { preferences ->
        preferences[SAVINGS_GOAL_TITLE] ?: ""
    }.distinctUntilChanged()

    val savingsGoalAmount: Flow<Float> = dataFlow.map { preferences ->
        val amount = preferences[SAVINGS_GOAL_AMOUNT] ?: 0f
        if (amount.isFinite() && amount >= 0f) amount else 0f
    }.distinctUntilChanged()

    val hasHistoricalBaseline: Flow<Boolean> = dataFlow.map { preferences ->
        preferences[HAS_HISTORICAL_BASELINE] ?: false
    }.distinctUntilChanged()

    val historicalStartDate: Flow<Long> = dataFlow.map { preferences ->
        val raw = preferences[HISTORICAL_START_DATE] ?: 0L
        if (raw != 0L && raw >= MIN_VALID_HISTORICAL_MILLIS) raw else 0L
    }.distinctUntilChanged()

    val historicalDailyAvg: Flow<Int> = dataFlow.map { preferences ->
        (preferences[HISTORICAL_DAILY_AVG] ?: 0).coerceAtLeast(0)
    }.distinctUntilChanged()

    val taperingPlanEnabled: Flow<Boolean> = dataFlow.map { preferences ->
        preferences[TAPERING_PLAN_ENABLED] ?: false
    }.distinctUntilChanged()

    val taperingIntervalDays: Flow<Int> = dataFlow.map { preferences ->
        (preferences[TAPERING_INTERVAL_DAYS] ?: DEFAULT_TAPERING_INTERVAL_DAYS).takeIf { it > 0 }
            ?: DEFAULT_TAPERING_INTERVAL_DAYS
    }.distinctUntilChanged()

    val lastTaperingCheckinDate: Flow<Long> = dataFlow.map { preferences ->
        (preferences[LAST_TAPERING_CHECKIN_DATE] ?: 0L).coerceAtLeast(0L)
    }.distinctUntilChanged()

    val taperingSnoozeUntil: Flow<Long> = dataFlow.map { preferences ->
        (preferences[TAPERING_SNOOZE_UNTIL] ?: 0L).coerceAtLeast(0L)
    }.distinctUntilChanged()

    val widgetShowResistButton: Flow<Boolean> = dataFlow.map { preferences ->
        preferences[WIDGET_SHOW_RESIST_BUTTON] ?: true
    }.distinctUntilChanged()

    val showLimitOnGraph: Flow<Boolean> = dataFlow.map { preferences ->
        preferences[SHOW_LIMIT_ON_GRAPH] ?: true
    }.distinctUntilChanged()

    val showTimerMilestone: Flow<Boolean> = dataFlow.map { preferences ->
        preferences[SHOW_TIMER_MILESTONE] ?: true
    }.distinctUntilChanged()

    val pacingTimerEnabled: Flow<Boolean> = dataFlow.map { preferences ->
        preferences[PACING_TIMER_ENABLED] ?: false
    }.distinctUntilChanged()

    val wakingSchedule: Flow<WakingSchedule> = dataFlow.map { preferences ->
        WakingSchedule.fromJsonOrDefault(preferences[WAKING_SCHEDULE_JSON])
    }.distinctUntilChanged()

    val appMode: Flow<AppMode> = dataFlow.map { preferences ->
        AppMode.fromName(preferences[APP_MODE])
    }.distinctUntilChanged()

    val quitDateMillis: Flow<Long> = dataFlow.map { preferences ->
        (preferences[QUIT_DATE_MILLIS] ?: 0L).coerceAtLeast(0L)
    }.distinctUntilChanged()

    val quickAddWidgetAction: Flow<QuickAddWidgetAction> = dataFlow.map { preferences ->
        QuickAddWidgetAction.fromName(preferences[QUICK_ADD_WIDGET_ACTION])
    }.distinctUntilChanged()

    suspend fun setDailyLimit(limit: Int) {
        context.dataStore.edit { preferences ->
            preferences[DAILY_LIMIT] = limit.coerceAtLeast(0)
        }
    }

    suspend fun savePackDetails(price: Float, size: Int, curr: String) {
        val safePrice = if (price.isFinite() && price >= 0f) price else 0.0f
        val safeSize = size.takeIf { it > 0 } ?: DEFAULT_PACK_SIZE
        val safeCurr = curr.trim().ifEmpty { DEFAULT_CURRENCY }
        context.dataStore.edit { preferences ->
            preferences[PACK_PRICE] = safePrice
            preferences[PACK_SIZE] = safeSize
            preferences[CURRENCY] = safeCurr
        }
    }

    internal fun writeOnboardingPreferences(
        preferences: MutablePreferences,
        nowMillis: Long,
        appMode: AppMode,
        quitDateMillis: Long,
        dailyLimit: Int,
        taperingPlanEnabled: Boolean,
        taperingIntervalDays: Int,
        packPrice: Float?,
        packSize: Int?,
        currency: String?,
        baselineStartDate: Long?,
        baselineDailyAvg: Int?
    ) {
        val safePrice = packPrice?.takeIf { it.isFinite() && it >= 0f } ?: 0f
        val safeSize = packSize?.takeIf { it > 0 } ?: DEFAULT_PACK_SIZE
        if (packPrice != null || packSize != null || currency != null) {
            preferences[PACK_PRICE] = safePrice
            preferences[PACK_SIZE] = safeSize
            preferences[CURRENCY] = currency?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_CURRENCY
        }

        if (baselineStartDate != null &&
            isValidHistoricalStartDate(baselineStartDate, nowMillis) &&
            baselineDailyAvg != null &&
            baselineDailyAvg > 0
        ) {
            preferences[HAS_HISTORICAL_BASELINE] = true
            preferences[HISTORICAL_START_DATE] = baselineStartDate
            preferences[HISTORICAL_DAILY_AVG] = baselineDailyAvg
        } else {
            preferences[HAS_HISTORICAL_BASELINE] = false
            preferences.remove(HISTORICAL_START_DATE)
            preferences.remove(HISTORICAL_DAILY_AVG)
        }

        preferences.remove(TAPERING_SNOOZE_UNTIL)
        when (appMode) {
            AppMode.SMOKE_FREE -> {
                val validQuit = quitDateMillis.takeIf { it in 1L..nowMillis } ?: nowMillis
                preferences[APP_MODE] = AppMode.SMOKE_FREE.name
                preferences[QUIT_DATE_MILLIS] = validQuit
                preferences[TAPERING_PLAN_ENABLED] = false
                preferences[PACING_TIMER_ENABLED] = false
                preferences[DAILY_LIMIT] = 0
                preferences.remove(LAST_TAPERING_CHECKIN_DATE)
                preferences[QUICK_ADD_WIDGET_ACTION] = QuickAddWidgetAction.LOG_RESIST.name
            }
            AppMode.TRACKING -> {
                preferences[APP_MODE] = AppMode.TRACKING.name
                preferences[QUIT_DATE_MILLIS] = 0L
                preferences[QUICK_ADD_WIDGET_ACTION] = QuickAddWidgetAction.LOG_SMOKE.name
                val safeLimit = dailyLimit.coerceAtLeast(0)
                preferences[DAILY_LIMIT] = safeLimit
                if (safeLimit > 0) {
                    preferences[TAPERING_PLAN_ENABLED] = taperingPlanEnabled
                    preferences[TAPERING_INTERVAL_DAYS] =
                        taperingIntervalDays.takeIf { it > 0 } ?: DEFAULT_TAPERING_INTERVAL_DAYS
                    if (taperingPlanEnabled) {
                        preferences[LAST_TAPERING_CHECKIN_DATE] = nowMillis
                    } else {
                        preferences.remove(LAST_TAPERING_CHECKIN_DATE)
                    }
                } else {
                    preferences[TAPERING_PLAN_ENABLED] = false
                    preferences.remove(LAST_TAPERING_CHECKIN_DATE)
                }
            }
        }
    }

    suspend fun saveSavingsGoal(title: String, amount: Float) {
        context.dataStore.edit { preferences ->
            preferences[SAVINGS_GOAL_TITLE] = title.trim()
            preferences[SAVINGS_GOAL_AMOUNT] = if (amount.isFinite() && amount >= 0f) amount else 0f
        }
    }

    suspend fun saveHistoricalBaseline(
        startDate: Long,
        dailyAvg: Int
    ) {
        context.dataStore.edit { preferences ->
            preferences[HAS_HISTORICAL_BASELINE] = true
            preferences[HISTORICAL_START_DATE] = startDate.coerceAtLeast(MIN_VALID_HISTORICAL_MILLIS)
            preferences[HISTORICAL_DAILY_AVG] = dailyAvg.coerceAtLeast(0)
        }
    }

    suspend fun clearHistoricalBaseline() {
        context.dataStore.edit { preferences ->
            preferences[HAS_HISTORICAL_BASELINE] = false
            preferences.remove(HISTORICAL_START_DATE)
            preferences.remove(HISTORICAL_DAILY_AVG)
            preferences.remove(LEGACY_HISTORICAL_PACK_PRICE)
            preferences.remove(LEGACY_HISTORICAL_PACK_SIZE)
            preferences.remove(LEGACY_HISTORICAL_TRIGGER_PRIORITIES)
        }
    }

    suspend fun setTaperingPlanEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[TAPERING_PLAN_ENABLED] = enabled
            if (!enabled) {
                preferences.remove(TAPERING_SNOOZE_UNTIL)
            }
        }
    }

    suspend fun setTaperingIntervalDays(days: Int) {
        context.dataStore.edit { preferences ->
            preferences[TAPERING_INTERVAL_DAYS] = days.takeIf { it > 0 } ?: DEFAULT_TAPERING_INTERVAL_DAYS
        }
    }

    suspend fun updateLastTaperingCheckinDate(timestamp: Long) {
        context.dataStore.edit { preferences ->
            preferences[LAST_TAPERING_CHECKIN_DATE] = timestamp.coerceAtLeast(0L)
        }
    }

    suspend fun updateTaperingSnoozeUntil(timestamp: Long) {
        context.dataStore.edit { preferences ->
            if (timestamp <= 0L) {
                preferences.remove(TAPERING_SNOOZE_UNTIL)
            } else {
                preferences[TAPERING_SNOOZE_UNTIL] = timestamp
            }
        }
    }

    suspend fun saveWidgetShowResistButton(show: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[WIDGET_SHOW_RESIST_BUTTON] = show
        }
    }

    suspend fun setShowLimitOnGraph(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SHOW_LIMIT_ON_GRAPH] = enabled
        }
    }

    suspend fun setShowTimerMilestone(show: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SHOW_TIMER_MILESTONE] = show
        }
    }

    suspend fun setPacingTimerEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PACING_TIMER_ENABLED] = enabled
        }
    }

    suspend fun setWakingSchedule(schedule: WakingSchedule) {
        val json = schedule.sanitized().toJson()
        context.dataStore.edit { preferences ->
            preferences[WAKING_SCHEDULE_JSON] = json
        }
    }

    suspend fun setPacingSettings(enabled: Boolean, schedule: WakingSchedule) {
        val json = schedule.sanitized().toJson()
        context.dataStore.edit { preferences ->
            preferences[PACING_TIMER_ENABLED] = enabled
            preferences[WAKING_SCHEDULE_JSON] = json
        }
    }

    suspend fun setAppMode(mode: AppMode) {
        context.dataStore.edit { preferences ->
            preferences[APP_MODE] = mode.name
        }
    }

    suspend fun setQuitDateMillis(timestamp: Long) {
        context.dataStore.edit { preferences ->
            preferences[QUIT_DATE_MILLIS] = timestamp.coerceAtLeast(0L)
        }
    }

    suspend fun setQuickAddWidgetAction(action: QuickAddWidgetAction) {
        context.dataStore.edit { preferences ->
            preferences[QUICK_ADD_WIDGET_ACTION] = action.name
        }
    }

    suspend fun switchToSmokeFreeMode(
        quitDateMillis: Long,
        defaultWidgetAction: QuickAddWidgetAction? = QuickAddWidgetAction.LOG_RESIST
    ) {
        context.dataStore.edit { preferences ->
            preferences[APP_MODE] = AppMode.SMOKE_FREE.name
            preferences[QUIT_DATE_MILLIS] = quitDateMillis.coerceAtLeast(1L)
            preferences.remove(LAST_TAPERING_CHECKIN_DATE)
            preferences.remove(TAPERING_SNOOZE_UNTIL)
            if (defaultWidgetAction != null) {
                preferences[QUICK_ADD_WIDGET_ACTION] = defaultWidgetAction.name
            }
        }
    }

    suspend fun switchToTrackingMode(
        defaultWidgetAction: QuickAddWidgetAction? = QuickAddWidgetAction.LOG_SMOKE
    ) {
        context.dataStore.edit { preferences ->
            preferences[APP_MODE] = AppMode.TRACKING.name
            if (defaultWidgetAction != null) {
                preferences[QUICK_ADD_WIDGET_ACTION] = defaultWidgetAction.name
            }
        }
    }

    suspend fun resetUserData() {
        context.dataStore.edit { preferences ->
            preferences.remove(DAILY_LIMIT)
            preferences.remove(TAPERING_PLAN_ENABLED)
            preferences.remove(TAPERING_INTERVAL_DAYS)
            preferences.remove(LAST_TAPERING_CHECKIN_DATE)
            preferences.remove(TAPERING_SNOOZE_UNTIL)
            preferences.remove(HAS_HISTORICAL_BASELINE)
            preferences.remove(HISTORICAL_START_DATE)
            preferences.remove(HISTORICAL_DAILY_AVG)
            preferences.remove(LEGACY_HISTORICAL_PACK_PRICE)
            preferences.remove(LEGACY_HISTORICAL_PACK_SIZE)
            preferences.remove(LEGACY_HISTORICAL_TRIGGER_PRIORITIES)
            preferences.remove(SAVINGS_GOAL_TITLE)
            preferences.remove(SAVINGS_GOAL_AMOUNT)
            preferences.remove(PACK_PRICE)
            preferences.remove(PACK_SIZE)
            preferences.remove(CURRENCY)
            preferences.remove(WIDGET_SHOW_RESIST_BUTTON)
            preferences.remove(SHOW_LIMIT_ON_GRAPH)
            preferences.remove(SHOW_TIMER_MILESTONE)
            preferences.remove(PACING_TIMER_ENABLED)
            preferences.remove(WAKING_SCHEDULE_JSON)
            preferences.remove(APP_MODE)
            preferences.remove(QUIT_DATE_MILLIS)
            preferences.remove(QUICK_ADD_WIDGET_ACTION)
        }
    }

    suspend fun restoreUserPreferences(
        limit: Int,
        price: Float,
        size: Int,
        curr: String,
        taperingPlanEnabledVal: Boolean = false,
        taperingIntervalDaysVal: Int = DEFAULT_TAPERING_INTERVAL_DAYS,
        lastTaperingCheckinDateVal: Long = 0L,
        hasHistoricalBaselineVal: Boolean = false,
        historicalStartDateVal: Long = 0L,
        historicalDailyAvgVal: Int = 0,
        savingsGoalTitleVal: String = "",
        savingsGoalAmountVal: Float = 0f,
        widgetShowResistButtonVal: Boolean = true,
        showLimitOnGraphVal: Boolean = true,
        showTimerMilestoneVal: Boolean = true,
        pacingTimerEnabledVal: Boolean = false,
        wakingScheduleJsonVal: String? = null,
        appModeVal: String = AppMode.TRACKING.name,
        quitDateMillisVal: Long = 0L,
        quickAddWidgetActionVal: String = QuickAddWidgetAction.LOG_SMOKE.name
    ) {
        context.dataStore.edit { preferences ->
            preferences[DAILY_LIMIT] = limit.coerceAtLeast(0)
            preferences[PACK_PRICE] = if (price.isFinite() && price >= 0f) price else 0.0f
            preferences[PACK_SIZE] = size.takeIf { it > 0 } ?: DEFAULT_PACK_SIZE
            preferences[CURRENCY] = curr.trim().ifEmpty { DEFAULT_CURRENCY }
            preferences[TAPERING_PLAN_ENABLED] = taperingPlanEnabledVal
            preferences[TAPERING_INTERVAL_DAYS] = taperingIntervalDaysVal.takeIf { it > 0 } ?: DEFAULT_TAPERING_INTERVAL_DAYS
            preferences[LAST_TAPERING_CHECKIN_DATE] = lastTaperingCheckinDateVal.coerceAtLeast(0L)
            preferences.remove(TAPERING_SNOOZE_UNTIL)
            preferences[HAS_HISTORICAL_BASELINE] = hasHistoricalBaselineVal
            preferences[HISTORICAL_START_DATE] = if (
                historicalStartDateVal != 0L && historicalStartDateVal >= MIN_VALID_HISTORICAL_MILLIS
            ) {
                historicalStartDateVal
            } else {
                0L
            }
            preferences[HISTORICAL_DAILY_AVG] = historicalDailyAvgVal.coerceAtLeast(0)
            preferences[SAVINGS_GOAL_TITLE] = savingsGoalTitleVal.trim()
            preferences[SAVINGS_GOAL_AMOUNT] = if (savingsGoalAmountVal.isFinite() && savingsGoalAmountVal >= 0f) savingsGoalAmountVal else 0f
            preferences[WIDGET_SHOW_RESIST_BUTTON] = widgetShowResistButtonVal
            preferences[SHOW_LIMIT_ON_GRAPH] = showLimitOnGraphVal
            preferences[SHOW_TIMER_MILESTONE] = showTimerMilestoneVal
            preferences[PACING_TIMER_ENABLED] = pacingTimerEnabledVal
            if (wakingScheduleJsonVal != null) {
                preferences[WAKING_SCHEDULE_JSON] = WakingSchedule.fromJsonOrDefault(wakingScheduleJsonVal).toJson()
            } else {
                preferences.remove(WAKING_SCHEDULE_JSON)
            }
            preferences[APP_MODE] = AppMode.fromName(appModeVal).name
            preferences[QUIT_DATE_MILLIS] = quitDateMillisVal.coerceAtLeast(0L)
            preferences[QUICK_ADD_WIDGET_ACTION] = QuickAddWidgetAction.fromName(quickAddWidgetActionVal).name
        }
    }
}
