package com.smokingtracker

import com.smokingtracker.data.preferences.ColorPreset
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.data.preferences.WidgetColorSource
import com.smokingtracker.widget.QuickAddWidgetProvider
import com.smokingtracker.widget.WidgetThemeResolver
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WidgetThemeResolverTest {

    @Test
    fun `resolves all ColorPresets across light, dark, and AMOLED modes with distinct resist color`() {
        for (preset in ColorPreset.entries) {
            for (source in WidgetColorSource.entries) {
                val light = WidgetThemeResolver.resolveFromSchemes(
                    useDark = false,
                    colorSource = source,
                    backgroundOpacityPercent = 100,
                    appColorPreset = preset,
                    appAmoledTheme = false,
                    dynamicScheme = null,
                )
                val dark = WidgetThemeResolver.resolveFromSchemes(
                    useDark = true,
                    colorSource = source,
                    backgroundOpacityPercent = 100,
                    appColorPreset = preset,
                    appAmoledTheme = true,
                    dynamicScheme = null,
                )
                assertFalse(light.isDark)
                assertTrue(dark.isDark)
                assertEquals(255, light.backgroundAlpha)
                assertNotEquals(
                    light.resistBg,
                    light.containerBg,
                    "Resist and primary accent backgrounds should differ for $preset / $source",
                )
            }
        }
    }

    @Test
    fun `opacity clamps cleanly and zero triggers transparent high-contrast mode`() {
        val low = WidgetThemeResolver.resolveFromSchemes(
            useDark = true,
            colorSource = WidgetColorSource.APP_THEME,
            backgroundOpacityPercent = -20,
            appColorPreset = ColorPreset.OCEAN_DEEP,
            appAmoledTheme = false,
            dynamicScheme = null,
        )
        assertTrue(low.isTransparent)
        assertEquals(0, low.opacityPercent)
        assertEquals(0, low.backgroundAlpha)
        assertEquals(0xFFFFFFFF.toInt(), low.primaryText)

        val high = WidgetThemeResolver.resolveFromSchemes(
            useDark = false,
            colorSource = WidgetColorSource.EXPRESSIVE_ACCENT,
            backgroundOpacityPercent = 150,
            appColorPreset = ColorPreset.FOREST_SAGE,
            appAmoledTheme = false,
            dynamicScheme = null,
        )
        assertFalse(high.isTransparent)
        assertEquals(100, high.opacityPercent)
        assertEquals(255, high.backgroundAlpha)
    }

    @Test
    fun `SMOKE_FREE mode remaps LOG_SMOKE to LOG_RESIST safely while keeping pause and trigger`() {
        assertEquals(
            QuickAddWidgetAction.LOG_RESIST,
            QuickAddWidgetProvider.resolveEffectiveAction(QuickAddWidgetAction.LOG_SMOKE, isSmokeFreeMode = true),
        )
        assertEquals(
            QuickAddWidgetAction.OPEN_MINDFUL_PAUSE,
            QuickAddWidgetProvider.resolveEffectiveAction(QuickAddWidgetAction.OPEN_MINDFUL_PAUSE, isSmokeFreeMode = true),
        )
        assertEquals(
            QuickAddWidgetAction.LOG_WITH_TRIGGER,
            QuickAddWidgetProvider.resolveEffectiveAction(QuickAddWidgetAction.LOG_WITH_TRIGGER, isSmokeFreeMode = true),
        )
        assertEquals(
            QuickAddWidgetAction.LOG_SMOKE,
            QuickAddWidgetProvider.resolveEffectiveAction(QuickAddWidgetAction.LOG_SMOKE, isSmokeFreeMode = false),
        )
    }
}
