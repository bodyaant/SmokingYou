package com.smokingtracker.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.MIN_VALID_HISTORICAL_MILLIS
import com.smokingtracker.R
import com.smokingtracker.SettingsViewModel
import com.smokingtracker.data.AppMode
import com.smokingtracker.domain.statistics.SavingsCalculator
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.startOfTodayMillis
import com.smokingtracker.subtractYearsMillis
import com.smokingtracker.toLocalDate
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.ui.designsystem.AppAlertDialog
import com.smokingtracker.ui.designsystem.AppDatePickerDialog
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.AppTopBarIconButton
import com.smokingtracker.ui.designsystem.ScreenBottomActionBar
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter
import org.koin.androidx.compose.koinViewModel
import java.util.Date
import kotlin.math.roundToInt

private const val MIN_DAILY_AVG = 1
private const val MAX_DAILY_AVG = 50
private val DAILY_AVG_PRESETS = listOf(5, 10, 15, 20, 25)
private val DURATION_YEAR_PRESETS = listOf(1, 3, 5, 10, 15)

@Composable
fun BaselineScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val hasHistoricalBaseline by viewModel.hasHistoricalBaseline.collectAsStateWithLifecycle()
    val historicalStartDate by viewModel.historicalStartDate.collectAsStateWithLifecycle()
    val historicalDailyAvg by viewModel.historicalDailyAvg.collectAsStateWithLifecycle()
    val packPrice by viewModel.packPrice.collectAsStateWithLifecycle()
    val packSize by viewModel.packSize.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val appMode by viewModel.appMode.collectAsStateWithLifecycle()
    val quitDateMillis by viewModel.quitDateMillis.collectAsStateWithLifecycle()
    val vibrationEnabled by viewModel.vibrationEnabled.collectAsStateWithLifecycle()

    BaselineScreenContent(
        hasBaseline = hasHistoricalBaseline,
        historicalStartDate = historicalStartDate,
        historicalDailyAvg = historicalDailyAvg,
        packPrice = packPrice,
        packSize = packSize,
        currency = currency,
        appMode = appMode,
        quitDateMillis = quitDateMillis,
        vibrationEnabled = vibrationEnabled,
        onSaveBaseline = viewModel::saveBaseline,
        onClearBaseline = viewModel::clearHistoricalBaseline,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BaselineScreenContent(
    hasBaseline: Boolean,
    historicalStartDate: Long,
    historicalDailyAvg: Int,
    packPrice: Float,
    packSize: Int,
    currency: String,
    appMode: AppMode = AppMode.TRACKING,
    quitDateMillis: Long = 0L,
    vibrationEnabled: Boolean = true,
    onSaveBaseline: (startDate: Long, dailyAvg: Int) -> Unit = { _, _ -> },
    onClearBaseline: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val currencySymbol = remember(currency) { currencySymbol(currency) }
    val savedStr = stringResource(R.string.settings_saved)

    val referenceEndMillis = remember(appMode, quitDateMillis) {
        val now = System.currentTimeMillis()
        if (appMode == AppMode.SMOKE_FREE && quitDateMillis in 1L..now) quitDateMillis else now
    }

    val defaultStartDate = remember(historicalStartDate, referenceEndMillis) {
        if (historicalStartDate != 0L && historicalStartDate >= MIN_VALID_HISTORICAL_MILLIS) {
            historicalStartDate
        } else {
            subtractYearsMillis(referenceEndMillis, 3)
        }
    }

    var userModified by rememberSaveable { mutableStateOf(false) }
    var selectedStartDate by rememberSaveable { mutableLongStateOf(defaultStartDate) }
    var dailyAvg by rememberSaveable {
        mutableIntStateOf(normalizeDailyAvg(historicalDailyAvg))
    }
    var showDatePickerDialog by rememberSaveable { mutableStateOf(false) }
    var showResetConfirmation by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(hasBaseline, historicalStartDate, historicalDailyAvg, referenceEndMillis) {
        if (!userModified) {
            selectedStartDate = if (historicalStartDate != 0L && historicalStartDate >= MIN_VALID_HISTORICAL_MILLIS) {
                historicalStartDate
            } else {
                subtractYearsMillis(referenceEndMillis, 3)
            }
            dailyAvg = normalizeDailyAvg(historicalDailyAvg)
        }
    }

    val baselinePreview = remember(selectedStartDate, dailyAvg, packPrice, packSize, referenceEndMillis) {
        val effectiveEnd = if (referenceEndMillis > selectedStartDate) referenceEndMillis else System.currentTimeMillis()
        SavingsCalculator.calculateBaselinePreview(
            startDate = selectedStartDate,
            dailyAvg = dailyAvg,
            packPrice = packPrice,
            packSize = packSize,
            nowMillis = effectiveEnd,
        )
    }

    val selectedPresetYears = remember(selectedStartDate, referenceEndMillis) {
        val selectedDay = toLocalDate(selectedStartDate)
        DURATION_YEAR_PRESETS.firstOrNull { years ->
            selectedDay == toLocalDate(subtractYearsMillis(referenceEndMillis, years))
        }
    }

    val locale = LocalLocale.current.platformLocale

    val maxAllowedExclusiveMillis = remember(appMode, quitDateMillis) {
        val now = System.currentTimeMillis()
        if (appMode == AppMode.SMOKE_FREE && quitDateMillis in 1L..now) {
            startOfDayMillis(quitDateMillis)
        } else {
            startOfTodayMillis()
        }
    }

    val isStartDateValid = selectedStartDate != 0L &&
        selectedStartDate >= MIN_VALID_HISTORICAL_MILLIS &&
        selectedStartDate < maxAllowedExclusiveMillis

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // Outer Scaffold in Navigation.kt already applies horizontal safeDrawing insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopAppBar(
                title = stringResource(R.string.settings_baseline_title),
                onBack = onBack,
                actions = if (hasBaseline) {
                    {
                        AppTopBarIconButton(
                            onClick = { showResetConfirmation = true },
                            icon = Icons.Filled.RestartAlt,
                            contentDescription = stringResource(R.string.baseline_reset_button),
                        )
                    }
                } else {
                    null
                },
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            ScreenBottomActionBar(
                buttonText = stringResource(R.string.baseline_save_button),
                icon = Icons.Default.Check,
                enabled = isStartDateValid,
                onClick = {
                    if (isStartDateValid) {
                        onSaveBaseline(selectedStartDate, dailyAvg)
                        Toast.makeText(context, savedStr, Toast.LENGTH_SHORT).show()
                        onBack()
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = Spacing.lg,
                    end = Spacing.lg,
                    top = Spacing.md,
                    bottom = Spacing.xl,
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Text(
                text = stringResource(R.string.baseline_sheet_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Text(
                        text = stringResource(R.string.baseline_daily_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                if (dailyAvg > MIN_DAILY_AVG) {
                                    userModified = true
                                    dailyAvg -= 1
                                    HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                                }
                            },
                            enabled = dailyAvg > MIN_DAILY_AVG,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = stringResource(R.string.btn_decrease),
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = Spacing.sm),
                        ) {
                            Text(
                                text = dailyAvg.toString(),
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                            Text(
                                text = stringResource(R.string.daily_limit_cigs_per_day),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }

                        FilledTonalIconButton(
                            onClick = {
                                if (dailyAvg < MAX_DAILY_AVG) {
                                    userModified = true
                                    dailyAvg += 1
                                    HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                                }
                            },
                            enabled = dailyAvg < MAX_DAILY_AVG,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.btn_increase),
                            )
                        }
                    }

                    Slider(
                        value = dailyAvg.toFloat().coerceIn(MIN_DAILY_AVG.toFloat(), MAX_DAILY_AVG.toFloat()),
                        onValueChange = {
                            userModified = true
                            val newVal = it.roundToInt().coerceIn(MIN_DAILY_AVG, MAX_DAILY_AVG)
                            if (newVal != dailyAvg) {
                                dailyAvg = newVal
                                HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                            }
                        },
                        valueRange = MIN_DAILY_AVG.toFloat()..MAX_DAILY_AVG.toFloat(),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    SegmentedSelector(
                        options = DAILY_AVG_PRESETS,
                        selected = dailyAvg,
                        onSelect = {
                            userModified = true
                            dailyAvg = it
                        },
                        label = { it.toString() },
                        vibrationEnabled = vibrationEnabled,
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                shape = MaterialTheme.shapes.largeIncreased,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    val durationBadgeText = if (baselinePreview.yearsInt > 0 && baselinePreview.monthsInt == 0) {
                        stringResource(R.string.baseline_years_short_format, baselinePreview.yearsInt)
                    } else {
                        stringResource(
                            R.string.baseline_years_months_format,
                            baselinePreview.yearsInt,
                            baselinePreview.monthsInt,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.baseline_start_date_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ) {
                            Text(
                                text = durationBadgeText,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                            )
                        }
                    }

                    Surface(
                        onClick = { showDatePickerDialog = true },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DateRange,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = LocalizedDateTimeFormatter.formatFullDate(selectedStartDate, locale),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    SegmentedSelector(
                        options = DURATION_YEAR_PRESETS,
                        selected = selectedPresetYears,
                        onSelect = { years ->
                            userModified = true
                            selectedStartDate = subtractYearsMillis(referenceEndMillis, years)
                        },
                        label = { stringResource(R.string.baseline_years_short_format, it) },
                        vibrationEnabled = vibrationEnabled,
                    )
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsSectionHeader(
                    text = stringResource(R.string.baseline_preview_section_title),
                    first = true,
                )
                BaselineRiskStatsCard(
                    preview = baselinePreview,
                    currencySymbol = currencySymbol,
                    locale = locale,
                    hasPackPrice = packPrice > 0f,
                )
            }
        }
    }

    if (showDatePickerDialog) {
        AppDatePickerDialog(
            initialDateMillis = selectedStartDate,
            onDateSelected = { utcMillis ->
                userModified = true
                selectedStartDate = resolveQuitTimestampFromPickerMillis(utcPickerMillis = utcMillis)
            },
            onDismissRequest = { showDatePickerDialog = false },
            maxDateMillis = (maxAllowedExclusiveMillis - 1L).coerceAtLeast(MIN_VALID_HISTORICAL_MILLIS),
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
                onBack()
            },
            icon = Icons.Filled.RestartAlt,
            destructive = true,
            vibrationEnabled = vibrationEnabled,
        )
    }
}

private fun normalizeDailyAvg(historicalDailyAvg: Int): Int =
    if (historicalDailyAvg > 0) historicalDailyAvg.coerceIn(MIN_DAILY_AVG, MAX_DAILY_AVG) else 20

@PreviewLightDark
@Composable
private fun BaselineScreenPreview() {
    AppTheme {
        BaselineScreenContent(
            hasBaseline = true,
            historicalStartDate = subtractYearsMillis(System.currentTimeMillis(), 5),
            historicalDailyAvg = 15,
            packPrice = 200f,
            packSize = 20,
            currency = "RUB",
        )
    }
}
