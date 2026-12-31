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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.data.preferences.ColorPreset
import com.smokingtracker.data.preferences.FontPreset
import com.smokingtracker.data.preferences.ThemePreference
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WidgetInstanceConfig
import com.smokingtracker.data.preferences.WidgetPreferences
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.widget.WidgetCatalogType
import com.smokingtracker.ui.widget.WidgetConfigureLoadedData
import com.smokingtracker.ui.widget.WidgetConfigureScreen
import com.smokingtracker.ui.widget.WidgetConfigureState
import com.smokingtracker.ui.widget.WidgetConfigureThemeState
import com.smokingtracker.ui.widget.rememberWidgetConfigureState
import com.smokingtracker.util.LocaleHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

class WidgetConfigureActivity : ComponentActivity() {

    private data class ConfigureTarget(
        val appWidgetManager: AppWidgetManager,
        val appWidgetId: Int,
        val catalogType: WidgetCatalogType,
    )

    private val widgetPreferences: WidgetPreferences by inject()
    private val userPreferences: UserPreferences by inject()
    private val themePreferences: ThemePreferences by inject()
    private val widgetDataLoader: WidgetDataLoader by inject()

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.wrapAttachBaseContext(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)

        val target = resolveConfigureTarget() ?: run {
            finish()
            return
        }

        enableEdgeToEdge()
        setContent {
            val themePref by themePreferences.appTheme.collectAsStateWithLifecycle(initialValue = ThemePreference.SYSTEM)
            val colorPreset by themePreferences.colorPreset.collectAsStateWithLifecycle(initialValue = ColorPreset.SYSTEM)
            val amoled by themePreferences.amoledTheme.collectAsStateWithLifecycle(initialValue = false)
            val vibrationEnabled by themePreferences.vibrationEnabled.collectAsStateWithLifecycle(initialValue = true)
            val fontPreset by themePreferences.fontPreset.collectAsStateWithLifecycle(initialValue = FontPreset.SYSTEM)

            val themeState = WidgetConfigureThemeState(
                themePreference = themePref,
                colorPreset = colorPreset,
                amoledTheme = amoled,
                vibrationEnabled = vibrationEnabled,
                fontPreset = fontPreset,
            )
            val useDarkTheme = themeState.resolveUseDarkTheme(isSystemInDarkTheme())
            val configureState = rememberWidgetConfigureState(initialDarkWallpaper = useDarkTheme)
            val coroutineScope = rememberCoroutineScope()

            LaunchedEffect(target.appWidgetId) {
                configureState.applyLoadedData(loadConfigureData(target.appWidgetId))
            }

            AppTheme(
                useDarkTheme = useDarkTheme,
                fontPreset = themeState.fontPreset,
                amoledThemeEnabled = themeState.amoledTheme,
                colorPreset = themeState.colorPreset,
            ) {
                CompositionLocalProvider(LocalVibrationEnabled provides themeState.vibrationEnabled) {
                    WidgetConfigureScreen(
                        catalogType = target.catalogType,
                        state = configureState,
                        themeState = themeState,
                        useDarkTheme = useDarkTheme,
                        onBack = { finish() },
                        onSave = {
                            saveAndFinish(
                                target = target,
                                configureState = configureState,
                                coroutineScope = coroutineScope,
                            )
                        },
                    )
                }
            }
        }
    }

    private fun resolveConfigureTarget(): ConfigureTarget? {
        val appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null

        val appWidgetManager = AppWidgetManager.getInstance(this)
        val provider = appWidgetManager.getAppWidgetInfo(appWidgetId)?.provider ?: return null
        if (provider.packageName != packageName) return null

        val catalogType = WidgetCatalogType.fromProviderClassName(provider.className) ?: return null
        return ConfigureTarget(
            appWidgetManager = appWidgetManager,
            appWidgetId = appWidgetId,
            catalogType = catalogType,
        )
    }

    private suspend fun loadConfigureData(appWidgetId: Int): WidgetConfigureLoadedData =
        withContext(Dispatchers.IO) {
            WidgetConfigureLoadedData(
                globalConfig = widgetPreferences.globalConfig.first(),
                defaultShowResist = userPreferences.widgetShowResistButton.first(),
                defaultQuickAction = userPreferences.quickAddWidgetAction.first(),
                instanceOverride = widgetPreferences.getInstanceConfig(appWidgetId) ?: WidgetInstanceConfig(),
                snapshot = widgetDataLoader.loadSnapshot(applicationContext),
            )
        }

    private fun saveAndFinish(
        target: ConfigureTarget,
        configureState: WidgetConfigureState,
        coroutineScope: CoroutineScope,
    ) {
        if (!configureState.markSavingStarted()) return
        val overrideToSave = configureState.instanceOverride
        coroutineScope.launch {
            var finished = false
            try {
                withContext(Dispatchers.IO) {
                    widgetPreferences.saveInstanceConfig(target.appWidgetId, overrideToSave)
                    val latest = widgetDataLoader.loadSnapshot(applicationContext)
                    updateWidgetInstance(
                        appWidgetManager = target.appWidgetManager,
                        catalogType = target.catalogType,
                        appWidgetId = target.appWidgetId,
                        snapshot = latest,
                    )
                }
                val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, target.appWidgetId)
                finished = true
                setResult(Activity.RESULT_OK, resultValue)
                finish()
            } finally {
                if (!finished) {
                    configureState.markSavingFinished()
                }
            }
        }
    }

    private suspend fun updateWidgetInstance(
        appWidgetManager: AppWidgetManager,
        catalogType: WidgetCatalogType,
        appWidgetId: Int,
        snapshot: WidgetDataSnapshot,
    ) {
        val ids = intArrayOf(appWidgetId)
        when (catalogType) {
            WidgetCatalogType.TIMER -> TimerWidgetProvider.updateAppWidgets(
                applicationContext, appWidgetManager, ids, snapshot,
            )
            WidgetCatalogType.QUICK_ADD -> QuickAddWidgetProvider.updateAppWidgets(
                applicationContext, appWidgetManager, ids, snapshot,
            )
            WidgetCatalogType.DAILY_SUMMARY -> DailySummaryWidgetProvider.updateAppWidgets(
                applicationContext, appWidgetManager, ids, snapshot,
            )
            WidgetCatalogType.SAVINGS -> SavingsWidgetProvider.updateAppWidgets(
                applicationContext, appWidgetManager, ids, snapshot,
            )
            WidgetCatalogType.HEALTH_RECOVERY -> HealthRecoveryWidgetProvider.updateAppWidgets(
                applicationContext, appWidgetManager, ids, snapshot,
            )
        }
    }
}
