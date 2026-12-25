package com.smokingtracker.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.R
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.data.preferences.ThemePreference
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WidgetGlobalConfig
import com.smokingtracker.data.preferences.WidgetInstanceConfig
import com.smokingtracker.data.preferences.WidgetPreferences
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.AppTopBarIconButton
import com.smokingtracker.ui.designsystem.ScreenBottomActionBar
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.widget.WallpaperPreviewCanvas
import com.smokingtracker.ui.widget.WidgetAppearanceControls
import com.smokingtracker.ui.widget.WidgetCatalogType
import com.smokingtracker.ui.widget.WidgetPreviewSwitcher
import com.smokingtracker.ui.widget.WidgetSpecificControls
import com.smokingtracker.util.LocaleHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

class WidgetConfigureActivity : ComponentActivity() {

    private val widgetPreferences: WidgetPreferences by inject()
    private val userPreferences: UserPreferences by inject()
    private val themePreferences: ThemePreferences by inject()
    private val widgetDataLoader: WidgetDataLoader by inject()

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.wrapAttachBaseContext(base))
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val appWidgetManager = AppWidgetManager.getInstance(this)
        val info = appWidgetManager.getAppWidgetInfo(appWidgetId)
        val provider = info?.provider
        if (provider == null || provider.packageName != packageName) {
            finish()
            return
        }
        val catalogType = WidgetCatalogType.fromProviderClassName(provider.className)
        if (catalogType == null) {
            finish()
            return
        }

        enableEdgeToEdge()
        setContent {
            val themePref by themePreferences.appTheme.collectAsStateWithLifecycle(initialValue = ThemePreference.SYSTEM)
            val colorPreset by themePreferences.colorPreset.collectAsStateWithLifecycle(initialValue = com.smokingtracker.data.preferences.ColorPreset.SYSTEM)
            val amoled by themePreferences.amoledTheme.collectAsStateWithLifecycle(initialValue = false)
            val vibrationEnabled by themePreferences.vibrationEnabled.collectAsStateWithLifecycle(initialValue = true)
            val fontPreset by themePreferences.fontPreset.collectAsStateWithLifecycle(initialValue = com.smokingtracker.data.preferences.FontPreset.SYSTEM)

            val useDarkTheme = when (themePref) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
            }

            var loaded by remember { mutableStateOf(false) }
            var globalConfig by remember { mutableStateOf(WidgetGlobalConfig()) }
            var defaultShowResist by remember { mutableStateOf(true) }
            var defaultQuickAction by remember { mutableStateOf(QuickAddWidgetAction.LOG_SMOKE) }
            var instanceOverride by remember { mutableStateOf(WidgetInstanceConfig()) }
            var snapshot by remember { mutableStateOf(WidgetDataSnapshot()) }
            var darkWallpaper by rememberSaveable { mutableStateOf(useDarkTheme) }
            val coroutineScope = rememberCoroutineScope()
            val context = LocalContext.current

            LaunchedEffect(appWidgetId) {
                withContext(Dispatchers.IO) {
                    globalConfig = widgetPreferences.globalConfig.first()
                    defaultShowResist = userPreferences.widgetShowResistButton.first()
                    defaultQuickAction = userPreferences.quickAddWidgetAction.first()
                    instanceOverride = widgetPreferences.getInstanceConfig(appWidgetId) ?: WidgetInstanceConfig()
                    snapshot = widgetDataLoader.loadSnapshot(applicationContext)
                }
                loaded = true
            }

            val effectiveConfig = remember(globalConfig, defaultShowResist, defaultQuickAction, instanceOverride) {
                EffectiveWidgetConfig.resolve(
                    global = globalConfig,
                    defaultShowResistButton = defaultShowResist,
                    defaultQuickAddAction = defaultQuickAction,
                    override = instanceOverride,
                )
            }

            val palette = remember(
                context,
                effectiveConfig.colorSource,
                effectiveConfig.themeMode,
                effectiveConfig.backgroundOpacity,
                themePref,
                colorPreset,
                amoled,
                useDarkTheme,
            ) {
                WidgetThemeResolver.resolve(
                    context = context,
                    colorSource = effectiveConfig.colorSource,
                    themeMode = effectiveConfig.themeMode,
                    backgroundOpacityPercent = effectiveConfig.backgroundOpacity,
                    appThemePreference = themePref,
                    appColorPreset = colorPreset,
                    appAmoledTheme = amoled,
                )
            }

            AppTheme(
                useDarkTheme = useDarkTheme,
                fontPreset = fontPreset,
                amoledThemeEnabled = amoled,
                colorPreset = colorPreset,
            ) {
                CompositionLocalProvider(LocalVibrationEnabled provides vibrationEnabled) {
                    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
                    Scaffold(
                        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                        topBar = {
                            AppTopAppBar(
                                title = stringResource(catalogType.titleRes),
                                onBack = { finish() },
                                scrollBehavior = scrollBehavior,
                                actions = {
                                    if (instanceOverride.hasAnyOverride()) {
                                        AppTopBarIconButton(
                                            icon = Icons.Filled.RestartAlt,
                                            contentDescription = stringResource(R.string.widget_configure_reset),
                                            onClick = { instanceOverride = WidgetInstanceConfig() },
                                        )
                                    }
                                },
                            )
                        },
                        bottomBar = {
                            ScreenBottomActionBar(
                                buttonText = stringResource(R.string.widget_configure_save),
                                icon = Icons.Filled.Check,
                                enabled = loaded,
                                onClick = {
                                    coroutineScope.launch {
                                        withContext(Dispatchers.IO) {
                                            widgetPreferences.saveInstanceConfig(appWidgetId, instanceOverride)
                                            val latest = widgetDataLoader.loadSnapshot(applicationContext)
                                            when (catalogType) {
                                                WidgetCatalogType.TIMER -> TimerWidgetProvider.updateAppWidgets(
                                                    applicationContext, appWidgetManager, intArrayOf(appWidgetId), latest
                                                )
                                                WidgetCatalogType.QUICK_ADD -> QuickAddWidgetProvider.updateAppWidgets(
                                                    applicationContext, appWidgetManager, intArrayOf(appWidgetId), latest
                                                )
                                                WidgetCatalogType.DAILY_SUMMARY -> DailySummaryWidgetProvider.updateAppWidgets(
                                                    applicationContext, appWidgetManager, intArrayOf(appWidgetId), latest
                                                )
                                                WidgetCatalogType.SAVINGS -> SavingsWidgetProvider.updateAppWidgets(
                                                    applicationContext, appWidgetManager, intArrayOf(appWidgetId), latest
                                                )
                                                WidgetCatalogType.HEALTH_RECOVERY -> HealthRecoveryWidgetProvider.updateAppWidgets(
                                                    applicationContext, appWidgetManager, intArrayOf(appWidgetId), latest
                                                )
                                            }
                                        }
                                        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                        setResult(Activity.RESULT_OK, resultValue)
                                        finish()
                                    }
                                },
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
                                        darkWallpaper = darkWallpaper,
                                        onToggleWallpaper = { darkWallpaper = !darkWallpaper },
                                    ) {
                                        WidgetPreviewSwitcher(
                                            type = catalogType,
                                            size = catalogType.defaultPreviewSize,
                                            snapshot = snapshot,
                                            config = effectiveConfig,
                                            palette = palette,
                                        )
                                    }
                                }

                                item(key = "configure_appearance") {
                                    WidgetAppearanceControls(
                                        config = effectiveConfig,
                                        vibrationEnabled = vibrationEnabled,
                                        onColorSourceChange = { instanceOverride = instanceOverride.copy(colorSource = it.name) },
                                        onThemeModeChange = { instanceOverride = instanceOverride.copy(themeMode = it.name) },
                                        onBackgroundOpacityChange = { instanceOverride = instanceOverride.copy(backgroundOpacity = it) },
                                        onShapeStyleChange = { instanceOverride = instanceOverride.copy(shapeStyle = it.name) },
                                    )
                                }

                                item(key = "configure_specific") {
                                    WidgetSpecificControls(
                                        type = catalogType,
                                        appMode = snapshot.appMode,
                                        config = effectiveConfig,
                                        vibrationEnabled = vibrationEnabled,
                                        onShowResistButtonChange = { instanceOverride = instanceOverride.copy(showResistButton = it) },
                                        onTimerShowSecondsChange = { instanceOverride = instanceOverride.copy(timerShowSeconds = it) },
                                        onTimerSecondaryMetricChange = { instanceOverride = instanceOverride.copy(timerSecondaryMetric = it.name) },
                                        onQuickAddActionChange = { instanceOverride = instanceOverride.copy(quickAddAction = it.name) },
                                        onQuickAddShowCounterChange = { instanceOverride = instanceOverride.copy(quickAddShowCounter = it) },
                                        onQuickAddShowLabelChange = { instanceOverride = instanceOverride.copy(quickAddShowLabel = it) },
                                        onQuickAddFullShapeChange = { instanceOverride = instanceOverride.copy(quickAddFullShape = it) },
                                        onDailySummaryShowActionsChange = { instanceOverride = instanceOverride.copy(dailySummaryShowActions = it) },
                                        onSavingsShowGoalChange = { instanceOverride = instanceOverride.copy(savingsShowGoal = it) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
