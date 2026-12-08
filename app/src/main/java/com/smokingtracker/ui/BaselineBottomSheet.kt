package com.smokingtracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.smokingtracker.domain.statistics.SavingsCalculator
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.subtractYearsMillis
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.ui.designsystem.AppAlertDialog
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.designsystem.AppDatePickerDialog
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.subContainer
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BaselineBottomSheet(
    hasBaseline: Boolean,
    historicalStartDate: Long,
    historicalDailyAvg: Int,
    packPrice: Float,
    packSize: Int,
    currency: String,
    onSaveBaseline: (startDate: Long, dailyAvg: Int) -> Unit,
    onClearBaseline: () -> Unit,
    onDismissRequest: () -> Unit,
    appMode: AppMode = AppMode.TRACKING,
    quitDateMillis: Long = 0L,
    vibrationEnabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    val currencySymbol = remember(currency) { currencySymbol(currency) }

    val referenceEndMillis = remember(appMode, quitDateMillis) {
        val now = System.currentTimeMillis()
        if (appMode == AppMode.SMOKE_FREE && quitDateMillis in 1L..now) quitDateMillis else now
    }

    val defaultStartDate = remember(historicalStartDate, referenceEndMillis) {
        if (historicalStartDate > 0L) {
            historicalStartDate
        } else {
            subtractYearsMillis(referenceEndMillis, 3)
        }
    }

    var selectedStartDate by rememberSaveable { mutableLongStateOf(defaultStartDate) }
    var dailyAvg by rememberSaveable {
        mutableIntStateOf(if (historicalDailyAvg > 0) historicalDailyAvg.coerceIn(1, 50) else 20)
    }
    var showDatePickerDialog by rememberSaveable { mutableStateOf(false) }
    var showResetConfirmation by rememberSaveable { mutableStateOf(false) }

    val baselinePreview = remember(selectedStartDate, dailyAvg, packPrice, packSize, referenceEndMillis) {
        val effectiveEnd = if (referenceEndMillis > selectedStartDate) referenceEndMillis else System.currentTimeMillis()
        SavingsCalculator.calculateBaselinePreview(
            startDate = selectedStartDate,
            dailyAvg = dailyAvg,
            packPrice = packPrice,
            packSize = packSize,
            nowMillis = effectiveEnd
        )
    }

    val locale = LocalLocale.current.platformLocale
    val dateFormatter = remember(locale) { SimpleDateFormat("dd.MM.yyyy", locale) }

    AppBottomSheet(
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.baseline_sheet_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
            }

            SheetHint(stringResource(R.string.baseline_sheet_desc))

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                shape = MaterialTheme.shapes.largeIncreased,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(Spacing.lg)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.baseline_daily_label),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.history_daily_avg_unit, dailyAvg),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(Spacing.sm))

                    Slider(
                        value = dailyAvg.toFloat().coerceIn(1f, 50f),
                        onValueChange = {
                            val newVal = it.roundToInt().coerceIn(1, 50)
                            if (newVal != dailyAvg) {
                                dailyAvg = newVal
                                HapticFeedbackHelper.performTick(vibrationEnabled, haptic, context)
                            }
                        },
                        valueRange = 1f..50f,
                        steps = 48
                    )

                    Spacer(modifier = Modifier.height(Spacing.xs))

                    val quickPicks = remember { listOf(5, 10, 15, 20, 30) }
                    SegmentedSelector(
                        options = quickPicks,
                        selected = dailyAvg,
                        onSelect = { dailyAvg = it },
                        label = { it.toString() },
                        vibrationEnabled = vibrationEnabled,
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                shape = MaterialTheme.shapes.largeIncreased,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(Spacing.lg)) {
                    Text(
                        text = stringResource(R.string.baseline_start_date_label),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(Spacing.md))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { showDatePickerDialog = true },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.subContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(Spacing.sm))
                                Text(
                                    text = dateFormatter.format(Date(selectedStartDate)),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(Spacing.xs))
                                Text(
                                    text = stringResource(
                                        R.string.baseline_years_months_format,
                                        baselinePreview.yearsInt,
                                        baselinePreview.monthsInt
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(Spacing.md))

                    Text(
                        text = stringResource(R.string.baseline_years_format, baselinePreview.yearsInt),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = baselinePreview.yearsInt.toFloat().coerceIn(1f, 30f),
                        onValueChange = { newYears ->
                            val y = newYears.roundToInt().coerceIn(1, 30)
                            if (y != baselinePreview.yearsInt) {
                                selectedStartDate = subtractYearsMillis(referenceEndMillis, y)
                                HapticFeedbackHelper.performTick(vibrationEnabled, haptic, context)
                            }
                        },
                        valueRange = 1f..30f,
                        steps = 28
                    )
                }
            }

            BaselineRiskStatsCard(
                preview = baselinePreview,
                currencySymbol = currencySymbol,
                locale = locale
            )

            Spacer(modifier = Modifier.height(Spacing.sm))

            Button(
                onClick = {
                    onSaveBaseline(selectedStartDate, dailyAvg)
                    HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                    onDismissRequest()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(text = stringResource(R.string.baseline_save_button))
            }

            if (hasBaseline) {
                TextButton(
                    onClick = { showResetConfirmation = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(text = stringResource(R.string.baseline_reset_button))
                }
            }
        }
    }

    if (showDatePickerDialog) {
        AppDatePickerDialog(
            initialDateMillis = selectedStartDate,
            onDateSelected = { utcMillis ->
                selectedStartDate = resolveQuitTimestampFromPickerMillis(utcPickerMillis = utcMillis)
            },
            onDismissRequest = { showDatePickerDialog = false },
            vibrationEnabled = vibrationEnabled,
        )
    }

    if (showResetConfirmation) {
        AppAlertDialog(
            onDismissRequest = { showResetConfirmation = false },
            title = stringResource(R.string.baseline_reset_dialog_title),
            text = stringResource(R.string.baseline_reset_dialog_desc),
            confirmText = stringResource(R.string.history_reset_button),
            onConfirm = {
                onClearBaseline()
                showResetConfirmation = false
                onDismissRequest()
            },
            icon = Icons.Filled.RestartAlt,
            destructive = true,
            vibrationEnabled = vibrationEnabled
        )
    }
}

