package com.smokingtracker.ui.settings.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.AppMode
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.designsystem.AppDatePickerDialog
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppModeBottomSheet(
    currentMode: AppMode,
    currentQuitDateMillis: Long,
    onSwitchToSmokeFree: (Long) -> Unit,
    onSwitchToTracking: () -> Unit,
    onDismissRequest: () -> Unit,
    vibrationEnabled: Boolean = true,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val locale = LocalLocale.current.platformLocale
    val dateFormat = remember(locale) { SimpleDateFormat("d MMMM yyyy", locale) }

    var selectedMode by rememberSaveable { mutableStateOf(currentMode) }
    var selectedQuitDateMillis by rememberSaveable {
        mutableLongStateOf(
            if (currentQuitDateMillis > 0L) currentQuitDateMillis else System.currentTimeMillis(),
        )
    }
    var usesNowAsQuitDate by rememberSaveable {
        mutableStateOf(currentMode != AppMode.SMOKE_FREE || currentQuitDateMillis <= 0L)
    }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialDateMillis = selectedQuitDateMillis,
            onDateSelected = { utcMillis ->
                selectedQuitDateMillis = resolveQuitTimestampFromPickerMillis(
                    utcPickerMillis = utcMillis,
                    preserveNowIfToday = true,
                )
                usesNowAsQuitDate = false
            },
            onDismissRequest = { showDatePicker = false },
            vibrationEnabled = vibrationEnabled,
        )
    }

    AppBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Surface(
                    modifier = Modifier.size(46.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (selectedMode == AppMode.SMOKE_FREE) {
                                Icons.Filled.Shield
                            } else {
                                Icons.Filled.SmokingRooms
                            },
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_mode_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.app_mode_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SegmentedSelector(
                options = listOf(AppMode.TRACKING, AppMode.SMOKE_FREE),
                selected = selectedMode,
                onSelect = { mode ->
                    selectedMode = mode
                    if (mode == AppMode.SMOKE_FREE && currentMode != AppMode.SMOKE_FREE) {
                        selectedQuitDateMillis = System.currentTimeMillis()
                        usesNowAsQuitDate = true
                    }
                },
                label = { mode ->
                    stringResource(
                        if (mode == AppMode.SMOKE_FREE) {
                            R.string.app_mode_smoke_free_label
                        } else {
                            R.string.app_mode_tracking_label
                        },
                    )
                },
                icon = { mode ->
                    if (mode == AppMode.SMOKE_FREE) Icons.Filled.Shield else Icons.Filled.SmokingRooms
                },
                vibrationEnabled = vibrationEnabled,
            )

            Surface(
                shape = MaterialTheme.shapes.largeIncreased,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        if (selectedMode == AppMode.SMOKE_FREE) {
                            R.string.app_mode_smoke_free_desc
                        } else {
                            R.string.app_mode_tracking_desc
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(Spacing.lg),
                )
            }

            if (selectedMode == AppMode.SMOKE_FREE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.app_mode_quit_date_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    FilledTonalButton(
                        onClick = {
                            HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                            showDatePicker = true
                        },
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DateRange,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                        val dateText = if (usesNowAsQuitDate && currentMode != AppMode.SMOKE_FREE) {
                            stringResource(R.string.app_mode_quit_now_chip)
                        } else {
                            dateFormat.format(Date(selectedQuitDateMillis))
                        }
                        Text(text = dateText)
                    }
                }
            }

            SheetHint(text = stringResource(R.string.app_mode_history_hint))

            val primaryButtonHeight = ButtonDefaults.MediumContainerHeight
            Button(
                onClick = {
                    HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic, context)
                    if (selectedMode == AppMode.SMOKE_FREE) {
                        val effectiveQuitDate = if (usesNowAsQuitDate && currentMode != AppMode.SMOKE_FREE) {
                            System.currentTimeMillis()
                        } else {
                            selectedQuitDateMillis
                        }
                        onSwitchToSmokeFree(effectiveQuitDate)
                    } else {
                        onSwitchToTracking()
                    }
                    onDismissRequest()
                },
                shapes = ButtonDefaults.shapesFor(primaryButtonHeight),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = primaryButtonHeight),
            ) {
                Text(
                    text = stringResource(R.string.settings_apply),
                    style = ButtonDefaults.textStyleFor(primaryButtonHeight),
                )
            }
        }
    }
}
