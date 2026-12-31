package com.smokingtracker.ui.widget.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.WhoRecoveryProgress
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.widget.CapsuleProgressBarPreview
import com.smokingtracker.ui.widget.WidgetPreviewSize
import com.smokingtracker.ui.widget.WidgetSurfaceFrame
import com.smokingtracker.widget.WidgetDataSnapshot
import com.smokingtracker.widget.WidgetResolvedPalette
import com.smokingtracker.widget.WidgetThemeResolver
import kotlin.math.roundToInt

internal object HealthRecoveryWidgetPreviewLogic {

    fun progressPercent(nextStageProgress: Float): Int =
        (nextStageProgress * 100f).roundToInt().coerceIn(0, 100)
}

@Composable
internal fun HealthRecoveryWidgetPreview(
    size: WidgetPreviewSize,
    snapshot: WidgetDataSnapshot,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val who = snapshot.whoProgress
    val percent = HealthRecoveryWidgetPreviewLogic.progressPercent(who.nextStageProgress)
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
        HealthRecoverySquarePreview(
            who = who,
            percent = percent,
            milestoneText = milestoneText,
            remText = remText,
            palette = palette,
            actionShape = actionShape,
            modifier = modifier,
        )
    } else {
        HealthRecoveryWidePreview(
            nextStageProgress = who.nextStageProgress,
            percent = percent,
            milestoneText = milestoneText,
            remText = remText,
            palette = palette,
            actionShape = actionShape,
            modifier = modifier,
        )
    }
}

@Composable
private fun HealthRecoverySquarePreview(
    who: WhoRecoveryProgress,
    percent: Int,
    milestoneText: String,
    remText: String,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val primaryText = WidgetThemeResolver.toComposeColor(palette.primaryText)
    val secondaryText = WidgetThemeResolver.toComposeColor(palette.secondaryText)
    val resistBg = WidgetThemeResolver.toComposeColor(palette.resistBg)
    val resistContent = WidgetThemeResolver.toComposeColor(palette.resistContent)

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
}

@Composable
private fun HealthRecoveryWidePreview(
    nextStageProgress: Float,
    percent: Int,
    milestoneText: String,
    remText: String,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val primaryText = WidgetThemeResolver.toComposeColor(palette.primaryText)
    val secondaryText = WidgetThemeResolver.toComposeColor(palette.secondaryText)
    val resistBg = WidgetThemeResolver.toComposeColor(palette.resistBg)
    val resistContent = WidgetThemeResolver.toComposeColor(palette.resistContent)

    WidgetSurfaceFrame(palette = palette, modifier = modifier.fillMaxWidth(), padding = Spacing.md) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Box(Modifier.size(40.dp).clip(actionShape).background(resistBg), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Favorite, null, tint = resistContent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(milestoneText, style = MaterialTheme.typography.labelMedium, color = primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                CapsuleProgressBarPreview(
                    progress = nextStageProgress,
                    trackColor = WidgetThemeResolver.toComposeColor(palette.progressTrack),
                    fillColor = WidgetThemeResolver.toComposeColor(palette.progressFill),
                )
                Text(remText, style = MaterialTheme.typography.labelSmall, color = secondaryText, maxLines = 1)
            }
            Text("$percent%", style = MaterialTheme.typography.titleSmall, color = resistContent)
        }
    }
}
