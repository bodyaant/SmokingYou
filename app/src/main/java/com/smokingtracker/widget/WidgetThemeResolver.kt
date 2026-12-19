package com.smokingtracker.widget

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.annotation.ColorInt
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.smokingtracker.R
import com.smokingtracker.data.preferences.ColorPreset
import com.smokingtracker.data.preferences.ThemePreference
import com.smokingtracker.data.preferences.WidgetColorSource
import com.smokingtracker.data.preferences.WidgetThemeMode
import com.smokingtracker.ui.theme.DarkColors
import com.smokingtracker.ui.theme.LightColors
import com.smokingtracker.ui.theme.ResistedDark
import com.smokingtracker.ui.theme.ResistedLight
import com.smokingtracker.ui.theme.ensureDynamicContrast
import com.smokingtracker.ui.theme.staticColorSchemeOrNull

data class WidgetResolvedPalette(
    @ColorInt val containerBg: Int,
    @ColorInt val subContainerBg: Int,
    @ColorInt val primaryText: Int,
    @ColorInt val secondaryText: Int,
    @ColorInt val accentBg: Int,
    @ColorInt val accentContent: Int,
    @ColorInt val resistBg: Int,
    @ColorInt val resistContent: Int,
    @ColorInt val secondaryActionBg: Int,
    @ColorInt val secondaryActionContent: Int,
    @ColorInt val limitExceededText: Int,
    @ColorInt val progressTrack: Int,
    @ColorInt val progressFill: Int,
    @ColorInt val chartBar: Int,
    @ColorInt val chartBarToday: Int,
    @ColorInt val chartLimitLine: Int,
    val opacityPercent: Int,
    val backgroundAlpha: Int,
    val isTransparent: Boolean,
    val isDark: Boolean,
)

object WidgetThemeResolver {

    fun isDarkForMode(
        themeMode: WidgetThemeMode,
        appThemePreference: ThemePreference,
        isSystemDark: Boolean,
    ): Boolean = when (themeMode) {
        WidgetThemeMode.FOLLOW_SYSTEM -> isSystemDark
        WidgetThemeMode.FOLLOW_APP -> when (appThemePreference) {
            ThemePreference.LIGHT -> false
            ThemePreference.DARK -> true
            ThemePreference.SYSTEM -> isSystemDark
        }
        WidgetThemeMode.LIGHT -> false
        WidgetThemeMode.DARK -> true
    }

    fun isSystemDark(context: Context): Boolean {
        val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return uiMode == Configuration.UI_MODE_NIGHT_YES
    }

    fun resolve(
        context: Context,
        colorSource: WidgetColorSource,
        themeMode: WidgetThemeMode,
        backgroundOpacityPercent: Int,
        appThemePreference: ThemePreference = ThemePreference.SYSTEM,
        appColorPreset: ColorPreset = ColorPreset.SYSTEM,
        appAmoledTheme: Boolean = false,
    ): WidgetResolvedPalette {
        val systemDark = isSystemDark(context)
        val useDark = isDarkForMode(themeMode, appThemePreference, systemDark)
        val themedContext = if (useDark == systemDark) {
            context
        } else {
            val overrideConfig = Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    if (useDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            }
            context.createConfigurationContext(overrideConfig)
        }

        val dynamicScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                if (useDark) dynamicDarkColorScheme(themedContext) else dynamicLightColorScheme(themedContext)
            }.getOrNull()?.ensureDynamicContrast()
        } else {
            null
        }

        return resolveFromSchemes(
            useDark = useDark,
            colorSource = colorSource,
            backgroundOpacityPercent = backgroundOpacityPercent,
            appColorPreset = appColorPreset,
            appAmoledTheme = appAmoledTheme,
            dynamicScheme = dynamicScheme,
            systemFallbackBg = ContextCompat.getColor(themedContext, R.color.widget_bg_color),
            systemFallbackPill = ContextCompat.getColor(themedContext, R.color.widget_pill_bg_color),
            systemFallbackPrimaryText = ContextCompat.getColor(themedContext, R.color.widget_primary_text_color),
            systemFallbackSecondaryText = ContextCompat.getColor(themedContext, R.color.widget_secondary_text_color),
            systemFallbackAccent = ContextCompat.getColor(themedContext, R.color.widget_accent_color),
            systemFallbackShield = ContextCompat.getColor(themedContext, R.color.widget_shield_accent_color),
            systemFallbackError = ContextCompat.getColor(themedContext, R.color.widget_limit_exceeded_color),
        )
    }

    internal fun resolveFromSchemes(
        useDark: Boolean,
        colorSource: WidgetColorSource,
        backgroundOpacityPercent: Int,
        appColorPreset: ColorPreset,
        appAmoledTheme: Boolean,
        dynamicScheme: ColorScheme?,
        @ColorInt systemFallbackBg: Int = if (useDark) 0xFF191A23.toInt() else 0xFFF2F3F8.toInt(),
        @ColorInt systemFallbackPill: Int = if (useDark) 0xFF2A2B38.toInt() else 0xFFE1E3EC.toInt(),
        @ColorInt systemFallbackPrimaryText: Int = if (useDark) 0xFFFFFFFF.toInt() else 0xFF191A23.toInt(),
        @ColorInt systemFallbackSecondaryText: Int = if (useDark) 0xFFB0B4C3.toInt() else 0xFF616474.toInt(),
        @ColorInt systemFallbackAccent: Int = if (useDark) 0xFFFF9800.toInt() else 0xFFE65100.toInt(),
        @ColorInt systemFallbackShield: Int = if (useDark) 0xFF81C784.toInt() else 0xFF2E7D32.toInt(),
        @ColorInt systemFallbackError: Int = if (useDark) 0xFFFF5252.toInt() else 0xFFD32F2F.toInt(),
    ): WidgetResolvedPalette {
        val clampedOpacity = backgroundOpacityPercent.coerceIn(0, 100)
        val isTransparent = clampedOpacity <= 0
        val alpha = ((clampedOpacity / 100f) * 255f).toInt().coerceIn(0, 255)
        val resisted = if (useDark) ResistedDark else ResistedLight

        val appBaseScheme = (appColorPreset.staticColorSchemeOrNull(useDark)
            ?: dynamicScheme
            ?: if (useDark) DarkColors else LightColors)
            .let { scheme ->
                if (useDark && appAmoledTheme) {
                    scheme.copy(
                        background = Color.Black,
                        surface = Color.Black,
                        surfaceContainerLowest = Color.Black,
                        surfaceContainer = lerp(Color(0xFF141414), scheme.surfaceContainer, 0.38f),
                        surfaceContainerHigh = lerp(Color(0xFF1E1E1E), scheme.surfaceContainerHigh, 0.40f),
                        surfaceContainerHighest = lerp(Color(0xFF282828), scheme.surfaceContainerHighest, 0.42f),
                    )
                } else {
                    scheme
                }
            }

        val palette = when (colorSource) {
            WidgetColorSource.SYSTEM_DYNAMIC -> {
                if (dynamicScheme != null) {
                    WidgetResolvedPalette(
                        containerBg = dynamicScheme.surfaceContainerHigh.toArgb(),
                        subContainerBg = dynamicScheme.surfaceContainerHighest.toArgb(),
                        primaryText = dynamicScheme.onSurface.toArgb(),
                        secondaryText = dynamicScheme.onSurfaceVariant.toArgb(),
                        accentBg = dynamicScheme.primaryContainer.toArgb(),
                        accentContent = dynamicScheme.onPrimaryContainer.toArgb(),
                        resistBg = resisted.container.toArgb(),
                        resistContent = resisted.onContainer.toArgb(),
                        secondaryActionBg = dynamicScheme.secondaryContainer.toArgb(),
                        secondaryActionContent = dynamicScheme.onSecondaryContainer.toArgb(),
                        limitExceededText = dynamicScheme.error.toArgb(),
                        progressTrack = dynamicScheme.surfaceContainerHighest.toArgb(),
                        progressFill = dynamicScheme.primary.toArgb(),
                        chartBar = ColorUtils.setAlphaComponent(dynamicScheme.primary.toArgb(), 145),
                        chartBarToday = dynamicScheme.primary.toArgb(),
                        chartLimitLine = ColorUtils.setAlphaComponent(dynamicScheme.onSurfaceVariant.toArgb(), 150),
                        opacityPercent = clampedOpacity,
                        backgroundAlpha = alpha,
                        isTransparent = isTransparent,
                        isDark = useDark,
                    )
                } else {
                    WidgetResolvedPalette(
                        containerBg = systemFallbackBg,
                        subContainerBg = systemFallbackPill,
                        primaryText = systemFallbackPrimaryText,
                        secondaryText = systemFallbackSecondaryText,
                        accentBg = systemFallbackPill,
                        accentContent = systemFallbackAccent,
                        resistBg = resisted.container.toArgb(),
                        resistContent = if (useDark) resisted.onContainer.toArgb() else systemFallbackShield,
                        secondaryActionBg = systemFallbackPill,
                        secondaryActionContent = systemFallbackPrimaryText,
                        limitExceededText = systemFallbackError,
                        progressTrack = systemFallbackPill,
                        progressFill = systemFallbackAccent,
                        chartBar = ColorUtils.setAlphaComponent(systemFallbackAccent, 145),
                        chartBarToday = systemFallbackAccent,
                        chartLimitLine = ColorUtils.setAlphaComponent(systemFallbackSecondaryText, 150),
                        opacityPercent = clampedOpacity,
                        backgroundAlpha = alpha,
                        isTransparent = isTransparent,
                        isDark = useDark,
                    )
                }
            }

            WidgetColorSource.APP_THEME -> {
                val bg = if (useDark) appBaseScheme.surfaceContainer.toArgb() else appBaseScheme.surfaceContainer.toArgb()
                val sub = if (useDark) appBaseScheme.surfaceContainerHighest.toArgb() else appBaseScheme.surfaceContainerHighest.toArgb()
                WidgetResolvedPalette(
                    containerBg = bg,
                    subContainerBg = sub,
                    primaryText = appBaseScheme.onSurface.toArgb(),
                    secondaryText = appBaseScheme.onSurfaceVariant.toArgb(),
                    accentBg = appBaseScheme.primaryContainer.toArgb(),
                    accentContent = appBaseScheme.onPrimaryContainer.toArgb(),
                    resistBg = resisted.container.toArgb(),
                    resistContent = resisted.onContainer.toArgb(),
                    secondaryActionBg = appBaseScheme.secondaryContainer.toArgb(),
                    secondaryActionContent = appBaseScheme.onSecondaryContainer.toArgb(),
                    limitExceededText = appBaseScheme.error.toArgb(),
                    progressTrack = appBaseScheme.surfaceContainerHighest.toArgb(),
                    progressFill = appBaseScheme.primary.toArgb(),
                    chartBar = ColorUtils.setAlphaComponent(appBaseScheme.primary.toArgb(), 145),
                    chartBarToday = appBaseScheme.primary.toArgb(),
                    chartLimitLine = ColorUtils.setAlphaComponent(appBaseScheme.onSurfaceVariant.toArgb(), 150),
                    opacityPercent = clampedOpacity,
                    backgroundAlpha = alpha,
                    isTransparent = isTransparent,
                    isDark = useDark,
                )
            }

            WidgetColorSource.EXPRESSIVE_ACCENT -> {
                val bg = appBaseScheme.primaryContainer.toArgb()
                val content = appBaseScheme.onPrimaryContainer.toArgb()
                val secondary = ColorUtils.setAlphaComponent(content, 200)
                val track = ColorUtils.setAlphaComponent(content, 52)
                WidgetResolvedPalette(
                    containerBg = bg,
                    subContainerBg = ColorUtils.setAlphaComponent(content, 30),
                    primaryText = content,
                    secondaryText = secondary,
                    accentBg = appBaseScheme.primary.toArgb(),
                    accentContent = appBaseScheme.onPrimary.toArgb(),
                    resistBg = resisted.container.toArgb(),
                    resistContent = resisted.onContainer.toArgb(),
                    secondaryActionBg = appBaseScheme.surface.toArgb(),
                    secondaryActionContent = appBaseScheme.onSurface.toArgb(),
                    limitExceededText = appBaseScheme.error.toArgb(),
                    progressTrack = track,
                    progressFill = appBaseScheme.primary.toArgb(),
                    chartBar = ColorUtils.setAlphaComponent(appBaseScheme.primary.toArgb(), 140),
                    chartBarToday = appBaseScheme.primary.toArgb(),
                    chartLimitLine = ColorUtils.setAlphaComponent(content, 145),
                    opacityPercent = clampedOpacity,
                    backgroundAlpha = alpha,
                    isTransparent = isTransparent,
                    isDark = useDark,
                )
            }
        }

        return if (isTransparent) {
            val highContrastPrimary = if (useDark) 0xFFFFFFFF.toInt() else 0xFF191A23.toInt()
            val highContrastSecondary = if (useDark) 0xFFE6E8F0.toInt() else 0xFF2D3142.toInt()
            palette.copy(
                primaryText = highContrastPrimary,
                secondaryText = highContrastSecondary,
                progressTrack = if (useDark) 0x66FFFFFF else 0x44191A23,
                chartLimitLine = if (useDark) 0xAAFFFFFF.toInt() else 0xAA191A23.toInt(),
            )
        } else {
            palette
        }
    }

    fun toComposeColor(@ColorInt argb: Int): Color = Color(argb)
}
