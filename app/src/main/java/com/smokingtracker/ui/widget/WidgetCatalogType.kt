package com.smokingtracker.ui.widget

import android.content.Context
import android.widget.RemoteViews
import androidx.annotation.StringRes
import com.smokingtracker.R
import com.smokingtracker.data.preferences.EffectiveWidgetConfig
import com.smokingtracker.widget.DailySummaryWidgetProvider
import com.smokingtracker.widget.HealthRecoveryWidgetProvider
import com.smokingtracker.widget.QuickAddWidgetProvider
import com.smokingtracker.widget.SavingsWidgetProvider
import com.smokingtracker.widget.TimerWidgetProvider
import com.smokingtracker.widget.WidgetDataSnapshot
import com.smokingtracker.widget.WidgetResolvedPalette

enum class WidgetPreviewSize(val label: String) {
    S_1X1("1×1"),
    S_2X1("2×1"),
    S_3X1("3×1"),
    S_4X1("4×1"),
    S_2X2("2×2"),
    S_4X2("4×2"),
}

enum class WidgetCatalogType(
    val providerClass: Class<*>,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val previewSizes: List<WidgetPreviewSize>,
    val defaultPreviewSize: WidgetPreviewSize,
) {
    TIMER(
        providerClass = TimerWidgetProvider::class.java,
        titleRes = R.string.widget_catalog_timer_title,
        descriptionRes = R.string.widget_timer_description,
        previewSizes = listOf(WidgetPreviewSize.S_2X1, WidgetPreviewSize.S_3X1, WidgetPreviewSize.S_4X2),
        defaultPreviewSize = WidgetPreviewSize.S_3X1,
    ),
    QUICK_ADD(
        providerClass = QuickAddWidgetProvider::class.java,
        titleRes = R.string.widget_quick_add_title,
        descriptionRes = R.string.widget_quick_add_description,
        previewSizes = listOf(WidgetPreviewSize.S_1X1),
        defaultPreviewSize = WidgetPreviewSize.S_1X1,
    ),
    DAILY_SUMMARY(
        providerClass = DailySummaryWidgetProvider::class.java,
        titleRes = R.string.widget_daily_summary_title,
        descriptionRes = R.string.widget_daily_summary_description,
        previewSizes = listOf(WidgetPreviewSize.S_2X2, WidgetPreviewSize.S_4X2),
        defaultPreviewSize = WidgetPreviewSize.S_2X2,
    ),
    SAVINGS(
        providerClass = SavingsWidgetProvider::class.java,
        titleRes = R.string.widget_savings_title,
        descriptionRes = R.string.widget_savings_description,
        previewSizes = listOf(WidgetPreviewSize.S_2X1, WidgetPreviewSize.S_2X2),
        defaultPreviewSize = WidgetPreviewSize.S_2X2,
    ),
    HEALTH_RECOVERY(
        providerClass = HealthRecoveryWidgetProvider::class.java,
        titleRes = R.string.widget_health_title,
        descriptionRes = R.string.widget_health_description,
        previewSizes = listOf(WidgetPreviewSize.S_4X1, WidgetPreviewSize.S_2X2),
        defaultPreviewSize = WidgetPreviewSize.S_4X1,
    );

    fun buildPreviewRemoteViews(
        context: Context,
        snapshot: WidgetDataSnapshot,
        config: EffectiveWidgetConfig,
        palette: WidgetResolvedPalette,
    ): RemoteViews = when (this) {
        TIMER -> TimerWidgetProvider.buildPreviewRemoteViews(context, snapshot, config, palette)
        QUICK_ADD -> QuickAddWidgetProvider.buildPreviewRemoteViews(context, snapshot, config, palette)
        DAILY_SUMMARY -> DailySummaryWidgetProvider.buildPreviewRemoteViews(context, snapshot, config, palette)
        SAVINGS -> SavingsWidgetProvider.buildPreviewRemoteViews(context, snapshot, config, palette)
        HEALTH_RECOVERY -> HealthRecoveryWidgetProvider.buildPreviewRemoteViews(context, snapshot, config, palette)
    }

    companion object {
        fun fromProviderClassName(className: String?): WidgetCatalogType? {
            if (className.isNullOrBlank()) return null
            return entries.firstOrNull { it.providerClass.name == className }
        }
    }
}
