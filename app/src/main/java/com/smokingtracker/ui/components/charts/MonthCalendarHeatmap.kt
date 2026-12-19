package com.smokingtracker.ui.components.charts

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.smokingtracker.R
import com.smokingtracker.firstDayOfWeek as resolveFirstDayOfWeek
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as JavaTextStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthCalendarHeatmap(
    year: Int,
    month: Int,
    countsByDay: Map<Int, Int>,
    dailyLimit: Int,
    selectedDay: Int?,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier,
    todayDay: Int? = null,
    firstTrackedDate: LocalDate? = null,
    todayDate: LocalDate = LocalDate.now(),
    isSmokeFreeMode: Boolean = false,
    vibrationEnabled: Boolean = true,
) {
    val locale = LocalLocale.current.platformLocale

    val palette = rememberChartColorPalette()
    val primaryColor = palette.primary
    val primaryContainer = palette.primaryContainer
    val tertiaryColor = palette.cleanDay
    val tertiaryContainer = palette.cleanDayContainer
    val errorColor = palette.error
    val errorContainer = palette.errorContainer
    val surfaceContainerHighest = palette.surfaceContainerHighest
    val onSurfaceVariant = palette.onSurfaceVariant

    val yearMonth = remember(year, month) {
        YearMonth.of(year, month.coerceIn(1, 12))
    }
    val isCurrentMonth = yearMonth.year == todayDate.year && yearMonth.monthValue == todayDate.monthValue
    val isFutureMonth = yearMonth.isAfter(YearMonth.from(todayDate))
    val currentDayOfMonth = todayDate.dayOfMonth

    val firstDayOfWeek = remember(locale) { resolveFirstDayOfWeek(locale) }
    val daysInMonth = yearMonth.lengthOfMonth()
    val firstOfMonthDow = yearMonth.atDay(1).dayOfWeek
    val leadingBlanks = (firstOfMonthDow.value - firstDayOfWeek.value + 7) % 7

    val maxCount = remember(countsByDay, dailyLimit) {
        val observed = countsByDay.values.maxOrNull() ?: 1
        maxOf(observed, if (dailyLimit > 0) dailyLimit else 1).coerceAtLeast(1)
    }

    val dayHeaders = remember(locale, firstDayOfWeek) {
        (0..6).map { offset ->
            firstDayOfWeek.plus(offset.toLong()).getDisplayName(JavaTextStyle.NARROW, locale)
        }
    }

    fun isFutureDay(day: Int): Boolean = when {
        isFutureMonth -> true
        isCurrentMonth -> day > currentDayOfMonth
        todayDay != null -> day > todayDay
        else -> false
    }

    fun isBeforeTrackingDay(day: Int): Boolean =
        firstTrackedDate != null && day in 1..daysInMonth && yearMonth.atDay(day).isBefore(firstTrackedDate)

    fun isCleanDayAt(day: Int): Boolean {
        if (isSmokeFreeMode || day !in 1..daysInMonth || isFutureDay(day) || isBeforeTrackingDay(day)) return false
        return countsByDay.containsKey(day) && (countsByDay[day] ?: 0) == 0
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            dayHeaders.forEach { header ->
                Text(
                    text = header,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = onSurfaceVariant.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val totalSlots = leadingBlanks + daysInMonth
        val rows = (totalSlots + 6) / 7
        var currentDay = 1

        repeat(rows) { rowIndex ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                repeat(7) { colIndex ->
                    val slotIndex = rowIndex * 7 + colIndex
                    if (slotIndex < leadingBlanks || currentDay > daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val dayNumber = currentDay
                        val isFuture = isFutureDay(dayNumber)
                        val count = countsByDay[dayNumber] ?: 0
                        val hasData = countsByDay.containsKey(dayNumber) && !isBeforeTrackingDay(dayNumber)
                        val isSelected = !isFuture && selectedDay == dayNumber
                        val isToday = todayDay == dayNumber || (isCurrentMonth && dayNumber == currentDayOfMonth)
                        val isOverLimit = !isSmokeFreeMode && !isFuture && dailyLimit > 0 && count > dailyLimit
                        val isCleanDay = !isSmokeFreeMode && !isFuture && hasData && count == 0
                        val connectStart = isCleanDay && colIndex > 0 && isCleanDayAt(dayNumber - 1)
                        val connectEnd = isCleanDay && colIndex < 6 && isCleanDayAt(dayNumber + 1)

                        val intensity = (count.toFloat() / maxCount).coerceIn(0f, 1f)

                        val cellColor = when {
                            isFuture -> surfaceContainerHighest.copy(alpha = 0.18f)
                            !hasData -> surfaceContainerHighest.copy(alpha = 0.35f)
                            isCleanDay -> tertiaryContainer.copy(alpha = 0.65f)
                            isOverLimit -> errorContainer.copy(alpha = 0.78f)
                            count == 0 -> surfaceContainerHighest
                            else -> lerp(primaryContainer, primaryColor, intensity.coerceAtLeast(0.15f) * 0.85f)
                        }

                        val textColor = when {
                            isFuture -> onSurfaceVariant.copy(alpha = 0.25f)
                            !hasData -> onSurfaceVariant.copy(alpha = 0.4f)
                            isCleanDay -> tertiaryColor
                            isOverLimit -> errorColor
                            intensity > 0.65f -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        CalendarDayCell(
                            dayNumber = dayNumber,
                            count = count,
                            hasData = hasData,
                            isFuture = isFuture,
                            isSelected = isSelected,
                            isToday = isToday,
                            isCleanDay = isCleanDay,
                            isOverLimit = isOverLimit,
                            dailyLimit = dailyLimit,
                            connectStart = connectStart,
                            connectEnd = connectEnd,
                            targetCellColor = cellColor,
                            textColor = textColor,
                            primaryColor = primaryColor,
                            isSmokeFreeMode = isSmokeFreeMode,
                            vibrationEnabled = vibrationEnabled,
                            onSelectDay = onSelectDay,
                            modifier = Modifier.weight(1f),
                        )
                        currentDay++
                    }
                }
            }
        }

        if (!isSmokeFreeMode) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                HeatmapLegendItem(
                    dotColor = tertiaryContainer,
                    label = stringResource(R.string.chart_clean_day),
                    textColor = onSurfaceVariant,
                )
                if (dailyLimit > 0) {
                    HeatmapLegendItem(
                        dotColor = primaryColor,
                        label = stringResource(R.string.graph_within_limit_badge),
                        textColor = onSurfaceVariant,
                    )
                    HeatmapLegendItem(
                        dotColor = errorColor,
                        label = stringResource(R.string.entry_over_limit_badge),
                        textColor = onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeatmapLegendItem(
    dotColor: Color,
    label: String,
    textColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    count: Int,
    hasData: Boolean,
    isFuture: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    isCleanDay: Boolean,
    isOverLimit: Boolean,
    dailyLimit: Int,
    connectStart: Boolean,
    connectEnd: Boolean,
    targetCellColor: Color,
    textColor: Color,
    primaryColor: Color,
    isSmokeFreeMode: Boolean,
    vibrationEnabled: Boolean,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val motion = MaterialTheme.motionScheme

    val startTarget = when {
        isSelected -> 28.dp
        isCleanDay && connectStart -> 4.dp
        isCleanDay -> 12.dp
        else -> 10.dp
    }
    val endTarget = when {
        isSelected -> 28.dp
        isCleanDay && connectEnd -> 4.dp
        isCleanDay -> 12.dp
        else -> 10.dp
    }

    val startCorner by animateDpAsState(
        targetValue = startTarget,
        animationSpec = motion.fastSpatialSpec(),
        label = "calendarStartCorner",
    )
    val endCorner by animateDpAsState(
        targetValue = endTarget,
        animationSpec = motion.fastSpatialSpec(),
        label = "calendarEndCorner",
    )
    // custom: streak-connected calendar cell corners
    val cellShape = RoundedCornerShape(
        topStart = startCorner,
        bottomStart = startCorner,
        topEnd = endCorner,
        bottomEnd = endCorner,
    )

    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "calendarCellScale",
    )

    val cellColor by animateColorAsState(
        targetValue = targetCellColor,
        animationSpec = motion.fastEffectsSpec(),
        label = "calendarCellColor",
    )

    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.dp else if (isToday) 1.2.dp else 0.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "calendarBorderWidth",
    )

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) primaryColor else if (isToday) primaryColor.copy(alpha = 0.6f) else Color.Transparent,
        animationSpec = motion.fastEffectsSpec(),
        label = "calendarBorderColor",
    )

    val description = if (hasData && !isFuture) {
        val descResId = if (isSmokeFreeMode) {
            R.plurals.chart_point_resisted_description
        } else {
            R.plurals.chart_point_description
        }
        val base = pluralStringResource(descResId, count, "$dayNumber", count)
        val suffix = when {
            isCleanDay -> ", " + stringResource(R.string.chart_clean_day)
            isOverLimit -> ", " + stringResource(R.string.graph_over_limit_badge, count - dailyLimit)
            else -> ""
        }
        base + suffix
    } else {
        "$dayNumber"
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .zIndex(if (isSelected) 1f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cellShape)
            .background(cellColor)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(borderWidth, borderColor, cellShape)
                } else {
                    Modifier
                }
            )
            .semantics(mergeDescendants = true) {
                contentDescription = description
                selected = isSelected
            }
            .clickable(
                enabled = !isFuture,
                interactionSource = interactionSource,
                indication = null,
            ) {
                HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                onSelectDay(dayNumber)
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$dayNumber",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
            ),
            color = textColor,
        )
    }
}
