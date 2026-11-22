package com.smokingtracker.ui.appearance

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.data.FontPreset
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing

@Composable
fun FontSelectionSection(
    currentPreset: FontPreset,
    onPresetChange: (FontPreset) -> Unit,
    useCustomVariableFont: Boolean,
    onUseCustomVariableFontChange: (Boolean) -> Unit,
    customFontWeight: Int,
    onCustomFontWeightChange: (Int) -> Unit,
    customFontWidth: Float,
    onCustomFontWidthChange: (Float) -> Unit,
    customFontRoundness: Float,
    onCustomFontRoundnessChange: (Float) -> Unit,
    vibrationEnabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val motion = MaterialTheme.motionScheme

    var lastGsFlexPreset by remember {
        mutableStateOf(
            if (currentPreset != FontPreset.SYSTEM && currentPreset != FontPreset.OUTFIT) {
                if (currentPreset == FontPreset.WIDE) FontPreset.ZENITH else currentPreset
            } else {
                FontPreset.ZENITH
            }
        )
    }

    LaunchedEffect(currentPreset) {
        if (currentPreset != FontPreset.SYSTEM && currentPreset != FontPreset.OUTFIT) {
            lastGsFlexPreset = if (currentPreset == FontPreset.WIDE) FontPreset.ZENITH else currentPreset
        }
    }

    val isGsFlexSelected = currentPreset != FontPreset.SYSTEM


    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        val gsFlexLabel = stringResource(R.string.font_family_gs_flex)
        val systemLabel = stringResource(R.string.font_preset_system)
        // true = GS Flex family, false = system font
        SegmentedSelector(
            options = listOf(true, false),
            selected = isGsFlexSelected,
            onSelect = { isGsFlex -> onPresetChange(if (isGsFlex) lastGsFlexPreset else FontPreset.SYSTEM) },
            label = { if (it) gsFlexLabel else systemLabel },
            icon = { if (it) Icons.Filled.TextFields else Icons.Filled.Smartphone },
            vibrationEnabled = vibrationEnabled,
        )

        AnimatedVisibility(
            visible = isGsFlexSelected,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_custom_variable_font),
                    supporting = stringResource(R.string.settings_custom_variable_font_desc),
                    checked = useCustomVariableFont,
                    onCheckedChange = {
                        HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                        onUseCustomVariableFontChange(it)
                    },
                    index = 0,
                    count = 1,
                )

                AnimatedContent(
                    targetState = useCustomVariableFont,
                    transitionSpec = { fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()) },
                    label = "customFontContent"
                ) { isCustom ->
                    if (!isCustom) {
                        val presetOptions = listOf(
                            FontPreset.ZENITH to stringResource(R.string.font_preset_zenith),
                            FontPreset.NEO to stringResource(R.string.font_preset_neo),
                            FontPreset.COMPACT to stringResource(R.string.font_preset_impact),
                            FontPreset.AIRY to stringResource(R.string.font_preset_airy)
                        )

                        // WIDE is a legacy preset shown as Zenith.
                        val selectedPreset = if (currentPreset == FontPreset.WIDE) FontPreset.ZENITH else currentPreset
                        SegmentedSelector(
                            options = presetOptions.map { it.first },
                            selected = selectedPreset,
                            onSelect = { preset ->
                                lastGsFlexPreset = preset
                                onPresetChange(preset)
                            },
                            label = { preset -> presetOptions.first { it.first == preset }.second },
                            vibrationEnabled = vibrationEnabled,
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(Spacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                                ) {
                                    Text(
                                        text = stringResource(R.string.font_preview_sample),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "12:45 • 20 pcs • \$5.50 • 98%",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.font_weight_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$customFontWeight",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = customFontWeight.toFloat().coerceIn(100f, 1000f),
                                    onValueChange = { onCustomFontWeightChange(it.toInt()) },
                                    valueRange = 100f..1000f,
                                    steps = 17
                                )
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.font_width_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${customFontWidth.toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = customFontWidth.coerceIn(25f, 150f),
                                    onValueChange = { onCustomFontWidthChange(it) },
                                    valueRange = 25f..150f,
                                    steps = 24
                                )
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.font_roundness_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${customFontRoundness.toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = customFontRoundness.coerceIn(0f, 100f),
                                    onValueChange = { onCustomFontRoundnessChange(it) },
                                    valueRange = 0f..100f,
                                    steps = 19
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
