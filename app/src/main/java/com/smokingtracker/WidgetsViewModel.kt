package com.smokingtracker

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.ColorPreset
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.data.preferences.ThemePreference
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WidgetColorSource
import com.smokingtracker.data.preferences.WidgetGlobalConfig
import com.smokingtracker.data.preferences.WidgetPreferences
import com.smokingtracker.data.preferences.WidgetShapeStyle
import com.smokingtracker.data.preferences.WidgetThemeMode
import com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric
import com.smokingtracker.ui.widget.WidgetCatalogType
import com.smokingtracker.widget.WidgetDataLoader
import com.smokingtracker.widget.WidgetDataSnapshot
import com.smokingtracker.widget.WidgetUpdateManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WidgetsUiState(
    val globalConfig: WidgetGlobalConfig = WidgetGlobalConfig(),
    val showResistButton: Boolean = true,
    val quickAddAction: QuickAddWidgetAction = QuickAddWidgetAction.LOG_SMOKE,
    val appMode: AppMode = AppMode.TRACKING,
    val colorPreset: ColorPreset = ColorPreset.SYSTEM,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val amoledTheme: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val snapshot: WidgetDataSnapshot = WidgetDataSnapshot(),
    val pinnedCounts: Map<WidgetCatalogType, Int> = emptyMap(),
)

class WidgetsViewModel(
    private val application: Application,
    private val widgetPreferences: WidgetPreferences,
    private val userPreferences: UserPreferences,
    private val themePreferences: ThemePreferences,
    private val widgetDataLoader: WidgetDataLoader,
    private val widgetUpdateManager: WidgetUpdateManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val snapshotFlow = MutableStateFlow(WidgetDataSnapshot())
    private val pinnedCountsFlow = MutableStateFlow<Map<WidgetCatalogType, Int>>(emptyMap())

    val uiState: StateFlow<WidgetsUiState> = combine(
        combine(
            widgetPreferences.globalConfig,
            userPreferences.widgetShowResistButton,
            userPreferences.quickAddWidgetAction,
            userPreferences.appMode,
        ) { global, showResist, quickAction, mode ->
            WidgetsPrefsPart(global, showResist, quickAction, mode)
        },
        combine(
            themePreferences.colorPreset,
            themePreferences.appTheme,
            themePreferences.amoledTheme,
            themePreferences.vibrationEnabled,
        ) { colorPreset, themePref, amoled, vibration ->
            WidgetsThemePart(colorPreset, themePref, amoled, vibration)
        },
        snapshotFlow,
        pinnedCountsFlow,
    ) { prefs, theme, snapshot, pinnedCounts ->
        WidgetsUiState(
            globalConfig = prefs.global,
            showResistButton = prefs.showResist,
            quickAddAction = prefs.quickAction,
            appMode = prefs.mode,
            colorPreset = theme.colorPreset,
            themePreference = theme.themePref,
            amoledTheme = theme.amoled,
            vibrationEnabled = theme.vibration,
            snapshot = snapshot,
            pinnedCounts = pinnedCounts,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WidgetsUiState(),
    )

    init {
        refreshLiveState()
    }

    fun refreshLiveState() {
        viewModelScope.launch(ioDispatcher) {
            val loaded = runCatching { widgetDataLoader.loadSnapshot(application) }
                .getOrDefault(WidgetDataSnapshot())
            snapshotFlow.value = loaded
            pinnedCountsFlow.value = queryPinnedCounts()
        }
    }

    private fun queryPinnedCounts(): Map<WidgetCatalogType, Int> {
        val manager = runCatching { AppWidgetManager.getInstance(application) }.getOrNull() ?: return emptyMap()
        return WidgetCatalogType.entries.associateWith { type ->
            runCatching {
                manager.getAppWidgetIds(ComponentName(application, type.providerClass)).size
            }.getOrDefault(0)
        }
    }

    fun setColorSource(source: WidgetColorSource) {
        updateAndBroadcast(forcePreviews = true) { widgetPreferences.setColorSource(source) }
    }

    fun setThemeMode(mode: WidgetThemeMode) {
        updateAndBroadcast(forcePreviews = true) { widgetPreferences.setThemeMode(mode) }
    }

    fun setBackgroundOpacity(opacityPercent: Int) {
        updateAndBroadcast(forcePreviews = true) { widgetPreferences.setBackgroundOpacity(opacityPercent) }
    }

    fun setShapeStyle(style: WidgetShapeStyle) {
        updateAndBroadcast(forcePreviews = true) { widgetPreferences.setShapeStyle(style) }
    }

    fun setShowResistButton(show: Boolean) {
        updateAndBroadcast(forcePreviews = true) { userPreferences.saveWidgetShowResistButton(show) }
    }

    fun setTimerShowSeconds(show: Boolean) {
        updateAndBroadcast { widgetPreferences.setTimerShowSeconds(show) }
    }

    fun setTimerSecondaryMetric(metric: WidgetTimerSecondaryMetric) {
        updateAndBroadcast { widgetPreferences.setTimerSecondaryMetric(metric) }
    }

    fun setQuickAddAction(action: QuickAddWidgetAction) {
        updateAndBroadcast(forcePreviews = true) { userPreferences.setQuickAddWidgetAction(action) }
    }

    fun setQuickAddShowCounter(show: Boolean) {
        updateAndBroadcast(forcePreviews = true) { widgetPreferences.setQuickAddShowCounter(show) }
    }

    fun setQuickAddShowLabel(show: Boolean) {
        updateAndBroadcast(forcePreviews = true) { widgetPreferences.setQuickAddShowLabel(show) }
    }

    fun setQuickAddFullShape(fullShape: Boolean) {
        updateAndBroadcast(forcePreviews = true) { widgetPreferences.setQuickAddFullShape(fullShape) }
    }

    fun setDailySummaryShowActions(show: Boolean) {
        updateAndBroadcast(forcePreviews = true) { widgetPreferences.setDailySummaryShowActions(show) }
    }

    fun setSavingsShowGoal(show: Boolean) {
        updateAndBroadcast(forcePreviews = true) { widgetPreferences.setSavingsShowGoal(show) }
    }

    private fun updateAndBroadcast(
        forcePreviews: Boolean = false,
        block: suspend () -> Unit,
    ) {
        viewModelScope.launch(ioDispatcher) {
            block()
            widgetUpdateManager.updateAllAsync(forceStaticWidgets = forcePreviews)
        }
    }

    private data class WidgetsPrefsPart(
        val global: WidgetGlobalConfig,
        val showResist: Boolean,
        val quickAction: QuickAddWidgetAction,
        val mode: AppMode,
    )

    private data class WidgetsThemePart(
        val colorPreset: ColorPreset,
        val themePref: ThemePreference,
        val amoled: Boolean,
        val vibration: Boolean,
    )
}
