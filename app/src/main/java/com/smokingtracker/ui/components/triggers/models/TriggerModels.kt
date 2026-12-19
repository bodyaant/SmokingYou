package com.smokingtracker.ui.components.triggers.models

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.ui.graph.models.TriggerPeriod

enum class TriggerTrendType {
    INCREASED,
    DECREASED,
    SAME,
    NEW,
    NONE
}

data class TriggerTrendData(
    val type: TriggerTrendType,
    val delta: Int
)

data class TriggerCountSummary(
    val key: String,
    val count: Int,
    val share: Float,
    val percent: Int,
    val trend: TriggerTrendData
)

data class TriggerPeriodAnalytics(
    val period: TriggerPeriod,
    val totalEntriesInPeriod: Int,
    val taggedEntriesCount: Int,
    val coveragePercent: Int,
    val filteredTaggedEntities: List<SmokingEntryEntity>,
    val sortedTriggers: List<TriggerCountSummary>,
    val topTrigger: TriggerCountSummary?,
    val topTriggerPeakPeriodResId: Int?,
    val quadrantDominants: List<QuadrantDominantTrigger>
)

data class QuadrantDominantTrigger(
    val quadrantIndex: Int,
    val triggerKey: String?,
    val count: Int,
    val totalInQuadrant: Int
)

data class TriggerQuadPart(
    val index: Int,
    val title: String,
    val hours: String,
    val count: Int,
    val icon: ImageVector,
    val color: Color
)
