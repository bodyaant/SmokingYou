package com.smokingtracker.widget

import android.content.res.ColorStateList
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.core.graphics.ColorUtils
import com.smokingtracker.R
import com.smokingtracker.data.preferences.WidgetShapeStyle

object CookieShapeDrawable {

    @DrawableRes
    fun drawableResFor(style: WidgetShapeStyle): Int = when (style) {
        WidgetShapeStyle.COOKIE_9 -> R.drawable.bg_widget_shape_cookie9
        WidgetShapeStyle.COOKIE_12 -> R.drawable.bg_widget_shape_cookie12
        WidgetShapeStyle.CIRCLE -> R.drawable.bg_widget_shape_circle
        WidgetShapeStyle.SQUIRCLE -> R.drawable.bg_widget_shape_squircle
        WidgetShapeStyle.SUNNY -> R.drawable.bg_widget_shape_sunny
    }

    fun applyTintedShape(
        views: RemoteViews,
        @IdRes viewId: Int,
        style: WidgetShapeStyle,
        @ColorInt tintColor: Int,
        alpha: Int = 255,
    ) {
        views.setImageViewResource(viewId, drawableResFor(style))
        applyImageTint(views, viewId, tintColor)
        views.setInt(viewId, "setImageAlpha", alpha.coerceIn(0, 255))
    }

    fun applyTintedBackground(
        views: RemoteViews,
        @IdRes bgViewId: Int,
        @ColorInt color: Int,
        opacityPercent: Int,
        @DrawableRes drawableRes: Int = R.drawable.bg_widget_container_white,
    ) {
        val clamped = opacityPercent.coerceIn(0, 100)
        if (clamped <= 0) {
            views.setViewVisibility(bgViewId, View.GONE)
            return
        }
        views.setViewVisibility(bgViewId, View.VISIBLE)
        views.setImageViewResource(bgViewId, drawableRes)
        applyImageTint(views, bgViewId, color)
        val alpha = ((clamped / 100f) * 255f).toInt().coerceIn(0, 255)
        views.setInt(bgViewId, "setImageAlpha", alpha)
    }

    fun applyTintedPill(
        views: RemoteViews,
        @IdRes pillBgViewId: Int,
        @ColorInt color: Int,
        alpha: Int = 255,
    ) {
        views.setImageViewResource(pillBgViewId, R.drawable.bg_widget_pill_white)
        applyImageTint(views, pillBgViewId, color)
        views.setInt(pillBgViewId, "setImageAlpha", alpha.coerceIn(0, 255))
    }

    fun applyImageTint(
        views: RemoteViews,
        @IdRes viewId: Int,
        @ColorInt color: Int,
    ) {
        val opaqueColor = ColorUtils.setAlphaComponent(color, 255)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(viewId, "setImageTintList", ColorStateList.valueOf(opaqueColor))
        } else {
            views.setInt(viewId, "setColorFilter", opaqueColor)
        }
    }
}
