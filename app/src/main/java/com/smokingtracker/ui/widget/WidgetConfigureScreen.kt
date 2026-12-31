package com.smokingtracker.ui.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.AppTopBarIconButton
import com.smokingtracker.ui.designsystem.ScreenBottomActionBar
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.widget.WidgetThemeResolver

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WidgetConfigureScreen(
    catalogType: WidgetCatalogType,
    state: WidgetConfigureState,
    themeState: WidgetConfigureThemeState,
    useDarkTheme: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val effectiveConfig = remember(
        state.globalConfig,
        state.defaultShowResist,
        state.defaultQuickAction,
        state.instanceOverride,
    ) {
        state.effectiveConfig
    }

    val palette = remember(
        context,
        effectiveConfig.colorSource,
        effectiveConfig.themeMode,
        effectiveConfig.backgroundOpacity,
        themeState.themePreference,
        themeState.colorPreset,
        themeState.amoledTheme,
        useDarkTheme,
    ) {
        WidgetThemeResolver.resolve(
            context = context,
            colorSource = effectiveConfig.colorSource,
            themeMode = effectiveConfig.themeMode,
            backgroundOpacityPercent = effectiveConfig.backgroundOpacity,
            appThemePreference = themeState.themePreference,
            appColorPreset = themeState.colorPreset,
            appAmoledTheme = themeState.amoledTheme,
        )
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            AppTopAppBar(
                title = stringResource(catalogType.titleRes),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
                actions = {
                    if (state.hasAnyOverride) {
                        AppTopBarIconButton(
                            icon = Icons.Filled.RestartAlt,
                            contentDescription = stringResource(R.string.widget_configure_reset),
                            onClick = state::resetToGlobal,
                            enabled = state.canSave,
                        )
                    }
                },
            )
        },
        bottomBar = {
            ScreenBottomActionBar(
                buttonText = stringResource(R.string.widget_configure_save),
                icon = Icons.Filled.Check,
                enabled = state.canSave,
                onClick = onSave,
            )
        },
        contentWindowInsets = WindowInsets(0),
    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
            color = MaterialTheme.colorScheme.background,
        ) {
            LazyColumn(
                contentPadding = PaddingValues(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                item(key = "configure_preview") {
                    WallpaperPreviewCanvas(
                        darkWallpaper = state.darkWallpaper,
                        onToggleWallpaper = state::toggleWallpaper,
                    ) {
                        WidgetPreviewSwitcher(
                            type = catalogType,
                            size = catalogType.defaultPreviewSize,
                            snapshot = state.snapshot,
                            config = effectiveConfig,
                            palette = palette,
                        )
                    }
                }

                item(key = "configure_appearance") {
                    WidgetAppearanceControls(
                        config = effectiveConfig,
                        vibrationEnabled = themeState.vibrationEnabled,
                        onColorSourceChange = state::setColorSource,
                        onThemeModeChange = state::setThemeMode,
                        onBackgroundOpacityChange = state::setBackgroundOpacity,
                        onShapeStyleChange = state::setShapeStyle,
                    )
                }

                item(key = "configure_specific") {
                    WidgetSpecificControls(
                        type = catalogType,
                        appMode = state.snapshot.appMode,
                        config = effectiveConfig,
                        vibrationEnabled = themeState.vibrationEnabled,
                        onShowResistButtonChange = state::setShowResistButton,
                        onTimerShowSecondsChange = state::setTimerShowSeconds,
                        onTimerSecondaryMetricChange = state::setTimerSecondaryMetric,
                        onQuickAddActionChange = state::setQuickAddAction,
                        onQuickAddShowCounterChange = state::setQuickAddShowCounter,
                        onQuickAddShowLabelChange = state::setQuickAddShowLabel,
                        onQuickAddFullShapeChange = state::setQuickAddFullShape,
                        onDailySummaryShowActionsChange = state::setDailySummaryShowActions,
                        onSavingsShowGoalChange = state::setSavingsShowGoal,
                    )
                }
            }
        }
    }
}
