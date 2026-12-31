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
class SavingsWidgetProvider : AppWidgetProvider(), KoinComponent {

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
                Log.e(TAG, "Failed to update savings widgets", e)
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
                Log.e(TAG, "Failed to update savings widget on resize", e)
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
        private const val TAG = "SavingsWidgetProvider"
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
                                SizeF(110f, 40f) to compact,
                                SizeF(110f, 108f) to expanded,
                            )
                        )
                    } else {
                        val options = runCatching { appWidgetManager.getAppWidgetOptions(widgetId) }.getOrNull()
                        val minH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110) ?: 110
                        if (minH >= EXPANDED_HEIGHT_THRESHOLD_DP) expanded else compact
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to update Savings widgets", e)
            }
        }

        fun buildPreviewRemoteViews(
            context: Context,
            snapshot: WidgetDataSnapshot,
            config: EffectiveWidgetConfig,
            palette: WidgetResolvedPalette,
        ): RemoteViews {
            val localizedContext = LocaleHelper.localizedContext(context)
            return buildViews(localizedContext, snapshot, config, palette, widgetId = 0, expanded = true)
        }

        private fun buildViews(
            context: Context,
            snapshot: WidgetDataSnapshot,
            config: EffectiveWidgetConfig,
            palette: WidgetResolvedPalette,
            widgetId: Int,
            expanded: Boolean,
        ): RemoteViews {
            val layoutId = if (expanded) R.layout.widget_savings_expanded else R.layout.widget_savings_compact
            val views = RemoteViews(context.packageName, layoutId)
            WidgetLayoutBinder.applyBackground(views, R.id.widget_bg_image, palette)

            CookieShapeDrawable.applyTintedShape(views, R.id.img_savings_shape_bg, config.shapeStyle, palette.resistBg)
            CookieShapeDrawable.applyImageTint(views, R.id.img_savings_icon, palette.resistContent)

            val openSavingsPi = WidgetActionHelper.buildLaunchAppPendingIntent(
                context = context,
                launchAction = WidgetLaunchAction.OPEN_SAVINGS,
                requestCode = 12000 + widgetId,
            )
            views.setOnClickPendingIntent(R.id.widget_savings_container, openSavingsPi)

            views.setTextColor(R.id.tv_savings_amount, palette.primaryText)
            views.setTextColor(R.id.tv_savings_subtitle, palette.secondaryText)
            if (expanded) {
                views.setTextColor(R.id.tv_savings_label, palette.secondaryText)
            }

            if (!snapshot.isRegistered) {
                views.setTextViewText(R.id.tv_savings_amount, "–")
                views.setTextViewText(R.id.tv_savings_subtitle, context.getString(R.string.widget_no_entries))
                if (expanded) views.setViewVisibility(R.id.savings_goal_section, View.GONE)
                return views
            }

            val money = WidgetLayoutBinder.formatMoney(
                amount = snapshot.savingsData.totalMoneySaved,
                symbol = snapshot.currencySymbol,
                locale = LocaleHelper.currentLocale(context),
            )
            views.setTextViewText(R.id.tv_savings_amount, money)

            val avoided = snapshot.savingsData.totalAvoidedCigarettes
            val subtitle = if (expanded) {
                val life = formatMinutesShort(snapshot.savingsData.totalLifeMinutes, context)
                context.getString(R.string.widget_avoided_and_life_format, avoided, life)
            } else {
                context.getString(R.string.widget_avoided_short_format, avoided)
            }
            views.setTextViewText(R.id.tv_savings_subtitle, subtitle)

            if (expanded) {
                val hasGoal = snapshot.savingsGoalAmount > 0f && config.savingsShowGoal
                views.setViewVisibility(R.id.savings_goal_section, if (hasGoal) View.VISIBLE else View.GONE)
                if (hasGoal) {
                    val percent = (snapshot.savingsGoalProgress * 100f).roundToInt().coerceIn(0, 100)
                    val title = snapshot.savingsGoalTitle.ifBlank { context.getString(R.string.widget_savings_goal_default) }
                    views.setTextViewText(R.id.tv_savings_goal_title, title)
                    views.setTextColor(R.id.tv_savings_goal_title, palette.secondaryText)
                    views.setTextViewText(R.id.tv_savings_goal_percent, "$percent%")
                    views.setTextColor(R.id.tv_savings_goal_percent, palette.resistContent)
                    WidgetLayoutBinder.applyProgressBar(
                        views = views,
                        progressBarId = R.id.pb_savings_goal_progress,
                        progress = snapshot.savingsGoalProgress,
                        palette = palette,
                    )
                }
            }
            return views
        }
    }
}
