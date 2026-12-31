package com.smokingtracker

import android.util.Log
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.domain.statistics.SmokeFreeAnchorResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface AchievementsCoordinator {
    val newAchievements: Flow<AchievementData>
    fun checkAndUpdate()
    suspend fun checkAndUpdateSuspend(suppressAlerts: Boolean = false)
}

fun AchievementsCoordinator(
    repository: SmokingRepository,
    appMetaPreferences: AppMetaPreferences,
    userPreferences: UserPreferences,
    achievementsManager: AchievementsManager,
    applicationScope: CoroutineScope,
    defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
): AchievementsCoordinator = DefaultAchievementsCoordinator(
    repository = repository,
    appMetaPreferences = appMetaPreferences,
    userPreferences = userPreferences,
    achievementsManager = achievementsManager,
    applicationScope = applicationScope,
    defaultDispatcher = defaultDispatcher
)

class DefaultAchievementsCoordinator(
    private val repository: SmokingRepository,
    private val appMetaPreferences: AppMetaPreferences,
    private val userPreferences: UserPreferences,
    private val achievementsManager: AchievementsManager,
    private val applicationScope: CoroutineScope,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : AchievementsCoordinator {

    private val _newAchievements = Channel<AchievementData>(capacity = Channel.BUFFERED)
    private val mutex = Mutex()
    private val stateLock = Any()
    private var hasPendingUnsuppressedCheck = false
    private var hasPendingSuppressedCheck = false

    override val newAchievements: Flow<AchievementData> = _newAchievements.receiveAsFlow()

    override fun checkAndUpdate() {
        synchronized(stateLock) {
            hasPendingUnsuppressedCheck = true
        }
        applicationScope.launch(defaultDispatcher) {
            drainPendingChecks()
        }
    }

    override suspend fun checkAndUpdateSuspend(suppressAlerts: Boolean) {
        synchronized(stateLock) {
            if (suppressAlerts) {
                hasPendingSuppressedCheck = true
            } else {
                hasPendingUnsuppressedCheck = true
            }
        }
        withContext(defaultDispatcher) {
            drainPendingChecks()
        }
    }

    private suspend fun drainPendingChecks() {
        var currentSuppress = false
        var inAttempt = false
        try {
            mutex.withLock {
                while (true) {
                    val shouldSuppress = synchronized(stateLock) {
                        when {
                            hasPendingSuppressedCheck -> {
                                hasPendingSuppressedCheck = false
                                true
                            }
                            hasPendingUnsuppressedCheck -> {
                                hasPendingUnsuppressedCheck = false
                                false
                            }
                            else -> return@withLock
                        }
                    }
                    currentSuppress = shouldSuppress
                    inAttempt = true
                    performCheckAndUpdate(suppressAlerts = shouldSuppress)
                    inAttempt = false
                }
            }
        } catch (e: CancellationException) {
            if (inAttempt) {
                synchronized(stateLock) {
                    if (currentSuppress) {
                        hasPendingSuppressedCheck = true
                    } else {
                        hasPendingUnsuppressedCheck = true
                    }
                }
            }
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check and update achievements", e)
        }
    }

    private suspend fun performCheckAndUpdate(suppressAlerts: Boolean) {
        val snapshot = appMetaPreferences.getAchievementMetaSnapshot()
        if (!snapshot.isRegistered) return

        val entries = repository.nonResistedTimestamps.first()
        val resistedEntries = repository.resistedEntries.first().map { it.timestamp }
        val dailyLimit = userPreferences.dailyLimit.first()
        val appMode = userPreferences.appMode.first()
        val quitDateMillis = userPreferences.quitDateMillis.first()

        val sortedEntries = if (entries.isAscending()) entries else entries.sorted()
        val sortedResisted = if (resistedEntries.isAscending()) resistedEntries else resistedEntries.sorted()
        val sortedLaunches = if (snapshot.appLaunchDates.isAscending()) {
            snapshot.appLaunchDates
        } else {
            snapshot.appLaunchDates.sorted()
        }

        val now = System.currentTimeMillis()
        val timeWithoutSmoking = SmokeFreeAnchorResolver.resolveElapsedSmokeFreeMillis(
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            lastSmokedTimestamp = sortedEntries.lastOrNull { it in 1L..now },
            firstAppLaunchMillis = sortedLaunches.firstOrNull(),
            nowMillis = now
        )

        val ctx = AchievementContext(
            timeWithoutSmoking = timeWithoutSmoking,
            entries = sortedEntries,
            launches = sortedLaunches,
            resistedEntries = sortedResisted,
            dailyLimit = dailyLimit,
            hasMadeBackup = snapshot.hasMadeBackup,
            hasChangedPackPrice = snapshot.hasChangedPackPrice,
            hasCancelledWithin10s = snapshot.hasCancelledWithin10s,
            hasCompletedMindfulPause = snapshot.hasCompletedMindfulPause,
            themeLangChangesToday = snapshot.themeLangChangeCount,
            analyticsVisitsToday = snapshot.analyticsVisitCount,
            nowMillis = now,
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            useLaunchFallbackWhenEmpty = false
        )

        val rawPreviouslyUnlocked = snapshot.unlockedAchievements
        val previouslyUnlocked = rawPreviouslyUnlocked.filterTo(LinkedHashSet()) {
            achievementsManager.getAchievementById(it) != null
        }
        val existingDates = snapshot.achievementUnlockDates.filterKeys {
            achievementsManager.getAchievementById(it) != null
        }
        val calculatedUnlocked = achievementsManager.calculateUnlockedAchievements(ctx)
        val effectiveUnlockedSet = previouslyUnlocked + calculatedUnlocked

        val updatedDates = existingDates.toMutableMap()
        val newlyUnlockedIds = ArrayList<String>()

        for (achievementId in effectiveUnlockedSet) {
            val isNewlyUnlocked = achievementId !in previouslyUnlocked
            val hasExistingDate = updatedDates.containsKey(achievementId)
            if (!hasExistingDate) {
                val estimated = achievementsManager.estimateHistoricalUnlockTimestamp(
                    achievementId = achievementId,
                    entries = sortedEntries,
                    launches = sortedLaunches,
                    dailyLimit = dailyLimit,
                    nowMillis = now,
                    appMode = appMode,
                    quitDateMillis = quitDateMillis,
                    useLaunchFallbackWhenEmpty = false,
                    resistedEntries = sortedResisted,
                    hasCompletedMindfulPause = snapshot.hasCompletedMindfulPause
                ) ?: now
                updatedDates[achievementId] = estimated
            }
            if (!suppressAlerts && isNewlyUnlocked && !hasExistingDate) {
                newlyUnlockedIds.add(achievementId)
            }
        }

        if (
            effectiveUnlockedSet != rawPreviouslyUnlocked ||
            updatedDates != snapshot.achievementUnlockDates ||
            newlyUnlockedIds.isNotEmpty()
        ) {
            appMetaPreferences.saveAchievementsState(
                achievements = effectiveUnlockedSet,
                dates = updatedDates,
                newlyUnlockedIds = newlyUnlockedIds
            )
        }

        if (!suppressAlerts && newlyUnlockedIds.isNotEmpty()) {
            for (achievementId in newlyUnlockedIds) {
                achievementsManager.getAchievementById(achievementId)?.let { ach ->
                    _newAchievements.send(ach)
                }
            }
        }
    }

    companion object {
        private const val TAG = "AchievementsCoordinator"
    }
}
