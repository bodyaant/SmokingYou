package com.smokingtracker.ui.registration

import androidx.compose.runtime.saveable.SaverScope
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.subtractYearsMillis
import com.smokingtracker.ui.MAX_CUSTOM_PACK_SIZE
import com.smokingtracker.ui.MAX_PACK_PRICE_INPUT
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId

class RegistrationModelsTest {

    @Test
    fun `stepsForGoal builds expected step sequences with and without notifications`() {
        assertEquals(
            listOf(
                OnboardingStep.WELCOME,
                OnboardingStep.GOAL,
                OnboardingStep.PACK,
                OnboardingStep.NOTIFICATIONS,
            ),
            stepsForGoal(OnboardingGoal.TRACK_ONLY, includeNotifications = true),
        )
        assertEquals(
            listOf(
                OnboardingStep.WELCOME,
                OnboardingStep.GOAL,
                OnboardingStep.PACK,
            ),
            stepsForGoal(OnboardingGoal.TRACK_ONLY, includeNotifications = false),
        )
        assertEquals(
            listOf(
                OnboardingStep.WELCOME,
                OnboardingStep.GOAL,
                OnboardingStep.REDUCE_SETUP,
                OnboardingStep.PACK,
                OnboardingStep.NOTIFICATIONS,
            ),
            stepsForGoal(OnboardingGoal.REDUCE_AND_QUIT, includeNotifications = true),
        )
        assertEquals(
            listOf(
                OnboardingStep.WELCOME,
                OnboardingStep.GOAL,
                OnboardingStep.SMOKE_FREE_SETUP,
                OnboardingStep.PACK,
            ),
            stepsForGoal(OnboardingGoal.ALREADY_SMOKE_FREE, includeNotifications = false),
        )
    }

    @Test
    fun `price and pack size validation enforces bounds and finite values`() {
        val emptyPrice = RegistrationFormState(packPriceText = "")
        assertTrue(emptyPrice.isPriceValid)
        assertNull(emptyPrice.cleanPackPrice)

        val validPrice = RegistrationFormState(packPriceText = "250.5")
        assertTrue(validPrice.isPriceValid)
        assertEquals(250.5f, validPrice.cleanPackPrice)

        val zeroPrice = RegistrationFormState(packPriceText = "0")
        assertTrue(zeroPrice.isPriceValid)
        assertNull(zeroPrice.cleanPackPrice)

        assertFalse(RegistrationFormState(packPriceText = "-1").isPriceValid)
        assertFalse(RegistrationFormState(packPriceText = "NaN").isPriceValid)
        assertFalse(RegistrationFormState(packPriceText = "Infinity").isPriceValid)
        assertFalse(RegistrationFormState(packPriceText = (MAX_PACK_PRICE_INPUT + 1f).toString()).isPriceValid)

        val validCustomSize = RegistrationFormState(isCustomPackSize = true, customPackSizeText = "24")
        assertTrue(validCustomSize.isPackSizeValid)
        assertEquals(24, validCustomSize.effectivePackSize)

        val tooLargeSize = RegistrationFormState(isCustomPackSize = true, customPackSizeText = (MAX_CUSTOM_PACK_SIZE + 1).toString())
        assertFalse(tooLargeSize.isPackSizeValid)
        assertNull(tooLargeSize.effectivePackSize)

        val zeroSize = RegistrationFormState(isCustomPackSize = true, customPackSizeText = "0")
        assertFalse(zeroSize.isPackSizeValid)
        assertNull(zeroSize.effectivePackSize)
    }

    @Test
    fun `withReduceBaselineToggled initializes avg once and respects user edits`() {
        val initial = RegistrationFormState(
            selectedGoal = OnboardingGoal.REDUCE_AND_QUIT,
            limitValue = 22,
            trackBaselineAvg = 15,
            trackBaselineAvgEdited = false,
        )
        val enabled = initial.withReduceBaselineToggled(true)
        assertTrue(enabled.trackIncludeBaseline)
        assertEquals(22, enabled.trackBaselineAvg)

        val lowLimit = initial.copy(limitValue = 8).withReduceBaselineToggled(true)
        assertEquals(15, lowLimit.trackBaselineAvg)

        val userEdited = initial.copy(
            limitValue = 30,
            trackBaselineAvg = 12,
            trackBaselineAvgEdited = true,
        ).withReduceBaselineToggled(true)
        assertEquals(12, userEdited.trackBaselineAvg)
    }

    @Test
    fun `withPackStepSkipped clears pack fields and resets baseline only for TRACK_ONLY`() {
        val trackState = RegistrationFormState(
            selectedGoal = OnboardingGoal.TRACK_ONLY,
            packPriceText = "199",
            isCustomPackSize = true,
            selectedPackSize = 25,
            customPackSizeText = "30",
            trackIncludeBaseline = true,
        ).withPackStepSkipped()

        assertEquals("", trackState.packPriceText)
        assertFalse(trackState.isCustomPackSize)
        assertEquals(UserPreferences.DEFAULT_PACK_SIZE, trackState.selectedPackSize)
        assertEquals("", trackState.customPackSizeText)
        assertFalse(trackState.trackIncludeBaseline)

        val reduceState = RegistrationFormState(
            selectedGoal = OnboardingGoal.REDUCE_AND_QUIT,
            packPriceText = "199",
            trackIncludeBaseline = true,
        ).withPackStepSkipped()

        assertEquals("", reduceState.packPriceText)
        assertTrue(reduceState.trackIncludeBaseline)
    }

    @Test
    fun `toOnboardingConfig resolves all goals, quit presets, pack sizes, and baselines deterministically`() {
        val zone = ZoneId.of("UTC")
        val now = Instant.parse("2026-06-15T12:00:00Z").toEpochMilli()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

        val trackConfig = RegistrationFormState(
            selectedGoal = OnboardingGoal.TRACK_ONLY,
            selectedCurrency = "EUR",
            packPriceText = "12.5",
            isCustomPackSize = true,
            customPackSizeText = "25",
            trackIncludeBaseline = true,
            trackBaselineAvg = 18,
            trackBaselineYears = 4,
        ).toOnboardingConfig(nowMillis = now, zoneId = zone)

        assertEquals(AppMode.TRACKING, trackConfig.appMode)
        assertEquals(0, trackConfig.dailyLimit)
        assertFalse(trackConfig.taperingPlanEnabled)
        assertEquals("EUR", trackConfig.currency)
        assertEquals(12.5f, trackConfig.packPrice)
        assertEquals(25, trackConfig.packSize)
        assertEquals(subtractYearsMillis(now, 4, zone), trackConfig.baselineStartDate)
        assertEquals(18, trackConfig.baselineDailyAvg)

        val reduceConfig = RegistrationFormState(
            selectedGoal = OnboardingGoal.REDUCE_AND_QUIT,
            limitValue = 14,
            taperingEnabled = true,
            taperingInterval = 5,
            selectedCurrency = "USD",
            trackIncludeBaseline = false,
        ).toOnboardingConfig(nowMillis = now, zoneId = zone)

        assertEquals(AppMode.TRACKING, reduceConfig.appMode)
        assertEquals(14, reduceConfig.dailyLimit)
        assertTrue(reduceConfig.taperingPlanEnabled)
        assertEquals(5, reduceConfig.taperingIntervalDays)
        assertNull(reduceConfig.baselineStartDate)
        assertNull(reduceConfig.baselineDailyAvg)

        val customQuit = Instant.parse("2026-01-10T08:00:00Z").toEpochMilli()
        val smokeFreePresets = listOf(
            QuitDatePreset.TODAY to now,
            QuitDatePreset.WEEK_AGO to startOfDayMillis(today.minusWeeks(1), zone),
            QuitDatePreset.MONTH_AGO to startOfDayMillis(today.minusMonths(1), zone),
            null to customQuit,
        )
        for ((preset, expectedQuit) in smokeFreePresets) {
            val cfg = RegistrationFormState(
                selectedGoal = OnboardingGoal.ALREADY_SMOKE_FREE,
                quitDatePreset = preset,
                customQuitDateMillis = customQuit,
                smokeFreeIncludeBaseline = true,
                smokeFreePastAvg = 20,
                smokeFreeBaselineYears = 10,
                selectedCurrency = "RUB",
            ).toOnboardingConfig(nowMillis = now, zoneId = zone)

            assertEquals(AppMode.SMOKE_FREE, cfg.appMode)
            assertEquals(expectedQuit, cfg.quitDateMillis)
            assertEquals(subtractYearsMillis(expectedQuit, 10, zone), cfg.baselineStartDate)
            assertEquals(20, cfg.baselineDailyAvg)
        }
    }

    @Test
    fun `RegistrationFormState Saver round-trips non-null and null quitDatePreset`() {
        val saverScope = SaverScope { true }
        val nonNullPreset = RegistrationFormState(
            selectedGoal = OnboardingGoal.REDUCE_AND_QUIT,
            limitValue = 12,
            taperingEnabled = false,
            taperingInterval = 10,
            quitDatePreset = QuitDatePreset.MONTH_AGO,
            customQuitDateMillis = 1_700_000_000_000L,
            smokeFreeIncludeBaseline = true,
            smokeFreePastAvg = 18,
            smokeFreeBaselineYears = 6,
            trackIncludeBaseline = true,
            trackBaselineAvg = 22,
            trackBaselineAvgEdited = true,
            trackBaselineYears = 4,
            selectedCurrency = "GBP",
            packPriceText = "14.5",
            isCustomPackSize = true,
            selectedPackSize = 25,
            customPackSizeText = "24",
        )
        val restoredNonNull = with(RegistrationFormState.Saver) {
            val saved = with(saverScope) { save(nonNullPreset) }!!
            restore(saved)
        }
        assertEquals(nonNullPreset, restoredNonNull)

        val nullPreset = nonNullPreset.copy(
            selectedGoal = OnboardingGoal.ALREADY_SMOKE_FREE,
            quitDatePreset = null,
        )
        val restoredNull = with(RegistrationFormState.Saver) {
            val saved = with(saverScope) { save(nullPreset) }!!
            restore(saved)
        }
        assertEquals(nullPreset, restoredNull)
    }
}
