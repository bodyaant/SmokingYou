package com.smokingtracker.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.ui.components.triggers.getTriggerIcon
import com.smokingtracker.ui.components.triggers.resolveTriggerLabel
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing

@Composable
internal fun EntryItemExpandedPanel(
    timeStr: String,
    trigger: String?,
    allTriggers: List<TriggerItem>,
    vibrationEnabled: Boolean,
    onEditTimeClick: () -> Unit,
    onUpdateTrigger: (String?) -> Unit,
    onDelete: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = Spacing.xxs),
            color = colorScheme.outlineVariant.copy(alpha = 0.25f),
        )
        EntryEditTimeRow(timeStr = timeStr, onClick = onEditTimeClick)
        Text(
            text = stringResource(R.string.edit_reason_label),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(start = Spacing.xs, end = Spacing.xs, top = Spacing.xxs)
                .semantics { heading() },
        )
        EntryTriggerGrid(
            trigger = trigger,
            allTriggers = allTriggers,
            vibrationEnabled = vibrationEnabled,
            onUpdateTrigger = onUpdateTrigger,
        )
        EntryDeleteRow(onDelete = onDelete)
    }
}

@Composable
private fun EntryEditTimeRow(
    timeStr: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = colorScheme.surfaceVariant.copy(alpha = 0.45f),
        contentColor = colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Filled.AccessTime,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.edit_time_label),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = colorScheme.primary,
                )
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun EntryTriggerGrid(
    trigger: String?,
    allTriggers: List<TriggerItem>,
    vibrationEnabled: Boolean,
    onUpdateTrigger: (String?) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val chunkedTriggers = remember(allTriggers, trigger) {
        EntryItemHelpers.resolveDisplayTriggers(allTriggers, trigger).chunked(2)
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        chunkedTriggers.forEach { rowTriggers ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                rowTriggers.forEach { triggerItem ->
                    val isSelected = trigger != null && trigger.equals(triggerItem.key, ignoreCase = true)
                    Surface(
                        onClick = {
                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                            onUpdateTrigger(EntryItemHelpers.resolveNextTriggerSelection(trigger, triggerItem.key))
                        },
                        shape = MaterialTheme.shapes.large,
                        color = if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        contentColor = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = getTriggerIcon(triggerItem.key),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.width(Spacing.sm))
                            Text(
                                text = resolveTriggerLabel(triggerItem.key),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (rowTriggers.size < 2) {
                    repeat(2 - rowTriggers.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryDeleteRow(onDelete: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onDelete,
        shape = MaterialTheme.shapes.large,
        color = colorScheme.errorContainer.copy(alpha = 0.4f),
        contentColor = colorScheme.error,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
            Text(
                text = stringResource(R.string.delete_entry),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}
