package com.smokingtracker.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.domain.home.HomeDayMetrics

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ColumnScope.HomeEntriesList(
    metrics: HomeDayMetrics,
    activeTriggers: List<TriggerItem>,
    isSmokeFreeMode: Boolean,
    canGoNext: Boolean,
    navBarClearance: Dp,
    fabListClearance: Dp,
    vibrationEnabled: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onDeleteEntry: (SmokingEntryEntity) -> Unit,
    onEditEntry: (SmokingEntryEntity, Long) -> Unit,
    onUpdateEntryTrigger: (SmokingEntryEntity, String?) -> Unit,
) {
    val entities = metrics.selectedDateAllEntities
    val entriesListState = rememberLazyListState()
    val latestEntryId = entities.firstOrNull()?.id
    LaunchedEffect(latestEntryId) {
        if (entities.isNotEmpty()) {
            entriesListState.animateScrollToItem(0)
        }
    }

    if (entities.isEmpty()) {
        HomeEmptyState(
            canGoNext = canGoNext,
            onPreviousDay = onPreviousDay,
            onNextDay = onNextDay,
            isSmokeFreeMode = isSmokeFreeMode,
            vibrationEnabled = vibrationEnabled,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = navBarClearance),
        )
    } else {
        LazyColumn(
            state = entriesListState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = fabListClearance),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            itemsIndexed(
                items = entities,
                key = { _, entity -> entity.id },
            ) { index, entity ->
                SwipeableEntryItem(
                    entryTime = entity.timestamp,
                    prevEntryTime = metrics.prevSmokedTimestampByEntryId[entity.id],
                    isResisted = entity.isResisted,
                    isOverLimit = entity.id in metrics.overLimitEntryIds,
                    pacingStatus = metrics.pacingStatusByEntryId[entity.id],
                    index = index,
                    trigger = entity.trigger,
                    allTriggers = activeTriggers,
                    vibrationEnabled = vibrationEnabled,
                    onDelete = { onDeleteEntry(entity) },
                    onEdit = { newTime -> onEditEntry(entity, newTime) },
                    shape = ListItemDefaults.segmentedShapes(index, entities.size).shape,
                    onUpdateTrigger = { newTrigger -> onUpdateEntryTrigger(entity, newTrigger) },
                )
            }
        }
    }
}
