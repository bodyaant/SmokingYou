package com.smokingtracker.ui.components.statistics.cards

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LifeReclaimedBentoCard(
    lifeMinutes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val formattedLife = remember(lifeMinutes, context) {
        formatMinutesShort(lifeMinutes, context)
    }

    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }

    val heartScaleState: State<Float>
    val ekgPhaseState: State<Float>
    if (reducedMotion) {
        heartScaleState = rememberUpdatedState(1f)
        ekgPhaseState = rememberUpdatedState(0.51f)
    } else {
        // custom: infinite heart pulse / EKG
        val infiniteTransition = rememberInfiniteTransition(label = "ekgTransition")
        heartScaleState = infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                // custom: infinite heart pulse
                animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "heartPulse",
        )
        ekgPhaseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                // custom: infinite EKG phase
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ekgPhase",
        )
    }
    val ekgPath = remember { Path() }

    Card(
        onClick = onClick,
        modifier = modifier.aspectRatio(1f),
        shape = MaterialShapes.Cookie4Sided.toShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Extra vertical inset: Cookie4Sided pinches in at top/bottom, so pull header and EKG toward center.
                .padding(horizontal = Spacing.xl, vertical = Spacing.xl + Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        val scale = heartScaleState.value
                        scaleX = scale
                        scaleY = scale
                    },
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = tertiaryColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.stats_life_saved),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val valueStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black)
            Text(
                text = formattedLife,
                style = valueStyle,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = MaterialTheme.typography.titleMedium.fontSize,
                    maxFontSize = valueStyle.fontSize,
                ),
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.xs)
                    .height(24.dp),
            ) {
                val width = size.width
                val height = size.height
                if (width <= 0f || height <= 0f) return@Canvas
                val midY = height * 0.5f

                ekgPath.rewind()
                ekgPath.moveTo(0f, midY)

                val cycleCount = 3
                val cycleWidth = (width / cycleCount.toFloat()).coerceAtLeast(1f)

                for (i in 0 until cycleCount) {
                    val startX = i * cycleWidth
                    ekgPath.lineTo(startX + cycleWidth * 0.20f, midY)
                    ekgPath.lineTo(startX + cycleWidth * 0.28f, midY - height * 0.22f)
                    ekgPath.lineTo(startX + cycleWidth * 0.36f, midY)
                    ekgPath.lineTo(startX + cycleWidth * 0.44f, midY + height * 0.12f)
                    ekgPath.lineTo(startX + cycleWidth * 0.52f, midY - height * 0.48f)
                    ekgPath.lineTo(startX + cycleWidth * 0.60f, midY + height * 0.28f)
                    ekgPath.lineTo(startX + cycleWidth * 0.68f, midY)
                    ekgPath.lineTo(startX + cycleWidth * 0.78f, midY - height * 0.18f)
                    ekgPath.lineTo(startX + cycleWidth * 0.88f, midY)
                    ekgPath.lineTo(startX + cycleWidth, midY)
                }

                drawPath(
                    path = ekgPath,
                    color = tertiaryColor.copy(alpha = 0.35f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )

                val dotX = width * ekgPhaseState.value
                val cycleIndex = (dotX / cycleWidth).toInt().coerceIn(0, cycleCount - 1)
                val localX = dotX - (cycleIndex * cycleWidth)
                val normX = localX / cycleWidth

                val dotY = when {
                    normX < 0.20f -> midY
                    normX < 0.28f -> midY + ((normX - 0.20f) / 0.08f) * (-height * 0.22f)
                    normX < 0.36f -> (midY - height * 0.22f) + ((normX - 0.28f) / 0.08f) * (height * 0.22f)
                    normX < 0.44f -> midY + ((normX - 0.36f) / 0.08f) * (height * 0.12f)
                    normX < 0.52f -> (midY + height * 0.12f) + ((normX - 0.44f) / 0.08f) * (-height * 0.60f)
                    normX < 0.60f -> (midY - height * 0.48f) + ((normX - 0.52f) / 0.08f) * (height * 0.76f)
                    normX < 0.68f -> (midY + height * 0.28f) + ((normX - 0.60f) / 0.08f) * (-height * 0.28f)
                    normX < 0.78f -> midY + ((normX - 0.68f) / 0.10f) * (-height * 0.18f)
                    normX < 0.88f -> (midY - height * 0.18f) + ((normX - 0.78f) / 0.10f) * (height * 0.18f)
                    else -> midY
                }

                drawCircle(
                    color = tertiaryColor.copy(alpha = 0.3f),
                    radius = 6.dp.toPx(),
                    center = Offset(dotX, dotY),
                )
                drawCircle(
                    color = tertiaryColor,
                    radius = 3.dp.toPx(),
                    center = Offset(dotX, dotY),
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun LifeReclaimedBentoCardPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            LifeReclaimedBentoCard(
                lifeMinutes = 6820,
                onClick = {},
                modifier = Modifier
                    .padding(Spacing.lg)
                    .size(172.dp),
            )
        }
    }
}
