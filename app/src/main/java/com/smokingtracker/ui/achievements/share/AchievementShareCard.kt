package com.smokingtracker.ui.achievements.share

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.smokingtracker.data.ColorPreset
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.resolveAppColorScheme

@Composable
fun AchievementShareCard(
    data: AchievementShareCardData,
    format: ShareCardFormat,
    style: ShareCardStyle,
    showStreak: Boolean,
    colorPreset: ColorPreset,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentScheme = MaterialTheme.colorScheme
    val lightScheme = remember(context, colorPreset) {
        resolveAppColorScheme(context = context, colorPreset = colorPreset, useDarkTheme = false)
    }
    val darkScheme = remember(context, colorPreset) {
        resolveAppColorScheme(context = context, colorPreset = colorPreset, useDarkTheme = true)
    }
    val palette = remember(style, data.achievement.category, currentScheme, lightScheme, darkScheme) {
        resolveShareCardPalette(
            style = style,
            category = data.achievement.category,
            currentScheme = currentScheme,
            lightScheme = lightScheme,
            darkScheme = darkScheme,
        )
    }
    val layoutSpec = resolveShareCardLayoutSpec(
        format = format,
        showStreak = showStreak,
        smokeFreeStreakDays = data.smokeFreeStreakDays,
    )

    val contentPaddingModifier = if (layoutSpec.isStory) {
        // custom: Stories top/bottom safe zones so platform chrome never covers badges or QR
        Modifier.padding(start = Spacing.xl, end = Spacing.xl, top = 72.dp, bottom = 84.dp)
    } else {
        Modifier.padding(Spacing.xl)
    }

    Box(
        modifier = modifier
            .size(format.widthDp, format.heightDp)
            .background(palette.backdropBrush)
            .clipToBounds(),
    ) {
        ShareCardBackdropSilhouettes(
            achievementId = data.achievement.id,
            category = data.achievement.category,
            palette = palette,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(contentPaddingModifier),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ShareCardHeaderPills(data = data, palette = palette)

            Spacer(modifier = Modifier.height(Spacing.md))
            Spacer(modifier = Modifier.weight(1f))

            ShareCardTrophyBlock(
                data = data,
                layoutSpec = layoutSpec,
                palette = palette,
            )

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(Spacing.md))

            ShareCardFooterDock(
                qrSize = layoutSpec.qrSize,
                palette = palette,
            )
        }
    }
}
