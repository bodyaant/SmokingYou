package com.smokingtracker.ui.graph.cards

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.domain.statistics.TimeDistributionCalculator
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.startOfWeek
import com.smokingtracker.toLocalDate
import com.smokingtracker.ui.components.charts.ChartStyleSelector
import com.smokingtracker.ui.components.charts.ChartViewStyle
import com.smokingtracker.ui.components.charts.DayDetailCard
import com.smokingtracker.ui.components.charts.MonthCalendarHeatmap
import com.smokingtracker.ui.components.charts.PillBarChart
import com.smokingtracker.ui.components.charts.SmoothSplineLineChart
import com.smokingtracker.ui.components.charts.rememberChartColorPalette
import com.smokingtracker.ui.graph.models.ChartPeriod
import com.smokingtracker.ui.graph.models.resolveLastSelectableIndex
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Calendar

data class SelectedSliceData(
    val dateFormatted: String,
    val count: Int,
    val cost: Float,
    val avgInterval: Int?,
    val topTriggerKey: String?,
)

private data class BadgeStyle(
    val bg: androidx.compose.ui.graphics.Color,
    val fg: androidx.compose.ui.graphics.Color,
    val text: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

fun resolveSelectedSliceData(
    selectedIndex: Int?,
    todayIndex: Int?,
    selectedPeriod: ChartPeriod,
    currentData: List<Int>,
    triggerEntities: List<SmokingEntryEntity>,
    periodDate: Calendar,
    packPrice: Float,
    packSize: Int,
    tooltipFormatter: (Int) -> String,
    isSmokeFreeMode: Boolean = false,
    firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
): SelectedSliceData? {
    val sel = selectedIndex ?: return null
    val isFuture = todayIndex != null && sel > todayIndex
    if (sel !in currentData.indices || isFuture) return null

    val count = currentData[sel]
    val dateLabel = tooltipFormatter(sel)
    val cost = if (packSize > 0) (count.toFloat() / packSize) * packPrice else 0f

    val zoneId = periodDate.timeZone.toZoneId()
    val refDate = toLocalDate(periodDate.timeInMillis, zoneId)
    val (sliceStartMillis, sliceEndMillis) = when (selectedPeriod) {
        ChartPeriod.DAY -> {
            val cal = (periodDate.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, sel)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            cal.add(Calendar.HOUR_OF_DAY, 1)
            start to cal.timeInMillis
        }
        ChartPeriod.WEEK -> {
            val dayDate = startOfWeek(refDate, firstDayOfWeek).plusDays(sel.toLong())
            startOfDayMillis(dayDate, zoneId) to startOfDayMillis(dayDate.plusDays(1), zoneId)
        }
        ChartPeriod.MONTH -> {
            val dayDate = refDate.withDayOfMonth((sel + 1).coerceIn(1, refDate.lengthOfMonth()))
            startOfDayMillis(dayDate, zoneId) to startOfDayMillis(dayDate.plusDays(1), zoneId)
        }
        ChartPeriod.YEAR -> {
            val monthStart = refDate.withMonth((sel + 1).coerceIn(1, 12)).withDayOfMonth(1)
            startOfDayMillis(monthStart, zoneId) to startOfDayMillis(monthStart.plusMonths(1), zoneId)
        }
    }

    val sliceEntries = triggerEntities.filter {
        it.timestamp in sliceStartMillis until sliceEndMillis &&
            (if (isSmokeFreeMode) it.isResisted else !it.isResisted)
    }

    val timestamps = sliceEntries.map { it.timestamp }.sorted()
    val avgInterval = if (timestamps.size > 1) {
        TimeDistributionCalculator.calculateSmokingIntervals(
            entries = timestamps,
            zoneId = zoneId,
            applySleepFilter = !isSmokeFreeMode,
        ).avgIntervalMinutes.takeIf { it > 0 }
    } else {
        null
    }

    val topTrigKey = sliceEntries
        .mapNotNull { entry ->
            val trimmed = entry.trigger?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            TriggerItem.canonicalKey(trimmed) to trimmed
        }
        .groupBy({ it.first }, { it.second })
        .maxByOrNull { it.value.size }
        ?.let { (canonical, variants) ->
            TriggerType.fromKey(canonical)?.key ?: variants.firstOrNull()
        }

    return SelectedSliceData(
        dateFormatted = dateLabel,
        count = count,
        cost = cost,
        avgInterval = avgInterval,
        topTriggerKey = topTrigKey,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GraphChartSection(
    selectedPeriod: ChartPeriod,
    currentData: List<Int>,
    totalCount: Int,
    todayIndex: Int?,
    cleanDayIndices: Set<Int>,
    xAxisLabels: List<String>,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    chartViewStyle: ChartViewStyle,
    onChartStyleSelected: (ChartViewStyle) -> Unit,
    monthlyYear: Int,
    monthlyMonth: Int,
    monthlyTodayDay: Int?,
    dailyLimit: Int,
    isLimitApplicable: Boolean,
    isSmokeFreeMode: Boolean,
    vibrationEnabled: Boolean,
    tooltipFormatter: (Int) -> String,
    selectedDayDetail: SelectedSliceData?,
    currency: String,
    weeklyComparison: StatisticsManager.WeeklyComparisonData?,
    onShowWeeklyComparison: (() -> Unit)?,
    hourlyDistribution: StatisticsManager.HourlyDistributionData?,
    onShowPeakHours: (() -> Unit)?,
    modifier: Modifier = Modifier,
    hasDailyLimit: Boolean = isLimitApplicable,
    showLimitLine: Boolean = isLimitApplicable,
    firstTrackedDate: LocalDate? = null,
    todayDate: LocalDate = LocalDate.now(),
) {
    val motion = MaterialTheme.motionScheme
    val locale = LocalLocale.current.platformLocale
    val context = androidx.compose.ui.platform.LocalContext.current
    val is24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }
    val chartPalette = rememberChartColorPalette()
    val isDayGranularity = selectedPeriod == ChartPeriod.WEEK || selectedPeriod == ChartPeriod.MONTH

    val hasDetail = selectedDayDetail != null
    val segmentCount = if (hasDetail) 2 else 1

    var cachedDetail by remember { mutableStateOf<SelectedSliceData?>(null) }
    if (selectedDayDetail != null) {
        cachedDetail = selectedDayDetail
    }

    val highlightedIndex = selectedIndex?.takeIf { it in currentData.indices }
    val isItemHighlighted = highlightedIndex != null
    val displayCount = if (highlightedIndex != null) currentData[highlightedIndex] else totalCount
    val displaySubtitle = if (highlightedIndex != null) {
        tooltipFormatter(highlightedIndex)
    } else {
        stringResource(if (isSmokeFreeMode) R.string.stats_total_resisted else R.string.stats_total_count)
    }

    val currentBadge = when {
        isItemHighlighted -> null
        selectedPeriod == ChartPeriod.WEEK && weeklyComparison != null && onShowWeeklyComparison != null &&
            (weeklyComparison.thisWeekCount > 0 || weeklyComparison.lastWeekCount > 0) -> "WEEK"
        selectedPeriod == ChartPeriod.DAY && totalCount > 0 && hourlyDistribution != null && onShowPeakHours != null &&
            hourlyDistribution.peakHourCount > 0 -> "PEAK"
        else -> null
    }

    val limitLabel = if (showLimitLine) stringResource(R.string.graph_limit_short, dailyLimit) else null

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ListItemDefaults.segmentedShapes(index = 0, count = segmentCount).shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = displayCount,
                            transitionSpec = {
                                (fadeIn(motion.defaultEffectsSpec()) + slideInVertically(motion.defaultSpatialSpec()) { it / 3 })
                                    .togetherWith(fadeOut(motion.fastEffectsSpec()) + slideOutVertically(motion.fastSpatialSpec()) { -it / 3 })
                            },
                            label = "headerCountAnim",
                        ) { countVal ->
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            ) {
                                Text(
                                    text = "$countVal",
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                    softWrap = false,
                                    color = when {
                                        isItemHighlighted && !isSmokeFreeMode && isDayGranularity && countVal == 0 -> chartPalette.cleanDay
                                        isItemHighlighted && hasDailyLimit && countVal > dailyLimit -> chartPalette.error
                                        isItemHighlighted -> chartPalette.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                Text(
                                    text = if (isSmokeFreeMode) {
                                        stringResource(R.string.graph_resisted_unit_short)
                                    } else {
                                        stringResource(R.string.history_cigs_count_format, "").trim()
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(bottom = Spacing.xs),
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = displaySubtitle,
                            transitionSpec = {
                                (fadeIn(motion.defaultEffectsSpec()) + slideInVertically(motion.defaultSpatialSpec()) { it / 3 })
                                    .togetherWith(fadeOut(motion.fastEffectsSpec()))
                            },
                            label = "headerSubtitleAnim",
                        ) { sub ->
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isItemHighlighted) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (isItemHighlighted) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        AnimatedContent(
                            targetState = currentBadge,
                            transitionSpec = {
                                (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec()))
                                    .togetherWith(fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.85f))
                            },
                            label = "headerBadgeAnim",
                            modifier = Modifier.padding(top = Spacing.xs),
                        ) { badgeKey ->
                            when (badgeKey) {
                                "WEEK" -> {
                                    val comparison = weeklyComparison!!
                                    val style = when {
                                        !comparison.hasPreviousWeekData -> BadgeStyle(
                                            chartPalette.surfaceContainerHighest,
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                            stringResource(R.string.weekly_comparison_no_prev_badge),
                                            Icons.Filled.Remove,
                                        )
                                        comparison.trend == StatisticsManager.ComparisonTrend.DECREASED -> BadgeStyle(
                                            chartPalette.cleanDayContainer,
                                            chartPalette.onCleanDayContainer,
                                            stringResource(R.string.weekly_comparison_decrease, comparison.percentChange),
                                            Icons.AutoMirrored.Filled.TrendingDown,
                                        )
                                        comparison.trend == StatisticsManager.ComparisonTrend.INCREASED -> if (isSmokeFreeMode) {
                                            BadgeStyle(
                                                chartPalette.primaryContainer,
                                                chartPalette.onPrimaryContainer,
                                                stringResource(R.string.weekly_comparison_increase, comparison.percentChange),
                                                Icons.AutoMirrored.Filled.TrendingUp,
                                            )
                                        } else {
                                            BadgeStyle(
                                                chartPalette.errorContainer,
                                                chartPalette.onErrorContainer,
                                                stringResource(R.string.weekly_comparison_increase, comparison.percentChange),
                                                Icons.AutoMirrored.Filled.TrendingUp,
                                            )
                                        }
                                        else -> BadgeStyle(
                                            chartPalette.surfaceContainerHighest,
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                            stringResource(R.string.weekly_comparison_no_change),
                                            Icons.Filled.Remove,
                                        )
                                    }
                                    HeaderContextBadge(
                                        style = style,
                                        onClick = { onShowWeeklyComparison?.invoke() },
                                    )
                                }
                                "PEAK" -> {
                                    val startH = hourlyDistribution!!.peakHour
                                    val endH = (startH + 1) % 24
                                    val peakTimeStr = LocalizedDateTimeFormatter.formatHourRange(startH, endH, locale, is24Hour)
                                    val peakText = "${stringResource(R.string.graph_metric_peak)}: $peakTimeStr"
                                    HeaderContextBadge(
                                        style = BadgeStyle(
                                            chartPalette.primaryContainer,
                                            chartPalette.onPrimaryContainer,
                                            peakText,
                                            Icons.Filled.Bolt,
                                        ),
                                        onClick = { onShowPeakHours?.invoke() },
                                    )
                                }
                                else -> {}
                            }
                        }
                    }

                    ChartStyleSelector(
                        selectedStyle = chartViewStyle,
                        onStyleSelected = onChartStyleSelected,
                        showCalendarOption = selectedPeriod == ChartPeriod.MONTH,
                        vibrationEnabled = vibrationEnabled,
                    )
                }

                if (totalCount == 0 && cleanDayIndices.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Surface(
                                shape = MaterialShapes.Cookie9Sided.toShape(),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(52.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = null,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(Spacing.md))
                            Text(
                                text = stringResource(R.string.graph_no_data),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.semantics { heading() },
                            )
                            Spacer(modifier = Modifier.height(Spacing.xs))
                            Text(
                                text = stringResource(R.string.graph_no_data_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = chartViewStyle,
                        transitionSpec = {
                            (fadeIn(motion.defaultEffectsSpec()) + slideInVertically(motion.defaultSpatialSpec()) { it / 20 })
                                .togetherWith(fadeOut(motion.fastEffectsSpec()))
                        },
                        label = "chartViewStyleAnimation",
                    ) { style ->
                        when (style) {
                            ChartViewStyle.BARS -> {
                                PillBarChart(
                                    dataPoints = currentData,
                                    selectedIndex = selectedIndex,
                                    onSelectIndex = onSelectIndex,
                                    dailyLimit = if (hasDailyLimit) dailyLimit else 0,
                                    showLimit = showLimitLine,
                                    xAxisLabels = xAxisLabels,
                                    period = selectedPeriod,
                                    todayIndex = todayIndex,
                                    cleanDayIndices = cleanDayIndices,
                                    limitLabel = limitLabel,
                                    vibrationEnabled = vibrationEnabled,
                                )
                            }
                            ChartViewStyle.LINE -> {
                                SmoothSplineLineChart(
                                    dataPoints = currentData,
                                    selectedIndex = selectedIndex,
                                    onSelectIndex = onSelectIndex,
                                    dailyLimit = if (hasDailyLimit) dailyLimit else 0,
                                    showLimit = showLimitLine,
                                    xAxisLabels = xAxisLabels,
                                    period = selectedPeriod,
                                    todayIndex = todayIndex,
                                    limitLabel = limitLabel,
                                    vibrationEnabled = vibrationEnabled,
                                )
                            }
                            ChartViewStyle.CALENDAR -> {
                                if (selectedPeriod == ChartPeriod.MONTH) {
                                    val countsMap = remember(currentData) {
                                        currentData.mapIndexed { idx, cnt -> (idx + 1) to cnt }.toMap()
                                    }
                                    MonthCalendarHeatmap(
                                        year = monthlyYear,
                                        month = monthlyMonth,
                                        countsByDay = countsMap,
                                        dailyLimit = if (hasDailyLimit) dailyLimit else 0,
                                        selectedDay = if (selectedIndex != null) selectedIndex + 1 else null,
                                        onSelectDay = { day ->
                                            val idx = day - 1
                                            onSelectIndex(if (selectedIndex == idx) null else idx)
                                        },
                                        todayDay = monthlyTodayDay,
                                        firstTrackedDate = firstTrackedDate,
                                        todayDate = todayDate,
                                        isSmokeFreeMode = isSmokeFreeMode,
                                        vibrationEnabled = vibrationEnabled,
                                    )
                                } else {
                                    PillBarChart(
                                        dataPoints = currentData,
                                        selectedIndex = selectedIndex,
                                        onSelectIndex = onSelectIndex,
                                        dailyLimit = if (hasDailyLimit) dailyLimit else 0,
                                        showLimit = showLimitLine,
                                        xAxisLabels = xAxisLabels,
                                        period = selectedPeriod,
                                        todayIndex = todayIndex,
                                        cleanDayIndices = cleanDayIndices,
                                        limitLabel = limitLabel,
                                        vibrationEnabled = vibrationEnabled,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = hasDetail,
            enter = fadeIn(motion.defaultEffectsSpec()) + expandVertically(motion.defaultSpatialSpec()),
            exit = fadeOut(motion.fastEffectsSpec()) + shrinkVertically(motion.fastSpatialSpec()),
        ) {
            cachedDetail?.let { detail ->
                val trigName = detail.topTriggerKey?.let { key ->
                    TriggerType.fromKey(key)?.let { type ->
                        stringResource(
                            when (type) {
                                TriggerType.STRESS -> R.string.trigger_stress
                                TriggerType.BOREDOM -> R.string.trigger_boredom
                                TriggerType.SOCIAL -> R.string.trigger_social
                                TriggerType.ROUTINE -> R.string.trigger_routine
                                TriggerType.FOOD_COFFEE -> R.string.trigger_food_coffee
                                TriggerType.ALCOHOL -> R.string.trigger_alcohol
                            }
                        )
                    } ?: key
                }

                val detailTitle = when (selectedPeriod) {
                    ChartPeriod.DAY -> stringResource(R.string.chart_selected_hour)
                    ChartPeriod.WEEK, ChartPeriod.MONTH -> stringResource(R.string.chart_selected_day)
                    ChartPeriod.YEAR -> stringResource(R.string.chart_selected_month)
                }

                val lastSelectable = resolveLastSelectableIndex(currentData.size, todayIndex)
                val currentSel = selectedIndex ?: -1

                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(ListItemDefaults.SegmentedGap))
                    DayDetailCard(
                        title = detailTitle,
                        dateFormatted = detail.dateFormatted,
                        count = detail.count,
                        dailyLimit = if (hasDailyLimit) dailyLimit else 0,
                        cost = detail.cost,
                        currency = currency,
                        avgIntervalMinutes = detail.avgInterval,
                        topTrigger = trigName,
                        shape = ListItemDefaults.segmentedShapes(index = 1, count = 2).shape,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        canGoPrev = currentSel > 0,
                        canGoNext = currentSel in 0 until lastSelectable,
                        onPrev = {
                            if (currentSel > 0) {
                                onSelectIndex(currentSel - 1)
                            }
                        },
                        onNext = {
                            if (currentSel in 0 until lastSelectable) {
                                onSelectIndex(currentSel + 1)
                            }
                        },
                        vibrationEnabled = vibrationEnabled,
                        onClose = { onSelectIndex(null) },
                        isSmokeFreeMode = isSmokeFreeMode,
                        isDayGranularity = isDayGranularity,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderContextBadge(
    style: BadgeStyle,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = style.bg,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = style.text,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = style.fg,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = style.text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = style.fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = style.fg.copy(alpha = 0.7f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
