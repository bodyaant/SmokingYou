package com.smokingtracker.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import com.smokingtracker.R
import kotlinx.serialization.Serializable

@Serializable
enum class StatDetailKind {
    CONSUMPTION,
    BASELINE,
    STREAK,
    WHO_RECOVERY,
    MONEY_SAVED,
    LIFE_RECLAIMED,
    AVERAGE_INTERVAL,
    RESISTED_CRAVINGS,
}

sealed interface AppRoute : NavKey {
    sealed interface TopLevel : AppRoute

    @Serializable
    data object Home : TopLevel

    @Serializable
    data object Graph : TopLevel

    @Serializable
    data object Personal : TopLevel

    @Serializable
    data object About : AppRoute

    @Serializable
    data class Achievements(val initialAchievementId: String? = null) : AppRoute

    @Serializable
    data class AchievementShare(val achievementId: String) : AppRoute

    @Serializable
    data object AppearanceSettings : AppRoute

    @Serializable
    data object DailyLimitSettings : AppRoute

    @Serializable
    data object BaselineSettings : AppRoute

    @Serializable
    data object NotificationSettings : AppRoute

    @Serializable
    data object TriggerManagement : AppRoute

    @Serializable
    data object WidgetSettings : AppRoute

    @Serializable
    data class StatDetail(val kind: StatDetailKind) : AppRoute
}

val TopLevelRoutes: List<AppRoute.TopLevel> = listOf(
    AppRoute.Home,
    AppRoute.Graph,
    AppRoute.Personal,
)

@get:StringRes
val AppRoute.TopLevel.labelRes: Int
    get() = when (this) {
        AppRoute.Home -> R.string.nav_home
        AppRoute.Graph -> R.string.analytics_title
        AppRoute.Personal -> R.string.nav_personal
    }

val AppRoute.TopLevel.selectedIcon: ImageVector
    get() = when (this) {
        AppRoute.Home -> Icons.Filled.Home
        AppRoute.Graph -> Icons.Filled.BarChart
        AppRoute.Personal -> Icons.Filled.Settings
    }

val AppRoute.TopLevel.unselectedIcon: ImageVector
    get() = when (this) {
        AppRoute.Home -> Icons.Outlined.Home
        AppRoute.Graph -> Icons.Outlined.BarChart
        AppRoute.Personal -> Icons.Outlined.Settings
    }
