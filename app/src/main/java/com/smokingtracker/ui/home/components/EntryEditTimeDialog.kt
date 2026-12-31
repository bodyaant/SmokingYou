package com.smokingtracker.ui.home.components

import android.widget.Toast
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.AppTimePickerDialog
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryEditTimeDialog(
    entryTime: Long,
    is24Hour: Boolean,
    vibrationEnabled: Boolean,
    onDismissRequest: () -> Unit,
    onConfirmEdit: (Long) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val futureDateError = if (!LocalInspectionMode.current) {
        stringResource(R.string.edit_future_time_error)
    } else {
        ""
    }
    val timePickerState = remember(entryTime, is24Hour) {
        val cal = Calendar.getInstance().apply { timeInMillis = entryTime }
        TimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = is24Hour,
        )
    }

    AppTimePickerDialog(
        title = stringResource(R.string.edit_entry),
        onDismissRequest = onDismissRequest,
        onConfirm = {
            val editedMillis = EntryItemHelpers.resolveEditedEntryTimestamp(
                entryTime = entryTime,
                hour = timePickerState.hour,
                minute = timePickerState.minute,
            )
            if (editedMillis == null) {
                HapticFeedbackHelper.performError(vibrationEnabled, haptic)
                Toast.makeText(context, futureDateError, Toast.LENGTH_SHORT).show()
            } else {
                onConfirmEdit(editedMillis)
            }
        },
    ) {
        val pastelContainer = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
        TimePicker(
            state = timePickerState,
            colors = TimePickerDefaults.colors(
                clockDialColor = pastelContainer,
                timeSelectorContainerColor = pastelContainer,
                timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                timeSelectorContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        )
    }
}
