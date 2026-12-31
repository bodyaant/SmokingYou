package com.smokingtracker.ui.widget.previews

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.widget.WidgetSurfaceFrame
import com.smokingtracker.widget.QuickAddWidgetProvider
import com.smokingtracker.widget.WidgetDataSnapshot
import com.smokingtracker.widget.WidgetResolvedPalette
import com.smokingtracker.widget.WidgetThemeResolver

internal sealed interface QuickAddBadgeSpec {
    data class Counter(val value: Int) : QuickAddBadgeSpec
    data class Label(@StringRes val labelRes: Int?) : QuickAddBadgeSpec
    data object Empty : QuickAddBadgeSpec
}

internal object QuickAddWidgetPreviewLogic {

    fun resolveBadgeSpec(
        showCounter: Boolean,
        showLabel: Boolean,
        countValue: Int,
        @StringRes labelRes: Int?,
    ): QuickAddBadgeSpec = when {
        showCounter -> QuickAddBadgeSpec.Counter(countValue)
        showLabel -> QuickAddBadgeSpec.Label(labelRes)
        else -> QuickAddBadgeSpec.Empty
    }

    fun resolveFullShapeAlpha(opacityPercent: Int): Float =
        if (opacityPercent <= 0) 1f else (opacityPercent / 100f).coerceAtLeast(0.7f)
}

@Immutable
private data class QuickAddActionVisuals(
    val bgInt: Int,
    val contentInt: Int,
    @StringRes val labelRes: Int?,
    val countVal: Int,
)

@Composable
internal fun QuickAddWidgetPreview(
    snapshot: WidgetDataSnapshot,
    config: EffectiveWidgetConfig,
    palette: WidgetResolvedPalette,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    val effectiveAction = QuickAddWidgetProvider.resolveEffectiveAction(config.quickAddAction, snapshot.isSmokeFreeMode)
    val visuals = when (effectiveAction) {
        QuickAddWidgetAction.LOG_RESIST -> QuickAddActionVisuals(
            bgInt = palette.resistBg,
            contentInt = palette.resistContent,
            labelRes = R.string.widget_quick_resist_label,
            countVal = snapshot.todayResistedCount,
        )
        QuickAddWidgetAction.OPEN_MINDFUL_PAUSE -> QuickAddActionVisuals(
            bgInt = palette.secondaryActionBg,
            contentInt = palette.secondaryActionContent,
            labelRes = R.string.widget_quick_pause_short,
            countVal = snapshot.todayResistedCount,
        )
        QuickAddWidgetAction.LOG_WITH_TRIGGER -> QuickAddActionVisuals(
            bgInt = palette.accentBg,
            contentInt = palette.accentContent,
            labelRes = R.string.widget_quick_trigger_short,
            countVal = if (snapshot.isSmokeFreeMode) snapshot.todayResistedCount else snapshot.todayCount,
        )
        QuickAddWidgetAction.LOG_SMOKE -> QuickAddActionVisuals(
            bgInt = palette.accentBg,
            contentInt = palette.accentContent,
            labelRes = null,
            countVal = snapshot.todayCount,
        )
    }

    val shapeBg = WidgetThemeResolver.toComposeColor(visuals.bgInt)
    val contentColor = WidgetThemeResolver.toComposeColor(visuals.contentInt)
    val badgeBg = WidgetThemeResolver.toComposeColor(palette.containerBg).copy(alpha = 0.92f)
    val badgeSpec = QuickAddWidgetPreviewLogic.resolveBadgeSpec(
        showCounter = config.quickAddShowCounter,
        showLabel = config.quickAddShowLabel,
        countValue = visuals.countVal,
        labelRes = visuals.labelRes,
    )
    val badgeText = when (badgeSpec) {
        is QuickAddBadgeSpec.Counter -> badgeSpec.value.toString()
        is QuickAddBadgeSpec.Label -> badgeSpec.labelRes?.let { stringResource(it) } ?: "+1"
        QuickAddBadgeSpec.Empty -> ""
    }

    if (config.quickAddFullShape) {
        QuickAddFullShapePreview(
            action = effectiveAction,
            shapeBg = shapeBg,
            shapeAlpha = QuickAddWidgetPreviewLogic.resolveFullShapeAlpha(palette.opacityPercent),
            contentColor = contentColor,
            badgeBg = badgeBg,
            badgeText = badgeText,
            actionShape = actionShape,
            modifier = modifier,
        )
    } else {
        QuickAddFramedPreview(
            action = effectiveAction,
            palette = palette,
            shapeBg = shapeBg,
            contentColor = contentColor,
            badgeText = badgeText,
            actionShape = actionShape,
            modifier = modifier,
        )
    }
}

@Composable
private fun QuickAddFullShapePreview(
    action: QuickAddWidgetAction,
    shapeBg: Color,
    shapeAlpha: Float,
    contentColor: Color,
    badgeBg: Color,
    badgeText: String,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(88.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(actionShape)
                .background(shapeBg.copy(alpha = shapeAlpha)),
            contentAlignment = Alignment.Center,
        ) {
            QuickActionIcon(action, contentColor, 30.dp)
        }
        if (badgeText.isNotEmpty()) {
            Surface(
                shape = CircleShape,
                color = badgeBg,
                contentColor = contentColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = Spacing.xs),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xxs),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun QuickAddFramedPreview(
    action: QuickAddWidgetAction,
    palette: WidgetResolvedPalette,
    shapeBg: Color,
    contentColor: Color,
    badgeText: String,
    actionShape: Shape,
    modifier: Modifier = Modifier,
) {
    WidgetSurfaceFrame(palette = palette, modifier = modifier.size(88.dp), padding = Spacing.sm) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(actionShape)
                    .background(shapeBg),
                contentAlignment = Alignment.Center,
            ) {
                QuickActionIcon(action, contentColor, 22.dp)
            }
            if (badgeText.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.xxs))
                Text(badgeText, style = MaterialTheme.typography.labelSmall, color = contentColor, maxLines = 1)
            }
        }
    }
}

@Composable
private fun QuickActionIcon(action: QuickAddWidgetAction, tint: Color, size: Dp) {
    when (action) {
        QuickAddWidgetAction.LOG_SMOKE -> Icon(painterResource(R.drawable.ic_cigarettebase), null, tint = tint, modifier = Modifier.size(size))
        QuickAddWidgetAction.LOG_RESIST -> Icon(painterResource(R.drawable.ic_shield), null, tint = tint, modifier = Modifier.size(size))
        QuickAddWidgetAction.OPEN_MINDFUL_PAUSE -> Icon(Icons.Filled.Air, null, tint = tint, modifier = Modifier.size(size))
        QuickAddWidgetAction.LOG_WITH_TRIGGER -> Icon(Icons.Filled.LocalOffer, null, tint = tint, modifier = Modifier.size(size))
    }
}
