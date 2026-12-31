package com.smokingtracker.ui.settings

import androidx.compose.runtime.saveable.SaverScope
import com.smokingtracker.ui.settings.models.SettingsDialogState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SettingsDialogStateTest {

    @Test
    fun `SettingsDialogState Saver round-trips all variants and falls back safely on unknown tokens`() {
        val scope = SaverScope { true }
        val cases = listOf(
            SettingsDialogState.None,
            SettingsDialogState.AppMode,
            SettingsDialogState.QuitDatePicker,
            SettingsDialogState.Backup,
            SettingsDialogState.Restore,
            SettingsDialogState.Language,
            SettingsDialogState.Pack,
            SettingsDialogState.ResetData,
        )

        for (case in cases) {
            val restored = with(SettingsDialogState.Saver) {
                val saved = with(scope) { save(case) }!!
                restore(saved)
            }
            assertEquals(case, restored, "Round-trip failed for $case")
        }

        assertEquals(SettingsDialogState.None, with(SettingsDialogState.Saver) { restore(emptyList<String>()) })
        assertEquals(SettingsDialogState.None, with(SettingsDialogState.Saver) { restore(listOf("unknown_dialog")) })
    }
}
