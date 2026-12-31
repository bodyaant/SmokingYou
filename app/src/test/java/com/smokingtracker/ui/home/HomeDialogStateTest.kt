package com.smokingtracker.ui.home

import androidx.compose.runtime.saveable.SaverScope
import com.smokingtracker.ui.home.dialogs.TriggerSheetMode
import com.smokingtracker.ui.home.models.HomeDialogState
import com.smokingtracker.ui.home.models.TriggerSubDialog
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HomeDialogStateTest {

    @Test
    fun `HomeDialogState Saver round-trips all variants preserving null vs empty triggers`() {
        val scope = SaverScope { true }
        val cases = listOf(
            HomeDialogState.None,
            HomeDialogState.DatePicker,
            HomeDialogState.Relapse(pendingLogTime = 1_700_000_000_000L, initialTrigger = null),
            HomeDialogState.Relapse(pendingLogTime = 1_700_000_000_000L, initialTrigger = ""),
            HomeDialogState.Relapse(pendingLogTime = 1_700_000_000_000L, initialTrigger = "Stress"),
            HomeDialogState.TriggerSheet(
                mode = TriggerSheetMode.SMOKED,
                pendingLogTime = 1_700_000_001_000L,
                startInMindfulPause = false,
                mindfulPauseTrigger = null,
                subDialog = TriggerSubDialog.None,
            ),
            HomeDialogState.TriggerSheet(
                mode = TriggerSheetMode.RESISTED,
                pendingLogTime = 1_700_000_002_000L,
                startInMindfulPause = true,
                mindfulPauseTrigger = "",
                subDialog = TriggerSubDialog.AddCustomTrigger,
            ),
            HomeDialogState.TriggerSheet(
                mode = TriggerSheetMode.SMOKED,
                pendingLogTime = 1_700_000_003_000L,
                startInMindfulPause = true,
                mindfulPauseTrigger = "Coffee",
                subDialog = TriggerSubDialog.DailyLimitWarning(pendingTrigger = null),
            ),
            HomeDialogState.TriggerSheet(
                mode = TriggerSheetMode.SMOKED,
                pendingLogTime = 1_700_000_004_000L,
                startInMindfulPause = false,
                mindfulPauseTrigger = "Stress",
                subDialog = TriggerSubDialog.DailyLimitWarning(pendingTrigger = "Routine"),
            ),
        )

        for (case in cases) {
            val restored = with(HomeDialogState.Saver) {
                val saved = with(scope) { save(case) }!!
                restore(saved)
            }
            assertEquals(case, restored, "Round-trip failed for $case")
        }
    }
}
