package com.smokingtracker.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.settings.pack.CurrencySelectorSection
import com.smokingtracker.ui.settings.pack.PackCostSummarySection
import com.smokingtracker.ui.settings.pack.PackPriceInputField
import com.smokingtracker.ui.settings.pack.PackSettingsFormState
import com.smokingtracker.ui.settings.pack.PackSettingsHeader
import com.smokingtracker.ui.settings.pack.PackSizeSelectorSection
import com.smokingtracker.ui.settings.pack.rememberPackSettingsFormState
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.CurrencyFormatter

internal val AVAILABLE_CURRENCIES: List<String> = CurrencyFormatter.AVAILABLE_CURRENCIES
internal val STANDARD_PACK_SIZES: List<Int> = PackSettingsFormState.STANDARD_PACK_SIZES
internal const val MAX_PACK_PRICE_INPUT: Float = PackSettingsFormState.MAX_PACK_PRICE_INPUT
internal const val MAX_CUSTOM_PACK_SIZE: Int = PackSettingsFormState.MAX_CUSTOM_PACK_SIZE

internal fun sanitizePriceInput(raw: String): String =
    PackSettingsFormState.sanitizePriceInput(raw)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackSettingsBottomSheet(
    packPrice: Float,
    packSize: Int,
    currency: String,
    dailyLimit: Int = 0,
    onUpdatePackDetails: (Float, Int, String) -> Unit,
    onDismissRequest: () -> Unit,
    vibrationEnabled: Boolean = true,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val locale = LocalLocale.current.platformLocale

    val formState = rememberPackSettingsFormState(
        packPrice = packPrice,
        packSize = packSize,
        currency = currency,
    )
    val costBreakdown = formState.costBreakdown(dailyLimit)
    val currencySymbol = formState.currentCurrencySymbol
    val savedStr = stringResource(R.string.pack_settings_saved)

    AppBottomSheet(
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            PackSettingsHeader()

            PackCostSummarySection(
                breakdown = costBreakdown,
                dailyLimit = dailyLimit,
                currencySymbol = currencySymbol,
                locale = locale,
            )

            PackPriceInputField(
                priceInput = formState.priceInput,
                currencySymbol = currencySymbol,
                isCustomSize = formState.isCustomSize,
                isPriceValid = formState.isPriceValid,
                onPriceInputChange = formState::onPriceInputChange,
                onClearPrice = formState::clearPriceInput,
                onDone = { focusManager.clearFocus() },
            )

            PackSizeSelectorSection(
                isCustomSize = formState.isCustomSize,
                selectedSizeOption = formState.selectedSizeOption,
                customSizeInput = formState.customSizeInput,
                isSizeValid = formState.isSizeValid,
                vibrationEnabled = vibrationEnabled,
                onSizeOptionSelect = formState::onPackSizeOptionSelect,
                onCustomSizeInputChange = formState::onCustomSizeInputChange,
                onDone = { focusManager.clearFocus() },
            )

            CurrencySelectorSection(
                selectedCurrency = formState.selectedCurrency,
                vibrationEnabled = vibrationEnabled,
                haptic = haptic,
                onCurrencySelect = formState::onCurrencySelect,
            )

            Spacer(modifier = Modifier.height(Spacing.xs))

            Button(
                onClick = {
                    formState.buildSavePayload()?.let { payload ->
                        onUpdatePackDetails(payload.price, payload.packSize, payload.currency)
                        Toast.makeText(context, savedStr, Toast.LENGTH_SHORT).show()
                        onDismissRequest()
                    }
                },
                enabled = formState.canSave,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Text(text = stringResource(R.string.pack_save_button))
            }
        }
    }
}
