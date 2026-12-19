package com.smokingtracker.ui.components.statistics.cards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassEmpty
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.domain.statistics.SmokingIntervalData
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.subContainer

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AverageIntervalBentoCard(
    intervalData: StatisticsManager.SmokingIntervalData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSmokeFreeMode: Boolean = false,
) {
    val context = LocalContext.current

    val primaryColor = MaterialTheme.colorScheme.primary
    val noDataStr = stringResource(R.string.stats_no_data)
    val avgIntervalText = remember(intervalData.avgIntervalMinutes, noDataStr, context) {
        if (intervalData.avgIntervalMinutes > 0) {
            formatMinutesShort(intervalData.avgIntervalMinutes, context)
        } else {
            noDataStr
        }
    }

    Card(
        onClick = onClick,
        modifier = modifier.aspectRatio(1f),
        shape = MaterialShapes.Arch.toShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.xl, bottom = Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Icon(
                    imageVector = Icons.Filled.HourglassEmpty,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(
                        if (isSmokeFreeMode) {
                            R.string.stats_avg_craving_interval_label
                        } else {
                            R.string.stats_avg_interval_label
                        },
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                val valueStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black)
                Text(
                    text = avgIntervalText,
                    style = valueStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = MaterialTheme.typography.titleSmall.fontSize,
                        maxFontSize = valueStyle.fontSize,
                    ),
                )

                val badgeText = when {
                    intervalData.todayAvgMinutes != null && intervalData.todayAvgMinutes > 0 ->
                        formatMinutesShort(intervalData.todayAvgMinutes, context)
                    intervalData.totalIntervalsCount > 0 ->
                        "${intervalData.totalIntervalsCount}"
                    else -> null
                }
                if (badgeText != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.subContainer,
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (intervalData.todayAvgMinutes != null && intervalData.todayAvgMinutes > 0) {
                                primaryColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xxs),
                        )
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
            ) {
                val trackHeight = 4.dp.toPx()
                val midY = size.height / 2f
                val pad = Spacing.xs.toPx()
                val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
                drawLine(
                    color = primaryColor.copy(alpha = 0.2f),
                    start = Offset(pad, midY),
                    end = Offset(size.width - pad, midY),
                    strokeWidth = trackHeight,
                    cap = StrokeCap.Round,
                )
                val spread = (intervalData.maxIntervalMinutes - intervalData.minIntervalMinutes).coerceAtLeast(1).toFloat()
                val dotFraction = if (intervalData.maxIntervalMinutes > intervalData.minIntervalMinutes) {
                    ((intervalData.avgIntervalMinutes - intervalData.minIntervalMinutes) / spread).coerceIn(0f, 1f)
                } else {
                    0.5f
                }
                val dotX = pad + usableW * dotFraction
                drawCircle(
                    color = primaryColor.copy(alpha = 0.24f),
                    radius = 6.dp.toPx(),
                    center = Offset(dotX, midY),
                )
                drawCircle(
                    color = primaryColor,
                    radius = 4.dp.toPx(),
                    center = Offset(dotX, midY),
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun AverageIntervalBentoCardPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            AverageIntervalBentoCard(
                intervalData = SmokingIntervalData(
                    avgIntervalMinutes = 105,
                    minIntervalMinutes = 25,
                    maxIntervalMinutes = 260,
                    todayAvgMinutes = 135,
                    totalIntervalsCount = 84,
                ),
                onClick = {},
                modifier = Modifier
                    .padding(Spacing.lg)
                    .size(172.dp),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun AverageIntervalBentoCardEmptyPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            AverageIntervalBentoCard(
                intervalData = SmokingIntervalData.EMPTY,
                onClick = {},
                modifier = Modifier
                    .padding(Spacing.lg)
                    .size(172.dp),
            )
        }
    }
}
