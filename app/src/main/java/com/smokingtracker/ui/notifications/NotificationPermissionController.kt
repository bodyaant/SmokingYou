package com.smokingtracker.ui.notifications

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.smokingtracker.notification.NotificationAccessState
import com.smokingtracker.notification.NotificationPermissionHelper
import com.smokingtracker.ui.theme.findActivity

internal enum class NotificationAccessRequestAction {
    ENABLE_DIRECTLY,
    REFRESH_ONLY,
    REQUEST_RUNTIME_PERMISSION,
    OPEN_SETTINGS_AND_AWAIT_ENABLE,
    OPEN_SETTINGS_ONLY,
}

internal enum class NotificationSettingsResumeEffect {
    CLEAR_PENDING_AND_ENABLE,
    CLEAR_PENDING_ONLY,
    REFRESH_ONGOING,
    NONE,
}

internal enum class NotificationPermissionResultEffect {
    ENABLE_NOTIFICATION,
    OPEN_CHANNEL_SETTINGS_AND_AWAIT,
    NONE,
}

internal enum class NotificationToggleStatusKind {
    DISABLED,
    CHANNEL_DISABLED,
    PERMISSION_REQUIRED,
    ENABLED_LOW_PRIORITY,
    ENABLED_DEFAULT_PRIORITY,
}

internal fun resolveNotificationAccessRequestAction(
    accessState: NotificationAccessState,
    isTiramisuOrAbove: Boolean,
    canShowRuntimeDialog: Boolean,
    autoEnableOnReturn: Boolean,
): NotificationAccessRequestAction = when {
    accessState == NotificationAccessState.GRANTED ->
        if (autoEnableOnReturn) {
            NotificationAccessRequestAction.ENABLE_DIRECTLY
        } else {
            NotificationAccessRequestAction.REFRESH_ONLY
        }
    accessState == NotificationAccessState.RUNTIME_PERMISSION_REQUIRED &&
        isTiramisuOrAbove &&
        canShowRuntimeDialog ->
        NotificationAccessRequestAction.REQUEST_RUNTIME_PERMISSION
    else ->
        if (autoEnableOnReturn) {
            NotificationAccessRequestAction.OPEN_SETTINGS_AND_AWAIT_ENABLE
        } else {
            NotificationAccessRequestAction.OPEN_SETTINGS_ONLY
        }
}

internal fun resolveNotificationSettingsResumeEffect(
    pendingEnableAfterSettings: Boolean,
    enabled: Boolean,
    accessState: NotificationAccessState,
): NotificationSettingsResumeEffect = when {
    pendingEnableAfterSettings && accessState == NotificationAccessState.GRANTED ->
        NotificationSettingsResumeEffect.CLEAR_PENDING_AND_ENABLE
    pendingEnableAfterSettings ->
        NotificationSettingsResumeEffect.CLEAR_PENDING_ONLY
    enabled && accessState == NotificationAccessState.GRANTED ->
        NotificationSettingsResumeEffect.REFRESH_ONGOING
    else ->
        NotificationSettingsResumeEffect.NONE
}

internal fun resolveNotificationPermissionResultEffect(
    isGranted: Boolean,
    updatedAccess: NotificationAccessState,
): NotificationPermissionResultEffect = when {
    updatedAccess == NotificationAccessState.GRANTED ->
        NotificationPermissionResultEffect.ENABLE_NOTIFICATION
    isGranted && updatedAccess == NotificationAccessState.CHANNEL_DISABLED ->
        NotificationPermissionResultEffect.OPEN_CHANNEL_SETTINGS_AND_AWAIT
    else ->
        NotificationPermissionResultEffect.NONE
}

internal fun resolveNotificationToggleStatusKind(
    enabled: Boolean,
    accessState: NotificationAccessState,
    lowPriority: Boolean,
): NotificationToggleStatusKind = when {
    !enabled -> NotificationToggleStatusKind.DISABLED
    accessState == NotificationAccessState.CHANNEL_DISABLED -> NotificationToggleStatusKind.CHANNEL_DISABLED
    accessState != NotificationAccessState.GRANTED -> NotificationToggleStatusKind.PERMISSION_REQUIRED
    lowPriority -> NotificationToggleStatusKind.ENABLED_LOW_PRIORITY
    else -> NotificationToggleStatusKind.ENABLED_DEFAULT_PRIORITY
}

@Stable
internal class NotificationPermissionController(
    val accessState: NotificationAccessState,
    val canLaunchRuntimeDialog: Boolean,
    val onToggleEnabled: (Boolean) -> Unit,
    val onRequestOrOpenAccess: () -> Unit,
)

@Composable
internal fun rememberNotificationPermissionController(
    enabled: Boolean,
    lowPriority: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onRefreshNotification: () -> Unit,
): NotificationPermissionController {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current

    val latestLowPriority by rememberUpdatedState(lowPriority)
    val latestOnEnabledChange by rememberUpdatedState(onEnabledChange)
    val latestOnRefreshNotification by rememberUpdatedState(onRefreshNotification)

    var accessState by remember {
        mutableStateOf(
            if (isInspectionMode) {
                NotificationAccessState.GRANTED
            } else {
                NotificationPermissionHelper.checkOngoingNotificationAccess(context, lowPriority)
            },
        )
    }
    var permissionRequestedOnce by rememberSaveable { mutableStateOf(false) }
    var pendingEnableAfterSettings by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(lowPriority) {
        if (!isInspectionMode) {
            accessState = NotificationPermissionHelper.checkOngoingNotificationAccess(context, lowPriority)
        }
    }

    if (!isInspectionMode) {
        LifecycleResumeEffect(context, enabled, lowPriority, pendingEnableAfterSettings) {
            val refreshed = NotificationPermissionHelper.checkOngoingNotificationAccess(context, latestLowPriority)
            accessState = refreshed
            when (
                resolveNotificationSettingsResumeEffect(
                    pendingEnableAfterSettings = pendingEnableAfterSettings,
                    enabled = enabled,
                    accessState = refreshed,
                )
            ) {
                NotificationSettingsResumeEffect.CLEAR_PENDING_AND_ENABLE -> {
                    pendingEnableAfterSettings = false
                    latestOnEnabledChange(true)
                }
                NotificationSettingsResumeEffect.CLEAR_PENDING_ONLY -> {
                    pendingEnableAfterSettings = false
                }
                NotificationSettingsResumeEffect.REFRESH_ONGOING -> {
                    latestOnRefreshNotification()
                }
                NotificationSettingsResumeEffect.NONE -> Unit
            }
            onPauseOrDispose { }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        val updatedAccess = NotificationPermissionHelper.checkOngoingNotificationAccess(context, latestLowPriority)
        accessState = updatedAccess
        when (resolveNotificationPermissionResultEffect(isGranted, updatedAccess)) {
            NotificationPermissionResultEffect.ENABLE_NOTIFICATION -> {
                latestOnEnabledChange(true)
            }
            NotificationPermissionResultEffect.OPEN_CHANNEL_SETTINGS_AND_AWAIT -> {
                pendingEnableAfterSettings = true
                NotificationPermissionHelper.openNotificationSettingsForState(
                    context = context,
                    state = updatedAccess,
                    lowPriority = latestLowPriority,
                )
            }
            NotificationPermissionResultEffect.NONE -> Unit
        }
    }

    fun requestOrOpenNotificationAccess(autoEnableOnReturn: Boolean) {
        val currentAccess = NotificationPermissionHelper.checkOngoingNotificationAccess(context, latestLowPriority)
        accessState = currentAccess
        val canShowRuntimeDialog = NotificationPermissionHelper.canShowRuntimePermissionDialog(
            activity = context.findActivity(),
            permissionRequestedOnce = permissionRequestedOnce,
        )
        when (
            resolveNotificationAccessRequestAction(
                accessState = currentAccess,
                isTiramisuOrAbove = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                canShowRuntimeDialog = canShowRuntimeDialog,
                autoEnableOnReturn = autoEnableOnReturn,
            )
        ) {
            NotificationAccessRequestAction.ENABLE_DIRECTLY -> {
                latestOnEnabledChange(true)
            }
            NotificationAccessRequestAction.REFRESH_ONLY -> {
                latestOnRefreshNotification()
            }
            NotificationAccessRequestAction.REQUEST_RUNTIME_PERMISSION -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionRequestedOnce = true
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    if (autoEnableOnReturn) {
                        pendingEnableAfterSettings = true
                    }
                    NotificationPermissionHelper.openNotificationSettingsForState(
                        context = context,
                        state = currentAccess,
                        lowPriority = latestLowPriority,
                    )
                }
            }
            NotificationAccessRequestAction.OPEN_SETTINGS_AND_AWAIT_ENABLE -> {
                pendingEnableAfterSettings = true
                NotificationPermissionHelper.openNotificationSettingsForState(
                    context = context,
                    state = currentAccess,
                    lowPriority = latestLowPriority,
                )
            }
            NotificationAccessRequestAction.OPEN_SETTINGS_ONLY -> {
                NotificationPermissionHelper.openNotificationSettingsForState(
                    context = context,
                    state = currentAccess,
                    lowPriority = latestLowPriority,
                )
            }
        }
    }

    val canLaunchRuntimeDialog = if (isInspectionMode) {
        false
    } else {
        resolveNotificationAccessRequestAction(
            accessState = accessState,
            isTiramisuOrAbove = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            canShowRuntimeDialog = NotificationPermissionHelper.canShowRuntimePermissionDialog(
                activity = context.findActivity(),
                permissionRequestedOnce = permissionRequestedOnce,
            ),
            autoEnableOnReturn = false,
        ) == NotificationAccessRequestAction.REQUEST_RUNTIME_PERMISSION
    }

    return NotificationPermissionController(
        accessState = accessState,
        canLaunchRuntimeDialog = canLaunchRuntimeDialog,
        onToggleEnabled = { targetState ->
            if (targetState) {
                requestOrOpenNotificationAccess(autoEnableOnReturn = true)
            } else {
                pendingEnableAfterSettings = false
                latestOnEnabledChange(false)
            }
        },
        onRequestOrOpenAccess = {
            requestOrOpenNotificationAccess(autoEnableOnReturn = false)
        },
    )
}
