package com.smokingtracker.ui.achievements.share

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smokingtracker.AchievementCategory
import com.smokingtracker.R
import com.smokingtracker.ui.components.BadgeMedallion
import com.smokingtracker.ui.components.badgeShape
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BoxScope.ShareCardBackdropSilhouettes(
    achievementId: String,
    category: AchievementCategory,
    palette: ShareCardPalette,
) {
    val topBlobShape = when (category) {
        AchievementCategory.LOGIN, AchievementCategory.SECRET -> MaterialShapes.Sunny.toShape()
        AchievementCategory.NO_SMOKE, AchievementCategory.WILLPOWER -> MaterialShapes.Cookie12Sided.toShape()
    }
    val bottomBlobShape = badgeShape(achievementId)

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
}

@Composable
internal fun ShareCardHeaderPills(
    data: AchievementShareCardData,
    palette: ShareCardPalette,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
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
}

@Composable
internal fun ShareCardTrophyBlock(
    data: AchievementShareCardData,
    layoutSpec: ShareCardLayoutSpec,
    palette: ShareCardPalette,
    modifier: Modifier = Modifier,
) {
    if (palette.heroSurfaceColor != null) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = palette.heroSurfaceColor,
            modifier = modifier.fillMaxWidth(),
        ) {
            ShareCardTrophyContent(
                data = data,
                layoutSpec = layoutSpec,
                palette = palette,
            )
        }
    } else {
        ShareCardTrophyContent(
            data = data,
            layoutSpec = layoutSpec,
            palette = palette,
            modifier = modifier,
        )
    }
}

@Composable
private fun ShareCardTrophyContent(
    data: AchievementShareCardData,
    layoutSpec: ShareCardLayoutSpec,
    palette: ShareCardPalette,
    modifier: Modifier = Modifier,
) {
    val isStory = layoutSpec.isStory
    Column(
        modifier = modifier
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
            size = layoutSpec.medalSize,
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
            ShareCardUnlockDateRow(
                unlockTimestamp = unlockTimestamp,
                palette = palette,
            )
        }

        if (layoutSpec.displayStreak) {
            ShareCardStreakPill(
                streakDays = data.smokeFreeStreakDays,
                palette = palette,
            )
        }
    }
}

@Composable
private fun ShareCardUnlockDateRow(
    unlockTimestamp: Long,
    palette: ShareCardPalette,
) {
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

@Composable
private fun ShareCardStreakPill(
    streakDays: Int,
    palette: ShareCardPalette,
) {
    val streakDaysLabel = pluralStringResource(
        R.plurals.ach_streak_days,
        streakDays,
        streakDays,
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ShareCardFooterDock(
    qrSize: Dp,
    palette: ShareCardPalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.largeIncreased,
        color = palette.footerBg,
        border = palette.footerBorder,
        modifier = modifier.fillMaxWidth(),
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

            SmokingYouQrBadge(qrSize = qrSize)
        }
    }
}
