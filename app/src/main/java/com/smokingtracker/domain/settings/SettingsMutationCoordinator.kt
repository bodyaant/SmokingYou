package com.smokingtracker.domain.settings

import com.smokingtracker.AchievementsCoordinator
import com.smokingtracker.data.preferences.AppMetaPreferences
import com.smokingtracker.data.preferences.NotificationPreferences
import com.smokingtracker.data.preferences.QuickAddWidgetAction
import com.smokingtracker.data.preferences.ThemePreferences
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.notification.OngoingNotificationManager
import com.smokingtracker.widget.WidgetUpdateManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SettingsMutationCoordinator(
    private val userPreferences: UserPreferences,
    private val themePreferences: ThemePreferences,
    private val notificationPreferences: NotificationPreferences,
    private val appMetaPreferences: AppMetaPreferences,
    private val achievementsCoordinator: AchievementsCoordinator,
    private val ongoingNotificationManager: OngoingNotificationManager,
    private val widgetUpdateManager: WidgetUpdateManager,
) {
    private val languageChangeMutex = Mutex()

    @Volatile
    private var lastRecordedLanguageTag: String? = null

    suspend fun switchToSmokeFreeMode(
        quitDateMillis: Long = System.currentTimeMillis(),
        suppressAchievementAlerts: Boolean = true,
    ) {
        val validQuit = resolveValidQuitDate(quitDateMillis, System.currentTimeMillis())
        userPreferences.switchToSmokeFreeMode(
            quitDateMillis = validQuit,
            defaultWidgetAction = QuickAddWidgetAction.LOG_RESIST,
        )
        achievementsCoordinator.checkAndUpdateSuspend(suppressAlerts = suppressAchievementAlerts)
        ongoingNotificationManager.update()
        widgetUpdateManager.updateAllAsync(forceStaticWidgets = true)
    }

    suspend fun switchToTrackingMode() {
        userPreferences.switchToTrackingMode(defaultWidgetAction = QuickAddWidgetAction.LOG_SMOKE)
        achievementsCoordinator.checkAndUpdateSuspend()
        ongoingNotificationManager.update()
        widgetUpdateManager.updateAllAsync(forceStaticWidgets = true)
    }

    suspend fun updateQuitDateMillis(
        timestamp: Long,
        suppressAchievementAlerts: Boolean = true,
    ): Boolean {
        if (!isValidQuitDateUpdate(timestamp, System.currentTimeMillis())) return false
        userPreferences.setQuitDateMillis(timestamp)
        achievementsCoordinator.checkAndUpdateSuspend(suppressAlerts = suppressAchievementAlerts)
        ongoingNotificationManager.update()
        widgetUpdateManager.updateAllAsync()
        return true
    }

    suspend fun updatePackDetails(
        price: Float,
        size: Int,
        currency: String,
    ): Boolean {
        val sanitized = sanitizePackDetails(price, size, currency) ?: return false
        val oldPrice = userPreferences.packPrice.first()
        userPreferences.savePackDetails(sanitized.price, sanitized.size, sanitized.currency)
        if (oldPrice > 0f && sanitized.price > 0f && sanitized.price != oldPrice) {
            appMetaPreferences.setHasChangedPackPrice(true)
        }
        achievementsCoordinator.checkAndUpdateSuspend()
        widgetUpdateManager.updateAllAsync()
        return true
    }

    suspend fun recordLanguageChange(languageTag: String): Boolean {
        val cleanTag = languageTag.trim()
        return languageChangeMutex.withLock {
            val previousStoredTag = themePreferences.appLanguageTag.first()?.trim().orEmpty()
            if (!shouldRecordLanguageChange(cleanTag, previousStoredTag, lastRecordedLanguageTag)) {
                return@withLock false
            }
            lastRecordedLanguageTag = cleanTag
            themePreferences.saveAppLanguageTag(cleanTag)
            appMetaPreferences.recordThemeOrLangChange()
            achievementsCoordinator.checkAndUpdateSuspend()
            ongoingNotificationManager.update(refreshChannels = true)
            widgetUpdateManager.updateAllAsync(forceStaticWidgets = true)
            true
        }
    }

    suspend fun updateCheckUpdatesOnStart(enabled: Boolean) {
        appMetaPreferences.saveCheckUpdatesOnStart(enabled)
    }

    suspend fun enableRestoredOngoingNotification() {
        notificationPreferences.saveOngoingNotificationEnabled(true)
        ongoingNotificationManager.updateSuspend(refreshChannels = true)
    }

    fun refreshOngoingNotification(refreshChannels: Boolean = false) {
        ongoingNotificationManager.update(refreshChannels = refreshChannels)
    }

    data class SanitizedPackDetails(
        val price: Float,
        val size: Int,
        val currency: String,
    )

    companion object {
        fun resolveValidQuitDate(quitDateMillis: Long, nowMillis: Long): Long =
            quitDateMillis.takeIf { it in 1L..nowMillis } ?: nowMillis

        fun isValidQuitDateUpdate(timestamp: Long, nowMillis: Long): Boolean =
            timestamp in 1L..nowMillis

        fun sanitizePackDetails(
            price: Float,
            size: Int,
            currency: String,
        ): SanitizedPackDetails? {
            if (!price.isFinite() || price < 0f || size <= 0) return null
            return SanitizedPackDetails(
                price = price,
                size = size,
                currency = currency.trim().ifEmpty { UserPreferences.DEFAULT_CURRENCY },
            )
        }

        fun shouldRecordLanguageChange(
            cleanTag: String,
            previousStoredTag: String,
            previousInMemoryTag: String?,
        ): Boolean = !cleanTag.equals(previousStoredTag, ignoreCase = true) &&
            !(previousInMemoryTag != null && cleanTag.equals(previousInMemoryTag, ignoreCase = true))
    }
}
