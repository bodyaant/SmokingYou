package com.smokingtracker.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.annotation.Keep
import androidx.core.content.IntentCompat
import com.smokingtracker.AchievementsCoordinator
import com.smokingtracker.MainActivity
import com.smokingtracker.R
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.util.LocaleHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

@Keep
enum class WidgetLaunchAction {
    OPEN_MINDFUL_PAUSE,
    OPEN_LOG_WITH_TRIGGER,
    OPEN_SAVINGS,
    OPEN_WHO_RECOVERY;

    companion object {
        fun fromName(name: String?): WidgetLaunchAction? {
            val trimmed = name?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            return entries.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        }
    }
}

object WidgetActionHelper {

    private const val TAG = "WidgetActionHelper"
    const val EXTRA_AUTH_TOKEN = "com.smokingtracker.EXTRA_WIDGET_AUTH_TOKEN"
    const val EXTRA_WIDGET_LAUNCH_ACTION = "com.smokingtracker.EXTRA_WIDGET_LAUNCH_ACTION"
    private const val DEBOUNCE_WINDOW_MS = 750L

    private val actionMutex = Mutex()
    private val lastActionElapsedRealtime = AtomicLong(0L)

    fun isAuthorizedWidgetAction(context: Context, intent: Intent, sentFromUid: Int): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (sentFromUid != -1 && sentFromUid != Process.myUid()) return false
        }
        val token = IntentCompat.getParcelableExtra(intent, EXTRA_AUTH_TOKEN, PendingIntent::class.java)
            ?: return false
        return token.creatorUid == Process.myUid() && token.creatorPackage == context.packageName
    }

    fun tryAcquireDebounce(): Boolean {
        val nowElapsed = SystemClock.elapsedRealtime()
        val prevElapsed = lastActionElapsedRealtime.get()
        if (nowElapsed - prevElapsed in 0 until DEBOUNCE_WINDOW_MS) {
            return false
        }
        return lastActionElapsedRealtime.compareAndSet(prevElapsed, nowElapsed)
    }

    fun buildAuthorizedBroadcastPendingIntent(
        context: Context,
        providerClass: Class<*>,
        action: String,
        requestCode: Int,
    ): PendingIntent {
        val appContext = context.applicationContext ?: context
        val authToken = PendingIntent.getBroadcast(
            appContext,
            0,
            Intent().setPackage(appContext.packageName),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val intent = Intent(appContext, providerClass).apply {
            this.action = action
            setPackage(appContext.packageName)
            putExtra(EXTRA_AUTH_TOKEN, authToken)
        }
        return PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun buildLaunchAppPendingIntent(
        context: Context,
        launchAction: WidgetLaunchAction? = null,
        requestCode: Int = 0,
    ): PendingIntent {
        val appContext = context.applicationContext ?: context
        val launchIntent = (appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
            ?: Intent(appContext, MainActivity::class.java)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (launchAction != null) {
                putExtra(EXTRA_WIDGET_LAUNCH_ACTION, launchAction.name)
            }
        }
        return PendingIntent.getActivity(
            appContext,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    suspend fun handleLogAction(
        appContext: Context,
        isResist: Boolean,
        repository: SmokingRepository,
        appMetaPreferences: AppMetaPreferences,
        userPreferences: UserPreferences,
        themePreferences: ThemePreferences,
        achievementsCoordinator: AchievementsCoordinator,
        widgetUpdateManager: WidgetUpdateManager,
        mainDispatcher: CoroutineDispatcher,
    ) {
        actionMutex.withLock {
            val isRegistered = runCatching { appMetaPreferences.isRegistered.first() }.getOrDefault(false)
            if (!isRegistered) return@withLock

            if (!isResist) {
                val appMode = runCatching { userPreferences.appMode.first() }.getOrDefault(AppMode.TRACKING)
                if (appMode == AppMode.SMOKE_FREE) {
                    widgetUpdateManager.updateAll(appContext, forceStaticWidgets = true)
                    return@withLock
                }
            }

            val insertedId = if (isResist) {
                repository.addResistedEntry(System.currentTimeMillis(), trigger = null)
            } else {
                repository.addEntry(System.currentTimeMillis(), trigger = null)
            }
            if (insertedId <= 0L) return@withLock

            val vibrationEnabled = runCatching { themePreferences.vibrationEnabled.first() }.getOrDefault(true)
            if (isResist) {
                HapticFeedbackHelper.performSuccess(vibrationEnabled, context = appContext)
            } else {
                HapticFeedbackHelper.performNeutralLog(vibrationEnabled, context = appContext)
            }

            try {
                achievementsCoordinator.checkAndUpdateSuspend()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Achievement check failed after widget action (isResist=$isResist)", e)
            }

            widgetUpdateManager.updateAll(appContext)

            val localizedContext = LocaleHelper.localizedContext(appContext)
            withContext(mainDispatcher) {
                Toast.makeText(
                    appContext,
                    localizedContext.getString(
                        if (isResist) R.string.notification_toast_resisted else R.string.widget_logged_toast
                    ),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
}
