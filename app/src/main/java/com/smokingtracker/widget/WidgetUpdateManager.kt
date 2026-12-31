package com.smokingtracker.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WidgetPreferences
import com.smokingtracker.notification.BootReceiver
import com.smokingtracker.notification.OngoingNotificationManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.context.GlobalContext
import java.util.concurrent.atomic.AtomicBoolean

class WidgetUpdateManager(
    context: Context,
    private val ongoingNotificationManager: OngoingNotificationManager,
    private val applicationScope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val widgetDataLoader: WidgetDataLoader? = null,
) : KoinComponent {
    private val appContext: Context = context.applicationContext ?: context
    private val mutex = Mutex()
    private val hasPendingUpdate = AtomicBoolean(false)
    private val pendingPreviewRefresh = AtomicBoolean(false)

    suspend fun updateAll(
        context: Context = appContext,
        includeOngoingNotification: Boolean = true,
        forceStaticWidgets: Boolean = false,
    ): Unit = withContext(ioDispatcher) {
        val targetContext = context.applicationContext ?: context
        if (forceStaticWidgets) {
            pendingPreviewRefresh.set(true)
        }
        hasPendingUpdate.set(true)
        drainPendingUpdates(targetContext, includeOngoingNotification)
    }

    fun updateAllAsync(
        context: Context = appContext,
        includeOngoingNotification: Boolean = true,
        forceStaticWidgets: Boolean = false,
    ) {
        val targetContext = context.applicationContext ?: context
        if (forceStaticWidgets) {
            pendingPreviewRefresh.set(true)
        }
        hasPendingUpdate.set(true)
        applicationScope.launch(ioDispatcher) {
            drainPendingUpdates(targetContext, includeOngoingNotification)
        }
    }

    private suspend fun drainPendingUpdates(
        targetContext: Context,
        includeOngoingNotification: Boolean,
    ) {
        try {
            mutex.withLock {
                while (hasPendingUpdate.compareAndSet(true, false)) {
                    val refreshPreviews = pendingPreviewRefresh.compareAndSet(true, false)
                    performUpdate(targetContext, includeOngoingNotification, refreshPreviews)
                }
            }
        } catch (e: CancellationException) {
            hasPendingUpdate.set(true)
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update widgets", e)
        }
    }

    private suspend fun performUpdate(
        targetContext: Context,
        includeOngoingNotification: Boolean,
        refreshPreviews: Boolean,
    ) {
        try {
            val appWidgetManager = AppWidgetManager.getInstance(targetContext)
            val quickAddIds = appWidgetManager.getAppWidgetIds(ComponentName(targetContext, QuickAddWidgetProvider::class.java))
            val timerIds = appWidgetManager.getAppWidgetIds(ComponentName(targetContext, TimerWidgetProvider::class.java))
            val summaryIds = appWidgetManager.getAppWidgetIds(ComponentName(targetContext, DailySummaryWidgetProvider::class.java))
            val savingsIds = appWidgetManager.getAppWidgetIds(ComponentName(targetContext, SavingsWidgetProvider::class.java))
            val healthIds = appWidgetManager.getAppWidgetIds(ComponentName(targetContext, HealthRecoveryWidgetProvider::class.java))

            val hasAnyWidget = quickAddIds.isNotEmpty() ||
                timerIds.isNotEmpty() ||
                summaryIds.isNotEmpty() ||
                savingsIds.isNotEmpty() ||
                healthIds.isNotEmpty()

            if (hasAnyWidget || (refreshPreviews && Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM)) {
                val loader = widgetDataLoader ?: get()
                val snapshot = loader.loadSnapshot(targetContext)

                if (quickAddIds.isNotEmpty()) {
                    QuickAddWidgetProvider.updateAppWidgets(targetContext, appWidgetManager, quickAddIds, snapshot)
                }
                if (timerIds.isNotEmpty()) {
                    TimerWidgetProvider.updateAppWidgets(targetContext, appWidgetManager, timerIds, snapshot)
                }
                if (summaryIds.isNotEmpty()) {
                    DailySummaryWidgetProvider.updateAppWidgets(targetContext, appWidgetManager, summaryIds, snapshot)
                }
                if (savingsIds.isNotEmpty()) {
                    SavingsWidgetProvider.updateAppWidgets(targetContext, appWidgetManager, savingsIds, snapshot)
                }
                if (healthIds.isNotEmpty()) {
                    HealthRecoveryWidgetProvider.updateAppWidgets(targetContext, appWidgetManager, healthIds, snapshot)
                }

                if (refreshPreviews && Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    updateGeneratedPreviewsApi35(targetContext, appWidgetManager, snapshot)
                }

                if (hasAnyWidget && timerIds.isEmpty()) {
                    BootReceiver.scheduleMidnightRollover(targetContext)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error updating home screen widgets", e)
        }

        if (includeOngoingNotification) {
            try {
                ongoingNotificationManager.updateSuspend(targetContext)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error updating ongoing notification", e)
            }
        }
    }

    private suspend fun updateGeneratedPreviewsApi35(
        context: Context,
        appWidgetManager: AppWidgetManager,
        snapshot: WidgetDataSnapshot,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        runCatching {
            val widgetPreferences: WidgetPreferences = get()
            val userPreferences: UserPreferences = get()
            val global = widgetPreferences.globalConfig.first()
            val config = EffectiveWidgetConfig.resolve(
                global = global,
                defaultShowResistButton = userPreferences.widgetShowResistButton.first(),
                defaultQuickAddAction = userPreferences.quickAddWidgetAction.first(),
            )
            val palette = WidgetThemeResolver.resolve(
                context = context,
                colorSource = config.colorSource,
                themeMode = config.themeMode,
                backgroundOpacityPercent = config.backgroundOpacity,
                appThemePreference = snapshot.appThemePreference,
                appColorPreset = snapshot.appColorPreset,
                appAmoledTheme = snapshot.appAmoledTheme,
            )
            val previewData = WidgetDataLoader.samplePreviewSnapshot(snapshot)

            appWidgetManager.setWidgetPreview(
                ComponentName(context, TimerWidgetProvider::class.java),
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                TimerWidgetProvider.buildPreviewRemoteViews(context, previewData, config, palette),
            )
            appWidgetManager.setWidgetPreview(
                ComponentName(context, QuickAddWidgetProvider::class.java),
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                QuickAddWidgetProvider.buildPreviewRemoteViews(context, previewData, config, palette),
            )
            appWidgetManager.setWidgetPreview(
                ComponentName(context, DailySummaryWidgetProvider::class.java),
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                DailySummaryWidgetProvider.buildPreviewRemoteViews(context, previewData, config, palette),
            )
            appWidgetManager.setWidgetPreview(
                ComponentName(context, SavingsWidgetProvider::class.java),
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                SavingsWidgetProvider.buildPreviewRemoteViews(context, previewData, config, palette),
            )
            appWidgetManager.setWidgetPreview(
                ComponentName(context, HealthRecoveryWidgetProvider::class.java),
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                HealthRecoveryWidgetProvider.buildPreviewRemoteViews(context, previewData, config, palette),
            )
        }.onFailure { e ->
            Log.w(TAG, "Failed to refresh API 35 widget previews", e)
        }
    }

    companion object {
        private const val TAG = "WidgetUpdateManager"

        suspend fun updateAll(context: Context) {
            GlobalContext.getOrNull()?.get<WidgetUpdateManager>()?.updateAll(context)
        }

        fun updateAllAsync(context: Context) {
            GlobalContext.getOrNull()?.get<WidgetUpdateManager>()?.updateAllAsync(context)
        }
    }
}
