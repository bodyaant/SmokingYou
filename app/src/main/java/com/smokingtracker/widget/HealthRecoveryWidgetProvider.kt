package com.smokingtracker.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.Keep
import com.smokingtracker.R
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WidgetPreferences
import com.smokingtracker.di.ApplicationScopeQualifier
import com.smokingtracker.notification.BootReceiver
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.util.LocaleHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import kotlin.math.roundToInt

@Keep
class HealthRecoveryWidgetProvider : AppWidgetProvider(), KoinComponent {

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
                Log.e(TAG, "Failed to update health recovery widgets", e)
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
                Log.e(TAG, "Failed to update health widget on resize", e)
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

    companion object : KoinComponent {
        private const val TAG = "HealthRecoveryWidget"
        private const val BROADCAST_TIMEOUT_MS = 9_000L
        private const val EXPANDED_HEIGHT_THRESHOLD_DP = 100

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
                    val expanded = buildViews(localizedContext, snapshot, config, palette, widgetId, expanded = true)

                    val views = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        RemoteViews(
                            mapOf(
                                SizeF(140f, 40f) to compact,
                                SizeF(140f, 108f) to expanded,
                            )
                        )
                    } else {
                        val options = runCatching { appWidgetManager.getAppWidgetOptions(widgetId) }.getOrNull()
                        val minH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 60) ?: 60
                        if (minH >= EXPANDED_HEIGHT_THRESHOLD_DP) expanded else compact
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to update HealthRecovery widgets", e)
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
            val layoutId = if (expanded) R.layout.widget_health_expanded else R.layout.widget_health_compact
            val views = RemoteViews(context.packageName, layoutId)
            WidgetLayoutBinder.applyBackground(views, R.id.widget_bg_image, palette)

            CookieShapeDrawable.applyTintedShape(views, R.id.img_health_shape_bg, config.shapeStyle, palette.resistBg)
            CookieShapeDrawable.applyImageTint(views, R.id.img_health_icon, palette.resistContent)

            val openHealthPi = WidgetActionHelper.buildLaunchAppPendingIntent(
                context = context,
                launchAction = WidgetLaunchAction.OPEN_WHO_RECOVERY,
                requestCode = 13000 + widgetId,
            )
            views.setOnClickPendingIntent(R.id.widget_health_container, openHealthPi)

            views.setTextColor(R.id.tv_health_milestone, palette.primaryText)
            views.setTextColor(R.id.tv_health_remaining, palette.secondaryText)
            views.setTextColor(R.id.tv_health_percent, palette.resistContent)
            if (expanded) {
                views.setTextColor(R.id.tv_health_stage_badge, palette.secondaryText)
            }

            val who = snapshot.whoProgress
            if (!snapshot.isRegistered || who.nextMilestone == null) {
                views.setTextViewText(R.id.tv_health_milestone, context.getString(R.string.widget_health_title))
                views.setTextViewText(R.id.tv_health_remaining, context.getString(R.string.widget_no_entries))
                views.setTextViewText(R.id.tv_health_percent, "0%")
                if (expanded) {
                    views.setTextViewText(R.id.tv_health_stage_badge, "0 / ${who.totalCount}")
                }
                views.setViewVisibility(R.id.pb_health_progress, View.GONE)
                return views
            }

            val stagePercent = (who.nextStageProgress * 100f).roundToInt().coerceIn(0, 100)
            views.setTextViewText(R.id.tv_health_percent, "$stagePercent%")
            if (expanded) {
                views.setTextViewText(R.id.tv_health_stage_badge, "${who.completedCount} / ${who.totalCount}")
            }

            if (who.allCompleted) {
                views.setTextViewText(R.id.tv_health_milestone, context.getString(R.string.stats_detail_who_all_complete))
                views.setTextViewText(R.id.tv_health_remaining, "${who.completedCount} / ${who.totalCount}")
            } else {
                val rem = formatMinutesShort(who.remainingMinutes, context)
                val remainingLabel = context.getString(R.string.stats_detail_who_remaining, rem)
                views.setTextViewText(R.id.tv_health_milestone, context.getString(who.nextMilestone.labelResId))
                views.setTextViewText(
                    R.id.tv_health_remaining,
                    if (expanded) remainingLabel else "$remainingLabel • ${who.completedCount}/${who.totalCount}",
                )
            }

            views.setViewVisibility(R.id.pb_health_progress, View.VISIBLE)
            WidgetLayoutBinder.applyProgressBar(
                views = views,
                progressBarId = R.id.pb_health_progress,
                progress = who.nextStageProgress,
                palette = palette,
            )
            return views
        }
    }
}
