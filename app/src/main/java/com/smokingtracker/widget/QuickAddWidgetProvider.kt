package com.smokingtracker.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.Keep
import com.smokingtracker.AchievementsCoordinator
import com.smokingtracker.R
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WidgetPreferences
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.di.ApplicationScopeQualifier
import com.smokingtracker.di.MainDispatcherQualifier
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
class QuickAddWidgetProvider : AppWidgetProvider(), KoinComponent {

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
                    BootReceiver.scheduleMidnightRollover(appContext)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to update 1x1 widgets in onUpdate", e)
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

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action != ACTION_QUICK_ADD && action != ACTION_QUICK_RESIST) return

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
                        isResist = action == ACTION_QUICK_RESIST,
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
                Log.e(TAG, "Failed to handle 1x1 widget action: $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object : KoinComponent {
        private const val TAG = "QuickAddWidgetProvider"
        private const val BROADCAST_TIMEOUT_MS = 9_000L

        const val ACTION_QUICK_ADD = "com.smokingtracker.ACTION_QUICK_ADD_1X1"
        const val ACTION_QUICK_RESIST = "com.smokingtracker.ACTION_QUICK_RESIST_1X1"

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

                for (widgetId in appWidgetIds) {
                    val config = EffectiveWidgetConfig.resolve(
                        global = globalConfig,
                        defaultShowResistButton = defaultShowResist,
                        defaultQuickAddAction = defaultQuickAction,
                        override = instanceMap[widgetId],
                    )
                    val palette = WidgetThemeResolver.resolve(
                        context = localizedContext,
                        colorSource = config.colorSource,
                        themeMode = config.themeMode,
                        backgroundOpacityPercent = config.backgroundOpacity,
                        appThemePreference = snapshot.appThemePreference,
                        appColorPreset = snapshot.appColorPreset,
                        appAmoledTheme = snapshot.appAmoledTheme,
                    )
                    val views = buildViews(localizedContext, snapshot, config, palette, widgetId)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to update 1x1 QuickAdd widgets", e)
            }
        }

        fun buildPreviewRemoteViews(
            context: Context,
            snapshot: WidgetDataSnapshot,
            config: EffectiveWidgetConfig,
            palette: WidgetResolvedPalette,
        ): RemoteViews {
            val localizedContext = LocaleHelper.localizedContext(context)
            return buildViews(localizedContext, snapshot, config, palette, widgetId = 0)
        }

        fun resolveEffectiveAction(
            rawAction: QuickAddWidgetAction,
            isSmokeFreeMode: Boolean,
        ): QuickAddWidgetAction = if (isSmokeFreeMode && rawAction == QuickAddWidgetAction.LOG_SMOKE) {
            QuickAddWidgetAction.LOG_RESIST
        } else {
            rawAction
        }

        private fun buildViews(
            context: Context,
            snapshot: WidgetDataSnapshot,
            config: EffectiveWidgetConfig,
            palette: WidgetResolvedPalette,
            widgetId: Int,
        ): RemoteViews {
            val effectiveAction = resolveEffectiveAction(config.quickAddAction, snapshot.isSmokeFreeMode)

            val iconRes: Int
            val shapeTint: Int
            val contentTint: Int
            val defaultLabel: String
            val countValue: Int

            when (effectiveAction) {
                QuickAddWidgetAction.LOG_RESIST -> {
                    iconRes = R.drawable.ic_shield
                    shapeTint = palette.resistBg
                    contentTint = palette.resistContent
                    defaultLabel = context.getString(R.string.widget_quick_resist_label)
                    countValue = snapshot.todayResistedCount
                }
                QuickAddWidgetAction.OPEN_MINDFUL_PAUSE -> {
                    iconRes = R.drawable.ic_widget_breath
                    shapeTint = palette.secondaryActionBg
                    contentTint = palette.secondaryActionContent
                    defaultLabel = context.getString(R.string.widget_quick_pause_short)
                    countValue = snapshot.todayResistedCount
                }
                QuickAddWidgetAction.LOG_WITH_TRIGGER -> {
                    iconRes = R.drawable.ic_widget_trigger
                    shapeTint = palette.accentBg
                    contentTint = palette.accentContent
                    defaultLabel = context.getString(R.string.widget_quick_trigger_short)
                    countValue = if (snapshot.isSmokeFreeMode) snapshot.todayResistedCount else snapshot.todayCount
                }
                QuickAddWidgetAction.LOG_SMOKE -> {
                    iconRes = R.drawable.ic_cigarettebase
                    shapeTint = palette.accentBg
                    contentTint = palette.accentContent
                    defaultLabel = "+1"
                    countValue = snapshot.todayCount
                }
            }

            val badgeText = when {
                config.quickAddShowCounter && snapshot.isRegistered -> countValue.toString()
                config.quickAddShowLabel -> defaultLabel
                else -> ""
            }
            val showBadge = badgeText.isNotEmpty()

            val views = if (config.quickAddFullShape) {
                RemoteViews(context.packageName, R.layout.widget_quick_add_shape).apply {
                    CookieShapeDrawable.applyTintedShape(
                        views = this,
                        viewId = R.id.img_cookie_bg,
                        style = config.shapeStyle,
                        tintColor = shapeTint,
                        alpha = if (palette.opacityPercent <= 0) 255 else palette.backgroundAlpha.coerceAtLeast(180),
                    )
                    setImageViewResource(R.id.img_quick_action_icon, iconRes)
                    CookieShapeDrawable.applyImageTint(this, R.id.img_quick_action_icon, contentTint)
                    setViewVisibility(R.id.widget_quick_badge, if (showBadge) View.VISIBLE else View.GONE)
                    if (showBadge) {
                        CookieShapeDrawable.applyTintedPill(this, R.id.img_quick_badge_bg, palette.containerBg, 235)
                        setTextViewText(R.id.tv_quick_add_label, badgeText)
                        setTextColor(R.id.tv_quick_add_label, contentTint)
                    }
                }
            } else {
                RemoteViews(context.packageName, R.layout.widget_quick_add).apply {
                    WidgetLayoutBinder.applyBackground(this, R.id.widget_bg_image, palette)
                    CookieShapeDrawable.applyTintedShape(this, R.id.img_cookie_bg, config.shapeStyle, shapeTint)
                    setImageViewResource(R.id.img_quick_action_icon, iconRes)
                    CookieShapeDrawable.applyImageTint(this, R.id.img_quick_action_icon, contentTint)
                    setViewVisibility(R.id.tv_quick_add_label, if (showBadge) View.VISIBLE else View.GONE)
                    if (showBadge) {
                        setTextViewText(R.id.tv_quick_add_label, badgeText)
                        setTextColor(R.id.tv_quick_add_label, contentTint)
                    }
                }
            }

            val pendingIntent = if (!snapshot.isRegistered) {
                WidgetActionHelper.buildLaunchAppPendingIntent(context, requestCode = 4000 + widgetId)
            } else {
                when (effectiveAction) {
                    QuickAddWidgetAction.OPEN_MINDFUL_PAUSE -> WidgetActionHelper.buildLaunchAppPendingIntent(
                        context = context,
                        launchAction = WidgetLaunchAction.OPEN_MINDFUL_PAUSE,
                        requestCode = 5000 + widgetId,
                    )
                    QuickAddWidgetAction.LOG_WITH_TRIGGER -> WidgetActionHelper.buildLaunchAppPendingIntent(
                        context = context,
                        launchAction = WidgetLaunchAction.OPEN_LOG_WITH_TRIGGER,
                        requestCode = 6000 + widgetId,
                    )
                    QuickAddWidgetAction.LOG_RESIST -> WidgetActionHelper.buildAuthorizedBroadcastPendingIntent(
                        context = context,
                        providerClass = QuickAddWidgetProvider::class.java,
                        action = ACTION_QUICK_RESIST,
                        requestCode = 7000 + widgetId,
                    )
                    QuickAddWidgetAction.LOG_SMOKE -> WidgetActionHelper.buildAuthorizedBroadcastPendingIntent(
                        context = context,
                        providerClass = QuickAddWidgetProvider::class.java,
                        action = ACTION_QUICK_ADD,
                        requestCode = 8000 + widgetId,
                    )
                }
            }
            views.setOnClickPendingIntent(R.id.widget_quick_add_container, pendingIntent)
            return views
        }
    }
}
