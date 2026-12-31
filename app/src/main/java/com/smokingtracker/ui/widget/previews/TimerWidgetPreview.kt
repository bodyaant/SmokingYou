package com.smokingtracker.ui.widget.previews

import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.SmokeFreeTimerFormatter
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.widget.CapsuleProgressBarPreview
import com.smokingtracker.ui.widget.WidgetPreviewSize
import com.smokingtracker.ui.widget.WidgetSurfaceFrame
import com.smokingtracker.util.LocalizedDateTimeFormatter
import com.smokingtracker.widget.WidgetDataSnapshot
import com.smokingtracker.widget.WidgetLayoutBinder
import com.smokingtracker.widget.WidgetResolvedPalette
import com.smokingtracker.widget.WidgetThemeResolver
import java.util.Locale

@Immutable
private data class TimerPreviewColors(
    val primaryText: Color,
    val secondaryText: Color,
    val accentBg: Color,
    val accentContent: Color,
    val resistBg: Color,
    val resistContent: Color,
    val pauseBg: Color,
    val pauseContent: Color,
    val errorColor: Color,
    val progressTrack: Color,
    val progressFill: Color,
)

private fun WidgetResolvedPalette.toTimerPreviewColors(): TimerPreviewColors = TimerPreviewColors(
    primaryText = WidgetThemeResolver.toComposeColor(primaryText),
    secondaryText = WidgetThemeResolver.toComposeColor(secondaryText),
    accentBg = WidgetThemeResolver.toComposeColor(accentBg),
    accentContent = WidgetThemeResolver.toComposeColor(accentContent),
    resistBg = WidgetThemeResolver.toComposeColor(resistBg),
    resistContent = WidgetThemeResolver.toComposeColor(resistContent),
    pauseBg = WidgetThemeResolver.toComposeColor(secondaryActionBg),
    pauseContent = WidgetThemeResolver.toComposeColor(secondaryActionContent),
    errorColor = WidgetThemeResolver.toComposeColor(limitExceededText),
    progressTrack = WidgetThemeResolver.toComposeColor(progressTrack),
    progressFill = WidgetThemeResolver.toComposeColor(progressFill),
)

@Composable
internal fun TimerWidgetPreview(
    size: WidgetPreviewSize,
    snapshot: WidgetDataSnapshot,
    config: EffectiveWidgetConfig,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val colors = remember(palette) { palette.toTimerPreviewColors() }
    val isSmokeFree = snapshot.isSmokeFreeMode
    val label = stringResource(if (isSmokeFree) R.string.widget_smoke_free_label else R.string.widget_last_smoke)
    val timerText = remember(snapshot.elapsedMillis, config.timerShowSeconds, context, locale) {
        if (config.timerShowSeconds) {
            TimerWidgetPreviewLogic.formatTimerWithSeconds(snapshot.elapsedMillis, locale)
        } else {
            WidgetLayoutBinder.formatCompactElapsed(context, snapshot.elapsedMillis)
        }
    }

    when (size) {
        WidgetPreviewSize.S_2X1 -> TimerWidgetCompactPreview(
            label = label,
            timerText = timerText,
            isSmokeFree = isSmokeFree,
            palette = palette,
            colors = colors,
            actionShape = actionShape,
            modifier = modifier,
        )
        WidgetPreviewSize.S_4X2 -> TimerWidgetExpandedPreview(
            label = label,
            timerText = timerText,
            snapshot = snapshot,
            showResistButton = config.showResistButton,
            palette = palette,
            colors = colors,
            actionShape = actionShape,
            modifier = modifier,
        )
        else -> {
            val secondarySpec = remember(snapshot, config.timerSecondaryMetric) {
                TimerWidgetPreviewLogic.resolveSecondaryLineSpec(snapshot, config.timerSecondaryMetric)
            }
            val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
            val secondaryLine = resolveSecondaryLine(secondarySpec, colors, locale, is24Hour)
            TimerWidgetStandardPreview(
                label = label,
                timerText = timerText,
                secondaryLine = secondaryLine,
                isSmokeFree = isSmokeFree,
                showResistButton = config.showResistButton,
                palette = palette,
                colors = colors,
                actionShape = actionShape,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun TimerWidgetCompactPreview(
    label: String,
    timerText: String,
    isSmokeFree: Boolean,
    palette: WidgetResolvedPalette,
    colors: TimerPreviewColors,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    WidgetSurfaceFrame(
        palette = palette,
        modifier = modifier.width(196.dp),
        padding = Spacing.md,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, maxLines = 1)
                Text(
                    timerText,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TimerActionIconBox(
                iconRes = if (isSmokeFree) R.drawable.ic_shield else R.drawable.ic_cigarettebase,
                tint = if (isSmokeFree) colors.resistContent else colors.accentContent,
                backgroundColor = if (isSmokeFree) colors.resistBg else colors.accentBg,
                shape = actionShape,
                size = 42.dp,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TimerWidgetStandardPreview(
    label: String,
    timerText: String,
    secondaryLine: Pair<String, Color>,
    isSmokeFree: Boolean,
    showResistButton: Boolean,
    palette: WidgetResolvedPalette,
    colors: TimerPreviewColors,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    WidgetSurfaceFrame(
        palette = palette,
        modifier = modifier.fillMaxWidth(),
        padding = Spacing.lg,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).padding(end = Spacing.sm)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, maxLines = 1)
                Text(timerText, style = MaterialTheme.typography.titleLarge, color = colors.primaryText, maxLines = 1)
                Text(
                    text = secondaryLine.first,
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryLine.second,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                AnimatedVisibility(
                    visible = isSmokeFree || showResistButton,
                    enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                        expandHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec()),
                    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                        shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                ) {
                    TimerActionIconBox(
                        iconRes = R.drawable.ic_shield,
                        tint = colors.resistContent,
                        backgroundColor = colors.resistBg,
                        shape = actionShape,
                        size = 44.dp,
                    )
                }
                if (!isSmokeFree) {
                    TimerActionIconBox(
                        iconRes = R.drawable.ic_cigarettebase,
                        tint = colors.accentContent,
                        backgroundColor = colors.accentBg,
                        shape = actionShape,
                        size = 44.dp,
                    )
                } else {
                    TimerActionVectorBox(
                        icon = Icons.Filled.Air,
                        tint = colors.pauseContent,
                        backgroundColor = colors.pauseBg,
                        shape = actionShape,
                        size = 44.dp,
                        iconSize = 20.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerWidgetExpandedPreview(
    label: String,
    timerText: String,
    snapshot: WidgetDataSnapshot,
    showResistButton: Boolean,
    palette: WidgetResolvedPalette,
    colors: TimerPreviewColors,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val isSmokeFree = snapshot.isSmokeFreeMode
    val isExceeded = TimerWidgetPreviewLogic.isLimitExceeded(snapshot)

    WidgetSurfaceFrame(
        palette = palette,
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp),
        padding = Spacing.lg,
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    Text(timerText, style = MaterialTheme.typography.headlineSmall, color = colors.primaryText)
                }
                Text(
                    text = if (isSmokeFree) {
                        stringResource(R.string.widget_today_resisted_count, snapshot.todayResistedCount)
                    } else if (snapshot.dailyLimit > 0) {
                        "${snapshot.todayCount} / ${snapshot.dailyLimit}"
                    } else {
                        stringResource(R.string.widget_today_count, snapshot.todayCount)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isExceeded) colors.errorColor else if (isSmokeFree) colors.resistContent else colors.accentContent,
                )
            }

            CapsuleProgressBarPreview(
                progress = TimerWidgetPreviewLogic.resolveExpandedProgress(snapshot),
                trackColor = colors.progressTrack,
                fillColor = if (isExceeded) colors.errorColor else colors.progressFill,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TimerActionVectorBox(
                    icon = Icons.Filled.Air,
                    tint = colors.pauseContent,
                    backgroundColor = colors.pauseBg,
                    shape = actionShape,
                    size = 40.dp,
                    iconSize = 18.dp,
                )
                if (isSmokeFree || showResistButton) {
                    TimerExpandedPillAction(
                        iconRes = R.drawable.ic_shield,
                        text = stringResource(R.string.widget_quick_resist_label),
                        tint = colors.resistContent,
                        backgroundColor = colors.resistBg,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (!isSmokeFree) {
                    TimerExpandedPillAction(
                        iconRes = R.drawable.ic_cigarettebase,
                        text = "+1",
                        tint = colors.accentContent,
                        backgroundColor = colors.accentBg,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerActionIconBox(
    @DrawableRes iconRes: Int,
    tint: Color,
    backgroundColor: Color,
    shape: Shape,
    size: Dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun TimerActionVectorBox(
    icon: ImageVector,
    tint: Color,
    backgroundColor: Color,
    shape: Shape,
    size: Dp,
    iconSize: Dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun TimerExpandedPillAction(
    @DrawableRes iconRes: Int,
    text: String,
    tint: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
            Text(text, style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1)
        }
    }
}

@Composable
private fun resolveSecondaryLine(
    spec: TimerPreviewSecondaryLineSpec,
    colors: TimerPreviewColors,
    locale: Locale,
    is24Hour: Boolean,
): Pair<String, Color> {
    val context = LocalContext.current
    val resources = LocalResources.current
    val color = when (spec.tone) {
        TimerPreviewTone.ACCENT -> colors.accentContent
        TimerPreviewTone.RESIST -> colors.resistContent
        TimerPreviewTone.ERROR -> colors.errorColor
        TimerPreviewTone.SECONDARY -> colors.secondaryText
    }
    val text = when (spec) {
        is TimerPreviewSecondaryLineSpec.Savings -> {
            val money = WidgetLayoutBinder.formatMoney(spec.amount, spec.currencySymbol, locale)
            stringResource(R.string.widget_saved_short_format, money)
        }
        is TimerPreviewSecondaryLineSpec.WhoAllDone -> stringResource(R.string.widget_health_all_done_short)
        is TimerPreviewSecondaryLineSpec.WhoNextMilestone -> {
            val rem = formatMinutesShort(spec.remainingMinutes, context)
            stringResource(R.string.widget_health_next_short_format, rem)
        }
        is TimerPreviewSecondaryLineSpec.WhoFallbackTodayCount ->
            stringResource(R.string.widget_today_count, spec.todayCount)
        is TimerPreviewSecondaryLineSpec.PacingWaiting -> {
            val timeStr = LocalizedDateTimeFormatter.formatTime(spec.nextAllowedMillis, locale, is24Hour)
            if (spec.isExtended) {
                val extStr = SmokeFreeTimerFormatter.formatRemaining(spec.extensionMillis, resources, locale)
                    ?: stringResource(R.string.minutes_format_min, 1)
                stringResource(R.string.pacing_notif_next_at_extended, timeStr, extStr)
            } else {
                stringResource(R.string.pacing_notif_next_at, timeStr)
            }
        }
        is TimerPreviewSecondaryLineSpec.PacingReady -> stringResource(R.string.pacing_notif_ready)
        is TimerPreviewSecondaryLineSpec.PacingDayComplete -> {
            val wakeStr = LocalizedDateTimeFormatter.formatTime(spec.nextWakeMillis, locale, is24Hour)
            stringResource(R.string.pacing_notif_next_at, wakeStr)
        }
        is TimerPreviewSecondaryLineSpec.PacingOutsideHours -> {
            val wakeStr = LocalizedDateTimeFormatter.formatTime(spec.nextWakeMillis, locale, is24Hour)
            stringResource(R.string.pacing_notif_outside_hours, wakeStr)
        }
        is TimerPreviewSecondaryLineSpec.TodayCount -> when {
            spec.isSmokeFree -> stringResource(R.string.widget_today_resisted_count, spec.todayResistedCount)
            spec.dailyLimit > 0 -> stringResource(R.string.widget_today_limit_format, spec.todayCount, spec.dailyLimit)
            else -> stringResource(R.string.widget_today_count, spec.todayCount)
        }
    }
    return text to color
}
