package com.smokingtracker.ui.achievements.share

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.smokingtracker.AchievementCategory
import com.smokingtracker.ui.theme.MedalCardOnDark
import com.smokingtracker.ui.theme.MedalLoginEnd
import com.smokingtracker.ui.theme.MedalNoSmokeEnd
import com.smokingtracker.ui.theme.MedalSecretStart
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AchievementShareCardPaletteTest {

    private val currentScheme = lightColorScheme(
        primary = Color(0xFF1155AA),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD0E4FF),
        onPrimaryContainer = Color(0xFF001C3A),
        secondaryContainer = Color(0xFFD5E3F0),
        surface = Color(0xFFFAF9FD),
        surfaceContainer = Color(0xFFF0EFF4),
        surfaceContainerLow = Color(0xFFF5F4F9),
        onSurface = Color(0xFF1A1C20),
        onSurfaceVariant = Color(0xFF43474E),
    )

    private val lightScheme = lightColorScheme(
        primary = Color(0xFF228833),
        primaryContainer = Color(0xFFC8F0CD),
        onPrimaryContainer = Color(0xFF002107),
        surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF3F8F3),
        surfaceContainerHighest = Color(0xFFDEE6DF),
        onSurface = Color(0xFF191C19),
        onSurfaceVariant = Color(0xFF414942),
    )

    private val darkScheme = darkColorScheme(
        primary = Color(0xFFCC4488),
        primaryContainer = Color(0xFF551133),
        onPrimaryContainer = Color(0xFFFFD8E8),
        surfaceContainerLowest = Color(0xFF0C0A0C),
        surfaceContainerHigh = Color(0xFF2B2629),
        onSurface = Color(0xFFEDE8EB),
        onSurfaceVariant = Color(0xFFD0C4CC),
    )

    @Test
    fun `resolveCategoryAccentColor maps every category and uses scheme primary for willpower`() {
        assertEquals(MedalNoSmokeEnd, resolveCategoryAccentColor(AchievementCategory.NO_SMOKE, currentScheme))
        assertEquals(MedalLoginEnd, resolveCategoryAccentColor(AchievementCategory.LOGIN, currentScheme))
        assertEquals(MedalSecretStart, resolveCategoryAccentColor(AchievementCategory.SECRET, currentScheme))
        assertEquals(currentScheme.primary, resolveCategoryAccentColor(AchievementCategory.WILLPOWER, currentScheme))
        assertEquals(lightScheme.primary, resolveCategoryAccentColor(AchievementCategory.WILLPOWER, lightScheme))
        assertEquals(darkScheme.primary, resolveCategoryAccentColor(AchievementCategory.WILLPOWER, darkScheme))
    }

    @Test
    fun `resolveShareCardPalette applies style-specific tokens and invariants across all categories`() {
        for (style in ShareCardStyle.entries) {
            for (category in AchievementCategory.entries) {
                val palette = resolveShareCardPalette(
                    style = style,
                    category = category,
                    currentScheme = currentScheme,
                    lightScheme = lightScheme,
                    darkScheme = darkScheme,
                )

                val expectedAccent = when (style) {
                    ShareCardStyle.DARK -> resolveCategoryAccentColor(category, darkScheme)
                    ShareCardStyle.LIGHT -> resolveCategoryAccentColor(category, lightScheme)
                    ShareCardStyle.TONAL, ShareCardStyle.CATEGORY -> resolveCategoryAccentColor(category, currentScheme)
                }

                when (style) {
                    ShareCardStyle.TONAL -> {
                        assertNull(palette.heroSurfaceColor)
                        assertNull(palette.footerBorder)
                        assertEquals(currentScheme.onPrimaryContainer, palette.titleColor)
                        assertEquals(currentScheme.primary, palette.streakBg)
                        assertEquals(currentScheme.onPrimary, palette.streakFg)
                        assertEquals(expectedAccent.copy(alpha = 0.26f), palette.haloColor)
                    }
                    ShareCardStyle.DARK -> {
                        assertNull(palette.heroSurfaceColor)
                        assertNull(palette.footerBorder)
                        assertEquals(darkScheme.onSurface, palette.titleColor)
                        assertEquals(darkScheme.primaryContainer, palette.streakBg)
                        assertEquals(darkScheme.onPrimaryContainer, palette.streakFg)
                        assertEquals(expectedAccent.copy(alpha = 0.36f), palette.haloColor)
                    }
                    ShareCardStyle.LIGHT -> {
                        assertEquals(lightScheme.surfaceContainer, palette.heroSurfaceColor)
                        assertNull(palette.footerBorder)
                        assertEquals(lightScheme.onSurface, palette.titleColor)
                        assertEquals(lightScheme.primaryContainer, palette.streakBg)
                        assertEquals(lightScheme.onPrimaryContainer, palette.streakFg)
                        assertEquals(expectedAccent.copy(alpha = 0.24f), palette.haloColor)
                    }
                    ShareCardStyle.CATEGORY -> {
                        assertNull(palette.heroSurfaceColor)
                        assertNotNull(palette.footerBorder)
                        assertEquals(1.dp, palette.footerBorder?.width)
                        assertEquals(MedalCardOnDark, palette.titleColor)
                        assertEquals(MedalCardOnDark, palette.pillFg)
                        assertEquals(MedalCardOnDark, palette.pillAccentFg)
                        assertEquals(MedalCardOnDark, palette.streakFg)
                        assertEquals(expectedAccent.copy(alpha = 0.42f), palette.haloColor)
                    }
                }
            }
        }
    }

    @Test
    fun `resolveShareCardLayoutSpec calculates sizes and streak visibility for both formats`() {
        val storyWithStreak = resolveShareCardLayoutSpec(
            format = ShareCardFormat.STORY_9_16,
            showStreak = true,
            smokeFreeStreakDays = 10,
        )
        assertTrue(storyWithStreak.isStory)
        assertTrue(storyWithStreak.displayStreak)
        assertEquals(132.dp, storyWithStreak.medalSize)
        assertEquals(52.dp, storyWithStreak.qrSize)

        val storyHiddenStreak = resolveShareCardLayoutSpec(
            format = ShareCardFormat.STORY_9_16,
            showStreak = false,
            smokeFreeStreakDays = 10,
        )
        assertTrue(storyHiddenStreak.isStory)
        assertFalse(storyHiddenStreak.displayStreak)
        assertEquals(132.dp, storyHiddenStreak.medalSize)
        assertEquals(52.dp, storyHiddenStreak.qrSize)

        val postWithStreak = resolveShareCardLayoutSpec(
            format = ShareCardFormat.POST_4_5,
            showStreak = true,
            smokeFreeStreakDays = 7,
        )
        assertFalse(postWithStreak.isStory)
        assertTrue(postWithStreak.displayStreak)
        assertEquals(96.dp, postWithStreak.medalSize)
        assertEquals(48.dp, postWithStreak.qrSize)

        val postZeroStreak = resolveShareCardLayoutSpec(
            format = ShareCardFormat.POST_4_5,
            showStreak = true,
            smokeFreeStreakDays = 0,
        )
        assertFalse(postZeroStreak.displayStreak)
        assertEquals(112.dp, postZeroStreak.medalSize)
        assertEquals(48.dp, postZeroStreak.qrSize)

        val postNegativeStreak = resolveShareCardLayoutSpec(
            format = ShareCardFormat.POST_4_5,
            showStreak = true,
            smokeFreeStreakDays = -3,
        )
        assertFalse(postNegativeStreak.displayStreak)
        assertEquals(112.dp, postNegativeStreak.medalSize)

        val postDisabledStreak = resolveShareCardLayoutSpec(
            format = ShareCardFormat.POST_4_5,
            showStreak = false,
            smokeFreeStreakDays = 30,
        )
        assertFalse(postDisabledStreak.displayStreak)
        assertEquals(112.dp, postDisabledStreak.medalSize)
    }
}
