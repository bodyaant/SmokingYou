package com.smokingtracker.ui.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled

/** Confirmation dialog using default M3 shape and container. */
@Composable
fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    confirmEnabled: Boolean = true,
    dismissText: String? = stringResource(R.string.dialog_cancel),
    vibrationEnabled: Boolean = LocalVibrationEnabled.current,
) {
    AppAlertDialog(
        onDismissRequest = onDismissRequest,
        title = title,
        confirmText = confirmText,
        onConfirm = onConfirm,
        modifier = modifier,
        icon = icon,
        destructive = destructive,
        confirmEnabled = confirmEnabled,
        dismissText = dismissText,
        vibrationEnabled = vibrationEnabled,
    ) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** Same dialog with custom content (form fields etc.) and an optional neutral action left of dismiss. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    confirmEnabled: Boolean = true,
    dismissText: String? = stringResource(R.string.dialog_cancel),
    neutralText: String? = null,
    onNeutral: () -> Unit = {},
    vibrationEnabled: Boolean = LocalVibrationEnabled.current,
    content: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        icon = icon?.let {
            {
                Surface(
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                    color = if (destructive) colors.errorContainer else colors.secondaryContainer,
                    contentColor = if (destructive) colors.onErrorContainer else colors.onSecondaryContainer,
                    modifier = Modifier.size(52.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(it, contentDescription = null, modifier = Modifier.size(28.dp))
                    }
                }
            }
        },
        title = { Text(title, textAlign = TextAlign.Center) },
        text = content,
        confirmButton = {
            Button(
                enabled = confirmEnabled,
                onClick = {
                    if (destructive) {
                        HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic)
                    }
                    onConfirm()
                },
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError)
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) { Text(confirmText) }
        },
        dismissButton = if (dismissText == null && neutralText == null) null else {
            {
                Row {
                    neutralText?.let {
                        TextButton(onClick = onNeutral) { Text(it) }
                    }
                    dismissText?.let { TextButton(onClick = onDismissRequest) { Text(it) } }
                }
            }
        },
    )
}

@PreviewLightDark
@Composable
private fun AppAlertDialogDestructivePreview() {
    AppTheme {
        AppAlertDialog(
            onDismissRequest = {},
            title = "Delete entry?",
            text = "This entry will be removed from your history.",
            confirmText = "Delete",
            onConfirm = {},
            icon = Icons.Filled.Delete,
            destructive = true,
            dismissText = "Cancel",
        )
    }
}

@PreviewLightDark
@Composable
private fun AppAlertDialogPreview() {
    AppTheme {
        AppAlertDialog(
            onDismissRequest = {},
            title = "Reset baseline?",
            text = "Your baseline values will be recalculated.",
            confirmText = "Reset",
            onConfirm = {},
            icon = Icons.Filled.Restore,
            dismissText = "Cancel",
        )
    }
}
