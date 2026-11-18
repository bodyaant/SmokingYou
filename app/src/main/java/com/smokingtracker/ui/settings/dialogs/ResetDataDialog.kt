package com.smokingtracker.ui.settings.dialogs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.AppAlertDialog

@Composable
fun ResetDataDialog(
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    vibrationEnabled: Boolean
) {
    AppAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.reset_data_dialog_title),
        text = stringResource(R.string.reset_data_dialog_message),
        confirmText = stringResource(R.string.reset_data_dialog_confirm),
        onConfirm = {
            onDismissRequest()
            onConfirm()
        },
        icon = Icons.Filled.RestartAlt,
        destructive = true,
        vibrationEnabled = vibrationEnabled
    )
}
