package com.smokingtracker.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.Keep
import com.smokingtracker.AchievementsCoordinator
import com.smokingtracker.R
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WidgetPreferences
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.di.ApplicationScopeQualifier
import com.smokingtracker.di.MainDispatcherQualifier
import com.smokingtracker.notification.BootReceiver
import com.smokingtracker.ui.components.statistics.formatMinutesShort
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
import java.util.Locale

@Keep
class DailySummaryWidgetProvider : AppWidgetProvider(), KoinComponent {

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
                Log.e(TAG, "Failed to update daily summary widgets", e)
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
                Log.e(TAG, "Failed to update daily summary widget on resize", e)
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
        if (action != ACTION_SUMMARY_ADD && action != ACTION_SUMMARY_RESIST) return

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
                        isResist = action == ACTION_SUMMARY_RESIST,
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
                Log.e(TAG, "Failed to handle daily summary widget action: $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object : KoinComponent {
        private const val TAG = "DailySummaryWidget"
        private const val BROADCAST_TIMEOUT_MS = 9_000L
        private const val WIDE_WIDTH_THRESHOLD_DP = 220

        const val ACTION_SUMMARY_ADD = "com.smokingtracker.ACTION_SUMMARY_ADD"
        const val ACTION_SUMMARY_RESIST = "com.smokingtracker.ACTION_SUMMARY_RESIST"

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

                    val compact = buildViews(localizedContext, snapshot, config, palette, widgetId, expanded = false)
                    val wide = buildViews(localizedContext, snapshot, config, palette, widgetId, expanded = true)

                    val views = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        RemoteViews(
                            mapOf(
                                SizeF(110f, 110f) to compact,
                                SizeF(240f, 110f) to wide,
                            )
                        )
                    } else {
                        val options = runCatching { appWidgetManager.getAppWidgetOptions(widgetId) }.getOrNull()
                        val minW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 140) ?: 140
                        if (minW >= WIDE_WIDTH_THRESHOLD_DP) wide else compact
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to update DailySummary widgets", e)
            }
        }

        fun buildPreviewRemoteViews(
            context: Context,
            snapshot: WidgetDataSnapshot,
            config: EffectiveWidgetConfig,
            palette: WidgetResolvedPalette,
        ): RemoteViews {
            val localizedContext = LocaleHelper.localizedContext(context)
            return buildViews(localizedContext, snapshot, config, palette, widgetId = 0, expanded = false)
        }

        private fun buildViews(
            context: Context,
            snapshot: WidgetDataSnapshot,
            config: EffectiveWidgetConfig,
            palette: WidgetResolvedPalette,
            widgetId: Int,
            expanded: Boolean,
        ): RemoteViews {
            val layoutId = if (expanded) R.layout.widget_daily_summary_4x2 else R.layout.widget_daily_summary_2x2
            val views = RemoteViews(context.packageName, layoutId)
            WidgetLayoutBinder.applyBackground(views, R.id.widget_bg_image, palette)

            val appPi = WidgetActionHelper.buildLaunchAppPendingIntent(context, requestCode = 9000 + widgetId)
            views.setOnClickPendingIntent(R.id.widget_daily_summary_container, appPi)

            val isSmokeFree = snapshot.isSmokeFreeMode
            val isLimitExceeded = !isSmokeFree && snapshot.dailyLimit > 0 && snapshot.todayCount > snapshot.dailyLimit

            views.setTextColor(R.id.tv_summary_label, palette.secondaryText)
            views.setTextColor(
                R.id.tv_summary_primary_value,
                if (isLimitExceeded) palette.limitExceededText else palette.primaryText,
            )
            views.setTextColor(R.id.tv_summary_primary_suffix, palette.secondaryText)
            views.setTextColor(R.id.tv_summary_secondary, palette.secondaryText)

            if (!snapshot.isRegistered) {
                views.setTextViewText(R.id.tv_summary_label, context.getString(R.string.widget_daily_summary_title))
                views.setTextViewText(R.id.tv_summary_primary_value, "–")
                views.setTextViewText(R.id.tv_summary_primary_suffix, "")
                views.setTextViewText(R.id.tv_summary_secondary, context.getString(R.string.widget_no_entries))
                views.setViewVisibility(R.id.pb_summary_progress, View.GONE)
                views.setViewVisibility(R.id.summary_actions_row, View.GONE)
                if (expanded) {
                    views.setViewVisibility(R.id.tv_summary_chart_title, View.GONE)
                    views.setViewVisibility(R.id.img_summary_chart, View.GONE)
                }
                return views
            }

            if (isSmokeFree) {
                views.setTextViewText(R.id.tv_summary_label, context.getString(R.string.widget_smoke_free_label))
                views.setTextViewText(R.id.tv_summary_primary_value, snapshot.streakDays.toString())
                views.setTextViewText(R.id.tv_summary_primary_suffix, context.getString(R.string.widget_unit_d))
                val lifeText = formatMinutesShort(snapshot.savingsData.totalLifeMinutes, context)
                views.setTextViewText(
                    R.id.tv_summary_secondary,
                    context.getString(R.string.widget_avoided_and_life_format, snapshot.savingsData.totalAvoidedCigarettes, lifeText),
                )
                views.setViewVisibility(R.id.pb_summary_progress, View.VISIBLE)
                WidgetLayoutBinder.applyProgressBar(
                    views = views,
                    progressBarId = R.id.pb_summary_progress,
                    progress = snapshot.whoProgress.nextStageProgress,
                    palette = palette,
                )
            } else {
                views.setTextViewText(R.id.tv_summary_label, context.getString(R.string.widget_daily_summary_title))
                views.setTextViewText(R.id.tv_summary_primary_value, snapshot.todayCount.toString())
                views.setTextViewText(
                    R.id.tv_summary_primary_suffix,
                    if (snapshot.dailyLimit > 0) "/ ${snapshot.dailyLimit}" else "",
                )
                views.setTextViewText(
                    R.id.tv_summary_secondary,
                    context.getString(R.string.widget_today_resisted_count, snapshot.todayResistedCount),
                )
                val progress = if (snapshot.dailyLimit > 0) {
                    (snapshot.todayCount.toFloat() / snapshot.dailyLimit.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                views.setViewVisibility(R.id.pb_summary_progress, if (snapshot.dailyLimit > 0) View.VISIBLE else View.GONE)
                if (snapshot.dailyLimit > 0) {
                    WidgetLayoutBinder.applyProgressBar(
                        views = views,
                        progressBarId = R.id.pb_summary_progress,
                        progress = progress,
                        palette = palette,
                        exceeded = isLimitExceeded,
                    )
                }
            }

            if (expanded) {
                val avgStr = String.format(LocaleHelper.currentLocale(context), "%.1f", snapshot.avg7Days)
                views.setViewVisibility(R.id.tv_summary_chart_title, View.VISIBLE)
                views.setTextViewText(R.id.tv_summary_chart_title, context.getString(R.string.widget_7d_avg_format, avgStr))
                views.setTextColor(R.id.tv_summary_chart_title, palette.secondaryText)
                views.setViewVisibility(R.id.img_summary_chart, View.VISIBLE)
                val chartBitmap = WidgetCanvasRenderer.renderSevenDayChartBitmap(
                    counts = snapshot.last7DaysCounts,
                    dayLabels = snapshot.last7DaysLabels,
                    dailyLimit = if (isSmokeFree) 0 else snapshot.dailyLimit,
                    barColor = palette.chartBar,
                    todayBarColor = palette.chartBarToday,
                    exceededBarColor = palette.limitExceededText,
                    limitLineColor = palette.chartLimitLine,
                    labelColor = palette.secondaryText,
                )
                views.setImageViewBitmap(R.id.img_summary_chart, chartBitmap)
            }

            val showActions = config.dailySummaryShowActions
            views.setViewVisibility(R.id.summary_actions_row, if (showActions) View.VISIBLE else View.GONE)
            if (showActions) {
                CookieShapeDrawable.applyTintedShape(views, R.id.img_summary_resist_bg, config.shapeStyle, palette.resistBg)
                CookieShapeDrawable.applyImageTint(views, R.id.img_summary_resist_icon, palette.resistContent)
                views.setOnClickPendingIntent(
                    R.id.btn_summary_resist,
                    WidgetActionHelper.buildAuthorizedBroadcastPendingIntent(
                        context = context,
                        providerClass = DailySummaryWidgetProvider::class.java,
                        action = ACTION_SUMMARY_RESIST,
                        requestCode = 11000 + widgetId,
                    ),
                )
                views.setViewVisibility(R.id.btn_summary_add, if (isSmokeFree) View.GONE else View.VISIBLE)
                if (!isSmokeFree) {
                    CookieShapeDrawable.applyTintedShape(views, R.id.img_summary_add_bg, config.shapeStyle, palette.accentBg)
                    CookieShapeDrawable.applyImageTint(views, R.id.img_summary_add_icon, palette.accentContent)
                    views.setOnClickPendingIntent(
                        R.id.btn_summary_add,
                        WidgetActionHelper.buildAuthorizedBroadcastPendingIntent(
                            context = context,
                            providerClass = DailySummaryWidgetProvider::class.java,
                            action = ACTION_SUMMARY_ADD,
                            requestCode = 10000 + widgetId,
                        ),
                    )
                }
            }
            return views
        }
    }
}
