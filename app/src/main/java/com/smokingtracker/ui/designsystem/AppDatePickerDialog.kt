package com.smokingtracker.ui.designsystem

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.R
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper

private object PastOrToday : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= System.currentTimeMillis()
}

/** Date picker for past dates only (replaces the copies in Home, Graph and Baseline). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    initialDateMillis: Long,
    onDateSelected: (Long) -> Unit,
    onDismissRequest: () -> Unit,
    vibrationEnabled: Boolean = true,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val now = System.currentTimeMillis()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialDateMillis.coerceAtMost(now),
        selectableDates = PastOrToday,
    )

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                    onDateSelected(it.coerceAtMost(System.currentTimeMillis()))
                }
                onDismissRequest()
            }) { Text(stringResource(R.string.dialog_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(R.string.dialog_cancel)) }
        },
    ) {
        DatePicker(state = state)
    }
}

// DatePickerDialog opens its own window, which static previews don't draw: show the picker on the dialog surface.
@OptIn(ExperimentalMaterial3Api::class)
@PreviewLightDark
@Composable
private fun AppDatePickerDialogPreview() {
    AppTheme {
        Surface(shape = DatePickerDefaults.shape, color = DatePickerDefaults.colors().containerColor) {
            DatePicker(
                state = rememberDatePickerState(
                    initialSelectedDateMillis = System.currentTimeMillis(),
                    selectableDates = PastOrToday,
                ),
            )
        }
    }
}
