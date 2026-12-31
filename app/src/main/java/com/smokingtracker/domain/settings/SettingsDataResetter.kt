package com.smokingtracker.domain.settings

import android.util.Log
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.NotificationPreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.data.repository.TriggerRepository
import com.smokingtracker.notification.OngoingNotificationManager
import com.smokingtracker.widget.WidgetUpdateManager
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SettingsDataResetter(
    private val repository: SmokingRepository,
    private val userPreferences: UserPreferences,
    private val appMetaPreferences: AppMetaPreferences,
    private val notificationPreferences: NotificationPreferences,
    private val triggerRepository: TriggerRepository,
    private val ongoingNotificationManager: OngoingNotificationManager,
    private val widgetUpdateManager: WidgetUpdateManager,
) {
    private val resetMutex = Mutex()

    suspend fun resetAllSmokingData(): Boolean = resetMutex.withLock {
        val cleared = repository.clearAllEntries()
        if (!cleared) {
            Log.e(TAG, "Aborting resetAllSmokingData because repository.clearAllEntries() failed")
            return@withLock false
        }
        userPreferences.resetUserData()
        appMetaPreferences.resetAppMeta()
        notificationPreferences.resetNotificationPreferences()
        triggerRepository.clearTriggers()
        ongoingNotificationManager.update()
        widgetUpdateManager.updateAllAsync(forceStaticWidgets = true)
        true
    }

    companion object {
        private const val TAG = "SettingsDataResetter"
    }
}
