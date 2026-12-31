package com.smokingtracker.ui.baseline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.smokingtracker.MIN_VALID_HISTORICAL_MILLIS
import com.smokingtracker.data.AppMode
import com.smokingtracker.domain.statistics.BaselinePreviewData
import com.smokingtracker.domain.statistics.SavingsCalculator
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.subtractYearsMillis
import com.smokingtracker.toLocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

@Immutable
internal data class BaselineFormSource(
    val hasBaseline: Boolean,
    val historicalStartDate: Long,
    val historicalDailyAvg: Int,
    val referenceEndMillis: Long,
)

@Immutable
internal data class BaselineSavePayload(
    val startDate: Long,
    val dailyAvg: Int,
)

internal sealed interface BaselineDialogState {
    data object None : BaselineDialogState
    data object DatePicker : BaselineDialogState
    data object ResetConfirmation : BaselineDialogState
}

@Stable
internal class BaselineFormState(
    initialUserModified: Boolean = false,
    initialSelectedStartDate: Long = 0L,
    initialDailyAvg: Int = DEFAULT_DAILY_AVG,
    initialDialogState: BaselineDialogState = BaselineDialogState.None,
) {
    var userModified by mutableStateOf(initialUserModified)
        private set
    var selectedStartDate by mutableLongStateOf(initialSelectedStartDate)
        private set
    var dailyAvg by mutableIntStateOf(normalizeDailyAvg(initialDailyAvg))
        private set
    var dialogState by mutableStateOf(initialDialogState)
        private set

    fun onDailyAvgSelect(value: Int) {
        userModified = true
        dailyAvg = value.coerceIn(MIN_DAILY_AVG, MAX_DAILY_AVG)
    }

    fun decrementDailyAvg(): Boolean {
        if (dailyAvg <= MIN_DAILY_AVG) return false
        userModified = true
        dailyAvg -= 1
        return true
    }

    fun incrementDailyAvg(): Boolean {
        if (dailyAvg >= MAX_DAILY_AVG) return false
        userModified = true
        dailyAvg += 1
        return true
    }

    fun onDailyAvgSliderChange(sliderValue: Float): Boolean {
        userModified = true
        val newVal = sliderValue.roundToInt().coerceIn(MIN_DAILY_AVG, MAX_DAILY_AVG)
        if (newVal == dailyAvg) return false
        dailyAvg = newVal
        return true
    }

    fun selectDurationPreset(
        years: Int,
        referenceEndMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ) {
        userModified = true
        selectedStartDate = subtractYearsMillis(referenceEndMillis, years, zoneId)
    }

    fun onDatePicked(
        utcPickerMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ) {
        userModified = true
        selectedStartDate = resolveQuitTimestampFromPickerMillis(
            utcPickerMillis = utcPickerMillis,
            nowMillis = nowMillis,
            zoneId = zoneId,
        )
    }

    fun openDatePicker() {
        dialogState = BaselineDialogState.DatePicker
    }

    fun openResetConfirmation() {
        dialogState = BaselineDialogState.ResetConfirmation
    }

    fun dismissDialog() {
        dialogState = BaselineDialogState.None
    }

    fun syncFromSource(
        source: BaselineFormSource,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ) {
        if (userModified) return
        selectedStartDate = resolveDefaultStartDate(
            historicalStartDate = source.historicalStartDate,
            referenceEndMillis = source.referenceEndMillis,
            zoneId = zoneId,
        )
        dailyAvg = normalizeDailyAvg(source.historicalDailyAvg)
    }

    fun buildSavePayload(maxAllowedExclusiveMillis: Long): BaselineSavePayload? =
        if (isStartDateValid(selectedStartDate, maxAllowedExclusiveMillis)) {
            BaselineSavePayload(
                startDate = selectedStartDate,
                dailyAvg = dailyAvg,
            )
        } else {
            null
        }

    companion object {
        const val MIN_DAILY_AVG = 1
        const val MAX_DAILY_AVG = 50
        const val DEFAULT_DAILY_AVG = 20
        const val DEFAULT_DURATION_YEARS = 3
        val DAILY_AVG_PRESETS = listOf(5, 10, 15, 20, 25)
        val DURATION_YEAR_PRESETS = listOf(1, 3, 5, 10, 15)

        private const val DIALOG_NONE = 0
        private const val DIALOG_DATE_PICKER = 1
        private const val DIALOG_RESET_CONFIRMATION = 2

        fun normalizeDailyAvg(historicalDailyAvg: Int): Int =
            if (historicalDailyAvg > 0) {
                historicalDailyAvg.coerceIn(MIN_DAILY_AVG, MAX_DAILY_AVG)
            } else {
                DEFAULT_DAILY_AVG
            }

        fun resolveReferenceEndMillis(
            appMode: AppMode,
            quitDateMillis: Long,
            nowMillis: Long,
        ): Long =
            if (appMode == AppMode.SMOKE_FREE && quitDateMillis in 1L..nowMillis) {
                quitDateMillis
            } else {
                nowMillis
            }

        fun resolveDefaultStartDate(
            historicalStartDate: Long,
            referenceEndMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): Long =
            if (historicalStartDate != 0L && historicalStartDate >= MIN_VALID_HISTORICAL_MILLIS) {
                historicalStartDate
            } else {
                subtractYearsMillis(referenceEndMillis, DEFAULT_DURATION_YEARS, zoneId)
            }

        fun resolveMaxAllowedExclusiveMillis(
            appMode: AppMode,
            quitDateMillis: Long,
            nowMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): Long =
            if (appMode == AppMode.SMOKE_FREE && quitDateMillis in 1L..nowMillis) {
                startOfDayMillis(quitDateMillis, zoneId)
            } else {
                startOfDayMillis(nowMillis, zoneId)
            }

        fun resolveDatePickerMaxDateMillis(maxAllowedExclusiveMillis: Long): Long =
            (maxAllowedExclusiveMillis - 1L).coerceAtLeast(MIN_VALID_HISTORICAL_MILLIS)

        fun isStartDateValid(
            selectedStartDate: Long,
            maxAllowedExclusiveMillis: Long,
        ): Boolean =
            selectedStartDate != 0L &&
                selectedStartDate >= MIN_VALID_HISTORICAL_MILLIS &&
                selectedStartDate < maxAllowedExclusiveMillis

        fun resolveSelectedPresetYears(
            selectedStartDate: Long,
            referenceEndMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): Int? {
            val selectedDay = toLocalDate(selectedStartDate, zoneId)
            return DURATION_YEAR_PRESETS.firstOrNull { years ->
                selectedDay == toLocalDate(subtractYearsMillis(referenceEndMillis, years, zoneId), zoneId)
            }
        }

        fun resolveEffectivePreviewEndMillis(
            selectedStartDate: Long,
            referenceEndMillis: Long,
            nowMillis: Long,
        ): Long =
            if (referenceEndMillis > selectedStartDate) referenceEndMillis else nowMillis

        fun calculateBaselinePreview(
            selectedStartDate: Long,
            dailyAvg: Int,
            packPrice: Float,
            packSize: Int,
            referenceEndMillis: Long,
            nowMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): BaselinePreviewData = SavingsCalculator.calculateBaselinePreview(
            startDate = selectedStartDate,
            dailyAvg = dailyAvg,
            packPrice = packPrice,
            packSize = packSize,
            nowMillis = resolveEffectivePreviewEndMillis(
                selectedStartDate = selectedStartDate,
                referenceEndMillis = referenceEndMillis,
                nowMillis = nowMillis,
            ),
            zoneId = zoneId,
        )

        fun shouldUseYearsOnlyDurationBadge(yearsInt: Int, monthsInt: Int): Boolean =
            yearsInt > 0 && monthsInt == 0

        fun fromSource(
            source: BaselineFormSource,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): BaselineFormState = BaselineFormState(
            initialUserModified = false,
            initialSelectedStartDate = resolveDefaultStartDate(
                historicalStartDate = source.historicalStartDate,
                referenceEndMillis = source.referenceEndMillis,
                zoneId = zoneId,
            ),
            initialDailyAvg = normalizeDailyAvg(source.historicalDailyAvg),
            initialDialogState = BaselineDialogState.None,
        )

        private fun dialogToTag(dialogState: BaselineDialogState): Int = when (dialogState) {
            BaselineDialogState.None -> DIALOG_NONE
            BaselineDialogState.DatePicker -> DIALOG_DATE_PICKER
            BaselineDialogState.ResetConfirmation -> DIALOG_RESET_CONFIRMATION
        }

        private fun tagToDialog(tag: Int): BaselineDialogState = when (tag) {
            DIALOG_DATE_PICKER -> BaselineDialogState.DatePicker
            DIALOG_RESET_CONFIRMATION -> BaselineDialogState.ResetConfirmation
            else -> BaselineDialogState.None
        }

        val Saver: Saver<BaselineFormState, Any> = listSaver(
            save = { state ->
                listOf(
                    state.userModified,
                    state.selectedStartDate,
                    state.dailyAvg,
                    dialogToTag(state.dialogState),
                )
            },
            restore = { saved ->
                if (saved.size < 4) {
                    BaselineFormState()
                } else {
                    BaselineFormState(
                        initialUserModified = (saved[0] as? Boolean) ?: false,
                        initialSelectedStartDate = (saved[1] as? Long) ?: 0L,
                        initialDailyAvg = normalizeDailyAvg((saved[2] as? Int) ?: DEFAULT_DAILY_AVG),
                        initialDialogState = tagToDialog((saved[3] as? Int) ?: DIALOG_NONE),
                    )
                }
            },
        )
    }
}

@Composable
internal fun rememberBaselineFormState(source: BaselineFormSource): BaselineFormState {
    val state = rememberSaveable(saver = BaselineFormState.Saver) {
        BaselineFormState.fromSource(source)
    }
    LaunchedEffect(source) {
        state.syncFromSource(source)
    }
    return state
}
