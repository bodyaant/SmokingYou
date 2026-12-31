package com.smokingtracker.ui

import android.Manifest
import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.smokingtracker.BackupRestoreUiState
import com.smokingtracker.ui.designsystem.AppDatePickerDialog
import com.smokingtracker.ui.registration.OnboardingGoal
import com.smokingtracker.ui.registration.OnboardingStep
import com.smokingtracker.ui.registration.RegistrationOverlay
import com.smokingtracker.ui.registration.RegistrationWizardState
import com.smokingtracker.ui.registration.areAppNotificationsGranted
import com.smokingtracker.ui.registration.components.OnboardingMedicalDisclaimerSheet
import com.smokingtracker.ui.registration.components.RegistrationBackgroundBlobs
import com.smokingtracker.ui.registration.components.RegistrationFooterCta
import com.smokingtracker.ui.registration.components.RegistrationTopChrome
import com.smokingtracker.ui.registration.detectDefaultCurrency
import com.smokingtracker.ui.registration.handleNotificationPermissionRequest
import com.smokingtracker.ui.registration.rememberRegistrationWizardState
import com.smokingtracker.ui.registration.steps.GoalSelectionStep
import com.smokingtracker.ui.registration.steps.NotificationPermissionStep
import com.smokingtracker.ui.registration.steps.PackAndCurrencyStep
import com.smokingtracker.ui.registration.steps.ReduceSetupStep
import com.smokingtracker.ui.registration.steps.SmokeFreeSetupStep
import com.smokingtracker.ui.registration.steps.WelcomeStep
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

typealias OnboardingConfig = com.smokingtracker.ui.registration.OnboardingConfig

@Composable
fun RegistrationScreen(
    onRegister: (OnboardingConfig) -> Unit,
    onSubmitWithResult: ((OnboardingConfig, (Boolean) -> Unit) -> Unit)? = null,
    restoreOperationState: BackupRestoreUiState = BackupRestoreUiState.Idle,
    onRestoreBackup: ((Uri, onSuccess: () -> Unit, onError: () -> Unit) -> Unit)? = null,
    onResetRestoreState: () -> Unit = {},
) {
    RegistrationScreenContent(
        onRegister = onRegister,
        onSubmitWithResult = onSubmitWithResult,
        restoreOperationState = restoreOperationState,
        onRestoreBackup = onRestoreBackup,
        onResetRestoreState = onResetRestoreState,
    )
}

// No top app bar: onboarding has custom page chrome and handles system bar insets directly.
@Composable
internal fun RegistrationScreenContent(
    onRegister: (OnboardingConfig) -> Unit,
    onSubmitWithResult: ((OnboardingConfig, (Boolean) -> Unit) -> Unit)? = null,
    initialPage: Int = 0,
    initialGoal: OnboardingGoal = OnboardingGoal.TRACK_ONLY,
    includeNotificationsStep: Boolean? = null,
    restoreOperationState: BackupRestoreUiState = BackupRestoreUiState.Idle,
    onRestoreBackup: ((Uri, onSuccess: () -> Unit, onError: () -> Unit) -> Unit)? = null,
    onResetRestoreState: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val focusManager = LocalFocusManager.current
    val isInspectionMode = LocalInspectionMode.current
    val locale = LocalLocale.current.platformLocale
    val scope = rememberCoroutineScope()
    val defaultCurrency = remember(locale) { detectDefaultCurrency(locale) }
    val wizard = rememberRegistrationWizardState(
        initialGoal = initialGoal,
        includeNotificationsStep = includeNotificationsStep,
        defaultCurrency = defaultCurrency,
    )
    val steps = wizard.steps
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, steps.lastIndex),
        pageCount = { steps.size },
    )

    if (!isInspectionMode) {
        LifecycleResumeEffect(context) {
            wizard.hasNotifPermission = areAppNotificationsGranted(context)
            onPauseOrDispose { }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        wizard.hasNotifPermission = areAppNotificationsGranted(context)
    }

    val activePage = pagerState.targetPage.coerceIn(0, steps.lastIndex)
    val activeStep = steps[activePage]
    val isLastPage = activePage == steps.lastIndex

    fun navigateToPage(targetPage: Int) {
        if (pagerState.isScrollInProgress || wizard.isSubmitting) return
        val clamped = targetPage.coerceIn(0, steps.lastIndex)
        if (clamped == pagerState.settledPage) return
        focusManager.clearFocus()
        scope.launch { pagerState.animateScrollToPage(clamped) }
    }

    fun submitOnboarding() {
        if (wizard.isSubmitting) return
        wizard.isSubmitting = true
        focusManager.clearFocus()
        HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic)
        val config = wizard.form.toOnboardingConfig()
        if (onSubmitWithResult != null) {
            onSubmitWithResult(config) { success ->
                if (!success) {
                    wizard.isSubmitting = false
                }
            }
        } else {
            onRegister(config)
        }
    }

    BackHandler(enabled = activePage > 0 && !wizard.isSubmitting) {
        navigateToPage(pagerState.settledPage - 1)
    }

    LaunchedEffect(wizard.isSubmitting) {
        if (wizard.isSubmitting) {
            delay(6_000L)
            wizard.isSubmitting = false
        }
    }

    RegistrationOverlays(
        wizard = wizard,
        restoreOperationState = restoreOperationState,
        onRestoreBackup = onRestoreBackup,
        onResetRestoreState = onResetRestoreState,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        RegistrationBackgroundBlobs(activeStep = activeStep)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            RegistrationTopChrome(
                activePage = activePage,
                stepsCount = steps.size,
                showSkip = wizard.shouldShowSkip(activeStep),
                onBack = {
                    if (!pagerState.isScrollInProgress && !wizard.isSubmitting) {
                        navigateToPage(pagerState.settledPage - 1)
                    }
                },
                onSkip = {
                    if (!pagerState.isScrollInProgress && !wizard.isSubmitting) {
                        val settled = pagerState.settledPage.coerceIn(0, steps.lastIndex)
                        when (steps[settled]) {
                            OnboardingStep.PACK -> {
                                wizard.onSkipPackStep()
                                if (settled == steps.lastIndex) submitOnboarding() else navigateToPage(settled + 1)
                            }
                            OnboardingStep.NOTIFICATIONS -> submitOnboarding()
                            else -> navigateToPage(settled + 1)
                        }
                    }
                },
            )

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier.weight(1f),
            ) { page ->
                when (steps.getOrElse(page) { OnboardingStep.PACK }) {
                    OnboardingStep.WELCOME -> WelcomeStep(
                        onOpenRestoreBackup = if (onRestoreBackup != null) {
                            { wizard.openOverlay(RegistrationOverlay.RESTORE_BACKUP) }
                        } else {
                            null
                        },
                    )
                    OnboardingStep.GOAL -> GoalSelectionStep(
                        selectedGoal = wizard.form.selectedGoal,
                        onSelectGoal = { goal -> wizard.updateForm { it.copy(selectedGoal = goal) } },
                    )
                    OnboardingStep.REDUCE_SETUP -> ReduceSetupStep(
                        state = wizard.form,
                        onUpdate = wizard::updateForm,
                    )
                    OnboardingStep.SMOKE_FREE_SETUP -> SmokeFreeSetupStep(
                        state = wizard.form,
                        onUpdate = wizard::updateForm,
                        onPickCustomQuitDate = { wizard.openOverlay(RegistrationOverlay.QUIT_DATE_PICKER) },
                    )
                    OnboardingStep.PACK -> PackAndCurrencyStep(
                        defaultCurrency = defaultCurrency,
                        state = wizard.form,
                        onUpdate = wizard::updateForm,
                    )
                    OnboardingStep.NOTIFICATIONS -> NotificationPermissionStep(
                        hasPermission = wizard.hasNotifPermission,
                        onRequestPermission = {
                            handleNotificationPermissionRequest(
                                context = context,
                                permissionRequestedOnce = wizard.permissionRequestedOnce,
                                onMarkPermissionRequested = { wizard.permissionRequestedOnce = true },
                                launchRuntimeRequest = {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                            )
                        },
                    )
                }
            }

            RegistrationFooterCta(
                isLastPage = isLastPage,
                isNextEnabled = wizard.canAdvance(activeStep),
                onPrimaryClick = {
                    if (pagerState.isScrollInProgress || wizard.isSubmitting) return@RegistrationFooterCta
                    val settled = pagerState.settledPage.coerceIn(0, steps.lastIndex)
                    if (settled == steps.lastIndex) submitOnboarding() else navigateToPage(settled + 1)
                },
                onOpenDisclaimer = { wizard.openOverlay(RegistrationOverlay.MEDICAL_DISCLAIMER) },
            )
        }
    }
}

@Composable
private fun RegistrationOverlays(
    wizard: RegistrationWizardState,
    restoreOperationState: BackupRestoreUiState,
    onRestoreBackup: ((Uri, onSuccess: () -> Unit, onError: () -> Unit) -> Unit)?,
    onResetRestoreState: () -> Unit,
) {
    when (wizard.activeOverlay) {
        RegistrationOverlay.QUIT_DATE_PICKER -> AppDatePickerDialog(
            initialDateMillis = wizard.form.customQuitDateMillis,
            onDateSelected = wizard::onQuitDatePicked,
            onDismissRequest = wizard::dismissOverlay,
        )
        RegistrationOverlay.RESTORE_BACKUP -> if (onRestoreBackup != null) {
            RestoreBottomSheet(
                onDismissRequest = {
                    onResetRestoreState()
                    wizard.dismissOverlay()
                },
                onRestoreData = onRestoreBackup,
                operationState = restoreOperationState,
                onResetOperationState = onResetRestoreState,
            )
        }
        RegistrationOverlay.MEDICAL_DISCLAIMER -> OnboardingMedicalDisclaimerSheet(
            onDismissRequest = wizard::dismissOverlay,
        )
        null -> Unit
    }
}

@Preview(name = "Welcome - Light", showBackground = true)
@Preview(name = "Welcome - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
fun RegistrationScreenPreview() {
    AppTheme {
        RegistrationScreenContent(
            onRegister = { },
            onRestoreBackup = { _, _, _ -> },
        )
    }
}
