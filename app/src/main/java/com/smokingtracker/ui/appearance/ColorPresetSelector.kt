package com.smokingtracker.ui.appearance

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.ColorPreset
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.staticColorSchemeOrNull
import kotlinx.coroutines.flow.first

@StringRes
private fun ColorPreset.labelRes(): Int = when (this) {
    ColorPreset.SYSTEM -> R.string.color_preset_system
    ColorPreset.FOREST_SAGE -> R.string.color_preset_sage
    ColorPreset.SUNSET_ROSE -> R.string.color_preset_rose
    ColorPreset.OCEAN_DEEP -> R.string.color_preset_ocean
    ColorPreset.PURPLE_NEBULA -> R.string.color_preset_purple
    ColorPreset.AMBER_GOLD -> R.string.color_preset_amber
    ColorPreset.CRIMSON_BERRY -> R.string.color_preset_crimson
    ColorPreset.SLATE_MONO -> R.string.color_preset_slate
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ColorPresetSelector(
    currentPreset: ColorPreset,
    useDarkTheme: Boolean,
    onPresetChange: (ColorPreset) -> Unit,
    modifier: Modifier = Modifier,
    vibrationEnabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState = rememberLazyListState(),
) {
    val presets = ColorPreset.entries
    val selectedIndex = presets.indexOf(currentPreset).coerceAtLeast(0)

    LaunchedEffect(selectedIndex) {
        if (listState.layoutInfo.visibleItemsInfo.isEmpty()) {
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
        }
        val info = listState.layoutInfo
        val visible = info.visibleItemsInfo.firstOrNull { it.index == selectedIndex }
        val viewportStart = info.viewportStartOffset + info.beforeContentPadding
        val viewportEnd = info.viewportEndOffset - info.afterContentPadding
        when {
            visible == null -> listState.animateScrollToItem(selectedIndex)
            visible.offset < viewportStart ->
                listState.animateScrollBy((visible.offset - viewportStart).toFloat())
            visible.offset + visible.size > viewportEnd ->
                listState.animateScrollBy((visible.offset + visible.size - viewportEnd).toFloat())
        }
    }

    // custom: 40x40dp connected swatches with exact 2dp ConnectedSpaceBetween gap instead of 48dp touch inflation
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        LazyRow(
            state = listState,
            modifier = modifier.fillMaxWidth(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(presets, key = { _, preset -> preset }) { index, preset ->
                val isChecked = currentPreset == preset
                val presetName = stringResource(preset.labelRes())
                val scheme = preset.staticColorSchemeOrNull(useDarkTheme)
                val colors = if (scheme == null) {
                    ToggleButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    ToggleButtonDefaults.colors(
                        containerColor = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer,
                        checkedContainerColor = scheme.primary,
                        checkedContentColor = scheme.onPrimary
                    )
                }
                val shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    presets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }

                ColorPresetButton(
                    checked = isChecked,
                    label = presetName,
                    shapes = shapes,
                    colors = colors,
                    vibrationEnabled = vibrationEnabled,
                    onSelect = { onPresetChange(preset) },
                    uncheckedIcon = if (preset == ColorPreset.SYSTEM) Icons.Filled.AutoAwesome else null
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ColorPresetButton(
    checked: Boolean,
    label: String,
    shapes: ToggleButtonShapes,
    colors: ToggleButtonColors,
    vibrationEnabled: Boolean,
    onSelect: () -> Unit,
    uncheckedIcon: ImageVector? = null,
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val motion = MaterialTheme.motionScheme
    val swatchSize = ToggleButtonDefaults.MinHeight

    ToggleButton(
        checked = checked,
        onCheckedChange = {
            if (!checked) {
                HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                onSelect()
            }
        },
        shapes = shapes,
        colors = colors,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .widthIn(min = swatchSize)
            // Unchecked items render without visible text; expose the preset name to TalkBack.
            .semantics {
                role = Role.RadioButton
                if (!checked) contentDescription = label
            }
    ) {
        AnimatedContent(
            targetState = checked,
            transitionSpec = {
                (fadeIn(animationSpec = motion.defaultEffectsSpec()) +
                    scaleIn(initialScale = 0.85f, animationSpec = motion.defaultSpatialSpec()))
                    .togetherWith(
                        fadeOut(animationSpec = motion.fastEffectsSpec()) +
                            scaleOut(targetScale = 0.85f, animationSpec = motion.fastSpatialSpec())
                    )
                    .using(
                        SizeTransform(clip = false) { _, _ ->
                            motion.fastSpatialSpec()
                        }
                    )
            },
            label = "color_preset_content"
        ) { isChecked ->
            if (isChecked) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(ToggleButtonDefaults.IconSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(ToggleButtonDefaults.IconSize)
                    )
                    Text(
                        text = label,
                        maxLines = 1
                    )
                }
            } else if (uncheckedIcon != null) {
                Box(
                    modifier = Modifier.size(swatchSize),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = uncheckedIcon,
                        contentDescription = null,
                        modifier = Modifier.size(ToggleButtonDefaults.IconSize)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(swatchSize))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ColorPresetSelectorPreviewCard(
    currentPreset: ColorPreset,
    initialFirstVisibleIndex: Int = 0,
) {
    val darkTheme = isSystemInDarkTheme()
    AppTheme(useDarkTheme = darkTheme, colorPreset = currentPreset) {
        Surface(
            shape = ListItemDefaults.segmentedShapes(0, 1).shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.padding(Spacing.lg)
        ) {
            ColorPresetSelector(
                currentPreset = currentPreset,
                useDarkTheme = darkTheme,
                onPresetChange = {},
                contentPadding = PaddingValues(horizontal = Spacing.lg),
                listState = rememberLazyListState(initialFirstVisibleItemIndex = initialFirstVisibleIndex),
                modifier = Modifier.padding(vertical = Spacing.lg)
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ColorPresetSelectorSystemPreview() {
    ColorPresetSelectorPreviewCard(currentPreset = ColorPreset.SYSTEM)
}

@PreviewLightDark
@Composable
private fun ColorPresetSelectorPresetPreview() {
    ColorPresetSelectorPreviewCard(currentPreset = ColorPreset.FOREST_SAGE)
}

@Preview(name = "Trailing Preset + Large Font", fontScale = 1.3f, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun ColorPresetSelectorTrailingLargeFontPreview() {
    ColorPresetSelectorPreviewCard(
        currentPreset = ColorPreset.SLATE_MONO,
        initialFirstVisibleIndex = 2
    )
}
