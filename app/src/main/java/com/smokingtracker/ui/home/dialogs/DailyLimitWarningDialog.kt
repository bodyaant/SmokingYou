package com.smokingtracker.ui.home.dialogs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.AppAlertDialog

@Composable
fun DailyLimitWarningDialog(
    visible: Boolean,
    isProcessingAdd: Boolean,
    vibrationEnabled: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.limit_warning_title),
        text = stringResource(R.string.limit_warning_message),
        confirmText = stringResource(R.string.add_anyway),
        onConfirm = onConfirm,
        icon = Icons.Filled.Warning,
        destructive = true,
        confirmEnabled = !isProcessingAdd,
        vibrationEnabled = vibrationEnabled
    )
}
