package com.smokingtracker.widget

import android.content.Context
import android.content.res.ColorStateList
import android.os.Build
import android.widget.RemoteViews
import androidx.annotation.IdRes
import com.smokingtracker.R
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object WidgetLayoutBinder {

    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    private const val HOUR_MILLIS = 60L * 60L * 1000L
    private const val MIN_MILLIS = 60L * 1000L
    private const val PROGRESS_MAX = 1000
    private const val PROGRESS_MIN_VISIBLE = 55

    fun formatCompactElapsed(context: Context, elapsedMillis: Long): String {
        val safe = elapsedMillis.coerceAtLeast(0L)
        val unitD = context.getString(R.string.widget_unit_d)
        val unitH = context.getString(R.string.widget_unit_h)
        val unitM = context.getString(R.string.widget_unit_m)
        val days = safe / DAY_MILLIS
        val hours = (safe % DAY_MILLIS) / HOUR_MILLIS
        val mins = (safe % HOUR_MILLIS) / MIN_MILLIS
        return when {
            days > 0L -> if (hours > 0L) "${days}${unitD} ${hours}${unitH}" else "${days}${unitD}"
            hours > 0L -> if (mins > 0L) "${hours}${unitH} ${mins}${unitM}" else "${hours}${unitH}"
            mins > 0L -> "${mins}${unitM}"
            else -> context.getString(R.string.widget_just_now)
        }
    }

    fun formatMoney(amount: Float, symbol: String): String {
        val safe = if (amount.isFinite()) amount.coerceAtLeast(0f) else 0f
        val formatted = if (abs(safe - safe.toInt()) < 0.01f || safe >= 100f) {
            String.format(Locale.getDefault(), "%.0f", safe)
        } else {
            String.format(Locale.getDefault(), "%.1f", safe)
        }
        return when (symbol) {
            "$", "€", "£" -> "$symbol$formatted"
            else -> "$formatted $symbol"
        }
    }

    fun applyBackground(
        views: RemoteViews,
        @IdRes bgViewId: Int,
        palette: WidgetResolvedPalette,
    ) {
        CookieShapeDrawable.applyTintedBackground(
            views = views,
            bgViewId = bgViewId,
            color = palette.containerBg,
            opacityPercent = palette.opacityPercent,
        )
    }

    fun applyProgressBar(
        views: RemoteViews,
        @IdRes progressBarId: Int,
        progress: Float,
        palette: WidgetResolvedPalette,
        exceeded: Boolean = false,
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        val progressInt = if (clamped <= 0f) {
            0
        } else {
            (clamped * PROGRESS_MAX).roundToInt().coerceIn(PROGRESS_MIN_VISIBLE, PROGRESS_MAX)
        }
        views.setProgressBar(progressBarId, PROGRESS_MAX, progressInt, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val fillColor = if (exceeded) palette.limitExceededText else palette.progressFill
            views.setColorStateList(
                progressBarId,
                "setProgressBackgroundTintList",
                ColorStateList.valueOf(palette.progressTrack),
            )
            views.setColorStateList(
                progressBarId,
                "setProgressTintList",
                ColorStateList.valueOf(fillColor),
            )
        }
    }
}
