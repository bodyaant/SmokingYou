package com.smokingtracker

import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.domain.statistics.SmokeFreeAnchorResolver
import com.smokingtracker.util.LocaleHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

fun interface AchievementNotifier {
    fun notifyUnlocked(achievementIds: List<String>)
}

class AndroidAchievementNotifier(
    context: Context,
    private val achievementsManager: AchievementsManager
) : AchievementNotifier {

    private val appContext: Context = context.applicationContext ?: context

    override fun notifyUnlocked(achievementIds: List<String>) {
        if (achievementIds.isEmpty()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                appContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notificationManager = NotificationManagerCompat.from(appContext)
        if (!notificationManager.areNotificationsEnabled()) {
            return
        }

        SmokingTrackerApp.ensureNotificationChannels(appContext)

        val contentPendingIntent = createContentPendingIntent()
        val achievements = achievementIds.mapNotNull { achievementsManager.getAchievementById(it) }
        if (achievements.isEmpty()) return

        val isBatch = achievements.size > 1
        val localizedContext = LocaleHelper.localizedContext(appContext)

        try {
            for ((index, achievement) in achievements.withIndex()) {
                val title = localizedContext.getString(achievement.titleResId)
                val desc = localizedContext.getString(achievement.descResId)
                val icon = if (achievement.category == AchievementCategory.NO_SMOKE) {
                    R.drawable.ic_crosscigarette
                } else {
                    R.drawable.ic_cigarettebase
                }

                val builder = NotificationCompat.Builder(appContext, SmokingTrackerApp.CHANNEL_ID)
                    .setSmallIcon(icon)
                    .setContentTitle(localizedContext.getString(R.string.notification_title, title))
                    .setContentText(desc)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(contentPendingIntent)
                    .setAutoCancel(true)
                    .setGroup(GROUP_KEY_ACHIEVEMENTS)

                if (isBatch) {
                    builder.setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
                    if (index > 0) {
                        builder.setSilent(true)
                    }
                }

                notificationManager.notify(achievement.id.hashCode(), builder.build())
            }

            if (isBatch) {
                val firstTitle = localizedContext.getString(achievements.first().titleResId)
                val summaryBuilder = NotificationCompat.Builder(appContext, SmokingTrackerApp.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_cigarettebase)
                    .setContentTitle(localizedContext.getString(R.string.achievement_unlocked_dialog_title))
                    .setContentText(localizedContext.getString(R.string.notification_title, firstTitle))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(contentPendingIntent)
                    .setAutoCancel(true)
                    .setGroup(GROUP_KEY_ACHIEVEMENTS)
                    .setGroupSummary(true)
                    .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)

                notificationManager.notify(SUMMARY_NOTIFICATION_ID, summaryBuilder.build())
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException while posting achievement notification", e)
        }
    }

    private fun createContentPendingIntent(): PendingIntent {
        val launchIntent = (appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
            ?: Intent(appContext, MainActivity::class.java)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ACHIEVEMENTS, true)
        }
        return PendingIntent.getActivity(
            appContext,
            REQUEST_CODE_OPEN_ACHIEVEMENTS,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val TAG = "AchievementNotifier"
        private const val GROUP_KEY_ACHIEVEMENTS = "com.smokingtracker.ACHIEVEMENTS_GROUP"
        private const val SUMMARY_NOTIFICATION_ID = 0x4143485F // "ACH_"
        private const val REQUEST_CODE_OPEN_ACHIEVEMENTS = 2001
        const val EXTRA_OPEN_ACHIEVEMENTS = "com.smokingtracker.EXTRA_OPEN_ACHIEVEMENTS"
    }
}

fun AchievementsManager.sendNotificationForAchievement(context: Context, achievementId: String) {
    AndroidAchievementNotifier(context, this).notifyUnlocked(listOf(achievementId))
}

interface AchievementsCoordinator {
    val newAchievements: Flow<AchievementData>
    fun checkAndUpdate()
    suspend fun checkAndUpdateSuspend(suppressAlerts: Boolean = false)
}

fun AchievementsCoordinator(
    repository: SmokingRepository,
    appMetaPreferences: AppMetaPreferences,
    userPreferences: UserPreferences,
    achievementsManager: AchievementsManager,
    achievementNotifier: AchievementNotifier,
    applicationScope: CoroutineScope,
    defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
): AchievementsCoordinator = DefaultAchievementsCoordinator(
    repository = repository,
    appMetaPreferences = appMetaPreferences,
    userPreferences = userPreferences,
    achievementsManager = achievementsManager,
    achievementNotifier = achievementNotifier,
    applicationScope = applicationScope,
    defaultDispatcher = defaultDispatcher
)

fun AchievementsCoordinator(
    repository: SmokingRepository,
    appMetaPreferences: AppMetaPreferences,
    userPreferences: UserPreferences,
    achievementsManager: AchievementsManager,
    application: Application,
    applicationScope: CoroutineScope,
    defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
): AchievementsCoordinator = DefaultAchievementsCoordinator(
    repository = repository,
    appMetaPreferences = appMetaPreferences,
    userPreferences = userPreferences,
    achievementsManager = achievementsManager,
    achievementNotifier = AndroidAchievementNotifier(application, achievementsManager),
    applicationScope = applicationScope,
    defaultDispatcher = defaultDispatcher
)

class DefaultAchievementsCoordinator(
    private val repository: SmokingRepository,
    private val appMetaPreferences: AppMetaPreferences,
    private val userPreferences: UserPreferences,
    private val achievementsManager: AchievementsManager,
    private val achievementNotifier: AchievementNotifier,
    private val applicationScope: CoroutineScope,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : AchievementsCoordinator {

    private val _newAchievements = Channel<AchievementData>(capacity = Channel.BUFFERED)
    private val mutex = Mutex()
    private val stateLock = Any()
    private var hasPendingCheck = false
    private var suppressPendingAlerts = false
    private val activeSuppressRequests = AtomicInteger(0)

    override val newAchievements: Flow<AchievementData> = _newAchievements.receiveAsFlow()

    override fun checkAndUpdate() {
        synchronized(stateLock) {
            hasPendingCheck = true
        }
        applicationScope.launch(defaultDispatcher) {
            drainPendingChecks()
        }
    }

    override suspend fun checkAndUpdateSuspend(suppressAlerts: Boolean) {
        if (suppressAlerts) {
            activeSuppressRequests.incrementAndGet()
        }
        try {
            synchronized(stateLock) {
                hasPendingCheck = true
                if (suppressAlerts) {
                    suppressPendingAlerts = true
                }
            }
            withContext(defaultDispatcher) {
                drainPendingChecks()
            }
        } finally {
            if (suppressAlerts) {
                activeSuppressRequests.decrementAndGet()
            }
        }
    }

    private suspend fun drainPendingChecks() {
        var currentSuppress = false
        var inAttempt = false
        try {
            mutex.withLock {
                while (true) {
                    val shouldSuppress = synchronized(stateLock) {
                        if (!hasPendingCheck) {
                            return@withLock
                        }
                        hasPendingCheck = false
                        val suppress = suppressPendingAlerts
                        suppressPendingAlerts = false
                        suppress
                    }
                    currentSuppress = shouldSuppress
                    inAttempt = true
                    performCheckAndUpdate(suppressAlerts = shouldSuppress)
                    inAttempt = false
                }
            }
        } catch (e: CancellationException) {
            if (inAttempt) {
                synchronized(stateLock) {
                    hasPendingCheck = true
                    if (currentSuppress) {
                        suppressPendingAlerts = true
                    }
                }
            }
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check and update achievements", e)
        }
    }

    private suspend fun performCheckAndUpdate(suppressAlerts: Boolean) {
        val snapshot = appMetaPreferences.getAchievementMetaSnapshot()
        if (!snapshot.isRegistered) return

        val entries = repository.nonResistedTimestamps.first()
        val dailyLimit = userPreferences.dailyLimit.first()
        val appMode = userPreferences.appMode.first()
        val quitDateMillis = userPreferences.quitDateMillis.first()

        val sortedEntries = if (entries.isAscending()) entries else entries.sorted()
        val sortedLaunches = if (snapshot.appLaunchDates.isAscending()) {
            snapshot.appLaunchDates
        } else {
            snapshot.appLaunchDates.sorted()
        }

        val now = System.currentTimeMillis()
        val timeWithoutSmoking = SmokeFreeAnchorResolver.resolveElapsedSmokeFreeMillis(
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            lastSmokedTimestamp = sortedEntries.lastOrNull(),
            firstAppLaunchMillis = sortedLaunches.firstOrNull(),
            nowMillis = now
        )

        val ctx = AchievementContext(
            timeWithoutSmoking = timeWithoutSmoking,
            entries = sortedEntries,
            launches = sortedLaunches,
            dailyLimit = dailyLimit,
            hasMadeBackup = snapshot.hasMadeBackup,
            hasChangedPackPrice = snapshot.hasChangedPackPrice,
            hasCancelledWithin10s = snapshot.hasCancelledWithin10s,
            themeLangChangesToday = snapshot.themeLangChangeCount,
            analyticsVisitsToday = snapshot.analyticsVisitCount,
            nowMillis = now,
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            useLaunchFallbackWhenEmpty = false
        )

        val previouslyUnlocked = snapshot.unlockedAchievements
        val existingDates = snapshot.achievementUnlockDates
        val calculatedUnlocked = achievementsManager.calculateUnlockedAchievements(ctx)
        val effectiveUnlockedSet = previouslyUnlocked + calculatedUnlocked

        val updatedDates = existingDates.toMutableMap()
        val newlyUnlockedIds = ArrayList<String>()

        val effectiveSuppress = suppressAlerts || activeSuppressRequests.get() > 0

        for (achievementId in effectiveUnlockedSet) {
            val isNewlyUnlocked = achievementId !in previouslyUnlocked
            val hasExistingDate = updatedDates.containsKey(achievementId)
            if (!hasExistingDate) {
                val estimated = achievementsManager.estimateHistoricalUnlockTimestamp(
                    achievementId = achievementId,
                    entries = sortedEntries,
                    launches = sortedLaunches,
                    dailyLimit = dailyLimit,
                    nowMillis = now,
                    appMode = appMode,
                    quitDateMillis = quitDateMillis,
                    useLaunchFallbackWhenEmpty = false
                ) ?: now
                updatedDates[achievementId] = estimated
            }
            if (!effectiveSuppress && isNewlyUnlocked && !hasExistingDate) {
                newlyUnlockedIds.add(achievementId)
            }
        }

        if (effectiveUnlockedSet != previouslyUnlocked || updatedDates != existingDates || newlyUnlockedIds.isNotEmpty()) {
            appMetaPreferences.saveAchievementsState(
                achievements = effectiveUnlockedSet,
                dates = updatedDates,
                newlyUnlockedIds = newlyUnlockedIds
            )
        }

        if (!effectiveSuppress && newlyUnlockedIds.isNotEmpty()) {
            achievementNotifier.notifyUnlocked(newlyUnlockedIds)
            for (achievementId in newlyUnlockedIds) {
                achievementsManager.getAchievementById(achievementId)?.let { ach ->
                    _newAchievements.send(ach)
                }
            }
        }
    }

    companion object {
        private const val TAG = "AchievementsCoordinator"
    }
}
