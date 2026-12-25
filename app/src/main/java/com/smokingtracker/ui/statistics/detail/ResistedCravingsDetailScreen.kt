package com.smokingtracker.ui.statistics.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.ResistedDetailAnalytics
import com.smokingtracker.domain.statistics.TriggerCount
import com.smokingtracker.ui.components.statistics.formatMinutesShort
import com.smokingtracker.ui.components.triggers.resolveTriggerLabel
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ResistedCravingsDetailScreen(
    resistedCount: Int,
    resistedMoneySaved: Float,
    resistedLifeMinutes: Int,
    currencySymbol: String,
    analytics: ResistedDetailAnalytics,
    isSmokeFreeMode: Boolean = false,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val formattedMoney = remember(resistedMoneySaved, currencySymbol, locale) {
        com.smokingtracker.util.CurrencyFormatter.formatMoney(resistedMoneySaved, currencySymbol, locale, decimals = 2)
    }
    val formattedLife = remember(resistedLifeMinutes, context) {
        formatMinutesShort(resistedLifeMinutes, context)
    }

    StatDetailScaffold(
        title = stringResource(R.string.stats_sheet_resisted_title),
        onBack = onBack,
    ) {
        item(key = "resisted_hero") {
            StatHeroCard(
                value = "$resistedCount",
                label = stringResource(R.string.stats_sheet_resisted_count_label),
                icon = Icons.Filled.Shield,
                badgeText = stringResource(R.string.mindful_pause_header),
                iconShape = MaterialShapes.Cookie9Sided.toShape(),
            )
        }

        if (resistedCount > 0) {
            item(key = "resisted_impact_pair") {
                StatMetricPairRow(
                    firstValue = formattedMoney,
                    firstLabel = stringResource(R.string.stats_money_saved),
                    secondValue = formattedLife,
                    secondLabel = stringResource(R.string.stats_life_saved),
                    firstColor = MaterialTheme.colorScheme.secondary,
                    secondColor = MaterialTheme.colorScheme.tertiary,
                )
            }
        }

        item(key = "resisted_periods") {
            val scheme = MaterialTheme.colorScheme
            val counts = listOf(
                analytics.nightCount,
                analytics.morningCount,
                analytics.afternoonCount,
                analytics.eveningCount,
            )
            val maxPeriod = counts.maxOrNull() ?: 0

            StatPillBarChartCard(
                title = stringResource(R.string.stats_detail_resisted_by_time_title),
                icon = Icons.Filled.Schedule,
                bars = listOf(
                    StatPillBarEntry(
                        label = stringResource(R.string.stats_detail_period_night_short),
                        valueText = "${analytics.nightCount}",
                        value = analytics.nightCount.toFloat(),
                        color = scheme.tertiary,
                        highlighted = maxPeriod > 0 && analytics.nightCount == maxPeriod,
                        icon = Icons.Filled.Bedtime,
                    ),
                    StatPillBarEntry(
                        label = stringResource(R.string.stats_detail_period_morning_short),
                        valueText = "${analytics.morningCount}",
                        value = analytics.morningCount.toFloat(),
                        color = scheme.secondaryContainer,
                        highlighted = maxPeriod > 0 && analytics.morningCount == maxPeriod,
                        icon = Icons.Filled.WbTwilight,
                    ),
                    StatPillBarEntry(
                        label = stringResource(R.string.stats_detail_period_afternoon_short),
                        valueText = "${analytics.afternoonCount}",
                        value = analytics.afternoonCount.toFloat(),
                        color = scheme.primary,
                        highlighted = maxPeriod > 0 && analytics.afternoonCount == maxPeriod,
                        icon = Icons.Filled.WbSunny,
                    ),
                    StatPillBarEntry(
                        label = stringResource(R.string.stats_detail_period_evening_short),
                        valueText = "${analytics.eveningCount}",
                        value = analytics.eveningCount.toFloat(),
                        color = scheme.secondary,
                        highlighted = maxPeriod > 0 && analytics.eveningCount == maxPeriod,
                        icon = Icons.Filled.NightsStay,
                    ),
                ),
                emptyText = stringResource(R.string.stats_no_data_desc),
            )
        }

        if (analytics.topTriggers.isNotEmpty()) {
            item(key = "resisted_triggers") {
                val maxTrig = analytics.topTriggers.maxOf { it.count }.coerceAtLeast(1)
                StatDetailCard {
                    StatDetailCardHeader(
                        title = stringResource(R.string.stats_detail_resisted_top_triggers_title),
                        icon = Icons.Filled.Bolt,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        analytics.topTriggers.forEach { item ->
                            val displayName = resolveTriggerLabel(item.key)
                            val fraction = (item.count.toFloat() / maxTrig.toFloat()).coerceIn(0.08f, 1f)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics(mergeDescendants = true) {},
                                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${item.count}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "resisted_about") {
            SheetHint(
                text = stringResource(R.string.stats_sheet_resisted_technique_desc),
                secondaryText = if (isSmokeFreeMode && resistedCount > 0) {
                    stringResource(R.string.stats_resisted_equivalent_hint)
                } else {
                    null
                },
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ResistedCravingsDetailScreenPreview() {
    AppTheme {
        ResistedCravingsDetailScreen(
            resistedCount = 34,
            resistedMoneySaved = 340f,
            resistedLifeMinutes = 374,
            currencySymbol = "₽",
            analytics = ResistedDetailAnalytics(
                nightCount = 2,
                morningCount = 9,
                afternoonCount = 15,
                eveningCount = 8,
                last7Days = emptyList(),
                topTriggers = listOf(
                    TriggerCount("Stress", 14),
                    TriggerCount("Food/Coffee", 10),
                    TriggerCount("Boredom", 6),
                ),
            ),
            onBack = {},
        )
    }
}
