package com.smokingtracker.ui.achievements.share

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.smokingtracker.AchievementCategory
import com.smokingtracker.AchievementData
import com.smokingtracker.R
import com.smokingtracker.data.ColorPreset
import com.smokingtracker.ui.components.BadgeMedallion
import com.smokingtracker.ui.components.badgeShape
import com.smokingtracker.ui.theme.AppTheme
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
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.resolveAppColorScheme
import com.smokingtracker.util.LocalizedDateTimeFormatter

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

private fun categoryAccentColor(category: AchievementCategory, scheme: ColorScheme): Color =
    when (category) {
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
    val accent = categoryAccentColor(
        category = category,
        scheme = when (style) {
            ShareCardStyle.DARK -> darkScheme
            ShareCardStyle.LIGHT -> lightScheme
            ShareCardStyle.TONAL, ShareCardStyle.CATEGORY -> currentScheme
        },
    )

    return when (style) {
        ShareCardStyle.TONAL -> ShareCardPalette(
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

        ShareCardStyle.DARK -> ShareCardPalette(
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

        ShareCardStyle.LIGHT -> ShareCardPalette(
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

        ShareCardStyle.CATEGORY -> {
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
            ShareCardPalette(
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
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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

    val isStory = format == ShareCardFormat.STORY_9_16
    val displayStreak = showStreak && data.smokeFreeStreakDays > 0
    val medalSize = when {
        isStory -> 132.dp
        displayStreak -> 96.dp
        else -> 112.dp
    }
    val topBlobShape = when (data.achievement.category) {
        AchievementCategory.LOGIN, AchievementCategory.SECRET -> MaterialShapes.Sunny.toShape()
        AchievementCategory.NO_SMOKE, AchievementCategory.WILLPOWER -> MaterialShapes.Cookie12Sided.toShape()
    }
    val bottomBlobShape = badgeShape(data.achievement.id)
    val contentPaddingModifier = if (isStory) {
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
        // Decorative oversized M3E organic silhouettes clipped cleanly to card edges.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 72.dp, y = (-64).dp)
                .size(220.dp)
                .background(color = palette.blobTopColor, shape = topBlobShape),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-84).dp, y = 76.dp)
                .size(240.dp)
                .background(color = palette.blobBottomColor, shape = bottomBlobShape),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(contentPaddingModifier),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top header pills: category & collection progress.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.pillBg,
                    contentColor = if (data.achievement.isSecret) palette.pillAccentFg else palette.pillFg,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        if (data.achievement.isSecret) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = stringResource(data.achievement.category.titleResId),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.size(Spacing.sm))

                Surface(
                    shape = CircleShape,
                    color = palette.pillBg,
                    contentColor = palette.pillFg,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = palette.pillAccentFg,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${data.unlockedCount} / ${data.totalCount}",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(Spacing.md))
            Spacer(modifier = Modifier.weight(1f))

            // Central trophy block (wrapped in white extraLarge card in LIGHT style only).
            val trophyContent: @Composable () -> Unit = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (palette.heroSurfaceColor != null) Spacing.lg else Spacing.xs,
                            vertical = if (palette.heroSurfaceColor != null) Spacing.lg else Spacing.sm,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isStory) Spacing.lg else Spacing.md),
                ) {
                    BadgeMedallion(
                        id = data.achievement.id,
                        category = data.achievement.category,
                        isUnlocked = true,
                        isSecret = data.achievement.isSecret,
                        size = medalSize,
                        modifier = Modifier.drawBehind {
                            val haloRadius = (size.minDimension / 2f) * 1.48f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(palette.haloColor, Color.Transparent),
                                    center = center,
                                    radius = haloRadius,
                                ),
                                radius = haloRadius,
                                center = center,
                            )
                        },
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Text(
                            text = stringResource(data.achievement.titleResId),
                            style = (if (isStory) {
                                MaterialTheme.typography.headlineMedium
                            } else {
                                MaterialTheme.typography.headlineSmall
                            }).copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.titleColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(data.achievement.descResId),
                            style = if (isStory) {
                                MaterialTheme.typography.bodyLarge
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                            color = palette.bodyColor,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    val unlockTimestamp = data.unlockTimestamp
                    if (unlockTimestamp != null && unlockTimestamp > 0L) {
                        val locale = LocalLocale.current.platformLocale
                        val formattedDate = remember(unlockTimestamp, locale) {
                            LocalizedDateTimeFormatter.formatFullDate(unlockTimestamp, locale)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = palette.pillAccentFg,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.ach_unlocked_date, formattedDate),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.bodyColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (displayStreak) {
                        val streakDaysLabel = pluralStringResource(
                            R.plurals.ach_streak_days,
                            data.smokeFreeStreakDays,
                            data.smokeFreeStreakDays,
                        )
                        Surface(
                            shape = CircleShape,
                            color = palette.streakBg,
                            contentColor = palette.streakFg,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "$streakDaysLabel · ${stringResource(R.string.ach_streak_smokefree)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (palette.heroSurfaceColor != null) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = palette.heroSurfaceColor,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    trophyContent()
                }
            } else {
                trophyContent()
            }

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(Spacing.md))

            // Brand footer dock with app emblem, short GitHub URL, and scannable QR code.
            Surface(
                shape = MaterialTheme.shapes.largeIncreased,
                color = palette.footerBg,
                border = palette.footerBorder,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Surface(
                        shape = MaterialShapes.Cookie12Sided.toShape(),
                        color = palette.logoContainerColor,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = null,
                                modifier = Modifier.size(44.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.footerTitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_github),
                                contentDescription = null,
                                tint = palette.footerSubtitleColor,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = SMOKING_YOU_REPO_SLUG,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.footerSubtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    SmokingYouQrBadge(qrSize = if (isStory) 52.dp else 48.dp)
                }
            }
        }
    }
}

private val PreviewNoSmokeData = AchievementShareCardData(
    achievement = AchievementData(
        id = "nosmoke_1m",
        titleResId = R.string.ach_nosmoke_1m_title,
        descResId = R.string.ach_nosmoke_1m_desc,
        category = AchievementCategory.NO_SMOKE,
    ),
    unlockTimestamp = 1798200000000L,
    smokeFreeStreakDays = 34,
    unlockedCount = 12,
    totalCount = 21,
)

private val PreviewSecretData = AchievementShareCardData(
    achievement = AchievementData(
        id = "secret_archivist",
        titleResId = R.string.ach_archivist_title,
        descResId = R.string.ach_archivist_desc,
        category = AchievementCategory.SECRET,
        isSecret = true,
    ),
    unlockTimestamp = 1798200000000L,
    smokeFreeStreakDays = 14,
    unlockedCount = 8,
    totalCount = 21,
)

@Preview(name = "Tonal 4:5 Light")
@Preview(name = "Tonal 4:5 Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ShareCardTonalPreview() {
    AppTheme {
        AchievementShareCard(
            data = PreviewNoSmokeData,
            format = ShareCardFormat.POST_4_5,
            style = ShareCardStyle.TONAL,
            showStreak = true,
            colorPreset = ColorPreset.SYSTEM,
        )
    }
}

@Preview(name = "Dark 4:5")
@Composable
private fun ShareCardDarkPreview() {
    AppTheme {
        AchievementShareCard(
            data = PreviewNoSmokeData,
            format = ShareCardFormat.POST_4_5,
            style = ShareCardStyle.DARK,
            showStreak = true,
            colorPreset = ColorPreset.SYSTEM,
        )
    }
}

@Preview(name = "Light 4:5")
@Composable
private fun ShareCardLightPreview() {
    AppTheme {
        AchievementShareCard(
            data = PreviewNoSmokeData,
            format = ShareCardFormat.POST_4_5,
            style = ShareCardStyle.LIGHT,
            showStreak = true,
            colorPreset = ColorPreset.SYSTEM,
        )
    }
}

@Preview(name = "Category 9:16 Secret")
@Composable
private fun ShareCardCategoryStorySecretPreview() {
    AppTheme {
        AchievementShareCard(
            data = PreviewSecretData,
            format = ShareCardFormat.STORY_9_16,
            style = ShareCardStyle.CATEGORY,
            showStreak = true,
            colorPreset = ColorPreset.SYSTEM,
        )
    }
}
