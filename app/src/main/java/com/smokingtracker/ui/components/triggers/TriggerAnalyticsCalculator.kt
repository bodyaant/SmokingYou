package com.smokingtracker.ui.components.triggers

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.ui.components.triggers.models.QuadrantDominantTrigger
import com.smokingtracker.ui.components.triggers.models.TriggerCountSummary
import com.smokingtracker.ui.components.triggers.models.TriggerPeriodAnalytics
import com.smokingtracker.ui.components.triggers.models.TriggerTrendData
import com.smokingtracker.ui.components.triggers.models.TriggerTrendType
import com.smokingtracker.ui.graph.models.TriggerPeriod
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

fun canonicalTriggerKey(raw: String): String = TriggerItem.canonicalKey(raw)

fun resolveTriggerDisplayName(
    rawKey: String,
    resolveBuiltIn: (TriggerType) -> String
): String {
    if (rawKey.startsWith(TriggerItem.CUSTOM_KEY_PREFIX)) {
        return rawKey.removePrefix(TriggerItem.CUSTOM_KEY_PREFIX)
    }
    return TriggerType.fromKey(rawKey)?.let(resolveBuiltIn) ?: rawKey
}

@Composable
fun resolveTriggerLabel(rawKey: String): String {
    val builtIn = if (!rawKey.startsWith(TriggerItem.CUSTOM_KEY_PREFIX)) {
        TriggerType.fromKey(rawKey)
    } else {
        null
    }
    return builtIn?.let { stringResource(it.labelResId) }
        ?: rawKey.removePrefix(TriggerItem.CUSTOM_KEY_PREFIX)
}

fun getTriggerIcon(triggerKey: String?): ImageVector {
    if (triggerKey == null) return Icons.Filled.SmokingRooms
    if (triggerKey.startsWith(TriggerItem.CUSTOM_KEY_PREFIX)) return Icons.Filled.Psychology
    val trigger = TriggerType.fromKey(triggerKey)
    return when (trigger) {
        TriggerType.STRESS -> Icons.Filled.SentimentDissatisfied
        TriggerType.BOREDOM -> Icons.Filled.HourglassEmpty
        TriggerType.SOCIAL -> Icons.Filled.People
        TriggerType.ROUTINE -> Icons.Filled.Repeat
        TriggerType.FOOD_COFFEE -> Icons.Filled.LocalCafe
        TriggerType.ALCOHOL -> Icons.Filled.LocalBar
        null -> Icons.Filled.Psychology
    }
}

fun getCopingStrategyTip(triggerKey: String): Int {
    if (triggerKey.startsWith(TriggerItem.CUSTOM_KEY_PREFIX)) return R.string.trigger_tip_custom
    val type = TriggerType.fromKey(triggerKey)
    return when (type) {
        TriggerType.STRESS -> R.string.trigger_tip_stress
        TriggerType.BOREDOM -> R.string.trigger_tip_boredom
        TriggerType.SOCIAL -> R.string.trigger_tip_social
        TriggerType.ROUTINE -> R.string.trigger_tip_routine
        TriggerType.FOOD_COFFEE -> R.string.trigger_tip_food_coffee
        TriggerType.ALCOHOL -> R.string.trigger_tip_alcohol
        null -> R.string.trigger_tip_custom
    }
}

fun calculatePeakPeriodForTrigger(entities: List<SmokingEntryEntity>, triggerKey: String): Int? {
    val targetNorm = canonicalTriggerKey(triggerKey).lowercase(Locale.ROOT)
    val relevantEntities = entities.filter { entity ->
        val raw = entity.trigger ?: return@filter false
        canonicalTriggerKey(raw).lowercase(Locale.ROOT) == targetNorm
    }
    if (relevantEntities.isEmpty()) return null

    var night = 0
    var morning = 0
    var afternoon = 0
    var evening = 0

    val cal = Calendar.getInstance()
    relevantEntities.forEach { entity ->
        cal.timeInMillis = entity.timestamp
        when (cal.get(Calendar.HOUR_OF_DAY)) {
            in 0..5 -> night++
            in 6..11 -> morning++
            in 12..17 -> afternoon++
            else -> evening++
        }
    }

    val periods = listOf(
        night to R.string.peak_period_night,
        morning to R.string.peak_period_morning,
        afternoon to R.string.peak_period_afternoon,
        evening to R.string.peak_period_evening
    )

    return periods.maxByOrNull { it.first }?.second
}

fun calculateTriggerTrend(currentCount: Int, previousCount: Int, isPeriodApplicable: Boolean): TriggerTrendData {
    if (!isPeriodApplicable) return TriggerTrendData(TriggerTrendType.NONE, 0)
    if (previousCount == 0 && currentCount > 0) return TriggerTrendData(TriggerTrendType.NEW, currentCount)
    if (currentCount > previousCount) return TriggerTrendData(TriggerTrendType.INCREASED, currentCount - previousCount)
    if (currentCount < previousCount) return TriggerTrendData(TriggerTrendType.DECREASED, previousCount - currentCount)
    return TriggerTrendData(TriggerTrendType.SAME, 0)
}

fun calculateTriggerHourlyDistribution(entities: List<SmokingEntryEntity>, triggerKey: String): List<Int> {
    val targetNorm = canonicalTriggerKey(triggerKey).lowercase(Locale.ROOT)
    val hourly = IntArray(24)
    val cal = Calendar.getInstance()
    entities.forEach { entity ->
        val raw = entity.trigger ?: return@forEach
        if (canonicalTriggerKey(raw).lowercase(Locale.ROOT) == targetNorm) {
            cal.timeInMillis = entity.timestamp
            val h = cal.get(Calendar.HOUR_OF_DAY)
            if (h in 0..23) hourly[h]++
        }
    }
    return hourly.toList()
}

fun calculateQuadrantDominantTriggers(entities: List<SmokingEntryEntity>): List<QuadrantDominantTrigger> {
    val cal = Calendar.getInstance()
    val quadrantBuckets = List(4) { mutableListOf<String>() }
    val displayKeyByNorm = mutableMapOf<String, String>()

    entities.forEach { entity ->
        val raw = entity.trigger ?: return@forEach
        val canonical = canonicalTriggerKey(raw)
        if (canonical.isNotEmpty()) {
            val norm = canonical.lowercase(Locale.ROOT)
            displayKeyByNorm.putIfAbsent(norm, canonical)
            cal.timeInMillis = entity.timestamp
            val q = when (cal.get(Calendar.HOUR_OF_DAY)) {
                in 0..5 -> 0
                in 6..11 -> 1
                in 12..17 -> 2
                else -> 3
            }
            quadrantBuckets[q].add(norm)
        }
    }

    return quadrantBuckets.mapIndexed { index, normsInQuadrant ->
        if (normsInQuadrant.isEmpty()) {
            QuadrantDominantTrigger(index, null, 0, 0)
        } else {
            val counts = normsInQuadrant.groupingBy { it }.eachCount()
            val maxEntry = counts.entries
                .sortedWith(
                    compareByDescending<Map.Entry<String, Int>> { it.value }
                        .thenBy { displayKeyByNorm.getValue(it.key) }
                )
                .firstOrNull()
            QuadrantDominantTrigger(
                quadrantIndex = index,
                triggerKey = maxEntry?.let { displayKeyByNorm.getValue(it.key) },
                count = maxEntry?.value ?: 0,
                totalInQuadrant = normsInQuadrant.size
            )
        }
    }
}

fun calculateTriggerPeriodAnalytics(
    allEntities: List<SmokingEntryEntity>,
    period: TriggerPeriod,
    nowMillis: Long = System.currentTimeMillis()
): TriggerPeriodAnalytics {
    val validEntities = allEntities.filter { it.timestamp in 1L..nowMillis }

    val currentWindowEntities = when (period) {
        TriggerPeriod.WEEK -> {
            val cutoff = nowMillis - 7L * DAY_MILLIS
            validEntities.filter { it.timestamp >= cutoff }
        }
        TriggerPeriod.MONTH -> {
            val cutoff = nowMillis - 30L * DAY_MILLIS
            validEntities.filter { it.timestamp >= cutoff }
        }
        TriggerPeriod.ALL_TIME -> validEntities
    }

    val previousWindowEntities = when (period) {
        TriggerPeriod.WEEK -> {
            val start = nowMillis - 14L * DAY_MILLIS
            val end = nowMillis - 7L * DAY_MILLIS
            validEntities.filter { it.timestamp in start until end }
        }
        TriggerPeriod.MONTH -> {
            val start = nowMillis - 60L * DAY_MILLIS
            val end = nowMillis - 30L * DAY_MILLIS
            validEntities.filter { it.timestamp in start until end }
        }
        TriggerPeriod.ALL_TIME -> emptyList()
    }

    val canonicalKeysByNorm = mutableMapOf<String, String>()
    val currentCountsByNorm = mutableMapOf<String, Int>()
    val filteredTaggedEntities = ArrayList<SmokingEntryEntity>()

    currentWindowEntities.forEach { entity ->
        val raw = entity.trigger ?: return@forEach
        val canonical = canonicalTriggerKey(raw)
        if (canonical.isNotEmpty()) {
            filteredTaggedEntities.add(entity)
            val norm = canonical.lowercase(Locale.ROOT)
            canonicalKeysByNorm.putIfAbsent(norm, canonical)
            currentCountsByNorm[norm] = (currentCountsByNorm[norm] ?: 0) + 1
        }
    }

    val previousCountsByNorm = mutableMapOf<String, Int>()
    previousWindowEntities.forEach { entity ->
        val raw = entity.trigger ?: return@forEach
        val canonical = canonicalTriggerKey(raw)
        if (canonical.isNotEmpty()) {
            val norm = canonical.lowercase(Locale.ROOT)
            previousCountsByNorm[norm] = (previousCountsByNorm[norm] ?: 0) + 1
        }
    }

    val totalEntriesInPeriod = currentWindowEntities.size
    val taggedEntriesCount = filteredTaggedEntities.size
    val coveragePercent = if (totalEntriesInPeriod > 0) {
        ((taggedEntriesCount.toFloat() / totalEntriesInPeriod.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    } else {
        0
    }

    val isPeriodApplicable = period != TriggerPeriod.ALL_TIME
    val sortedTriggers = currentCountsByNorm.entries
        .map { (norm, count) ->
            val key = canonicalKeysByNorm.getValue(norm)
            val share = if (taggedEntriesCount > 0) {
                count.toFloat() / taggedEntriesCount.toFloat()
            } else {
                0f
            }
            val percent = (share * 100f).roundToInt().coerceIn(0, 100)
            val prevCount = previousCountsByNorm[norm] ?: 0
            TriggerCountSummary(
                key = key,
                count = count,
                share = share,
                percent = percent,
                trend = calculateTriggerTrend(count, prevCount, isPeriodApplicable)
            )
        }
        .sortedWith(compareByDescending<TriggerCountSummary> { it.count }.thenBy { it.key })

    val topTrigger = sortedTriggers.firstOrNull()
    val topPeakPeriodResId = topTrigger?.let {
        calculatePeakPeriodForTrigger(filteredTaggedEntities, it.key)
    }
    val quadrantDominants = calculateQuadrantDominantTriggers(filteredTaggedEntities)

    return TriggerPeriodAnalytics(
        period = period,
        totalEntriesInPeriod = totalEntriesInPeriod,
        taggedEntriesCount = taggedEntriesCount,
        coveragePercent = coveragePercent,
        filteredTaggedEntities = filteredTaggedEntities,
        sortedTriggers = sortedTriggers,
        topTrigger = topTrigger,
        topTriggerPeakPeriodResId = topPeakPeriodResId,
        quadrantDominants = quadrantDominants
    )
}
