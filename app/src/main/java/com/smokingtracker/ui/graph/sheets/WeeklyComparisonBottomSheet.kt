package com.smokingtracker.ui.graph.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.firstDayOfWeek
import com.smokingtracker.ui.components.charts.rememberChartColorPalette
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.theme.Spacing
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyComparisonBottomSheet(
    comparison: StatisticsManager.WeeklyComparisonData,
    weeklyDate: Calendar,
    vibrationEnabled: Boolean,
    isSmokeFreeMode: Boolean = false,
    onDismissRequest: () -> Unit,
) {
    val chartPalette = rememberChartColorPalette()
    val locale = LocalLocale.current.platformLocale
    val weekStartDay = remember(locale) { firstDayOfWeek(locale) }

    val referenceMillis = weeklyDate.timeInMillis
    val zoneId = weeklyDate.timeZone.toZoneId()
    val dateRanges = remember(referenceMillis, zoneId, locale, weekStartDay) {
        WeeklyComparisonLogic.resolveDateRanges(
            referenceMillis = referenceMillis,
            zoneId = zoneId,
            locale = locale,
            weekStartDay = weekStartDay,
        )
    }
    val badgeSpec = remember(comparison, isSmokeFreeMode) {
        WeeklyComparisonLogic.resolveTrendBadge(comparison, isSmokeFreeMode)
    }
    val barFractions = remember(comparison.thisWeekDailyAvg, comparison.lastWeekDailyAvg) {
        WeeklyComparisonLogic.computeBarFractions(
            thisWeekDailyAvg = comparison.thisWeekDailyAvg,
            lastWeekDailyAvg = comparison.lastWeekDailyAvg,
        )
    }

    AppBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.weekly_comparison_title),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            WeeklyComparisonTrendBanner(
                badgeSpec = badgeSpec,
                chartPalette = chartPalette,
                isSmokeFreeMode = isSmokeFreeMode,
                locale = locale,
            )

            WeeklyComparisonBarsSection(
                comparison = comparison,
                dateRanges = dateRanges,
                fractions = barFractions,
                highlightThisWeekAsWarning = badgeSpec.highlightThisWeekAsWarning,
                chartPalette = chartPalette,
                isSmokeFreeMode = isSmokeFreeMode,
                locale = locale,
            )
        }
    }
}

@Composable
fun StatisticsManager.DayPeriod?.toDisplayString(): String {
    return when (this) {
        StatisticsManager.DayPeriod.NIGHT -> stringResource(R.string.peak_period_night)
        StatisticsManager.DayPeriod.MORNING -> stringResource(R.string.peak_period_morning)
        StatisticsManager.DayPeriod.AFTERNOON -> stringResource(R.string.peak_period_afternoon)
        StatisticsManager.DayPeriod.EVENING -> stringResource(R.string.peak_period_evening)
        null -> stringResource(R.string.peak_hours_no_data)
    }
}
