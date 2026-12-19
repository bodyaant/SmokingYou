package com.smokingtracker.ui.components.triggers.cards

import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.components.triggers.getTriggerIcon
import com.smokingtracker.ui.components.triggers.models.QuadrantDominantTrigger
import com.smokingtracker.ui.components.triggers.resolveTriggerLabel
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TriggerTimeDistributionCard(
    dominants: List<QuadrantDominantTrigger>,
    onTriggerSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val quadrantMeta = listOf(
        Triple(stringResource(R.string.day_part_night).substringBefore(" ("), "00–06", Icons.Filled.Bedtime),
        Triple(stringResource(R.string.day_part_morning).substringBefore(" ("), "06–12", Icons.Filled.WbTwilight),
        Triple(stringResource(R.string.day_part_afternoon).substringBefore(" ("), "12–18", Icons.Filled.WbSunny),
        Triple(stringResource(R.string.day_part_evening).substringBefore(" ("), "18–24", Icons.Filled.NightsStay),
    )

    val maxQuadrantTotal = remember(dominants) {
        dominants.maxOfOrNull { it.totalInQuadrant } ?: 0
    }

    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionHeader(
            text = stringResource(R.string.trigger_time_patterns_title),
            first = true,
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            dominants.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    rowItems.forEach { dominant ->
                        val (qName, qHours, qIcon) = quadrantMeta[dominant.quadrantIndex]
                        val triggerKey = dominant.triggerKey
                        val hasData = triggerKey != null && dominant.count > 0
                        val isPeakQuadrant = hasData && maxQuadrantTotal > 0 && dominant.totalInQuadrant == maxQuadrantTotal
                        val pct = if (dominant.totalInQuadrant > 0) {
                            ((dominant.count.toFloat() / dominant.totalInQuadrant) * 100f).roundToInt()
                        } else {
                            0
                        }
                        val triggerName = triggerKey?.let { resolveTriggerLabel(it) } ?: ""

                        val tileContent: @Composable () -> Unit = {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                    ) {
                                        Icon(
                                            imageVector = qIcon,
                                            contentDescription = null,
                                            tint = if (isPeakQuadrant) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = qName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = qHours,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(start = Spacing.xs),
                                    )
                                }

                                if (hasData) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                    ) {
                                        ContainerIcon(
                                            icon = getTriggerIcon(triggerKey),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            backdropColor = MaterialTheme.colorScheme.primaryContainer,
                                            size = 36.dp,
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                                        ) {
                                            Text(
                                                text = triggerName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "$pct% · ${dominant.count}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isPeakQuadrant) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.trigger_no_activity_period),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        if (triggerKey != null && dominant.count > 0) {
                            Surface(
                                onClick = { onTriggerSelected(triggerKey) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                shape = MaterialTheme.shapes.largeIncreased,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                content = tileContent,
                            )
                        } else {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .semantics(mergeDescendants = true) {},
                                shape = MaterialTheme.shapes.largeIncreased,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                content = tileContent,
                            )
                        }
                    }

                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun TriggerTimeDistributionCardPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            TriggerTimeDistributionCard(
                dominants = listOf(
                    QuadrantDominantTrigger(0, null, 0, 0),
                    QuadrantDominantTrigger(1, "Food/Coffee", 6, 8),
                    QuadrantDominantTrigger(2, "Stress", 9, 14),
                    QuadrantDominantTrigger(3, "Social", 4, 7),
                ),
                onTriggerSelected = {},
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}
