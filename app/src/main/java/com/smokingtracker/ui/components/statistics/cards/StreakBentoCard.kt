package com.smokingtracker.ui.components.statistics.cards

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smokingtracker.R
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.subContainer

@Composable
fun StreakBentoCard(
    currentStreakDays: Int,
    longestStreakDays: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryColor = MaterialTheme.colorScheme.primary

    val milestoneTiers = remember { listOf(1, 3, 7, 14, 30, 90, 180, 365) }
    val currentTier = remember(currentStreakDays) {
        if (currentStreakDays >= 365) {
            (currentStreakDays / 365) * 365
        } else {
            milestoneTiers.lastOrNull { currentStreakDays >= it } ?: 0
        }
    }
    val nextMilestone = remember(currentStreakDays) {
        milestoneTiers.firstOrNull { currentStreakDays < it } ?: (((currentStreakDays / 365) + 1) * 365)
    }

    val tierProgress = remember(currentStreakDays, currentTier, nextMilestone) {
        val span = (nextMilestone - currentTier).coerceAtLeast(1)
        ((currentStreakDays - currentTier).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = tierProgress,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "streakProgress",
    )

    Card(
        onClick = onClick,
        modifier = modifier.aspectRatio(1f),
        shape = CircleShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 5.dp.toPx()
                val radius = ((size.minDimension - strokeWidth - 16.dp.toPx()) / 2f).coerceAtLeast(0f)
                if (radius <= 0f) return@Canvas
                val arcCenter = Offset(size.width / 2f, size.height / 2f)

                drawCircle(
                    color = primaryColor.copy(alpha = 0.12f),
                    radius = radius,
                    center = arcCenter,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                val sweepAngle = animatedProgress.coerceIn(0f, 1f) * 360f
                if (sweepAngle > 0f) {
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = Offset(arcCenter.x - radius, arcCenter.y - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.stats_streak_short),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(Spacing.xxs))
                val countStyle = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Black,
                    lineHeight = 36.sp,
                )
                Text(
                    text = "$currentStreakDays",
                    style = countStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = MaterialTheme.typography.titleLarge.fontSize,
                        maxFontSize = countStyle.fontSize,
                    ),
                )
                Text(
                    text = pluralStringResource(R.plurals.stats_days_unit_only, currentStreakDays),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(Spacing.xs))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.subContainer,
                ) {
                    Text(
                        text = stringResource(R.string.stats_streak_best_short, longestStreakDays),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xxs),
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun StreakBentoCardPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            StreakBentoCard(
                currentStreakDays = 12,
                longestStreakDays = 45,
                onClick = {},
                modifier = Modifier
                    .padding(Spacing.lg)
                    .size(172.dp),
            )
        }
    }
}
