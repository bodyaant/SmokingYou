package com.smokingtracker

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.AppMode
import com.smokingtracker.data.ColorPreset
import com.smokingtracker.data.FontPreset
import com.smokingtracker.data.QuickAddWidgetAction
import com.smokingtracker.data.ThemePreference
import com.smokingtracker.data.manager.GitHubUpdateManager
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.domain.statistics.SmokeFreeAnchorResolver
import com.smokingtracker.widget.WidgetLaunchAction
import com.smokingtracker.widget.WidgetUpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

data class MainUiState(
    val isRegistered: Boolean? = null,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val fontPreset: FontPreset = FontPreset.SYSTEM,
    val amoledTheme: Boolean = false,
    val expressiveNavBar: Boolean = false,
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
    private val userPreferences: UserPreferences,
    private val updateManager: GitHubUpdateManager,
    private val achievementsCoordinator: AchievementsCoordinator,
    private val widgetUpdateManager: WidgetUpdateManager? = null,
    private val achievementsManager: AchievementsManager = AchievementsManager(),
    private val backupManager: BackupManager? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    private val registerMutex = Mutex()
    private val lastRegisterTimestampNs = AtomicLong(0L)

    private val _onboardingRestoreState = MutableStateFlow<BackupRestoreUiState>(BackupRestoreUiState.Idle)
    val onboardingRestoreState: StateFlow<BackupRestoreUiState> = _onboardingRestoreState.asStateFlow()

    private val _openAchievementsEvent = MutableStateFlow(false)
    val openAchievementsEvent: StateFlow<Boolean> = _openAchievementsEvent.asStateFlow()

    fun requestOpenAchievements() {
        _openAchievementsEvent.value = true
    }

    fun consumeOpenAchievementsEvent() {
        _openAchievementsEvent.value = false
    }

    private val _pendingWidgetLaunchAction = MutableStateFlow<WidgetLaunchAction?>(null)
    val pendingWidgetLaunchAction: StateFlow<WidgetLaunchAction?> = _pendingWidgetLaunchAction.asStateFlow()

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
        appMetaPreferences.checkUpdatesOnStart
    ) { base, custom, expressiveNavBar, checkUpdates ->
        MainUiState(
            isRegistered = base.isRegistered,
            themePreference = base.themePreference,
            fontPreset = base.fontPreset,
            amoledTheme = base.amoledTheme,
            expressiveNavBar = expressiveNavBar,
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
        val nowNs = System.nanoTime()
        val prevNs = lastRegisterTimestampNs.get()
        if (prevNs != 0L && (nowNs - prevNs) in 0L until REGISTER_DEBOUNCE_NS) {
            onFinished(false)
            return
        }
        if (!lastRegisterTimestampNs.compareAndSet(prevNs, nowNs)) {
            onFinished(false)
            return
        }

        safeLaunch(ioDispatcher) {
            var committedResult = false
            try {
                registerMutex.withLock {
                    if (appMetaPreferences.isRegistered.first()) {
                        committedResult = true
                        return@withLock
                    }
                    val now = System.currentTimeMillis()
                    val validQuit = if (appMode == AppMode.SMOKE_FREE) {
                        quitDateMillis.takeIf { it in 1L..now } ?: now
                    } else {
                        0L
                    }
                    val safeLimit = if (appMode == AppMode.TRACKING) dailyLimit.coerceAtLeast(0) else 0

                    val committed = appMetaPreferences.completeOnboardingAtomically(
                        nowMillis = now,
                        userPreferences = userPreferences,
                        appMode = appMode,
                        quitDateMillis = validQuit,
                        dailyLimit = safeLimit,
                        taperingPlanEnabled = taperingPlanEnabled,
                        taperingIntervalDays = taperingIntervalDays,
                        packPrice = packPrice,
                        packSize = packSize,
                        currency = currency,
                        baselineStartDate = baselineStartDate,
                        baselineDailyAvg = baselineDailyAvg,
                        resolveInitialAchievements = { launches ->
                            val sortedLaunches = launches.sorted()
                            val elapsed = SmokeFreeAnchorResolver.resolveElapsedSmokeFreeMillis(
                                appMode = appMode,
                                quitDateMillis = validQuit,
                                lastSmokedTimestamp = null,
                                firstAppLaunchMillis = sortedLaunches.firstOrNull(),
                                nowMillis = now
                            )
                            val ctx = AchievementContext(
                                timeWithoutSmoking = elapsed,
                                entries = emptyList(),
                                launches = sortedLaunches,
                                dailyLimit = safeLimit,
                                nowMillis = now,
                                appMode = appMode,
                                quitDateMillis = validQuit,
                                useLaunchFallbackWhenEmpty = false
                            )
                            val unlocked = achievementsManager.calculateUnlockedAchievements(ctx)
                            val dates = unlocked.associateWith { achievementId ->
                                achievementsManager.estimateHistoricalUnlockTimestamp(
                                    achievementId = achievementId,
                                    entries = emptyList(),
                                    launches = sortedLaunches,
                                    dailyLimit = safeLimit,
                                    nowMillis = now,
                                    appMode = appMode,
                                    quitDateMillis = validQuit,
                                    useLaunchFallbackWhenEmpty = false
                                ) ?: now
                            }
                            unlocked to dates
                        }
                    )
                    committedResult = committed
                    if (committed) {
                        achievementsCoordinator.checkAndUpdateSuspend(suppressAlerts = true)
                        widgetUpdateManager?.updateAllAsync(forceStaticWidgets = true)
                    }
                }
            } finally {
                withContext(mainDispatcher) {
                    onFinished(committedResult)
                }
            }
        }
    }

    fun resetOnboardingRestoreState() {
        _onboardingRestoreState.value = BackupRestoreUiState.Idle
    }

    fun restoreBackupFromOnboarding(
        uri: Uri,
        onSuccess: () -> Unit = {},
        onError: () -> Unit = {}
    ) {
        val manager = backupManager
        if (manager == null) {
            _onboardingRestoreState.value = BackupRestoreUiState.Error(null)
            onError()
            return
        }
        viewModelScope.launch(ioDispatcher) {
            if (!registerMutex.tryLock()) {
                Log.w(TAG, "Onboarding registration or restore already in progress")
                withContext(mainDispatcher) {
                    onError()
                }
                return@launch
            }
            _onboardingRestoreState.value = BackupRestoreUiState.Loading
            try {
                manager.restore(uri)
                _onboardingRestoreState.value = BackupRestoreUiState.Done
                withContext(mainDispatcher) {
                    onSuccess()
                }
            } catch (e: CancellationException) {
                _onboardingRestoreState.value = BackupRestoreUiState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Onboarding restore failed for uri=$uri", e)
                val errorMessage = e.localizedMessage ?: e.message
                _onboardingRestoreState.value = BackupRestoreUiState.Error(errorMessage)
                withContext(mainDispatcher) {
                    onError()
                }
            } finally {
                registerMutex.unlock()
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
        private const val REGISTER_DEBOUNCE_NS = 750_000_000L
    }
}
