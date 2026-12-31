package com.smokingtracker.ui.widget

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
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import com.smokingtracker.R
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.data.preferences.WidgetShapeStyle
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.rememberStepMorphShape
import com.smokingtracker.ui.widget.previews.DailySummaryWidgetPreview
import com.smokingtracker.ui.widget.previews.HealthRecoveryWidgetPreview
import com.smokingtracker.ui.widget.previews.QuickAddWidgetPreview
import com.smokingtracker.ui.widget.previews.SavingsWidgetPreview
import com.smokingtracker.ui.widget.previews.TimerWidgetPreview
import com.smokingtracker.widget.WidgetDataLoader
import com.smokingtracker.widget.WidgetDataSnapshot
import com.smokingtracker.widget.WidgetResolvedPalette
import com.smokingtracker.widget.WidgetThemeResolver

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
internal fun WidgetSurfaceFrame(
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
                if (palette.isTransparent) Modifier else Modifier.shadow(8.dp, shape = frameShape, clip = false),
            )
            .clip(frameShape)
            .background(bgColor)
            .padding(padding),
        content = content,
    )
}

@Composable
internal fun CapsuleProgressBarPreview(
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

internal fun normalizeSevenDayCounts(counts: List<Int>): List<Int> =
    if (counts.size == 7) counts else List(7) { counts.getOrElse(it) { 0 } }

@Composable
internal fun MiniSevenDayBarsPreview(
    counts: List<Int>,
    labels: List<String>,
    dailyLimit: Int,
    barColor: Color,
    todayColor: Color,
    exceededColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    val safeCounts = normalizeSevenDayCounts(counts)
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
                                },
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
