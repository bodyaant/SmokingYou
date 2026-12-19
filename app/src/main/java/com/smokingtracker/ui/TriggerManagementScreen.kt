package com.smokingtracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.R
import com.smokingtracker.SettingsViewModel
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import com.smokingtracker.ui.designsystem.AppAlertDialog
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import org.koin.androidx.compose.koinViewModel

@Composable
fun TriggerManagementScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val customTriggers by viewModel.customTriggers.collectAsStateWithLifecycle()
    val disabledDefaultTriggers by viewModel.disabledDefaultTriggers.collectAsStateWithLifecycle()
    val vibrationEnabled by viewModel.vibrationEnabled.collectAsStateWithLifecycle()

    TriggerManagementScreenContent(
        customTriggers = customTriggers,
        disabledDefaultTriggers = disabledDefaultTriggers,
        onAddCustomTrigger = viewModel::addCustomTrigger,
        onRemoveCustomTrigger = viewModel::removeCustomTrigger,
        onToggleDefaultTrigger = viewModel::toggleDefaultTrigger,
        vibrationEnabled = vibrationEnabled,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TriggerManagementScreenContent(
    customTriggers: List<String>,
    disabledDefaultTriggers: Set<String> = emptySet(),
    onAddCustomTrigger: (String, (String?) -> Unit) -> Unit = { _, _ -> },
    onRemoveCustomTrigger: (String) -> Unit = {},
    onToggleDefaultTrigger: (String, Boolean) -> Unit = { _, _ -> },
    vibrationEnabled: Boolean = true,
    onBack: () -> Unit = {},
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var triggerToDelete by rememberSaveable { mutableStateOf<String?>(null) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val standardTriggers = remember { TriggerType.allEntries() }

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
            },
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
                onRemoveCustomTrigger(targetName)
                triggerToDelete = null
            },
            icon = Icons.Filled.Delete,
            destructive = true,
            vibrationEnabled = vibrationEnabled,
        )
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // Outer Scaffold in Navigation.kt already applies horizontal safeDrawing insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopAppBar(
                title = stringResource(R.string.trigger_management_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                end = Spacing.lg,
                top = Spacing.lg,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + Spacing.xxl,
            ),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            item(key = "desc") {
                Text(
                    text = stringResource(R.string.trigger_management_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = Spacing.md),
                )
            }

            item(key = "header_custom") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.sm, bottom = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.trigger_custom_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(horizontal = Spacing.xs)
                            .semantics { heading() },
                    )
                    if (customTriggers.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            contentColor = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = customTriggers.size.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xxs),
                            )
                        }
                    }
                }
            }

            if (customTriggers.isEmpty()) {
                item(key = "custom_empty") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.largeIncreased,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        ) {
                            Surface(
                                shape = MaterialShapes.Cookie9Sided.toShape(),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Psychology,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.trigger_custom_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = customTriggers,
                    key = { _, name -> "custom_$name" },
                ) { index, name ->
                    val shape = ListItemDefaults.segmentedShapes(index, customTriggers.size).shape

                    Surface(
                        shape = shape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = Spacing.md,
                                    end = Spacing.sm,
                                    top = Spacing.sm,
                                    bottom = Spacing.sm,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(
                                    shape = MaterialShapes.Cookie9Sided.toShape(),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Psychology,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            IconButton(
                                onClick = { triggerToDelete = name },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = stringResource(R.string.delete_entry),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "add_custom_button") {
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.md),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(text = stringResource(R.string.trigger_add_custom))
                }
            }

            item(key = "header_standard") {
                SettingsSectionHeader(
                    text = stringResource(R.string.trigger_standard_section),
                )
            }

            itemsIndexed(
                items = standardTriggers,
                key = { _, trigger -> "std_${trigger.key}" },
            ) { index, trigger ->
                SettingsSwitchRow(
                    title = stringResource(trigger.labelResId),
                    checked = !disabledDefaultTriggers.contains(trigger.key),
                    onCheckedChange = { checked ->
                        onToggleDefaultTrigger(trigger.key, checked)
                    },
                    index = index,
                    count = standardTriggers.size,
                    icon = getStandardTriggerIcon(trigger),
                )
            }
        }
    }
}

@Composable
fun AddTriggerDialog(
    customTriggers: List<String>,
    vibrationEnabled: Boolean = true,
    playSuccessHaptic: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var nameInput by rememberSaveable { mutableStateOf("") }
    val resources = LocalResources.current
    val locale = LocalLocale.current.platformLocale
    val haptic = LocalHapticFeedback.current

    val trimmed = TriggerItem.normalizeCustomName(nameInput)
    val formattedName = remember(trimmed, locale) {
        if (trimmed.isEmpty()) "" else trimmed.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
    }

    val hasReservedPrefix = trimmed.startsWith(TriggerItem.CUSTOM_KEY_PREFIX, ignoreCase = true)
    val isDuplicate = remember(formattedName, customTriggers, resources) {
        if (formattedName.isEmpty()) false else {
            TriggerType.isBuiltIn(formattedName) ||
                customTriggers.any { it.equals(formattedName, ignoreCase = true) } ||
                TriggerType.allEntries().any {
                    it.key.equals(formattedName, ignoreCase = true) ||
                        resources.getString(it.labelResId).equals(formattedName, ignoreCase = true)
                }
        }
    }

    val isValid = formattedName.isNotBlank() &&
        !isDuplicate &&
        !hasReservedPrefix &&
        TriggerItem.canonicalKey(formattedName).isNotEmpty() &&
        formattedName.length <= 30
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // Success haptic is owned by this dialog (or the caller when logging immediately), so the component's click haptic is off.
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.trigger_new_title),
        confirmText = stringResource(R.string.dialog_ok),
        onConfirm = {
            if (playSuccessHaptic) {
                HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic)
            }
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
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (isValid) {
                            if (playSuccessHaptic) {
                                HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic)
                            }
                            onConfirm(formattedName)
                        } else {
                            HapticFeedbackHelper.performError(vibrationEnabled, haptic)
                        }
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = when {
                                isDuplicate -> stringResource(R.string.trigger_already_exists)
                                nameInput.length >= 25 -> "${nameInput.length}/30"
                                else -> ""
                            },
                            color = if (isDuplicate) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                },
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

@PreviewLightDark
@Composable
private fun TriggerManagementScreenPreview() {
    AppTheme {
        TriggerManagementScreenContent(
            customTriggers = listOf("Morning rush", "Late night work"),
        )
    }
}
