package com.smokingtracker.ui.achievements.share

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smokingtracker.AchievementCategory
import com.smokingtracker.ui.theme.MedalCardLoginAbyss
import com.smokingtracker.ui.theme.MedalCardLoginDeep
import com.smokingtracker.ui.theme.MedalCardNoSmokeAbyss
import com.smokingtracker.ui.theme.MedalCardNoSmokeDeep
import com.smokingtracker.ui.theme.MedalCardOnDark
import com.smokingtracker.ui.theme.MedalCardSecretAbyss
import com.smokingtracker.ui.theme.MedalCardSecretDeep
import com.smokingtracker.ui.theme.MedalCardWillpowerAbyss
import com.smokingtracker.ui.theme.MedalCardWillpowerDeep
import com.smokingtracker.ui.theme.MedalLoginEnd
import com.smokingtracker.ui.theme.MedalLoginStart
import com.smokingtracker.ui.theme.MedalNoSmokeEnd
import com.smokingtracker.ui.theme.MedalNoSmokeStart
import com.smokingtracker.ui.theme.MedalSecretEnd
import com.smokingtracker.ui.theme.MedalSecretStart

data class ShareCardPalette(
    val backdropBrush: Brush,
    val blobTopColor: Color,
    val blobBottomColor: Color,
    val haloColor: Color,
    val heroSurfaceColor: Color?,
    val pillBg: Color,
    val pillFg: Color,
    val pillAccentFg: Color,
    val streakBg: Color,
    val streakFg: Color,
    val titleColor: Color,
    val bodyColor: Color,
    val footerBg: Color,
    val footerBorder: BorderStroke?,
    val footerTitleColor: Color,
    val footerSubtitleColor: Color,
    val logoContainerColor: Color,
)

internal data class ShareCardLayoutSpec(
    val isStory: Boolean,
    val displayStreak: Boolean,
    val medalSize: Dp,
    val qrSize: Dp,
)

internal fun resolveShareCardLayoutSpec(
    format: ShareCardFormat,
    showStreak: Boolean,
    smokeFreeStreakDays: Int,
): ShareCardLayoutSpec {
    val isStory = format == ShareCardFormat.STORY_9_16
    val displayStreak = showStreak && smokeFreeStreakDays > 0
    val medalSize = when {
        isStory -> 132.dp
        displayStreak -> 96.dp
        else -> 112.dp
    }
    val qrSize = if (isStory) 52.dp else 48.dp
    return ShareCardLayoutSpec(
        isStory = isStory,
        displayStreak = displayStreak,
        medalSize = medalSize,
        qrSize = qrSize,
    )
}

internal fun resolveCategoryAccentColor(
    category: AchievementCategory,
    scheme: ColorScheme,
): Color = when (category) {
    AchievementCategory.NO_SMOKE -> MedalNoSmokeEnd
    AchievementCategory.LOGIN -> MedalLoginEnd
    AchievementCategory.WILLPOWER -> scheme.primary
    AchievementCategory.SECRET -> MedalSecretStart
}

fun resolveShareCardPalette(
    style: ShareCardStyle,
    category: AchievementCategory,
    currentScheme: ColorScheme,
    lightScheme: ColorScheme,
    darkScheme: ColorScheme,
): ShareCardPalette {
    val accent = resolveCategoryAccentColor(
        category = category,
        scheme = when (style) {
            ShareCardStyle.DARK -> darkScheme
            ShareCardStyle.LIGHT -> lightScheme
            ShareCardStyle.TONAL, ShareCardStyle.CATEGORY -> currentScheme
        },
    )

    return when (style) {
        ShareCardStyle.TONAL -> tonalShareCardPalette(currentScheme, accent)
        ShareCardStyle.DARK -> darkShareCardPalette(darkScheme, accent)
        ShareCardStyle.LIGHT -> lightShareCardPalette(lightScheme, accent)
        ShareCardStyle.CATEGORY -> categoryShareCardPalette(category, currentScheme, accent)
    }
}

private fun tonalShareCardPalette(
    currentScheme: ColorScheme,
    accent: Color,
): ShareCardPalette = ShareCardPalette(
    backdropBrush = Brush.linearGradient(
        colors = listOf(
            lerp(currentScheme.primaryContainer, currentScheme.surfaceContainerLow, 0.25f),
            lerp(currentScheme.secondaryContainer, currentScheme.surfaceContainer, 0.20f),
        ),
        start = Offset.Zero,
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
    ),
    blobTopColor = currentScheme.primary.copy(alpha = 0.22f),
    blobBottomColor = currentScheme.tertiary.copy(alpha = 0.18f),
    haloColor = accent.copy(alpha = 0.26f),
    heroSurfaceColor = null,
    pillBg = currentScheme.surface.copy(alpha = 0.42f),
    pillFg = currentScheme.onPrimaryContainer,
    pillAccentFg = currentScheme.primary,
    streakBg = currentScheme.primary,
    streakFg = currentScheme.onPrimary,
    titleColor = currentScheme.onPrimaryContainer,
    bodyColor = currentScheme.onPrimaryContainer.copy(alpha = 0.80f),
    footerBg = currentScheme.surfaceContainer.copy(alpha = 0.88f),
    footerBorder = null,
    footerTitleColor = currentScheme.onSurface,
    footerSubtitleColor = currentScheme.onSurfaceVariant,
    logoContainerColor = currentScheme.primaryContainer,
)

private fun darkShareCardPalette(
    darkScheme: ColorScheme,
    accent: Color,
): ShareCardPalette = ShareCardPalette(
    backdropBrush = Brush.verticalGradient(
        colors = listOf(
            lerp(darkScheme.surfaceContainerLowest, accent, 0.16f),
            darkScheme.surfaceContainerLowest,
            lerp(darkScheme.surfaceContainerLowest, darkScheme.primaryContainer, 0.24f),
        ),
    ),
    blobTopColor = accent.copy(alpha = 0.14f),
    blobBottomColor = darkScheme.primary.copy(alpha = 0.10f),
    haloColor = accent.copy(alpha = 0.36f),
    heroSurfaceColor = null,
    pillBg = darkScheme.surfaceContainerHigh.copy(alpha = 0.92f),
    pillFg = darkScheme.onSurfaceVariant,
    pillAccentFg = darkScheme.primary,
    streakBg = darkScheme.primaryContainer,
    streakFg = darkScheme.onPrimaryContainer,
    titleColor = darkScheme.onSurface,
    bodyColor = darkScheme.onSurfaceVariant,
    footerBg = darkScheme.surfaceContainerHigh.copy(alpha = 0.88f),
    footerBorder = null,
    footerTitleColor = darkScheme.onSurface,
    footerSubtitleColor = darkScheme.onSurfaceVariant,
    logoContainerColor = darkScheme.primaryContainer,
)

private fun lightShareCardPalette(
    lightScheme: ColorScheme,
    accent: Color,
): ShareCardPalette = ShareCardPalette(
    backdropBrush = Brush.linearGradient(
        colors = listOf(
            lightScheme.surfaceContainerLow,
            lerp(lightScheme.surfaceContainerLow, lightScheme.primaryContainer, 0.32f),
        ),
        start = Offset.Zero,
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
    ),
    blobTopColor = lightScheme.primaryContainer.copy(alpha = 0.55f),
    blobBottomColor = lightScheme.tertiaryContainer.copy(alpha = 0.45f),
    haloColor = accent.copy(alpha = 0.24f),
    heroSurfaceColor = lightScheme.surfaceContainer,
    pillBg = lightScheme.surfaceContainerHighest.copy(alpha = 0.9f),
    pillFg = lightScheme.onSurfaceVariant,
    pillAccentFg = lightScheme.primary,
    streakBg = lightScheme.primaryContainer,
    streakFg = lightScheme.onPrimaryContainer,
    titleColor = lightScheme.onSurface,
    bodyColor = lightScheme.onSurfaceVariant,
    footerBg = lerp(lightScheme.surfaceContainer, lightScheme.primaryContainer, 0.22f),
    footerBorder = null,
    footerTitleColor = lightScheme.onSurface,
    footerSubtitleColor = lightScheme.onSurfaceVariant,
    logoContainerColor = lightScheme.primaryContainer,
)

private fun categoryShareCardPalette(
    category: AchievementCategory,
    currentScheme: ColorScheme,
    accent: Color,
): ShareCardPalette {
    val (topStop, midStop, bottomStop) = when (category) {
        AchievementCategory.NO_SMOKE -> Triple(
            lerp(MedalCardNoSmokeDeep, MedalNoSmokeStart, 0.42f),
            MedalCardNoSmokeDeep,
            MedalCardNoSmokeAbyss,
        )
        AchievementCategory.LOGIN -> Triple(
            lerp(MedalCardLoginDeep, MedalLoginStart, 0.40f),
            MedalCardLoginDeep,
            MedalCardLoginAbyss,
        )
        AchievementCategory.WILLPOWER -> Triple(
            lerp(MedalCardWillpowerDeep, currentScheme.primary, 0.40f),
            MedalCardWillpowerDeep,
            MedalCardWillpowerAbyss,
        )
        AchievementCategory.SECRET -> Triple(
            lerp(MedalCardSecretDeep, MedalSecretStart, 0.45f),
            lerp(MedalCardSecretDeep, MedalSecretEnd, 0.22f),
            MedalCardSecretAbyss,
        )
    }
    return ShareCardPalette(
        backdropBrush = Brush.verticalGradient(listOf(topStop, midStop, bottomStop)),
        blobTopColor = MedalCardOnDark.copy(alpha = 0.08f),
        blobBottomColor = accent.copy(alpha = 0.22f),
        haloColor = accent.copy(alpha = 0.42f),
        heroSurfaceColor = null,
        pillBg = MedalCardOnDark.copy(alpha = 0.14f),
        pillFg = MedalCardOnDark,
        pillAccentFg = MedalCardOnDark,
        streakBg = accent.copy(alpha = 0.28f),
        streakFg = MedalCardOnDark,
        titleColor = MedalCardOnDark,
        bodyColor = MedalCardOnDark.copy(alpha = 0.80f),
        footerBg = Color.Black.copy(alpha = 0.28f),
        footerBorder = BorderStroke(1.dp, MedalCardOnDark.copy(alpha = 0.14f)),
        footerTitleColor = MedalCardOnDark,
        footerSubtitleColor = MedalCardOnDark.copy(alpha = 0.78f),
        logoContainerColor = MedalCardOnDark.copy(alpha = 0.16f),
    )
}
