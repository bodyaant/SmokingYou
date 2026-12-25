package com.smokingtracker.ui.home.components

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.smokingtracker.AchievementsManager
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val SNOWFLAKE_COUNT = 24
private const val STAR_FLAKE_COUNT = 5
private const val SNOW_SEED = 20261225
private const val MAX_FRAME_DELTA_SECONDS = 0.05f
private const val FADE_IN_FRACTION = 0.12f
private const val FADE_OUT_FRACTION = 0.28f
private val SNOW_RIM_MAX_HEIGHT = 8.dp
private val SNOW_RIM_SHADOW_OFFSET_DARK = 1.25.dp
private val SNOW_RIM_SHADOW_OFFSET_LIGHT = 1.dp
private val SNOW_RIM_STROKE_WIDTH = 0.85.dp

// custom: light-mode glacial frost tints so the snow rim stays visible on pure white cards
private val LightFrostTop = Color(0xFFEAF4FC)
private val LightFrostBottom = Color(0xFFD6E9F7)
private val LightFrostGlow = Color(0xFFC5DFF2)
private val LightFrostContour = Color(0xFFA9CCE6)

private val StarRayAngles = floatArrayOf(0f, (PI / 3.0).toFloat(), (2.0 * PI / 3.0).toFloat())

private data class SnowParticle(
    val xStart: Float,
    val yPhase: Float,
    val radiusDp: Float,
    val speed: Float,
    val driftAmpDp: Float,
    val driftFreq: Float,
    val driftPhase: Float,
    val alpha: Float,
    val isStarFlake: Boolean,
)

private val DefaultSnowParticles: List<SnowParticle> by lazy {
    val random = Random(SNOW_SEED)
    val raw = List(SNOWFLAKE_COUNT) {
        val radius = 1.0f + random.nextFloat() * 2.2f
        SnowParticle(
            xStart = random.nextFloat(),
            yPhase = random.nextFloat(),
            speed = 0.09f + random.nextFloat() * 0.15f,
            radiusDp = radius,
            driftAmpDp = 4f + random.nextFloat() * 10f,
            driftFreq = 0.4f + random.nextFloat() * 0.7f,
            driftPhase = random.nextFloat() * (2f * PI.toFloat()),
            alpha = 0.22f + random.nextFloat() * 0.38f,
            isStarFlake = false,
        )
    }
    val starIndices = raw.indices
        .sortedByDescending { raw[it].radiusDp }
        .take(STAR_FLAKE_COUNT)
        .toSet()
    raw.mapIndexed { index, particle ->
        particle.copy(isStarFlake = index in starIndices)
    }
}

/**
 * Subtle snowfall overlay for the Home top app bar.
 * Reads frame time strictly inside [Canvas] so frames never trigger recomposition.
 */
@Composable
fun WinterHeaderSnowfall(
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    // custom: winter snow particle tint adapted to theme polarity
    val flakeColor = if (isDark) {
        lerp(Color.White, colorScheme.primaryContainer, 0.18f)
    } else {
        lerp(colorScheme.primary, colorScheme.outline, 0.45f)
    }
    val themeAlphaMultiplier = if (isDark) 1f else 0.72f

    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    var isResumed by remember { mutableStateOf(true) }
    var animationsEnabled by remember(context, isInspectionMode) {
        mutableStateOf(
            if (isInspectionMode) {
                false
            } else {
                runCatching {
                    Settings.Global.getFloat(
                        context.contentResolver,
                        Settings.Global.ANIMATOR_DURATION_SCALE,
                        1f,
                    ) != 0f
                }.getOrDefault(true)
            }
        )
    }

    if (!isInspectionMode) {
        LifecycleResumeEffect(Unit) {
            isResumed = true
            animationsEnabled = runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                ) != 0f
            }.getOrDefault(true)
            onPauseOrDispose {
                isResumed = false
            }
        }
    }

    val elapsedSeconds = remember { mutableFloatStateOf(0f) }

    // custom: continuous ambient snowfall clock paused in background or when animator scale is 0
    LaunchedEffect(isResumed, animationsEnabled, isInspectionMode) {
        if (!isResumed || !animationsEnabled || isInspectionMode) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val deltaSeconds = ((frameNanos - lastFrameNanos) / 1_000_000_000f)
                        .coerceIn(0f, MAX_FRAME_DELTA_SECONDS)
                    elapsedSeconds.floatValue += deltaSeconds
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    val particles = DefaultSnowParticles

    Canvas(modifier = modifier.clipToBounds()) {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas

        val t = elapsedSeconds.floatValue
        val starStrokeWidth = 1.dp.toPx()

        for (i in particles.indices) {
            val p = particles[i]
            val yNorm = (p.yPhase + t * p.speed) % 1f
            val fadeIn = (yNorm / FADE_IN_FRACTION).coerceIn(0f, 1f)
            val fadeOut = ((1f - yNorm) / FADE_OUT_FRACTION).coerceIn(0f, 1f)
            val effectiveAlpha = p.alpha * fadeIn * fadeOut * themeAlphaMultiplier
            if (effectiveAlpha <= 0.01f) continue

            val driftPx = sin(t * p.driftFreq + p.driftPhase) * p.driftAmpDp.dp.toPx()
            val x = p.xStart * width + driftPx
            val y = yNorm * height
            val radiusPx = p.radiusDp.dp.toPx()
            val color = flakeColor.copy(alpha = effectiveAlpha)

            if (p.isStarFlake) {
                val armLength = radiusPx * 1.35f
                for (angle in StarRayAngles) {
                    val dx = cos(angle) * armLength
                    val dy = sin(angle) * armLength
                    drawLine(
                        color = color,
                        start = Offset(x - dx, y - dy),
                        end = Offset(x + dx, y + dy),
                        strokeWidth = starStrokeWidth,
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(
                    color = flakeColor.copy(alpha = (effectiveAlpha * 0.65f).coerceIn(0f, 1f)),
                    radius = radiusPx * 0.45f,
                    center = Offset(x, y),
                )
            } else {
                drawCircle(
                    color = color,
                    radius = radiusPx,
                    center = Offset(x, y),
                )
            }
        }
    }
}

/**
 * Soft snow/frost rim drawn along the top edge inside a clipped rounded [Card].
 */
@Composable
fun WinterCardSnowRim(
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f

    // custom: winter snow cap highlight adapted for dark/AMOLED and white light-mode cards
    val topColor = if (isDark) {
        lerp(Color.White, colorScheme.primaryContainer, 0.12f).copy(alpha = 0.90f)
    } else {
        lerp(LightFrostTop, colorScheme.primaryContainer, 0.28f).copy(alpha = 0.95f)
    }
    val bottomColor = if (isDark) {
        lerp(Color.White, colorScheme.primary, 0.22f).copy(alpha = 0.62f)
    } else {
        lerp(LightFrostBottom, colorScheme.primaryContainer, 0.35f).copy(alpha = 0.65f)
    }
    val shadowColor = if (isDark) {
        Color.Black.copy(alpha = 0.22f)
    } else {
        lerp(LightFrostGlow, colorScheme.primaryContainer, 0.35f).copy(alpha = 0.32f)
    }
    val lightContourColor = if (isDark) {
        Color.Transparent
    } else {
        lerp(LightFrostContour, colorScheme.primary, 0.28f).copy(alpha = 0.45f)
    }

    val fillPath = remember { Path() }
    val contourPath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        if (w <= 0f) return@Canvas

        contourPath.reset()
        contourPath.moveTo(0f, 4.2.dp.toPx())
        contourPath.cubicTo(
            w * 0.08f, 3.6.dp.toPx(),
            w * 0.14f, 7.0.dp.toPx(),
            w * 0.22f, 6.8.dp.toPx(),
        )
        contourPath.cubicTo(
            w * 0.31f, 6.6.dp.toPx(),
            w * 0.39f, 3.5.dp.toPx(),
            w * 0.48f, 3.7.dp.toPx(),
        )
        contourPath.cubicTo(
            w * 0.58f, 3.9.dp.toPx(),
            w * 0.65f, 7.1.dp.toPx(),
            w * 0.74f, 6.7.dp.toPx(),
        )
        contourPath.cubicTo(
            w * 0.84f, 6.3.dp.toPx(),
            w * 0.92f, 3.6.dp.toPx(),
            w, 4.3.dp.toPx(),
        )

        fillPath.reset()
        fillPath.moveTo(0f, 0f)
        fillPath.lineTo(w, 0f)
        fillPath.lineTo(w, 4.3.dp.toPx())
        fillPath.cubicTo(
            w * 0.92f, 3.6.dp.toPx(),
            w * 0.84f, 6.3.dp.toPx(),
            w * 0.74f, 6.7.dp.toPx(),
        )
        fillPath.cubicTo(
            w * 0.65f, 7.1.dp.toPx(),
            w * 0.58f, 3.9.dp.toPx(),
            w * 0.48f, 3.7.dp.toPx(),
        )
        fillPath.cubicTo(
            w * 0.39f, 3.5.dp.toPx(),
            w * 0.31f, 6.6.dp.toPx(),
            w * 0.22f, 6.8.dp.toPx(),
        )
        fillPath.cubicTo(
            w * 0.14f, 7.0.dp.toPx(),
            w * 0.08f, 3.6.dp.toPx(),
            0f, 4.2.dp.toPx(),
        )
        fillPath.close()

        val shadowOffsetPx = (if (isDark) SNOW_RIM_SHADOW_OFFSET_DARK else SNOW_RIM_SHADOW_OFFSET_LIGHT).toPx()
        translate(top = shadowOffsetPx) {
            drawPath(path = fillPath, color = shadowColor)
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(topColor, bottomColor),
                startY = 0f,
                endY = SNOW_RIM_MAX_HEIGHT.toPx(),
            ),
        )

        if (!isDark) {
            drawPath(
                path = contourPath,
                color = lightContourColor,
                style = Stroke(
                    width = SNOW_RIM_STROKE_WIDTH.toPx(),
                    cap = StrokeCap.Round,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WinterDecorPreviewContent(
    useDarkTheme: Boolean,
    amoledThemeEnabled: Boolean = false,
) {
    val achievementsManager = remember { AchievementsManager() }
    AppTheme(
        useDarkTheme = useDarkTheme,
        amoledThemeEnabled = amoledThemeEnabled,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(bottom = Spacing.lg),
        ) {
            HomeTopAppBar(
                unlockedAchievements = setOf("nosmoke_1d", "nosmoke_3d"),
                achievementsManager = achievementsManager,
                onNavigateToAchievements = {},
                winterDecorActive = true,
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        HeroTimerSection(
                            lastEntryTimestamp = PREVIEW_TIME_MS - (5 * 24 * 3_600_000L + 14 * 3_600_000L),
                            unlockedAchievements = setOf("nosmoke_1d", "nosmoke_3d"),
                            currentTimeMillis = { PREVIEW_TIME_MS },
                        )
                    }
                    WinterCardSnowRim(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(12.dp),
                    )
                }
            }
        }
    }
}

private const val PREVIEW_TIME_MS = 1_798_213_800_000L

@PreviewLightDark
@Composable
private fun WinterDecorLightDarkPreview() {
    WinterDecorPreviewContent(
        useDarkTheme = isSystemInDarkTheme(),
    )
}

@Preview(name = "Winter Decor - AMOLED", showBackground = true)
@Composable
private fun WinterDecorAmoledPreview() {
    WinterDecorPreviewContent(
        useDarkTheme = true,
        amoledThemeEnabled = true,
    )
}
