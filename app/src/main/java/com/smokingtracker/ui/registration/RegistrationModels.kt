package com.smokingtracker.ui.registration

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.subtractYearsMillis
import com.smokingtracker.ui.MAX_CUSTOM_PACK_SIZE
import com.smokingtracker.ui.MAX_PACK_PRICE_INPUT
import com.smokingtracker.util.CurrencyFormatter
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

data class OnboardingConfig(
    val appMode: AppMode = AppMode.TRACKING,
    val quitDateMillis: Long = 0L,
    val dailyLimit: Int = 0,
    val taperingPlanEnabled: Boolean = false,
    val taperingIntervalDays: Int = UserPreferences.DEFAULT_TAPERING_INTERVAL_DAYS,
    val packPrice: Float? = null,
    val packSize: Int? = null,
    val currency: String? = null,
    val baselineStartDate: Long? = null,
    val baselineDailyAvg: Int? = null,
)

internal enum class OnboardingGoal {
    TRACK_ONLY,
    REDUCE_AND_QUIT,
    ALREADY_SMOKE_FREE,
}

internal enum class OnboardingStep {
    WELCOME,
    GOAL,
    REDUCE_SETUP,
    SMOKE_FREE_SETUP,
    PACK,
    NOTIFICATIONS,
}

internal enum class QuitDatePreset {
    TODAY,
    WEEK_AGO,
    MONTH_AGO,
}

internal enum class RegistrationOverlay {
    RESTORE_BACKUP,
    MEDICAL_DISCLAIMER,
    QUIT_DATE_PICKER,
}

internal val BASELINE_AVG_PRESETS = listOf(5, 10, 15, 20, 25)
internal val BASELINE_YEARS_PRESETS = listOf(1, 3, 5, 10, 20)
internal const val MIN_BASELINE_AVG = 1
internal const val MAX_BASELINE_AVG = 50
internal const val MIN_BASELINE_YEARS = 1
internal const val MAX_BASELINE_YEARS = 30

internal fun stepsForGoal(
    goal: OnboardingGoal,
    includeNotifications: Boolean = true,
): List<OnboardingStep> = buildList {
    add(OnboardingStep.WELCOME)
    add(OnboardingStep.GOAL)
    when (goal) {
        OnboardingGoal.TRACK_ONLY -> Unit
        OnboardingGoal.REDUCE_AND_QUIT -> add(OnboardingStep.REDUCE_SETUP)
        OnboardingGoal.ALREADY_SMOKE_FREE -> add(OnboardingStep.SMOKE_FREE_SETUP)
    }
    add(OnboardingStep.PACK)
    if (includeNotifications) {
        add(OnboardingStep.NOTIFICATIONS)
    }
}

internal fun detectDefaultCurrency(locale: Locale): String =
    CurrencyFormatter.detectDefaultCurrency(locale)

internal data class RegistrationFormState(
    val selectedGoal: OnboardingGoal = OnboardingGoal.TRACK_ONLY,
    val limitValue: Int = TaperingCalculator.DEFAULT_DAILY_LIMIT,
    val taperingEnabled: Boolean = true,
    val taperingInterval: Int = TaperingCalculator.DEFAULT_INTERVAL_DAYS,
    val quitDatePreset: QuitDatePreset? = QuitDatePreset.TODAY,
    val customQuitDateMillis: Long = 0L,
    val smokeFreeIncludeBaseline: Boolean = false,
    val smokeFreePastAvg: Int = 15,
    val smokeFreeBaselineYears: Int = 3,
    val trackIncludeBaseline: Boolean = false,
    val trackBaselineAvg: Int = 15,
    val trackBaselineAvgEdited: Boolean = false,
    val trackBaselineYears: Int = 3,
    val selectedCurrency: String = UserPreferences.DEFAULT_CURRENCY,
    val packPriceText: String = "",
    val isCustomPackSize: Boolean = false,
    val selectedPackSize: Int = UserPreferences.DEFAULT_PACK_SIZE,
    val customPackSizeText: String = "",
) {
    private val parsedPrice: Float?
        get() = packPriceText.toFloatOrNull()

    val isPriceValid: Boolean
        get() = packPriceText.isEmpty() ||
            (parsedPrice != null && parsedPrice!!.isFinite() && parsedPrice!! in 0f..MAX_PACK_PRICE_INPUT)

    val isPackSizeValid: Boolean
        get() = !isCustomPackSize || ((customPackSizeText.toIntOrNull() ?: 0) in 1..MAX_CUSTOM_PACK_SIZE)

    val cleanPackPrice: Float?
        get() = parsedPrice?.takeIf { it > 0f && it.isFinite() && it <= MAX_PACK_PRICE_INPUT }

    val effectivePackSize: Int?
        get() = if (isCustomPackSize) {
            customPackSizeText.toIntOrNull()?.takeIf { it in 1..MAX_CUSTOM_PACK_SIZE }
        } else {
            selectedPackSize
        }

    val estimatedDailyCigs: Int?
        get() = when (selectedGoal) {
            OnboardingGoal.TRACK_ONLY -> trackBaselineAvg.takeIf { trackIncludeBaseline }
            OnboardingGoal.REDUCE_AND_QUIT -> limitValue.takeIf { it > 0 }
            OnboardingGoal.ALREADY_SMOKE_FREE -> smokeFreePastAvg.takeIf { smokeFreeIncludeBaseline }
        }

    fun withReduceBaselineToggled(enabled: Boolean): RegistrationFormState {
        val updatedAvg = if (enabled && !trackBaselineAvgEdited) {
            maxOf(15, limitValue).coerceIn(MIN_BASELINE_AVG, MAX_BASELINE_AVG)
        } else {
            trackBaselineAvg
        }
        return copy(
            trackIncludeBaseline = enabled,
            trackBaselineAvg = updatedAvg,
        )
    }

    fun withPackStepSkipped(): RegistrationFormState = copy(
        packPriceText = "",
        isCustomPackSize = false,
        selectedPackSize = UserPreferences.DEFAULT_PACK_SIZE,
        customPackSizeText = "",
        trackIncludeBaseline = if (selectedGoal == OnboardingGoal.TRACK_ONLY) false else trackIncludeBaseline,
    )

    fun toOnboardingConfig(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): OnboardingConfig {
        val resolvedPackSize = effectivePackSize ?: selectedPackSize
        val resolvedPrice = cleanPackPrice

        return when (selectedGoal) {
            OnboardingGoal.TRACK_ONLY -> OnboardingConfig(
                appMode = AppMode.TRACKING,
                packPrice = resolvedPrice,
                packSize = resolvedPackSize,
                currency = selectedCurrency,
                baselineStartDate = if (trackIncludeBaseline) {
                    subtractYearsMillis(nowMillis, trackBaselineYears, zoneId)
                } else {
                    null
                },
                baselineDailyAvg = if (trackIncludeBaseline) trackBaselineAvg else null,
            )
            OnboardingGoal.REDUCE_AND_QUIT -> OnboardingConfig(
                appMode = AppMode.TRACKING,
                dailyLimit = limitValue,
                taperingPlanEnabled = taperingEnabled,
                taperingIntervalDays = taperingInterval,
                packPrice = resolvedPrice,
                packSize = resolvedPackSize,
                currency = selectedCurrency,
                baselineStartDate = if (trackIncludeBaseline) {
                    subtractYearsMillis(nowMillis, trackBaselineYears, zoneId)
                } else {
                    null
                },
                baselineDailyAvg = if (trackIncludeBaseline) trackBaselineAvg else null,
            )
            OnboardingGoal.ALREADY_SMOKE_FREE -> {
                val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
                val resolvedQuit = when (quitDatePreset) {
                    QuitDatePreset.TODAY -> nowMillis
                    QuitDatePreset.WEEK_AGO -> startOfDayMillis(today.minusWeeks(1), zoneId).coerceIn(1L, nowMillis)
                    QuitDatePreset.MONTH_AGO -> startOfDayMillis(today.minusMonths(1), zoneId).coerceIn(1L, nowMillis)
                    null -> customQuitDateMillis.coerceIn(1L, nowMillis)
                }
                OnboardingConfig(
                    appMode = AppMode.SMOKE_FREE,
                    quitDateMillis = resolvedQuit,
                    packPrice = resolvedPrice,
                    packSize = resolvedPackSize,
                    currency = selectedCurrency,
                    baselineStartDate = if (smokeFreeIncludeBaseline) {
                        subtractYearsMillis(resolvedQuit, smokeFreeBaselineYears, zoneId)
                    } else {
                        null
                    },
                    baselineDailyAvg = if (smokeFreeIncludeBaseline) smokeFreePastAvg else null,
                )
            }
        }
    }

    companion object {
        val Saver: Saver<RegistrationFormState, Any> = listSaver(
            save = { state ->
                listOf(
                    state.selectedGoal.name,
                    state.limitValue,
                    state.taperingEnabled,
                    state.taperingInterval,
                    state.quitDatePreset?.name.orEmpty(),
                    state.customQuitDateMillis,
                    state.smokeFreeIncludeBaseline,
                    state.smokeFreePastAvg,
                    state.smokeFreeBaselineYears,
                    state.trackIncludeBaseline,
                    state.trackBaselineAvg,
                    state.trackBaselineAvgEdited,
                    state.trackBaselineYears,
                    state.selectedCurrency,
                    state.packPriceText,
                    state.isCustomPackSize,
                    state.selectedPackSize,
                    state.customPackSizeText,
                )
            },
            restore = { saved ->
                val rawPreset = saved[4] as String
                RegistrationFormState(
                    selectedGoal = OnboardingGoal.valueOf(saved[0] as String),
                    limitValue = saved[1] as Int,
                    taperingEnabled = saved[2] as Boolean,
                    taperingInterval = saved[3] as Int,
                    quitDatePreset = rawPreset.takeIf { it.isNotEmpty() }?.let(QuitDatePreset::valueOf),
                    customQuitDateMillis = saved[5] as Long,
                    smokeFreeIncludeBaseline = saved[6] as Boolean,
                    smokeFreePastAvg = saved[7] as Int,
                    smokeFreeBaselineYears = saved[8] as Int,
                    trackIncludeBaseline = saved[9] as Boolean,
                    trackBaselineAvg = saved[10] as Int,
                    trackBaselineAvgEdited = saved[11] as Boolean,
                    trackBaselineYears = saved[12] as Int,
                    selectedCurrency = saved[13] as String,
                    packPriceText = saved[14] as String,
                    isCustomPackSize = saved[15] as Boolean,
                    selectedPackSize = saved[16] as Int,
                    customPackSizeText = saved[17] as String,
                )
            },
        )
    }
}
