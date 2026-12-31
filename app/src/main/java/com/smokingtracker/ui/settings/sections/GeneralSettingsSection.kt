package com.smokingtracker.ui.settings.sections

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material.icons.filled.Speed
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.isValidHistoricalStartDate
import com.smokingtracker.data.AppMode
import com.smokingtracker.data.TriggerType
import com.smokingtracker.domain.statistics.HealthRiskCalculator
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.ui.designsystem.SettingsRow
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.util.CurrencyFormatter
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.util.Date

fun LazyListScope.generalSettingsSection(
    appMode: AppMode,
    quitDateMillis: Long,
    dailyLimit: Int,
    taperingPlanEnabled: Boolean,
    taperingIntervalDays: Int,
    hasHistoricalBaseline: Boolean,
    historicalStartDate: Long,
    historicalDailyAvg: Int,
    customTriggers: List<String>,
    disabledDefaultTriggers: Set<String>,
    packPrice: Float,
    packSize: Int,
    currency: String,
    onAppModeClick: () -> Unit,
    onQuitDateClick: () -> Unit,
    onLimitClick: () -> Unit,
    onBaselineClick: () -> Unit,
    onTriggersClick: () -> Unit,
    onPackParamsClick: () -> Unit
) {
    item(key = "section_goals") {
        SettingsSectionHeader(
            text = stringResource(R.string.settings_section_goals),
            first = true,
        )
    }
    item(key = "app_mode") {
        val locale = LocalLocale.current.platformLocale
        val quitDateText = if (quitDateMillis > 0L) {
            LocalizedDateTimeFormatter.formatMediumDate(quitDateMillis, locale)
        } else {
            stringResource(R.string.settings_quit_date_today)
        }
        val modeSubtitle = if (appMode == AppMode.SMOKE_FREE) {
            stringResource(R.string.settings_mode_smoke_free_summary, quitDateText)
        } else if (dailyLimit > 0) {
            stringResource(R.string.settings_mode_tracking_limit_summary, dailyLimit)
        } else {
            stringResource(R.string.settings_mode_tracking_summary)
        }
        SettingsRow(
            icon = if (appMode == AppMode.SMOKE_FREE) Icons.Filled.Shield else Icons.Filled.SmokingRooms,
            title = stringResource(R.string.settings_app_mode),
            supporting = modeSubtitle,
            index = 0, count = 5,
            onClick = onAppModeClick,
        )
    }
    if (appMode == AppMode.SMOKE_FREE) {
        item(key = "quit_date") {
            val locale = LocalLocale.current.platformLocale
            val quitDateSubtitle = if (quitDateMillis > 0L) {
                LocalizedDateTimeFormatter.formatFullDate(quitDateMillis, locale)
            } else {
                stringResource(R.string.settings_quit_date_today)
            }
            SettingsRow(
                icon = Icons.Filled.DateRange,
                title = stringResource(R.string.settings_quit_date),
                supporting = quitDateSubtitle,
                index = 1, count = 5,
                onClick = onQuitDateClick,
            )
        }
    } else {
        item(key = "daily_limit") {
            val limitSubtitle = if (dailyLimit > 0) {
                if (taperingPlanEnabled) {
                    stringResource(R.string.daily_limit_subtitle_with_tapering, dailyLimit, taperingIntervalDays)
                } else {
                    stringResource(R.string.daily_limit_active_subtitle, dailyLimit)
                }
            } else {
                stringResource(R.string.daily_limit_off_subtitle)
            }
            SettingsRow(
                icon = Icons.Default.Speed,
                title = stringResource(R.string.settings_daily_limit),
                supporting = limitSubtitle,
                index = 1, count = 5,
                onClick = onLimitClick
            )
        }
    }
    item(key = "baseline") {
        val now = System.currentTimeMillis()
        val yearsSmoked = if (isValidHistoricalStartDate(historicalStartDate, now)) {
            val endMillis = if (appMode == AppMode.SMOKE_FREE && quitDateMillis in 1L..now) {
                quitDateMillis
            } else {
                now
            }
            if (endMillis <= historicalStartDate) {
                0
            } else {
                HealthRiskCalculator.calculateSmokingDuration(historicalStartDate, endMillis).yearsInt
            }
        } else 0
        val baselineSubtitle = if (hasHistoricalBaseline && historicalDailyAvg > 0) {
            val yearsStr = pluralStringResource(R.plurals.baseline_years_plural, yearsSmoked, yearsSmoked)
            stringResource(R.string.settings_baseline_subtitle_active, historicalDailyAvg, yearsStr)
        } else {
            stringResource(R.string.settings_baseline_subtitle_off)
        }
        SettingsRow(
            icon = Icons.Default.History,
            title = stringResource(R.string.settings_baseline_title),
            supporting = baselineSubtitle,
            index = 2, count = 5,
            onClick = onBaselineClick
        )
    }
    item(key = "triggers") {
        val activeTriggerCount = remember(customTriggers, disabledDefaultTriggers) {
            (TriggerType.allEntries().size - disabledDefaultTriggers.size) + customTriggers.size
        }
        SettingsRow(
            icon = Icons.Filled.Psychology,
            title = stringResource(R.string.trigger_management_title),
            supporting = pluralStringResource(R.plurals.trigger_active_count, activeTriggerCount, activeTriggerCount),
            index = 3, count = 5,
            onClick = onTriggersClick
        )
    }
    item(key = "pack_params") {
        val currentPlatformLocale = LocalLocale.current.platformLocale
        val symbol = remember(currency) { currencySymbol(currency) }
        val packSubtitle = if (packPrice > 0f) {
            val formattedPrice = CurrencyFormatter.formatMoney(
                amount = packPrice,
                symbol = symbol,
                locale = currentPlatformLocale,
                decimals = 2,
                trimZeroDecimals = true,
            )
            val pricePerCig = if (packSize > 0) packPrice / packSize else 0f
            val formattedPerCig = CurrencyFormatter.formatMoney(
                amount = pricePerCig,
                symbol = symbol,
                locale = currentPlatformLocale,
                decimals = 2,
            )
            val base = stringResource(R.string.settings_pack_subtitle_pattern, formattedPrice, packSize)
            val rate = stringResource(R.string.pack_subtitle_piece_rate, formattedPerCig)
            "$base • $rate"
        } else {
            stringResource(R.string.settings_tap_configure)
        }
        SettingsRow(
            icon = Icons.Default.AccountBalanceWallet,
            title = stringResource(R.string.settings_pack_params),
            supporting = packSubtitle,
            index = 4, count = 5,
            onClick = onPackParamsClick
        )
    }
}
