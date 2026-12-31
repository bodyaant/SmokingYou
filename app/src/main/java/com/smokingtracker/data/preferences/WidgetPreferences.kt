package com.smokingtracker.data.preferences

import android.content.Context
import androidx.annotation.Keep
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Keep
enum class WidgetColorSource {
    SYSTEM_DYNAMIC,
    APP_THEME,
    EXPRESSIVE_ACCENT;

    companion object {
        fun fromName(name: String?): WidgetColorSource {
            val trimmed = name?.trim().orEmpty()
            if (trimmed.isEmpty()) return SYSTEM_DYNAMIC
            return entries.firstOrNull { it.name.equals(trimmed, ignoreCase = true) } ?: SYSTEM_DYNAMIC
        }
    }
}

@Keep
enum class WidgetThemeMode {
    FOLLOW_SYSTEM,
    FOLLOW_APP,
    LIGHT,
    DARK;

    companion object {
        fun fromName(name: String?): WidgetThemeMode {
            val trimmed = name?.trim().orEmpty()
            if (trimmed.isEmpty()) return FOLLOW_SYSTEM
            return entries.firstOrNull { it.name.equals(trimmed, ignoreCase = true) } ?: FOLLOW_SYSTEM
        }
    }
}

@Keep
enum class WidgetShapeStyle {
    COOKIE_9,
    COOKIE_12,
    CIRCLE,
    SQUIRCLE,
    SUNNY;

    companion object {
        fun fromName(name: String?): WidgetShapeStyle {
            val trimmed = name?.trim().orEmpty()
            if (trimmed.isEmpty()) return COOKIE_9
            return entries.firstOrNull { it.name.equals(trimmed, ignoreCase = true) } ?: COOKIE_9
        }
    }
}

@Keep
enum class WidgetTimerSecondaryMetric {
    TODAY_COUNT,
    SAVINGS,
    NEXT_MILESTONE,
    NEXT_PACING;

    companion object {
        fun fromName(name: String?): WidgetTimerSecondaryMetric {
            val trimmed = name?.trim().orEmpty()
            if (trimmed.isEmpty()) return TODAY_COUNT
            return entries.firstOrNull { it.name.equals(trimmed, ignoreCase = true) } ?: TODAY_COUNT
        }
    }
}

@Keep
data class WidgetGlobalConfig(
    val colorSource: WidgetColorSource = WidgetColorSource.SYSTEM_DYNAMIC,
    val themeMode: WidgetThemeMode = WidgetThemeMode.FOLLOW_SYSTEM,
    val backgroundOpacity: Int = 100,
    val shapeStyle: WidgetShapeStyle = WidgetShapeStyle.COOKIE_9,
    val timerShowSeconds: Boolean = false,
    val timerSecondaryMetric: WidgetTimerSecondaryMetric = WidgetTimerSecondaryMetric.TODAY_COUNT,
    val quickAddShowCounter: Boolean = true,
    val quickAddShowLabel: Boolean = true,
    val quickAddFullShape: Boolean = true,
    val dailySummaryShowActions: Boolean = true,
    val savingsShowGoal: Boolean = true,
)

@Keep
data class WidgetInstanceConfig(
    @SerializedName("colorSource") val colorSource: String? = null,
    @SerializedName("themeMode") val themeMode: String? = null,
    @SerializedName("backgroundOpacity") val backgroundOpacity: Int? = null,
    @SerializedName("shapeStyle") val shapeStyle: String? = null,
    @SerializedName("showResistButton") val showResistButton: Boolean? = null,
    @SerializedName("timerShowSeconds") val timerShowSeconds: Boolean? = null,
    @SerializedName("timerSecondaryMetric") val timerSecondaryMetric: String? = null,
    @SerializedName("quickAddAction") val quickAddAction: String? = null,
    @SerializedName("quickAddShowCounter") val quickAddShowCounter: Boolean? = null,
    @SerializedName("quickAddShowLabel") val quickAddShowLabel: Boolean? = null,
    @SerializedName("quickAddFullShape") val quickAddFullShape: Boolean? = null,
    @SerializedName("dailySummaryShowActions") val dailySummaryShowActions: Boolean? = null,
    @SerializedName("savingsShowGoal") val savingsShowGoal: Boolean? = null,
) {
    fun hasAnyOverride(): Boolean =
        colorSource != null ||
            themeMode != null ||
            backgroundOpacity != null ||
            shapeStyle != null ||
            showResistButton != null ||
            timerShowSeconds != null ||
            timerSecondaryMetric != null ||
            quickAddAction != null ||
            quickAddShowCounter != null ||
            quickAddShowLabel != null ||
            quickAddFullShape != null ||
            dailySummaryShowActions != null ||
            savingsShowGoal != null
}

data class EffectiveWidgetConfig(
    val colorSource: WidgetColorSource,
    val themeMode: WidgetThemeMode,
    val backgroundOpacity: Int,
    val shapeStyle: WidgetShapeStyle,
    val showResistButton: Boolean,
    val timerShowSeconds: Boolean,
    val timerSecondaryMetric: WidgetTimerSecondaryMetric,
    val quickAddAction: QuickAddWidgetAction,
    val quickAddShowCounter: Boolean,
    val quickAddShowLabel: Boolean,
    val quickAddFullShape: Boolean,
    val dailySummaryShowActions: Boolean,
    val savingsShowGoal: Boolean,
) {
    companion object {
        fun resolve(
            global: WidgetGlobalConfig,
            defaultShowResistButton: Boolean,
            defaultQuickAddAction: QuickAddWidgetAction,
            override: WidgetInstanceConfig? = null,
        ): EffectiveWidgetConfig = EffectiveWidgetConfig(
            colorSource = override?.colorSource?.let(WidgetColorSource::fromName) ?: global.colorSource,
            themeMode = override?.themeMode?.let(WidgetThemeMode::fromName) ?: global.themeMode,
            backgroundOpacity = (override?.backgroundOpacity ?: global.backgroundOpacity).coerceIn(0, 100),
            shapeStyle = override?.shapeStyle?.let(WidgetShapeStyle::fromName) ?: global.shapeStyle,
            showResistButton = override?.showResistButton ?: defaultShowResistButton,
            timerShowSeconds = override?.timerShowSeconds ?: global.timerShowSeconds,
            timerSecondaryMetric = override?.timerSecondaryMetric?.let(WidgetTimerSecondaryMetric::fromName)
                ?: global.timerSecondaryMetric,
            quickAddAction = override?.quickAddAction?.let(QuickAddWidgetAction::fromName) ?: defaultQuickAddAction,
            quickAddShowCounter = override?.quickAddShowCounter ?: global.quickAddShowCounter,
            quickAddShowLabel = override?.quickAddShowLabel ?: global.quickAddShowLabel,
            quickAddFullShape = override?.quickAddFullShape ?: global.quickAddFullShape,
            dailySummaryShowActions = override?.dailySummaryShowActions ?: global.dailySummaryShowActions,
            savingsShowGoal = override?.savingsShowGoal ?: global.savingsShowGoal,
        )
    }
}

class WidgetPreferences(
    private val context: Context,
    private val gson: Gson = Gson(),
) {
    private val dataFlow: Flow<Preferences> = context.dataStore.safeData

    companion object {
        val WIDGET_COLOR_SOURCE = stringPreferencesKey("widget_color_source")
        val WIDGET_THEME_MODE = stringPreferencesKey("widget_theme_mode")
        val WIDGET_BACKGROUND_OPACITY = intPreferencesKey("widget_background_opacity")
        val WIDGET_SHAPE_STYLE = stringPreferencesKey("widget_shape_style")
        val WIDGET_TIMER_SHOW_SECONDS = booleanPreferencesKey("widget_timer_show_seconds")
        val WIDGET_TIMER_SECONDARY_METRIC = stringPreferencesKey("widget_timer_secondary_metric")
        val WIDGET_QUICK_ADD_SHOW_COUNTER = booleanPreferencesKey("widget_quick_add_show_counter")
        val WIDGET_QUICK_ADD_SHOW_LABEL = booleanPreferencesKey("widget_quick_add_show_label")
        val WIDGET_QUICK_ADD_FULL_SHAPE = booleanPreferencesKey("widget_quick_add_full_shape")
        val WIDGET_DAILY_SUMMARY_SHOW_ACTIONS = booleanPreferencesKey("widget_daily_summary_show_actions")
        val WIDGET_SAVINGS_SHOW_GOAL = booleanPreferencesKey("widget_savings_show_goal")
        val WIDGET_INSTANCE_CONFIGS_JSON = stringPreferencesKey("widget_instance_configs_json")

        private val instanceMapType = object : TypeToken<Map<String, WidgetInstanceConfig>>() {}.type
    }

    val globalConfig: Flow<WidgetGlobalConfig> = dataFlow.map { preferences ->
        WidgetGlobalConfig(
            colorSource = WidgetColorSource.fromName(preferences[WIDGET_COLOR_SOURCE]),
            themeMode = WidgetThemeMode.fromName(preferences[WIDGET_THEME_MODE]),
            backgroundOpacity = (preferences[WIDGET_BACKGROUND_OPACITY] ?: 100).coerceIn(0, 100),
            shapeStyle = WidgetShapeStyle.fromName(preferences[WIDGET_SHAPE_STYLE]),
            timerShowSeconds = preferences[WIDGET_TIMER_SHOW_SECONDS] ?: false,
            timerSecondaryMetric = WidgetTimerSecondaryMetric.fromName(preferences[WIDGET_TIMER_SECONDARY_METRIC]),
            quickAddShowCounter = preferences[WIDGET_QUICK_ADD_SHOW_COUNTER] ?: true,
            quickAddShowLabel = preferences[WIDGET_QUICK_ADD_SHOW_LABEL] ?: true,
            quickAddFullShape = preferences[WIDGET_QUICK_ADD_FULL_SHAPE] ?: true,
            dailySummaryShowActions = preferences[WIDGET_DAILY_SUMMARY_SHOW_ACTIONS] ?: true,
            savingsShowGoal = preferences[WIDGET_SAVINGS_SHOW_GOAL] ?: true,
        )
    }.distinctUntilChanged()

    val instanceConfigs: Flow<Map<Int, WidgetInstanceConfig>> = dataFlow.map { preferences ->
        parseInstanceMap(preferences[WIDGET_INSTANCE_CONFIGS_JSON])
    }.distinctUntilChanged()

    suspend fun getInstanceConfig(widgetId: Int): WidgetInstanceConfig? {
        if (widgetId <= 0) return null
        return instanceConfigs.first()[widgetId]
    }

    suspend fun getEffectiveConfig(
        widgetId: Int,
        defaultShowResistButton: Boolean,
        defaultQuickAddAction: QuickAddWidgetAction,
    ): EffectiveWidgetConfig {
        val global = globalConfig.first()
        val override = if (widgetId > 0) instanceConfigs.first()[widgetId] else null
        return EffectiveWidgetConfig.resolve(
            global = global,
            defaultShowResistButton = defaultShowResistButton,
            defaultQuickAddAction = defaultQuickAddAction,
            override = override,
        )
    }

    suspend fun setColorSource(source: WidgetColorSource) {
        context.dataStore.edit { it[WIDGET_COLOR_SOURCE] = source.name }
    }

    suspend fun setThemeMode(mode: WidgetThemeMode) {
        context.dataStore.edit { it[WIDGET_THEME_MODE] = mode.name }
    }

    suspend fun setBackgroundOpacity(opacityPercent: Int) {
        context.dataStore.edit { it[WIDGET_BACKGROUND_OPACITY] = opacityPercent.coerceIn(0, 100) }
    }

    suspend fun setShapeStyle(style: WidgetShapeStyle) {
        context.dataStore.edit { it[WIDGET_SHAPE_STYLE] = style.name }
    }

    suspend fun setTimerShowSeconds(show: Boolean) {
        context.dataStore.edit { it[WIDGET_TIMER_SHOW_SECONDS] = show }
    }

    suspend fun setTimerSecondaryMetric(metric: WidgetTimerSecondaryMetric) {
        context.dataStore.edit { it[WIDGET_TIMER_SECONDARY_METRIC] = metric.name }
    }

    suspend fun setQuickAddShowCounter(show: Boolean) {
        context.dataStore.edit { it[WIDGET_QUICK_ADD_SHOW_COUNTER] = show }
    }

    suspend fun setQuickAddShowLabel(show: Boolean) {
        context.dataStore.edit { it[WIDGET_QUICK_ADD_SHOW_LABEL] = show }
    }

    suspend fun setQuickAddFullShape(fullShape: Boolean) {
        context.dataStore.edit { it[WIDGET_QUICK_ADD_FULL_SHAPE] = fullShape }
    }

    suspend fun setDailySummaryShowActions(show: Boolean) {
        context.dataStore.edit { it[WIDGET_DAILY_SUMMARY_SHOW_ACTIONS] = show }
    }

    suspend fun setSavingsShowGoal(show: Boolean) {
        context.dataStore.edit { it[WIDGET_SAVINGS_SHOW_GOAL] = show }
    }

    suspend fun saveInstanceConfig(widgetId: Int, config: WidgetInstanceConfig) {
        if (widgetId <= 0) return
        context.dataStore.edit { preferences ->
            val current = parseInstanceMap(preferences[WIDGET_INSTANCE_CONFIGS_JSON]).toMutableMap()
            if (config.hasAnyOverride()) {
                current[widgetId] = config.copy(
                    backgroundOpacity = config.backgroundOpacity?.coerceIn(0, 100)
                )
            } else {
                current.remove(widgetId)
            }
            writeInstanceMap(preferences, current)
        }
    }

    suspend fun clearInstanceConfig(widgetId: Int) {
        if (widgetId <= 0) return
        removeInstanceConfigs(intArrayOf(widgetId))
    }

    suspend fun removeInstanceConfigs(widgetIds: IntArray) {
        if (widgetIds.isEmpty()) return
        context.dataStore.edit { preferences ->
            val current = parseInstanceMap(preferences[WIDGET_INSTANCE_CONFIGS_JSON]).toMutableMap()
            var changed = false
            for (id in widgetIds) {
                if (current.remove(id) != null) changed = true
            }
            if (changed) {
                writeInstanceMap(preferences, current)
            }
        }
    }

    suspend fun resetWidgetPreferences() {
        context.dataStore.edit { preferences ->
            preferences.remove(WIDGET_COLOR_SOURCE)
            preferences.remove(WIDGET_THEME_MODE)
            preferences.remove(WIDGET_BACKGROUND_OPACITY)
            preferences.remove(WIDGET_SHAPE_STYLE)
            preferences.remove(WIDGET_TIMER_SHOW_SECONDS)
            preferences.remove(WIDGET_TIMER_SECONDARY_METRIC)
            preferences.remove(WIDGET_QUICK_ADD_SHOW_COUNTER)
            preferences.remove(WIDGET_QUICK_ADD_SHOW_LABEL)
            preferences.remove(WIDGET_QUICK_ADD_FULL_SHAPE)
            preferences.remove(WIDGET_DAILY_SUMMARY_SHOW_ACTIONS)
            preferences.remove(WIDGET_SAVINGS_SHOW_GOAL)
            preferences.remove(WIDGET_INSTANCE_CONFIGS_JSON)
        }
    }

    suspend fun restoreWidgetPreferences(
        colorSourceVal: String? = null,
        themeModeVal: String? = null,
        backgroundOpacityVal: Int? = null,
        shapeStyleVal: String? = null,
        timerShowSecondsVal: Boolean? = null,
        timerSecondaryMetricVal: String? = null,
        quickAddShowCounterVal: Boolean? = null,
        quickAddShowLabelVal: Boolean? = null,
        quickAddFullShapeVal: Boolean? = null,
        dailySummaryShowActionsVal: Boolean? = null,
        savingsShowGoalVal: Boolean? = null,
    ) {
        context.dataStore.edit { preferences ->
            preferences[WIDGET_COLOR_SOURCE] = WidgetColorSource.fromName(colorSourceVal).name
            preferences[WIDGET_THEME_MODE] = WidgetThemeMode.fromName(themeModeVal).name
            preferences[WIDGET_BACKGROUND_OPACITY] = (backgroundOpacityVal ?: 100).coerceIn(0, 100)
            preferences[WIDGET_SHAPE_STYLE] = WidgetShapeStyle.fromName(shapeStyleVal).name
            preferences[WIDGET_TIMER_SHOW_SECONDS] = timerShowSecondsVal ?: false
            preferences[WIDGET_TIMER_SECONDARY_METRIC] = WidgetTimerSecondaryMetric.fromName(timerSecondaryMetricVal).name
            preferences[WIDGET_QUICK_ADD_SHOW_COUNTER] = quickAddShowCounterVal ?: true
            preferences[WIDGET_QUICK_ADD_SHOW_LABEL] = quickAddShowLabelVal ?: true
            preferences[WIDGET_QUICK_ADD_FULL_SHAPE] = quickAddFullShapeVal ?: true
            preferences[WIDGET_DAILY_SUMMARY_SHOW_ACTIONS] = dailySummaryShowActionsVal ?: true
            preferences[WIDGET_SAVINGS_SHOW_GOAL] = savingsShowGoalVal ?: true
        }
    }

    private fun parseInstanceMap(rawJson: String?): Map<Int, WidgetInstanceConfig> {
        val stringMap: Map<String, WidgetInstanceConfig> = gson.fromJsonOrNull(rawJson, instanceMapType) ?: return emptyMap()
        return buildMap {
            for ((k, v) in stringMap) {
                val id = k.toIntOrNull() ?: continue
                if (id > 0 && v.hasAnyOverride()) {
                    put(id, v)
                }
            }
        }
    }

    private fun writeInstanceMap(
        preferences: androidx.datastore.preferences.core.MutablePreferences,
        map: Map<Int, WidgetInstanceConfig>,
    ) {
        if (map.isEmpty()) {
            preferences.remove(WIDGET_INSTANCE_CONFIGS_JSON)
        } else {
            val stringKeyed = map.mapKeys { it.key.toString() }
            preferences[WIDGET_INSTANCE_CONFIGS_JSON] = gson.toJson(stringKeyed)
        }
    }
}
