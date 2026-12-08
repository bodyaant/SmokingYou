package com.smokingtracker.ui

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.TriggerType
import com.smokingtracker.ui.designsystem.AppAlertDialog
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TriggerManagementBottomSheet(
    customTriggers: List<String>,
    disabledDefaultTriggers: Set<String>,
    onAddCustomTrigger: (String, (String?) -> Unit) -> Unit,
    onRemoveCustomTrigger: (String) -> Unit,
    onToggleDefaultTrigger: (String, Boolean) -> Unit,
    onDismissRequest: () -> Unit,
    vibrationEnabled: Boolean = true
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var triggerToDelete by rememberSaveable { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    if (showAddDialog) {
        AddTriggerDialog(
            customTriggers = customTriggers,
            vibrationEnabled = vibrationEnabled,
            onDismiss = { showAddDialog = false },
            onConfirm = { name ->
                onAddCustomTrigger(name) { added ->
                    if (added != null) {
                        showAddDialog = false
                    }
                }
            }
        )
    }

    if (triggerToDelete != null) {
        val targetName = triggerToDelete!!
        AppAlertDialog(
            onDismissRequest = { triggerToDelete = null },
            title = stringResource(R.string.trigger_delete_dialog_title),
            text = stringResource(R.string.trigger_delete_dialog_desc),
            confirmText = stringResource(R.string.delete_entry),
            onConfirm = {
                HapticFeedbackHelper.performHeavyThreshold(vibrationEnabled, haptic, context)
                onRemoveCustomTrigger(targetName)
                triggerToDelete = null
            },
            icon = Icons.Filled.Delete,
            destructive = true,
            vibrationEnabled = false
        )
    }

    AppBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.trigger_management_title)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.trigger_management_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.lg, bottom = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.trigger_custom_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { heading() }
                )
                if (customTriggers.isNotEmpty()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = customTriggers.size.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xxs)
                        )
                    }
                }
            }

            if (customTriggers.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.largeIncreased,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Surface(
                            shape = MaterialShapes.Cookie9Sided.toShape(),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Psychology,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.trigger_custom_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    customTriggers.forEachIndexed { index, name ->
                        val shape = ListItemDefaults.segmentedShapes(index, customTriggers.size).shape

                        Surface(
                            shape = shape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = Spacing.md, end = Spacing.sm, top = Spacing.sm, bottom = Spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = MaterialShapes.Cookie9Sided.toShape(),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Psychology,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        triggerToDelete = name
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = stringResource(R.string.delete_entry),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(Spacing.md))

            FilledTonalButton(
                onClick = {
                    showAddDialog = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(text = stringResource(R.string.trigger_add_custom))
            }

            SettingsSectionHeader(
                text = stringResource(R.string.trigger_standard_section)
            )

            val standardTriggers = TriggerType.allEntries()
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                standardTriggers.forEachIndexed { index, trigger ->
                    SettingsSwitchRow(
                        title = stringResource(trigger.labelResId),
                        checked = !disabledDefaultTriggers.contains(trigger.key),
                        onCheckedChange = { checked ->
                            HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                            onToggleDefaultTrigger(trigger.key, checked)
                        },
                        index = index,
                        count = standardTriggers.size,
                        icon = getStandardTriggerIcon(trigger)
                    )
                }
            }
        }
    }
}

@Composable
fun AddTriggerDialog(
    customTriggers: List<String>,
    vibrationEnabled: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var nameInput by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val resources = LocalResources.current
    val locale = LocalLocale.current.platformLocale
    val haptic = LocalHapticFeedback.current

    val trimmed = nameInput.trim()
    val formattedName = remember(trimmed, locale) {
        if (trimmed.isEmpty()) "" else trimmed.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
    }

    val isDuplicate = remember(formattedName, customTriggers, resources) {
        if (formattedName.isEmpty()) false else {
            customTriggers.any { it.equals(formattedName, ignoreCase = true) } ||
            TriggerType.allEntries().any {
                it.key.equals(formattedName, ignoreCase = true) ||
                    resources.getString(it.labelResId).equals(formattedName, ignoreCase = true)
            }
        }
    }

    val isValid = formattedName.isNotBlank() && !isDuplicate && formattedName.length <= 30
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // Success haptic is fired here, so the component's click haptic is off.
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.trigger_new_title),
        confirmText = stringResource(R.string.dialog_ok),
        onConfirm = {
            HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic, context)
            onConfirm(formattedName)
        },
        confirmEnabled = isValid,
        vibrationEnabled = false,
    ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 30) nameInput = it },
                    label = { Text(stringResource(R.string.trigger_new_title)) },
                    placeholder = { Text(stringResource(R.string.trigger_new_hint)) },
                    singleLine = true,
                    isError = isDuplicate,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (isValid) {
                                HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic, context)
                                onConfirm(formattedName)
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when {
                                    isDuplicate -> stringResource(R.string.trigger_already_exists)
                                    nameInput.length >= 25 -> "${nameInput.length}/30"
                                    else -> ""
                                },
                                color = if (isDuplicate) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }
    }
}

private fun getStandardTriggerIcon(trigger: TriggerType): ImageVector {
    return when (trigger) {
        TriggerType.STRESS -> Icons.Filled.SentimentDissatisfied
        TriggerType.BOREDOM -> Icons.Filled.HourglassEmpty
        TriggerType.SOCIAL -> Icons.Filled.People
        TriggerType.ROUTINE -> Icons.Filled.Repeat
        TriggerType.FOOD_COFFEE -> Icons.Filled.LocalCafe
        TriggerType.ALCOHOL -> Icons.Filled.LocalBar
    }
}
