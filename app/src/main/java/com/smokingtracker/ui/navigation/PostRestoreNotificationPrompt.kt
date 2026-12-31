package com.smokingtracker.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.smokingtracker.BackupRestoreUiState
import com.smokingtracker.R
import com.smokingtracker.notification.NotificationAccessState
import com.smokingtracker.notification.NotificationPermissionHelper
import com.smokingtracker.ui.designsystem.AppAlertDialog
import com.smokingtracker.ui.theme.findActivity

internal enum class PostRestoreConfirmAction {
    ENABLE_DIRECTLY,
    REQUEST_RUNTIME_PERMISSION,
    OPEN_SYSTEM_SETTINGS,
}

internal enum class PostRestoreResumeEffect {
    CLEAR_AWAITING_AND_ENABLE,
    CLEAR_AWAITING_ONLY,
    ENABLE_RESTORED,
    REFRESH_ONGOING,
    NONE,
}

internal fun shouldShowPostRestoreNotificationDialog(
    awaitingSystemSettings: Boolean,
    onboardingPendingPrompt: Boolean,
    settingsPendingPrompt: Boolean,
    settingsRestoreState: BackupRestoreUiState,
): Boolean = !awaitingSystemSettings &&
    (onboardingPendingPrompt ||
        (settingsPendingPrompt && settingsRestoreState is BackupRestoreUiState.Idle))

internal fun resolvePostRestoreConfirmAction(
    accessState: NotificationAccessState,
    isTiramisuOrAbove: Boolean,
    canShowRuntimeDialog: Boolean,
): PostRestoreConfirmAction = when {
    accessState == NotificationAccessState.GRANTED ->
        PostRestoreConfirmAction.ENABLE_DIRECTLY
    accessState == NotificationAccessState.RUNTIME_PERMISSION_REQUIRED &&
        isTiramisuOrAbove &&
        canShowRuntimeDialog ->
        PostRestoreConfirmAction.REQUEST_RUNTIME_PERMISSION
    else ->
        PostRestoreConfirmAction.OPEN_SYSTEM_SETTINGS
}

internal fun resolvePostRestoreResumeEffect(
    awaitingSystemSettings: Boolean,
    isDialogVisible: Boolean,
    ongoingNotificationEnabled: Boolean,
    accessState: NotificationAccessState,
): PostRestoreResumeEffect = when {
    awaitingSystemSettings && accessState == NotificationAccessState.GRANTED ->
        PostRestoreResumeEffect.CLEAR_AWAITING_AND_ENABLE
    awaitingSystemSettings ->
        PostRestoreResumeEffect.CLEAR_AWAITING_ONLY
    isDialogVisible && accessState == NotificationAccessState.GRANTED ->
        PostRestoreResumeEffect.ENABLE_RESTORED
    ongoingNotificationEnabled && accessState == NotificationAccessState.GRANTED ->
        PostRestoreResumeEffect.REFRESH_ONGOING
    else ->
        PostRestoreResumeEffect.NONE
}

internal class PostRestoreNotificationController(
    val isDialogVisible: Boolean,
    val accessState: NotificationAccessState,
    val permissionRequestedOnce: Boolean,
    val onConfirm: () -> Unit,
    val onDismiss: () -> Unit,
)

@Composable
internal fun rememberPostRestoreNotificationController(
    onboardingPendingPrompt: Boolean,
    settingsPendingPrompt: Boolean,
    settingsRestoreState: BackupRestoreUiState,
    ongoingNotificationEnabled: Boolean,
    notificationLowPriority: Boolean,
    onDismissPrompts: () -> Unit,
    onEnableRestoredNotification: () -> Unit,
    onRefreshOngoingNotification: () -> Unit,
): PostRestoreNotificationController {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current

    val latestLowPriority by rememberUpdatedState(notificationLowPriority)
    val latestDismissPrompts by rememberUpdatedState(onDismissPrompts)
    val latestEnableRestored by rememberUpdatedState(onEnableRestoredNotification)
    val latestRefreshOngoing by rememberUpdatedState(onRefreshOngoingNotification)

    var awaitingSystemSettings by rememberSaveable { mutableStateOf(false) }
    var permissionRequestedOnce by rememberSaveable { mutableStateOf(false) }
    var accessState by remember {
        mutableStateOf(
            if (isInspectionMode) {
                NotificationAccessState.GRANTED
            } else {
                NotificationPermissionHelper.checkOngoingNotificationAccess(context, notificationLowPriority)
            }
        )
    }

    val isDialogVisible = shouldShowPostRestoreNotificationDialog(
        awaitingSystemSettings = awaitingSystemSettings,
        onboardingPendingPrompt = onboardingPendingPrompt,
        settingsPendingPrompt = settingsPendingPrompt,
        settingsRestoreState = settingsRestoreState,
    )

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        val access = NotificationPermissionHelper.checkOngoingNotificationAccess(context, latestLowPriority)
        accessState = access
        latestDismissPrompts()
        if (access == NotificationAccessState.GRANTED) {
            latestEnableRestored()
        } else if (access == NotificationAccessState.CHANNEL_DISABLED) {
            awaitingSystemSettings = true
            NotificationPermissionHelper.openNotificationSettingsForState(context, access, latestLowPriority)
        }
    }

    LaunchedEffect(isDialogVisible, notificationLowPriority) {
        if (!isInspectionMode && isDialogVisible) {
            val access = NotificationPermissionHelper.checkOngoingNotificationAccess(context, notificationLowPriority)
            accessState = access
            if (access == NotificationAccessState.GRANTED) {
                latestDismissPrompts()
                latestEnableRestored()
            }
        }
    }

    if (!isInspectionMode) {
        LifecycleResumeEffect(
            context,
            ongoingNotificationEnabled,
            notificationLowPriority,
            awaitingSystemSettings,
            isDialogVisible,
        ) {
            val access = NotificationPermissionHelper.checkOngoingNotificationAccess(context, notificationLowPriority)
            accessState = access
            when (
                resolvePostRestoreResumeEffect(
                    awaitingSystemSettings = awaitingSystemSettings,
                    isDialogVisible = isDialogVisible,
                    ongoingNotificationEnabled = ongoingNotificationEnabled,
                    accessState = access,
                )
            ) {
                PostRestoreResumeEffect.CLEAR_AWAITING_AND_ENABLE -> {
                    awaitingSystemSettings = false
                    latestDismissPrompts()
                    latestEnableRestored()
                }
                PostRestoreResumeEffect.CLEAR_AWAITING_ONLY -> {
                    awaitingSystemSettings = false
                }
                PostRestoreResumeEffect.ENABLE_RESTORED -> {
                    latestDismissPrompts()
                    latestEnableRestored()
                }
                PostRestoreResumeEffect.REFRESH_ONGOING -> {
                    latestRefreshOngoing()
                }
                PostRestoreResumeEffect.NONE -> Unit
            }
            onPauseOrDispose { }
        }
    }

    val openSettingsFallback = { access: NotificationAccessState ->
        latestDismissPrompts()
        awaitingSystemSettings = true
        NotificationPermissionHelper.openNotificationSettingsForState(
            context = context,
            state = access,
            lowPriority = latestLowPriority,
        )
    }

    return PostRestoreNotificationController(
        isDialogVisible = isDialogVisible,
        accessState = accessState,
        permissionRequestedOnce = permissionRequestedOnce,
        onConfirm = {
            val currentAccess = NotificationPermissionHelper.checkOngoingNotificationAccess(
                context = context,
                lowPriority = latestLowPriority,
            )
            accessState = currentAccess
            val canShowRuntimeDialog = NotificationPermissionHelper.canShowRuntimePermissionDialog(
                activity = context.findActivity(),
                permissionRequestedOnce = permissionRequestedOnce,
            )
            when (
                resolvePostRestoreConfirmAction(
                    accessState = currentAccess,
                    isTiramisuOrAbove = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                    canShowRuntimeDialog = canShowRuntimeDialog,
                )
            ) {
                PostRestoreConfirmAction.ENABLE_DIRECTLY -> {
                    latestDismissPrompts()
                    latestEnableRestored()
                }
                PostRestoreConfirmAction.REQUEST_RUNTIME_PERMISSION -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionRequestedOnce = true
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openSettingsFallback(currentAccess)
                    }
                }
                PostRestoreConfirmAction.OPEN_SYSTEM_SETTINGS -> {
                    openSettingsFallback(currentAccess)
                }
            }
        },
        onDismiss = { latestDismissPrompts() },
    )
}

@Composable
internal fun PostRestoreNotificationDialog(
    controller: PostRestoreNotificationController,
    vibrationEnabled: Boolean,
) {
    if (!controller.isDialogVisible) return

    val context = LocalContext.current
    val canLaunchRuntimeDialog = resolvePostRestoreConfirmAction(
        accessState = controller.accessState,
        isTiramisuOrAbove = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
        canShowRuntimeDialog = NotificationPermissionHelper.canShowRuntimePermissionDialog(
            activity = context.findActivity(),
            permissionRequestedOnce = controller.permissionRequestedOnce,
        ),
    ) == PostRestoreConfirmAction.REQUEST_RUNTIME_PERMISSION

    AppAlertDialog(
        onDismissRequest = controller.onDismiss,
        icon = Icons.Filled.NotificationsActive,
        title = stringResource(R.string.restore_notification_permission_title),
        text = stringResource(
            if (controller.accessState == NotificationAccessState.CHANNEL_DISABLED) {
                R.string.restore_notification_channel_message
            } else {
                R.string.restore_notification_permission_message
            }
        ),
        confirmText = stringResource(
            if (canLaunchRuntimeDialog) {
                R.string.onboarding_notif_allow
            } else {
                R.string.notification_open_settings
            }
        ),
        dismissText = stringResource(R.string.restore_notification_permission_later),
        vibrationEnabled = vibrationEnabled,
        onConfirm = controller.onConfirm,
    )
}
