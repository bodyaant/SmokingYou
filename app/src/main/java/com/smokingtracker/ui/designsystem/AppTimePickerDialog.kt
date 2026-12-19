package com.smokingtracker.ui.designsystem

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R

/** Native M3 TimePickerDialog with the app's OK/Cancel buttons; onConfirm decides whether to dismiss. */
@Composable
fun AppTimePickerDialog(
    title: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    TimePickerDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(title) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.dialog_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(R.string.dialog_cancel)) }
        },
        content = content,
    )
}
