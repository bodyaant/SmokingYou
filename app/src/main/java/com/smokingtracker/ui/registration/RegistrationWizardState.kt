package com.smokingtracker.ui.registration

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.smokingtracker.notification.NotificationPermissionHelper
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.ui.theme.findActivity

@Stable
internal class RegistrationWizardState(
    private val formState: MutableState<RegistrationFormState>,
    val showNotificationsStep: Boolean,
    private val activeOverlayState: MutableState<RegistrationOverlay?>,
    private val isSubmittingState: MutableState<Boolean>,
    private val permissionRequestedOnceState: MutableState<Boolean>,
    private val hasNotifPermissionState: MutableState<Boolean>,
) {
    val form: RegistrationFormState
        get() = formState.value

    val steps: List<OnboardingStep>
        get() = stepsForGoal(form.selectedGoal, includeNotifications = showNotificationsStep)

    val activeOverlay: RegistrationOverlay?
        get() = activeOverlayState.value

    var isSubmitting: Boolean
        get() = isSubmittingState.value
        set(value) {
            isSubmittingState.value = value
        }

    var permissionRequestedOnce: Boolean
        get() = permissionRequestedOnceState.value
        set(value) {
            permissionRequestedOnceState.value = value
        }

    var hasNotifPermission: Boolean
        get() = hasNotifPermissionState.value
        set(value) {
            hasNotifPermissionState.value = value
        }

    fun updateForm(transform: (RegistrationFormState) -> RegistrationFormState) {
        formState.value = transform(formState.value)
    }

    fun openOverlay(overlay: RegistrationOverlay) {
        activeOverlayState.value = overlay
    }

    fun dismissOverlay() {
        activeOverlayState.value = null
    }

    fun onQuitDatePicked(utcMillis: Long) {
        val resolved = resolveQuitTimestampFromPickerMillis(
            utcPickerMillis = utcMillis,
            preserveNowIfToday = true,
        )
        updateForm { it.copy(customQuitDateMillis = resolved, quitDatePreset = null) }
    }

    fun onSkipPackStep() {
        updateForm { it.withPackStepSkipped() }
    }

    fun canAdvance(step: OnboardingStep): Boolean =
        !isSubmitting && (step != OnboardingStep.PACK || (form.isPriceValid && form.isPackSizeValid))

    fun shouldShowSkip(step: OnboardingStep): Boolean =
        step == OnboardingStep.PACK || (step == OnboardingStep.NOTIFICATIONS && !hasNotifPermission)
}

@Composable
internal fun rememberRegistrationWizardState(
    initialGoal: OnboardingGoal,
    includeNotificationsStep: Boolean?,
    defaultCurrency: String,
): RegistrationWizardState {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current

    val showNotificationsStep = rememberSaveable(includeNotificationsStep) {
        includeNotificationsStep ?: (if (isInspectionMode) true else !areAppNotificationsGranted(context))
    }
    val formState = rememberSaveable(stateSaver = RegistrationFormState.Saver) {
        mutableStateOf(
            RegistrationFormState(
                selectedGoal = initialGoal,
                selectedCurrency = defaultCurrency,
                customQuitDateMillis = System.currentTimeMillis(),
            ),
        )
    }
    val activeOverlayState = rememberSaveable { mutableStateOf<RegistrationOverlay?>(null) }
    val isSubmittingState = rememberSaveable { mutableStateOf(false) }
    val permissionRequestedOnceState = rememberSaveable { mutableStateOf(false) }
    val hasNotifPermissionState = remember {
        mutableStateOf(if (isInspectionMode) false else areAppNotificationsGranted(context))
    }

    return remember(
        formState,
        showNotificationsStep,
        activeOverlayState,
        isSubmittingState,
        permissionRequestedOnceState,
        hasNotifPermissionState,
    ) {
        RegistrationWizardState(
            formState = formState,
            showNotificationsStep = showNotificationsStep,
            activeOverlayState = activeOverlayState,
            isSubmittingState = isSubmittingState,
            permissionRequestedOnceState = permissionRequestedOnceState,
            hasNotifPermissionState = hasNotifPermissionState,
        )
    }
}

internal fun areAppNotificationsGranted(context: Context): Boolean =
    NotificationPermissionHelper.hasAppNotificationPermission(context)

internal fun handleNotificationPermissionRequest(
    context: Context,
    permissionRequestedOnce: Boolean,
    onMarkPermissionRequested: () -> Unit,
    launchRuntimeRequest: () -> Unit,
) {
    if (NotificationPermissionHelper.isRuntimePermissionRequired(context) &&
        NotificationPermissionHelper.canShowRuntimePermissionDialog(
            activity = context.findActivity(),
            permissionRequestedOnce = permissionRequestedOnce,
        )
    ) {
        onMarkPermissionRequested()
        launchRuntimeRequest()
        return
    }
    NotificationPermissionHelper.openAppNotificationSettings(context)
}
