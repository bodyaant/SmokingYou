package com.smokingtracker

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.data.repository.TriggerRepository
import com.smokingtracker.domain.home.HomeEntryMutator
import com.smokingtracker.domain.home.TaperingCheckInCoordinator
import com.smokingtracker.domain.statistics.SmokeFreeAnchorResolver
import com.smokingtracker.ui.home.models.HomeUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

sealed interface HomeFabUiAction {
    data object OpenSmokedDialog : HomeFabUiAction
    data object OpenResistedTriggerDialog : HomeFabUiAction
    data object OpenMindfulPauseDialog : HomeFabUiAction
}

class HomeViewModel(
    repository: SmokingRepository,
    private val triggerRepository: TriggerRepository,
    private val userPreferences: UserPreferences,
    appMetaPreferences: AppMetaPreferences,
    private val entryMutator: HomeEntryMutator,
    private val taperingCoordinator: TaperingCheckInCoordinator,
    val statisticsManager: StatisticsManager = StatisticsManager(),
    val achievementsManager: AchievementsManager = AchievementsManager(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
) : ViewModel() {

    private val lastFabActionTimestampNs = AtomicLong(0L)

    private val _fabActionEvents = Channel<HomeFabUiAction>(capacity = Channel.BUFFERED)
    val fabActionEvents: Flow<HomeFabUiAction> = _fabActionEvents.receiveAsFlow()

    val appMode: StateFlow<AppMode> = userPreferences.appMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppMode.TRACKING)

    val showTaperingCheckIn: StateFlow<Boolean> = taperingCoordinator.state
        .map { it.showCheckIn }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val firstAppLaunchMillisFlow: Flow<Long?> = appMetaPreferences.appLaunchDates
        .map { it.minOrNull() }
        .distinctUntilChanged()

    private val entriesSlice: Flow<EntriesSlice> = combine(
        repository.nonResistedTimestamps,
        repository.smokingEntries,
        appMetaPreferences.unlockedAchievements,
    ) { entries, entities, achievements ->
        EntriesSlice(entries, entities, achievements)
    }

    private val prefsSlice: Flow<PrefsSlice> = combine(
        userPreferences.dailyLimit,
        userPreferences.taperingIntervalDays,
        userPreferences.showTimerMilestone,
        userPreferences.pacingTimerEnabled,
        userPreferences.wakingSchedule,
    ) { dailyLimit, taperingIntervalDays, showTimerMilestone, pacingTimerEnabled, wakingSchedule ->
        PrefsSlice(dailyLimit, taperingIntervalDays, showTimerMilestone, pacingTimerEnabled, wakingSchedule)
    }

    private val modeSlice: Flow<ModeSlice> = combine(
        userPreferences.appMode,
        userPreferences.quitDateMillis,
        repository.nonResistedTimestamps,
        firstAppLaunchMillisFlow,
    ) { mode, quitDate, smokedTs, firstLaunch ->
        val now = System.currentTimeMillis()
        val anchor = SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
            appMode = mode,
            quitDateMillis = quitDate,
            lastSmokedTimestamp = smokedTs.filter { it in 1L..now }.maxOrNull(),
            firstAppLaunchMillis = firstLaunch,
            nowMillis = now,
        )
        ModeSlice(mode, anchor)
    }.distinctUntilChanged()

    private val triggersSlice: Flow<TriggersSlice> = combine(
        triggerRepository.customTriggers,
        triggerRepository.activeTriggers,
    ) { customTriggers, activeTriggers ->
        TriggersSlice(customTriggers, activeTriggers)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        entriesSlice,
        prefsSlice,
        modeSlice,
        triggersSlice,
        taperingCoordinator.state,
    ) { entries, prefs, mode, triggers, tapering ->
        HomeUiState(
            smokingEntries = entries.smokingEntries,
            allSmokingEntities = entries.allEntities,
            dailyLimit = prefs.dailyLimit,
            unlockedAchievements = entries.unlockedAchievements,
            customTriggers = triggers.customTriggers,
            activeTriggers = triggers.activeTriggers,
            showTaperingCheckIn = tapering.showCheckIn,
            taperingCompliance = tapering.compliance,
            taperingIntervalDays = prefs.taperingIntervalDays,
            showTimerMilestone = prefs.showTimerMilestone,
            pacingTimerEnabled = prefs.pacingTimerEnabled,
            wakingSchedule = prefs.wakingSchedule,
            appMode = mode.appMode,
            smokeFreeAnchorMillis = mode.smokeFreeAnchorMillis,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    init {
        safeLaunch(ioDispatcher) {
            taperingCoordinator.observeEligibility()
        }
    }

    fun triggerFabSmoked() {
        if (!allowFabAction()) return
        _fabActionEvents.trySend(HomeFabUiAction.OpenSmokedDialog)
    }

    fun triggerFabMindfulPause() {
        if (!allowFabAction()) return
        _fabActionEvents.trySend(HomeFabUiAction.OpenMindfulPauseDialog)
    }

    fun triggerFabResisted() {
        if (!allowFabAction()) return
        _fabActionEvents.trySend(HomeFabUiAction.OpenResistedTriggerDialog)
    }

    fun triggerFabLogWithTrigger() {
        if (!allowFabAction()) return
        safeLaunch(ioDispatcher) {
            val mode = userPreferences.appMode.first()
            val action = if (mode == AppMode.SMOKE_FREE) {
                HomeFabUiAction.OpenResistedTriggerDialog
            } else {
                HomeFabUiAction.OpenSmokedDialog
            }
            _fabActionEvents.trySend(action)
        }
    }

    fun addCustomTrigger(name: String, onResult: ((String?) -> Unit)? = null) {
        safeLaunch(ioDispatcher) {
            val added = triggerRepository.addCustomTrigger(name)
            if (onResult != null) {
                withContext(mainDispatcher) {
                    onResult(added)
                }
            }
        }
    }

    fun addSmokingEntryWithTrigger(timestamp: Long = System.currentTimeMillis(), trigger: String?) {
        safeLaunch(ioDispatcher) {
            entryMutator.addSmokedEntry(timestamp = timestamp, trigger = trigger)
        }
    }

    fun addResistedEntry(trigger: String?, timestamp: Long = System.currentTimeMillis()) {
        safeLaunch(ioDispatcher) {
            entryMutator.addResistedEntry(trigger = trigger, timestamp = timestamp)
        }
    }

    fun recordMindfulPauseResisted(trigger: String?, timestamp: Long = System.currentTimeMillis()) {
        safeLaunch(ioDispatcher) {
            entryMutator.addResistedEntry(
                trigger = trigger,
                timestamp = timestamp,
                markMindfulPauseCompleted = true,
            )
        }
    }

    fun removeSmokingEntry(id: Long, timestamp: Long, isResisted: Boolean = false) {
        safeLaunch(ioDispatcher) {
            entryMutator.removeEntry(id = id, timestamp = timestamp, isResisted = isResisted)
        }
    }

    fun editSmokingEntry(id: Long, oldTimestamp: Long, newTimestamp: Long) {
        safeLaunch(ioDispatcher) {
            entryMutator.editEntryTimestamp(id = id, oldTimestamp = oldTimestamp, newTimestamp = newTimestamp)
        }
    }

    fun updateSmokingEntryTrigger(id: Long, trigger: String?) {
        safeLaunch(ioDispatcher) {
            entryMutator.updateEntryTrigger(id = id, trigger = trigger)
        }
    }

    fun recordRelapse(
        timestamp: Long = System.currentTimeMillis(),
        trigger: String? = null,
        switchToTracking: Boolean = false,
    ) {
        safeLaunch(ioDispatcher) {
            entryMutator.recordRelapse(
                timestamp = timestamp,
                trigger = trigger,
                switchToTracking = switchToTracking,
                onSwitchToTracking = { taperingCoordinator.switchToTrackingUnderLock() },
            )
        }
    }

    fun refreshState() {
        safeLaunch(ioDispatcher) {
            entryMutator.refreshState()
        }
    }

    fun checkTaperingPlanEligibility() {
        safeLaunch(ioDispatcher) {
            taperingCoordinator.evaluateEligibility()
        }
    }

    fun dismissTaperingCheckIn() {
        taperingCoordinator.dismiss()
    }

    fun acceptTaperingReduction() {
        safeLaunch(ioDispatcher) {
            taperingCoordinator.acceptReduction()
        }
    }

    fun keepTaperingLimit() {
        safeLaunch(ioDispatcher) {
            taperingCoordinator.keepLimit()
        }
    }

    fun snoozeTaperingCheckIn() {
        safeLaunch(ioDispatcher) {
            taperingCoordinator.snooze()
        }
    }

    private fun allowFabAction(): Boolean {
        val nowNs = System.nanoTime()
        val prevNs = lastFabActionTimestampNs.get()
        if (prevNs != 0L && (nowNs - prevNs) in 0L until FAB_ACTION_DEBOUNCE_NS) {
            return false
        }
        return lastFabActionTimestampNs.compareAndSet(prevNs, nowNs)
    }

    private fun safeLaunch(
        dispatcher: CoroutineDispatcher = ioDispatcher,
        block: suspend () -> Unit,
    ) {
        viewModelScope.launch(dispatcher) {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error in HomeViewModel coroutine", e)
            }
        }
    }

    private data class EntriesSlice(
        val smokingEntries: List<Long>,
        val allEntities: List<SmokingEntryEntity>,
        val unlockedAchievements: Set<String>,
    )

    private data class PrefsSlice(
        val dailyLimit: Int,
        val taperingIntervalDays: Int,
        val showTimerMilestone: Boolean,
        val pacingTimerEnabled: Boolean,
        val wakingSchedule: WakingSchedule,
    )

    private data class ModeSlice(
        val appMode: AppMode,
        val smokeFreeAnchorMillis: Long?,
    )

    private data class TriggersSlice(
        val customTriggers: List<String>,
        val activeTriggers: List<TriggerItem>,
    )

    companion object {
        private const val TAG = "HomeViewModel"
        private const val FAB_ACTION_DEBOUNCE_NS = 300_000_000L
    }
}
