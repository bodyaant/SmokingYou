package com.smokingtracker.ui.widget.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.widget.CapsuleProgressBarPreview
import com.smokingtracker.ui.widget.MiniSevenDayBarsPreview
import com.smokingtracker.ui.widget.WidgetPreviewSize
import com.smokingtracker.ui.widget.WidgetSurfaceFrame
import com.smokingtracker.widget.WidgetDataSnapshot
import com.smokingtracker.widget.WidgetResolvedPalette
import com.smokingtracker.widget.WidgetThemeResolver
import java.util.Locale

internal object DailySummaryWidgetPreviewLogic {

    fun isLimitExceeded(snapshot: WidgetDataSnapshot): Boolean =
        !snapshot.isSmokeFreeMode && snapshot.dailyLimit > 0 && snapshot.todayCount > snapshot.dailyLimit

    fun resolveProgress(snapshot: WidgetDataSnapshot): Float = when {
        snapshot.isSmokeFreeMode -> snapshot.whoProgress.nextStageProgress
        snapshot.dailyLimit > 0 -> (snapshot.todayCount.toFloat() / snapshot.dailyLimit).coerceIn(0f, 1f)
        else -> 0f
    }

    fun normalizeSevenDayCounts(counts: List<Int>): List<Int> =
        com.smokingtracker.ui.widget.normalizeSevenDayCounts(counts)
}

@Composable
internal fun DailySummaryWidgetPreview(
    size: WidgetPreviewSize,
    snapshot: WidgetDataSnapshot,
    config: EffectiveWidgetConfig,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    val secondaryText = WidgetThemeResolver.toComposeColor(palette.secondaryText)
    val errorColor = WidgetThemeResolver.toComposeColor(palette.limitExceededText)
    val isSmokeFree = snapshot.isSmokeFreeMode

    if (size == WidgetPreviewSize.S_4X2) {
        WidgetSurfaceFrame(
            palette = palette,
            modifier = modifier.fillMaxWidth().height(148.dp),
            padding = Spacing.md,
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                DailySummaryLeftColumn(
                    snapshot = snapshot,
                    showActions = config.dailySummaryShowActions,
                    palette = palette,
                    actionShape = actionShape,
                    modifier = Modifier.weight(0.95f),
                )
                DailySummarySevenDayPanel(
                    snapshot = snapshot,
                    isSmokeFree = isSmokeFree,
                    palette = palette,
                    secondaryText = secondaryText,
                    errorColor = errorColor,
                    locale = locale,
                    modifier = Modifier.weight(1.05f).fillMaxHeight(),
                )
            }
        }
    } else {
        WidgetSurfaceFrame(
            palette = palette,
            modifier = modifier.size(width = 168.dp, height = 148.dp),
            padding = Spacing.md,
        ) {
            DailySummaryLeftColumn(
                snapshot = snapshot,
                showActions = config.dailySummaryShowActions,
                palette = palette,
                actionShape = actionShape,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DailySummaryLeftColumn(
    snapshot: WidgetDataSnapshot,
    showActions: Boolean,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val primaryText = WidgetThemeResolver.toComposeColor(palette.primaryText)
    val secondaryText = WidgetThemeResolver.toComposeColor(palette.secondaryText)
    val accentBg = WidgetThemeResolver.toComposeColor(palette.accentBg)
    val accentContent = WidgetThemeResolver.toComposeColor(palette.accentContent)
    val resistBg = WidgetThemeResolver.toComposeColor(palette.resistBg)
    val resistContent = WidgetThemeResolver.toComposeColor(palette.resistContent)
    val errorColor = WidgetThemeResolver.toComposeColor(palette.limitExceededText)
    val isSmokeFree = snapshot.isSmokeFreeMode
    val isExceeded = DailySummaryWidgetPreviewLogic.isLimitExceeded(snapshot)

    Column(modifier = modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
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
                progress = DailySummaryWidgetPreviewLogic.resolveProgress(snapshot),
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
        if (showActions) {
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

@Composable
private fun DailySummarySevenDayPanel(
    snapshot: WidgetDataSnapshot,
    isSmokeFree: Boolean,
    palette: WidgetResolvedPalette,
    secondaryText: Color,
    errorColor: Color,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.SpaceBetween) {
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
