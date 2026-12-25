package com.smokingtracker.ui.appearance

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.R
import com.smokingtracker.data.FontPreset
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.GSFlexPreset
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.time.LocalTime
import com.smokingtracker.ui.theme.VariableFontFactory
import com.smokingtracker.ui.theme.resolveAppTypography
import com.smokingtracker.ui.theme.toGSFlexPresetOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

private const val WEIGHT_MIN = 100f
private const val WEIGHT_MAX = 1000f
private const val WEIGHT_STEP = 50f
private const val WIDTH_MIN = 50f
private const val WIDTH_MAX = 150f
private const val WIDTH_STEP = 5f
private const val ROUNDNESS_MIN = 0f
private const val ROUNDNESS_MAX = 100f
private const val ROUNDNESS_STEP = 5f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FontSelectionSection(
    currentPreset: FontPreset,
    onFamilyPresetChange: (FontPreset) -> Unit,
    onBuiltInPresetSelect: (FontPreset) -> Unit,
    useCustomVariableFont: Boolean,
    onUseCustomVariableFontChange: (Boolean) -> Unit,
    customFontWeight: Int,
    onCustomFontWeightChange: (Int) -> Unit,
    customFontWidth: Float,
    onCustomFontWidthChange: (Float) -> Unit,
    customFontRoundness: Float,
    onCustomFontRoundnessChange: (Float) -> Unit,
    onResetCustomFont: (FontPreset) -> Unit,
    modifier: Modifier = Modifier,
    vibrationEnabled: Boolean = true,
) {
    val motion = MaterialTheme.motionScheme

    var lastGsFlexPreset by remember {
        mutableStateOf(canonicalBuiltInGsFlexOrDefault(currentPreset))
    }

    LaunchedEffect(currentPreset) {
        if (currentPreset != FontPreset.SYSTEM && currentPreset != FontPreset.OUTFIT) {
            lastGsFlexPreset = canonicalBuiltInGsFlexOrDefault(currentPreset)
        }
    }

    val isGsFlexSelected = currentPreset != FontPreset.SYSTEM
    val isCustomActive = isGsFlexSelected && useCustomVariableFont
    val segmentCount = when {
        !isGsFlexSelected -> 2
        !useCustomVariableFont -> 3
        else -> 4
    }

    val gsFlexLabel = stringResource(R.string.font_family_gs_flex)
    val systemLabel = stringResource(R.string.font_preset_system)
    val presetLabels = mapOf(
        FontPreset.ZENITH to stringResource(R.string.font_preset_zenith),
        FontPreset.NEO to stringResource(R.string.font_preset_neo),
        FontPreset.COMPACT to stringResource(R.string.font_preset_impact),
        FontPreset.AIRY to stringResource(R.string.font_preset_airy),
    )
    val gsFlexButtonFont = remember { VariableFontFactory.getPresetPreviewFontFamily(GSFlexPreset.ZENITH) }
    val presetButtonFonts = remember {
        BUILT_IN_GS_FLEX_PRESETS.associateWith { preset ->
            VariableFontFactory.getPresetPreviewFontFamily(
                preset.toGSFlexPresetOrNull() ?: GSFlexPreset.ZENITH
            )
        }
    }

    val seedAxes = remember(lastGsFlexPreset) {
        VariableFontFactory.defaultCustomAxesFor(lastGsFlexPreset)
    }
    val isModifiedFromSeed =
        customFontWeight != seedAxes.weight ||
            abs(customFontWidth - seedAxes.width) > 0.1f ||
            abs(customFontRoundness - seedAxes.roundness) > 0.1f

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = ListItemDefaults.segmentedShapes(index = 0, count = segmentCount).shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
            ) {
                FontPreviewShowcase(
                    currentPreset = currentPreset,
                    useCustomVariableFont = isCustomActive,
                    customFontWeight = customFontWeight,
                    customFontWidth = customFontWidth,
                    customFontRoundness = customFontRoundness,
                    activeProfileLabel = when {
                        !isGsFlexSelected -> systemLabel
                        isCustomActive -> "$customFontWeight · ${customFontWidth.roundToInt()}% · ${customFontRoundness.roundToInt()}%"
                        currentPreset == FontPreset.OUTFIT -> gsFlexLabel
                        else -> presetLabels[canonicalBuiltInGsFlexOrDefault(currentPreset)] ?: gsFlexLabel
                    },
                )
            }
        }

        Spacer(modifier = Modifier.height(ListItemDefaults.SegmentedGap))

        Surface(
            shape = ListItemDefaults.segmentedShapes(index = 1, count = segmentCount).shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
            ) {
                SegmentedSelector(
                    options = listOf(true, false),
                    selected = isGsFlexSelected,
                    onSelect = { isGsFlex ->
                        onFamilyPresetChange(if (isGsFlex) lastGsFlexPreset else FontPreset.SYSTEM)
                    },
                    label = { if (it) gsFlexLabel else systemLabel },
                    icon = { if (it) Icons.Filled.TextFields else Icons.Filled.Smartphone },
                    labelFontFamily = { if (it) gsFlexButtonFont else FontFamily.Default },
                    vibrationEnabled = vibrationEnabled,
                )

                AnimatedVisibility(
                    visible = isGsFlexSelected,
                    enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) +
                        fadeIn(animationSpec = motion.defaultEffectsSpec()),
                    exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) +
                        fadeOut(animationSpec = motion.fastEffectsSpec()),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(Spacing.md))
                        val selectedBuiltInPreset = when {
                            useCustomVariableFont -> null
                            currentPreset == FontPreset.OUTFIT -> null
                            else -> canonicalBuiltInGsFlexOrDefault(currentPreset)
                        }
                        SegmentedSelector(
                            options = BUILT_IN_GS_FLEX_PRESETS,
                            selected = selectedBuiltInPreset,
                            onSelect = { preset ->
                                lastGsFlexPreset = preset
                                onBuiltInPresetSelect(preset)
                            },
                            label = { preset -> presetLabels.getValue(preset) },
                            labelFontFamily = { preset -> presetButtonFonts[preset] },
                            vibrationEnabled = vibrationEnabled,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isGsFlexSelected,
            enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) +
                fadeIn(animationSpec = motion.defaultEffectsSpec()),
            exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) +
                fadeOut(animationSpec = motion.fastEffectsSpec()),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(ListItemDefaults.SegmentedGap))
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_custom_variable_font),
                    supporting = stringResource(R.string.settings_custom_variable_font_desc),
                    checked = useCustomVariableFont,
                    onCheckedChange = onUseCustomVariableFontChange,
                    // Keep count >= 3 so index = 2 stays in bounds while collapsing to System.
                    index = 2,
                    count = if (useCustomVariableFont) 4 else 3,
                    icon = Icons.Filled.Tune,
                )
            }
        }

        AnimatedVisibility(
            visible = isCustomActive,
            enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) +
                fadeIn(animationSpec = motion.defaultEffectsSpec()),
            exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) +
                fadeOut(animationSpec = motion.fastEffectsSpec()),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(ListItemDefaults.SegmentedGap))
                Surface(
                    shape = ListItemDefaults.segmentedShapes(index = 3, count = 4).shape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CustomFontAxesControls(
                        weight = customFontWeight,
                        onWeightChange = onCustomFontWeightChange,
                        width = customFontWidth,
                        onWidthChange = onCustomFontWidthChange,
                        roundness = customFontRoundness,
                        onRoundnessChange = onCustomFontRoundnessChange,
                        isModifiedFromPreset = isModifiedFromSeed,
                        onResetClick = { onResetCustomFont(lastGsFlexPreset) },
                        vibrationEnabled = vibrationEnabled,
                    )
                }
            }
        }
    }
}

@Composable
private fun FontPreviewShowcase(
    currentPreset: FontPreset,
    useCustomVariableFont: Boolean,
    customFontWeight: Int,
    customFontWidth: Float,
    customFontRoundness: Float,
    activeProfileLabel: String,
    modifier: Modifier = Modifier,
) {
    val previewTypography = remember(
        currentPreset,
        useCustomVariableFont,
        customFontWeight,
        customFontWidth,
        customFontRoundness,
    ) {
        resolveAppTypography(
            fontPreset = currentPreset,
            useCustomVariableFont = useCustomVariableFont,
            customFontWeight = customFontWeight,
            customFontWidth = customFontWidth,
            customFontRoundness = customFontRoundness,
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.font_preview_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = activeProfileLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(Spacing.sm))

        val context = LocalContext.current
        val locale = LocalLocale.current.platformLocale
        val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
        val sampleTime = remember(locale, is24Hour) {
            LocalizedDateTimeFormatter.formatLocalTime(LocalTime.of(12, 45), locale, is24Hour)
        }
        Text(
            text = "${stringResource(R.string.font_preview_glyph)} • $sampleTime",
            style = previewTypography.displaySmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(Spacing.xs))

        Text(
            text = stringResource(R.string.font_preview_sample),
            style = previewTypography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            minLines = 2,
        )

        Spacer(modifier = Modifier.height(Spacing.xs))

        Text(
            text = stringResource(R.string.font_preview_metrics_sample),
            style = previewTypography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CustomFontAxesControls(
    weight: Int,
    onWeightChange: (Int) -> Unit,
    width: Float,
    onWidthChange: (Float) -> Unit,
    roundness: Float,
    onRoundnessChange: (Float) -> Unit,
    isModifiedFromPreset: Boolean,
    onResetClick: () -> Unit,
    vibrationEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.font_custom_axes_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onResetClick,
                enabled = isModifiedFromPreset,
            ) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
                Text(text = stringResource(R.string.font_reset_button))
            }
        }

        FontAxisSlider(
            label = stringResource(R.string.font_weight_label),
            valueText = "$weight",
            value = weight.toFloat(),
            valueRange = WEIGHT_MIN..WEIGHT_MAX,
            stepSize = WEIGHT_STEP,
            onSteppedValueChange = { onWeightChange(it.roundToInt()) },
            vibrationEnabled = vibrationEnabled,
        )

        FontAxisSlider(
            label = stringResource(R.string.font_width_label),
            valueText = "${width.roundToInt()}%",
            value = width,
            valueRange = WIDTH_MIN..WIDTH_MAX,
            stepSize = WIDTH_STEP,
            onSteppedValueChange = onWidthChange,
            vibrationEnabled = vibrationEnabled,
        )

        FontAxisSlider(
            label = stringResource(R.string.font_roundness_label),
            valueText = "${roundness.roundToInt()}%",
            value = roundness,
            valueRange = ROUNDNESS_MIN..ROUNDNESS_MAX,
            stepSize = ROUNDNESS_STEP,
            onSteppedValueChange = onRoundnessChange,
            vibrationEnabled = vibrationEnabled,
        )
    }
}

@Composable
private fun FontAxisSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    stepSize: Float,
    onSteppedValueChange: (Float) -> Unit,
    vibrationEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val coercedValue = value.coerceIn(valueRange.start, valueRange.endInclusive)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = coercedValue,
            onValueChange = { raw ->
                val stepped = snapFontAxisValue(raw, valueRange, stepSize)
                if (abs(stepped - coercedValue) >= 0.5f) {
                    HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                    onSteppedValueChange(stepped)
                }
            },
            valueRange = valueRange,
        )
    }
}

internal fun snapFontAxisValue(
    raw: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    stepSize: Float,
): Float {
    if (!raw.isFinite() || stepSize <= 0f) return valueRange.start
    return ((raw / stepSize).roundToInt() * stepSize)
        .coerceIn(valueRange.start, valueRange.endInclusive)
}

private val BUILT_IN_GS_FLEX_PRESETS = listOf(
    FontPreset.ZENITH,
    FontPreset.NEO,
    FontPreset.COMPACT,
    FontPreset.AIRY,
)

private fun canonicalBuiltInGsFlexOrDefault(preset: FontPreset): FontPreset = when (preset) {
    FontPreset.ZENITH, FontPreset.NEO, FontPreset.COMPACT, FontPreset.AIRY -> preset
    FontPreset.WIDE, FontPreset.SYSTEM, FontPreset.OUTFIT -> FontPreset.ZENITH
}

@Composable
private fun FontSelectionSectionPreviewContainer(
    currentPreset: FontPreset,
    useCustomVariableFont: Boolean = false,
    customFontWeight: Int = 550,
    customFontWidth: Float = 105f,
    customFontRoundness: Float = 20f,
) {
    val darkTheme = isSystemInDarkTheme()
    AppTheme(
        useDarkTheme = darkTheme,
        fontPreset = currentPreset,
        useCustomVariableFont = useCustomVariableFont,
        customFontWeight = customFontWeight,
        customFontWidth = customFontWidth,
        customFontRoundness = customFontRoundness,
    ) {
        Surface(color = MaterialTheme.colorScheme.background) {
            FontSelectionSection(
                currentPreset = currentPreset,
                onFamilyPresetChange = {},
                onBuiltInPresetSelect = {},
                useCustomVariableFont = useCustomVariableFont,
                onUseCustomVariableFontChange = {},
                customFontWeight = customFontWeight,
                onCustomFontWeightChange = {},
                customFontWidth = customFontWidth,
                onCustomFontWidthChange = {},
                customFontRoundness = customFontRoundness,
                onCustomFontRoundnessChange = {},
                onResetCustomFont = {},
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun FontSelectionSystemPreview() {
    FontSelectionSectionPreviewContainer(currentPreset = FontPreset.SYSTEM)
}

@PreviewLightDark
@Composable
private fun FontSelectionPresetPreview() {
    FontSelectionSectionPreviewContainer(currentPreset = FontPreset.ZENITH)
}

@PreviewLightDark
@Composable
private fun FontSelectionCustomPreview() {
    FontSelectionSectionPreviewContainer(
        currentPreset = FontPreset.ZENITH,
        useCustomVariableFont = true,
        customFontWeight = 550,
        customFontWidth = 105f,
        customFontRoundness = 20f,
    )
}

@Preview(name = "Narrow 320dp Custom", widthDp = 320, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FontSelectionNarrowPreview() {
    FontSelectionSectionPreviewContainer(
        currentPreset = FontPreset.AIRY,
        useCustomVariableFont = true,
        customFontWeight = 400,
        customFontWidth = 110f,
        customFontRoundness = 50f,
    )
}

@Preview(name = "Large Font 1.3x", fontScale = 1.3f, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun FontSelectionLargeFontPreview() {
    FontSelectionSectionPreviewContainer(
        currentPreset = FontPreset.COMPACT,
        useCustomVariableFont = true,
        customFontWeight = 650,
        customFontWidth = 90f,
        customFontRoundness = 35f,
    )
}
