package com.smokingtracker

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Build
import android.util.Log
import com.google.gson.Gson
import com.smokingtracker.data.backup.BackupData
import com.smokingtracker.data.backup.BackupSanitizer
import com.smokingtracker.data.backup.BackupSnapshot
import com.smokingtracker.data.backup.BackupSnapshotStore
import com.smokingtracker.data.backup.RestoredNotificationDecision
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.AppIconPreset
import com.smokingtracker.notification.NotificationAccessState
import com.smokingtracker.notification.NotificationPermissionHelper
import com.smokingtracker.notification.OngoingNotificationManager
import com.smokingtracker.util.LocaleHelper
import com.smokingtracker.widget.WidgetUpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

typealias RestoreResult = com.smokingtracker.data.backup.RestoreResult

class BackupManager(
    private val application: Application,
    private val snapshotStore: BackupSnapshotStore,
    private val achievementsCoordinator: AchievementsCoordinator,
    private val appIconManager: AppIconManager,
    private val widgetUpdateManager: WidgetUpdateManager,
    private val gson: Gson = Gson(),
    private val ongoingNotificationManager: OngoingNotificationManager? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
    private val notificationAccessChecker: (Context, Boolean) -> NotificationAccessState =
        NotificationPermissionHelper::checkOngoingNotificationAccess,
) {

    suspend fun backup(uri: Uri): Unit = withContext(ioDispatcher) {
        val snapshot = snapshotStore.capture { LocaleHelper.getSelectedLanguageTag(application) }
        val data = snapshot.toBackupData()

        val outputStream = try {
            application.contentResolver.openOutputStream(uri, "wt")
        } catch (_: Exception) {
            null
        } ?: application.contentResolver.openOutputStream(uri)
        ?: throw IOException("Failed to open OutputStream for URI: $uri")

        outputStream.use { stream ->
            BufferedWriter(OutputStreamWriter(stream, StandardCharsets.UTF_8)).use { writer ->
                gson.toJson(data, writer)
                writer.flush()
            }
        }

        snapshotStore.markBackupCompleted()
        achievementsCoordinator.checkAndUpdateSuspend()
    }

    suspend fun restore(uri: Uri): RestoreResult = withContext(ioDispatcher) {
        val rawJson = application.contentResolver.openInputStream(uri)?.use { stream ->
            BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                reader.readText()
            }
        } ?: throw IOException("Failed to open InputStream for URI: $uri")

        val data = parseAndValidateBackupJson(rawJson)
        val now = System.currentTimeMillis()
        val newEntities = BackupSanitizer.sanitizeBackupEntries(data, now)
        val previousSnapshot = snapshotStore.capture { LocaleHelper.getSelectedLanguageTag(application) }

        try {
            return@withContext performRestore(data, newEntities, now)
        } catch (e: CancellationException) {
            rollbackSafely(previousSnapshot, "Rollback failed on cancellation")
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Restore failed, rolling back to previous snapshot", e)
            rollbackSafely(previousSnapshot, "Rollback failed")
            throw e
        }
    }

    internal fun parseAndValidateBackupJson(rawJson: String): BackupData =
        BackupSanitizer.parseBackupData(rawJson, gson)

    private suspend fun performRestore(
        data: BackupData,
        newEntities: List<SmokingEntryEntity>,
        now: Long,
    ): RestoreResult {
        val notificationDecision = resolveNotificationDecision(data)
        val restoredSnapshot = BackupSanitizer.sanitizeToSnapshot(
            data = data,
            entries = newEntities,
            notificationEffectiveEnabled = notificationDecision.effectiveEnabled,
            nowMillis = now,
            gson = gson,
        )

        snapshotStore.apply(restoredSnapshot, strictPersistence = true)
        appIconManager.applyIcon(AppIconPreset.fromName(restoredSnapshot.appIcon))

        val previousLangTag = LocaleHelper.getSelectedLanguageTag(application)?.trim().orEmpty()
        val restoredLangTag = restoredSnapshot.appLanguageTag.orEmpty()
        val languageChanged = !previousLangTag.equals(restoredLangTag, ignoreCase = true)
        runCatching {
            withContext(mainDispatcher) {
                LocaleHelper.changeLanguage(application, restoredLangTag)
            }
        }.onFailure { e ->
            Log.w(TAG, "Failed to apply restored language tag: '$restoredLangTag'", e)
        }

        achievementsCoordinator.checkAndUpdateSuspend(suppressAlerts = true)
        refreshOngoingNotification(refreshChannels = true)
        widgetUpdateManager.updateAll(application, forceStaticWidgets = true)
        return RestoreResult(
            requiresActivityRecreate = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && languageChanged,
            needsNotificationPermission = notificationDecision.needsPermissionPrompt,
        )
    }

    private suspend fun rollbackSafely(snapshot: BackupSnapshot, failureLog: String) {
        withContext(NonCancellable) {
            try {
                rollbackToSnapshot(snapshot)
            } catch (rollbackError: Exception) {
                Log.e(TAG, failureLog, rollbackError)
            }
        }
    }

    private suspend fun rollbackToSnapshot(snapshot: BackupSnapshot) {
        snapshotStore.apply(snapshot, strictPersistence = false)
        try {
            appIconManager.applyIcon(AppIconPreset.fromName(snapshot.appIcon))
        } catch (e: Exception) {
            Log.w(TAG, "Failed to restore app icon during rollback", e)
        }
        runCatching {
            withContext(mainDispatcher) {
                LocaleHelper.changeLanguage(application, snapshot.appLanguageTag.orEmpty())
            }
        }.onFailure { e ->
            Log.w(TAG, "Failed to restore language during rollback", e)
        }
        runCatching {
            refreshOngoingNotification(refreshChannels = false)
            widgetUpdateManager.updateAll(application, forceStaticWidgets = true)
        }.onFailure { e ->
            Log.w(TAG, "Failed to refresh notifications/widgets during rollback", e)
        }
    }

    private fun resolveNotificationDecision(data: BackupData): RestoredNotificationDecision {
        val backupNotificationEnabled = data.notificationEnabled ?: false
        val backupNotificationLowPriority = data.notificationLowPriority ?: true
        return if (backupNotificationEnabled) {
            SmokingTrackerApp.ensureNotificationChannels(application, forceRefresh = true)
            BackupSanitizer.resolveRestoredNotificationState(
                backupNotificationEnabled = true,
                accessState = notificationAccessChecker(application, backupNotificationLowPriority),
            )
        } else {
            RestoredNotificationDecision(effectiveEnabled = false, needsPermissionPrompt = false)
        }
    }

    private suspend fun refreshOngoingNotification(refreshChannels: Boolean) {
        if (ongoingNotificationManager != null) {
            ongoingNotificationManager.updateSuspend(application, refreshChannels = refreshChannels)
        } else {
            OngoingNotificationManager.updateSuspend(application, refreshChannels = refreshChannels)
        }
    }

    companion object {
        private const val TAG = "BackupManager"
        const val CURRENT_BACKUP_VERSION = com.smokingtracker.data.backup.CURRENT_BACKUP_VERSION
    }
}
