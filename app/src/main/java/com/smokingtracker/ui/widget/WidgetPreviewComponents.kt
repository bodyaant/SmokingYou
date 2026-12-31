package com.smokingtracker.ui.widget

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import com.smokingtracker.R
import com.smokingtracker.SmokeFreeTimerFormatter
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.data.preferences.WidgetShapeStyle
import com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric
import com.smokingtracker.domain.statistics.PacingState
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.rememberStepMorphShape
import com.smokingtracker.util.LocalizedDateTimeFormatter
import com.smokingtracker.widget.QuickAddWidgetProvider
import com.smokingtracker.widget.WidgetDataLoader
import com.smokingtracker.widget.WidgetDataSnapshot
import com.smokingtracker.widget.WidgetLayoutBinder
import com.smokingtracker.widget.WidgetResolvedPalette
import com.smokingtracker.widget.WidgetThemeResolver
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun WidgetShapeStyle.toRoundedPolygon(): RoundedPolygon = when (this) {
    WidgetShapeStyle.COOKIE_9 -> MaterialShapes.Cookie9Sided
    WidgetShapeStyle.COOKIE_12 -> MaterialShapes.Cookie12Sided
    WidgetShapeStyle.CIRCLE -> MaterialShapes.Circle
    WidgetShapeStyle.SQUIRCLE -> RoundedPolygon.rectangle(
        width = 1f,
        height = 1f,
        rounding = CornerRounding(radius = 0.32f, smoothing = 0.5f),
        centerX = 0.5f,
        centerY = 0.5f,
    ).normalized()
    WidgetShapeStyle.SUNNY -> MaterialShapes.Sunny
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberWidgetShape(style: WidgetShapeStyle): Shape {
    val polygon = remember(style) { style.toRoundedPolygon() }
    return rememberStepMorphShape(
        target = polygon,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )
}

@Composable
fun WallpaperPreviewCanvas(
    darkWallpaper: Boolean,
    onToggleWallpaper: () -> Unit,
    modifier: Modifier = Modifier,
    topStartContent: @Composable (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    // custom: clean neutral launcher backdrop with subtle dot grid to test widget opacity & legibility
    val backdropColor = if (darkWallpaper) Color(0xFF121317) else Color(0xFFE9EDF3)
    val dotColor = if (darkWallpaper) Color.White.copy(alpha = 0.08f) else Color(0xFF1A1D24).copy(alpha = 0.08f)
    val containerShape = MaterialTheme.shapes.extraLarge

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(containerShape)
            .background(backdropColor)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                shape = containerShape,
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spacingPx = 24.dp.toPx()
            val radiusPx = 1.5.dp.toPx()
            var y = spacingPx / 2f
            while (y < size.height) {
                var x = spacingPx / 2f
                while (x < size.width) {
                    drawCircle(
                        color = dotColor,
                        radius = radiusPx,
                        center = Offset(x, y),
                    )
                    x += spacingPx
                }
                y += spacingPx
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(Spacing.md),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box { topStartContent?.invoke() }
                Surface(
                    onClick = onToggleWallpaper,
                    shape = CircleShape,
                    color = if (darkWallpaper) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
                    contentColor = if (darkWallpaper) Color.White else Color(0xFF1A1D24),
                ) {
                    Icon(
                        imageVector = if (darkWallpaper) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = stringResource(R.string.widget_preview_toggle_wallpaper),
                        modifier = Modifier
                            .padding(Spacing.sm)
                            .size(16.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = Spacing.xl, bottom = Spacing.xs),
                contentAlignment = Alignment.Center,
                content = content,
            )
        }
    }
}

@Composable
fun WidgetPreviewSwitcher(
    type: WidgetCatalogType,
    size: WidgetPreviewSize,
    snapshot: WidgetDataSnapshot,
    config: EffectiveWidgetConfig,
    palette: WidgetResolvedPalette,
    modifier: Modifier = Modifier,
) {
    val previewData = remember(snapshot) { WidgetDataLoader.samplePreviewSnapshot(snapshot) }
    val shape = rememberWidgetShape(config.shapeStyle)

    when (type) {
        WidgetCatalogType.TIMER -> TimerWidgetPreview(
            size = size,
            snapshot = previewData,
            config = config,
            palette = palette,
            actionShape = shape,
            modifier = modifier,
        )
        WidgetCatalogType.QUICK_ADD -> QuickAddWidgetPreview(
            snapshot = previewData,
            config = config,
            palette = palette,
            actionShape = shape,
            modifier = modifier,
        )
        WidgetCatalogType.DAILY_SUMMARY -> DailySummaryWidgetPreview(
            size = size,
            snapshot = previewData,
            config = config,
            palette = palette,
            actionShape = shape,
            modifier = modifier,
        )
        WidgetCatalogType.SAVINGS -> SavingsWidgetPreview(
            size = size,
            snapshot = previewData,
            config = config,
            palette = palette,
            actionShape = shape,
            modifier = modifier,
        )
        WidgetCatalogType.HEALTH_RECOVERY -> HealthRecoveryWidgetPreview(
            size = size,
            snapshot = previewData,
            palette = palette,
            actionShape = shape,
            modifier = modifier,
        )
    }
}

@Composable
private fun WidgetSurfaceFrame(
    palette: WidgetResolvedPalette,
    modifier: Modifier = Modifier,
    padding: Dp = Spacing.md,
    content: @Composable BoxScope.() -> Unit,
) {
    // custom: mimics system home screen widget corner radius
    val frameShape = RoundedCornerShape(24.dp)
    val bgColor = WidgetThemeResolver.toComposeColor(palette.containerBg)
        .copy(alpha = palette.opacityPercent / 100f)
    Box(
        modifier = modifier
            .then(
                if (palette.isTransparent) Modifier else Modifier.shadow(8.dp, shape = frameShape, clip = false)
            )
            .clip(frameShape)
            .background(bgColor)
            .padding(padding),
        content = content,
    )
}

@Composable
private fun TimerWidgetPreview(
    size: WidgetPreviewSize,
    snapshot: WidgetDataSnapshot,
    config: EffectiveWidgetConfig,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val primaryText = WidgetThemeResolver.toComposeColor(palette.primaryText)
    val secondaryText = WidgetThemeResolver.toComposeColor(palette.secondaryText)
    val accentBg = WidgetThemeResolver.toComposeColor(palette.accentBg)
    val accentContent = WidgetThemeResolver.toComposeColor(palette.accentContent)
    val resistBg = WidgetThemeResolver.toComposeColor(palette.resistBg)
    val resistContent = WidgetThemeResolver.toComposeColor(palette.resistContent)
    val pauseBg = WidgetThemeResolver.toComposeColor(palette.secondaryActionBg)
    val pauseContent = WidgetThemeResolver.toComposeColor(palette.secondaryActionContent)
    val errorColor = WidgetThemeResolver.toComposeColor(palette.limitExceededText)

    val isSmokeFree = snapshot.isSmokeFreeMode
    val isExceeded = !isSmokeFree && snapshot.dailyLimit > 0 && snapshot.todayCount > snapshot.dailyLimit
    val label = stringResource(if (isSmokeFree) R.string.widget_smoke_free_label else R.string.widget_last_smoke)
    val timerText = remember(snapshot.elapsedMillis, config.timerShowSeconds, context, locale) {
        if (config.timerShowSeconds) {
            val totalSec = (snapshot.elapsedMillis / 1000L).coerceAtLeast(0L)
            val h = totalSec / 3600L
            val m = (totalSec % 3600L) / 60L
            val s = totalSec % 60L
            String.format(locale, "%02d:%02d:%02d", h, m, s)
        } else {
            WidgetLayoutBinder.formatCompactElapsed(context, snapshot.elapsedMillis)
        }
    }

    val secondaryLine = when (config.timerSecondaryMetric) {
        WidgetTimerSecondaryMetric.SAVINGS -> {
            val money = WidgetLayoutBinder.formatMoney(snapshot.savingsData.totalMoneySaved, snapshot.currencySymbol, locale)
            stringResource(R.string.widget_saved_short_format, money) to resistContent
        }
        WidgetTimerSecondaryMetric.NEXT_MILESTONE -> {
            if (snapshot.whoProgress.allCompleted) {
                stringResource(R.string.widget_health_all_done_short) to resistContent
            } else if (snapshot.whoProgress.nextMilestone != null) {
                val rem = formatMinutesShort(snapshot.whoProgress.remainingMinutes, context)
                stringResource(R.string.widget_health_next_short_format, rem) to resistContent
            } else {
                stringResource(R.string.widget_today_count, snapshot.todayCount) to accentContent
            }
        }
        WidgetTimerSecondaryMetric.NEXT_PACING -> {
            val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
            val resources = LocalResources.current
            when (val state = snapshot.pacingState) {
                is PacingState.Waiting -> {
                    val timeStr = LocalizedDateTimeFormatter.formatTime(state.nextAllowedMillis, locale, is24Hour)
                    val text = if (state.isExtended) {
                        val extStr = SmokeFreeTimerFormatter.formatRemaining(state.extensionMillis, resources, locale)
                            ?: stringResource(R.string.minutes_format_min, 1)
                        stringResource(R.string.pacing_notif_next_at_extended, timeStr, extStr)
                    } else {
                        stringResource(R.string.pacing_notif_next_at, timeStr)
                    }
                    text to accentContent
                }
                is PacingState.Ready -> stringResource(R.string.pacing_notif_ready) to resistContent
                is PacingState.DayComplete -> {
                    val wakeStr = LocalizedDateTimeFormatter.formatTime(state.nextWakeMillis, locale, is24Hour)
                    stringResource(R.string.pacing_notif_next_at, wakeStr) to secondaryText
                }
                is PacingState.OutsideWakingHours -> {
                    val wakeStr = LocalizedDateTimeFormatter.formatTime(state.nextWakeMillis, locale, is24Hour)
                    stringResource(R.string.pacing_notif_outside_hours, wakeStr) to secondaryText
                }
                is PacingState.LimitReached, PacingState.Disabled -> {
                    val txt = when {
                        isSmokeFree -> stringResource(R.string.widget_today_resisted_count, snapshot.todayResistedCount)
                        snapshot.dailyLimit > 0 -> stringResource(R.string.widget_today_limit_format, snapshot.todayCount, snapshot.dailyLimit)
                        else -> stringResource(R.string.widget_today_count, snapshot.todayCount)
                    }
                    txt to (if (isExceeded) errorColor else if (isSmokeFree) resistContent else accentContent)
                }
            }
        }
        WidgetTimerSecondaryMetric.TODAY_COUNT -> {
            val txt = when {
                isSmokeFree -> stringResource(R.string.widget_today_resisted_count, snapshot.todayResistedCount)
                snapshot.dailyLimit > 0 -> stringResource(R.string.widget_today_limit_format, snapshot.todayCount, snapshot.dailyLimit)
                else -> stringResource(R.string.widget_today_count, snapshot.todayCount)
            }
            txt to (if (isExceeded) errorColor else if (isSmokeFree) resistContent else accentContent)
        }
    }

    when (size) {
        WidgetPreviewSize.S_2X1 -> WidgetSurfaceFrame(
            palette = palette,
            modifier = modifier.width(196.dp),
            padding = Spacing.md,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = secondaryText, maxLines = 1)
                    Text(
                        timerText,
                        style = MaterialTheme.typography.titleMedium,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(actionShape)
                        .background(if (isSmokeFree) resistBg else accentBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(if (isSmokeFree) R.drawable.ic_shield else R.drawable.ic_cigarettebase),
                        contentDescription = null,
                        tint = if (isSmokeFree) resistContent else accentContent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        WidgetPreviewSize.S_4X2 -> WidgetSurfaceFrame(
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
                        Text(label, style = MaterialTheme.typography.labelSmall, color = secondaryText)
                        Text(timerText, style = MaterialTheme.typography.headlineSmall, color = primaryText)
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
                        color = if (isExceeded) errorColor else if (isSmokeFree) resistContent else accentContent,
                    )
                }

                val progress = if (isSmokeFree || snapshot.dailyLimit <= 0) {
                    snapshot.whoProgress.nextStageProgress
                } else {
                    (snapshot.todayCount.toFloat() / snapshot.dailyLimit.toFloat()).coerceIn(0f, 1f)
                }
                CapsuleProgressBarPreview(
                    progress = progress,
                    trackColor = WidgetThemeResolver.toComposeColor(palette.progressTrack),
                    fillColor = if (isExceeded) errorColor else WidgetThemeResolver.toComposeColor(palette.progressFill),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(actionShape)
                            .background(pauseBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Air, contentDescription = null, tint = pauseContent, modifier = Modifier.size(18.dp))
                    }
                    if (isSmokeFree || config.showResistButton) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(resistBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                Icon(painterResource(R.drawable.ic_shield), contentDescription = null, tint = resistContent, modifier = Modifier.size(16.dp))
                                Text(stringResource(R.string.widget_quick_resist_label), style = MaterialTheme.typography.labelMedium, color = resistContent, maxLines = 1)
                            }
                        }
                    }
                    if (!isSmokeFree) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(accentBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                Icon(painterResource(R.drawable.ic_cigarettebase), contentDescription = null, tint = accentContent, modifier = Modifier.size(16.dp))
                                Text("+1", style = MaterialTheme.typography.labelMedium, color = accentContent)
                            }
                        }
                    }
                }
            }
        }

        else -> WidgetSurfaceFrame(
            palette = palette,
            modifier = modifier.fillMaxWidth(),
            padding = Spacing.lg,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(end = Spacing.sm)) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = secondaryText, maxLines = 1)
                    Text(timerText, style = MaterialTheme.typography.titleLarge, color = primaryText, maxLines = 1)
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
                        visible = isSmokeFree || config.showResistButton,
                        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) + expandHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec()),
                        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(actionShape)
                                .background(resistBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_shield),
                                contentDescription = null,
                                tint = resistContent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (!isSmokeFree) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(actionShape)
                                .background(accentBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_cigarettebase),
                                contentDescription = null,
                                tint = accentContent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(actionShape)
                                .background(pauseBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Air,
                                contentDescription = null,
                                tint = pauseContent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddWidgetPreview(
    snapshot: WidgetDataSnapshot,
    config: EffectiveWidgetConfig,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val effectiveAction = QuickAddWidgetProvider.resolveEffectiveAction(config.quickAddAction, snapshot.isSmokeFreeMode)
    val (bgInt, contentInt, labelRes, countVal) = when (effectiveAction) {
        QuickAddWidgetAction.LOG_RESIST -> Quad(palette.resistBg, palette.resistContent, R.string.widget_quick_resist_label, snapshot.todayResistedCount)
        QuickAddWidgetAction.OPEN_MINDFUL_PAUSE -> Quad(palette.secondaryActionBg, palette.secondaryActionContent, R.string.widget_quick_pause_short, snapshot.todayResistedCount)
        QuickAddWidgetAction.LOG_WITH_TRIGGER -> Quad(palette.accentBg, palette.accentContent, R.string.widget_quick_trigger_short, if (snapshot.isSmokeFreeMode) snapshot.todayResistedCount else snapshot.todayCount)
        QuickAddWidgetAction.LOG_SMOKE -> Quad(palette.accentBg, palette.accentContent, null, snapshot.todayCount)
    }
    val shapeBg = WidgetThemeResolver.toComposeColor(bgInt)
    val contentColor = WidgetThemeResolver.toComposeColor(contentInt)
    val badgeBg = WidgetThemeResolver.toComposeColor(palette.containerBg).copy(alpha = 0.92f)
    val badgeText = when {
        config.quickAddShowCounter -> countVal.toString()
        config.quickAddShowLabel -> if (labelRes != null) stringResource(labelRes) else "+1"
        else -> ""
    }

    if (config.quickAddFullShape) {
        Box(modifier = modifier.size(88.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(actionShape)
                    .background(shapeBg.copy(alpha = if (palette.opacityPercent <= 0) 1f else (palette.opacityPercent / 100f).coerceAtLeast(0.7f))),
                contentAlignment = Alignment.Center,
            ) {
                QuickActionIcon(effectiveAction, contentColor, 30.dp)
            }
            if (badgeText.isNotEmpty()) {
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                    contentColor = contentColor,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = Spacing.xs),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xxs),
                        maxLines = 1,
                    )
                }
            }
        }
    } else {
        WidgetSurfaceFrame(palette = palette, modifier = modifier.size(88.dp), padding = Spacing.sm) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(actionShape)
                        .background(shapeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    QuickActionIcon(effectiveAction, contentColor, 22.dp)
                }
                if (badgeText.isNotEmpty()) {
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(badgeText, style = MaterialTheme.typography.labelSmall, color = contentColor, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun QuickActionIcon(action: QuickAddWidgetAction, tint: Color, size: Dp) {
    when (action) {
        QuickAddWidgetAction.LOG_SMOKE -> Icon(painterResource(R.drawable.ic_cigarettebase), null, tint = tint, modifier = Modifier.size(size))
        QuickAddWidgetAction.LOG_RESIST -> Icon(painterResource(R.drawable.ic_shield), null, tint = tint, modifier = Modifier.size(size))
        QuickAddWidgetAction.OPEN_MINDFUL_PAUSE -> Icon(Icons.Filled.Air, null, tint = tint, modifier = Modifier.size(size))
        QuickAddWidgetAction.LOG_WITH_TRIGGER -> Icon(Icons.Filled.LocalOffer, null, tint = tint, modifier = Modifier.size(size))
    }
}

@Composable
private fun DailySummaryWidgetPreview(
    size: WidgetPreviewSize,
    snapshot: WidgetDataSnapshot,
    config: EffectiveWidgetConfig,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val primaryText = WidgetThemeResolver.toComposeColor(palette.primaryText)
    val secondaryText = WidgetThemeResolver.toComposeColor(palette.secondaryText)
    val accentBg = WidgetThemeResolver.toComposeColor(palette.accentBg)
    val accentContent = WidgetThemeResolver.toComposeColor(palette.accentContent)
    val resistBg = WidgetThemeResolver.toComposeColor(palette.resistBg)
    val resistContent = WidgetThemeResolver.toComposeColor(palette.resistContent)
    val errorColor = WidgetThemeResolver.toComposeColor(palette.limitExceededText)
    val isSmokeFree = snapshot.isSmokeFreeMode
    val isExceeded = !isSmokeFree && snapshot.dailyLimit > 0 && snapshot.todayCount > snapshot.dailyLimit

    val summaryLeft: @Composable (Modifier) -> Unit = { m ->
        Column(modifier = m.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(
                    stringResource(if (isSmokeFree) R.string.widget_smoke_free_label else R.string.widget_daily_summary_title),
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryText,
                    maxLines = 1,
                )
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(
                        if (isSmokeFree) snapshot.streakDays.toString() else snapshot.todayCount.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (isExceeded) errorColor else primaryText,
                    )
                    Text(
                        if (isSmokeFree) stringResource(R.string.widget_unit_d)
                        else if (snapshot.dailyLimit > 0) "/ ${snapshot.dailyLimit}" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = secondaryText,
                        modifier = Modifier.padding(bottom = Spacing.xs),
                    )
                }
                CapsuleProgressBarPreview(
                    progress = if (isSmokeFree) snapshot.whoProgress.nextStageProgress
                    else if (snapshot.dailyLimit > 0) (snapshot.todayCount.toFloat() / snapshot.dailyLimit).coerceIn(0f, 1f) else 0f,
                    trackColor = WidgetThemeResolver.toComposeColor(palette.progressTrack),
                    fillColor = if (isExceeded) errorColor else WidgetThemeResolver.toComposeColor(palette.progressFill),
                )
                Text(
                    if (isSmokeFree) {
                        val life = formatMinutesShort(snapshot.savingsData.totalLifeMinutes, context)
                        stringResource(R.string.widget_avoided_and_life_format, snapshot.savingsData.totalAvoidedCigarettes, life)
                    } else {
                        stringResource(R.string.widget_today_resisted_count, snapshot.todayResistedCount)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (config.dailySummaryShowActions) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).clip(actionShape).background(resistBg), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_shield), null, tint = resistContent, modifier = Modifier.size(16.dp))
                    }
                    if (!isSmokeFree) {
                        Box(Modifier.size(36.dp).clip(actionShape).background(accentBg), contentAlignment = Alignment.Center) {
                            Icon(painterResource(R.drawable.ic_cigarettebase), null, tint = accentContent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (size == WidgetPreviewSize.S_4X2) {
        WidgetSurfaceFrame(
            palette = palette,
            modifier = modifier.fillMaxWidth().height(148.dp),
            padding = Spacing.md,
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                summaryLeft(Modifier.weight(0.95f))
                Column(modifier = Modifier.weight(1.05f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    val avg = String.format(locale, "%.1f", snapshot.avg7Days)
                    Text(
                        stringResource(R.string.widget_7d_avg_format, avg),
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryText,
                        modifier = Modifier.align(Alignment.End),
                    )
                    MiniSevenDayBarsPreview(
                        counts = snapshot.last7DaysCounts,
                        labels = snapshot.last7DaysLabels,
                        dailyLimit = if (isSmokeFree) 0 else snapshot.dailyLimit,
                        barColor = WidgetThemeResolver.toComposeColor(palette.chartBar),
                        todayColor = WidgetThemeResolver.toComposeColor(palette.chartBarToday),
                        exceededColor = errorColor,
                        labelColor = secondaryText,
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(top = Spacing.xs),
                    )
                }
            }
        }
    } else {
        WidgetSurfaceFrame(
            palette = palette,
            modifier = modifier.size(width = 168.dp, height = 148.dp),
            padding = Spacing.md,
        ) {
            summaryLeft(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SavingsWidgetPreview(
    size: WidgetPreviewSize,
    snapshot: WidgetDataSnapshot,
    config: EffectiveWidgetConfig,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val primaryText = WidgetThemeResolver.toComposeColor(palette.primaryText)
    val secondaryText = WidgetThemeResolver.toComposeColor(palette.secondaryText)
    val resistBg = WidgetThemeResolver.toComposeColor(palette.resistBg)
    val resistContent = WidgetThemeResolver.toComposeColor(palette.resistContent)
    val money = WidgetLayoutBinder.formatMoney(snapshot.savingsData.totalMoneySaved, snapshot.currencySymbol, locale)
    val avoided = snapshot.savingsData.totalAvoidedCigarettes

    if (size == WidgetPreviewSize.S_2X1) {
        WidgetSurfaceFrame(palette = palette, modifier = modifier.width(196.dp), padding = Spacing.md) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Box(Modifier.size(40.dp).clip(actionShape).background(resistBg), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Savings, null, tint = resistContent, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(money, style = MaterialTheme.typography.titleMedium, color = primaryText, maxLines = 1)
                    Text(stringResource(R.string.widget_avoided_short_format, avoided), style = MaterialTheme.typography.labelSmall, color = secondaryText, maxLines = 1)
                }
            }
        }
    } else {
        WidgetSurfaceFrame(palette = palette, modifier = modifier.size(width = 176.dp, height = 148.dp), padding = Spacing.md) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Box(Modifier.size(34.dp).clip(actionShape).background(resistBg), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Savings, null, tint = resistContent, modifier = Modifier.size(18.dp))
                    }
                    Text(stringResource(R.string.widget_savings_title), style = MaterialTheme.typography.labelSmall, color = secondaryText, maxLines = 1)
                }
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    Text(money, style = MaterialTheme.typography.titleLarge, color = primaryText, maxLines = 1)
                    val life = formatMinutesShort(snapshot.savingsData.totalLifeMinutes, context)
                    Text(
                        stringResource(R.string.widget_avoided_and_life_format, avoided, life),
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (config.savingsShowGoal && snapshot.savingsGoalAmount > 0f) {
                    val percent = (snapshot.savingsGoalProgress * 100f).roundToInt().coerceIn(0, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                snapshot.savingsGoalTitle.ifBlank { stringResource(R.string.widget_savings_goal_default) },
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text("$percent%", style = MaterialTheme.typography.labelSmall, color = resistContent)
                        }
                        CapsuleProgressBarPreview(
                            progress = snapshot.savingsGoalProgress,
                            trackColor = WidgetThemeResolver.toComposeColor(palette.progressTrack),
                            fillColor = WidgetThemeResolver.toComposeColor(palette.progressFill),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthRecoveryWidgetPreview(
    size: WidgetPreviewSize,
    snapshot: WidgetDataSnapshot,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val primaryText = WidgetThemeResolver.toComposeColor(palette.primaryText)
    val secondaryText = WidgetThemeResolver.toComposeColor(palette.secondaryText)
    val resistBg = WidgetThemeResolver.toComposeColor(palette.resistBg)
    val resistContent = WidgetThemeResolver.toComposeColor(palette.resistContent)
    val who = snapshot.whoProgress
    val percent = (who.nextStageProgress * 100f).roundToInt().coerceIn(0, 100)
    val milestoneText = who.nextMilestone?.let {
        if (who.allCompleted) stringResource(R.string.stats_detail_who_all_complete) else stringResource(it.labelResId)
    } ?: stringResource(R.string.widget_health_title)
    val remText = if (who.allCompleted) {
        "${who.completedCount} / ${who.totalCount}"
    } else if (who.nextMilestone != null) {
        stringResource(R.string.stats_detail_who_remaining, formatMinutesShort(who.remainingMinutes, context))
    } else {
        stringResource(R.string.widget_no_entries)
    }

    if (size == WidgetPreviewSize.S_2X2) {
        WidgetSurfaceFrame(palette = palette, modifier = modifier.size(width = 176.dp, height = 148.dp), padding = Spacing.md) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Box(Modifier.size(34.dp).clip(actionShape).background(resistBg), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Favorite, null, tint = resistContent, modifier = Modifier.size(18.dp))
                        }
                        Text("${who.completedCount}/${who.totalCount}", style = MaterialTheme.typography.labelSmall, color = secondaryText)
                    }
                    Text("$percent%", style = MaterialTheme.typography.titleMedium, color = resistContent)
                }
                Text(milestoneText, style = MaterialTheme.typography.bodySmall, color = primaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    CapsuleProgressBarPreview(
                        progress = who.nextStageProgress,
                        trackColor = WidgetThemeResolver.toComposeColor(palette.progressTrack),
                        fillColor = WidgetThemeResolver.toComposeColor(palette.progressFill),
                    )
                    Text(remText, style = MaterialTheme.typography.labelSmall, color = secondaryText, maxLines = 1)
                }
            }
        }
    } else {
        WidgetSurfaceFrame(palette = palette, modifier = modifier.fillMaxWidth(), padding = Spacing.md) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Box(Modifier.size(40.dp).clip(actionShape).background(resistBg), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Favorite, null, tint = resistContent, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(milestoneText, style = MaterialTheme.typography.labelMedium, color = primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    CapsuleProgressBarPreview(
                        progress = who.nextStageProgress,
                        trackColor = WidgetThemeResolver.toComposeColor(palette.progressTrack),
                        fillColor = WidgetThemeResolver.toComposeColor(palette.progressFill),
                    )
                    Text(remText, style = MaterialTheme.typography.labelSmall, color = secondaryText, maxLines = 1)
                }
                Text("$percent%", style = MaterialTheme.typography.titleSmall, color = resistContent)
            }
        }
    }
}

@Composable
private fun CapsuleProgressBarPreview(
    progress: Float,
    trackColor: Color,
    fillColor: Color,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(trackColor),
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped.coerceAtLeast(0.06f))
                    .clip(CircleShape)
                    .background(fillColor),
            )
        }
    }
}

@Composable
private fun MiniSevenDayBarsPreview(
    counts: List<Int>,
    labels: List<String>,
    dailyLimit: Int,
    barColor: Color,
    todayColor: Color,
    exceededColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    val safeCounts = if (counts.size == 7) counts else List(7) { counts.getOrElse(it) { 0 } }
    val maxVal = maxOf(safeCounts.maxOrNull() ?: 1, dailyLimit, 1)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        safeCounts.forEachIndexed { idx, value ->
            val isToday = idx == 6
            val isExceeded = dailyLimit > 0 && value > dailyLimit
            val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0.1f, 1f)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .fillMaxHeight(ratio)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isExceeded -> exceededColor
                                    isToday -> todayColor
                                    else -> barColor
                                }
                            ),
                    )
                }
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    text = labels.getOrElse(idx) { "" },
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    maxLines = 1,
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
