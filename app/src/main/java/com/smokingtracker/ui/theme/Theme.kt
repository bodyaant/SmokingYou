package com.smokingtracker.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.toShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.tooling.preview.Preview
import com.smokingtracker.data.ColorPreset
import com.smokingtracker.data.FontPreset

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

enum class ContainerGroupPosition { SINGLE, FIRST, MIDDLE, LAST }

@Composable
fun containerShape(expressive: Shape): Shape = expressive

@Composable
fun containerShape(expressive: Shape, groupPosition: ContainerGroupPosition): Shape = expressive

@Composable
fun containerGroupGap(): Dp = 4.dp

@Composable
fun containerPadding(
    expressiveHorizontal: Dp,
    expressiveVertical: Dp,
    standardHorizontal: Dp = 16.dp,
    standardVertical: Dp = 12.dp
): PaddingValues {
    return PaddingValues(horizontal = expressiveHorizontal, vertical = expressiveVertical)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ContainerIcon(
    icon: ImageVector,
    tint: Color,
    backdropColor: Color,
    size: Dp = 40.dp
) {
    Surface(
        shape = MaterialShapes.Cookie9Sided.toShape(),
        color = backdropColor,
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size * 0.5f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Preview
@Composable
fun AppTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    fontPreset: FontPreset = FontPreset.SYSTEM,
    amoledThemeEnabled: Boolean = false,
    colorPreset: ColorPreset = ColorPreset.SYSTEM,
    useCustomVariableFont: Boolean = false,
    customFontWeight: Int = 500,
    customFontWidth: Float = 100f,
    customFontRoundness: Float = 0f,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val finalColors = remember(colorPreset, useDarkTheme, amoledThemeEnabled, context) {
        val baseColors = when (colorPreset) {
            ColorPreset.FOREST_SAGE -> if (useDarkTheme) SageDarkColors else SageLightColors
            ColorPreset.SUNSET_ROSE -> if (useDarkTheme) RoseDarkColors else RoseLightColors
            ColorPreset.OCEAN_DEEP -> if (useDarkTheme) OceanDarkColors else OceanLightColors
            ColorPreset.PURPLE_NEBULA -> if (useDarkTheme) PurpleDarkColors else PurpleLightColors
            ColorPreset.AMBER_GOLD -> if (useDarkTheme) AmberDarkColors else AmberLightColors
            ColorPreset.CRIMSON_BERRY -> if (useDarkTheme) CrimsonDarkColors else CrimsonLightColors
            ColorPreset.SLATE_MONO -> if (useDarkTheme) SlateDarkColors else SlateLightColors
            ColorPreset.SYSTEM -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val dynamic = if (useDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                    dynamic.ensureDynamicContrast()
                } else {
                    if (useDarkTheme) DarkColors else LightColors
                }
            }
        }

        if (useDarkTheme) {
            if (amoledThemeEnabled) {
                baseColors.copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceDim = Color.Black,
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = lerp(Color(0xFF0E0E0E), baseColors.surfaceContainerLow, 0.35f),
                    surfaceContainer = lerp(Color(0xFF141414), baseColors.surfaceContainer, 0.38f),
                    surfaceContainerHigh = lerp(Color(0xFF1E1E1E), baseColors.surfaceContainerHigh, 0.40f),
                    surfaceContainerHighest = lerp(Color(0xFF282828), baseColors.surfaceContainerHighest, 0.42f),
                    surfaceVariant = lerp(Color(0xFF242424), baseColors.surfaceVariant, 0.40f),
                    outlineVariant = lerp(Color(0xFF343434), baseColors.outlineVariant, 0.40f)
                )
            } else {
                baseColors
            }
        } else {
            val lowContainer = lerp(baseColors.surface, Color.White, 0.45f)
            val midContainer = Color.White
            val highContainer = lerp(Color.White, baseColors.surfaceContainerHighest, 0.35f)
            baseColors.copy(
                background = baseColors.surfaceContainerLow,
                surface = baseColors.surfaceContainerLow,
                surfaceContainerLowest = baseColors.surfaceContainerLow,
                surfaceContainerLow = lowContainer,
                surfaceContainer = midContainer,
                surfaceContainerHigh = highContainer
            )
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDarkTheme
            insetsController.isAppearanceLightNavigationBars = !useDarkTheme
        }
    }

    val typography = remember(
        useCustomVariableFont,
        fontPreset,
        customFontWeight,
        customFontWidth,
        customFontRoundness
    ) {
        if (useCustomVariableFont && fontPreset != FontPreset.SYSTEM) {
            VariableFontFactory.createCustomTypography(customFontWeight, customFontWidth, customFontRoundness)
        } else {
            when (fontPreset) {
                FontPreset.SYSTEM -> DefaultMaterialTypography
                FontPreset.ZENITH, FontPreset.WIDE -> VariableFontFactory.createTypography(GSFlexPreset.ZENITH)
                FontPreset.NEO -> VariableFontFactory.createTypography(GSFlexPreset.NEO)
                FontPreset.COMPACT -> VariableFontFactory.createTypography(GSFlexPreset.COMPACT)
                FontPreset.AIRY -> VariableFontFactory.createTypography(GSFlexPreset.AIRY)
                FontPreset.OUTFIT -> AppTypography
            }
        }
    }

    // Default Shapes() already carries the Expressive scale (20/28/32/48dp), so no custom shapes here.
    MaterialExpressiveTheme(
        colorScheme = finalColors,
        motionScheme = MotionScheme.expressive(),
        typography = typography,
        content = content
    )
}

private val DefaultMaterialTypography = androidx.compose.material3.Typography()

val ColorScheme.subContainer: Color
    get() = if (surface.luminance() < 0.5f) {
        surfaceContainerHighest
    } else {
        surfaceVariant.copy(alpha = 0.45f)
    }

private fun Color.contrastRatio(other: Color): Float {
    val l1 = this.luminance()
    val l2 = other.luminance()
    val maxL = maxOf(l1, l2)
    val minL = minOf(l1, l2)
    return (maxL + 0.05f) / (minL + 0.05f)
}

private fun ensureRoleContrast(
    container: Color,
    content: Color,
    preferredDark: Color = Color(0xFF1D1B20),
    preferredLight: Color = Color(0xFFF4EFF4),
    minRatio: Float = 3.5f
): Color {
    if (container.contrastRatio(content) >= minRatio) return content
    return if (container.luminance() > 0.4f) preferredDark else preferredLight
}

fun ColorScheme.ensureDynamicContrast(): ColorScheme {
    val fixedOnPrimary = ensureRoleContrast(primary, onPrimary)
    val fixedOnPrimaryContainer = ensureRoleContrast(primaryContainer, onPrimaryContainer)
    val fixedOnSecondary = ensureRoleContrast(secondary, onSecondary)
    val fixedOnSecondaryContainer = ensureRoleContrast(secondaryContainer, onSecondaryContainer)
    val fixedOnTertiary = ensureRoleContrast(tertiary, onTertiary)
    val fixedOnTertiaryContainer = ensureRoleContrast(tertiaryContainer, onTertiaryContainer)
    val fixedOnSurface = ensureRoleContrast(surface, onSurface)
    val fixedOnSurfaceVariant = ensureRoleContrast(surface, onSurfaceVariant, minRatio = 3.0f)

    return copy(
        onPrimary = fixedOnPrimary,
        onPrimaryContainer = fixedOnPrimaryContainer,
        onSecondary = fixedOnSecondary,
        onSecondaryContainer = fixedOnSecondaryContainer,
        onTertiary = fixedOnTertiary,
        onTertiaryContainer = fixedOnTertiaryContainer,
        onSurface = fixedOnSurface,
        onSurfaceVariant = fixedOnSurfaceVariant
    )
}
