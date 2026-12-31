package com.smokingtracker.ui.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.data.preferences.WidgetColorSource
import com.smokingtracker.data.preferences.WidgetShapeStyle
import com.smokingtracker.data.preferences.WidgetThemeMode
import com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WidgetAppearanceControls(
    config: EffectiveWidgetConfig,
    vibrationEnabled: Boolean,
    onColorSourceChange: (WidgetColorSource) -> Unit,
    onThemeModeChange: (WidgetThemeMode) -> Unit,
    onBackgroundOpacityChange: (Int) -> Unit,
    onShapeStyleChange: (WidgetShapeStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        SettingsSectionHeader(stringResource(R.string.widget_section_appearance))

        Surface(
            shape = ListItemDefaults.segmentedShapes(0, 4).shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.widget_color_source_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                SegmentedSelector(
                    options = WidgetColorSource.entries,
                    selected = config.colorSource,
                    onSelect = onColorSourceChange,
                    label = { source ->
                        stringResource(
                            when (source) {
                                WidgetColorSource.SYSTEM_DYNAMIC -> R.string.widget_color_system
                                WidgetColorSource.APP_THEME -> R.string.widget_color_app_theme
                                WidgetColorSource.EXPRESSIVE_ACCENT -> R.string.widget_color_accent
                            }
                        )
                    },
                    vibrationEnabled = vibrationEnabled,
                )
            }
        }

        Surface(
            shape = ListItemDefaults.segmentedShapes(1, 4).shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.widget_theme_mode_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                SegmentedSelector(
                    options = WidgetThemeMode.entries,
                    selected = config.themeMode,
                    onSelect = onThemeModeChange,
                    label = { mode ->
                        stringResource(
                            when (mode) {
                                WidgetThemeMode.FOLLOW_SYSTEM -> R.string.widget_theme_system
                                WidgetThemeMode.FOLLOW_APP -> R.string.widget_theme_app
                                WidgetThemeMode.LIGHT -> R.string.widget_theme_light
                                WidgetThemeMode.DARK -> R.string.widget_theme_dark
                            }
                        )
                    },
                    vibrationEnabled = vibrationEnabled,
                )
            }
        }

        Surface(
            shape = ListItemDefaults.segmentedShapes(2, 4).shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.widget_opacity_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${config.backgroundOpacity}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = config.backgroundOpacity.toFloat(),
                    onValueChange = { raw ->
                        val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(0, 100)
                        if (snapped != config.backgroundOpacity) {
                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                            onBackgroundOpacityChange(snapped)
                        }
                    },
                    valueRange = 0f..100f,
                    steps = 19,
                )
            }
        }

        Surface(
            shape = ListItemDefaults.segmentedShapes(3, 4).shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.widget_shape_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                WidgetShapeSelectorRow(
                    selected = config.shapeStyle,
                    onSelect = onShapeStyleChange,
                    vibrationEnabled = vibrationEnabled,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WidgetShapeSelectorRow(
    selected: WidgetShapeStyle,
    onSelect: (WidgetShapeStyle) -> Unit,
    vibrationEnabled: Boolean,
) {
    val haptic = LocalHapticFeedback.current
    val options = WidgetShapeStyle.entries
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, style ->
            val isSelected = style == selected
            val cd = stringResource(
                when (style) {
                    WidgetShapeStyle.COOKIE_9 -> R.string.widget_shape_cookie9
                    WidgetShapeStyle.COOKIE_12 -> R.string.widget_shape_cookie12
                    WidgetShapeStyle.CIRCLE -> R.string.widget_shape_circle
                    WidgetShapeStyle.SQUIRCLE -> R.string.widget_shape_squircle
                    WidgetShapeStyle.SUNNY -> R.string.widget_shape_sunny
                }
            )
            val buttonShapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            val shapePreview = remember(style) { style.toRoundedPolygon() }
            val composeShape = rememberStepMorphShapeSimple(shapePreview)
            ToggleButton(
                checked = isSelected,
                onCheckedChange = {
                    if (!isSelected) {
                        HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                        onSelect(style)
                    }
                },
                shapes = buttonShapes,
                colors = ToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier
                    .weight(1f)
                    .semantics {
                        role = Role.RadioButton
                        contentDescription = cd
                    },
            ) {
                Surface(
                    shape = composeShape,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    },
                    modifier = Modifier.size(20.dp),
                ) {
                    Box(Modifier.size(20.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberStepMorphShapeSimple(polygon: androidx.graphics.shapes.RoundedPolygon) =
    com.smokingtracker.ui.theme.rememberStepMorphShape(
        target = polygon,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WidgetSpecificControls(
    type: WidgetCatalogType,
    appMode: AppMode,
    config: EffectiveWidgetConfig,
    vibrationEnabled: Boolean,
    onShowResistButtonChange: (Boolean) -> Unit,
    onTimerShowSecondsChange: (Boolean) -> Unit,
    onTimerSecondaryMetricChange: (WidgetTimerSecondaryMetric) -> Unit,
    onQuickAddActionChange: (QuickAddWidgetAction) -> Unit,
    onQuickAddShowCounterChange: (Boolean) -> Unit,
    onQuickAddShowLabelChange: (Boolean) -> Unit,
    onQuickAddFullShapeChange: (Boolean) -> Unit,
    onDailySummaryShowActionsChange: (Boolean) -> Unit,
    onSavingsShowGoalChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSmokeFree = appMode == AppMode.SMOKE_FREE

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        if (type != WidgetCatalogType.HEALTH_RECOVERY) {
            SettingsSectionHeader(stringResource(R.string.widget_section_options))
        }

        when (type) {
            WidgetCatalogType.TIMER -> {
                val count = if (isSmokeFree) 2 else 3
                var idx = 0
                if (!isSmokeFree) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.widget_show_resist_button_title),
                        supporting = stringResource(R.string.widget_show_resist_button_desc),
                        checked = config.showResistButton,
                        onCheckedChange = onShowResistButtonChange,
                        index = idx++,
                        count = count,
                        icon = Icons.Filled.Security,
                    )
                }
                SettingsSwitchRow(
                    title = stringResource(R.string.widget_timer_show_seconds_title),
                    supporting = stringResource(R.string.widget_timer_show_seconds_desc),
                    checked = config.timerShowSeconds,
                    onCheckedChange = onTimerShowSecondsChange,
                    index = idx++,
                    count = count,
                    icon = Icons.Filled.Timer,
                )
                Surface(
                    shape = ListItemDefaults.segmentedShapes(idx, count).shape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.widget_timer_secondary_metric_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val metricOptions = if (isSmokeFree) {
                            listOf(
                                WidgetTimerSecondaryMetric.TODAY_COUNT,
                                WidgetTimerSecondaryMetric.SAVINGS,
                                WidgetTimerSecondaryMetric.NEXT_MILESTONE,
                            )
                        } else {
                            WidgetTimerSecondaryMetric.entries
                        }
                        val selectedMetric = if (isSmokeFree && config.timerSecondaryMetric == WidgetTimerSecondaryMetric.NEXT_PACING) {
                            WidgetTimerSecondaryMetric.TODAY_COUNT
                        } else {
                            config.timerSecondaryMetric
                        }
                        SegmentedSelector(
                            options = metricOptions,
                            selected = selectedMetric,
                            onSelect = onTimerSecondaryMetricChange,
                            label = { metric ->
                                stringResource(
                                    when (metric) {
                                        WidgetTimerSecondaryMetric.TODAY_COUNT -> R.string.widget_metric_today
                                        WidgetTimerSecondaryMetric.SAVINGS -> R.string.widget_metric_savings
                                        WidgetTimerSecondaryMetric.NEXT_MILESTONE -> R.string.widget_metric_milestone
                                        WidgetTimerSecondaryMetric.NEXT_PACING -> R.string.widget_metric_pacing
                                    }
                                )
                            },
                            vibrationEnabled = vibrationEnabled,
                        )
                    }
                }
            }

            WidgetCatalogType.QUICK_ADD -> {
                val actions = if (isSmokeFree) {
                    listOf(
                        QuickAddWidgetAction.LOG_RESIST,
                        QuickAddWidgetAction.OPEN_MINDFUL_PAUSE,
                        QuickAddWidgetAction.LOG_WITH_TRIGGER,
                    )
                } else {
                    QuickAddWidgetAction.entries
                }
                val selectedAction = if (isSmokeFree && config.quickAddAction == QuickAddWidgetAction.LOG_SMOKE) {
                    QuickAddWidgetAction.LOG_RESIST
                } else {
                    config.quickAddAction
                }
                Surface(
                    shape = ListItemDefaults.segmentedShapes(0, 4).shape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.widget_quick_action_selector_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        SegmentedSelector(
                            options = actions,
                            selected = selectedAction,
                            onSelect = onQuickAddActionChange,
                            label = { action ->
                                stringResource(
                                    when (action) {
                                        QuickAddWidgetAction.LOG_SMOKE -> R.string.widget_quick_action_smoke
                                        QuickAddWidgetAction.LOG_RESIST -> R.string.widget_quick_action_resist
                                        QuickAddWidgetAction.OPEN_MINDFUL_PAUSE -> R.string.widget_quick_action_pause
                                        QuickAddWidgetAction.LOG_WITH_TRIGGER -> R.string.widget_quick_action_trigger
                                    }
                                )
                            },
                            icon = { action ->
                                when (action) {
                                    QuickAddWidgetAction.LOG_SMOKE -> Icons.Filled.SmokingRooms
                                    QuickAddWidgetAction.LOG_RESIST -> Icons.Filled.Security
                                    QuickAddWidgetAction.OPEN_MINDFUL_PAUSE -> Icons.Filled.Air
                                    QuickAddWidgetAction.LOG_WITH_TRIGGER -> Icons.Filled.LocalOffer
                                }
                            },
                            iconOnly = true,
                            vibrationEnabled = vibrationEnabled,
                        )
                        Text(
                            text = stringResource(
                                when (selectedAction) {
                                    QuickAddWidgetAction.LOG_SMOKE -> R.string.widget_quick_add_info_text
                                    QuickAddWidgetAction.LOG_RESIST -> R.string.widget_quick_resist_info_text
                                    QuickAddWidgetAction.OPEN_MINDFUL_PAUSE -> R.string.widget_quick_pause_info_text
                                    QuickAddWidgetAction.LOG_WITH_TRIGGER -> R.string.widget_quick_trigger_info_text
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                SettingsSwitchRow(
                    title = stringResource(R.string.widget_quick_full_shape_title),
                    supporting = stringResource(R.string.widget_quick_full_shape_desc),
                    checked = config.quickAddFullShape,
                    onCheckedChange = onQuickAddFullShapeChange,
                    index = 1,
                    count = 4,
                    icon = Icons.Filled.Category,
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.widget_quick_show_counter_title),
                    supporting = stringResource(R.string.widget_quick_show_counter_desc),
                    checked = config.quickAddShowCounter,
                    onCheckedChange = onQuickAddShowCounterChange,
                    index = 2,
                    count = 4,
                    icon = Icons.Filled.FormatListNumbered,
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.widget_quick_show_label_title),
                    supporting = stringResource(R.string.widget_quick_show_label_desc),
                    checked = config.quickAddShowLabel,
                    onCheckedChange = onQuickAddShowLabelChange,
                    index = 3,
                    count = 4,
                    icon = Icons.Filled.Label,
                )
            }

            WidgetCatalogType.DAILY_SUMMARY -> {
                SettingsSwitchRow(
                    title = stringResource(R.string.widget_summary_show_actions_title),
                    supporting = stringResource(R.string.widget_summary_show_actions_desc),
                    checked = config.dailySummaryShowActions,
                    onCheckedChange = onDailySummaryShowActionsChange,
                    index = 0,
                    count = 1,
                    icon = Icons.Filled.TouchApp,
                )
            }

            WidgetCatalogType.SAVINGS -> {
                SettingsSwitchRow(
                    title = stringResource(R.string.widget_savings_show_goal_title),
                    supporting = stringResource(R.string.widget_savings_show_goal_desc),
                    checked = config.savingsShowGoal,
                    onCheckedChange = onSavingsShowGoalChange,
                    index = 0,
                    count = 1,
                    icon = Icons.Filled.Savings,
                )
            }

            WidgetCatalogType.HEALTH_RECOVERY -> Unit
        }
    }
}
