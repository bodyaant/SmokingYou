package com.smokingtracker.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.BaselineViewModel
import com.smokingtracker.R
import com.smokingtracker.data.AppMode
import com.smokingtracker.subtractYearsMillis
import com.smokingtracker.ui.baseline.BaselineDailyAvgCard
import com.smokingtracker.ui.baseline.BaselineDialogsHost
import com.smokingtracker.ui.baseline.BaselineFormSource
import com.smokingtracker.ui.baseline.BaselineFormState
import com.smokingtracker.ui.baseline.BaselinePreviewSection
import com.smokingtracker.ui.baseline.BaselineStartDateCard
import com.smokingtracker.ui.baseline.rememberBaselineFormState
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.AppTopBarIconButton
import com.smokingtracker.ui.designsystem.ScreenBottomActionBar
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing
import org.koin.androidx.compose.koinViewModel

@Composable
fun BaselineScreen(
    onBack: () -> Unit,
    viewModel: BaselineViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BaselineScreenContent(
        hasBaseline = uiState.hasHistoricalBaseline,
        historicalStartDate = uiState.historicalStartDate,
        historicalDailyAvg = uiState.historicalDailyAvg,
        packPrice = uiState.packPrice,
        packSize = uiState.packSize,
        currency = uiState.currency,
        appMode = uiState.appMode,
        quitDateMillis = uiState.quitDateMillis,
        vibrationEnabled = uiState.vibrationEnabled,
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
    val locale = LocalLocale.current.platformLocale
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val currencySymbol = remember(currency) { currencySymbol(currency) }
    val savedStr = stringResource(R.string.settings_saved)

    val referenceEndMillis = remember(appMode, quitDateMillis) {
        BaselineFormState.resolveReferenceEndMillis(
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            nowMillis = System.currentTimeMillis(),
        )
    }
    val maxAllowedExclusiveMillis = remember(appMode, quitDateMillis) {
        BaselineFormState.resolveMaxAllowedExclusiveMillis(
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            nowMillis = System.currentTimeMillis(),
        )
    }
    val formState = rememberBaselineFormState(
        BaselineFormSource(
            hasBaseline = hasBaseline,
            historicalStartDate = historicalStartDate,
            historicalDailyAvg = historicalDailyAvg,
            referenceEndMillis = referenceEndMillis,
        ),
    )

    val baselinePreview = remember(
        formState.selectedStartDate,
        formState.dailyAvg,
        packPrice,
        packSize,
        referenceEndMillis,
    ) {
        BaselineFormState.calculateBaselinePreview(
            selectedStartDate = formState.selectedStartDate,
            dailyAvg = formState.dailyAvg,
            packPrice = packPrice,
            packSize = packSize,
            referenceEndMillis = referenceEndMillis,
            nowMillis = System.currentTimeMillis(),
        )
    }
    val selectedPresetYears = remember(formState.selectedStartDate, referenceEndMillis) {
        BaselineFormState.resolveSelectedPresetYears(
            selectedStartDate = formState.selectedStartDate,
            referenceEndMillis = referenceEndMillis,
        )
    }
    val isStartDateValid = BaselineFormState.isStartDateValid(
        selectedStartDate = formState.selectedStartDate,
        maxAllowedExclusiveMillis = maxAllowedExclusiveMillis,
    )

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
                            onClick = formState::openResetConfirmation,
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
                    formState.buildSavePayload(maxAllowedExclusiveMillis)?.let { payload ->
                        onSaveBaseline(payload.startDate, payload.dailyAvg)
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

            BaselineDailyAvgCard(
                formState = formState,
                vibrationEnabled = vibrationEnabled,
                haptic = haptic,
            )

            BaselineStartDateCard(
                selectedStartDate = formState.selectedStartDate,
                selectedPresetYears = selectedPresetYears,
                preview = baselinePreview,
                locale = locale,
                vibrationEnabled = vibrationEnabled,
                onOpenDatePicker = formState::openDatePicker,
                onSelectPresetYears = { years ->
                    formState.selectDurationPreset(years, referenceEndMillis)
                },
            )

            BaselinePreviewSection(
                preview = baselinePreview,
                currencySymbol = currencySymbol,
                locale = locale,
                hasPackPrice = packPrice > 0f,
            )
        }
    }

    BaselineDialogsHost(
        dialogState = formState.dialogState,
        selectedStartDate = formState.selectedStartDate,
        maxAllowedExclusiveMillis = maxAllowedExclusiveMillis,
        vibrationEnabled = vibrationEnabled,
        onDatePicked = formState::onDatePicked,
        onConfirmReset = {
            onClearBaseline()
            formState.dismissDialog()
            onBack()
        },
        onDismiss = formState::dismissDialog,
    )
}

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
