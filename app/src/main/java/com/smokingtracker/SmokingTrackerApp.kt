package com.smokingtracker

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.util.Log
import com.smokingtracker.data.local.SmokingEntryEntity
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.NotificationPreferences
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.di.ApplicationScopeQualifier
import com.smokingtracker.di.appModule
import com.smokingtracker.notification.OngoingNotificationManager
import com.smokingtracker.util.LocaleHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class SmokingTrackerApp : Application() {

    private val repository: SmokingRepository by inject()
    private val appMetaPreferences: AppMetaPreferences by inject()
    private val notificationPreferences: NotificationPreferences by inject()
    private val ongoingNotificationManager: OngoingNotificationManager by inject()
    private val applicationScope: CoroutineScope by inject(ApplicationScopeQualifier)

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.localizedContext(base))
    }

    override fun onCreate() {
        super.onCreate()
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidLogger(if (BuildConfig.DEBUG) Level.DEBUG else Level.ERROR)
                androidContext(this@SmokingTrackerApp)
                modules(appModule)
            }
        }

        applicationScope.launch {
            try {
                ensureNotificationChannels(this@SmokingTrackerApp)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize notification channels", e)
            }

            try {
                if (appMetaPreferences.hasOldData.first()) {
                    val (oldEntries, oldTriggers) = appMetaPreferences.getOldEntries()
                    val migrated = if (oldEntries.isNotEmpty()) {
                        val entities = oldEntries.map { ts ->
                            SmokingEntryEntity(timestamp = ts, trigger = oldTriggers[ts], isResisted = false)
                        }
                        repository.insertLegacyEntries(entities)
                    } else {
                        true
                    }
                    if (migrated) {
                        appMetaPreferences.clearOldEntries()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to migrate legacy smoking entries from DataStore to Room", e)
            }

            try {
                if (notificationPreferences.ongoingNotificationEnabled.first()) {
                    ongoingNotificationManager.updateSuspend(this@SmokingTrackerApp)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to update ongoing notification on startup", e)
            }
        }
    }

    companion object {
        private const val TAG = "SmokingTrackerApp"
        private const val LEGACY_ACHIEVEMENTS_CHANNEL_ID = "achievements_channel"
        const val CHANNEL_ONGOING_LOW = "ongoing_status_channel_low"
        const val CHANNEL_ONGOING_DEFAULT = "ongoing_status_channel_default"

        @Volatile
        private var channelsCreated = false

        fun ensureNotificationChannels(context: Context, forceRefresh: Boolean = false) {
            val appContext = context.applicationContext ?: context
            val notificationManager = appContext.getSystemService(NotificationManager::class.java) ?: return
            fun hasAllChannels(): Boolean =
                notificationManager.getNotificationChannel(CHANNEL_ONGOING_LOW) != null &&
                    notificationManager.getNotificationChannel(CHANNEL_ONGOING_DEFAULT) != null

            if (channelsCreated && !forceRefresh && hasAllChannels()) return
            synchronized(this) {
                if (channelsCreated && !forceRefresh && hasAllChannels()) return
                val localizedContext = LocaleHelper.localizedContext(appContext)

                notificationManager.deleteNotificationChannel(LEGACY_ACHIEVEMENTS_CHANNEL_ID)

                val ongoingLowChannel = NotificationChannel(
                    CHANNEL_ONGOING_LOW,
                    localizedContext.getString(R.string.notification_channel_ongoing_low_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = localizedContext.getString(R.string.notification_channel_ongoing_desc)
                    setShowBadge(false)
                }

                val ongoingDefaultChannel = NotificationChannel(
                    CHANNEL_ONGOING_DEFAULT,
                    localizedContext.getString(R.string.notification_channel_ongoing_default_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = localizedContext.getString(R.string.notification_channel_ongoing_desc)
                    setShowBadge(false)
                    setSound(null, null)
                    enableVibration(false)
                }

                notificationManager.createNotificationChannels(
                    listOf(ongoingLowChannel, ongoingDefaultChannel)
                )
                channelsCreated = true
            }
        }
    }
}
