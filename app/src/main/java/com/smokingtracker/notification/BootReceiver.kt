package com.smokingtracker.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.util.Log
import androidx.annotation.Keep
import androidx.core.content.IntentCompat
import com.smokingtracker.data.preferences.NotificationPreferences
import com.smokingtracker.di.ApplicationScopeQualifier
import com.smokingtracker.widget.DailySummaryWidgetProvider
import com.smokingtracker.widget.HealthRecoveryWidgetProvider
import com.smokingtracker.widget.QuickAddWidgetProvider
import com.smokingtracker.widget.SavingsWidgetProvider
import com.smokingtracker.widget.TimerWidgetProvider
import com.smokingtracker.widget.WidgetUpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import java.time.LocalDate
import java.time.ZoneId

@Keep
class BootReceiver : BroadcastReceiver(), KoinComponent {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val appContext = context.applicationContext ?: context

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (sentFromUid != -1 && sentFromUid != Process.SYSTEM_UID && sentFromUid != Process.myUid()) {
                return
            }
        }

        if (action == ACTION_MIDNIGHT_ROLLOVER && !isAuthorizedMidnightRollover(appContext, intent)) {
            return
        }

        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            ACTION_MIDNIGHT_ROLLOVER -> {
                val pendingResult = goAsync()
                val forceStatic = action != ACTION_MIDNIGHT_ROLLOVER
                get<CoroutineScope>(ApplicationScopeQualifier).launch {
                    try {
                        withTimeoutOrNull(BROADCAST_TIMEOUT_MS) {
                            get<WidgetUpdateManager>().updateAll(
                                context = appContext,
                                includeOngoingNotification = true,
                                forceStaticWidgets = forceStatic
                            )
                            val manager = AppWidgetManager.getInstance(appContext)
                            val hasTimerWidgets = manager
                                .getAppWidgetIds(ComponentName(appContext, TimerWidgetProvider::class.java))
                                .isNotEmpty()
                            val hasOtherTimeWidgets = listOf(
                                QuickAddWidgetProvider::class.java,
                                DailySummaryWidgetProvider::class.java,
                                SavingsWidgetProvider::class.java,
                                HealthRecoveryWidgetProvider::class.java,
                            ).any { manager.getAppWidgetIds(ComponentName(appContext, it)).isNotEmpty() }
                            val notifEnabled = runCatching {
                                get<NotificationPreferences>().ongoingNotificationEnabled.first()
                            }.getOrDefault(false)
                            if (hasTimerWidgets || hasOtherTimeWidgets || notifEnabled) {
                                if (!hasTimerWidgets) {
                                    scheduleMidnightRollover(appContext)
                                }
                            } else {
                                cancelRolloverAlarms(appContext)
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to handle broadcast action: $action", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun isAuthorizedMidnightRollover(context: Context, intent: Intent): Boolean {
        val token = IntentCompat.getParcelableExtra(intent, EXTRA_AUTH_TOKEN, PendingIntent::class.java)
            ?: return false
        return token.creatorUid == Process.myUid() && token.creatorPackage == context.packageName
    }

    companion object {
        private const val TAG = "BootReceiver"
        private const val BROADCAST_TIMEOUT_MS = 9_000L
        private const val REQUEST_CODE_MIDNIGHT = 2001
        private const val REQUEST_CODE_CHRONO_ROLLOVER = 2002
        private const val REQUEST_CODE_PACING_REFRESH = 2003
        private const val PACING_TRIGGER_BUFFER_MS = 1_500L
        private const val EXTRA_AUTH_TOKEN = "com.smokingtracker.EXTRA_MIDNIGHT_AUTH_TOKEN"
        const val ACTION_MIDNIGHT_ROLLOVER = "com.smokingtracker.ACTION_MIDNIGHT_ROLLOVER"

        private fun buildRolloverPendingIntent(
            appContext: Context,
            requestCode: Int,
            flags: Int
        ): PendingIntent? {
            val authToken = PendingIntent.getBroadcast(
                appContext,
                0,
                Intent().setPackage(appContext.packageName),
                PendingIntent.FLAG_IMMUTABLE
            )
            val rolloverIntent = Intent(appContext, BootReceiver::class.java).apply {
                action = ACTION_MIDNIGHT_ROLLOVER
                setPackage(appContext.packageName)
                putExtra(EXTRA_AUTH_TOKEN, authToken)
            }
            return PendingIntent.getBroadcast(appContext, requestCode, rolloverIntent, flags)
        }

        fun cancelRolloverAlarms(context: Context) {
            try {
                val appContext = context.applicationContext ?: context
                val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
                buildRolloverPendingIntent(
                    appContext,
                    REQUEST_CODE_MIDNIGHT,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )?.let { pi ->
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
                buildRolloverPendingIntent(
                    appContext,
                    REQUEST_CODE_CHRONO_ROLLOVER,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )?.let { pi ->
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
                cancelPacingRefresh(appContext)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to cancel rollover alarms", e)
            }
        }

        fun cancelPacingRefresh(context: Context) {
            try {
                val appContext = context.applicationContext ?: context
                val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
                buildRolloverPendingIntent(
                    appContext,
                    REQUEST_CODE_PACING_REFRESH,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )?.let { pi ->
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to cancel pacing refresh alarm", e)
            }
        }

        fun schedulePacingRefresh(
            context: Context,
            triggerAtMillis: Long?
        ) {
            if (triggerAtMillis == null) {
                cancelPacingRefresh(context)
                return
            }
            try {
                val appContext = context.applicationContext ?: context
                val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
                val now = System.currentTimeMillis()
                val safeTrigger = (triggerAtMillis + PACING_TRIGGER_BUFFER_MS).coerceAtLeast(now + 5_000L)
                val pacingPi = buildRolloverPendingIntent(
                    appContext,
                    REQUEST_CODE_PACING_REFRESH,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                if (pacingPi != null) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, safeTrigger, pacingPi)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule pacing refresh alarm", e)
            }
        }

        fun scheduleMidnightRollover(
            context: Context,
            earliestExtraTriggerMillis: Long? = null
        ) {
            try {
                val appContext = context.applicationContext ?: context
                val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
                val zoneId = ZoneId.systemDefault()
                val now = System.currentTimeMillis()
                val nextMidnightMillis = LocalDate.now(zoneId)
                    .plusDays(1)
                    .atStartOfDay(zoneId)
                    .toInstant()
                    .toEpochMilli()
                    .coerceAtLeast(now + 30_000L)

                val midnightPi = buildRolloverPendingIntent(
                    appContext,
                    REQUEST_CODE_MIDNIGHT,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                if (midnightPi != null) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, nextMidnightMillis, midnightPi)
                }

                if (earliestExtraTriggerMillis != null) {
                    if (earliestExtraTriggerMillis > now && earliestExtraTriggerMillis < nextMidnightMillis) {
                        val extraTrigger = earliestExtraTriggerMillis.coerceAtLeast(now + 30_000L)
                        val chronoPi = buildRolloverPendingIntent(
                            appContext,
                            REQUEST_CODE_CHRONO_ROLLOVER,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        if (chronoPi != null) {
                            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, extraTrigger, chronoPi)
                        }
                    } else {
                        buildRolloverPendingIntent(
                            appContext,
                            REQUEST_CODE_CHRONO_ROLLOVER,
                            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                        )?.let { pi ->
                            alarmManager.cancel(pi)
                            pi.cancel()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule midnight rollover alarm", e)
            }
        }
    }
}
