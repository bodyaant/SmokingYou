package com.smokingtracker.ui.statistics.detail

import kotlin.math.roundToInt
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.components.statistics.WhoRecoveryMilestone
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.ui.designsystem.AppLinearWavyProgressIndicator
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.statistics.sections.DEFAULT_WHO_MILESTONES
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WhoRecoveryDetailScreen(
    milestones: List<WhoRecoveryMilestone>,
    timeElapsedMinutes: Float,
    hasAnchor: Boolean = true,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val effectiveElapsedMinutes = if (hasAnchor) timeElapsedMinutes else 0f
    val completedCount = if (hasAnchor) milestones.count { effectiveElapsedMinutes >= it.targetMinutes } else 0
    val percent = if (milestones.isNotEmpty()) (completedCount * 100) / milestones.size else 0
    val activeIndex = if (hasAnchor) milestones.indexOfFirst { effectiveElapsedMinutes < it.targetMinutes } else -1
    val nextMilestone = if (hasAnchor) milestones.getOrNull(activeIndex) else null

    val indicatorPolygons = remember {
        listOf(
            MaterialShapes.Cookie12Sided,
            MaterialShapes.Sunny,
            MaterialShapes.Cookie4Sided,
            MaterialShapes.Clover4Leaf,
            MaterialShapes.Cookie6Sided,
            MaterialShapes.SoftBurst,
        )
    }

    StatDetailScaffold(
        title = stringResource(R.string.stats_sheet_who_title),
        onBack = onBack,
    ) {
        item(key = "who_hero") {
            StatHeroCard(
                value = "$percent%",
                label = stringResource(R.string.stats_sheet_who_subtitle),
                icon = Icons.Filled.MedicalServices,
                badgeText = stringResource(R.string.stats_sheet_who_progress_format, completedCount, milestones.size),
                accentColor = MaterialTheme.colorScheme.tertiary,
                accentContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                onAccentContainerColor = MaterialTheme.colorScheme.onTertiaryContainer,
                iconShape = MaterialShapes.Cookie12Sided.toShape(),
            )
        }

        item(key = "who_next") {
            if (!hasAnchor) {
                SheetHint(stringResource(R.string.stats_detail_who_no_anchor_hint))
            } else if (nextMilestone != null) {
                val stageProgress = (effectiveElapsedMinutes / nextMilestone.targetMinutes).coerceIn(0f, 1f)
                val animatedStageProgress by animateFloatAsState(
                    targetValue = stageProgress,
                    animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
                    label = "whoStageProgress",
                )
                val remainingMinutes = ceil((nextMilestone.targetMinutes - effectiveElapsedMinutes).coerceAtLeast(1f)).toInt()
                val remainingText = formatMinutesShort(remainingMinutes, context)

                StatDetailCard {
                    StatDetailCardHeader(
                        title = stringResource(R.string.stats_detail_who_next_stage),
                        icon = Icons.Filled.Schedule,
                        tint = MaterialTheme.colorScheme.tertiary,
                        trailing = {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.stats_detail_who_remaining, remainingText),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                                )
                            }
                        },
                    )
                    Text(
                        text = "${stringResource(nextMilestone.timeResId)} • ${stringResource(nextMilestone.labelResId)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    AppLinearWavyProgressIndicator(
                        progress = { animatedStageProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            } else {
                StatDetailCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = stringResource(R.string.stats_detail_who_all_complete),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
        }

        item(key = "who_timeline") {
            StatDetailCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    milestones.forEachIndexed { index, milestone ->
                        val isCompleted = hasAnchor && effectiveElapsedMinutes >= milestone.targetMinutes
                        val isActive = hasAnchor && index == activeIndex
                        val progress = if (hasAnchor) (effectiveElapsedMinutes / milestone.targetMinutes).coerceIn(0f, 1f) else 0f
                        val isLast = index == milestones.lastIndex

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .semantics(mergeDescendants = true) {},
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxHeight(),
                            ) {
                                when {
                                    isCompleted -> {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onTertiary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                    isActive -> {
                                        LoadingIndicator(
                                            modifier = Modifier.size(28.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            polygons = indicatorPolygons,
                                        )
                                    }
                                    else -> {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .background(
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                                            shape = CircleShape,
                                                        ),
                                                )
                                            }
                                        }
                                    }
                                }

                                if (!isLast) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .weight(1f)
                                            .padding(vertical = Spacing.xs)
                                            .background(
                                                color = if (isCompleted) {
                                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                },
                                                shape = CircleShape,
                                            ),
                                    )
                                }
                            }

                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = when {
                                    isActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    isCompleted -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(bottom = if (isLast) 0.dp else Spacing.sm),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.md),
                                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(milestone.timeResId),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = when {
                                                isCompleted -> MaterialTheme.colorScheme.tertiary
                                                isActive -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                        Text(
                                            text = if (isCompleted) {
                                                stringResource(R.string.stats_sheet_who_completed)
                                            } else {
                                                "${(progress * 100f).roundToInt()}%"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isCompleted) {
                                                MaterialTheme.colorScheme.tertiary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                    Text(
                                        text = stringResource(milestone.labelResId),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "who_disclaimer") {
            SheetHint(stringResource(R.string.medical_disclaimer_short_hint))
        }
    }
}

@PreviewLightDark
@Composable
private fun WhoRecoveryDetailScreenPreview() {
    AppTheme {
        WhoRecoveryDetailScreen(
            milestones = DEFAULT_WHO_MILESTONES,
            timeElapsedMinutes = 5200f,
            onBack = {},
        )
    }
}
