package com.smokingtracker.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.widget.RemoteViews
import androidx.annotation.Keep
import com.smokingtracker.AchievementsCoordinator
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.data.preferences.NotificationPreferences
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WidgetPreferences
import com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.di.ApplicationScopeQualifier
import com.smokingtracker.di.MainDispatcherQualifier
import com.smokingtracker.domain.statistics.PacingCalculator
import com.smokingtracker.notification.BootReceiver
import com.smokingtracker.util.LocaleHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

@Keep
class TimerWidgetProvider : AppWidgetProvider(), KoinComponent {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext ?: context
        get<CoroutineScope>(ApplicationScopeQualifier).launch {
            try {
                withTimeoutOrNull(BROADCAST_TIMEOUT_MS) {
                    val snapshot = get<WidgetDataLoader>().loadSnapshot(appContext)
                    updateAppWidgets(appContext, appWidgetManager, appWidgetIds, snapshot)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to update timer widgets in onUpdate", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        val appContext = context.applicationContext ?: context
        get<CoroutineScope>(ApplicationScopeQualifier).launch {
            try {
                withTimeoutOrNull(BROADCAST_TIMEOUT_MS) {
                    val snapshot = get<WidgetDataLoader>().loadSnapshot(appContext)
                    updateAppWidgets(appContext, appWidgetManager, intArrayOf(appWidgetId), snapshot)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to update timer widget on options changed", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        if (appWidgetIds.isEmpty()) return
        get<CoroutineScope>(ApplicationScopeQualifier).launch {
            runCatching { get<WidgetPreferences>().removeInstanceConfigs(appWidgetIds) }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        val appContext = context.applicationContext ?: context
        val hasOtherTimeWidgets = hasAnyActiveWidgets(
            appContext,
            QuickAddWidgetProvider::class.java,
            DailySummaryWidgetProvider::class.java,
            SavingsWidgetProvider::class.java,
            HealthRecoveryWidgetProvider::class.java,
        )
        if (!hasOtherTimeWidgets) {
            get<CoroutineScope>(ApplicationScopeQualifier).launch {
                val notifEnabled = runCatching {
                    get<NotificationPreferences>().ongoingNotificationEnabled.first()
                }.getOrDefault(false)
                if (!notifEnabled) {
                    BootReceiver.cancelRolloverAlarms(appContext)
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action != ACTION_QUICK_ADD_TIMER && action != ACTION_RESIST_TIMER) return

        val appContext = context.applicationContext ?: context
        val uid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) sentFromUid else -1
        if (!WidgetActionHelper.isAuthorizedWidgetAction(appContext, intent, uid)) return
        if (!WidgetActionHelper.tryAcquireDebounce()) return

        val pendingResult = goAsync()
        get<CoroutineScope>(ApplicationScopeQualifier).launch {
            try {
                withTimeoutOrNull(BROADCAST_TIMEOUT_MS) {
                    val mainDispatcher: CoroutineDispatcher =
                        runCatching { get<CoroutineDispatcher>(MainDispatcherQualifier) }
                            .getOrDefault(Dispatchers.Main)
                    WidgetActionHelper.handleLogAction(
                        appContext = appContext,
                        isResist = action == ACTION_RESIST_TIMER,
                        repository = get<SmokingRepository>(),
                        appMetaPreferences = get<AppMetaPreferences>(),
                        userPreferences = get<UserPreferences>(),
                        themePreferences = get<ThemePreferences>(),
                        achievementsCoordinator = get<AchievementsCoordinator>(),
                        widgetUpdateManager = get<WidgetUpdateManager>(),
                        mainDispatcher = mainDispatcher,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to handle widget action: $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object : KoinComponent {
        private const val TAG = "TimerWidgetProvider"
        private const val BROADCAST_TIMEOUT_MS = 9_000L

        const val ACTION_QUICK_ADD_TIMER = "com.smokingtracker.ACTION_QUICK_ADD_TIMER"
        const val ACTION_RESIST_TIMER = "com.smokingtracker.ACTION_RESIST_TIMER"

        private fun hasAnyActiveWidgets(context: Context, vararg providers: Class<*>): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            return providers.any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
        }

        suspend fun updateAppWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            snapshot: WidgetDataSnapshot,
        ) {
            if (appWidgetIds.isEmpty()) return
            try {
                val appContext = context.applicationContext ?: context
                val widgetPreferences: WidgetPreferences = get()
                val userPreferences: UserPreferences = get()
                val globalConfig = widgetPreferences.globalConfig.first()
                val instanceMap = widgetPreferences.instanceConfigs.first()
                val defaultShowResist = userPreferences.widgetShowResistButton.first()
                val defaultQuickAction = userPreferences.quickAddWidgetAction.first()
                val localizedContext = LocaleHelper.localizedContext(appContext)
                val nowElapsedRealtime = SystemClock.elapsedRealtime()
                val nextDayRolloverMillis = TimerWidgetFormatter.calculateNextDayRolloverMillis(
                    referenceTimestamp = snapshot.referenceTimestamp,
                    nowMillis = snapshot.nowMillis,
                )
                var anyWidgetUsesPacing = false

                for (widgetId in appWidgetIds) {
                    val config = EffectiveWidgetConfig.resolve(
                        global = globalConfig,
                        defaultShowResistButton = defaultShowResist,
                        defaultQuickAddAction = defaultQuickAction,
                        override = instanceMap[widgetId],
                    )
                    if (config.timerSecondaryMetric == WidgetTimerSecondaryMetric.NEXT_PACING) {
                        anyWidgetUsesPacing = true
                    }
                    val palette = WidgetThemeResolver.resolve(
                        context = localizedContext,
                        colorSource = config.colorSource,
                        themeMode = config.themeMode,
                        backgroundOpacityPercent = config.backgroundOpacity,
                        appThemePreference = snapshot.appThemePreference,
                        appColorPreset = snapshot.appColorPreset,
                        appAmoledTheme = snapshot.appAmoledTheme,
                    )

                    val finalViews = TimerWidgetViewsBuilder.buildResponsiveViews(
                        context = localizedContext,
                        appWidgetManager = appWidgetManager,
                        widgetId = widgetId,
                        snapshot = snapshot,
                        config = config,
                        palette = palette,
                        nowElapsedRealtime = nowElapsedRealtime,
                    )
                    appWidgetManager.updateAppWidget(widgetId, finalViews)
                }

                BootReceiver.scheduleMidnightRollover(appContext, nextDayRolloverMillis)
                if (anyWidgetUsesPacing) {
                    BootReceiver.schedulePacingRefresh(
                        appContext,
                        PacingCalculator.nextTransitionMillis(snapshot.pacingState),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to update Timer widgets", e)
            }
        }

        fun buildPreviewRemoteViews(
            context: Context,
            snapshot: WidgetDataSnapshot,
            config: EffectiveWidgetConfig,
            palette: WidgetResolvedPalette,
        ): RemoteViews = TimerWidgetViewsBuilder.buildPreviewRemoteViews(
            context = context,
            snapshot = snapshot,
            config = config,
            palette = palette,
        )
    }
}
