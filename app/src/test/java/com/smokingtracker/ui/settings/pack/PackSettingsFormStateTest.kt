package com.smokingtracker.ui.settings.pack

import androidx.compose.runtime.saveable.SaverScope
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.util.CurrencyFormatter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PackSettingsFormStateTest {

    private val saverScope = SaverScope { true }

    @Test
    fun `formatInitialPrice handles whole fractional zero negative and non finite values`() {
        assertEquals("200", PackSettingsFormState.formatInitialPrice(200f))
        assertEquals("12.5", PackSettingsFormState.formatInitialPrice(12.5f))
        assertEquals("", PackSettingsFormState.formatInitialPrice(0f))
        assertEquals("", PackSettingsFormState.formatInitialPrice(-10f))
        assertEquals("", PackSettingsFormState.formatInitialPrice(Float.NaN))
        assertEquals("", PackSettingsFormState.formatInitialPrice(Float.POSITIVE_INFINITY))
    }

    @Test
    fun `input sanitizers enforce decimal precision integer length and digit limits`() {
        assertEquals("123.45", PackSettingsFormState.sanitizePriceInput("123,456"))
        assertEquals("0.99", PackSettingsFormState.sanitizePriceInput(".999"))
        assertEquals("1234567", PackSettingsFormState.sanitizePriceInput("123456789"))
        assertEquals("12.34", PackSettingsFormState.sanitizePriceInput("a1b2.3.4c5"))
        assertEquals("1234", PackSettingsFormState.sanitizeCustomSizeInput("ab12cd3456"))
    }

    @Test
    fun `fromInitial separates standard and custom pack sizes`() {
        val standard = PackSettingsFormState.fromInitial(packPrice = 250f, packSize = 25, currency = "RUB")
        assertEquals("250", standard.priceInput)
        assertEquals("RUB", standard.selectedCurrency)
        assertFalse(standard.isCustomSize)
        assertEquals(25, standard.selectedStandardSize)
        assertEquals(25, standard.selectedSizeOption)
        assertEquals("", standard.customSizeInput)

        val custom = PackSettingsFormState.fromInitial(packPrice = 15.75f, packSize = 40, currency = "EUR")
        assertEquals("15.75", custom.priceInput)
        assertEquals("EUR", custom.selectedCurrency)
        assertTrue(custom.isCustomSize)
        assertEquals(PackSettingsFormState.DEFAULT_STANDARD_PACK_SIZE, custom.selectedStandardSize)
        assertNull(custom.selectedSizeOption)
        assertEquals("40", custom.customSizeInput)

        val invalidZero = PackSettingsFormState.fromInitial(packPrice = 0f, packSize = 0, currency = "USD")
        assertTrue(invalidZero.isCustomSize)
        assertEquals("0", invalidZero.customSizeInput)
        assertFalse(invalidZero.isSizeValid)
        assertFalse(invalidZero.canSave)
        assertNull(invalidZero.buildSavePayload())
    }

    @Test
    fun `validation size toggles clear price and buildSavePayload preserve expected rules`() {
        val state = PackSettingsFormState.fromInitial(packPrice = 0f, packSize = 20, currency = "USD")
        assertTrue(state.isPriceValid)
        assertTrue(state.canSave)
        assertEquals(PackSettingsSavePayload(price = 0f, packSize = 20, currency = "USD"), state.buildSavePayload())

        state.onPriceInputChange("1000000")
        assertTrue(state.isPriceValid)
        assertEquals(1_000_000f, state.buildSavePayload()!!.price)

        state.onPriceInputChange("1000001")
        assertFalse(state.isPriceValid)
        assertFalse(state.canSave)
        assertNull(state.buildSavePayload())

        state.clearPriceInput()
        assertEquals("", state.priceInput)
        assertTrue(state.isPriceValid)

        state.onPackSizeOptionSelect(null)
        assertTrue(state.isCustomSize)
        assertFalse(state.isSizeValid)
        assertNull(state.buildSavePayload())

        state.onCustomSizeInputChange("1001")
        assertFalse(state.isSizeValid)
        assertNull(state.buildSavePayload())

        state.onCustomSizeInputChange("40")
        assertTrue(state.isSizeValid)
        assertEquals(40, state.buildSavePayload()!!.packSize)

        // Switching back to standard keeps typed custom value intact if user toggles back.
        state.onPackSizeOptionSelect(30)
        assertFalse(state.isCustomSize)
        assertEquals(30, state.buildSavePayload()!!.packSize)
        state.onPackSizeOptionSelect(null)
        assertEquals("40", state.customSizeInput)
        assertEquals(40, state.currentSizeValue)
    }

    @Test
    fun `calculateCostBreakdown hides invalid entries and computes daily and monthly totals`() {
        val zeroPrice = PackSettingsFormState.calculateCostBreakdown(
            priceValue = 0f,
            currentSizeValue = 20,
            isSizeValid = true,
            dailyLimit = 10,
        )
        assertFalse(zeroPrice.showBreakdown)
        assertEquals(0f, zeroPrice.pricePerCigarette)
        assertEquals(0f, zeroPrice.dailyCost)
        assertEquals(0f, zeroPrice.monthlyCost)

        val invalidSize = PackSettingsFormState.calculateCostBreakdown(
            priceValue = 200f,
            currentSizeValue = 0,
            isSizeValid = false,
            dailyLimit = 10,
        )
        assertFalse(invalidSize.showBreakdown)
        assertEquals(0f, invalidSize.pricePerCigarette)

        val noLimit = PackSettingsFormState.calculateCostBreakdown(
            priceValue = 200f,
            currentSizeValue = 20,
            isSizeValid = true,
            dailyLimit = 0,
        )
        assertTrue(noLimit.showBreakdown)
        assertEquals(10f, noLimit.pricePerCigarette, 0.0001f)
        assertEquals(0f, noLimit.dailyCost)
        assertEquals(0f, noLimit.monthlyCost)

        val withLimit = PackSettingsFormState.calculateCostBreakdown(
            priceValue = 200f,
            currentSizeValue = 20,
            isSizeValid = true,
            dailyLimit = 12,
        )
        assertTrue(withLimit.showBreakdown)
        assertEquals(10f, withLimit.pricePerCigarette, 0.0001f)
        assertEquals(120f, withLimit.dailyCost, 0.0001f)
        assertEquals(3600f, withLimit.monthlyCost, 0.0001f)
    }

    @Test
    fun `currency selection and chip labels delegate to CurrencyFormatter`() {
        val state = PackSettingsFormState.fromInitial(packPrice = 10f, packSize = 20, currency = "USD")
        assertFalse(state.onCurrencySelect("USD"))
        assertTrue(state.onCurrencySelect("BYN"))
        assertEquals("BYN", state.selectedCurrency)
        assertEquals("Br", state.currentCurrencySymbol)

        assertEquals("Br BYN", PackSettingsFormState.formatCurrencyChipLabel("BYN"))
        assertEquals("₽ RUB", PackSettingsFormState.formatCurrencyChipLabel("RUB"))
        assertEquals("$ USD", PackSettingsFormState.formatCurrencyChipLabel("USD"))
        assertEquals("€ EUR", PackSettingsFormState.formatCurrencyChipLabel("EUR"))
        assertTrue("BYN" in CurrencyFormatter.AVAILABLE_CURRENCIES)
    }

    @Test
    fun `Saver round trips form states and falls back safely on malformed input`() {
        val cases = listOf(
            PackSettingsFormState.fromInitial(0f, 20, "USD"),
            PackSettingsFormState.fromInitial(199.5f, 25, "RUB"),
            PackSettingsFormState.fromInitial(45f, 35, "BYN"),
        )
        for (original in cases) {
            val restored = with(PackSettingsFormState.Saver) {
                val saved = with(saverScope) { save(original) }!!
                restore(saved)
            }
            assertNotNull(restored)
            assertEquals(original.priceInput, restored!!.priceInput)
            assertEquals(original.selectedCurrency, restored.selectedCurrency)
            assertEquals(original.isCustomSize, restored.isCustomSize)
            assertEquals(original.selectedStandardSize, restored.selectedStandardSize)
            assertEquals(original.customSizeInput, restored.customSizeInput)
        }

        val truncated = with(PackSettingsFormState.Saver) { restore(listOf("10", "EUR")) }!!
        assertEquals("", truncated.priceInput)
        assertEquals(UserPreferences.DEFAULT_CURRENCY, truncated.selectedCurrency)
        assertFalse(truncated.isCustomSize)
        assertEquals(PackSettingsFormState.DEFAULT_STANDARD_PACK_SIZE, truncated.selectedStandardSize)
        assertEquals("", truncated.customSizeInput)

        val corrupted = with(PackSettingsFormState.Saver) {
            restore(listOf("12,345", "", true, 99, "12ab3456"))
        }!!
        assertEquals("12.34", corrupted.priceInput)
        assertEquals(UserPreferences.DEFAULT_CURRENCY, corrupted.selectedCurrency)
        assertTrue(corrupted.isCustomSize)
        assertEquals(PackSettingsFormState.DEFAULT_STANDARD_PACK_SIZE, corrupted.selectedStandardSize)
        assertEquals("1234", corrupted.customSizeInput)
    }
}
