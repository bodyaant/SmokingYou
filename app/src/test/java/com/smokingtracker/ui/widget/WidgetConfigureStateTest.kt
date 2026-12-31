package com.smokingtracker.ui.widget

import androidx.compose.runtime.saveable.SaverScope
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.data.preferences.ThemePreference
import com.smokingtracker.data.preferences.WidgetColorSource
import com.smokingtracker.data.preferences.WidgetGlobalConfig
import com.smokingtracker.data.preferences.WidgetInstanceConfig
import com.smokingtracker.data.preferences.WidgetShapeStyle
import com.smokingtracker.data.preferences.WidgetThemeMode
import com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric
import com.smokingtracker.widget.WidgetDataSnapshot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WidgetConfigureStateTest {

    private val saverScope = SaverScope { true }

    private fun loadedState(
        globalOpacity: Int = 80,
        instanceOverride: WidgetInstanceConfig = WidgetInstanceConfig(),
        snapshot: WidgetDataSnapshot = WidgetDataSnapshot(isRegistered = true, todayCount = 3),
    ): WidgetConfigureState = WidgetConfigureState().apply {
        applyLoadedData(
            WidgetConfigureLoadedData(
                globalConfig = WidgetGlobalConfig(backgroundOpacity = globalOpacity),
                defaultShowResist = false,
                defaultQuickAction = QuickAddWidgetAction.LOG_RESIST,
                instanceOverride = instanceOverride,
                snapshot = snapshot,
            ),
        )
    }

    @Test
    fun `themeState resolves dark mode for light dark and system preferences`() {
        assertFalse(WidgetConfigureThemeState(ThemePreference.LIGHT).resolveUseDarkTheme(isSystemInDarkTheme = true))
        assertTrue(WidgetConfigureThemeState(ThemePreference.DARK).resolveUseDarkTheme(isSystemInDarkTheme = false))
        assertTrue(WidgetConfigureThemeState(ThemePreference.SYSTEM).resolveUseDarkTheme(isSystemInDarkTheme = true))
        assertFalse(WidgetConfigureThemeState(ThemePreference.SYSTEM).resolveUseDarkTheme(isSystemInDarkTheme = false))
    }

    @Test
    fun `initial state blocks saving and ignores override edits until data is loaded`() {
        val state = WidgetConfigureState(initialDarkWallpaper = true)
        assertFalse(state.loaded)
        assertFalse(state.isSaving)
        assertFalse(state.canSave)
        assertFalse(state.userModified)
        assertFalse(state.hasAnyOverride)
        assertTrue(state.darkWallpaper)
        assertFalse(state.markSavingStarted())

        // Edits and reset before initial load must be no-ops so disk overrides are never wiped
        state.setBackgroundOpacity(50)
        state.setThemeMode(WidgetThemeMode.LIGHT)
        state.resetToGlobal()
        assertFalse(state.userModified)
        assertEquals(WidgetInstanceConfig(), state.instanceOverride)

        val snapshot = WidgetDataSnapshot(isRegistered = true, todayCount = 3)
        state.applyLoadedData(
            WidgetConfigureLoadedData(
                globalConfig = WidgetGlobalConfig(backgroundOpacity = 80),
                defaultShowResist = false,
                defaultQuickAction = QuickAddWidgetAction.LOG_RESIST,
                instanceOverride = WidgetInstanceConfig(backgroundOpacity = 65, themeMode = "DARK"),
                snapshot = snapshot,
            ),
        )
        assertTrue(state.loaded)
        assertTrue(state.canSave)
        assertTrue(state.hasAnyOverride)
        assertEquals(65, state.effectiveConfig.backgroundOpacity)
        assertEquals(WidgetThemeMode.DARK, state.effectiveConfig.themeMode)
        assertFalse(state.effectiveConfig.showResistButton)
        assertEquals(QuickAddWidgetAction.LOG_RESIST, state.effectiveConfig.quickAddAction)
        assertEquals(snapshot, state.snapshot)

        // While saving, mutations and reset are blocked so UI matches the snapshotted payload
        assertTrue(state.markSavingStarted())
        assertTrue(state.isSaving)
        assertFalse(state.canSave)
        assertFalse(state.markSavingStarted())
        state.setBackgroundOpacity(10)
        state.resetToGlobal()
        assertEquals(65, state.instanceOverride.backgroundOpacity)
        assertEquals("DARK", state.instanceOverride.themeMode)

        state.markSavingFinished()
        assertFalse(state.isSaving)
        assertTrue(state.canSave)
    }

    @Test
    fun `rotation preserves user edits and resetToGlobal across Saver and reload`() {
        val initial = loadedState(
            globalOpacity = 80,
            instanceOverride = WidgetInstanceConfig(themeMode = "DARK", backgroundOpacity = 60),
        )
        initial.setBackgroundOpacity(50)
        assertTrue(initial.userModified)
        assertEquals(WidgetInstanceConfig(themeMode = "DARK", backgroundOpacity = 50), initial.instanceOverride)

        val saved = with(WidgetConfigureState.Saver) {
            with(saverScope) { save(initial) }
        }!!
        val recreated = with(WidgetConfigureState.Saver) { restore(saved) }!!
        assertFalse(recreated.loaded)
        assertTrue(recreated.userModified)
        assertEquals(WidgetInstanceConfig(themeMode = "DARK", backgroundOpacity = 50), recreated.instanceOverride)

        val refreshedSnapshot = WidgetDataSnapshot(isRegistered = true, todayCount = 7)
        recreated.applyLoadedData(
            WidgetConfigureLoadedData(
                globalConfig = WidgetGlobalConfig(backgroundOpacity = 90),
                defaultShowResist = true,
                defaultQuickAction = QuickAddWidgetAction.LOG_SMOKE,
                instanceOverride = WidgetInstanceConfig(themeMode = "LIGHT", backgroundOpacity = 20),
                snapshot = refreshedSnapshot,
            ),
        )
        assertTrue(recreated.loaded)
        assertEquals(WidgetInstanceConfig(themeMode = "DARK", backgroundOpacity = 50), recreated.instanceOverride)
        assertEquals(50, recreated.effectiveConfig.backgroundOpacity)
        assertTrue(recreated.effectiveConfig.showResistButton)
        assertEquals(QuickAddWidgetAction.LOG_SMOKE, recreated.effectiveConfig.quickAddAction)
        assertEquals(refreshedSnapshot, recreated.snapshot)

        // Reset -> rotation -> reload keeps empty override instead of resurrecting disk override
        recreated.resetToGlobal()
        val resetSaved = with(WidgetConfigureState.Saver) {
            with(saverScope) { save(recreated) }
        }!!
        val resetRestored = with(WidgetConfigureState.Saver) { restore(resetSaved) }!!
        resetRestored.applyLoadedData(
            WidgetConfigureLoadedData(
                globalConfig = WidgetGlobalConfig(backgroundOpacity = 90),
                defaultShowResist = true,
                defaultQuickAction = QuickAddWidgetAction.LOG_SMOKE,
                instanceOverride = WidgetInstanceConfig(themeMode = "DARK", backgroundOpacity = 20),
                snapshot = refreshedSnapshot,
            ),
        )
        assertFalse(resetRestored.hasAnyOverride)
        assertEquals(WidgetInstanceConfig(), resetRestored.instanceOverride)
        assertEquals(90, resetRestored.effectiveConfig.backgroundOpacity)
    }

    @Test
    fun `all 13 override setters update effectiveConfig clamp opacity and reset clears overrides`() {
        val state = loadedState()
        state.setColorSource(WidgetColorSource.EXPRESSIVE_ACCENT)
        state.setThemeMode(WidgetThemeMode.DARK)
        state.setBackgroundOpacity(140)
        state.setShapeStyle(WidgetShapeStyle.SUNNY)
        state.setShowResistButton(false)
        state.setTimerShowSeconds(true)
        state.setTimerSecondaryMetric(WidgetTimerSecondaryMetric.NEXT_PACING)
        state.setQuickAddAction(QuickAddWidgetAction.OPEN_MINDFUL_PAUSE)
        state.setQuickAddShowCounter(false)
        state.setQuickAddShowLabel(false)
        state.setQuickAddFullShape(false)
        state.setDailySummaryShowActions(false)
        state.setSavingsShowGoal(false)

        assertTrue(state.hasAnyOverride)
        assertEquals(100, state.instanceOverride.backgroundOpacity)

        val eff = state.effectiveConfig
        assertEquals(WidgetColorSource.EXPRESSIVE_ACCENT, eff.colorSource)
        assertEquals(WidgetThemeMode.DARK, eff.themeMode)
        assertEquals(100, eff.backgroundOpacity)
        assertEquals(WidgetShapeStyle.SUNNY, eff.shapeStyle)
        assertFalse(eff.showResistButton)
        assertTrue(eff.timerShowSeconds)
        assertEquals(WidgetTimerSecondaryMetric.NEXT_PACING, eff.timerSecondaryMetric)
        assertEquals(QuickAddWidgetAction.OPEN_MINDFUL_PAUSE, eff.quickAddAction)
        assertFalse(eff.quickAddShowCounter)
        assertFalse(eff.quickAddShowLabel)
        assertFalse(eff.quickAddFullShape)
        assertFalse(eff.dailySummaryShowActions)
        assertFalse(eff.savingsShowGoal)

        state.setBackgroundOpacity(-15)
        assertEquals(0, state.instanceOverride.backgroundOpacity)

        state.toggleWallpaper()
        assertTrue(state.darkWallpaper)
        state.toggleWallpaper()
        assertFalse(state.darkWallpaper)

        state.resetToGlobal()
        assertFalse(state.hasAnyOverride)
        assertEquals(WidgetInstanceConfig(), state.instanceOverride)
        assertTrue(state.userModified)
    }

    @Test
    fun `sanitizeInstanceOverride and applyLoadedData normalize enums clamp opacity and drop blanks`() {
        val sanitized = WidgetConfigureState.sanitizeInstanceOverride(
            WidgetInstanceConfig(
                colorSource = "app_theme",
                themeMode = "invalid_mode",
                backgroundOpacity = 250,
                shapeStyle = "  cookie_12 ",
                showResistButton = true,
                timerShowSeconds = false,
                timerSecondaryMetric = "savings",
                quickAddAction = "   ",
                quickAddShowCounter = false,
                quickAddShowLabel = true,
                quickAddFullShape = false,
                dailySummaryShowActions = true,
                savingsShowGoal = false,
            ),
        )
        assertEquals("APP_THEME", sanitized.colorSource)
        assertNull(sanitized.themeMode)
        assertEquals(100, sanitized.backgroundOpacity)
        assertEquals("COOKIE_12", sanitized.shapeStyle)
        assertEquals(true, sanitized.showResistButton)
        assertEquals(false, sanitized.timerShowSeconds)
        assertEquals("SAVINGS", sanitized.timerSecondaryMetric)
        assertNull(sanitized.quickAddAction)
        assertEquals(false, sanitized.quickAddShowCounter)
        assertEquals(true, sanitized.quickAddShowLabel)
        assertEquals(false, sanitized.quickAddFullShape)
        assertEquals(true, sanitized.dailySummaryShowActions)
        assertEquals(false, sanitized.savingsShowGoal)

        val negOpacity = WidgetConfigureState.sanitizeInstanceOverride(WidgetInstanceConfig(backgroundOpacity = -5))
        assertEquals(0, negOpacity.backgroundOpacity)

        val stateFromInvalidDisk = loadedState(
            instanceOverride = WidgetInstanceConfig(colorSource = "BOGUS", themeMode = "   "),
        )
        assertFalse(stateFromInvalidDisk.hasAnyOverride)
        assertEquals(WidgetInstanceConfig(), stateFromInvalidDisk.instanceOverride)
    }

    @Test
    fun `Saver round trips Bundle primitives clears transient flags and falls back safely`() {
        val activeSaving = loadedState(
            instanceOverride = WidgetInstanceConfig(
                colorSource = "APP_THEME",
                themeMode = "DARK",
                backgroundOpacity = 75,
                shapeStyle = "CIRCLE",
                showResistButton = false,
                timerShowSeconds = true,
                timerSecondaryMetric = "NEXT_MILESTONE",
                quickAddAction = "LOG_WITH_TRIGGER",
                quickAddShowCounter = false,
                quickAddShowLabel = true,
                quickAddFullShape = false,
                dailySummaryShowActions = false,
                savingsShowGoal = true,
            ),
        )
        activeSaving.toggleWallpaper()
        activeSaving.setThemeMode(WidgetThemeMode.DARK)
        assertTrue(activeSaving.markSavingStarted())

        val cases = listOf(
            WidgetConfigureState(
                initialInstanceOverride = WidgetInstanceConfig(),
                initialDarkWallpaper = false,
                initialUserModified = false,
            ),
            WidgetConfigureState(
                initialInstanceOverride = WidgetInstanceConfig(
                    themeMode = "LIGHT",
                    backgroundOpacity = 0,
                    timerShowSeconds = true,
                ),
                initialDarkWallpaper = true,
                initialUserModified = true,
            ),
            activeSaving,
        )

        for (case in cases) {
            val saved = with(WidgetConfigureState.Saver) {
                with(saverScope) { save(case) }
            }!!
            assertTrue(saved is List<*>)
            assertTrue((saved as List<*>).all { it is Boolean || it is Int || it is String })
            val restored = with(WidgetConfigureState.Saver) { restore(saved) }!!
            assertEquals(case.darkWallpaper, restored.darkWallpaper)
            assertEquals(case.userModified, restored.userModified)
            assertEquals(case.instanceOverride, restored.instanceOverride)
            assertFalse(restored.loaded)
            assertFalse(restored.isSaving)
        }

        val truncated = with(WidgetConfigureState.Saver) { restore(listOf(true, true, "APP_THEME")) }!!
        assertFalse(truncated.darkWallpaper)
        assertFalse(truncated.userModified)
        assertEquals(WidgetInstanceConfig(), truncated.instanceOverride)

        val corrupted = with(WidgetConfigureState.Saver) {
            restore(List(15) { "bad" })
        }!!
        assertFalse(corrupted.darkWallpaper)
        assertFalse(corrupted.userModified)
        assertEquals(WidgetInstanceConfig(), corrupted.instanceOverride)

        val outOfRangeInts = with(WidgetConfigureState.Saver) {
            restore(
                listOf(
                    false,
                    true,
                    "",
                    "",
                    150,
                    "",
                    2,
                    2,
                    "",
                    "",
                    2,
                    2,
                    2,
                    2,
                    2,
                ),
            )
        }!!
        assertEquals(100, outOfRangeInts.instanceOverride.backgroundOpacity)
        assertNull(outOfRangeInts.instanceOverride.showResistButton)
        assertNull(outOfRangeInts.instanceOverride.timerShowSeconds)
        assertNull(outOfRangeInts.instanceOverride.quickAddShowCounter)
        assertNull(outOfRangeInts.instanceOverride.quickAddShowLabel)
        assertNull(outOfRangeInts.instanceOverride.quickAddFullShape)
        assertNull(outOfRangeInts.instanceOverride.dailySummaryShowActions)
        assertNull(outOfRangeInts.instanceOverride.savingsShowGoal)
    }
}
