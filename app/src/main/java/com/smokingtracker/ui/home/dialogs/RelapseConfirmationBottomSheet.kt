package com.smokingtracker.ui.home.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.ui.components.triggers.getTriggerIcon
import com.smokingtracker.ui.components.triggers.resolveTriggerLabel
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RelapseConfirmationBottomSheet(
    visible: Boolean,
    activeTriggers: List<TriggerItem> = emptyList(),
    initialTrigger: String? = null,
    vibrationEnabled: Boolean = true,
    onOneTimeSlip: (String?) -> Unit,
    onSwitchToTracking: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible) return

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var actionTaken by remember { mutableStateOf(false) }
    var chosenTrigger by rememberSaveable(visible, initialTrigger) { mutableStateOf(initialTrigger) }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Surface(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.SmokingRooms,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = stringResource(R.string.relapse_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.relapse_sheet_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            if (activeTriggers.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(
                        text = stringResource(R.string.edit_reason_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(activeTriggers, key = { it.key }) { item ->
                            val isSelected = chosenTrigger != null && chosenTrigger.equals(item.key, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                                    chosenTrigger = if (isSelected) null else item.key
                                },
                                label = { Text(resolveTriggerLabel(item.key)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = getTriggerIcon(item.key),
                                        contentDescription = null,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                val primaryButtonHeight = ButtonDefaults.MediumContainerHeight
                Button(
                    onClick = {
                        if (!actionTaken) {
                            actionTaken = true
                            HapticFeedbackHelper.performNeutralLog(vibrationEnabled, haptic, context)
                            onOneTimeSlip(chosenTrigger)
                        }
                    },
                    shapes = ButtonDefaults.shapesFor(primaryButtonHeight),
                    enabled = !actionTaken,
                    contentPadding = ButtonDefaults.contentPaddingFor(primaryButtonHeight, hasStartIcon = true),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = primaryButtonHeight),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.iconSizeFor(primaryButtonHeight)),
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.iconSpacingFor(primaryButtonHeight)))
                    Text(
                        text = stringResource(R.string.relapse_action_one_time_slip),
                        style = ButtonDefaults.textStyleFor(primaryButtonHeight),
                        textAlign = TextAlign.Center,
                    )
                }

                FilledTonalButton(
                    onClick = {
                        if (!actionTaken) {
                            actionTaken = true
                            HapticFeedbackHelper.performNeutralLog(vibrationEnabled, haptic, context)
                            onSwitchToTracking(chosenTrigger)
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                    enabled = !actionTaken,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.relapse_action_switch_to_tracking),
                        textAlign = TextAlign.Center,
                    )
                }

                TextButton(
                    onClick = {
                        onDismiss()
                    },
                    shapes = ButtonDefaults.shapes(),
                    enabled = !actionTaken,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.dialog_cancel),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
