package com.smokingtracker.notification

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.smokingtracker.MainActivity
import com.smokingtracker.R
import com.smokingtracker.SmokingTrackerApp
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.NotificationPreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.domain.statistics.SmokeFreeAnchorResolver
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.util.LocaleHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

class OngoingNotificationManager(
    context: Context,
    private val notificationPreferences: NotificationPreferences,
    private val userPreferences: UserPreferences,
    private val repository: SmokingRepository,
    private val applicationScope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val appMetaPreferences: AppMetaPreferences? = null
) {
    private val appContext: Context = context.applicationContext ?: context
    private val mutex = Mutex()
    private val hasPendingUpdate = AtomicBoolean(false)
    private val hasPendingChannelRefresh = AtomicBoolean(false)
    private var lastPostedChannelId: String? = null

    fun update(context: Context = appContext, refreshChannels: Boolean = false) {
        val targetContext = context.applicationContext ?: context
        if (refreshChannels) hasPendingChannelRefresh.set(true)
        hasPendingUpdate.set(true)
        applicationScope.launch(ioDispatcher) {
            drainPendingUpdates(targetContext)
        }
    }

    suspend fun updateSuspend(context: Context = appContext, refreshChannels: Boolean = false): Unit = withContext(ioDispatcher) {
        val targetContext = context.applicationContext ?: context
        if (refreshChannels) hasPendingChannelRefresh.set(true)
        hasPendingUpdate.set(true)
        drainPendingUpdates(targetContext)
    }

    private suspend fun drainPendingUpdates(targetContext: Context) {
        try {
            mutex.withLock {
                while (hasPendingUpdate.compareAndSet(true, false)) {
                    updateInternal(targetContext)
                }
            }
        } catch (e: CancellationException) {
            hasPendingUpdate.set(true)
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update ongoing notification", e)
        }
    }

    private suspend fun updateInternal(context: Context) {
        if (hasPendingChannelRefresh.getAndSet(false)) {
            SmokingTrackerApp.ensureNotificationChannels(context, forceRefresh = true)
        }

        val settings = notificationPreferences.getSnapshot()
        val notificationManager = NotificationManagerCompat.from(context)

        if (!settings.enabled || (appMetaPreferences != null && !appMetaPreferences.isRegistered.first())) {
            notificationManager.cancel(NOTIFICATION_ID)
            lastPostedChannelId = null
            return
        }

        val accessState = NotificationPermissionHelper.checkOngoingNotificationAccess(
            context = context,
            lowPriority = settings.lowPriority
        )
        if (accessState != NotificationAccessState.GRANTED) {
            Log.w(TAG, "Skipping ongoing notification update: accessState=$accessState, lowPriority=${settings.lowPriority}")
            lastPostedChannelId = null
            return
        }

        val localizedContext = LocaleHelper.localizedContext(context)
        val appMode = userPreferences.appMode.first()
        val quitDateMillis = userPreferences.quitDateMillis.first()
        val isSmokeFreeMode = appMode == AppMode.SMOKE_FREE
        val firstLaunchMillis = if (isSmokeFreeMode) {
            appMetaPreferences?.appLaunchDates?.first()?.minOrNull()
        } else {
            null
        }
        val dailyLimit = userPreferences.dailyLimit.first()

        val channelId = NotificationPermissionHelper.channelIdForPriority(settings.lowPriority)

        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val todayStart = startOfDayMillis(today, zoneId)
        val todayEnd = (startOfDayMillis(today.plusDays(1), zoneId) - 1L).coerceAtLeast(todayStart)

        val now = System.currentTimeMillis()
        val todaySmokedCount = repository.getEntryCountInRange(todayStart, todayEnd, isResisted = false)
        val todayResistedCount = repository.getEntryCountInRange(todayStart, todayEnd, isResisted = true)
        val lastSmokedEntity = repository.getLastSmokedEntry(now)
        val timerReferenceTimestamp = resolveTimerReferenceTimestamp(
            showTimer = settings.showTimer,
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            lastSmokedTimestamp = lastSmokedEntity?.timestamp,
            firstAppLaunchMillis = firstLaunchMillis,
            nowMillis = now
        )

        val launchIntent = (context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, MainActivity::class.java)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(if (isSmokeFreeMode) R.drawable.ic_shield else R.drawable.ic_cigarettebase)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(if (settings.lowPriority) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_DEFAULT)
            .setContentTitle(localizedContext.getString(R.string.notification_title_app_name))

        if (timerReferenceTimestamp != null) {
            builder.setUsesChronometer(true)
            builder.setWhen(timerReferenceTimestamp)
            builder.setShowWhen(true)
        } else {
            builder.setUsesChronometer(false)
            builder.setShowWhen(false)
        }

        val fullContentText = if (isSmokeFreeMode) {
            localizedContext.getString(R.string.notification_content_smoke_free, todayResistedCount)
        } else {
            val contentText = when {
                settings.showProgress && dailyLimit > 0 -> {
                    val percent = (todaySmokedCount.toFloat() / dailyLimit.toFloat() * 100).roundToInt()
                    localizedContext.getString(R.string.notification_content_with_limit, todaySmokedCount, dailyLimit, percent)
                }
                else -> {
                    localizedContext.getString(R.string.notification_content_no_limit, todaySmokedCount)
                }
            }
            if (todayResistedCount > 0) {
                contentText + localizedContext.getString(R.string.notification_content_resisted_count, todayResistedCount)
            } else {
                contentText
            }
        }

        builder.setContentText(fullContentText)

        if (!isSmokeFreeMode && settings.showProgress && dailyLimit > 0) {
            builder.setProgress(dailyLimit, todaySmokedCount.coerceAtMost(dailyLimit), false)
        }

        if (!isSmokeFreeMode && settings.showAddButton) {
            val addIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_ADD
                setPackage(context.packageName)
            }
            val addPendingIntent = PendingIntent.getBroadcast(
                context,
                101,
                addIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_cigarettebase,
                localizedContext.getString(R.string.notification_action_add),
                addPendingIntent
            )
        }

        if (settings.showResistButton) {
            val resistIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_RESIST
                setPackage(context.packageName)
            }
            val resistPendingIntent = PendingIntent.getBroadcast(
                context,
                102,
                resistIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_crosscigarette,
                localizedContext.getString(R.string.notification_action_resist),
                resistPendingIntent
            )
        }

        try {
            if (lastPostedChannelId != null && lastPostedChannelId != channelId) {
                notificationManager.cancel(NOTIFICATION_ID)
            }
            notificationManager.notify(NOTIFICATION_ID, builder.build())
            lastPostedChannelId = channelId
            BootReceiver.scheduleMidnightRollover(context)
        } catch (e: SecurityException) {
            lastPostedChannelId = null
            Log.w(TAG, "Missing permission to post ongoing notification", e)
        }
    }

    companion object {
        private const val TAG = "OngoingNotificationMgr"
        const val NOTIFICATION_ID = 1001

        // Mirror HeroTimerSection: in TRACKING only run the timer from an actual smoked entry;
        // in SMOKE_FREE resolve anchor from quit date or post-quit slip timestamp.
        internal fun resolveTimerReferenceTimestamp(
            showTimer: Boolean,
            lastSmokedTimestamp: Long?,
            nowMillis: Long = System.currentTimeMillis()
        ): Long? {
            if (!showTimer) return null
            return lastSmokedTimestamp?.takeIf { it in 1L..nowMillis }
        }

        internal fun resolveTimerReferenceTimestamp(
            showTimer: Boolean,
            appMode: AppMode,
            quitDateMillis: Long,
            lastSmokedTimestamp: Long?,
            firstAppLaunchMillis: Long? = null,
            nowMillis: Long = System.currentTimeMillis()
        ): Long? {
            if (!showTimer) return null
            return SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                appMode = appMode,
                quitDateMillis = quitDateMillis,
                lastSmokedTimestamp = lastSmokedTimestamp,
                firstAppLaunchMillis = firstAppLaunchMillis,
                nowMillis = nowMillis
            )
        }

        fun update(context: Context, refreshChannels: Boolean = false) {
            GlobalContext.getOrNull()?.get<OngoingNotificationManager>()?.update(context, refreshChannels)
        }

        suspend fun updateSuspend(context: Context, refreshChannels: Boolean = false) {
            GlobalContext.getOrNull()?.get<OngoingNotificationManager>()?.updateSuspend(context, refreshChannels)
        }
    }
}
