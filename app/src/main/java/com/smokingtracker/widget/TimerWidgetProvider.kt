package com.smokingtracker.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.text.format.DateFormat
import android.util.Log
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.Keep
import com.smokingtracker.AchievementsCoordinator
import com.smokingtracker.R
import com.smokingtracker.SmokeFreeTimerFormatter
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WidgetPreferences
import com.smokingtracker.data.preferences.WidgetTimerSecondaryMetric
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.di.ApplicationScopeQualifier
import com.smokingtracker.di.MainDispatcherQualifier
import com.smokingtracker.domain.statistics.PacingCalculator
import com.smokingtracker.domain.statistics.PacingState
import com.smokingtracker.notification.BootReceiver
import com.smokingtracker.notification.OngoingNotificationManager
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.util.LocaleHelper
import com.smokingtracker.util.LocalizedDateTimeFormatter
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
                    get<com.smokingtracker.data.preferences.NotificationPreferences>().ongoingNotificationEnabled.first()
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
        private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
        private const val COMPACT_WIDTH_THRESHOLD_DP = 175
        private const val EXPANDED_HEIGHT_THRESHOLD_DP = 100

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
                var nextDayRolloverMillis: Long? = null
                var anyWidgetUsesPacing = false

                if (snapshot.referenceTimestamp != null) {
                    val elapsedMs = (snapshot.nowMillis - snapshot.referenceTimestamp).coerceAtLeast(0L)
                    val days = elapsedMs / DAY_MILLIS
                    nextDayRolloverMillis = snapshot.referenceTimestamp + (days + 1L) * DAY_MILLIS
                }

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

                    val compact = buildCompactViews(localizedContext, snapshot, config, palette, nowElapsedRealtime, widgetId)
                    val standard = buildStandardViews(localizedContext, snapshot, config, palette, nowElapsedRealtime, widgetId)
                    val expanded = buildExpandedViews(localizedContext, snapshot, config, palette, nowElapsedRealtime, widgetId)

                    val finalViews = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        RemoteViews(
                            mapOf(
                                SizeF(140f, 40f) to compact,
                                SizeF(210f, 40f) to standard,
                                SizeF(240f, 108f) to expanded,
                            )
                        )
                    } else {
                        val options = runCatching { appWidgetManager.getAppWidgetOptions(widgetId) }.getOrNull()
                        val minW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 210) ?: 210
                        val minH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 60) ?: 60
                        when {
                            minH >= EXPANDED_HEIGHT_THRESHOLD_DP -> expanded
                            minW < COMPACT_WIDTH_THRESHOLD_DP -> compact
                            else -> standard
                        }
                    }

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
        ): RemoteViews {
            val localizedContext = LocaleHelper.localizedContext(context)
            return buildStandardViews(
                context = localizedContext,
                snapshot = snapshot,
                config = config,
                palette = palette,
                nowElapsedRealtime = SystemClock.elapsedRealtime(),
                widgetId = 0,
            )
        }

        private fun bindTimerText(
            context: Context,
            views: RemoteViews,
            snapshot: WidgetDataSnapshot,
            config: EffectiveWidgetConfig,
            palette: WidgetResolvedPalette,
            nowElapsedRealtime: Long,
        ) {
            views.setTextColor(R.id.tv_widget_timer, palette.primaryText)
            views.setTextColor(R.id.tv_widget_timer_compact, palette.primaryText)

            if (!snapshot.isRegistered || snapshot.referenceTimestamp == null) {
                views.setChronometer(R.id.tv_widget_timer, nowElapsedRealtime, null, false)
                views.setViewVisibility(R.id.tv_widget_timer, View.GONE)
                views.setViewVisibility(R.id.tv_widget_timer_compact, View.VISIBLE)
                views.setTextViewText(R.id.tv_widget_timer_compact, context.getString(R.string.widget_no_entries))
                return
            }

            val elapsedMs = (snapshot.nowMillis - snapshot.referenceTimestamp).coerceAtLeast(0L)
            val days = elapsedMs / DAY_MILLIS

            if (days > 0L && !config.timerShowSeconds) {
                views.setChronometer(R.id.tv_widget_timer, nowElapsedRealtime, null, false)
                views.setViewVisibility(R.id.tv_widget_timer, View.GONE)
                views.setViewVisibility(R.id.tv_widget_timer_compact, View.VISIBLE)
                views.setTextViewText(
                    R.id.tv_widget_timer_compact,
                    WidgetLayoutBinder.formatCompactElapsed(context, elapsedMs),
                )
            } else {
                views.setViewVisibility(R.id.tv_widget_timer, View.VISIBLE)
                views.setViewVisibility(R.id.tv_widget_timer_compact, View.GONE)
                if (days > 0L) {
                    val unitD = context.getString(R.string.widget_unit_d)
                    val remainderMs = elapsedMs % DAY_MILLIS
                    views.setChronometer(
                        R.id.tv_widget_timer,
                        nowElapsedRealtime - remainderMs,
                        "${days}${unitD} %s",
                        true,
                    )
                } else {
                    views.setChronometer(
                        R.id.tv_widget_timer,
                        nowElapsedRealtime - elapsedMs,
                        null,
                        true,
                    )
                }
            }
        }

        private fun resolveSecondaryLine(
            context: Context,
            snapshot: WidgetDataSnapshot,
            config: EffectiveWidgetConfig,
            palette: WidgetResolvedPalette,
        ): Pair<String, Int> {
            val isSmokeFree = snapshot.isSmokeFreeMode
            val isLimitExceeded = !isSmokeFree && snapshot.dailyLimit > 0 && snapshot.todayCount > snapshot.dailyLimit
            val defaultAccent = if (isSmokeFree) palette.resistContent else palette.accentContent
            return when (config.timerSecondaryMetric) {
                WidgetTimerSecondaryMetric.SAVINGS -> {
                    val money = WidgetLayoutBinder.formatMoney(
                        amount = snapshot.savingsData.totalMoneySaved,
                        symbol = snapshot.currencySymbol,
                        locale = LocaleHelper.currentLocale(context),
                    )
                    context.getString(R.string.widget_saved_short_format, money) to palette.resistContent
                }
                WidgetTimerSecondaryMetric.NEXT_MILESTONE -> {
                    val nextWho = snapshot.whoProgress.nextMilestone
                    if (nextWho == null) {
                        defaultSecondaryCount(context, snapshot) to (if (isLimitExceeded) palette.limitExceededText else defaultAccent)
                    } else if (snapshot.whoProgress.allCompleted) {
                        context.getString(R.string.widget_health_all_done_short) to palette.resistContent
                    } else {
                        val rem = formatMinutesShort(snapshot.whoProgress.remainingMinutes, context)
                        context.getString(R.string.widget_health_next_short_format, rem) to palette.resistContent
                    }
                }
                WidgetTimerSecondaryMetric.NEXT_PACING -> {
                    val locale = LocaleHelper.currentLocale(context)
                    val is24Hour = DateFormat.is24HourFormat(context)
                    when (val state = snapshot.pacingState) {
                        is PacingState.Waiting -> {
                            val timeStr = LocalizedDateTimeFormatter.formatTime(state.nextAllowedMillis, locale, is24Hour)
                            val text = if (state.isExtended) {
                                val extStr = SmokeFreeTimerFormatter.formatRemaining(state.extensionMillis, context, locale)
                                    ?: context.getString(R.string.minutes_format_min, 1)
                                context.getString(R.string.pacing_notif_next_at_extended, timeStr, extStr)
                            } else {
                                context.getString(R.string.pacing_notif_next_at, timeStr)
                            }
                            text to palette.accentContent
                        }
                        is PacingState.Ready -> context.getString(R.string.pacing_notif_ready) to palette.resistContent
                        is PacingState.DayComplete -> {
                            val wakeStr = LocalizedDateTimeFormatter.formatTime(state.nextWakeMillis, locale, is24Hour)
                            context.getString(R.string.pacing_notif_next_at, wakeStr) to palette.secondaryText
                        }
                        is PacingState.OutsideWakingHours -> {
                            val wakeStr = LocalizedDateTimeFormatter.formatTime(state.nextWakeMillis, locale, is24Hour)
                            context.getString(R.string.pacing_notif_outside_hours, wakeStr) to palette.secondaryText
                        }
                        is PacingState.LimitReached, PacingState.Disabled -> {
                            defaultSecondaryCount(context, snapshot) to (if (isLimitExceeded) palette.limitExceededText else defaultAccent)
                        }
                    }
                }
                WidgetTimerSecondaryMetric.TODAY_COUNT -> {
                    defaultSecondaryCount(context, snapshot) to (if (isLimitExceeded) palette.limitExceededText else defaultAccent)
                }
            }
        }

        private fun defaultSecondaryCount(context: Context, snapshot: WidgetDataSnapshot): String {
            return if (snapshot.isSmokeFreeMode) {
                context.getString(R.string.widget_today_resisted_count, snapshot.todayResistedCount)
            } else {
                val base = if (snapshot.dailyLimit > 0) {
                    context.getString(R.string.widget_today_limit_format, snapshot.todayCount, snapshot.dailyLimit)
                } else {
                    context.getString(R.string.widget_today_count, snapshot.todayCount)
                }
                if (snapshot.todayResistedCount > 0) {
                    base + context.getString(R.string.notification_content_resisted_count, snapshot.todayResistedCount)
                } else {
                    base
                }
            }
        }

        private fun buildCompactViews(
            context: Context,
            snapshot: WidgetDataSnapshot,
            config: EffectiveWidgetConfig,
            palette: WidgetResolvedPalette,
            nowElapsedRealtime: Long,
            widgetId: Int,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_timer_compact)
            WidgetLayoutBinder.applyBackground(views, R.id.widget_bg_image, palette)

            val label = context.getString(
                if (snapshot.isSmokeFreeMode) R.string.widget_smoke_free_label else R.string.widget_last_smoke
            )
            views.setTextViewText(R.id.tv_widget_label, label)
            views.setTextColor(R.id.tv_widget_label, palette.secondaryText)
            bindTimerText(context, views, snapshot, config, palette, nowElapsedRealtime)

            val appPi = WidgetActionHelper.buildLaunchAppPendingIntent(context, requestCode = 100 + widgetId)
            views.setOnClickPendingIntent(R.id.widget_timer_main_container, appPi)
            views.setOnClickPendingIntent(R.id.widget_timer_left_section, appPi)

            if (!snapshot.isRegistered) {
                views.setViewVisibility(R.id.btn_widget_primary_action, View.GONE)
                return views
            }
            views.setViewVisibility(R.id.btn_widget_primary_action, View.VISIBLE)
            val isSmokeFree = snapshot.isSmokeFreeMode
            CookieShapeDrawable.applyTintedShape(
                views = views,
                viewId = R.id.img_cookie_bg,
                style = config.shapeStyle,
                tintColor = if (isSmokeFree) palette.resistBg else palette.accentBg,
            )
            views.setImageViewResource(
                R.id.img_primary_action_icon,
                if (isSmokeFree) R.drawable.ic_shield else R.drawable.ic_cigarettebase,
            )
            CookieShapeDrawable.applyImageTint(
                views,
                R.id.img_primary_action_icon,
                if (isSmokeFree) palette.resistContent else palette.accentContent,
            )
            val actionPi = WidgetActionHelper.buildAuthorizedBroadcastPendingIntent(
                context = context,
                providerClass = TimerWidgetProvider::class.java,
                action = if (isSmokeFree) ACTION_RESIST_TIMER else ACTION_QUICK_ADD_TIMER,
                requestCode = if (isSmokeFree) 2000 + widgetId else 1000 + widgetId,
            )
            views.setOnClickPendingIntent(R.id.btn_widget_primary_action, actionPi)
            return views
        }

        private fun buildStandardViews(
            context: Context,
            snapshot: WidgetDataSnapshot,
            config: EffectiveWidgetConfig,
            palette: WidgetResolvedPalette,
            nowElapsedRealtime: Long,
            widgetId: Int,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_timer)
            WidgetLayoutBinder.applyBackground(views, R.id.widget_bg_image, palette)

            val label = context.getString(
                if (snapshot.isSmokeFreeMode) R.string.widget_smoke_free_label else R.string.widget_last_smoke
            )
            views.setTextViewText(R.id.tv_widget_label, label)
            views.setTextColor(R.id.tv_widget_label, palette.secondaryText)
            bindTimerText(context, views, snapshot, config, palette, nowElapsedRealtime)

            val appPi = WidgetActionHelper.buildLaunchAppPendingIntent(context, requestCode = 100 + widgetId)
            views.setOnClickPendingIntent(R.id.widget_timer_main_container, appPi)
            views.setOnClickPendingIntent(R.id.widget_timer_left_section, appPi)

            if (!snapshot.isRegistered) {
                views.setViewVisibility(R.id.btn_widget_resist, View.GONE)
                views.setViewVisibility(R.id.btn_widget_quick_add, View.GONE)
                views.setViewVisibility(R.id.btn_widget_pause, View.GONE)
                views.setViewVisibility(R.id.tv_widget_today_count, View.GONE)
                return views
            }

            val (secondaryText, secondaryColor) = resolveSecondaryLine(context, snapshot, config, palette)
            views.setViewVisibility(R.id.tv_widget_today_count, View.VISIBLE)
            views.setTextViewText(R.id.tv_widget_today_count, secondaryText)
            views.setTextColor(R.id.tv_widget_today_count, secondaryColor)

            val isSmokeFree = snapshot.isSmokeFreeMode
            val showResist = isSmokeFree || config.showResistButton
            val showAdd = !isSmokeFree
            val showPause = isSmokeFree

            views.setViewVisibility(R.id.btn_widget_resist, if (showResist) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.btn_widget_quick_add, if (showAdd) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.btn_widget_pause, if (showPause) View.VISIBLE else View.GONE)

            if (showResist) {
                CookieShapeDrawable.applyTintedShape(views, R.id.img_cookie_bg_resist, config.shapeStyle, palette.resistBg)
                CookieShapeDrawable.applyImageTint(views, R.id.img_widget_resist_icon, palette.resistContent)
                views.setOnClickPendingIntent(
                    R.id.btn_widget_resist,
                    WidgetActionHelper.buildAuthorizedBroadcastPendingIntent(
                        context = context,
                        providerClass = TimerWidgetProvider::class.java,
                        action = ACTION_RESIST_TIMER,
                        requestCode = 2000 + widgetId,
                    ),
                )
            }
            if (showAdd) {
                CookieShapeDrawable.applyTintedShape(views, R.id.img_cookie_bg, config.shapeStyle, palette.accentBg)
                CookieShapeDrawable.applyImageTint(views, R.id.img_widget_add_icon, palette.accentContent)
                views.setOnClickPendingIntent(
                    R.id.btn_widget_quick_add,
                    WidgetActionHelper.buildAuthorizedBroadcastPendingIntent(
                        context = context,
                        providerClass = TimerWidgetProvider::class.java,
                        action = ACTION_QUICK_ADD_TIMER,
                        requestCode = 1000 + widgetId,
                    ),
                )
            }
            if (showPause) {
                CookieShapeDrawable.applyTintedShape(views, R.id.img_cookie_bg_pause, config.shapeStyle, palette.secondaryActionBg)
                CookieShapeDrawable.applyImageTint(views, R.id.img_widget_pause_icon, palette.secondaryActionContent)
                views.setOnClickPendingIntent(
                    R.id.btn_widget_pause,
                    WidgetActionHelper.buildLaunchAppPendingIntent(
                        context = context,
                        launchAction = WidgetLaunchAction.OPEN_MINDFUL_PAUSE,
                        requestCode = 3000 + widgetId,
                    ),
                )
            }
            return views
        }

        private fun buildExpandedViews(
            context: Context,
            snapshot: WidgetDataSnapshot,
            config: EffectiveWidgetConfig,
            palette: WidgetResolvedPalette,
            nowElapsedRealtime: Long,
            widgetId: Int,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_timer_expanded)
            WidgetLayoutBinder.applyBackground(views, R.id.widget_bg_image, palette)

            val label = context.getString(
                if (snapshot.isSmokeFreeMode) R.string.widget_smoke_free_label else R.string.widget_last_smoke
            )
            views.setTextViewText(R.id.tv_widget_label, label)
            views.setTextColor(R.id.tv_widget_label, palette.secondaryText)
            bindTimerText(context, views, snapshot, config, palette, nowElapsedRealtime)

            val appPi = WidgetActionHelper.buildLaunchAppPendingIntent(context, requestCode = 100 + widgetId)
            views.setOnClickPendingIntent(R.id.widget_timer_main_container, appPi)
            views.setOnClickPendingIntent(R.id.widget_timer_left_section, appPi)

            if (!snapshot.isRegistered) {
                views.setViewVisibility(R.id.btn_widget_pause, View.GONE)
                views.setViewVisibility(R.id.btn_widget_resist, View.GONE)
                views.setViewVisibility(R.id.btn_widget_quick_add, View.GONE)
                views.setViewVisibility(R.id.pb_widget_progress, View.GONE)
                views.setViewVisibility(R.id.tv_widget_progress_label, View.GONE)
                views.setViewVisibility(R.id.tv_widget_today_count, View.GONE)
                return views
            }

            val isSmokeFree = snapshot.isSmokeFreeMode
            val isLimitExceeded = !isSmokeFree && snapshot.dailyLimit > 0 && snapshot.todayCount > snapshot.dailyLimit

            val badgeText = if (isSmokeFree) {
                context.getString(R.string.widget_today_resisted_count, snapshot.todayResistedCount)
            } else if (snapshot.dailyLimit > 0) {
                "${snapshot.todayCount} / ${snapshot.dailyLimit}"
            } else {
                context.getString(R.string.widget_today_count, snapshot.todayCount)
            }
            views.setViewVisibility(R.id.tv_widget_today_count, View.VISIBLE)
            views.setTextViewText(R.id.tv_widget_today_count, badgeText)
            views.setTextColor(
                R.id.tv_widget_today_count,
                when {
                    isLimitExceeded -> palette.limitExceededText
                    isSmokeFree -> palette.resistContent
                    else -> palette.accentContent
                },
            )

            val progress: Float
            val progressLabel: String
            if (isSmokeFree || snapshot.dailyLimit <= 0) {
                val who = snapshot.whoProgress
                progress = who.nextStageProgress
                progressLabel = if (who.allCompleted) {
                    context.getString(R.string.stats_detail_who_all_complete)
                } else if (who.nextMilestone != null) {
                    val rem = formatMinutesShort(who.remainingMinutes, context)
                    "${context.getString(who.nextMilestone.labelResId)} • ${context.getString(R.string.stats_detail_who_remaining, rem)}"
                } else {
                    context.getString(R.string.widget_health_title)
                }
            } else {
                progress = (snapshot.todayCount.toFloat() / snapshot.dailyLimit.toFloat()).coerceIn(0f, 1f)
                progressLabel = context.getString(R.string.widget_today_limit_format, snapshot.todayCount, snapshot.dailyLimit)
            }
            views.setViewVisibility(R.id.tv_widget_progress_label, View.VISIBLE)
            views.setTextViewText(R.id.tv_widget_progress_label, progressLabel)
            views.setTextColor(R.id.tv_widget_progress_label, palette.secondaryText)
            views.setViewVisibility(R.id.pb_widget_progress, View.VISIBLE)
            WidgetLayoutBinder.applyProgressBar(
                views = views,
                progressBarId = R.id.pb_widget_progress,
                progress = progress,
                palette = palette,
                exceeded = isLimitExceeded,
            )

            CookieShapeDrawable.applyTintedShape(views, R.id.img_cookie_bg_pause, config.shapeStyle, palette.secondaryActionBg)
            CookieShapeDrawable.applyImageTint(views, R.id.img_widget_pause_icon, palette.secondaryActionContent)
            views.setOnClickPendingIntent(
                R.id.btn_widget_pause,
                WidgetActionHelper.buildLaunchAppPendingIntent(
                    context = context,
                    launchAction = WidgetLaunchAction.OPEN_MINDFUL_PAUSE,
                    requestCode = 3000 + widgetId,
                ),
            )

            val showResist = isSmokeFree || config.showResistButton
            views.setViewVisibility(R.id.btn_widget_resist, if (showResist) View.VISIBLE else View.GONE)
            if (showResist) {
                CookieShapeDrawable.applyTintedPill(views, R.id.img_cookie_bg_resist, palette.resistBg)
                CookieShapeDrawable.applyImageTint(views, R.id.img_widget_resist_icon, palette.resistContent)
                views.setTextColor(R.id.tv_widget_resist_label, palette.resistContent)
                views.setOnClickPendingIntent(
                    R.id.btn_widget_resist,
                    WidgetActionHelper.buildAuthorizedBroadcastPendingIntent(
                        context = context,
                        providerClass = TimerWidgetProvider::class.java,
                        action = ACTION_RESIST_TIMER,
                        requestCode = 2000 + widgetId,
                    ),
                )
            }

            views.setViewVisibility(R.id.btn_widget_quick_add, if (!isSmokeFree) View.VISIBLE else View.GONE)
            if (!isSmokeFree) {
                CookieShapeDrawable.applyTintedPill(views, R.id.img_cookie_bg, palette.accentBg)
                CookieShapeDrawable.applyImageTint(views, R.id.img_widget_add_icon, palette.accentContent)
                views.setTextColor(R.id.tv_widget_add_label, palette.accentContent)
                views.setOnClickPendingIntent(
                    R.id.btn_widget_quick_add,
                    WidgetActionHelper.buildAuthorizedBroadcastPendingIntent(
                        context = context,
                        providerClass = TimerWidgetProvider::class.java,
                        action = ACTION_QUICK_ADD_TIMER,
                        requestCode = 1000 + widgetId,
                    ),
                )
            }

            return views
        }
    }
}
