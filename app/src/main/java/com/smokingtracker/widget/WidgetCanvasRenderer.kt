package com.smokingtracker.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import androidx.annotation.ColorInt
import androidx.core.graphics.createBitmap
import kotlin.math.max
import kotlin.math.min

object WidgetCanvasRenderer {

    fun renderSevenDayChartBitmap(
        counts: List<Int>,
        dayLabels: List<String>,
        dailyLimit: Int,
        @ColorInt barColor: Int,
        @ColorInt todayBarColor: Int,
        @ColorInt exceededBarColor: Int,
        @ColorInt limitLineColor: Int,
        @ColorInt labelColor: Int,
        widthPx: Int = 420,
        heightPx: Int = 132,
    ): Bitmap {
        val w = widthPx.coerceIn(120, 512)
        val h = heightPx.coerceIn(64, 220)
        val bitmap = createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val safeCounts = if (counts.size == 7) counts else List(7) { i -> counts.getOrElse(i) { 0 } }
        val maxData = max(safeCounts.maxOrNull() ?: 0, if (dailyLimit > 0) dailyLimit else 0).coerceAtLeast(1)
        val labelAreaHeight = h * 0.24f
        val topPadding = h * 0.08f
        val chartBottom = h - labelAreaHeight
        val chartHeight = (chartBottom - topPadding).coerceAtLeast(12f)

        val barCount = 7
        val slotWidth = w.toFloat() / barCount
        val barWidth = min(slotWidth * 0.56f, 34f)
        val cornerRadius = barWidth / 2f

        if (dailyLimit > 0) {
            val limitRatio = (dailyLimit.toFloat() / maxData.toFloat()).coerceIn(0f, 1f)
            val limitY = chartBottom - chartHeight * limitRatio
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = limitLineColor
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
            }
            canvas.drawLine(0f, limitY, w.toFloat(), limitY, linePaint)
        }

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor
            textSize = (labelAreaHeight * 0.62f).coerceIn(14f, 22f)
            textAlign = Paint.Align.CENTER
            isFakeBoldText = false
        }

        for (i in 0 until barCount) {
            val count = safeCounts[i].coerceAtLeast(0)
            val cx = slotWidth * i + slotWidth / 2f
            val isToday = i == barCount - 1
            val isExceeded = dailyLimit > 0 && count > dailyLimit

            barPaint.color = when {
                isExceeded -> exceededBarColor
                isToday -> todayBarColor
                else -> barColor
            }

            val barHeight = if (count == 0) {
                min(chartHeight * 0.08f, 6f)
            } else {
                max(barWidth * 0.65f, chartHeight * (count.toFloat() / maxData.toFloat()))
            }
            val left = cx - barWidth / 2f
            val right = cx + barWidth / 2f
            val top = (chartBottom - barHeight).coerceAtLeast(topPadding)
            val actualRadius = min(cornerRadius, (chartBottom - top) / 2f)
            canvas.drawRoundRect(RectF(left, top, right, chartBottom), actualRadius, actualRadius, barPaint)

            val label = dayLabels.getOrElse(i) { "" }
            if (label.isNotEmpty()) {
                labelPaint.isFakeBoldText = isToday
                canvas.drawText(label, cx, h - labelAreaHeight * 0.22f, labelPaint)
            }
        }

        return bitmap
    }
}
