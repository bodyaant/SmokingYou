package com.smokingtracker.ui.appearance

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.smokingtracker.R
import com.smokingtracker.data.AppIconPreset
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import kotlin.math.min

data class AppIconOption(
    val preset: AppIconPreset,
    @param:StringRes val nameRes: Int,
    @param:DrawableRes val backgroundRes: Int,
    @param:DrawableRes val foregroundRes: Int,
)

val DEFAULT_APP_ICON_OPTIONS: List<AppIconOption> = listOf(
    AppIconOption(
        preset = AppIconPreset.DEFAULT,
        nameRes = R.string.app_icon_classic,
        backgroundRes = R.drawable.ic_launcher_background,
        foregroundRes = R.drawable.fg_launcher_classic,
    ),
    AppIconOption(
        preset = AppIconPreset.DARK,
        nameRes = R.string.app_icon_dark,
        backgroundRes = R.drawable.bg_launcher_dark,
        foregroundRes = R.drawable.fg_launcher_dark,
    ),
    AppIconOption(
        preset = AppIconPreset.SUNSET,
        nameRes = R.string.app_icon_sunset,
        backgroundRes = R.drawable.bg_launcher_sunset,
        foregroundRes = R.drawable.fg_launcher_sunset,
    ),
    AppIconOption(
        preset = AppIconPreset.CREAM,
        nameRes = R.string.app_icon_cream,
        backgroundRes = R.drawable.bg_launcher_cream,
        foregroundRes = R.drawable.fg_launcher_cream,
    ),
    AppIconOption(
        preset = AppIconPreset.NEON,
        nameRes = R.string.app_icon_neon,
        backgroundRes = R.drawable.bg_launcher_neon,
        foregroundRes = R.drawable.fg_launcher_neon,
    ),
    AppIconOption(
        preset = AppIconPreset.GREEN,
        nameRes = R.string.app_icon_organic,
        backgroundRes = R.drawable.bg_launcher_green,
        foregroundRes = R.drawable.fg_launcher_green,
    ),
    AppIconOption(
        preset = AppIconPreset.NIGHT,
        nameRes = R.string.app_icon_midnight,
        backgroundRes = R.drawable.bg_launcher_night,
        foregroundRes = R.drawable.fg_launcher_night,
    ),
    AppIconOption(
        preset = AppIconPreset.MONOCHROME,
        nameRes = R.string.app_icon_monochrome,
        backgroundRes = R.drawable.bg_launcher_monochrome,
        foregroundRes = R.drawable.fg_launcher_monochrome,
    ),
)

private val HERO_ICON_SIZE = 72.dp
private val OPTION_ICON_SIZE = 56.dp
private val CHECK_BADGE_SIZE = 22.dp
private val CHECK_ICON_SIZE = 14.dp

// Android AdaptiveIconDrawable crops a 108dp layer to its central 72dp viewport (1.5x zoom).
private const val ADAPTIVE_ICON_LAYER_SCALE = 108f / 72f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppIconSelector(
    currentIcon: AppIconPreset,
    onIconChange: (AppIconPreset) -> Unit,
    modifier: Modifier = Modifier,
    vibrationEnabled: Boolean = true,
    options: List<AppIconOption> = DEFAULT_APP_ICON_OPTIONS,
) {
    val selectedOption = remember(currentIcon, options) {
        options.firstOrNull { it.preset == currentIcon } ?: options.first()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        AppIconHeroHeader(selectedOption = selectedOption)

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )

        AppIconOptionGrid(
            options = options,
            currentIcon = currentIcon,
            vibrationEnabled = vibrationEnabled,
            onIconChange = onIconChange,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppIconHeroHeader(
    selectedOption: AppIconOption,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme
    val squircleShape = MaterialShapes.Square.toShape()

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = selectedOption,
            transitionSpec = {
                (fadeIn(animationSpec = motion.defaultEffectsSpec()) +
                    scaleIn(initialScale = 0.86f, animationSpec = motion.defaultSpatialSpec()))
                    .togetherWith(
                        fadeOut(animationSpec = motion.fastEffectsSpec()) +
                            scaleOut(targetScale = 0.92f, animationSpec = motion.fastSpatialSpec())
                    )
                    .using(SizeTransform(clip = false))
            },
            label = "hero_app_icon",
        ) { option ->
            Surface(
                shape = squircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = Color.Transparent,
                modifier = Modifier.size(HERO_ICON_SIZE),
            ) {
                AdaptiveAppIconPreview(
                    option = option,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        AnimatedContent(
            targetState = selectedOption,
            transitionSpec = {
                (fadeIn(animationSpec = motion.defaultEffectsSpec()) +
                    slideInVertically(animationSpec = motion.defaultSpatialSpec()) { it / 3 })
                    .togetherWith(
                        fadeOut(animationSpec = motion.fastEffectsSpec()) +
                            slideOutVertically(animationSpec = motion.fastSpatialSpec()) { -it / 3 }
                    )
                    .using(SizeTransform(clip = false))
            },
            label = "hero_app_icon_name",
            modifier = Modifier.weight(1f),
        ) { option ->
            Text(
                text = stringResource(id = option.nameRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AppIconOptionGrid(
    options: List<AppIconOption>,
    currentIcon: AppIconPreset,
    vibrationEnabled: Boolean,
    onIconChange: (AppIconPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .semantics { selectableGroup() },
    ) {
        val columns = when {
            maxWidth >= 560.dp -> 8
            maxWidth >= 240.dp -> 4
            else -> 3
        }
        val rows = remember(options, columns) { options.chunked(columns) }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    rowItems.forEach { option ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIconOptionTile(
                                option = option,
                                isSelected = currentIcon == option.preset,
                                vibrationEnabled = vibrationEnabled,
                                onSelect = { onIconChange(option.preset) },
                            )
                        }
                    }
                    if (rowItems.size < columns) {
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppIconOptionTile(
    option: AppIconOption,
    isSelected: Boolean,
    vibrationEnabled: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val motion = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val label = stringResource(id = option.nameRes)

    val morphProgress = animateFloatAsState(
        targetValue = when {
            isSelected -> 1f
            isPressed -> 0.3f
            else -> 0f
        },
        animationSpec = motion.fastSpatialSpec(),
        label = "icon_morph_${option.preset.name}",
    )

    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.5.dp else 1.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "icon_border_width_${option.preset.name}",
    )

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "icon_border_color_${option.preset.name}",
    )

    val tileShape = rememberPolygonMorphShape(
        from = MaterialShapes.Circle,
        to = MaterialShapes.Cookie9Sided,
        progress = morphProgress,
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            selected = isSelected,
            onClick = {
                if (!isSelected) {
                    HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                    onSelect()
                }
            },
            shape = tileShape,
            color = Color.Transparent,
            border = BorderStroke(borderWidth, borderColor),
            interactionSource = interactionSource,
            modifier = Modifier
                .size(OPTION_ICON_SIZE)
                .semantics {
                    role = Role.RadioButton
                    contentDescription = label
                },
        ) {
            AdaptiveAppIconPreview(
                option = option,
                modifier = Modifier.fillMaxSize(),
            )
        }

        AnimatedVisibility(
            visible = isSelected,
            enter = scaleIn(animationSpec = motion.fastSpatialSpec()) +
                fadeIn(animationSpec = motion.defaultEffectsSpec()),
            exit = scaleOut(animationSpec = motion.fastSpatialSpec()) +
                fadeOut(animationSpec = motion.fastEffectsSpec()),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = Spacing.xxs, y = -Spacing.xxs),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                border = BorderStroke(Spacing.xxs, MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.size(CHECK_BADGE_SIZE),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(CHECK_ICON_SIZE),
                    )
                }
            }
        }
    }
}

@Composable
private fun AdaptiveAppIconPreview(
    option: AppIconOption,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier.clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        val layerWidth = maxWidth * ADAPTIVE_ICON_LAYER_SCALE
        val layerHeight = maxHeight * ADAPTIVE_ICON_LAYER_SCALE
        Image(
            painter = painterResource(id = option.backgroundRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.requiredSize(width = layerWidth, height = layerHeight),
        )
        Image(
            painter = painterResource(id = option.foregroundRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.requiredSize(width = layerWidth, height = layerHeight),
        )
    }
}

/**
 * Remembered [Shape] interpolating between two normalized [RoundedPolygon]s without per-frame
 * [Path] allocations. Reads [progress] inside [Shape.createOutline] so morph frames invalidate
 * only the draw/clip pass.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberPolygonMorphShape(
    from: RoundedPolygon,
    to: RoundedPolygon,
    progress: State<Float>,
    startAngle: Int = 0,
): Shape {
    val morph = remember(from, to) { Morph(from, to) }
    return remember(morph, progress, startAngle) {
        object : Shape {
            private val workPath = Path()
            private val scaleMatrix = Matrix()

            override fun createOutline(
                size: Size,
                layoutDirection: LayoutDirection,
                density: Density,
            ): Outline {
                if (size.width <= 0f || size.height <= 0f) {
                    return Outline.Rectangle(Rect(Offset.Zero, size))
                }
                workPath.rewind()
                morph.toPath(
                    progress = progress.value.coerceIn(0f, 1f),
                    path = workPath,
                    startAngle = startAngle,
                )
                val minDim = min(size.width, size.height)
                scaleMatrix.reset()
                scaleMatrix.scale(x = minDim, y = minDim)
                workPath.transform(scaleMatrix)
                workPath.translate(size.center - workPath.getBounds().center)
                return Outline.Generic(workPath)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppIconSelectorPreviewCard(
    currentIcon: AppIconPreset,
    modifier: Modifier = Modifier,
) {
    val darkTheme = isSystemInDarkTheme()
    AppTheme(useDarkTheme = darkTheme) {
        Surface(
            shape = ListItemDefaults.segmentedShapes(0, 1).shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
        ) {
            Box(modifier = Modifier.padding(Spacing.lg)) {
                AppIconSelector(
                    currentIcon = currentIcon,
                    onIconChange = {},
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun AppIconSelectorDefaultPreview() {
    AppIconSelectorPreviewCard(currentIcon = AppIconPreset.DEFAULT)
}

@PreviewLightDark
@Composable
private fun AppIconSelectorNightPreview() {
    AppIconSelectorPreviewCard(currentIcon = AppIconPreset.NIGHT)
}

@Preview(name = "Narrow 320dp", widthDp = 320, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun AppIconSelectorNarrowPreview() {
    AppIconSelectorPreviewCard(currentIcon = AppIconPreset.SUNSET)
}

@Preview(name = "Large Font 1.3x", fontScale = 1.3f, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun AppIconSelectorLargeFontPreview() {
    AppIconSelectorPreviewCard(currentIcon = AppIconPreset.MONOCHROME)
}

@Preview(name = "Expanded 840dp", widthDp = 840, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun AppIconSelectorWidePreview() {
    AppIconSelectorPreviewCard(currentIcon = AppIconPreset.NEON)
}
