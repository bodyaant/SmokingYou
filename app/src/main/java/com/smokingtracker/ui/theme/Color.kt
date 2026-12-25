package com.smokingtracker.ui.theme

import androidx.compose.ui.graphics.Color

val md_theme_light_primary = Color(0xFF6750A4)
val md_theme_light_onPrimary = Color(0xFFFFFFFF)
val md_theme_light_primaryContainer = Color(0xFFEADDFF)
val md_theme_light_onPrimaryContainer = Color(0xFF21005D)
val md_theme_light_secondary = Color(0xFF625B71)
val md_theme_light_onSecondary = Color(0xFFFFFFFF)
val md_theme_light_secondaryContainer = Color(0xFFE8DEF8)
val md_theme_light_onSecondaryContainer = Color(0xFF1D192B)
val md_theme_light_tertiary = Color(0xFF7D5260)
val md_theme_light_onTertiary = Color(0xFFFFFFFF)
val md_theme_light_tertiaryContainer = Color(0xFFFFD8E4)
val md_theme_light_onTertiaryContainer = Color(0xFF31111D)
val md_theme_light_error = Color(0xFFB3261E)
val md_theme_light_errorContainer = Color(0xFFF9DEDC)
val md_theme_light_onError = Color(0xFFFFFFFF)
val md_theme_light_onErrorContainer = Color(0xFF410E0B)
val md_theme_light_background = Color(0xFFF3F4F9)
val md_theme_light_onBackground = Color(0xFF1D1B20)
val md_theme_light_surface = Color(0xFFF3F4F9)
val md_theme_light_onSurface = Color(0xFF1D1B20)
val md_theme_light_surfaceDim = Color(0xFFDED8E1)
val md_theme_light_surfaceBright = Color(0xFFFEF7FF)
val md_theme_light_surfaceContainerLowest = Color(0xFFF3F4F9)
val md_theme_light_surfaceContainerLow = Color(0xFFF3F4F9)
val md_theme_light_surfaceContainer = Color(0xFFFFFFFF)
val md_theme_light_surfaceContainerHigh = Color(0xFFFFFFFF)
val md_theme_light_surfaceContainerHighest = Color(0xFFE6E0E9)
val md_theme_light_surfaceVariant = Color(0xFFE7E0EC)
val md_theme_light_onSurfaceVariant = Color(0xFF49454F)
val md_theme_light_outline = Color(0xFF79747E)
val md_theme_light_outlineVariant = Color(0xFFCAC4D0)
val md_theme_light_inverseOnSurface = Color(0xFFF4EFF4)
val md_theme_light_inverseSurface = Color(0xFF313033)
val md_theme_light_inversePrimary = Color(0xFFD0BCFF)

val md_theme_dark_primary = Color(0xFFD0BCFF)
val md_theme_dark_onPrimary = Color(0xFF381E72)
val md_theme_dark_primaryContainer = Color(0xFF4F378B)
val md_theme_dark_onPrimaryContainer = Color(0xFFEADDFF)
val md_theme_dark_secondary = Color(0xFFCCC2DC)
val md_theme_dark_onSecondary = Color(0xFF332D41)
val md_theme_dark_secondaryContainer = Color(0xFF4A4458)
val md_theme_dark_onSecondaryContainer = Color(0xFFE8DEF8)
val md_theme_dark_tertiary = Color(0xFFEFB8C8)
val md_theme_dark_onTertiary = Color(0xFF492532)
val md_theme_dark_tertiaryContainer = Color(0xFF633B48)
val md_theme_dark_onTertiaryContainer = Color(0xFFFFD8E4)
val md_theme_dark_error = Color(0xFFF2B8B5)
val md_theme_dark_errorContainer = Color(0xFF8C1D18)
val md_theme_dark_onError = Color(0xFF601410)
val md_theme_dark_onErrorContainer = Color(0xFFF9DEDC)
val md_theme_dark_background = Color(0xFF141218)
val md_theme_dark_onBackground = Color(0xFFE6E0E9)
val md_theme_dark_surface = Color(0xFF141218)
val md_theme_dark_onSurface = Color(0xFFE6E0E9)
val md_theme_dark_surfaceDim = Color(0xFF141218)
val md_theme_dark_surfaceBright = Color(0xFF3B383E)
val md_theme_dark_surfaceContainerLowest = Color(0xFF0F0D13)
val md_theme_dark_surfaceContainerLow = Color(0xFF1D1B20)
val md_theme_dark_surfaceContainer = Color(0xFF211F26)
val md_theme_dark_surfaceContainerHigh = Color(0xFF2B2930)
val md_theme_dark_surfaceContainerHighest = Color(0xFF36343B)
val md_theme_dark_surfaceVariant = Color(0xFF49454F)
val md_theme_dark_onSurfaceVariant = Color(0xFFCAC4D0)
val md_theme_dark_outline = Color(0xFF938F99)
val md_theme_dark_outlineVariant = Color(0xFF49454F)
val md_theme_dark_inverseOnSurface = Color(0xFF1C1B1F)
val md_theme_dark_inverseSurface = Color(0xFFE6E1E5)
val md_theme_dark_inversePrimary = Color(0xFF6750A4)

// Fixed semantic palettes: M3 has no success/medal roles, and these must not follow dynamic color.

/** "Resisted" (mindful pause) entries and snackbar. */
data class ResistedPalette(val surface: Color, val container: Color, val onContainer: Color)

val ResistedLight = ResistedPalette(
    surface = Color(0xFFF0F7ED),
    container = Color(0xFFD6ECCF),
    onContainer = Color(0xFF184D20)
)
val ResistedDark = ResistedPalette(
    surface = Color(0xFF142416),
    container = Color(0xFF224426),
    onContainer = Color(0xFFAFE1B3)
)

/** Replaces error in charts when the theme primary is itself red. */
val ChartWarningLight = Color(0xFFE65100)
val ChartWarningContainerLight = Color(0xFFFFCC80)
val ChartOnWarningContainerLight = Color(0xFF431B00)
val ChartWarningDark = Color(0xFFFF9E40)
val ChartWarningContainerDark = Color(0xFF5D2800)
val ChartOnWarningContainerDark = Color(0xFFFFDCC1)

/** Achievement medal gradients, start and end stops per category. */
val MedalLoginStart = Color(0xFFFF8F00)
val MedalLoginEnd = Color(0xFFFFB300)
val MedalNoSmokeStart = Color(0xFF00897B)
val MedalNoSmokeEnd = Color(0xFF26A69A)
val MedalSecretStart = Color(0xFF7B1FA2)
val MedalSecretEnd = Color(0xFF512DA8)
val MedalOnLogin = Color(0xFF3E1F00)
val MedalOnAccent = Color.White

/** Fixed collectible card base stops and QR contrast colors for ShareCardStyle.CATEGORY. */
val MedalCardNoSmokeDeep = Color(0xFF002A25)
val MedalCardNoSmokeAbyss = Color(0xFF001714)
val MedalCardLoginDeep = Color(0xFF2E1700)
val MedalCardLoginAbyss = Color(0xFF1A0D00)
val MedalCardWillpowerDeep = Color(0xFF102030)
val MedalCardWillpowerAbyss = Color(0xFF0B1C1E)
val MedalCardSecretDeep = Color(0xFF1E0B30)
val MedalCardSecretAbyss = Color(0xFF110722)
val MedalCardOnDark = Color(0xFFFDFBFF)
val MedalCardQrQuietZone = Color.White
val MedalCardQrModule = Color(0xFF1A1C1E)
