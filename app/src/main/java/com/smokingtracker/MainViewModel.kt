package com.smokingtracker

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.AppMode
import com.smokingtracker.data.ColorPreset
import com.smokingtracker.data.FontPreset
import com.smokingtracker.data.ThemePreference
import com.smokingtracker.data.manager.GitHubUpdateManager
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.domain.onboarding.OnboardingCoordinator
import com.smokingtracker.domain.onboarding.OnboardingRegistrationParams
import com.smokingtracker.domain.onboarding.OnboardingRestoreOutcome
import com.smokingtracker.domain.support.ProactiveSupportCoordinator
import com.smokingtracker.widget.WidgetLaunchAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

typealias ProactiveSupportPromptState = com.smokingtracker.domain.support.ProactiveSupportPromptState

data class MainUiState(
    val isRegistered: Boolean? = null,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val fontPreset: FontPreset = FontPreset.SYSTEM,
    val amoledTheme: Boolean = false,
    val expressiveNavBar: Boolean = false,
    val seasonalDecorEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val colorPreset: ColorPreset = ColorPreset.SYSTEM,
    val useCustomVariableFont: Boolean = false,
    val customFontWeight: Int = 500,
    val customFontWidth: Float = 100f,
    val customFontRoundness: Float = 0f,
    val checkUpdatesOnStart: Boolean = false
)

class MainViewModel(
    private val themePreferences: ThemePreferences,
    private val appMetaPreferences: AppMetaPreferences,
    private val updateManager: GitHubUpdateManager,
    private val achievementsCoordinator: AchievementsCoordinator,
    private val onboardingCoordinator: OnboardingCoordinator,
    private val proactiveSupportCoordinator: ProactiveSupportCoordinator,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    val onboardingRestoreState: StateFlow<BackupRestoreUiState> = onboardingCoordinator.restoreState

    private val _pendingPostRestoreNotificationPrompt = MutableStateFlow(false)
    val pendingPostRestoreNotificationPrompt: StateFlow<Boolean> = _pendingPostRestoreNotificationPrompt.asStateFlow()

    private val _pendingWidgetLaunchAction = MutableStateFlow<WidgetLaunchAction?>(null)
    val pendingWidgetLaunchAction: StateFlow<WidgetLaunchAction?> = _pendingWidgetLaunchAction.asStateFlow()

    val proactiveSupportPrompt: StateFlow<ProactiveSupportPromptState?> = proactiveSupportCoordinator.prompt

    fun requestWidgetLaunchAction(action: WidgetLaunchAction) {
        _pendingWidgetLaunchAction.value = action
    }

    fun consumeWidgetLaunchAction() {
        _pendingWidgetLaunchAction.value = null
    }

    val checkUpdatesOnStart: StateFlow<Boolean> = appMetaPreferences.checkUpdatesOnStart.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val updateCheckState: StateFlow<UpdateCheckState> = updateManager.updateCheckState

    val uiState: StateFlow<MainUiState> = combine(
        combine(
            appMetaPreferences.isRegistered,
            themePreferences.appTheme,
            themePreferences.fontPreset,
            themePreferences.amoledTheme,
            themePreferences.vibrationEnabled
        ) { isReg, theme, font, amoled, vibration ->
            MainThemeBasePart(
                isRegistered = isReg,
                themePreference = theme,
                fontPreset = font,
                amoledTheme = amoled,
                vibrationEnabled = vibration
            )
        },
        combine(
            themePreferences.colorPreset,
            themePreferences.useCustomVariableFont,
            themePreferences.customFontWeight,
            themePreferences.customFontWidth,
            themePreferences.customFontRoundness
        ) { color, useCustom, weight, width, roundness ->
            MainFontCustomPart(
                colorPreset = color,
                useCustomVariableFont = useCustom,
                customFontWeight = weight,
                customFontWidth = width,
                customFontRoundness = roundness
            )
        },
        themePreferences.expressiveNavBar,
        themePreferences.seasonalDecorEnabled,
        appMetaPreferences.checkUpdatesOnStart
    ) { base, custom, expressiveNavBar, seasonalDecorEnabled, checkUpdates ->
        MainUiState(
            isRegistered = base.isRegistered,
            themePreference = base.themePreference,
            fontPreset = base.fontPreset,
            amoledTheme = base.amoledTheme,
            expressiveNavBar = expressiveNavBar,
            seasonalDecorEnabled = seasonalDecorEnabled,
            vibrationEnabled = base.vibrationEnabled,
            colorPreset = custom.colorPreset,
            useCustomVariableFont = custom.useCustomVariableFont,
            customFontWeight = custom.customFontWeight,
            customFontWidth = custom.customFontWidth,
            customFontRoundness = custom.customFontRoundness,
            checkUpdatesOnStart = checkUpdates
        )
    }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = MainUiState()
        )

    init {
        safeLaunch(ioDispatcher) {
            val now = System.currentTimeMillis()
            val snapshot = appMetaPreferences.getAchievementMetaSnapshot()
            val today = toLocalDate(now)
            val alreadyLoggedToday = snapshot.appLaunchDates.any { launchTs ->
                toLocalDate(launchTs) == today
            }

            if (!alreadyLoggedToday) {
                appMetaPreferences.recordAppLaunch(now)
            }
            if (snapshot.isRegistered) {
                achievementsCoordinator.checkAndUpdateSuspend()
            }
        }
    }

    fun registerUser(
        appMode: AppMode = AppMode.TRACKING,
        quitDateMillis: Long = 0L,
        dailyLimit: Int = 0,
        taperingPlanEnabled: Boolean = false,
        taperingIntervalDays: Int = UserPreferences.DEFAULT_TAPERING_INTERVAL_DAYS,
        packPrice: Float? = null,
        packSize: Int? = null,
        currency: String? = null,
        baselineStartDate: Long? = null,
        baselineDailyAvg: Int? = null,
        onFinished: (Boolean) -> Unit = {}
    ) {
        if (!onboardingCoordinator.tryAcquireRegisterDebounce()) {
            onFinished(false)
            return
        }

        val params = OnboardingRegistrationParams(
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            dailyLimit = dailyLimit,
            taperingPlanEnabled = taperingPlanEnabled,
            taperingIntervalDays = taperingIntervalDays,
            packPrice = packPrice,
            packSize = packSize,
            currency = currency,
            baselineStartDate = baselineStartDate,
            baselineDailyAvg = baselineDailyAvg,
        )
        safeLaunch(ioDispatcher) {
            var committedResult = false
            try {
                committedResult = onboardingCoordinator.registerUser(params)
            } finally {
                withContext(mainDispatcher) {
                    onFinished(committedResult)
                }
            }
        }
    }

    fun resetOnboardingRestoreState() {
        onboardingCoordinator.resetRestoreState()
    }

    fun dismissPostRestoreNotificationPrompt() {
        _pendingPostRestoreNotificationPrompt.value = false
    }

    fun restoreBackupFromOnboarding(
        uri: Uri,
        onSuccess: () -> Unit = {},
        onError: () -> Unit = {}
    ) {
        if (!onboardingCoordinator.canRestoreBackup) {
            onboardingCoordinator.markBackupUnavailable()
            onError()
            return
        }
        viewModelScope.launch(ioDispatcher) {
            when (val outcome = onboardingCoordinator.restoreBackup(uri)) {
                is OnboardingRestoreOutcome.Succeeded -> {
                    if (outcome.needsNotificationPermission) {
                        _pendingPostRestoreNotificationPrompt.value = true
                    }
                    withContext(mainDispatcher) {
                        onSuccess()
                    }
                }
                OnboardingRestoreOutcome.Busy,
                OnboardingRestoreOutcome.Failed -> {
                    withContext(mainDispatcher) {
                        onError()
                    }
                }
            }
        }
    }

    fun checkForUpdates(isManual: Boolean) {
        safeLaunch(ioDispatcher) {
            updateManager.checkForUpdatesWithState(isManual)
        }
    }

    fun resetUpdateCheckState() {
        updateManager.resetUpdateCheckState()
    }

    fun evaluateProactiveSupportPromptIfNeeded() {
        if (!proactiveSupportCoordinator.tryMarkEvaluatedThisSession()) return
        safeLaunch(ioDispatcher) {
            proactiveSupportCoordinator.evaluate()
        }
    }

    fun snoozeSupportPrompt() {
        proactiveSupportCoordinator.dismissPrompt()
        safeLaunch(ioDispatcher) {
            proactiveSupportCoordinator.persistSnooze()
        }
    }

    fun optOutSupportPrompt() {
        proactiveSupportCoordinator.dismissPrompt()
        safeLaunch(ioDispatcher) {
            proactiveSupportCoordinator.persistOptOut()
        }
    }

    private fun safeLaunch(
        dispatcher: CoroutineDispatcher = ioDispatcher,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch(dispatcher) {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error in MainViewModel coroutine", e)
            }
        }
    }

    private data class MainThemeBasePart(
        val isRegistered: Boolean,
        val themePreference: ThemePreference,
        val fontPreset: FontPreset,
        val amoledTheme: Boolean,
        val vibrationEnabled: Boolean
    )

    private data class MainFontCustomPart(
        val colorPreset: ColorPreset,
        val useCustomVariableFont: Boolean,
        val customFontWeight: Int,
        val customFontWidth: Float,
        val customFontRoundness: Float
    )

    companion object {
        private const val TAG = "MainViewModel"
    }
}
