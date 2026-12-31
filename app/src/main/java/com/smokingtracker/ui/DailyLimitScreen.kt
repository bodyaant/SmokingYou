package com.smokingtracker.ui

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.DailyLimitViewModel
import com.smokingtracker.R
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.preferences.WakingSchedule
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.ui.dailylimit.DailyLimitEnabledBody
import com.smokingtracker.ui.dailylimit.DailyLimitFormSource
import com.smokingtracker.ui.dailylimit.DailyLimitFormState
import com.smokingtracker.ui.dailylimit.DailyLimitMasterSection
import com.smokingtracker.ui.dailylimit.rememberDailyLimitFormState
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.ScreenBottomActionBar
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing
import org.koin.androidx.compose.koinViewModel

@Composable
fun DailyLimitScreen(
    onBack: () -> Unit,
    viewModel: DailyLimitViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DailyLimitScreenContent(
        dailyLimit = uiState.dailyLimit,
        taperingPlanEnabled = uiState.taperingPlanEnabled,
        taperingIntervalDays = uiState.taperingIntervalDays,
        showLimitOnGraph = uiState.showLimitOnGraph,
        pacingTimerEnabled = uiState.pacingTimerEnabled,
        wakingSchedule = uiState.wakingSchedule,
        packPrice = uiState.packPrice,
        packSize = uiState.packSize,
        currency = uiState.currency,
        onSaveAll = viewModel::saveDailyLimitSettings,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DailyLimitScreenContent(
    dailyLimit: Int,
    taperingPlanEnabled: Boolean = false,
    taperingIntervalDays: Int = TaperingCalculator.DEFAULT_INTERVAL_DAYS,
    showLimitOnGraph: Boolean = true,
    pacingTimerEnabled: Boolean = false,
    wakingSchedule: WakingSchedule = WakingSchedule.DEFAULT,
    packPrice: Float = 0f,
    packSize: Int = UserPreferences.DEFAULT_PACK_SIZE,
    currency: String = "",
    vibrationEnabled: Boolean = LocalVibrationEnabled.current,
    onSaveAll: (Int, Boolean, Int, Boolean, Boolean, WakingSchedule) -> Unit = { _, _, _, _, _, _ -> },
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val motion = MaterialTheme.motionScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val currencySymbol = remember(currency) {
        DailyLimitFormState.resolveCurrencySymbol(currency)
    }
    val formSource = DailyLimitFormSource(
        dailyLimit = dailyLimit,
        taperingPlanEnabled = taperingPlanEnabled,
        taperingIntervalDays = taperingIntervalDays,
        showLimitOnGraph = showLimitOnGraph,
        pacingTimerEnabled = pacingTimerEnabled,
        wakingSchedule = wakingSchedule,
    )
    val formState = rememberDailyLimitFormState(formSource)
    val savedStr = stringResource(R.string.settings_saved)

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // Outer Scaffold in Navigation.kt already applies horizontal safeDrawing insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopAppBar(
                title = stringResource(R.string.settings_daily_limit),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            ScreenBottomActionBar(
                buttonText = stringResource(R.string.pack_save_button),
                icon = Icons.Default.Check,
                onClick = {
                    val payload = formState.buildSavePayload()
                    onSaveAll(
                        payload.dailyLimit,
                        payload.taperingPlanEnabled,
                        payload.taperingIntervalDays,
                        payload.showLimitOnGraph,
                        payload.pacingTimerEnabled,
                        payload.wakingSchedule,
                    )
                    Toast.makeText(context, savedStr, Toast.LENGTH_SHORT).show()
                    onBack()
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
            DailyLimitMasterSection(
                limitEnabled = formState.limitEnabled,
                limitValue = formState.limitValue,
                onLimitEnabledChange = formState::onLimitEnabledChange,
            )

            AnimatedVisibility(
                visible = formState.limitEnabled,
                enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
            ) {
                DailyLimitEnabledBody(
                    formState = formState,
                    packPrice = packPrice,
                    packSize = packSize,
                    currencySymbol = currencySymbol,
                    vibrationEnabled = vibrationEnabled,
                    haptic = haptic,
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun DailyLimitScreenPreview() {
    AppTheme {
        DailyLimitScreenContent(
            dailyLimit = 15,
            taperingPlanEnabled = true,
            taperingIntervalDays = 7,
            packPrice = 200f,
            packSize = 20,
            currency = "RUB",
            vibrationEnabled = false,
        )
    }
}

@PreviewLightDark
@Composable
private fun DailyLimitScreenDisabledPreview() {
    AppTheme {
        DailyLimitScreenContent(
            dailyLimit = 0,
            vibrationEnabled = false,
        )
    }
}

@Preview(name = "Compact Large Font", widthDp = 320, fontScale = 1.3f, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DailyLimitScreenCompactLargeFontPreview() {
    AppTheme {
        DailyLimitScreenContent(
            dailyLimit = 12,
            taperingPlanEnabled = true,
            taperingIntervalDays = 7,
            packPrice = 200f,
            packSize = 20,
            currency = "RUB",
            vibrationEnabled = false,
        )
    }
}
