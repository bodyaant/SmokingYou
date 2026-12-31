package com.smokingtracker.ui.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.smokingtracker.data.preferences.ColorPreset
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.data.preferences.FontPreset
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.data.preferences.ThemePreference
import com.smokingtracker.data.preferences.WidgetColorSource
import com.smokingtracker.data.preferences.WidgetGlobalConfig
import com.smokingtracker.data.preferences.WidgetInstanceConfig
import com.smokingtracker.data.preferences.WidgetShapeStyle
import com.smokingtracker.data.preferences.WidgetThemeMode
import com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric
import com.smokingtracker.widget.WidgetDataSnapshot

@Immutable
internal data class WidgetConfigureLoadedData(
    val globalConfig: WidgetGlobalConfig,
    val defaultShowResist: Boolean,
    val defaultQuickAction: QuickAddWidgetAction,
    val instanceOverride: WidgetInstanceConfig,
    val snapshot: WidgetDataSnapshot,
)

@Immutable
internal data class WidgetConfigureThemeState(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val colorPreset: ColorPreset = ColorPreset.SYSTEM,
    val amoledTheme: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val fontPreset: FontPreset = FontPreset.SYSTEM,
) {
    fun resolveUseDarkTheme(isSystemInDarkTheme: Boolean): Boolean = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme
    }
}

@Stable
internal class WidgetConfigureState(
    initialInstanceOverride: WidgetInstanceConfig = WidgetInstanceConfig(),
    initialDarkWallpaper: Boolean = false,
    initialUserModified: Boolean = false,
) {
    var loaded by mutableStateOf(false)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var userModified by mutableStateOf(initialUserModified)
        private set
    var globalConfig by mutableStateOf(WidgetGlobalConfig())
        private set
    var defaultShowResist by mutableStateOf(true)
        private set
    var defaultQuickAction by mutableStateOf(QuickAddWidgetAction.LOG_SMOKE)
        private set
    var instanceOverride by mutableStateOf(sanitizeInstanceOverride(initialInstanceOverride))
        private set
    var snapshot by mutableStateOf(WidgetDataSnapshot())
        private set
    var darkWallpaper by mutableStateOf(initialDarkWallpaper)
        private set

    val hasAnyOverride: Boolean
        get() = instanceOverride.hasAnyOverride()

    val canSave: Boolean
        get() = loaded && !isSaving

    val effectiveConfig: EffectiveWidgetConfig
        get() = EffectiveWidgetConfig.resolve(
            global = globalConfig,
            defaultShowResistButton = defaultShowResist,
            defaultQuickAddAction = defaultQuickAction,
            override = instanceOverride,
        )

    fun applyLoadedData(data: WidgetConfigureLoadedData) {
        globalConfig = data.globalConfig
        defaultShowResist = data.defaultShowResist
        defaultQuickAction = data.defaultQuickAction
        if (!userModified) {
            instanceOverride = sanitizeInstanceOverride(data.instanceOverride)
        }
        snapshot = data.snapshot
        loaded = true
    }

    fun toggleWallpaper() {
        darkWallpaper = !darkWallpaper
    }

    fun resetToGlobal() {
        if (!canSave) return
        userModified = true
        instanceOverride = WidgetInstanceConfig()
    }

    fun markSavingStarted(): Boolean {
        if (!canSave) return false
        isSaving = true
        return true
    }

    fun markSavingFinished() {
        isSaving = false
    }

    fun setColorSource(source: WidgetColorSource) {
        updateOverride { copy(colorSource = source.name) }
    }

    fun setThemeMode(mode: WidgetThemeMode) {
        updateOverride { copy(themeMode = mode.name) }
    }

    fun setBackgroundOpacity(opacityPercent: Int) {
        updateOverride { copy(backgroundOpacity = opacityPercent.coerceIn(0, 100)) }
    }

    fun setShapeStyle(style: WidgetShapeStyle) {
        updateOverride { copy(shapeStyle = style.name) }
    }

    fun setShowResistButton(show: Boolean) {
        updateOverride { copy(showResistButton = show) }
    }

    fun setTimerShowSeconds(show: Boolean) {
        updateOverride { copy(timerShowSeconds = show) }
    }

    fun setTimerSecondaryMetric(metric: WidgetTimerSecondaryMetric) {
        updateOverride { copy(timerSecondaryMetric = metric.name) }
    }

    fun setQuickAddAction(action: QuickAddWidgetAction) {
        updateOverride { copy(quickAddAction = action.name) }
    }

    fun setQuickAddShowCounter(show: Boolean) {
        updateOverride { copy(quickAddShowCounter = show) }
    }

    fun setQuickAddShowLabel(show: Boolean) {
        updateOverride { copy(quickAddShowLabel = show) }
    }

    fun setQuickAddFullShape(fullShape: Boolean) {
        updateOverride { copy(quickAddFullShape = fullShape) }
    }

    fun setDailySummaryShowActions(show: Boolean) {
        updateOverride { copy(dailySummaryShowActions = show) }
    }

    fun setSavingsShowGoal(show: Boolean) {
        updateOverride { copy(savingsShowGoal = show) }
    }

    private inline fun updateOverride(transform: WidgetInstanceConfig.() -> WidgetInstanceConfig) {
        if (!canSave) return
        userModified = true
        instanceOverride = sanitizeInstanceOverride(instanceOverride.transform())
    }

    companion object {
        private const val SAVED_LIST_SIZE = 15
        private const val NULL_INT_SENTINEL = -1
        private const val NULL_BOOL_SENTINEL = -1

        private fun encodeNullableBool(value: Boolean?): Int = when (value) {
            null -> NULL_BOOL_SENTINEL
            false -> 0
            true -> 1
        }

        private fun decodeNullableBool(value: Any?): Boolean? = when (value as? Int) {
            0 -> false
            1 -> true
            else -> null
        }

        private fun normalizeEnumName(raw: String?, validNames: Set<String>): String? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            return validNames.firstOrNull { it.equals(trimmed, ignoreCase = true) }
        }

        private val validColorSources = WidgetColorSource.entries.map { it.name }.toSet()
        private val validThemeModes = WidgetThemeMode.entries.map { it.name }.toSet()
        private val validShapeStyles = WidgetShapeStyle.entries.map { it.name }.toSet()
        private val validTimerMetrics = WidgetTimerSecondaryMetric.entries.map { it.name }.toSet()
        private val validQuickAddActions = QuickAddWidgetAction.entries.map { it.name }.toSet()

        fun sanitizeInstanceOverride(config: WidgetInstanceConfig): WidgetInstanceConfig =
            WidgetInstanceConfig(
                colorSource = normalizeEnumName(config.colorSource, validColorSources),
                themeMode = normalizeEnumName(config.themeMode, validThemeModes),
                backgroundOpacity = config.backgroundOpacity?.coerceIn(0, 100),
                shapeStyle = normalizeEnumName(config.shapeStyle, validShapeStyles),
                showResistButton = config.showResistButton,
                timerShowSeconds = config.timerShowSeconds,
                timerSecondaryMetric = normalizeEnumName(config.timerSecondaryMetric, validTimerMetrics),
                quickAddAction = normalizeEnumName(config.quickAddAction, validQuickAddActions),
                quickAddShowCounter = config.quickAddShowCounter,
                quickAddShowLabel = config.quickAddShowLabel,
                quickAddFullShape = config.quickAddFullShape,
                dailySummaryShowActions = config.dailySummaryShowActions,
                savingsShowGoal = config.savingsShowGoal,
            )

        val Saver: Saver<WidgetConfigureState, Any> = listSaver(
            save = { state ->
                val ov = state.instanceOverride
                listOf(
                    state.darkWallpaper,
                    state.userModified,
                    ov.colorSource.orEmpty(),
                    ov.themeMode.orEmpty(),
                    ov.backgroundOpacity ?: NULL_INT_SENTINEL,
                    ov.shapeStyle.orEmpty(),
                    encodeNullableBool(ov.showResistButton),
                    encodeNullableBool(ov.timerShowSeconds),
                    ov.timerSecondaryMetric.orEmpty(),
                    ov.quickAddAction.orEmpty(),
                    encodeNullableBool(ov.quickAddShowCounter),
                    encodeNullableBool(ov.quickAddShowLabel),
                    encodeNullableBool(ov.quickAddFullShape),
                    encodeNullableBool(ov.dailySummaryShowActions),
                    encodeNullableBool(ov.savingsShowGoal),
                )
            },
            restore = { saved ->
                if (saved.size < SAVED_LIST_SIZE) {
                    WidgetConfigureState()
                } else {
                    val darkWallpaper = (saved[0] as? Boolean) ?: false
                    val userModified = (saved[1] as? Boolean) ?: false
                    val rawOpacity = (saved[4] as? Int) ?: NULL_INT_SENTINEL
                    val restoredOverride = WidgetInstanceConfig(
                        colorSource = (saved[2] as? String)?.ifEmpty { null },
                        themeMode = (saved[3] as? String)?.ifEmpty { null },
                        backgroundOpacity = rawOpacity.takeIf { it != NULL_INT_SENTINEL },
                        shapeStyle = (saved[5] as? String)?.ifEmpty { null },
                        showResistButton = decodeNullableBool(saved[6]),
                        timerShowSeconds = decodeNullableBool(saved[7]),
                        timerSecondaryMetric = (saved[8] as? String)?.ifEmpty { null },
                        quickAddAction = (saved[9] as? String)?.ifEmpty { null },
                        quickAddShowCounter = decodeNullableBool(saved[10]),
                        quickAddShowLabel = decodeNullableBool(saved[11]),
                        quickAddFullShape = decodeNullableBool(saved[12]),
                        dailySummaryShowActions = decodeNullableBool(saved[13]),
                        savingsShowGoal = decodeNullableBool(saved[14]),
                    )
                    WidgetConfigureState(
                        initialInstanceOverride = restoredOverride,
                        initialDarkWallpaper = darkWallpaper,
                        initialUserModified = userModified,
                    )
                }
            },
        )
    }
}

@Composable
internal fun rememberWidgetConfigureState(
    initialDarkWallpaper: Boolean,
): WidgetConfigureState = rememberSaveable(saver = WidgetConfigureState.Saver) {
    WidgetConfigureState(initialDarkWallpaper = initialDarkWallpaper)
}
