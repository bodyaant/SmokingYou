package com.smokingtracker.ui.statistics.detail

import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.DayCleanStatus
import com.smokingtracker.domain.statistics.StreakDetailAnalytics
import com.smokingtracker.domain.statistics.StreakSegment
import com.smokingtracker.firstDayOfWeek
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.subContainer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun StreakDetailScreen(
    currentStreakDays: Int,
    longestStreakDays: Int,
    analytics: StreakDetailAnalytics,
    onBack: () -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    val dateFormatter = remember(locale) { DateTimeFormatter.ofPattern("d MMM", locale) }
    val milestones = remember { listOf(1, 3, 7, 14, 30, 90, 180, 365) }
    val currentTier = remember(currentStreakDays) {
        milestones.lastOrNull { currentStreakDays >= it } ?: 0
    }
    val nextMilestone = remember(currentStreakDays) {
        milestones.firstOrNull { currentStreakDays < it } ?: (((currentStreakDays / 365) + 1) * 365)
    }
    val progressToNext = remember(currentStreakDays, currentTier, nextMilestone) {
        val span = (nextMilestone - currentTier).coerceAtLeast(1)
        ((currentStreakDays - currentTier).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    StatDetailScaffold(
        title = stringResource(R.string.stats_sheet_streak_title),
        onBack = onBack,
    ) {
        item(key = "streak_hero") {
            StatHeroCard(
                value = pluralStringResource(R.plurals.stats_days_plural, currentStreakDays, currentStreakDays),
                label = stringResource(R.string.stats_sheet_streak_current_label),
                icon = Icons.Filled.EmojiEvents,
                badgeText = stringResource(
                    R.string.stats_sheet_streak_next_milestone,
                    pluralStringResource(R.plurals.stats_days_plural, nextMilestone, nextMilestone),
                ),
                iconShape = CircleShape,
            ) {
                LinearWavyProgressIndicator(
                    progress = { progressToNext },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                )
            }
        }

        item(key = "streak_pair") {
            StatMetricPairRow(
                firstValue = pluralStringResource(R.plurals.stats_days_plural, longestStreakDays, longestStreakDays),
                firstLabel = stringResource(R.string.stats_sheet_streak_longest_label),
                secondValue = if (analytics.trackedDaysInWindow > 0) {
                    "${analytics.cleanDaysInWindow}/${analytics.trackedDaysInWindow}"
                } else {
                    "—"
                },
                secondLabel = stringResource(R.string.stats_detail_streak_last_28),
                firstColor = MaterialTheme.colorScheme.secondary,
                secondColor = MaterialTheme.colorScheme.primary,
            )
        }

        if (analytics.recentDays.isNotEmpty()) {
            item(key = "streak_recent_28") {
                StatDetailCard {
                    StatDetailCardHeader(
                        title = stringResource(R.string.stats_detail_streak_last_28),
                        icon = Icons.Filled.CalendarMonth,
                        trailing = if (analytics.trackedDaysInWindow > 0) {
                            {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.stats_detail_streak_clean_ratio,
                                            analytics.cleanDaysInWindow,
                                            analytics.trackedDaysInWindow,
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                                    )
                                }
                            }
                        } else null,
                    )

                    val weekStartDay = remember(locale) { firstDayOfWeek(locale) }
                    val dayHeaders = remember(locale, weekStartDay) {
                        (0..6).map { offset ->
                            weekStartDay.plus(offset.toLong()).getDisplayName(JavaTextStyle.NARROW, locale)
                        }
                    }
                    val todayDate = remember(analytics.recentDays) {
                        analytics.recentDays.lastOrNull()?.date ?: LocalDate.now()
                    }
                    val rows = remember(analytics.recentDays, weekStartDay) {
                        val firstDay = analytics.recentDays.firstOrNull()?.date
                        if (firstDay == null) {
                            emptyList()
                        } else {
                            val leadingBlanks = (firstDay.dayOfWeek.value - weekStartDay.value + 7) % 7
                            val padded = List<DayCleanStatus?>(leadingBlanks) { null } + analytics.recentDays
                            val trailingBlanks = (7 - (padded.size % 7)) % 7
                            (padded + List<DayCleanStatus?>(trailingBlanks) { null }).chunked(7)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            dayHeaders.forEach { header ->
                                Text(
                                    text = header,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        rows.forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            ) {
                                week.forEach { day ->
                                    if (day == null) {
                                        Spacer(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1.35f),
                                        )
                                    } else {
                                        val isToday = day.date == todayDate
                                        val cellColor = when {
                                            !day.isTracked -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                                            day.isClean -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                        }
                                        val shape = MaterialTheme.shapes.small
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1.35f)
                                                .clip(shape)
                                                .background(cellColor)
                                                .then(
                                                    if (isToday) {
                                                        Modifier.border(
                                                            width = 1.5.dp,
                                                            color = if (day.isClean) {
                                                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                                                            } else {
                                                                MaterialTheme.colorScheme.primary
                                                            },
                                                            shape = shape,
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (day.isTracked && !day.isClean) {
                                                Text(
                                                    text = "${day.count}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = Spacing.xs),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            StreakGridLegendItem(
                                dotColor = MaterialTheme.colorScheme.primary,
                                label = stringResource(R.string.stats_detail_clean_days),
                            )
                            StreakGridLegendItem(
                                dotColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                label = stringResource(R.string.stats_detail_smoked_days),
                            )
                            StreakGridLegendItem(
                                dotColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                label = stringResource(R.string.stats_detail_untracked_days),
                            )
                        }
                    }
                }
            }
        }

        if (analytics.topStreaks.isNotEmpty()) {
            item(key = "streak_top") {
                StatDetailCard {
                    StatDetailCardHeader(
                        title = stringResource(R.string.stats_detail_streak_top_title),
                        icon = Icons.Filled.MilitaryTech,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        analytics.topStreaks.forEachIndexed { idx, seg ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics(mergeDescendants = true) {},
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (idx == 0) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.subContainer
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (idx == 0) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pluralStringResource(R.plurals.stats_days_plural, seg.days, seg.days),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${seg.startDate.format(dateFormatter)} – ${seg.endDate.format(dateFormatter)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                if (seg.isCurrent) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.stats_detail_streak_current_badge),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "streak_milestones") {
            StatScaleCard(
                title = stringResource(R.string.stats_detail_streak_milestones_title),
                icon = Icons.Filled.EmojiEvents,
                headerTint = MaterialTheme.colorScheme.primary,
                items = milestones.map { days ->
                    val completed = currentStreakDays >= days
                    val isNext = days == nextMilestone
                    val pct = ((currentStreakDays.toFloat() / days.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
                    StatScaleItem(
                        title = pluralStringResource(R.plurals.stats_days_plural, days, days),
                        trailingText = if (completed) {
                            stringResource(R.string.stats_sheet_who_completed)
                        } else {
                            "$pct%"
                        },
                        dotColor = MaterialTheme.colorScheme.primary,
                        isCompleted = completed,
                        isActive = isNext,
                    )
                },
            )
        }

        item(key = "streak_about") {
            SheetHint(stringResource(R.string.stats_sheet_streak_science_desc))
        }
    }
}

@Composable
private fun StreakGridLegendItem(
    dotColor: Color,
    label: String,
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@PreviewLightDark
@Composable
private fun StreakDetailScreenPreview() {
    AppTheme {
        val today = LocalDate.of(2026, 6, 20)
        val recent = (27 downTo 0).map { ago ->
            val d = today.minusDays(ago.toLong())
            val smoked = ago in listOf(13, 18, 22)
            DayCleanStatus(date = d, count = if (smoked) 2 else 0, isClean = !smoked, isTracked = true)
        }
        StreakDetailScreen(
            currentStreakDays = 12,
            longestStreakDays = 19,
            analytics = StreakDetailAnalytics(
                recentDays = recent,
                cleanDaysInWindow = 25,
                trackedDaysInWindow = 28,
                topStreaks = listOf(
                    StreakSegment(19, today.minusDays(45), today.minusDays(27), isCurrent = false),
                    StreakSegment(12, today.minusDays(11), today, isCurrent = true),
                ),
            ),
            onBack = {},
        )
    }
}
