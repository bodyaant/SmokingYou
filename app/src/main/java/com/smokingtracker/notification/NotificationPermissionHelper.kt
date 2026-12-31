package com.smokingtracker.notification

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.smokingtracker.SmokingTrackerApp

enum class NotificationAccessState {
    GRANTED,
    RUNTIME_PERMISSION_REQUIRED,
    APP_NOTIFICATIONS_DISABLED,
    CHANNEL_DISABLED,
}

object NotificationPermissionHelper {

    fun channelIdForPriority(lowPriority: Boolean): String =
        if (lowPriority) {
            SmokingTrackerApp.CHANNEL_ONGOING_LOW
        } else {
            SmokingTrackerApp.CHANNEL_ONGOING_DEFAULT
        }

    internal fun resolveAccessState(
        sdkInt: Int,
        runtimePermissionGranted: Boolean,
        appNotificationsEnabled: Boolean,
        channelEnabled: Boolean,
    ): NotificationAccessState = when {
        sdkInt >= Build.VERSION_CODES.TIRAMISU && !runtimePermissionGranted ->
            NotificationAccessState.RUNTIME_PERMISSION_REQUIRED
        !appNotificationsEnabled ->
            NotificationAccessState.APP_NOTIFICATIONS_DISABLED
        !channelEnabled ->
            NotificationAccessState.CHANNEL_DISABLED
        else ->
            NotificationAccessState.GRANTED
    }

    fun isRuntimePermissionRequired(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED

    fun hasAppNotificationPermission(context: Context): Boolean =
        !isRuntimePermissionRequired(context) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun checkOngoingNotificationAccess(
        context: Context,
        lowPriority: Boolean,
    ): NotificationAccessState {
        SmokingTrackerApp.ensureNotificationChannels(context)
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val appEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val channel = notificationManager?.getNotificationChannel(channelIdForPriority(lowPriority))
        val channelEnabled = channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
        return resolveAccessState(
            sdkInt = Build.VERSION.SDK_INT,
            runtimePermissionGranted = runtimeGranted,
            appNotificationsEnabled = appEnabled,
            channelEnabled = channelEnabled,
        )
    }

    fun canShowRuntimePermissionDialog(
        activity: Activity?,
        permissionRequestedOnce: Boolean,
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val canShowRationale = activity != null &&
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        return !permissionRequestedOnce || canShowRationale
    }

    fun openAppNotificationSettings(context: Context) {
        val notifIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val detailsIntent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(notifIntent)
        } catch (_: Exception) {
            try {
                context.startActivity(detailsIntent)
            } catch (_: Exception) {
            }
        }
    }

    fun openChannelNotificationSettings(context: Context, channelId: String) {
        val channelIntent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(channelIntent)
        } catch (_: Exception) {
            openAppNotificationSettings(context)
        }
    }

    fun openNotificationSettingsForState(
        context: Context,
        state: NotificationAccessState,
        lowPriority: Boolean,
    ) {
        if (state == NotificationAccessState.CHANNEL_DISABLED) {
            openChannelNotificationSettings(context, channelIdForPriority(lowPriority))
        } else {
            openAppNotificationSettings(context)
        }
    }
}
