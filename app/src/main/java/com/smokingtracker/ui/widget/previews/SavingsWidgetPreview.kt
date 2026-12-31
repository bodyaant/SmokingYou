package com.smokingtracker.ui.widget.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.widget.CapsuleProgressBarPreview
import com.smokingtracker.ui.widget.WidgetPreviewSize
import com.smokingtracker.ui.widget.WidgetSurfaceFrame
import com.smokingtracker.widget.WidgetDataSnapshot
import com.smokingtracker.widget.WidgetLayoutBinder
import com.smokingtracker.widget.WidgetResolvedPalette
import com.smokingtracker.widget.WidgetThemeResolver
import kotlin.math.roundToInt

internal object SavingsWidgetPreviewLogic {

    fun goalPercent(progress: Float): Int = (progress * 100f).roundToInt().coerceIn(0, 100)

    fun shouldShowGoalSection(savingsShowGoal: Boolean, savingsGoalAmount: Float): Boolean =
        savingsShowGoal && savingsGoalAmount > 0f
}

@Composable
internal fun SavingsWidgetPreview(
    size: WidgetPreviewSize,
    snapshot: WidgetDataSnapshot,
    config: EffectiveWidgetConfig,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    val money = WidgetLayoutBinder.formatMoney(snapshot.savingsData.totalMoneySaved, snapshot.currencySymbol, locale)
    val avoided = snapshot.savingsData.totalAvoidedCigarettes

    if (size == WidgetPreviewSize.S_2X1) {
        SavingsCompactPreview(
            money = money,
            avoided = avoided,
            palette = palette,
            actionShape = actionShape,
            modifier = modifier,
        )
    } else {
        SavingsCardPreview(
            money = money,
            avoided = avoided,
            snapshot = snapshot,
            showGoal = config.savingsShowGoal,
            palette = palette,
            actionShape = actionShape,
            modifier = modifier,
        )
    }
}

@Composable
private fun SavingsCompactPreview(
    money: String,
    avoided: Int,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val primaryText = WidgetThemeResolver.toComposeColor(palette.primaryText)
    val secondaryText = WidgetThemeResolver.toComposeColor(palette.secondaryText)
    val resistBg = WidgetThemeResolver.toComposeColor(palette.resistBg)
    val resistContent = WidgetThemeResolver.toComposeColor(palette.resistContent)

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
}

@Composable
private fun SavingsCardPreview(
    money: String,
    avoided: Int,
    snapshot: WidgetDataSnapshot,
    showGoal: Boolean,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val primaryText = WidgetThemeResolver.toComposeColor(palette.primaryText)
    val secondaryText = WidgetThemeResolver.toComposeColor(palette.secondaryText)
    val resistBg = WidgetThemeResolver.toComposeColor(palette.resistBg)
    val resistContent = WidgetThemeResolver.toComposeColor(palette.resistContent)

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
            if (SavingsWidgetPreviewLogic.shouldShowGoalSection(showGoal, snapshot.savingsGoalAmount)) {
                val percent = SavingsWidgetPreviewLogic.goalPercent(snapshot.savingsGoalProgress)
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
