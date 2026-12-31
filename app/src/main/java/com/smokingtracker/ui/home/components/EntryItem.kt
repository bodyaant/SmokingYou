package com.smokingtracker.ui.home.components

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import com.smokingtracker.domain.statistics.EntryPacingStatus
import com.smokingtracker.ui.components.triggers.getTriggerIcon
import com.smokingtracker.ui.components.triggers.resolveTriggerLabel
import com.smokingtracker.ui.theme.ResistedDark
import com.smokingtracker.ui.theme.ResistedLight
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter

@Preview(showBackground = true)
@Composable
fun EntryItemPreview() {
    EntryItem()
}

@Immutable
private data class EntryItemColors(
    val isDark: Boolean,
    val accentColor: Color,
    val cardBgColor: Color,
    val timePillBg: Color,
    val timePillContent: Color,
    val triggerChipBg: Color,
    val triggerChipContent: Color,
    val resistedContainer: Color,
    val resistedOnContainer: Color,
)

@Composable
private fun resolveEntryItemColors(
    index: Int,
    isResisted: Boolean,
    isOverLimit: Boolean,
    hasTrigger: Boolean,
): EntryItemColors {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val (accentColor, accentContainer, onAccentContainer) = when (index % 3) {
        0 -> Triple(colorScheme.tertiary, colorScheme.tertiaryContainer, colorScheme.onTertiaryContainer)
        1 -> Triple(colorScheme.secondary, colorScheme.secondaryContainer, colorScheme.onSecondaryContainer)
        else -> Triple(colorScheme.primary, colorScheme.primaryContainer, colorScheme.onPrimaryContainer)
    }
    val resisted = if (isDark) ResistedDark else ResistedLight
    return EntryItemColors(
        isDark = isDark,
        accentColor = accentColor,
        cardBgColor = when {
            isResisted -> resisted.surface
            isOverLimit -> colorScheme.errorContainer
                .copy(alpha = if (isDark) 0.28f else 0.32f)
                .compositeOver(colorScheme.surfaceContainer)
            else -> colorScheme.surfaceContainer
        },
        timePillBg = when {
            isResisted -> resisted.container
            isOverLimit -> colorScheme.errorContainer
            else -> accentContainer
        },
        timePillContent = when {
            isResisted -> resisted.onContainer
            isOverLimit -> colorScheme.onErrorContainer
            else -> onAccentContainer
        },
        triggerChipBg = when {
            isResisted -> resisted.container.copy(alpha = 0.6f)
            isOverLimit -> colorScheme.errorContainer.copy(alpha = if (isDark) 0.35f else 0.45f)
            hasTrigger -> accentContainer.copy(alpha = 0.35f)
            else -> colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        triggerChipContent = when {
            isResisted -> resisted.onContainer
            isOverLimit -> colorScheme.error
            hasTrigger -> accentColor
            else -> colorScheme.onSurfaceVariant
        },
        resistedContainer = resisted.container,
        resistedOnContainer = resisted.onContainer,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EntryItem(
    entryTime: Long = System.currentTimeMillis(),
    prevEntryTime: Long? = null,
    isResisted: Boolean = false,
    isOverLimit: Boolean = false,
    pacingStatus: EntryPacingStatus? = null,
    index: Int = 0,
    trigger: String? = null,
    allTriggers: List<TriggerItem> = remember { TriggerType.allEntries().map { TriggerItem.fromBuiltIn(it) } },
    vibrationEnabled: Boolean = true,
    onDelete: () -> Unit = {},
    onEdit: (Long) -> Unit = {},
    onUpdateTrigger: (String?) -> Unit = {},
    shape: Shape = MaterialTheme.shapes.extraLarge,
) {
    val locale = LocalLocale.current.platformLocale
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val timeStr = remember(entryTime, locale, is24Hour) {
        LocalizedDateTimeFormatter.formatTime(entryTime, locale, is24Hour)
    }
    var isExpanded by rememberSaveable(entryTime) { mutableStateOf(false) }
    var showTimePicker by rememberSaveable(entryTime) { mutableStateOf(false) }
    val motion = MaterialTheme.motionScheme
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = motion.fastSpatialSpec(),
        label = "chevron_rotation",
    )

    if (showTimePicker) {
        EntryEditTimeDialog(
            entryTime = entryTime,
            is24Hour = is24Hour,
            vibrationEnabled = vibrationEnabled,
            onDismissRequest = { showTimePicker = false },
            onConfirmEdit = { editedMillis ->
                onEdit(editedMillis)
                showTimePicker = false
            },
        )
    }

    val colors = resolveEntryItemColors(
        index = index,
        isResisted = isResisted,
        isOverLimit = isOverLimit,
        hasTrigger = trigger != null,
    )

    Card(
        onClick = { isExpanded = !isExpanded },
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.cardBgColor),
        shape = shape,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.md),
        ) {
            EntryItemHeaderRow(
                timeStr = timeStr,
                entryTime = entryTime,
                prevEntryTime = prevEntryTime,
                isResisted = isResisted,
                isOverLimit = isOverLimit,
                pacingStatus = pacingStatus,
                trigger = trigger,
                colors = colors,
                isExpanded = isExpanded,
                chevronRotation = chevronRotation,
                onTimeClick = { showTimePicker = true },
                onToggleExpand = { isExpanded = !isExpanded },
            )
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
            ) {
                EntryItemExpandedPanel(
                    timeStr = timeStr,
                    trigger = trigger,
                    allTriggers = allTriggers,
                    vibrationEnabled = vibrationEnabled,
                    onEditTimeClick = { showTimePicker = true },
                    onUpdateTrigger = onUpdateTrigger,
                    onDelete = onDelete,
                )
            }
        }
    }
}

@Composable
private fun EntryItemHeaderRow(
    timeStr: String,
    entryTime: Long,
    prevEntryTime: Long?,
    isResisted: Boolean,
    isOverLimit: Boolean,
    pacingStatus: EntryPacingStatus?,
    trigger: String?,
    colors: EntryItemColors,
    isExpanded: Boolean,
    chevronRotation: Float,
    onTimeClick: () -> Unit,
    onToggleExpand: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Surface(
            onClick = onTimeClick,
            shape = CircleShape,
            color = colors.timePillBg,
            contentColor = colors.timePillContent,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
            ) {
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        EntryStatusChips(
            modifier = Modifier.weight(1f),
            isResisted = isResisted,
            isOverLimit = isOverLimit,
            trigger = trigger,
            colors = colors,
        )
        if (!isResisted) {
            EntryIntervalBadge(
                entryTime = entryTime,
                prevEntryTime = prevEntryTime,
                isOverLimit = isOverLimit,
                pacingStatus = pacingStatus,
                colors = colors,
            )
        }
        IconButton(onClick = onToggleExpand) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(if (isExpanded) R.string.btn_collapse else R.string.btn_expand),
                modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
            )
        }
    }
}

@Composable
private fun EntryStatusChips(
    modifier: Modifier = Modifier,
    isResisted: Boolean,
    isOverLimit: Boolean,
    trigger: String?,
    colors: EntryItemColors,
) {
    val colorScheme = MaterialTheme.colorScheme
    val triggerLabel = trigger?.takeIf { it.isNotBlank() }?.let { resolveTriggerLabel(it) }
        ?: if (isResisted) stringResource(R.string.mindful_pause_resisted) else stringResource(R.string.trigger_none)

    // Middle slot takes leftover width; trigger chip shrinks first, interval text and expand button keep their size.
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (isResisted) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = colors.resistedContainer.copy(alpha = 0.6f),
                contentColor = colors.resistedOnContainer,
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = if (!trigger.isNullOrBlank()) {
                            "${stringResource(R.string.mindful_pause_resisted)} · $triggerLabel"
                        } else {
                            stringResource(R.string.mindful_pause_resisted)
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else if (!isOverLimit || trigger != null) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = colors.triggerChipBg,
                contentColor = colors.triggerChipContent,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = if (isOverLimit) 105.dp else 145.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Icon(
                        imageVector = getTriggerIcon(trigger),
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = triggerLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (isOverLimit) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = colorScheme.errorContainer.copy(alpha = if (colors.isDark) 0.45f else 0.6f),
                contentColor = colorScheme.error,
                modifier = Modifier.widthIn(max = 120.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.entry_over_limit_badge),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryIntervalBadge(
    entryTime: Long,
    prevEntryTime: Long?,
    isOverLimit: Boolean,
    pacingStatus: EntryPacingStatus?,
    colors: EntryItemColors,
) {
    val colorScheme = MaterialTheme.colorScheme
    if (prevEntryTime == null) {
        Text(
            text = stringResource(R.string.first_of_the_day),
            style = MaterialTheme.typography.bodySmall,
            color = if (isOverLimit) colorScheme.error.copy(alpha = 0.85f) else colors.accentColor.copy(alpha = 0.85f),
            maxLines = 1,
        )
        return
    }

    val (hours, minutes) = remember(entryTime, prevEntryTime) {
        EntryItemHelpers.decomposeIntervalHoursMinutes(entryTime, prevEntryTime)
    }
    val intervalStr = if (hours > 0) {
        stringResource(R.string.time_over_limit_hm, hours, minutes)
    } else {
        stringResource(R.string.time_over_limit_m, minutes)
    }
    val showPacingBadge = !isOverLimit && pacingStatus != null
    val intervalColor = when {
        isOverLimit -> colorScheme.error.copy(alpha = 0.8f)
        pacingStatus == EntryPacingStatus.ON_PACE -> colors.resistedOnContainer
        pacingStatus == EntryPacingStatus.EARLY -> colorScheme.tertiary
        else -> colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        if (showPacingBadge) {
            Icon(
                imageVector = if (pacingStatus == EntryPacingStatus.ON_PACE) {
                    Icons.Filled.CheckCircle
                } else {
                    Icons.Filled.Schedule
                },
                contentDescription = null,
                tint = intervalColor,
                modifier = Modifier.size(13.dp),
            )
        }
        Text(
            text = intervalStr,
            style = MaterialTheme.typography.bodySmall,
            color = intervalColor,
            maxLines = 1,
        )
    }
}
