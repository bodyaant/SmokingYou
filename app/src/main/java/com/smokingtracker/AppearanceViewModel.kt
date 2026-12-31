package com.smokingtracker

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.AppIconPreset
import com.smokingtracker.data.ColorPreset
import com.smokingtracker.data.FontPreset
import com.smokingtracker.data.ThemePreference
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.ui.theme.VariableFontFactory
import com.smokingtracker.widget.WidgetUpdateManager
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@OptIn(FlowPreview::class)
class AppearanceViewModel(
    private val themePreferences: ThemePreferences,
    private val userPreferences: UserPreferences,
    private val appMetaPreferences: AppMetaPreferences,
    private val achievementsCoordinator: AchievementsCoordinator,
    private val appIconManager: AppIconManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val applicationScope: CoroutineScope? = null,
    private val widgetUpdateManager: WidgetUpdateManager? = null
) : ViewModel() {

    private val iconMutex = Mutex()
    private val fontAxesEpoch = AtomicInteger(0)

    private val pendingFontWeight = MutableStateFlow<Int?>(null)
    private val pendingFontWidth = MutableStateFlow<Float?>(null)
    private val pendingFontRoundness = MutableStateFlow<Float?>(null)

    private val fontWeightWriteRequests = MutableSharedFlow<Pair<Int, Int>>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    private val fontWidthWriteRequests = MutableSharedFlow<Pair<Int, Float>>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    private val fontRoundnessWriteRequests = MutableSharedFlow<Pair<Int, Float>>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    val themePreference: StateFlow<ThemePreference> = themePreferences.appTheme.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ThemePreference.SYSTEM
    )

    val fontPreset: StateFlow<FontPreset> = themePreferences.fontPreset.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FontPreset.SYSTEM
    )

    val amoledTheme: StateFlow<Boolean> = themePreferences.amoledTheme.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val expressiveNavBar: StateFlow<Boolean> = themePreferences.expressiveNavBar.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val seasonalDecorEnabled: StateFlow<Boolean> = themePreferences.seasonalDecorEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val vibrationEnabled: StateFlow<Boolean> = themePreferences.vibrationEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val showTimerMilestone: StateFlow<Boolean> = userPreferences.showTimerMilestone.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val colorPreset: StateFlow<ColorPreset> = themePreferences.colorPreset.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ColorPreset.SYSTEM
    )

    val appIcon: StateFlow<AppIconPreset> = themePreferences.appIcon.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppIconPreset.DEFAULT
    )

    val useCustomVariableFont: StateFlow<Boolean> = themePreferences.useCustomVariableFont.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val customFontWeight: StateFlow<Int> = combine(
        themePreferences.customFontWeight,
        pendingFontWeight
    ) { saved, pending ->
        pending ?: saved
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DEFAULT_FONT_WEIGHT
        )

    val customFontWidth: StateFlow<Float> = combine(
        themePreferences.customFontWidth,
        pendingFontWidth
    ) { saved, pending ->
        pending ?: saved
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DEFAULT_FONT_WIDTH
        )

    val customFontRoundness: StateFlow<Float> = combine(
        themePreferences.customFontRoundness,
        pendingFontRoundness
    ) { saved, pending ->
        pending ?: saved
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DEFAULT_FONT_ROUNDNESS
        )

    init {
        safeLaunch(ioDispatcher) {
            fontWeightWriteRequests
                .debounce(FONT_SLIDER_DEBOUNCE_MS)
                .distinctUntilChanged()
                .collect { (epoch, weight) ->
                    if (fontAxesEpoch.get() != epoch) return@collect
                    themePreferences.saveCustomFontWeight(weight)
                    if (fontAxesEpoch.get() == epoch && pendingFontWeight.value == weight) {
                        pendingFontWeight.value = null
                    }
                }
        }
        safeLaunch(ioDispatcher) {
            fontWidthWriteRequests
                .debounce(FONT_SLIDER_DEBOUNCE_MS)
                .distinctUntilChanged()
                .collect { (epoch, width) ->
                    if (fontAxesEpoch.get() != epoch) return@collect
                    themePreferences.saveCustomFontWidth(width)
                    if (fontAxesEpoch.get() == epoch && pendingFontWidth.value == width) {
                        pendingFontWidth.value = null
                    }
                }
        }
        safeLaunch(ioDispatcher) {
            fontRoundnessWriteRequests
                .debounce(FONT_SLIDER_DEBOUNCE_MS)
                .distinctUntilChanged()
                .collect { (epoch, roundness) ->
                    if (fontAxesEpoch.get() != epoch) return@collect
                    themePreferences.saveCustomFontRoundness(roundness)
                    if (fontAxesEpoch.get() == epoch && pendingFontRoundness.value == roundness) {
                        pendingFontRoundness.value = null
                    }
                }
        }
    }

    private fun safeLaunch(
        dispatcher: CoroutineDispatcher = ioDispatcher,
        block: suspend CoroutineScope.() -> Unit
    ): Job = viewModelScope.launch(dispatcher) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error in AppearanceViewModel coroutine", e)
        }
    }

    fun updateThemePreference(theme: ThemePreference) {
        safeLaunch(ioDispatcher) {
            val currentTheme = themePreferences.appTheme.first()
            if (currentTheme == theme) return@safeLaunch
            themePreferences.saveThemePreference(theme)
            appMetaPreferences.recordThemeOrLangChange()
            achievementsCoordinator.checkAndUpdateSuspend()
            widgetUpdateManager?.updateAllAsync(forceStaticWidgets = true)
        }
    }

    fun updateAmoledTheme(enabled: Boolean) {
        safeLaunch(ioDispatcher) {
            themePreferences.saveAmoledTheme(enabled)
            widgetUpdateManager?.updateAllAsync(forceStaticWidgets = true)
        }
    }

    fun updateExpressiveNavBar(enabled: Boolean) {
        safeLaunch(ioDispatcher) {
            themePreferences.saveExpressiveNavBar(enabled)
        }
    }

    fun updateSeasonalDecorEnabled(enabled: Boolean) {
        safeLaunch(ioDispatcher) {
            themePreferences.saveSeasonalDecorEnabled(enabled)
        }
    }

    fun updateVibrationEnabled(enabled: Boolean) {
        safeLaunch(ioDispatcher) {
            themePreferences.saveVibrationEnabled(enabled)
        }
    }

    fun setShowTimerMilestone(enabled: Boolean) {
        safeLaunch(ioDispatcher) {
            userPreferences.setShowTimerMilestone(enabled)
        }
    }

    fun updateColorPreset(preset: ColorPreset) {
        safeLaunch(ioDispatcher) {
            themePreferences.saveColorPreset(preset)
            widgetUpdateManager?.updateAllAsync(forceStaticWidgets = true)
        }
    }

    fun updateAppIcon(preset: AppIconPreset) {
        safeLaunch(ioDispatcher) {
            iconMutex.withLock {
                val currentIcon = themePreferences.appIcon.first()
                if (currentIcon == preset) return@withLock
                themePreferences.saveAppIcon(preset)
                appIconManager.applyIcon(preset)
                widgetUpdateManager?.updateAllAsync(forceStaticWidgets = true)
            }
        }
    }

    fun updateFontPreset(preset: FontPreset) {
        safeLaunch(ioDispatcher) {
            themePreferences.saveFontPreset(preset)
        }
    }

    fun selectBuiltInFontPreset(preset: FontPreset) {
        safeLaunch(ioDispatcher) {
            themePreferences.selectBuiltInFontPreset(preset)
        }
    }

    fun updateUseCustomVariableFont(enabled: Boolean) {
        safeLaunch(ioDispatcher) {
            if (enabled) {
                val activePreset = themePreferences.fontPreset.first()
                val seed = VariableFontFactory.defaultCustomAxesFor(activePreset)
                themePreferences.enableCustomVariableFontWithSeed(
                    seedWeight = seed.weight,
                    seedWidth = seed.width,
                    seedRoundness = seed.roundness
                )
            } else {
                themePreferences.saveUseCustomVariableFont(false)
            }
        }
    }

    fun resetCustomFontToPreset(basePreset: FontPreset = fontPreset.value) {
        val epoch = fontAxesEpoch.incrementAndGet()
        val seed = VariableFontFactory.defaultCustomAxesFor(basePreset)
        pendingFontWeight.value = seed.weight
        pendingFontWidth.value = seed.width
        pendingFontRoundness.value = seed.roundness
        safeLaunch(ioDispatcher) {
            themePreferences.saveCustomFontAxes(
                weight = seed.weight,
                width = seed.width,
                roundness = seed.roundness
            )
            if (fontAxesEpoch.get() == epoch) {
                if (pendingFontWeight.value == seed.weight) pendingFontWeight.value = null
                if (pendingFontWidth.value == seed.width) pendingFontWidth.value = null
                if (pendingFontRoundness.value == seed.roundness) pendingFontRoundness.value = null
            }
        }
    }

    fun updateCustomFontWeight(weight: Int) {
        val epoch = fontAxesEpoch.get()
        val safeWeight = weight.coerceIn(MIN_FONT_WEIGHT, MAX_FONT_WEIGHT)
        pendingFontWeight.value = safeWeight
        fontWeightWriteRequests.tryEmit(epoch to safeWeight)
    }

    fun updateCustomFontWidth(width: Float) {
        if (!width.isFinite()) return
        val epoch = fontAxesEpoch.get()
        val safeWidth = width.coerceIn(MIN_FONT_WIDTH, MAX_FONT_WIDTH)
        pendingFontWidth.value = safeWidth
        fontWidthWriteRequests.tryEmit(epoch to safeWidth)
    }

    fun updateCustomFontRoundness(roundness: Float) {
        if (!roundness.isFinite()) return
        val epoch = fontAxesEpoch.get()
        val safeRoundness = roundness.coerceIn(MIN_FONT_ROUNDNESS, MAX_FONT_ROUNDNESS)
        pendingFontRoundness.value = safeRoundness
        fontRoundnessWriteRequests.tryEmit(epoch to safeRoundness)
    }

    fun markSupportEngaged() {
        viewModelScope.launch(ioDispatcher) {
            try {
                appMetaPreferences.optOutSupportPrompt()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to persist support opt-out", e)
            }
        }
    }

    override fun onCleared() {
        val weight = pendingFontWeight.value
        val width = pendingFontWidth.value
        val roundness = pendingFontRoundness.value
        if (weight != null || width != null || roundness != null) {
            val scope = applicationScope ?: CoroutineScope(SupervisorJob() + ioDispatcher)
            scope.launch(ioDispatcher) {
                try {
                    if (weight != null) themePreferences.saveCustomFontWeight(weight)
                    if (width != null) themePreferences.saveCustomFontWidth(width)
                    if (roundness != null) themePreferences.saveCustomFontRoundness(roundness)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to flush pending custom font axes onCleared", e)
                }
            }
        }
    }

    companion object {
        private const val TAG = "AppearanceViewModel"
        private const val FONT_SLIDER_DEBOUNCE_MS = 200L
        const val DEFAULT_FONT_WEIGHT = 500
        const val DEFAULT_FONT_WIDTH = 100f
        const val DEFAULT_FONT_ROUNDNESS = 0f
        private const val MIN_FONT_WEIGHT = 100
        private const val MAX_FONT_WEIGHT = 1000
        private const val MIN_FONT_WIDTH = 50f
        private const val MAX_FONT_WIDTH = 150f
        private const val MIN_FONT_ROUNDNESS = 0f
        private const val MAX_FONT_ROUNDNESS = 100f
    }
}
