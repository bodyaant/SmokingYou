package com.smokingtracker.ui.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.R
import com.smokingtracker.WidgetsViewModel
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.ScreenBottomActionBar
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.widget.WidgetDataLoader
import com.smokingtracker.widget.WidgetPinningHelper
import com.smokingtracker.widget.WidgetThemeResolver
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WidgetSettingsScreen(
    onBack: () -> Unit,
    viewModel: WidgetsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val catalog = WidgetCatalogType.entries
    val pagerState = rememberPagerState(pageCount = { catalog.size })
    val selectedType = catalog[pagerState.currentPage]

    val systemDark = isSystemInDarkTheme()
    var darkWallpaper by rememberSaveable { mutableStateOf(systemDark) }
    val selectedSizes = remember {
        mutableStateMapOf<WidgetCatalogType, WidgetPreviewSize>().apply {
            catalog.forEach { put(it, it.defaultPreviewSize) }
        }
    }

    LifecycleResumeEffect(Unit) {
        viewModel.refreshLiveState()
        onPauseOrDispose { }
    }

    val effectiveConfig = remember(
        uiState.globalConfig,
        uiState.showResistButton,
        uiState.quickAddAction,
    ) {
        EffectiveWidgetConfig.resolve(
            global = uiState.globalConfig,
            defaultShowResistButton = uiState.showResistButton,
            defaultQuickAddAction = uiState.quickAddAction,
        )
    }

    val palette = remember(
        context,
        effectiveConfig.colorSource,
        effectiveConfig.themeMode,
        effectiveConfig.backgroundOpacity,
        uiState.themePreference,
        uiState.colorPreset,
        uiState.amoledTheme,
        systemDark,
    ) {
        WidgetThemeResolver.resolve(
            context = context,
            colorSource = effectiveConfig.colorSource,
            themeMode = effectiveConfig.themeMode,
            backgroundOpacityPercent = effectiveConfig.backgroundOpacity,
            appThemePreference = uiState.themePreference,
            appColorPreset = uiState.colorPreset,
            appAmoledTheme = uiState.amoledTheme,
        )
    }

    val pinnedCount = uiState.pinnedCounts[selectedType] ?: 0
    val ctaText = if (pinnedCount > 0) {
        stringResource(R.string.widget_add_another_format, pinnedCount)
    } else {
        stringResource(R.string.widget_add_to_home_screen)
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopAppBar(
                title = stringResource(R.string.settings_widgets_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            ScreenBottomActionBar(
                buttonText = ctaText,
                icon = Icons.Filled.Add,
                onClick = {
                    val previewData = WidgetDataLoader.samplePreviewSnapshot(uiState.snapshot)
                    val previewViews = selectedType.buildPreviewRemoteViews(
                        context = context,
                        snapshot = previewData,
                        config = effectiveConfig,
                        palette = palette,
                    )
                    WidgetPinningHelper.requestPinCatalogWidget(
                        context = context,
                        type = selectedType,
                        previewRemoteViews = previewViews,
                    )
                },
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
            contentPadding = PaddingValues(
                top = Spacing.sm,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            item(key = "catalog_chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    itemsIndexed(catalog, key = { _, item -> item.name }) { index, item ->
                        val isSelected = pagerState.currentPage == index
                        ToggleButton(
                            checked = isSelected,
                            onCheckedChange = {
                                if (!isSelected) {
                                    HapticFeedbackHelper.performTick(uiState.vibrationEnabled, haptic)
                                    coroutineScope.launch { pagerState.animateScrollToPage(index) }
                                }
                            },
                            colors = ToggleButtonDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            modifier = Modifier.semantics { role = Role.RadioButton },
                        ) {
                            Text(stringResource(item.titleRes), maxLines = 1)
                        }
                    }
                }
            }

            item(key = "preview_pager") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = Spacing.lg),
                        pageSpacing = Spacing.md,
                        modifier = Modifier.fillMaxWidth(),
                    ) { page ->
                        val pageType = catalog[page]
                        val currentSize = selectedSizes[pageType] ?: pageType.defaultPreviewSize
                        val pagePinned = uiState.pinnedCounts[pageType] ?: 0
                        WallpaperPreviewCanvas(
                            darkWallpaper = darkWallpaper,
                            onToggleWallpaper = {
                                HapticFeedbackHelper.performTick(uiState.vibrationEnabled, haptic)
                                darkWallpaper = !darkWallpaper
                            },
                            topStartContent = {
                                Surface(
                                    shape = CircleShape,
                                    color = if (darkWallpaper) {
                                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.8f)
                                    },
                                ) {
                                    Text(
                                        text = if (pagePinned > 0) {
                                            stringResource(R.string.widget_pinned_count_badge, pagePinned)
                                        } else {
                                            currentSize.label
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                                    )
                                }
                            },
                        ) {
                            WidgetPreviewSwitcher(
                                type = pageType,
                                size = currentSize,
                                snapshot = uiState.snapshot,
                                config = effectiveConfig,
                                palette = palette,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(catalog.size) { index ->
                            val active = index == pagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = Spacing.xxs)
                                    .height(6.dp)
                                    .width(if (active) 18.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    ),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Text(
                            text = stringResource(selectedType.titleRes),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(selectedType.descriptionRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        if (selectedType.previewSizes.size > 1) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                modifier = Modifier.padding(top = Spacing.xs),
                            ) {
                                val currentSize = selectedSizes[selectedType] ?: selectedType.defaultPreviewSize
                                selectedType.previewSizes.forEach { sizeOption ->
                                    val isSizeSelected = sizeOption == currentSize
                                    ToggleButton(
                                        checked = isSizeSelected,
                                        onCheckedChange = {
                                            if (!isSizeSelected) {
                                                HapticFeedbackHelper.performTick(uiState.vibrationEnabled, haptic)
                                                selectedSizes[selectedType] = sizeOption
                                            }
                                        },
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        ),
                                        modifier = Modifier.semantics { role = Role.RadioButton },
                                    ) {
                                        Text(sizeOption.label, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "appearance_controls") {
                WidgetAppearanceControls(
                    config = effectiveConfig,
                    vibrationEnabled = uiState.vibrationEnabled,
                    onColorSourceChange = viewModel::setColorSource,
                    onThemeModeChange = viewModel::setThemeMode,
                    onBackgroundOpacityChange = viewModel::setBackgroundOpacity,
                    onShapeStyleChange = viewModel::setShapeStyle,
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                )
            }

            item(key = "specific_controls") {
                WidgetSpecificControls(
                    type = selectedType,
                    appMode = uiState.appMode,
                    config = effectiveConfig,
                    vibrationEnabled = uiState.vibrationEnabled,
                    onShowResistButtonChange = viewModel::setShowResistButton,
                    onTimerShowSecondsChange = viewModel::setTimerShowSeconds,
                    onTimerSecondaryMetricChange = viewModel::setTimerSecondaryMetric,
                    onQuickAddActionChange = viewModel::setQuickAddAction,
                    onQuickAddShowCounterChange = viewModel::setQuickAddShowCounter,
                    onQuickAddShowLabelChange = viewModel::setQuickAddShowLabel,
                    onQuickAddFullShapeChange = viewModel::setQuickAddFullShape,
                    onDailySummaryShowActionsChange = viewModel::setDailySummaryShowActions,
                    onSavingsShowGoalChange = viewModel::setSavingsShowGoal,
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                )
            }

            item(key = "pin_hint") {
                SheetHint(
                    text = stringResource(R.string.widget_pin_hint),
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                )
            }
        }
    }
}
