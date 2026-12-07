package com.smokingtracker.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing

/**
 * Dimensions and clearance constants for the floating M3 Expressive navigation bar.
 */
object NavBarDefaults {
    val ItemHeight: Dp = 56.dp
    val IconSize: Dp = Spacing.xl
    val Height: Dp = ItemHeight + Spacing.lg
    val BottomOffset: Dp = FloatingToolbarDefaults.ScreenOffset
    val Clearance: Dp = Height + BottomOffset
    val FabGap: Dp = Spacing.lg
    val MediumFabSize: Dp = 80.dp
    val FabClearance: Dp = Clearance + FabGap + MediumFabSize
}

/**
 * Total vertical clearance above bottom content reserved for the floating navigation bar
 * (including system navigation bar insets when provided at the scaffold root).
 */
val LocalBottomBarClearance = compositionLocalOf { NavBarDefaults.Clearance }

fun shouldShowBottomBar(route: AppRoute): Boolean = route is AppRoute.TopLevel

/**
 * Centered floating pill navigation bar built on Material 3 `HorizontalFloatingToolbar`
 * and `ToggleButton`, adapting labels between compact and expanded window widths.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomNavigationBar(
    selectedRoute: AppRoute.TopLevel,
    onSelectRoute: (AppRoute.TopLevel) -> Unit,
    modifier: Modifier = Modifier,
    routes: List<AppRoute.TopLevel> = TopLevelRoutes,
    vibrationEnabled: Boolean = true,
    expressiveColors: Boolean = false,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val motion = MaterialTheme.motionScheme
    val windowWidthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
    val showAllLabels = windowWidthDp >= 600.dp && density.fontScale <= 1.15f

    val toolbarColors = if (expressiveColors) {
        FloatingToolbarDefaults.vibrantFloatingToolbarColors(
            toolbarContainerColor = MaterialTheme.colorScheme.primaryContainer,
            toolbarContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    } else {
        FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            toolbarContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    val toggleColors = if (expressiveColors) {
        ToggleButtonDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            checkedContainerColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
        )
    } else {
        ToggleButtonDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }

    HorizontalFloatingToolbar(
        expanded = true,
        shape = FloatingToolbarDefaults.ContainerShape,
        colors = toolbarColors,
        expandedShadowElevation = Spacing.xs,
        modifier = modifier
            .padding(horizontal = Spacing.lg)
            .selectableGroup(),
    ) {
        routes.forEach { route ->
            val selected = route == selectedRoute
            val label = stringResource(route.labelRes)

            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                    TooltipAnchorPosition.Above,
                ),
                tooltip = { PlainTooltip { Text(label) } },
                state = rememberTooltipState(),
            ) {
                ToggleButton(
                    checked = selected,
                    onCheckedChange = {
                        HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                        onSelectRoute(route)
                    },
                    shapes = ToggleButtonShapes(
                        shape = CircleShape,
                        pressedShape = MaterialTheme.shapes.large,
                        checkedShape = CircleShape,
                    ),
                    colors = toggleColors,
                    modifier = Modifier
                        .height(NavBarDefaults.ItemHeight)
                        .semantics { role = Role.Tab },
                ) {
                    Crossfade(
                        targetState = selected,
                        animationSpec = motion.defaultEffectsSpec(),
                        label = "navIcon",
                    ) { isSelected ->
                        Icon(
                            imageVector = if (isSelected) route.selectedIcon else route.unselectedIcon,
                            contentDescription = if (selected || showAllLabels) null else label,
                            modifier = Modifier.size(NavBarDefaults.IconSize),
                        )
                    }

                    AnimatedVisibility(
                        visible = selected || showAllLabels,
                        enter = fadeIn(motion.defaultEffectsSpec()) +
                            expandHorizontally(motion.defaultSpatialSpec()),
                        exit = fadeOut(motion.fastEffectsSpec()) +
                            shrinkHorizontally(motion.fastSpatialSpec()),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 16.sp,
                                    lineHeight = 24.sp,
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun BottomNavigationBarPreview() {
    AppTheme {
        BottomNavigationBar(
            selectedRoute = AppRoute.Home,
            onSelectRoute = {},
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}

@PreviewLightDark
@Composable
private fun BottomNavigationBarExpressivePreview() {
    AppTheme {
        BottomNavigationBar(
            selectedRoute = AppRoute.Home,
            onSelectRoute = {},
            expressiveColors = true,
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}
