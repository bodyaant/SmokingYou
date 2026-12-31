package com.smokingtracker.ui.settings.pack

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.util.CurrencyFormatter

@Immutable
internal data class PackCostBreakdown(
    val showBreakdown: Boolean,
    val pricePerCigarette: Float,
    val dailyCost: Float,
    val monthlyCost: Float,
)

@Immutable
internal data class PackSettingsSavePayload(
    val price: Float,
    val packSize: Int,
    val currency: String,
)

@Stable
internal class PackSettingsFormState(
    initialPriceInput: String = "",
    initialCurrency: String = UserPreferences.DEFAULT_CURRENCY,
    initialIsCustomSize: Boolean = false,
    initialSelectedStandardSize: Int = DEFAULT_STANDARD_PACK_SIZE,
    initialCustomSizeInput: String = "",
) {
    var priceInput by mutableStateOf(sanitizePriceInput(initialPriceInput))
        private set
    var selectedCurrency by mutableStateOf(initialCurrency.ifBlank { UserPreferences.DEFAULT_CURRENCY })
        private set
    var isCustomSize by mutableStateOf(initialIsCustomSize)
        private set
    var selectedStandardSize by mutableIntStateOf(
        if (initialSelectedStandardSize in STANDARD_PACK_SIZES) {
            initialSelectedStandardSize
        } else {
            DEFAULT_STANDARD_PACK_SIZE
        },
    )
        private set
    var customSizeInput by mutableStateOf(sanitizeCustomSizeInput(initialCustomSizeInput))
        private set

    val parsedPrice: Float?
        get() = priceInput.toFloatOrNull()

    val priceValue: Float
        get() = parsedPrice?.takeIf { it.isFinite() } ?: 0f

    val currentSizeValue: Int
        get() = if (isCustomSize) customSizeInput.toIntOrNull() ?: 0 else selectedStandardSize

    val isPriceValid: Boolean
        get() {
            if (priceInput.isEmpty()) return true
            val parsed = parsedPrice ?: return false
            return parsed.isFinite() && parsed in 0f..MAX_PACK_PRICE_INPUT
        }

    val isSizeValid: Boolean
        get() = currentSizeValue in 1..MAX_CUSTOM_PACK_SIZE

    val canSave: Boolean
        get() = isPriceValid && isSizeValid

    val selectedSizeOption: Int?
        get() = if (isCustomSize) null else selectedStandardSize

    val currentCurrencySymbol: String
        get() = CurrencyFormatter.currencySymbol(selectedCurrency)

    fun onPriceInputChange(raw: String) {
        priceInput = sanitizePriceInput(raw)
    }

    fun clearPriceInput() {
        priceInput = ""
    }

    fun onPackSizeOptionSelect(option: Int?) {
        if (option == null) {
            isCustomSize = true
        } else {
            isCustomSize = false
            selectedStandardSize = option
        }
    }

    fun onCustomSizeInputChange(raw: String) {
        customSizeInput = sanitizeCustomSizeInput(raw)
    }

    fun onCurrencySelect(code: String): Boolean {
        if (selectedCurrency == code) return false
        selectedCurrency = code
        return true
    }

    fun costBreakdown(dailyLimit: Int): PackCostBreakdown = calculateCostBreakdown(
        priceValue = priceValue,
        currentSizeValue = currentSizeValue,
        isSizeValid = isSizeValid,
        dailyLimit = dailyLimit,
    )

    fun buildSavePayload(): PackSettingsSavePayload? {
        if (!canSave) return null
        return PackSettingsSavePayload(
            price = priceInput.toFloatOrNull() ?: 0.0f,
            packSize = if (currentSizeValue > 0) currentSizeValue else DEFAULT_STANDARD_PACK_SIZE,
            currency = selectedCurrency,
        )
    }

    companion object {
        const val DEFAULT_STANDARD_PACK_SIZE = 20

        // Worldwide regulatory & retail standards: 20 is the legal minimum/only count across EU/US/RU/UK/CIS;
        // 25 ("Big Pack" / King Size) and 30 ("Maxi / XXL Pack") are the main larger formats in EU/CA/AU.
        val STANDARD_PACK_SIZES: List<Int> = listOf(20, 25, 30)
        val PACK_SIZE_OPTIONS: List<Int?> = STANDARD_PACK_SIZES.map<Int, Int?> { it } + null
        const val MAX_PACK_PRICE_INPUT = 1_000_000f
        const val MAX_CUSTOM_PACK_SIZE = 1000
        const val MAX_CUSTOM_SIZE_DIGITS = 4
        private const val DAYS_PER_MONTH = 30f

        fun formatInitialPrice(packPrice: Float): String =
            if (packPrice > 0f && packPrice.isFinite()) {
                if (packPrice % 1f == 0f) packPrice.toInt().toString() else packPrice.toString()
            } else {
                ""
            }

        fun sanitizePriceInput(raw: String): String {
            val normalized = raw.replace(',', '.')
            val sb = StringBuilder()
            var hasDot = false
            var decimals = 0
            for (ch in normalized) {
                if (ch.isDigit()) {
                    if (hasDot) {
                        if (decimals < 2) {
                            sb.append(ch)
                            decimals++
                        }
                    } else if (sb.length < 7) {
                        sb.append(ch)
                    }
                } else if (ch == '.' && !hasDot) {
                    if (sb.isEmpty()) {
                        sb.append('0')
                    }
                    sb.append('.')
                    hasDot = true
                }
            }
            return sb.toString()
        }

        fun sanitizeCustomSizeInput(raw: String): String =
            raw.filter { it.isDigit() }.take(MAX_CUSTOM_SIZE_DIGITS)

        fun formatCurrencyChipLabel(code: String): String =
            "${CurrencyFormatter.currencySymbol(code)} $code"

        fun calculateCostBreakdown(
            priceValue: Float,
            currentSizeValue: Int,
            isSizeValid: Boolean,
            dailyLimit: Int,
        ): PackCostBreakdown {
            val showBreakdown = priceValue > 0f && isSizeValid
            val pricePerCig = if (showBreakdown) priceValue / currentSizeValue else 0f
            val dailyCost = if (dailyLimit > 0) pricePerCig * dailyLimit else 0f
            val monthlyCost = dailyCost * DAYS_PER_MONTH
            return PackCostBreakdown(
                showBreakdown = showBreakdown,
                pricePerCigarette = pricePerCig,
                dailyCost = dailyCost,
                monthlyCost = monthlyCost,
            )
        }

        fun fromInitial(
            packPrice: Float,
            packSize: Int,
            currency: String,
        ): PackSettingsFormState {
            val isCustom = packSize !in STANDARD_PACK_SIZES
            return PackSettingsFormState(
                initialPriceInput = formatInitialPrice(packPrice),
                initialCurrency = currency,
                initialIsCustomSize = isCustom,
                initialSelectedStandardSize = if (isCustom) DEFAULT_STANDARD_PACK_SIZE else packSize,
                initialCustomSizeInput = if (isCustom) packSize.toString() else "",
            )
        }

        val Saver: Saver<PackSettingsFormState, Any> = listSaver(
            save = { state ->
                listOf(
                    state.priceInput,
                    state.selectedCurrency,
                    state.isCustomSize,
                    state.selectedStandardSize,
                    state.customSizeInput,
                )
            },
            restore = { saved ->
                if (saved.size < 5) {
                    PackSettingsFormState()
                } else {
                    PackSettingsFormState(
                        initialPriceInput = (saved[0] as? String).orEmpty(),
                        initialCurrency = (saved[1] as? String).orEmpty(),
                        initialIsCustomSize = (saved[2] as? Boolean) ?: false,
                        initialSelectedStandardSize = (saved[3] as? Int) ?: DEFAULT_STANDARD_PACK_SIZE,
                        initialCustomSizeInput = (saved[4] as? String).orEmpty(),
                    )
                }
            },
        )
    }
}

@Composable
internal fun rememberPackSettingsFormState(
    packPrice: Float,
    packSize: Int,
    currency: String,
): PackSettingsFormState = rememberSaveable(saver = PackSettingsFormState.Saver) {
    PackSettingsFormState.fromInitial(
        packPrice = packPrice,
        packSize = packSize,
        currency = currency,
    )
}
