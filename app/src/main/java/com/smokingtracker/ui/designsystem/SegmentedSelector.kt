package com.smokingtracker.ui.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing

/**
 * Single-choice connected button group, as in the official 1.5 sample
 * (Row + ToggleButton + connected shapes). The ButtonGroup composable is for action groups with overflow.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> SegmentedSelector(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    icon: ((T) -> ImageVector)? = null,
    // Icon only; label becomes the content description.
    iconOnly: Boolean = false,
    vibrationEnabled: Boolean = true,
    itemWeight: (T) -> Float = { 1f },
    labelFontFamily: ((T) -> FontFamily?)? = null,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, option ->
            val checked = option == selected
            ToggleButton(
                checked = checked,
                onCheckedChange = {
                    if (!checked) {
                        HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                        onSelect(option)
                    }
                },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                // Default unselected = surfaceContainer, same as our cards; one step up so it stays visible inside them.
                colors = ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                modifier = Modifier.weight(itemWeight(option)).semantics { role = Role.RadioButton },
            ) {
                if (iconOnly && icon != null) {
                    Icon(icon(option), contentDescription = label(option), modifier = Modifier.size(ToggleButtonDefaults.IconSize))
                } else {
                    icon?.let {
                        Icon(it(option), contentDescription = null, modifier = Modifier.size(ToggleButtonDefaults.IconSize))
                        Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
                    }
                    Text(
                        text = label(option),
                        fontFamily = labelFontFamily?.invoke(option),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SegmentedSelectorPreview() {
    AppTheme {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
            SegmentedSelector(
                options = listOf("Day", "Week", "Month", "Year"),
                selected = "Week",
                onSelect = {},
                label = { it },
            )
            SegmentedSelector(
                options = listOf("Line", "Bars"),
                selected = "Line",
                onSelect = {},
                label = { it },
                icon = { if (it == "Line") Icons.AutoMirrored.Filled.ShowChart else Icons.Filled.BarChart },
            )
        }
    }
}
