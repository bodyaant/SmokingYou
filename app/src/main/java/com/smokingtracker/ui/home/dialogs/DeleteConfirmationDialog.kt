package com.smokingtracker.ui.home.dialogs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.AppAlertDialog

@Composable
fun DeleteConfirmationDialog(
    visible: Boolean,
    title: String = stringResource(R.string.delete_entry),
    message: String = stringResource(R.string.delete_entry),
    vibrationEnabled: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = title,
        text = message,
        confirmText = stringResource(R.string.delete_entry),
        onConfirm = onConfirm,
        icon = Icons.Filled.Delete,
        destructive = true,
        vibrationEnabled = vibrationEnabled
    )
}
