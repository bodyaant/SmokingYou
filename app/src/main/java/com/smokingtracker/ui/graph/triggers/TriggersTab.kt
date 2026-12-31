package com.smokingtracker.ui.graph.triggers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.ui.components.triggers.calculateTriggerPeriodAnalytics
import com.smokingtracker.ui.components.triggers.cards.TopTriggerHeroCard
import com.smokingtracker.ui.components.triggers.cards.TriggerKpiRow
import com.smokingtracker.ui.components.triggers.cards.TriggerTimeDistributionCard
import com.smokingtracker.ui.components.triggers.cards.TriggerTrendBadge
import com.smokingtracker.ui.components.triggers.getTriggerIcon
import com.smokingtracker.ui.components.triggers.models.TriggerPeriodAnalytics
import com.smokingtracker.ui.components.triggers.models.TriggerTrendData
import com.smokingtracker.ui.components.triggers.models.TriggerTrendType
import com.smokingtracker.ui.components.triggers.resolveTriggerLabel
import com.smokingtracker.ui.components.triggers.sheets.TriggerDetailBottomSheet
import com.smokingtracker.ui.designsystem.SettingsRow
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.graph.models.TriggerPeriod
import com.smokingtracker.ui.navigation.LocalBottomBarClearance
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TriggersTab(
    triggerEntities: List<SmokingEntryEntity>,
    onOpenTriggerManagement: () -> Unit = {},
    vibrationEnabled: Boolean = true,
    isSmokeFreeMode: Boolean = false,
    nowMillis: Long = 0L,
) {
    var selectedPeriod by rememberSaveable { mutableStateOf(TriggerPeriod.ALL_TIME) }
    var selectedDetailTriggerKey by rememberSaveable { mutableStateOf<String?>(null) }
    val haptic = LocalHapticFeedback.current

    val hasAnyTaggedTriggers = remember(triggerEntities) {
        triggerEntities.any { !it.trigger.isNullOrBlank() }
    }

    if (!hasAnyTaggedTriggers) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = Spacing.xxl,
                    end = Spacing.xxl,
                    top = Spacing.xxl,
                    bottom = LocalBottomBarClearance.current + Spacing.lg,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                ContainerIcon(
                    icon = Icons.Filled.Psychology,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    backdropColor = MaterialTheme.colorScheme.primaryContainer,
                    size = 64.dp,
                )
                Spacer(modifier = Modifier.height(Spacing.lg))
                Text(
                    text = stringResource(R.string.triggers_no_data_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(modifier = Modifier.height(Spacing.sm))
                Text(
                    text = stringResource(R.string.triggers_no_data_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(Spacing.xl))
                FilledTonalButton(
                    onClick = onOpenTriggerManagement,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(text = stringResource(R.string.trigger_manage_title))
                }
            }
        }
        return
    }

    val isInspectionMode = LocalInspectionMode.current
    val analytics by produceState<TriggerPeriodAnalytics?>(
        initialValue = if (isInspectionMode) {
            calculateTriggerPeriodAnalytics(
                allEntities = triggerEntities,
                period = selectedPeriod,
                nowMillis = if (nowMillis > 0L) nowMillis else System.currentTimeMillis(),
            )
        } else {
            null
        },
        triggerEntities,
        selectedPeriod,
        nowMillis,
    ) {
        value = withContext(Dispatchers.Default) {
            calculateTriggerPeriodAnalytics(
                allEntities = triggerEntities,
                period = selectedPeriod,
                nowMillis = if (nowMillis > 0L) nowMillis else System.currentTimeMillis(),
            )
        }
    }
    val currentAnalytics = analytics

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            top = Spacing.sm,
            bottom = LocalBottomBarClearance.current + Spacing.lg,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "trigger_period_chips") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                TriggerPeriod.entries.forEach { period ->
                    val isSelected = period == selectedPeriod
                    val labelText = stringResource(
                        when (period) {
                            TriggerPeriod.WEEK -> R.string.trigger_period_week
                            TriggerPeriod.MONTH -> R.string.trigger_period_month
                            TriggerPeriod.ALL_TIME -> R.string.trigger_period_all
                        },
                    )
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (!isSelected) {
                                HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                                selectedPeriod = period
                            }
                        },
                        label = {
                            Text(
                                text = labelText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        },
                        shape = CircleShape,
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .semantics { role = Role.RadioButton },
                    )
                }
            }
        }

        if (currentAnalytics != null && currentAnalytics.taggedEntriesCount == 0) {
            item(key = "trigger_no_data_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        ContainerIcon(
                            icon = Icons.Filled.EventBusy,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            backdropColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            size = 48.dp,
                        )
                        Spacer(modifier = Modifier.height(Spacing.md))
                        Text(
                            text = stringResource(R.string.triggers_period_no_data),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else if (currentAnalytics != null) {
            currentAnalytics.topTrigger?.let { top ->
                item(key = "trigger_top_hero") {
                    TopTriggerHeroCard(
                        triggerKey = top.key,
                        triggerName = resolveTriggerLabel(top.key),
                        count = top.count,
                        percent = top.percent,
                        peakPeriodResId = currentAnalytics.topTriggerPeakPeriodResId,
                        trend = top.trend,
                        onClick = { selectedDetailTriggerKey = top.key },
                        isSmokeFreeMode = isSmokeFreeMode,
                    )
                }
            }

            item(key = "trigger_kpi_row") {
                TriggerKpiRow(
                    taggedCount = currentAnalytics.taggedEntriesCount,
                    totalEntriesInPeriod = currentAnalytics.totalEntriesInPeriod,
                    coveragePercent = currentAnalytics.coveragePercent,
                    uniqueTriggersCount = currentAnalytics.sortedTriggers.size,
                )
            }

            item(key = "trigger_time_distribution") {
                TriggerTimeDistributionCard(
                    dominants = currentAnalytics.quadrantDominants,
                    onTriggerSelected = { selectedDetailTriggerKey = it },
                )
            }

            item(key = "trigger_list_section") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(
                        text = stringResource(
                            if (isSmokeFreeMode) R.string.triggers_craving_title else R.string.triggers_title,
                        ),
                        first = true,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        currentAnalytics.sortedTriggers.forEachIndexed { index, item ->
                            key(item.key) {
                                val itemShape = ListItemDefaults.segmentedShapes(index, currentAnalytics.sortedTriggers.size).shape
                                val triggerName = resolveTriggerLabel(item.key)

                                Card(
                                    onClick = { selectedDetailTriggerKey = item.key },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = itemShape,
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                ContainerIcon(
                                                    icon = getTriggerIcon(item.key),
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    backdropColor = MaterialTheme.colorScheme.primaryContainer,
                                                    size = 40.dp,
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Text(
                                                        text = triggerName,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false),
                                                    )
                                                    if (item.trend.type != TriggerTrendType.NONE && item.trend.type != TriggerTrendType.SAME) {
                                                        TriggerTrendBadge(trend = item.trend, isSmokeFreeMode = isSmokeFreeMode)
                                                    }
                                                }
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                                modifier = Modifier.padding(start = Spacing.sm),
                                            ) {
                                                Text(
                                                    text = item.count.toString(),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                                Text(
                                                    text = "· ${item.percent}%",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        AnimatedTriggerProgressBar(
                                            targetProgress = item.share,
                                            modifier = Modifier.fillMaxWidth(),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "trigger_manage_row") {
            SettingsRow(
                title = stringResource(R.string.trigger_manage_title),
                supporting = stringResource(R.string.trigger_manage_desc),
                icon = Icons.Filled.Tune,
                index = 0,
                count = 1,
                onClick = onOpenTriggerManagement,
                trailing = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    )
                },
            )
        }
    }

    if (currentAnalytics != null) {
        selectedDetailTriggerKey?.let { detailKey ->
            val summary = currentAnalytics.sortedTriggers.find { it.key == detailKey }
            val detailTrend = summary?.trend ?: TriggerTrendData(TriggerTrendType.NONE, 0)
            TriggerDetailBottomSheet(
                triggerKey = detailKey,
                filteredEntities = currentAnalytics.filteredTaggedEntities,
                allFilteredTotalCount = currentAnalytics.taggedEntriesCount,
                trend = detailTrend,
                vibrationEnabled = vibrationEnabled,
                onDismissRequest = { selectedDetailTriggerKey = null },
                isSmokeFreeMode = isSmokeFreeMode,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun TriggersTabPopulatedPreview() {
    val now = System.currentTimeMillis()
    val day = 24L * 60L * 60L * 1000L
    val hour = 60L * 60L * 1000L
    val sample = listOf(
        SmokingEntryEntity(id = 1, timestamp = now - 2 * hour, trigger = "Stress"),
        SmokingEntryEntity(id = 2, timestamp = now - 4 * hour, trigger = "Stress"),
        SmokingEntryEntity(id = 3, timestamp = now - 1 * day, trigger = "Food/Coffee"),
        SmokingEntryEntity(id = 4, timestamp = now - 2 * day, trigger = "Boredom"),
        SmokingEntryEntity(id = 5, timestamp = now - 3 * day, trigger = "Social"),
        SmokingEntryEntity(id = 6, timestamp = now - 4 * day, trigger = null),
    )
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            TriggersTab(triggerEntities = sample)
        }
    }
}

@PreviewLightDark
@Composable
private fun TriggersTabEmptyPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            TriggersTab(triggerEntities = emptyList(), isSmokeFreeMode = true)
        }
    }
}
