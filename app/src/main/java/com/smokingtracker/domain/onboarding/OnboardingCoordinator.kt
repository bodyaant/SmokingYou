package com.smokingtracker.domain.onboarding

import android.net.Uri
import android.util.Log
import com.smokingtracker.AchievementContext
import com.smokingtracker.AchievementsCoordinator
import com.smokingtracker.AchievementsManager
import com.smokingtracker.BackupManager
import com.smokingtracker.BackupRestoreUiState
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.domain.statistics.SmokeFreeAnchorResolver
import com.smokingtracker.widget.WidgetUpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicLong

data class OnboardingRegistrationParams(
    val appMode: AppMode = AppMode.TRACKING,
    val quitDateMillis: Long = 0L,
    val dailyLimit: Int = 0,
    val taperingPlanEnabled: Boolean = false,
    val taperingIntervalDays: Int = UserPreferences.DEFAULT_TAPERING_INTERVAL_DAYS,
    val packPrice: Float? = null,
    val packSize: Int? = null,
    val currency: String? = null,
    val baselineStartDate: Long? = null,
    val baselineDailyAvg: Int? = null,
)

sealed interface OnboardingRestoreOutcome {
    data class Succeeded(val needsNotificationPermission: Boolean) : OnboardingRestoreOutcome
    data object Busy : OnboardingRestoreOutcome
    data object Failed : OnboardingRestoreOutcome
}

class OnboardingCoordinator(
    private val appMetaPreferences: AppMetaPreferences,
    private val userPreferences: UserPreferences,
    private val achievementsCoordinator: AchievementsCoordinator,
    private val widgetUpdateManager: WidgetUpdateManager? = null,
    private val achievementsManager: AchievementsManager = AchievementsManager(),
    private val backupManager: BackupManager? = null,
) {
    private val registerMutex = Mutex()
    private val lastRegisterTimestampNs = AtomicLong(0L)

    private val _restoreState = MutableStateFlow<BackupRestoreUiState>(BackupRestoreUiState.Idle)
    val restoreState: StateFlow<BackupRestoreUiState> = _restoreState.asStateFlow()

    val canRestoreBackup: Boolean
        get() = backupManager != null

    fun tryAcquireRegisterDebounce(nowNs: Long = System.nanoTime()): Boolean {
        val prevNs = lastRegisterTimestampNs.get()
        if (isDebounced(prevNs, nowNs)) {
            return false
        }
        return lastRegisterTimestampNs.compareAndSet(prevNs, nowNs)
    }

    suspend fun registerUser(
        params: OnboardingRegistrationParams,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        return registerMutex.withLock {
            if (appMetaPreferences.isRegistered.first()) {
                return@withLock true
            }
            val validQuit = sanitizeQuitDate(params.appMode, params.quitDateMillis, nowMillis)
            val safeLimit = sanitizeDailyLimit(params.appMode, params.dailyLimit)

            val committed = appMetaPreferences.completeOnboardingAtomically(
                nowMillis = nowMillis,
                userPreferences = userPreferences,
                appMode = params.appMode,
                quitDateMillis = validQuit,
                dailyLimit = safeLimit,
                taperingPlanEnabled = params.taperingPlanEnabled,
                taperingIntervalDays = params.taperingIntervalDays,
                packPrice = params.packPrice,
                packSize = params.packSize,
                currency = params.currency,
                baselineStartDate = params.baselineStartDate,
                baselineDailyAvg = params.baselineDailyAvg,
                resolveInitialAchievements = { launches ->
                    resolveInitialAchievements(
                        achievementsManager = achievementsManager,
                        launches = launches,
                        appMode = params.appMode,
                        validQuit = validQuit,
                        safeLimit = safeLimit,
                        nowMillis = nowMillis,
                    )
                },
            )
            if (committed) {
                achievementsCoordinator.checkAndUpdateSuspend(suppressAlerts = true)
                widgetUpdateManager?.updateAllAsync(forceStaticWidgets = true)
            }
            committed
        }
    }

    fun resetRestoreState() {
        _restoreState.value = BackupRestoreUiState.Idle
    }

    fun markBackupUnavailable() {
        _restoreState.value = BackupRestoreUiState.Error(null)
    }

    suspend fun restoreBackup(uri: Uri): OnboardingRestoreOutcome {
        val manager = backupManager ?: run {
            _restoreState.value = BackupRestoreUiState.Error(null)
            return OnboardingRestoreOutcome.Failed
        }
        if (!registerMutex.tryLock()) {
            Log.w(TAG, "Onboarding registration or restore already in progress")
            return OnboardingRestoreOutcome.Busy
        }
        _restoreState.value = BackupRestoreUiState.Loading
        return try {
            val result = manager.restore(uri)
            _restoreState.value = BackupRestoreUiState.Done(
                requiresActivityRecreate = result.requiresActivityRecreate,
                needsNotificationPermission = result.needsNotificationPermission,
            )
            OnboardingRestoreOutcome.Succeeded(
                needsNotificationPermission = result.needsNotificationPermission,
            )
        } catch (e: CancellationException) {
            _restoreState.value = BackupRestoreUiState.Idle
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Onboarding restore failed for uri=$uri", e)
            val errorMessage = e.localizedMessage ?: e.message
            _restoreState.value = BackupRestoreUiState.Error(errorMessage)
            OnboardingRestoreOutcome.Failed
        } finally {
            registerMutex.unlock()
        }
    }

    companion object {
        internal const val REGISTER_DEBOUNCE_NS = 750_000_000L
        private const val TAG = "OnboardingCoordinator"

        fun isDebounced(prevTimestampNs: Long, nowTimestampNs: Long): Boolean =
            prevTimestampNs != 0L && (nowTimestampNs - prevTimestampNs) in 0L until REGISTER_DEBOUNCE_NS

        fun sanitizeQuitDate(appMode: AppMode, quitDateMillis: Long, nowMillis: Long): Long =
            if (appMode == AppMode.SMOKE_FREE) {
                quitDateMillis.takeIf { it in 1L..nowMillis } ?: nowMillis
            } else {
                0L
            }

        fun sanitizeDailyLimit(appMode: AppMode, dailyLimit: Int): Int =
            if (appMode == AppMode.TRACKING) dailyLimit.coerceAtLeast(0) else 0

        fun resolveInitialAchievements(
            achievementsManager: AchievementsManager,
            launches: List<Long>,
            appMode: AppMode,
            validQuit: Long,
            safeLimit: Int,
            nowMillis: Long,
        ): Pair<Set<String>, Map<String, Long>> {
            val sortedLaunches = launches.sorted()
            val elapsed = SmokeFreeAnchorResolver.resolveElapsedSmokeFreeMillis(
                appMode = appMode,
                quitDateMillis = validQuit,
                lastSmokedTimestamp = null,
                firstAppLaunchMillis = sortedLaunches.firstOrNull(),
                nowMillis = nowMillis,
            )
            val ctx = AchievementContext(
                timeWithoutSmoking = elapsed,
                entries = emptyList(),
                launches = sortedLaunches,
                dailyLimit = safeLimit,
                nowMillis = nowMillis,
                appMode = appMode,
                quitDateMillis = validQuit,
                useLaunchFallbackWhenEmpty = false,
            )
            val unlocked = achievementsManager.calculateUnlockedAchievements(ctx)
            val dates = unlocked.associateWith { achievementId ->
                achievementsManager.estimateHistoricalUnlockTimestamp(
                    achievementId = achievementId,
                    entries = emptyList(),
                    launches = sortedLaunches,
                    dailyLimit = safeLimit,
                    nowMillis = nowMillis,
                    appMode = appMode,
                    quitDateMillis = validQuit,
                    useLaunchFallbackWhenEmpty = false,
                ) ?: nowMillis
            }
            return unlocked to dates
        }
    }
}
