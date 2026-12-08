package com.smokingtracker.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.BackupRestoreUiState
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.AppAlertDialog
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.theme.Spacing

enum class BackupRestoreState {
    CHOOSE_FILE,
    LOADING,
    DONE
}

private val UriSaver = Saver<Uri?, String>(
    save = { it?.toString() },
    restore = { it.toUri() }
)

private fun BackupRestoreUiState.errorMessageOr(fallback: String): String? =
    (this as? BackupRestoreUiState.Error)?.let { err ->
        err.message?.takeIf { it.isNotBlank() } ?: fallback
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupBottomSheet(
    onDismissRequest: () -> Unit,
    onBackupData: (Uri, onSuccess: () -> Unit, onError: () -> Unit) -> Unit,
    operationState: BackupRestoreUiState = BackupRestoreUiState.Idle,
    onResetOperationState: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedUri by rememberSaveable(stateSaver = UriSaver) { mutableStateOf<Uri?>(null) }
    var localState by rememberSaveable { mutableStateOf(BackupRestoreState.CHOOSE_FILE) }

    val backupState = when (operationState) {
        is BackupRestoreUiState.Loading -> BackupRestoreState.LOADING
        is BackupRestoreUiState.Done -> BackupRestoreState.DONE
        is BackupRestoreUiState.Error -> BackupRestoreState.CHOOSE_FILE
        is BackupRestoreUiState.Idle -> localState
    }
    val errorMessage = operationState.errorMessageOr(stringResource(R.string.backup_error))

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            selectedUri = it
            localState = BackupRestoreState.CHOOSE_FILE
            onResetOperationState()
        }
    }

    val selectedFileName by produceState<String?>(initialValue = null, selectedUri) {
        value = selectedUri?.let { uri ->
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                uri.getFileName(context)
            }
        }
    }

    BackupRestoreBottomSheetTemplate(
        state = backupState,
        onDismissRequest = {
            onResetOperationState()
            onDismissRequest()
        },
        openPicker = { backupLauncher.launch("smoking_tracker_backup.json") },
        onStartAction = {
            selectedUri?.let { uri ->
                localState = BackupRestoreState.LOADING
                onBackupData(
                    uri,
                    { localState = BackupRestoreState.DONE },
                    { localState = BackupRestoreState.CHOOSE_FILE }
                )
            }
        },
        headerIcon = Icons.Filled.Backup,
        titleText = stringResource(R.string.backup_dialog_title),
        descriptionText = stringResource(R.string.backup_dialog_desc),
        fileSelectorPrompt = stringResource(R.string.backup_choose_file_location),
        actionButtonText = if (backupState == BackupRestoreState.DONE) {
            stringResource(R.string.backup_restore_close)
        } else if (selectedUri == null) {
            stringResource(R.string.backup_choose_file_location)
        } else {
            stringResource(R.string.backup_start_action)
        },
        selectedFileName = selectedFileName,
        hasSelectedFile = selectedUri != null,
        pickerIcon = Icons.Filled.Folder,
        errorMessage = errorMessage
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestoreBottomSheet(
    onDismissRequest: () -> Unit,
    onRestoreData: (Uri, onSuccess: () -> Unit, onError: () -> Unit) -> Unit,
    operationState: BackupRestoreUiState = BackupRestoreUiState.Idle,
    onResetOperationState: () -> Unit = {},
    skipConfirmation: Boolean = false,
) {
    val context = LocalContext.current
    var selectedUri by rememberSaveable(stateSaver = UriSaver) { mutableStateOf<Uri?>(null) }
    var localState by rememberSaveable { mutableStateOf(BackupRestoreState.CHOOSE_FILE) }

    val restoreState = when (operationState) {
        is BackupRestoreUiState.Loading -> BackupRestoreState.LOADING
        is BackupRestoreUiState.Done -> BackupRestoreState.DONE
        is BackupRestoreUiState.Error -> BackupRestoreState.CHOOSE_FILE
        is BackupRestoreUiState.Idle -> localState
    }
    val errorMessage = operationState.errorMessageOr(stringResource(R.string.restore_error))

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            selectedUri = it
            localState = BackupRestoreState.CHOOSE_FILE
            onResetOperationState()
        }
    }

    val selectedFileName by produceState<String?>(initialValue = null, selectedUri) {
        value = selectedUri?.let { uri ->
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                uri.getFileName(context)
            }
        }
    }

    var showRestoreConfirmDialog by rememberSaveable { mutableStateOf(false) }

    if (showRestoreConfirmDialog && selectedUri != null) {
        AppAlertDialog(
            onDismissRequest = { showRestoreConfirmDialog = false },
            title = stringResource(R.string.restore_dialog_title),
            text = stringResource(R.string.restore_dialog_desc),
            confirmText = stringResource(R.string.restore_start_action),
            onConfirm = {
                showRestoreConfirmDialog = false
                selectedUri?.let { uri ->
                    localState = BackupRestoreState.LOADING
                    onRestoreData(
                        uri,
                        { localState = BackupRestoreState.DONE },
                        { localState = BackupRestoreState.CHOOSE_FILE }
                    )
                }
            },
            icon = Icons.Filled.Restore,
            dismissText = stringResource(R.string.backup_restore_cancel),
            vibrationEnabled = false
        )
    }

    BackupRestoreBottomSheetTemplate(
        state = restoreState,
        onDismissRequest = {
            onResetOperationState()
            onDismissRequest()
        },
        openPicker = { restoreLauncher.launch(arrayOf("application/json")) },
        onStartAction = {
            selectedUri?.let { uri ->
                if (skipConfirmation) {
                    localState = BackupRestoreState.LOADING
                    onRestoreData(
                        uri,
                        { localState = BackupRestoreState.DONE },
                        { localState = BackupRestoreState.CHOOSE_FILE }
                    )
                } else {
                    showRestoreConfirmDialog = true
                }
            }
        },
        headerIcon = Icons.Filled.Restore,
        titleText = stringResource(R.string.restore_dialog_title),
        descriptionText = stringResource(R.string.restore_dialog_desc),
        fileSelectorPrompt = stringResource(R.string.restore_choose_file),
        actionButtonText = if (restoreState == BackupRestoreState.DONE) {
            stringResource(R.string.backup_restore_close)
        } else if (selectedUri == null) {
            stringResource(R.string.restore_choose_file)
        } else {
            stringResource(R.string.restore_start_action)
        },
        selectedFileName = selectedFileName,
        hasSelectedFile = selectedUri != null,
        pickerIcon = Icons.AutoMirrored.Filled.InsertDriveFile,
        errorMessage = errorMessage
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackupRestoreBottomSheetTemplate(
    state: BackupRestoreState,
    onDismissRequest: () -> Unit,
    openPicker: () -> Unit,
    onStartAction: () -> Unit,
    headerIcon: ImageVector,
    titleText: String,
    descriptionText: String,
    fileSelectorPrompt: String,
    actionButtonText: String,
    selectedFileName: String?,
    hasSelectedFile: Boolean,
    pickerIcon: ImageVector,
    errorMessage: String? = null
) {
    val motion = MaterialTheme.motionScheme
    val animatedCardBg by animateColorAsState(
        targetValue = when (state) {
            BackupRestoreState.DONE -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "cardBgColor"
    )

    val currentState by rememberUpdatedState(state)
    val isDismissible = state != BackupRestoreState.LOADING
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            target != SheetValue.Hidden || currentState != BackupRestoreState.LOADING
        }
    )

    AppBottomSheet(
        onDismissRequest = { if (isDismissible) onDismissRequest() },
        sheetState = sheetState,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = isDismissible,
            shouldDismissOnClickOutside = isDismissible,
        ),
    ) {
        // Centered icon header is this sheet's own layout, so no AppBottomSheet title.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.largeIncreased,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = headerIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.lg))

            Text(
                text = titleText,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )

            Spacer(modifier = Modifier.height(Spacing.sm))

            Text(
                text = descriptionText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(Spacing.xl))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.largeIncreased)
                    .background(animatedCardBg)
                    .clickable(
                        enabled = state == BackupRestoreState.CHOOSE_FILE,
                        onClick = openPicker
                    )
                    .padding(Spacing.lg)
            ) {
                AnimatedContent(
                    targetState = state,
                    transitionSpec = { fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()) },
                    label = "iconTransition"
                ) { targetState ->
                    when (targetState) {
                        BackupRestoreState.CHOOSE_FILE -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        CircleShape
                                    )
                            ) {
                                Icon(
                                    imageVector = pickerIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        BackupRestoreState.LOADING -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(48.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 3.dp
                                )
                            }
                        }
                        BackupRestoreState.DONE -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(
                                        MaterialTheme.colorScheme.primary,
                                        CircleShape
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(Spacing.lg))

                Text(
                    text = selectedFileName ?: fileSelectorPrompt,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selectedFileName != null) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (selectedFileName != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(Spacing.md))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(Spacing.xl))

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state != BackupRestoreState.DONE) {
                    TextButton(
                        onClick = onDismissRequest,
                        enabled = state != BackupRestoreState.LOADING,
                    ) {
                        Text(stringResource(R.string.backup_restore_cancel))
                    }
                    Spacer(modifier = Modifier.width(Spacing.sm))
                }

                Button(
                    onClick = {
                        if (state == BackupRestoreState.DONE) {
                            onDismissRequest()
                        } else if (!hasSelectedFile) {
                            openPicker()
                        } else {
                            onStartAction()
                        }
                    },
                    enabled = state != BackupRestoreState.LOADING,
                ) {
                    AnimatedContent(
                        targetState = actionButtonText,
                        transitionSpec = { fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()) },
                        label = "btnTextTransition"
                    ) { text ->
                        Text(text)
                    }
                }
            }
        }
    }
}

private fun Uri.getFileName(context: Context): String {
    var fileName: String? = null
    if (this.scheme == "content") {
        try {
            context.contentResolver.query(this, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex)
                    }
                }
            }
        } catch (_: Exception) {
            fileName = null
        }
    }
    if (fileName == null) {
        fileName = this.path?.substringAfterLast('/')
    }
    return fileName ?: "smoking_tracker_backup.json"
}
