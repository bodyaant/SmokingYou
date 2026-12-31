package com.smokingtracker.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.smokingtracker.R
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.util.LocaleHelper

internal object TimerWidgetViewsBuilder {
    private const val REQUEST_CODE_LAUNCH_APP_BASE = 100
    private const val REQUEST_CODE_QUICK_ADD_BASE = 1000
    private const val REQUEST_CODE_RESIST_BASE = 2000
    private const val REQUEST_CODE_PAUSE_BASE = 3000

    private val COMPACT_SIZE = SizeF(140f, 40f)
    private val STANDARD_SIZE = SizeF(210f, 40f)
    private val EXPANDED_SIZE = SizeF(240f, 108f)

    fun buildResponsiveViews(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int,
        snapshot: WidgetDataSnapshot,
        config: EffectiveWidgetConfig,
        palette: WidgetResolvedPalette,
        nowElapsedRealtime: Long,
    ): RemoteViews {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return RemoteViews(
                mapOf(
                    COMPACT_SIZE to buildCompactViews(context, snapshot, config, palette, nowElapsedRealtime, widgetId),
                    STANDARD_SIZE to buildStandardViews(context, snapshot, config, palette, nowElapsedRealtime, widgetId),
                    EXPANDED_SIZE to buildExpandedViews(context, snapshot, config, palette, nowElapsedRealtime, widgetId),
                ),
            )
        }

        val options = runCatching { appWidgetManager.getAppWidgetOptions(widgetId) }.getOrNull()
        val minWidthDp = options?.getInt(
            AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
            TimerWidgetFormatter.DEFAULT_MIN_WIDTH_DP,
        ) ?: TimerWidgetFormatter.DEFAULT_MIN_WIDTH_DP
        val minHeightDp = options?.getInt(
            AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,
            TimerWidgetFormatter.DEFAULT_MIN_HEIGHT_DP,
        ) ?: TimerWidgetFormatter.DEFAULT_MIN_HEIGHT_DP

        return when (TimerWidgetFormatter.selectLayoutVariant(minWidthDp, minHeightDp)) {
            TimerWidgetLayoutVariant.EXPANDED ->
                buildExpandedViews(context, snapshot, config, palette, nowElapsedRealtime, widgetId)
            TimerWidgetLayoutVariant.COMPACT ->
                buildCompactViews(context, snapshot, config, palette, nowElapsedRealtime, widgetId)
            TimerWidgetLayoutVariant.STANDARD ->
                buildStandardViews(context, snapshot, config, palette, nowElapsedRealtime, widgetId)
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

    fun buildCompactViews(
        context: Context,
        snapshot: WidgetDataSnapshot,
        config: EffectiveWidgetConfig,
        palette: WidgetResolvedPalette,
        nowElapsedRealtime: Long,
        widgetId: Int,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_timer_compact)
        bindCommonHeader(context, views, snapshot, config, palette, nowElapsedRealtime, widgetId)

        val actions = TimerWidgetFormatter.resolveActionsSpec(
            isRegistered = snapshot.isRegistered,
            isSmokeFreeMode = snapshot.isSmokeFreeMode,
            showResistButton = config.showResistButton,
        )
        if (actions.compactPrimaryAction == CompactPrimaryAction.NONE) {
            views.setViewVisibility(R.id.btn_widget_primary_action, View.GONE)
            return views
        }

        val isResist = actions.compactPrimaryAction == CompactPrimaryAction.RESIST
        views.setViewVisibility(R.id.btn_widget_primary_action, View.VISIBLE)
        CookieShapeDrawable.applyTintedShape(
            views = views,
            viewId = R.id.img_cookie_bg,
            style = config.shapeStyle,
            tintColor = if (isResist) palette.resistBg else palette.accentBg,
        )
        views.setImageViewResource(
            R.id.img_primary_action_icon,
            if (isResist) R.drawable.ic_shield else R.drawable.ic_cigarettebase,
        )
        CookieShapeDrawable.applyImageTint(
            views,
            R.id.img_primary_action_icon,
            if (isResist) palette.resistContent else palette.accentContent,
        )
        val actionPi = if (isResist) {
            buildResistPendingIntent(context, widgetId)
        } else {
            buildQuickAddPendingIntent(context, widgetId)
        }
        views.setOnClickPendingIntent(R.id.btn_widget_primary_action, actionPi)
        return views
    }

    fun buildStandardViews(
        context: Context,
        snapshot: WidgetDataSnapshot,
        config: EffectiveWidgetConfig,
        palette: WidgetResolvedPalette,
        nowElapsedRealtime: Long,
        widgetId: Int,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_timer)
        bindCommonHeader(context, views, snapshot, config, palette, nowElapsedRealtime, widgetId)

        if (!snapshot.isRegistered) {
            views.setViewVisibility(R.id.btn_widget_resist, View.GONE)
            views.setViewVisibility(R.id.btn_widget_quick_add, View.GONE)
            views.setViewVisibility(R.id.btn_widget_pause, View.GONE)
            views.setViewVisibility(R.id.tv_widget_today_count, View.GONE)
            return views
        }

        val secondarySpec = TimerWidgetFormatter.resolveSecondaryLineSpec(snapshot, config.timerSecondaryMetric)
        views.setViewVisibility(R.id.tv_widget_today_count, View.VISIBLE)
        views.setTextViewText(R.id.tv_widget_today_count, TimerWidgetFormatter.formatSecondaryLine(context, secondarySpec))
        views.setTextColor(R.id.tv_widget_today_count, TimerWidgetFormatter.resolveToneColor(secondarySpec.tone, palette))

        val actions = TimerWidgetFormatter.resolveActionsSpec(
            isRegistered = true,
            isSmokeFreeMode = snapshot.isSmokeFreeMode,
            showResistButton = config.showResistButton,
        )
        views.setViewVisibility(R.id.btn_widget_resist, if (actions.showStandardResist) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.btn_widget_quick_add, if (actions.showStandardAdd) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.btn_widget_pause, if (actions.showStandardPause) View.VISIBLE else View.GONE)

        if (actions.showStandardResist) {
            CookieShapeDrawable.applyTintedShape(views, R.id.img_cookie_bg_resist, config.shapeStyle, palette.resistBg)
            CookieShapeDrawable.applyImageTint(views, R.id.img_widget_resist_icon, palette.resistContent)
            views.setOnClickPendingIntent(R.id.btn_widget_resist, buildResistPendingIntent(context, widgetId))
        }
        if (actions.showStandardAdd) {
            CookieShapeDrawable.applyTintedShape(views, R.id.img_cookie_bg, config.shapeStyle, palette.accentBg)
            CookieShapeDrawable.applyImageTint(views, R.id.img_widget_add_icon, palette.accentContent)
            views.setOnClickPendingIntent(R.id.btn_widget_quick_add, buildQuickAddPendingIntent(context, widgetId))
        }
        if (actions.showStandardPause) {
            CookieShapeDrawable.applyTintedShape(views, R.id.img_cookie_bg_pause, config.shapeStyle, palette.secondaryActionBg)
            CookieShapeDrawable.applyImageTint(views, R.id.img_widget_pause_icon, palette.secondaryActionContent)
            views.setOnClickPendingIntent(R.id.btn_widget_pause, buildPausePendingIntent(context, widgetId))
        }
        return views
    }

    fun buildExpandedViews(
        context: Context,
        snapshot: WidgetDataSnapshot,
        config: EffectiveWidgetConfig,
        palette: WidgetResolvedPalette,
        nowElapsedRealtime: Long,
        widgetId: Int,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_timer_expanded)
        bindCommonHeader(context, views, snapshot, config, palette, nowElapsedRealtime, widgetId)

        if (!snapshot.isRegistered) {
            views.setViewVisibility(R.id.btn_widget_pause, View.GONE)
            views.setViewVisibility(R.id.btn_widget_resist, View.GONE)
            views.setViewVisibility(R.id.btn_widget_quick_add, View.GONE)
            views.setViewVisibility(R.id.pb_widget_progress, View.GONE)
            views.setViewVisibility(R.id.tv_widget_progress_label, View.GONE)
            views.setViewVisibility(R.id.tv_widget_today_count, View.GONE)
            return views
        }

        val badgeSpec = TimerWidgetFormatter.resolveExpandedBadgeSpec(snapshot)
        views.setViewVisibility(R.id.tv_widget_today_count, View.VISIBLE)
        views.setTextViewText(R.id.tv_widget_today_count, TimerWidgetFormatter.formatExpandedBadge(context, badgeSpec))
        views.setTextColor(R.id.tv_widget_today_count, TimerWidgetFormatter.resolveToneColor(badgeSpec.tone, palette))

        val progressSpec = TimerWidgetFormatter.resolveExpandedProgressSpec(snapshot)
        views.setViewVisibility(R.id.tv_widget_progress_label, View.VISIBLE)
        views.setTextViewText(
            R.id.tv_widget_progress_label,
            TimerWidgetFormatter.formatExpandedProgressLabel(context, progressSpec.labelSpec),
        )
        views.setTextColor(R.id.tv_widget_progress_label, palette.secondaryText)
        views.setViewVisibility(R.id.pb_widget_progress, View.VISIBLE)
        WidgetLayoutBinder.applyProgressBar(
            views = views,
            progressBarId = R.id.pb_widget_progress,
            progress = progressSpec.progress,
            palette = palette,
            exceeded = progressSpec.isLimitExceeded,
        )

        val actions = TimerWidgetFormatter.resolveActionsSpec(
            isRegistered = true,
            isSmokeFreeMode = snapshot.isSmokeFreeMode,
            showResistButton = config.showResistButton,
        )
        views.setViewVisibility(R.id.btn_widget_pause, if (actions.showExpandedPause) View.VISIBLE else View.GONE)
        if (actions.showExpandedPause) {
            CookieShapeDrawable.applyTintedShape(views, R.id.img_cookie_bg_pause, config.shapeStyle, palette.secondaryActionBg)
            CookieShapeDrawable.applyImageTint(views, R.id.img_widget_pause_icon, palette.secondaryActionContent)
            views.setOnClickPendingIntent(R.id.btn_widget_pause, buildPausePendingIntent(context, widgetId))
        }

        views.setViewVisibility(R.id.btn_widget_resist, if (actions.showExpandedResist) View.VISIBLE else View.GONE)
        if (actions.showExpandedResist) {
            CookieShapeDrawable.applyTintedPill(views, R.id.img_cookie_bg_resist, palette.resistBg)
            CookieShapeDrawable.applyImageTint(views, R.id.img_widget_resist_icon, palette.resistContent)
            views.setTextColor(R.id.tv_widget_resist_label, palette.resistContent)
            views.setOnClickPendingIntent(R.id.btn_widget_resist, buildResistPendingIntent(context, widgetId))
        }

        views.setViewVisibility(R.id.btn_widget_quick_add, if (actions.showExpandedAdd) View.VISIBLE else View.GONE)
        if (actions.showExpandedAdd) {
            CookieShapeDrawable.applyTintedPill(views, R.id.img_cookie_bg, palette.accentBg)
            CookieShapeDrawable.applyImageTint(views, R.id.img_widget_add_icon, palette.accentContent)
            views.setTextColor(R.id.tv_widget_add_label, palette.accentContent)
            views.setOnClickPendingIntent(R.id.btn_widget_quick_add, buildQuickAddPendingIntent(context, widgetId))
        }

        return views
    }

    private fun bindCommonHeader(
        context: Context,
        views: RemoteViews,
        snapshot: WidgetDataSnapshot,
        config: EffectiveWidgetConfig,
        palette: WidgetResolvedPalette,
        nowElapsedRealtime: Long,
        widgetId: Int,
    ) {
        WidgetLayoutBinder.applyBackground(views, R.id.widget_bg_image, palette)

        val label = context.getString(
            if (snapshot.isSmokeFreeMode) R.string.widget_smoke_free_label else R.string.widget_last_smoke,
        )
        views.setTextViewText(R.id.tv_widget_label, label)
        views.setTextColor(R.id.tv_widget_label, palette.secondaryText)
        bindTimerText(context, views, snapshot, config, palette, nowElapsedRealtime)

        val appPi = WidgetActionHelper.buildLaunchAppPendingIntent(
            context = context,
            requestCode = REQUEST_CODE_LAUNCH_APP_BASE + widgetId,
        )
        views.setOnClickPendingIntent(R.id.widget_timer_main_container, appPi)
        views.setOnClickPendingIntent(R.id.widget_timer_left_section, appPi)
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

        when (
            val displaySpec = TimerWidgetFormatter.resolveTimerDisplaySpec(
                isRegistered = snapshot.isRegistered,
                referenceTimestamp = snapshot.referenceTimestamp,
                nowMillis = snapshot.nowMillis,
                nowElapsedRealtime = nowElapsedRealtime,
                showSeconds = config.timerShowSeconds,
            )
        ) {
            TimerWidgetDisplaySpec.NoEntries -> {
                views.setChronometer(R.id.tv_widget_timer, nowElapsedRealtime, null, false)
                views.setViewVisibility(R.id.tv_widget_timer, View.GONE)
                views.setViewVisibility(R.id.tv_widget_timer_compact, View.VISIBLE)
                views.setTextViewText(R.id.tv_widget_timer_compact, context.getString(R.string.widget_no_entries))
            }
            is TimerWidgetDisplaySpec.CompactStatic -> {
                views.setChronometer(R.id.tv_widget_timer, nowElapsedRealtime, null, false)
                views.setViewVisibility(R.id.tv_widget_timer, View.GONE)
                views.setViewVisibility(R.id.tv_widget_timer_compact, View.VISIBLE)
                views.setTextViewText(
                    R.id.tv_widget_timer_compact,
                    WidgetLayoutBinder.formatCompactElapsed(context, displaySpec.elapsedMs),
                )
            }
            is TimerWidgetDisplaySpec.LiveChronometer -> {
                views.setViewVisibility(R.id.tv_widget_timer, View.VISIBLE)
                views.setViewVisibility(R.id.tv_widget_timer_compact, View.GONE)
                val format = displaySpec.daysPrefix?.let { days ->
                    TimerWidgetFormatter.formatChronometerDaysPattern(
                        days = days,
                        dayUnit = context.getString(R.string.widget_unit_d),
                    )
                }
                views.setChronometer(R.id.tv_widget_timer, displaySpec.baseElapsedRealtime, format, true)
            }
        }
    }

    private fun buildQuickAddPendingIntent(context: Context, widgetId: Int): PendingIntent =
        WidgetActionHelper.buildAuthorizedBroadcastPendingIntent(
            context = context,
            providerClass = TimerWidgetProvider::class.java,
            action = TimerWidgetProvider.ACTION_QUICK_ADD_TIMER,
            requestCode = REQUEST_CODE_QUICK_ADD_BASE + widgetId,
        )

    private fun buildResistPendingIntent(context: Context, widgetId: Int): PendingIntent =
        WidgetActionHelper.buildAuthorizedBroadcastPendingIntent(
            context = context,
            providerClass = TimerWidgetProvider::class.java,
            action = TimerWidgetProvider.ACTION_RESIST_TIMER,
            requestCode = REQUEST_CODE_RESIST_BASE + widgetId,
        )

    private fun buildPausePendingIntent(context: Context, widgetId: Int): PendingIntent =
        WidgetActionHelper.buildLaunchAppPendingIntent(
            context = context,
            launchAction = WidgetLaunchAction.OPEN_MINDFUL_PAUSE,
            requestCode = REQUEST_CODE_PAUSE_BASE + widgetId,
        )
}
