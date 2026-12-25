package com.smokingtracker.ui.components.charts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DayDetailCard(
    dateFormatted: String,
    count: Int,
    dailyLimit: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.largeIncreased,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    canGoPrev: Boolean = false,
    canGoNext: Boolean = false,
    onPrev: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    vibrationEnabled: Boolean = true,
    cost: Float = 0f,
    currency: String = "",
    avgIntervalMinutes: Int? = null,
    topTrigger: String? = null,
    title: String = stringResource(R.string.chart_selected_day),
    isSmokeFreeMode: Boolean = false,
    isDayGranularity: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val isCleanDay = !isSmokeFreeMode && isDayGranularity && count == 0
    val isLimitApplicable = !isSmokeFreeMode && dailyLimit > 0
    val isOverLimit = isLimitApplicable && count > dailyLimit
    val withinLimit = isLimitApplicable && count <= dailyLimit

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                    Text(
                        text = dateFormatted,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onPrev != null) {
                        IconButton(
                            onClick = {
                                HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                                onPrev()
                            },
                            enabled = canGoPrev,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.btn_previous),
                                modifier = Modifier.size(20.dp),
                                tint = if (canGoPrev) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                },
                            )
                        }
                    }
                    if (onNext != null) {
                        IconButton(
                            onClick = {
                                HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                                onNext()
                            },
                            enabled = canGoNext,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.btn_next),
                                modifier = Modifier.size(20.dp),
                                tint = if (canGoNext) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                },
                            )
                        }
                    }
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.btn_close),
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            val palette = rememberChartColorPalette()
            val (badgeBg, badgeFg, badgeText, badgeIcon) = when {
                isSmokeFreeMode -> Quadruple(
                    if (count > 0) palette.primaryContainer else palette.surfaceContainerHighest,
                    if (count > 0) palette.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    stringResource(R.string.graph_resisted_count_badge, count),
                    Icons.Default.Shield,
                )
                isCleanDay -> Quadruple(
                    palette.cleanDayContainer,
                    palette.onCleanDayContainer,
                    stringResource(R.string.chart_clean_day),
                    Icons.Rounded.Star,
                )
                isOverLimit -> Quadruple(
                    palette.errorContainer,
                    palette.onErrorContainer,
                    stringResource(R.string.graph_over_limit_badge, count - dailyLimit),
                    Icons.Default.LocalFireDepartment,
                )
                withinLimit -> Quadruple(
                    palette.primaryContainer,
                    palette.onPrimaryContainer,
                    stringResource(R.string.graph_within_limit_badge),
                    Icons.Default.Shield,
                )
                else -> Quadruple(
                    palette.surfaceContainerHighest,
                    MaterialTheme.colorScheme.onSurface,
                    stringResource(R.string.history_cigs_count_format, count.toString()),
                    Icons.Default.AccessTime,
                )
            }

            Surface(
                shape = CircleShape,
                color = badgeBg,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg,
                    )
                }
            }

            val currencySymbol = remember(currency) { currencySymbol(currency) }
            val locale = LocalLocale.current.platformLocale

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachMoney,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(if (isSmokeFreeMode) R.string.day_detail_saved else R.string.day_detail_cost),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = when {
                            isSmokeFreeMode && count == 0 -> "–"
                            cost > 0f -> com.smokingtracker.util.CurrencyFormatter.formatMoney(cost, currencySymbol, locale, decimals = 1)
                            else -> com.smokingtracker.util.CurrencyFormatter.formatMoney(0f, currencySymbol, locale, decimals = 0)
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                VerticalDivider(
                    modifier = Modifier.height(28.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.day_detail_interval),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val intervalText = if (avgIntervalMinutes != null && avgIntervalMinutes > 0) {
                        val h = avgIntervalMinutes / 60
                        val m = avgIntervalMinutes % 60
                        if (h > 0) {
                            stringResource(R.string.format_hours_minutes, h, m)
                        } else {
                            stringResource(R.string.format_minutes_only, m)
                        }
                    } else {
                        "–"
                    }
                    Text(
                        text = intervalText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                VerticalDivider(
                    modifier = Modifier.height(28.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.day_detail_triggers),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = topTrigger ?: stringResource(R.string.day_detail_no_triggers),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
