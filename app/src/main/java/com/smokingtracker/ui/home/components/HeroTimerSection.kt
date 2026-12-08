package com.smokingtracker.ui.home.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.smokingtracker.AchievementsManager
import com.smokingtracker.R
import com.smokingtracker.SmokeFreeTimerFormatter
import com.smokingtracker.ui.components.badgeIcon
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.subContainer
import kotlinx.coroutines.delay

@Composable
fun HeroTimerSection(
    lastEntryTimestamp: Long?,
    modifier: Modifier = Modifier,
    isSmokeFreeMode: Boolean = false,
    unlockedAchievements: Set<String> = emptySet(),
    showMilestone: Boolean = true,
    vibrationEnabled: Boolean = true,
    onMilestoneClick: (() -> Unit)? = null,
    onMilestoneReached: (() -> Unit)? = null,
    currentTimeMillis: () -> Long = { System.currentTimeMillis() }
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val locale = LocalLocale.current.platformLocale
    val haptic = LocalHapticFeedback.current
    val isInspectionMode = LocalInspectionMode.current

    val currentTimeProvider by rememberUpdatedState(currentTimeMillis)
    val currentUnlocked by rememberUpdatedState(unlockedAchievements)
    val currentShowMilestone by rememberUpdatedState(showMilestone)
    val currentOnMilestoneReached by rememberUpdatedState(onMilestoneReached)

    var resumeTick by remember { mutableIntStateOf(0) }
    var wasPaused by remember { mutableStateOf(false) }

    if (!isInspectionMode) {
        LifecycleResumeEffect(lastEntryTimestamp) {
            if (wasPaused) {
                wasPaused = false
                resumeTick++
            }
            onPauseOrDispose {
                wasPaused = true
            }
        }
    }

    var nowMillis by remember(lastEntryTimestamp, resumeTick) {
        mutableLongStateOf(currentTimeProvider())
    }
    var lastTriggeredUnlockId by remember(lastEntryTimestamp) {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(lastEntryTimestamp, resumeTick, isInspectionMode) {
        if (isInspectionMode || lastEntryTimestamp == null) return@LaunchedEffect
        while (true) {
            val currentNow = currentTimeProvider()
            nowMillis = currentNow
            val diff = currentNow - lastEntryTimestamp
            val reachedLockedId = if (currentShowMilestone) {
                AchievementsManager.findFirstReachedLockedNoSmokeId(
                    elapsedMillis = diff,
                    unlockedAchievements = currentUnlocked
                )
            } else {
                null
            }
            if (reachedLockedId != null && reachedLockedId != lastTriggeredUnlockId) {
                lastTriggeredUnlockId = reachedLockedId
                currentOnMilestoneReached?.invoke()
            }
            delay(SmokeFreeTimerFormatter.nextTickDelayMillis(diff))
        }
    }

    val diffMillis = remember(lastEntryTimestamp, nowMillis) {
        lastEntryTimestamp?.let { nowMillis - it }
    }

    val startTrackingText = stringResource(R.string.start_tracking)
    val timePassedText = remember(diffMillis, resources, locale, startTrackingText) {
        if (diffMillis == null) {
            startTrackingText
        } else {
            SmokeFreeTimerFormatter.formatElapsed(
                elapsedMillis = diffMillis,
                resources = resources,
                locale = locale
            )
        }
    }

    val nextMilestone = remember(diffMillis, unlockedAchievements) {
        diffMillis?.takeIf { it >= 0L }?.let { elapsed ->
            AchievementsManager.nextNoSmokeMilestone(
                elapsedMillis = elapsed,
                unlockedAchievements = unlockedAchievements
            )
        }
    }

    // custom: infinite pulse
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            // custom: infinite pulse
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .graphicsLayer { alpha = pulseAlpha }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
            Text(
                text = stringResource(
                    if (isSmokeFreeMode) R.string.time_smoke_free_label else R.string.time_past_label
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
        Spacer(modifier = Modifier.height(Spacing.sm))
        val baseHeroStyle = when {
            timePassedText.length > 16 -> MaterialTheme.typography.headlineMedium
            timePassedText.length > 10 -> MaterialTheme.typography.headlineLarge
            else -> MaterialTheme.typography.displayMedium
        }
        val heroTextStyle = baseHeroStyle.copy(
            fontWeight = FontWeight.ExtraBold,
            fontFeatureSettings = "tnum"
        )
        Text(
            text = timePassedText,
            style = heroTextStyle,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        val motion = MaterialTheme.motionScheme
        AnimatedVisibility(
            visible = showMilestone && nextMilestone != null,
            enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
        ) {
            val milestone = nextMilestone ?: return@AnimatedVisibility
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(Spacing.xs))
                val milestoneTitle = stringResource(milestone.achievement.titleResId)
                val remainingStr = remember(milestone.remainingMs, resources, locale) {
                    SmokeFreeTimerFormatter.formatRemaining(
                        remainingMillis = milestone.remainingMs,
                        resources = resources,
                        locale = locale
                    )
                }
                val pillText = if (milestone.allMilestonesCompleted || remainingStr == null) {
                    stringResource(R.string.home_timer_all_milestones)
                } else {
                    stringResource(R.string.home_timer_next_milestone, milestoneTitle, remainingStr)
                }
                val pillContainerColor = if (milestone.allMilestonesCompleted) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.subContainer
                }
                val pillContentColor = if (milestone.allMilestonesCompleted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }

                Surface(
                    onClick = {
                        if (onMilestoneClick != null) {
                            HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                            onMilestoneClick()
                        }
                    },
                    enabled = onMilestoneClick != null,
                    shape = CircleShape,
                    color = pillContainerColor,
                    contentColor = pillContentColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Icon(
                            imageVector = badgeIcon(
                                id = milestone.achievement.id,
                                isSecret = false,
                                isUnlocked = true
                            ),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = pillText,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (onMilestoneClick != null) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val PREVIEW_NOW_MS = 1_765_000_000_000L

@Preview(name = "No entries - Light", showBackground = true)
@Preview(name = "No entries - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun HeroTimerSectionEmptyPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            HeroTimerSection(
                lastEntryTimestamp = null,
                modifier = Modifier.padding(Spacing.lg),
                currentTimeMillis = { PREVIEW_NOW_MS }
            )
        }
    }
}

@Preview(name = "Under 1 hour", showBackground = true)
@Composable
private fun HeroTimerSectionMinutesPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            HeroTimerSection(
                lastEntryTimestamp = PREVIEW_NOW_MS - (18 * 60_000L + 42_000L),
                onMilestoneClick = {},
                modifier = Modifier.padding(Spacing.lg),
                currentTimeMillis = { PREVIEW_NOW_MS }
            )
        }
    }
}

@Preview(name = "Under 24 hours", showBackground = true)
@Composable
private fun HeroTimerSectionHoursPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            HeroTimerSection(
                lastEntryTimestamp = PREVIEW_NOW_MS - (4 * 3_600_000L + 12 * 60_000L + 8_000L),
                onMilestoneClick = {},
                modifier = Modifier.padding(Spacing.lg),
                currentTimeMillis = { PREVIEW_NOW_MS }
            )
        }
    }
}

@Preview(name = "Days & Hours - Light", showBackground = true)
@Preview(name = "Days & Hours - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun HeroTimerSectionDaysPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            HeroTimerSection(
                lastEntryTimestamp = PREVIEW_NOW_MS - (593 * 3_600_000L + 37 * 60_000L),
                unlockedAchievements = setOf("nosmoke_1d", "nosmoke_3d", "nosmoke_1w"),
                onMilestoneClick = {},
                modifier = Modifier.padding(Spacing.lg),
                currentTimeMillis = { PREVIEW_NOW_MS }
            )
        }
    }
}

@Preview(name = "Days & Hours - Pill Hidden", showBackground = true)
@Composable
private fun HeroTimerSectionDaysNoPillPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            HeroTimerSection(
                lastEntryTimestamp = PREVIEW_NOW_MS - (593 * 3_600_000L + 37 * 60_000L),
                showMilestone = false,
                modifier = Modifier.padding(Spacing.lg),
                currentTimeMillis = { PREVIEW_NOW_MS }
            )
        }
    }
}

@Preview(name = "Over 1 year", showBackground = true)
@Composable
private fun HeroTimerSectionYearPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            HeroTimerSection(
                lastEntryTimestamp = PREVIEW_NOW_MS - (410L * SmokeFreeTimerFormatter.DAY_MILLIS),
                unlockedAchievements = setOf("nosmoke_1d", "nosmoke_3d", "nosmoke_1w", "nosmoke_1m", "nosmoke_3m", "nosmoke_6m", "nosmoke_1y"),
                onMilestoneClick = {},
                modifier = Modifier.padding(Spacing.lg),
                currentTimeMillis = { PREVIEW_NOW_MS }
            )
        }
    }
}

@Preview(name = "Compact + FontScale 1.5", widthDp = 320, fontScale = 1.5f, showBackground = true)
@Composable
private fun HeroTimerSectionCompactLargeFontPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            HeroTimerSection(
                lastEntryTimestamp = PREVIEW_NOW_MS - (120L * SmokeFreeTimerFormatter.DAY_MILLIS + 6 * 3_600_000L),
                unlockedAchievements = setOf("nosmoke_1d", "nosmoke_3d", "nosmoke_1w", "nosmoke_1m", "nosmoke_3m"),
                onMilestoneClick = {},
                modifier = Modifier.padding(Spacing.lg),
                currentTimeMillis = { PREVIEW_NOW_MS }
            )
        }
    }
}
