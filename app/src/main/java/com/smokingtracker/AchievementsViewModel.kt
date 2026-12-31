package com.smokingtracker

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.repository.SmokingRepository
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId

data class AchievementUiItem(
    val achievement: AchievementData,
    val isUnlocked: Boolean,
    val isAvailableInCurrentMode: Boolean = true,
    val unlockDateMillis: Long?,
    val progress: AchievementsManager.AchievementProgress
)

data class AchievementsUiState(
    val appMode: AppMode = AppMode.TRACKING,
    val quitDateMillis: Long = 0L,
    val items: List<AchievementUiItem> = emptyList(),
    val progressById: Map<String, AchievementsManager.AchievementProgress> = emptyMap(),
    val smokeFreeStreakDays: Int = 0,
    val unlockedCount: Int = 0,
    val totalCount: Int = 0,
    val unlockedAchievements: Set<String> = emptySet(),
    val achievementUnlockDates: Map<String, Long> = emptyMap()
)

class AchievementsViewModel(
    private val repository: SmokingRepository,
    private val appMetaPreferences: AppMetaPreferences,
    private val userPreferences: UserPreferences,
    private val achievementsCoordinator: AchievementsCoordinator,
    val achievementsManager: AchievementsManager = AchievementsManager(),
    val statisticsManager: StatisticsManager = StatisticsManager(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    val appMode: StateFlow<AppMode> = userPreferences.appMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppMode.TRACKING
    )

    val quitDateMillis: StateFlow<Long> = userPreferences.quitDateMillis.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0L
    )

    val smokingEntries: StateFlow<List<Long>> = repository.nonResistedTimestamps
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val appLaunchDates: StateFlow<List<Long>> = appMetaPreferences.appLaunchDates.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val unlockedAchievements: StateFlow<Set<String>> = appMetaPreferences.unlockedAchievements.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    val achievementUnlockDates: StateFlow<Map<String, Long>> = appMetaPreferences.achievementUnlockDates.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    private val timeRefreshMillis = MutableStateFlow(System.currentTimeMillis())

    fun refreshTimeMetrics(nowMillis: Long = System.currentTimeMillis()) {
        timeRefreshMillis.value = nowMillis
    }

    val uiState: StateFlow<AchievementsUiState> = combine(
        combine(
            repository.nonResistedTimestamps,
            repository.resistedEntries.map { list -> list.map { it.timestamp } },
            appMetaPreferences.appLaunchDates,
            appMetaPreferences.unlockedAchievements,
            appMetaPreferences.achievementUnlockDates
        ) { entries, resistedEntries, launches, unlocked, unlockDates ->
            AchievementsRawData(entries, resistedEntries, launches, unlocked, unlockDates)
        },
        combine(
            userPreferences.appMode,
            userPreferences.quitDateMillis,
            appMetaPreferences.hasCompletedMindfulPause
        ) { mode, quitDate, hasCompletedMindfulPause ->
            AchievementsModePrefs(mode, quitDate, hasCompletedMindfulPause)
        },
        timeRefreshMillis
    ) { raw, modePrefs, nowMillis ->
        val zoneId = ZoneId.systemDefault()
        val sortedEntries = if (raw.entries.isAscending()) raw.entries else raw.entries.sorted()
        val sortedLaunches = if (raw.launches.isAscending()) raw.launches else raw.launches.sorted()
        val knownUnlocked = raw.unlocked.filterTo(LinkedHashSet()) {
            achievementsManager.getAchievementById(it) != null
        }
        val knownUnlockDates = raw.unlockDates.filterKeys {
            achievementsManager.getAchievementById(it) != null
        }

        val streakDays = statisticsManager.currentSmokeFreeStreakDays(
            entries = sortedEntries,
            zoneId = zoneId,
            trackingStartMillis = if (modePrefs.appMode == AppMode.SMOKE_FREE) sortedLaunches.firstOrNull() else null,
            nowMillis = nowMillis,
            appMode = modePrefs.appMode,
            quitDateMillis = modePrefs.quitDateMillis
        )

        val allAchievements = achievementsManager.achievementsList
        val progressMap = HashMap<String, AchievementsManager.AchievementProgress>(allAchievements.size)
        val uiItems = ArrayList<AchievementUiItem>(allAchievements.size)
        var unlockedCount = 0

        for (achievement in allAchievements) {
            val isUnlocked = knownUnlocked.contains(achievement.id)
            if (isUnlocked) unlockedCount++
            val progress = achievementsManager.getAchievementProgress(
                achievementId = achievement.id,
                entries = sortedEntries,
                launches = sortedLaunches,
                zoneId = zoneId,
                nowMillis = nowMillis,
                appMode = modePrefs.appMode,
                quitDateMillis = modePrefs.quitDateMillis,
                useLaunchFallbackWhenEmpty = false,
                resistedEntries = raw.resistedEntries,
                hasCompletedMindfulPause = modePrefs.hasCompletedMindfulPause
            )
            progressMap[achievement.id] = progress
            uiItems.add(
                AchievementUiItem(
                    achievement = achievement,
                    isUnlocked = isUnlocked,
                    isAvailableInCurrentMode = true,
                    unlockDateMillis = knownUnlockDates[achievement.id],
                    progress = progress
                )
            )
        }

        AchievementsUiState(
            appMode = modePrefs.appMode,
            quitDateMillis = modePrefs.quitDateMillis,
            items = uiItems,
            progressById = progressMap,
            smokeFreeStreakDays = streakDays,
            unlockedCount = unlockedCount,
            totalCount = allAchievements.size,
            unlockedAchievements = knownUnlocked,
            achievementUnlockDates = knownUnlockDates
        )
    }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AchievementsUiState(totalCount = achievementsManager.achievementsList.size)
        )

    private val _achievementPopupQueue = MutableStateFlow<List<AchievementData>>(emptyList())

    val pendingAchievementQueue: StateFlow<List<AchievementData>> = _achievementPopupQueue.asStateFlow()

    fun dismissAchievementPopup() {
        var dismissed: AchievementData? = null
        _achievementPopupQueue.update { currentQueue ->
            dismissed = currentQueue.firstOrNull()
            if (currentQueue.isEmpty()) currentQueue else currentQueue.drop(1)
        }
        val dismissedId = dismissed?.id ?: return
        safeLaunch(ioDispatcher) {
            appMetaPreferences.removePendingAchievementPopup(dismissedId)
        }
    }

    fun clearAchievementPopupQueue() {
        _achievementPopupQueue.update { emptyList() }
        safeLaunch(ioDispatcher) {
            appMetaPreferences.clearPendingAchievementPopups()
        }
    }

    fun refreshAchievements() {
        timeRefreshMillis.value = System.currentTimeMillis()
        safeLaunch(ioDispatcher) {
            achievementsCoordinator.checkAndUpdateSuspend()
        }
    }

    init {
        safeLaunch(ioDispatcher) {
            appMetaPreferences.pendingAchievementPopups.collect { pendingIds ->
                val pendingItems = pendingIds.mapNotNull { achievementsManager.getAchievementById(it) }
                _achievementPopupQueue.value = pendingItems
            }
        }
    }

    private data class AchievementsRawData(
        val entries: List<Long>,
        val resistedEntries: List<Long>,
        val launches: List<Long>,
        val unlocked: Set<String>,
        val unlockDates: Map<String, Long>
    )

    private data class AchievementsModePrefs(
        val appMode: AppMode,
        val quitDateMillis: Long,
        val hasCompletedMindfulPause: Boolean
    )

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
                Log.e(TAG, "Error in AchievementsViewModel coroutine", e)
            }
        }
    }

    companion object {
        private const val TAG = "AchievementsViewModel"
    }
}
