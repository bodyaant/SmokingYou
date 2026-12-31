package com.smokingtracker.ui.home.components

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.smokingtracker.R
import com.smokingtracker.SmokeFreeTimerFormatter
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.domain.statistics.PacingCalculator
import com.smokingtracker.domain.statistics.PacingState
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.ResistedDark
import com.smokingtracker.ui.theme.ResistedLight
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.subContainer
import com.smokingtracker.util.LocalizedDateTimeFormatter
import kotlinx.coroutines.delay

@Composable
fun HomePacingSection(
    entries: List<Long>,
    dailyLimit: Int,
    appMode: AppMode,
    pacingTimerEnabled: Boolean,
    wakingSchedule: WakingSchedule,
    isViewingToday: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    currentTimeMillis: () -> Long = { System.currentTimeMillis() },
) {
    if (appMode != AppMode.TRACKING || dailyLimit <= 0 || !pacingTimerEnabled || !isViewingToday) {
        return
    }

    val isInspectionMode = LocalInspectionMode.current
    val currentTimeProvider by rememberUpdatedState(currentTimeMillis)

    var resumeTick by remember { mutableIntStateOf(0) }
    var wasPaused by remember { mutableStateOf(false) }

    if (!isInspectionMode) {
        LifecycleResumeEffect(entries, dailyLimit, wakingSchedule) {
            if (wasPaused) {
                wasPaused = false
                resumeTick++
            }
            onPauseOrDispose {
                wasPaused = true
            }
        }
    }

    var nowMillis by remember(entries, dailyLimit, wakingSchedule, resumeTick) {
        mutableLongStateOf(currentTimeProvider())
    }

    val pacingState = remember(entries, dailyLimit, wakingSchedule, nowMillis) {
        PacingCalculator.calculate(
            enabled = true,
            appMode = AppMode.TRACKING,
            dailyLimit = dailyLimit,
            schedule = wakingSchedule,
            smokedTimestamps = entries,
            nowMillis = nowMillis,
        )
    }

    LaunchedEffect(entries, dailyLimit, wakingSchedule, resumeTick, isInspectionMode) {
        if (isInspectionMode) return@LaunchedEffect
        while (true) {
            val currentNow = currentTimeProvider()
            nowMillis = currentNow
            val state = PacingCalculator.calculate(
                enabled = true,
                appMode = AppMode.TRACKING,
                dailyLimit = dailyLimit,
                schedule = wakingSchedule,
                smokedTimestamps = entries,
                nowMillis = currentNow,
            )
            val delayMs = nextUiTickDelayMillis(state, currentNow) ?: return@LaunchedEffect
            delay(delayMs)
        }
    }

    if (pacingState is PacingState.Disabled) return

    Spacer(modifier = Modifier.height(Spacing.md))
    HomePacingPill(
        pacingState = pacingState,
        nowMillis = nowMillis,
        onOpenSettings = onOpenSettings,
        modifier = modifier,
    )
}

@Composable
private fun HomePacingPill(
    pacingState: PacingState,
    nowMillis: Long,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val locale = LocalLocale.current.platformLocale
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val resisted = if (isDark) ResistedDark else ResistedLight

    val containerColor = when (pacingState) {
        is PacingState.Ready -> resisted.container.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.subContainer
    }
    val contentColor = when (pacingState) {
        is PacingState.Ready -> resisted.onContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val iconTint = when (pacingState) {
        is PacingState.Ready -> resisted.onContainer
        is PacingState.Waiting -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val iconVector = when (pacingState) {
        is PacingState.Ready -> Icons.Filled.CheckCircle
        is PacingState.DayComplete, is PacingState.OutsideWakingHours -> Icons.Filled.Bedtime
        is PacingState.Waiting, is PacingState.LimitReached, PacingState.Disabled -> Icons.Filled.Schedule
    }

    val pillText = when (pacingState) {
        is PacingState.Waiting -> {
            val remainingMs = (pacingState.nextAllowedMillis - nowMillis).coerceAtLeast(1_000L)
            val remainingStr = if (remainingMs < SmokeFreeTimerFormatter.HOUR_MILLIS) {
                SmokeFreeTimerFormatter.formatElapsed(remainingMs, resources, locale)
            } else {
                SmokeFreeTimerFormatter.formatRemaining(remainingMs, resources, locale)
                    ?: SmokeFreeTimerFormatter.formatElapsed(remainingMs, resources, locale)
            }
            val nextTimeStr = LocalizedDateTimeFormatter.formatTime(
                pacingState.nextAllowedMillis, locale, is24Hour
            )
            if (pacingState.isExtended) {
                val extStr = SmokeFreeTimerFormatter.formatRemaining(pacingState.extensionMillis, resources, locale)
                    ?: resources.getString(R.string.minutes_format_min, 1)
                stringResource(R.string.pacing_home_next_in_extended, remainingStr, extStr, nextTimeStr)
            } else {
                stringResource(R.string.pacing_home_next_in, remainingStr, nextTimeStr)
            }
        }
        is PacingState.Ready -> {
            if (pacingState.isFirstOfDay) {
                if (pacingState.remainingToday == 1) {
                    stringResource(R.string.pacing_home_ready_single)
                } else {
                    val baseStr = SmokeFreeTimerFormatter.formatRemaining(pacingState.baseIntervalMs, resources, locale)
                        ?: resources.getString(R.string.minutes_format_min, 1)
                    stringResource(R.string.pacing_home_ready_first, baseStr)
                }
            } else {
                stringResource(R.string.pacing_home_interval_met)
            }
        }
        is PacingState.DayComplete -> {
            val wakeStr = LocalizedDateTimeFormatter.formatTime(pacingState.nextWakeMillis, locale, is24Hour)
            stringResource(R.string.pacing_home_done_today, wakeStr)
        }
        is PacingState.OutsideWakingHours -> {
            val wakeStr = LocalizedDateTimeFormatter.formatTime(pacingState.nextWakeMillis, locale, is24Hour)
            stringResource(R.string.pacing_home_outside_hours, wakeStr)
        }
        is PacingState.LimitReached -> {
            val wakeStr = LocalizedDateTimeFormatter.formatTime(pacingState.nextWakeMillis, locale, is24Hour)
            stringResource(R.string.pacing_home_limit_reached, wakeStr)
        }
        PacingState.Disabled -> return
    }

    Surface(
        onClick = onOpenSettings,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = pillText,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private fun nextUiTickDelayMillis(state: PacingState, nowMillis: Long): Long? = when (state) {
    PacingState.Disabled -> null
    is PacingState.Waiting -> {
        val remainingMs = (state.nextAllowedMillis - nowMillis).coerceAtLeast(0L)
        if (remainingMs < SmokeFreeTimerFormatter.HOUR_MILLIS) {
            val toNextSecond = remainingMs % 1_000L
            ((if (toNextSecond == 0L) 1_000L else toNextSecond) + 50L).coerceIn(100L, 1_050L)
        } else {
            val toNextMinute = remainingMs % SmokeFreeTimerFormatter.MINUTE_MILLIS
            val toHourThreshold = (remainingMs - SmokeFreeTimerFormatter.HOUR_MILLIS).coerceAtLeast(1_000L)
            val wait = minOf(if (toNextMinute == 0L) SmokeFreeTimerFormatter.MINUTE_MILLIS else toNextMinute, toHourThreshold)
            (wait + 50L).coerceIn(200L, SmokeFreeTimerFormatter.MINUTE_MILLIS)
        }
    }
    is PacingState.Ready,
    is PacingState.DayComplete,
    is PacingState.OutsideWakingHours,
    is PacingState.LimitReached -> {
        val target = PacingCalculator.nextTransitionMillis(state) ?: return null
        val diff = (target - nowMillis).coerceAtLeast(0L)
        (minOf(diff, SmokeFreeTimerFormatter.MINUTE_MILLIS) + 50L).coerceIn(250L, SmokeFreeTimerFormatter.MINUTE_MILLIS)
    }
}

private const val PREVIEW_NOW = 1_765_000_000_000L

@Preview(name = "Waiting - Light", showBackground = true)
@Preview(name = "Waiting - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun HomePacingPillWaitingPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            HomePacingPill(
                pacingState = PacingState.Waiting(
                    nextAllowedMillis = PREVIEW_NOW + 42 * 60_000L + 15_000L,
                    effectiveIntervalMs = 2 * SmokeFreeTimerFormatter.HOUR_MILLIS,
                    baseIntervalMs = 2 * SmokeFreeTimerFormatter.HOUR_MILLIS,
                    isExtended = false,
                    extensionMillis = 0L,
                    remainingToday = 4,
                    windowEndMillis = PREVIEW_NOW + 8 * SmokeFreeTimerFormatter.HOUR_MILLIS,
                ),
                nowMillis = PREVIEW_NOW,
                onOpenSettings = {},
                modifier = Modifier.padding(Spacing.md),
            )
        }
    }
}

@Preview(name = "Waiting Extended", showBackground = true)
@Composable
private fun HomePacingPillExtendedPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            HomePacingPill(
                pacingState = PacingState.Waiting(
                    nextAllowedMillis = PREVIEW_NOW + 2 * SmokeFreeTimerFormatter.HOUR_MILLIS + 18 * 60_000L,
                    effectiveIntervalMs = 2 * SmokeFreeTimerFormatter.HOUR_MILLIS + 18 * 60_000L,
                    baseIntervalMs = 2 * SmokeFreeTimerFormatter.HOUR_MILLIS,
                    isExtended = true,
                    extensionMillis = 18 * 60_000L,
                    remainingToday = 5,
                    windowEndMillis = PREVIEW_NOW + 10 * SmokeFreeTimerFormatter.HOUR_MILLIS,
                ),
                nowMillis = PREVIEW_NOW,
                onOpenSettings = {},
                modifier = Modifier.padding(Spacing.md),
            )
        }
    }
}

@Preview(name = "Ready & Outside Hours", showBackground = true)
@Composable
private fun HomePacingPillStatesPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HomePacingPill(
                    pacingState = PacingState.Ready(
                        baseIntervalMs = 2 * SmokeFreeTimerFormatter.HOUR_MILLIS,
                        remainingToday = 5,
                        isFirstOfDay = false,
                        extraWaitMillis = 12 * 60_000L,
                        windowEndMillis = PREVIEW_NOW + 8 * SmokeFreeTimerFormatter.HOUR_MILLIS,
                    ),
                    nowMillis = PREVIEW_NOW,
                    onOpenSettings = {},
                )
                HomePacingPill(
                    pacingState = PacingState.OutsideWakingHours(
                        nextWakeMillis = PREVIEW_NOW + 6 * SmokeFreeTimerFormatter.HOUR_MILLIS,
                        baseIntervalMs = 2 * SmokeFreeTimerFormatter.HOUR_MILLIS,
                    ),
                    nowMillis = PREVIEW_NOW,
                    onOpenSettings = {},
                )
            }
        }
    }
}

@Preview(name = "Compact + FontScale 1.5", widthDp = 320, fontScale = 1.5f, showBackground = true)
@Composable
private fun HomePacingPillCompactPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            HomePacingPill(
                pacingState = PacingState.Waiting(
                    nextAllowedMillis = PREVIEW_NOW + 2 * SmokeFreeTimerFormatter.HOUR_MILLIS + 18 * 60_000L,
                    effectiveIntervalMs = 2 * SmokeFreeTimerFormatter.HOUR_MILLIS + 18 * 60_000L,
                    baseIntervalMs = 2 * SmokeFreeTimerFormatter.HOUR_MILLIS,
                    isExtended = true,
                    extensionMillis = 18 * 60_000L,
                    remainingToday = 5,
                    windowEndMillis = PREVIEW_NOW + 10 * SmokeFreeTimerFormatter.HOUR_MILLIS,
                ),
                nowMillis = PREVIEW_NOW,
                onOpenSettings = {},
                modifier = Modifier.padding(Spacing.md),
            )
        }
    }
}
