package com.smokingtracker.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import androidx.annotation.Keep
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.smokingtracker.AchievementsCoordinator
import com.smokingtracker.R
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.data.repository.SmokingRepository
import com.smokingtracker.di.ApplicationScopeQualifier
import com.smokingtracker.di.MainDispatcherQualifier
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
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import java.util.concurrent.atomic.AtomicLong

@Keep
class QuickAddWidgetProvider : AppWidgetProvider(), KoinComponent {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext ?: context
        get<CoroutineScope>(ApplicationScopeQualifier).launch {
            try {
                withTimeoutOrNull(BROADCAST_TIMEOUT_MS) {
                    updateAppWidgets(appContext, appWidgetManager, appWidgetIds)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to update 1x1 widgets in onUpdate", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action != ACTION_QUICK_ADD && action != ACTION_QUICK_RESIST) return

        val appContext = context.applicationContext ?: context
        if (!isAuthorizedWidgetAction(appContext, intent)) return

        val nowElapsed = SystemClock.elapsedRealtime()
        val prevElapsed = lastActionElapsedRealtime.get()
        if (nowElapsed - prevElapsed in 0 until DEBOUNCE_WINDOW_MS) {
            return
        }
        if (!lastActionElapsedRealtime.compareAndSet(prevElapsed, nowElapsed)) {
            return
        }

        val pendingResult = goAsync()
        get<CoroutineScope>(ApplicationScopeQualifier).launch {
            try {
                withTimeoutOrNull(BROADCAST_TIMEOUT_MS) {
                    actionMutex.withLock {
                        val repository: SmokingRepository = get()
                        val isResist = action == ACTION_QUICK_RESIST
                        val insertedId = if (isResist) {
                            repository.addResistedEntry(System.currentTimeMillis(), trigger = null)
                        } else {
                            repository.addEntry(System.currentTimeMillis(), trigger = null)
                        }
                        if (insertedId <= 0L) return@withLock

                        try {
                            get<AchievementsCoordinator>().checkAndUpdateSuspend()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.e(TAG, "Achievement check failed after 1x1 widget action: $action", e)
                        }

                        get<WidgetUpdateManager>().updateAll(appContext)

                        val mainDispatcher: CoroutineDispatcher =
                            runCatching { get<CoroutineDispatcher>(MainDispatcherQualifier) }
                                .getOrDefault(Dispatchers.Main)
                        val localizedContext = LocaleHelper.localizedContext(appContext)
                        withContext(mainDispatcher) {
                            Toast.makeText(
                                appContext,
                                localizedContext.getString(
                                    if (isResist) R.string.notification_toast_resisted else R.string.widget_logged_toast
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to handle 1x1 widget action: $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun isAuthorizedWidgetAction(context: Context, intent: Intent): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (sentFromUid != -1 && sentFromUid != Process.myUid()) return false
        }
        val token = IntentCompat.getParcelableExtra(intent, EXTRA_AUTH_TOKEN, PendingIntent::class.java)
            ?: return false
        return token.creatorUid == Process.myUid() && token.creatorPackage == context.packageName
    }

    companion object : KoinComponent {
        private const val TAG = "QuickAddWidgetProvider"
        private const val BROADCAST_TIMEOUT_MS = 9_000L
        private const val DEBOUNCE_WINDOW_MS = 750L
        private val actionMutex = Mutex()
        private val lastActionElapsedRealtime = AtomicLong(0L)

        const val ACTION_QUICK_ADD = "com.smokingtracker.ACTION_QUICK_ADD_1X1"
        const val ACTION_QUICK_RESIST = "com.smokingtracker.ACTION_QUICK_RESIST_1X1"
        private const val EXTRA_AUTH_TOKEN = "com.smokingtracker.EXTRA_WIDGET_AUTH_TOKEN"

        suspend fun updateAppWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            if (appWidgetIds.isEmpty()) return
            try {
                val appContext = context.applicationContext ?: context
                val userPreferences: UserPreferences = get()
                val quickAction = userPreferences.quickAddWidgetAction.first()
                val isResist = quickAction == QuickAddWidgetAction.LOG_RESIST

                val views = RemoteViews(appContext.packageName, R.layout.widget_quick_add)
                CookieShapeDrawable.applyToRemoteViews(views, R.id.img_cookie_bg)

                views.setViewVisibility(R.id.img_quick_add_icon, if (isResist) View.GONE else View.VISIBLE)
                views.setViewVisibility(R.id.img_quick_resist_icon, if (isResist) View.VISIBLE else View.GONE)
                val localizedContext = LocaleHelper.localizedContext(appContext)
                views.setTextViewText(
                    R.id.tv_quick_add_label,
                    if (isResist) localizedContext.getString(R.string.widget_quick_resist_label) else "+1"
                )
                views.setTextColor(
                    R.id.tv_quick_add_label,
                    ContextCompat.getColor(
                        appContext,
                        if (isResist) R.color.widget_shield_accent_color else R.color.widget_accent_color
                    )
                )

                val authToken = PendingIntent.getBroadcast(
                    appContext,
                    0,
                    Intent().setPackage(appContext.packageName),
                    PendingIntent.FLAG_IMMUTABLE
                )
                val targetAction = if (isResist) ACTION_QUICK_RESIST else ACTION_QUICK_ADD
                val intent = Intent(appContext, QuickAddWidgetProvider::class.java).apply {
                    action = targetAction
                    setPackage(appContext.packageName)
                    putExtra(EXTRA_AUTH_TOKEN, authToken)
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    appContext,
                    if (isResist) 1 else 0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_quick_add_container, pendingIntent)

                appWidgetManager.updateAppWidget(appWidgetIds, views)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to update 1x1 QuickAdd widgets", e)
            }
        }
    }
}
