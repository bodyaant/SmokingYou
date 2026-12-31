package com.smokingtracker.ui.registration.steps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.smokingtracker.R
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.ui.AVAILABLE_CURRENCIES
import com.smokingtracker.ui.STANDARD_PACK_SIZES
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.registration.OnboardingGoal
import com.smokingtracker.ui.registration.RegistrationFormState
import com.smokingtracker.ui.registration.components.PastHabitBaselineControls
import com.smokingtracker.ui.sanitizePriceInput
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.CurrencyFormatter
import java.util.Locale

@Composable
internal fun PackAndCurrencyStep(
    defaultCurrency: String,
    state: RegistrationFormState,
    onUpdate: ((RegistrationFormState) -> RegistrationFormState) -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val currencySymbol = currencySymbol(state.selectedCurrency)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = stringResource(R.string.onboarding_pack_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.pack_settings_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        CurrencySelectorRow(
            defaultCurrency = defaultCurrency,
            selectedCurrency = state.selectedCurrency,
            onCurrencySelected = { code -> onUpdate { it.copy(selectedCurrency = code) } },
        )

        PackPriceField(
            packPriceText = state.packPriceText,
            currencySymbol = currencySymbol,
            priceValid = state.isPriceValid,
            isCustomPackSize = state.isCustomPackSize,
            onPackPriceChange = { value -> onUpdate { it.copy(packPriceText = value) } },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xl),
        )

        PackSizeSelectorSection(
            isCustomPackSize = state.isCustomPackSize,
            selectedPackSize = state.selectedPackSize,
            customPackSizeText = state.customPackSizeText,
            sizeValid = state.isPackSizeValid,
            onSelectStandardPackSize = { size ->
                onUpdate { it.copy(isCustomPackSize = false, selectedPackSize = size) }
            },
            onSelectCustomPackSize = { onUpdate { it.copy(isCustomPackSize = true) } },
            onCustomPackSizeChange = { text -> onUpdate { it.copy(customPackSizeText = text) } },
            modifier = Modifier.padding(horizontal = Spacing.xl),
        )

        PackCostPreviewCard(
            cleanPrice = state.cleanPackPrice,
            effectivePackSize = state.effectivePackSize,
            priceValid = state.isPriceValid,
            sizeValid = state.isPackSizeValid,
            currencySymbol = currencySymbol,
            estimatedDailyCigs = state.estimatedDailyCigs,
            isSmokeFreeGoal = state.selectedGoal == OnboardingGoal.ALREADY_SMOKE_FREE,
            modifier = Modifier.padding(horizontal = Spacing.xl),
        )

        if (state.selectedGoal == OnboardingGoal.TRACK_ONLY) {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                SettingsSwitchRow(
                    title = stringResource(R.string.onboarding_track_baseline_toggle),
                    supporting = stringResource(R.string.onboarding_track_setup_subtitle),
                    checked = state.trackIncludeBaseline,
                    onCheckedChange = { enabled -> onUpdate { it.copy(trackIncludeBaseline = enabled) } },
                    index = 0,
                    count = 1,
                )

                AnimatedVisibility(
                    visible = state.trackIncludeBaseline,
                    enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                    exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                ) {
                    PastHabitBaselineControls(
                        dailyAvg = state.trackBaselineAvg,
                        onDailyAvgChange = { avg ->
                            onUpdate { it.copy(trackBaselineAvg = avg, trackBaselineAvgEdited = true) }
                        },
                        yearsSmoked = state.trackBaselineYears,
                        onYearsSmokedChange = { years -> onUpdate { it.copy(trackBaselineYears = years) } },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CurrencySelectorRow(
    defaultCurrency: String,
    selectedCurrency: String,
    onCurrencySelected: (String) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val orderedCurrencies = remember(defaultCurrency) {
        (listOf(defaultCurrency).filter { it in AVAILABLE_CURRENCIES } + AVAILABLE_CURRENCIES).distinct()
    }
    val currencyListState = rememberLazyListState()

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            text = stringResource(R.string.settings_currency),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.xl),
        )

        LazyRow(
            state = currencyListState,
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            contentPadding = PaddingValues(horizontal = Spacing.xl),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(orderedCurrencies, key = { _, code -> code }) { index, code ->
                val isSelected = code == selectedCurrency
                val symbol = currencySymbol(code)
                ToggleButton(
                    checked = isSelected,
                    onCheckedChange = {
                        if (!isSelected) {
                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                            onCurrencySelected(code)
                        }
                    },
                    shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        orderedCurrencies.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    colors = ToggleButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
                    modifier = Modifier.semantics { role = Role.RadioButton },
                ) {
                    Text(
                        text = "$symbol $code",
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun PackPriceField(
    packPriceText: String,
    currencySymbol: String,
    priceValid: Boolean,
    isCustomPackSize: Boolean,
    onPackPriceChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = packPriceText,
        onValueChange = { raw -> onPackPriceChange(sanitizePriceInput(raw)) },
        label = { Text(stringResource(R.string.settings_pack_price)) },
        placeholder = { Text(stringResource(R.string.onboarding_pack_price_placeholder)) },
        leadingIcon = {
            Text(
                text = currencySymbol,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = Spacing.md, end = Spacing.xs),
            )
        },
        trailingIcon = {
            if (packPriceText.isNotEmpty()) {
                IconButton(onClick = { onPackPriceChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = stringResource(R.string.btn_clear),
                    )
                }
            }
        },
        shape = MaterialTheme.shapes.large,
        singleLine = true,
        isError = !priceValid,
        supportingText = if (!priceValid) {
            { Text(stringResource(R.string.error_invalid_price)) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = if (isCustomPackSize) ImeAction.Next else ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        modifier = modifier,
    )
}

@Composable
private fun PackSizeSelectorSection(
    isCustomPackSize: Boolean,
    selectedPackSize: Int,
    customPackSizeText: String,
    sizeValid: Boolean,
    onSelectStandardPackSize: (Int) -> Unit,
    onSelectCustomPackSize: () -> Unit,
    onCustomPackSizeChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val motion = MaterialTheme.motionScheme
    val customSizeLabel = stringResource(R.string.pack_size_custom)
    val packSizeOptions = remember { STANDARD_PACK_SIZES.map<Int, Int?> { it } + null }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(
            text = stringResource(R.string.settings_pack_size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SegmentedSelector(
            options = packSizeOptions,
            selected = if (isCustomPackSize) null else selectedPackSize,
            onSelect = { size ->
                if (size == null) {
                    onSelectCustomPackSize()
                } else {
                    onSelectStandardPackSize(size)
                }
            },
            label = { it?.toString() ?: customSizeLabel },
            itemWeight = { if (it == null) 1.4f else 1f },
        )

        AnimatedVisibility(
            visible = isCustomPackSize,
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            OutlinedTextField(
                value = customPackSizeText,
                onValueChange = { raw ->
                    onCustomPackSizeChange(raw.filter { it.isDigit() }.take(4))
                },
                label = { Text(stringResource(R.string.settings_pack_size)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Numbers,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                shape = MaterialTheme.shapes.large,
                singleLine = true,
                isError = !sizeValid,
                supportingText = if (!sizeValid) {
                    { Text(stringResource(R.string.error_invalid_pack_size)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.xs),
            )
        }
    }
}

@Composable
private fun PackCostPreviewCard(
    cleanPrice: Float?,
    effectivePackSize: Int?,
    priceValid: Boolean,
    sizeValid: Boolean,
    currencySymbol: String,
    estimatedDailyCigs: Int?,
    isSmokeFreeGoal: Boolean,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme
    val showPricePreview = cleanPrice != null && effectivePackSize != null && priceValid && sizeValid
    var lastValidPrice by remember { mutableStateOf<Float?>(null) }
    var lastValidSize by remember { mutableIntStateOf(UserPreferences.DEFAULT_PACK_SIZE) }
    if (priceValid && sizeValid && cleanPrice != null && effectivePackSize != null) {
        SideEffect {
            lastValidPrice = cleanPrice
            lastValidSize = effectivePackSize
        }
    }

    AnimatedVisibility(
        visible = showPricePreview,
        enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
        exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        modifier = modifier,
    ) {
        val price = cleanPrice ?: lastValidPrice ?: 0f
        val size = (effectivePackSize ?: lastValidSize).coerceAtLeast(1)
        val perCig = price / size
        val perCigText = formatMoneyCompact(perCig, currencySymbol, locale, allowDecimals = true)
        val monthlyText = estimatedDailyCigs?.let { daily ->
            formatMoneyCompact(perCig * daily * 30f, currencySymbol, locale, allowDecimals = false)
        }

        Surface(
            shape = MaterialTheme.shapes.largeIncreased,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_pack_preview_per_cig, perCigText),
                    style = MaterialTheme.typography.titleSmall,
                )
                if (monthlyText != null) {
                    Text(
                        text = stringResource(
                            if (isSmokeFreeGoal) {
                                R.string.onboarding_pack_preview_saved_monthly
                            } else {
                                R.string.onboarding_pack_preview_monthly
                            },
                            monthlyText,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

private fun formatMoneyCompact(
    amount: Float,
    symbol: String,
    locale: Locale,
    allowDecimals: Boolean,
): String = CurrencyFormatter.formatMoney(
    amount = amount,
    symbol = symbol,
    locale = locale,
    decimals = if (allowDecimals) 2 else 0,
    grouping = true,
    trimZeroDecimals = allowDecimals,
)
