package com.smokingtracker.ui.home.models

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.domain.statistics.TaperingComplianceResult
import com.smokingtracker.ui.home.dialogs.TriggerSheetMode

@Immutable
data class HomeUiState(
    val smokingEntries: List<Long> = emptyList(),
    val allSmokingEntities: List<SmokingEntryEntity> = emptyList(),
    val dailyLimit: Int = 0,
    val unlockedAchievements: Set<String> = emptySet(),
    val customTriggers: List<String> = emptyList(),
    val activeTriggers: List<TriggerItem> = TriggerType.allEntries().map { TriggerItem.fromBuiltIn(it) },
    val showTaperingCheckIn: Boolean = false,
    val taperingCompliance: TaperingComplianceResult? = null,
    val taperingIntervalDays: Int = 7,
    val showTimerMilestone: Boolean = true,
    val pacingTimerEnabled: Boolean = false,
    val wakingSchedule: WakingSchedule = WakingSchedule.DEFAULT,
    val appMode: AppMode = AppMode.TRACKING,
    val smokeFreeAnchorMillis: Long? = null,
)

internal sealed interface TriggerSubDialog {
    data object None : TriggerSubDialog
    data object AddCustomTrigger : TriggerSubDialog
    data class DailyLimitWarning(val pendingTrigger: String?) : TriggerSubDialog
}

internal sealed interface HomeDialogState {
    data object None : HomeDialogState
    data object DatePicker : HomeDialogState
    data class Relapse(
        val pendingLogTime: Long,
        val initialTrigger: String? = null,
    ) : HomeDialogState

    data class TriggerSheet(
        val mode: TriggerSheetMode,
        val pendingLogTime: Long,
        val startInMindfulPause: Boolean = false,
        val mindfulPauseTrigger: String? = null,
        val subDialog: TriggerSubDialog = TriggerSubDialog.None,
    ) : HomeDialogState

    companion object {
        private const val KIND_NONE = "none"
        private const val KIND_DATE_PICKER = "date_picker"
        private const val KIND_RELAPSE = "relapse"
        private const val KIND_TRIGGER_SHEET = "trigger_sheet"

        private const val SUB_NONE = "sub_none"
        private const val SUB_ADD_TRIGGER = "sub_add_trigger"
        private const val SUB_LIMIT_WARNING = "sub_limit_warning"

        val Saver: Saver<HomeDialogState, Any> = listSaver(
            save = { state ->
                when (state) {
                    None -> listOf(KIND_NONE)
                    DatePicker -> listOf(KIND_DATE_PICKER)
                    is Relapse -> listOf(
                        KIND_RELAPSE,
                        state.pendingLogTime,
                        state.initialTrigger != null,
                        state.initialTrigger.orEmpty(),
                    )
                    is TriggerSheet -> {
                        val (subKind, hasPending, pending) = when (val sub = state.subDialog) {
                            TriggerSubDialog.None -> Triple(SUB_NONE, false, "")
                            TriggerSubDialog.AddCustomTrigger -> Triple(SUB_ADD_TRIGGER, false, "")
                            is TriggerSubDialog.DailyLimitWarning -> Triple(
                                SUB_LIMIT_WARNING,
                                sub.pendingTrigger != null,
                                sub.pendingTrigger.orEmpty(),
                            )
                        }
                        listOf(
                            KIND_TRIGGER_SHEET,
                            state.mode.name,
                            state.pendingLogTime,
                            state.startInMindfulPause,
                            state.mindfulPauseTrigger != null,
                            state.mindfulPauseTrigger.orEmpty(),
                            subKind,
                            hasPending,
                            pending,
                        )
                    }
                }
            },
            restore = { saved ->
                when (saved.firstOrNull() as? String) {
                    KIND_DATE_PICKER -> DatePicker
                    KIND_RELAPSE -> Relapse(
                        pendingLogTime = saved[1] as Long,
                        initialTrigger = if (saved[2] as Boolean) saved[3] as String else null,
                    )
                    KIND_TRIGGER_SHEET -> {
                        val sub = when (saved[6] as String) {
                            SUB_ADD_TRIGGER -> TriggerSubDialog.AddCustomTrigger
                            SUB_LIMIT_WARNING -> TriggerSubDialog.DailyLimitWarning(
                                pendingTrigger = if (saved[7] as Boolean) saved[8] as String else null,
                            )
                            else -> TriggerSubDialog.None
                        }
                        TriggerSheet(
                            mode = TriggerSheetMode.valueOf(saved[1] as String),
                            pendingLogTime = saved[2] as Long,
                            startInMindfulPause = saved[3] as Boolean,
                            mindfulPauseTrigger = if (saved[4] as Boolean) saved[5] as String else null,
                            subDialog = sub,
                        )
                    }
                    else -> None
                }
            },
        )
    }
}
