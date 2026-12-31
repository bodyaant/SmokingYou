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
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.R
import com.smokingtracker.isUtcPickerDatePastOrToday
import com.smokingtracker.localMillisToUtcDatePickerMillis
import com.smokingtracker.ui.theme.AppTheme

private object PastOrToday : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) = isUtcPickerDatePastOrToday(utcTimeMillis)
}

/** Date picker for past dates only. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    initialDateMillis: Long,
    onDateSelected: (Long) -> Unit,
    onDismissRequest: () -> Unit,
    maxDateMillis: Long? = null,
) {
    val effectiveMaxMillis = maxDateMillis?.let { minOf(it, System.currentTimeMillis()) }
    val selectableDates = remember(effectiveMaxMillis) {
        if (effectiveMaxMillis == null) {
            PastOrToday
        } else {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    isUtcPickerDatePastOrToday(utcTimeMillis, nowMillis = effectiveMaxMillis)
            }
        }
    }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = localMillisToUtcDatePickerMillis(
            epochMillis = initialDateMillis,
            nowMillis = effectiveMaxMillis ?: System.currentTimeMillis(),
        ),
        selectableDates = selectableDates,
    )

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let(onDateSelected)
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
