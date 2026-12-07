package com.smokingtracker.ui.theme

import com.smokingtracker.data.FontPreset
import com.smokingtracker.ui.appearance.snapFontAxisValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VariableFontFactoryTest {

    @Test
    fun toGSFlexPresetOrNull_mapsBuiltInsAndExcludesSystemAndOutfit() {
        assertEquals(GSFlexPreset.ZENITH, FontPreset.ZENITH.toGSFlexPresetOrNull())
        assertEquals(GSFlexPreset.ZENITH, FontPreset.WIDE.toGSFlexPresetOrNull())
        assertEquals(GSFlexPreset.NEO, FontPreset.NEO.toGSFlexPresetOrNull())
        assertEquals(GSFlexPreset.COMPACT, FontPreset.COMPACT.toGSFlexPresetOrNull())
        assertEquals(GSFlexPreset.AIRY, FontPreset.AIRY.toGSFlexPresetOrNull())
        assertNull(FontPreset.SYSTEM.toGSFlexPresetOrNull())
        assertNull(FontPreset.OUTFIT.toGSFlexPresetOrNull())
    }

    @Test
    fun defaultCustomAxesFor_staysWithinValidSliderRanges() {
        FontPreset.entries.forEach { preset ->
            val axes = VariableFontFactory.defaultCustomAxesFor(preset)
            assertTrue("weight out of range for $preset: ${axes.weight}", axes.weight in 100..1000)
            assertTrue("width out of range for $preset: ${axes.width}", axes.width in 50f..150f)
            assertTrue("roundness out of range for $preset: ${axes.roundness}", axes.roundness in 0f..100f)
            assertEquals("weight step multiple for $preset", 0, axes.weight % 50)
            assertEquals("width step multiple for $preset", 0f, axes.width % 5f, 0.001f)
            assertEquals("roundness step multiple for $preset", 0f, axes.roundness % 5f, 0.001f)
        }
    }

    @Test
    fun defaultCustomAxesFor_matchesPresetBodyAxes() {
        val airy = VariableFontFactory.defaultCustomAxesFor(FontPreset.AIRY)
        assertEquals(400, airy.weight)
        assertEquals(110f, airy.width, 0.001f)
        assertEquals(50f, airy.roundness, 0.001f)

        val compact = VariableFontFactory.defaultCustomAxesFor(FontPreset.COMPACT)
        assertEquals(500, compact.weight)
        assertEquals(90f, compact.width, 0.001f)
        assertEquals(10f, compact.roundness, 0.001f)
    }

    @Test
    fun snapFontAxisValue_snapsToStepAndGuardsBoundariesAndNonFinite() {
        assertEquals(550f, snapFontAxisValue(549.9f, 100f..1000f, 50f), 0.001f)
        assertEquals(100f, snapFontAxisValue(10f, 100f..1000f, 50f), 0.001f)
        assertEquals(1000f, snapFontAxisValue(1500f, 100f..1000f, 50f), 0.001f)
        assertEquals(50f, snapFontAxisValue(25f, 50f..150f, 5f), 0.001f)
        assertEquals(105f, snapFontAxisValue(103.8f, 50f..150f, 5f), 0.001f)
        assertEquals(50f, snapFontAxisValue(Float.NaN, 50f..150f, 5f), 0.001f)
        assertEquals(0f, snapFontAxisValue(Float.POSITIVE_INFINITY, 0f..100f, 5f), 0.001f)
    }
}
