package com.smokingtracker.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing

internal val AVAILABLE_CURRENCIES: List<String> = com.smokingtracker.util.CurrencyFormatter.AVAILABLE_CURRENCIES

// Worldwide regulatory & retail standards: 20 is the legal minimum/only count across EU/US/RU/UK/CIS;
// 25 ("Big Pack" / King Size) and 30 ("Maxi / XXL Pack") are the main larger formats in EU/CA/AU.
internal val STANDARD_PACK_SIZES = listOf(20, 25, 30)
internal const val MAX_PACK_PRICE_INPUT = 1_000_000f
internal const val MAX_CUSTOM_PACK_SIZE = 1000

internal fun sanitizePriceInput(raw: String): String {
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PackSettingsBottomSheet(
    packPrice: Float,
    packSize: Int,
    currency: String,
    dailyLimit: Int = 0,
    onUpdatePackDetails: (Float, Int, String) -> Unit,
    onDismissRequest: () -> Unit,
    vibrationEnabled: Boolean = true
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val locale = LocalLocale.current.platformLocale

    val initialPriceStr = remember(packPrice) {
        if (packPrice > 0f && packPrice.isFinite()) {
            if (packPrice % 1f == 0f) packPrice.toInt().toString() else packPrice.toString()
        } else ""
    }

    var priceInput by rememberSaveable { mutableStateOf(initialPriceStr) }
    var selectedCurrency by rememberSaveable { mutableStateOf(currency) }

    var isCustomSize by rememberSaveable { mutableStateOf(packSize !in STANDARD_PACK_SIZES) }
    var selectedStandardSize by rememberSaveable { mutableIntStateOf(if (packSize in STANDARD_PACK_SIZES) packSize else 20) }
    var customSizeInput by rememberSaveable { mutableStateOf(if (packSize !in STANDARD_PACK_SIZES) packSize.toString() else "") }

    val parsedPrice = priceInput.toFloatOrNull()
    val priceVal = if (parsedPrice != null && parsedPrice.isFinite()) parsedPrice else 0f
    val currentSizeVal = if (isCustomSize) {
        customSizeInput.toIntOrNull() ?: 0
    } else {
        selectedStandardSize
    }

    val priceValid = priceInput.isEmpty() || (parsedPrice != null && parsedPrice.isFinite() && parsedPrice in 0f..MAX_PACK_PRICE_INPUT)
    val sizeValid = currentSizeVal in 1..MAX_CUSTOM_PACK_SIZE

    val pricePerCig = if (sizeValid && priceVal > 0f) priceVal / currentSizeVal else 0f
    val dailyCost = if (dailyLimit > 0) pricePerCig * dailyLimit else 0f
    val monthlyCost = dailyCost * 30f

    val currentCurrencySymbol = remember(selectedCurrency) {
        currencySymbol(selectedCurrency)
    }

    val savedStr = stringResource(R.string.pack_settings_saved)
    val customSizeLabel = stringResource(R.string.pack_size_custom)
    val packSizeOptions = remember { STANDARD_PACK_SIZES.map<Int, Int?> { it } + null }
    val motion = MaterialTheme.motionScheme

    AppBottomSheet(
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_pack_params),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.pack_settings_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val showBreakdown = priceVal > 0f && sizeValid
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = ListItemDefaults.segmentedShapes(
                        index = 0,
                        count = if (showBreakdown) 2 else 1
                    ).shape,
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    if (showBreakdown) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.lg),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.pack_cost_summary_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val formattedPricePerCig = com.smokingtracker.util.CurrencyFormatter.formatMoney(
                                amount = pricePerCig,
                                symbol = currentCurrencySymbol,
                                locale = locale,
                                decimals = 2,
                            )
                            Text(
                                text = stringResource(
                                    R.string.pack_price_per_piece_format,
                                    formattedPricePerCig,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            Text(
                                text = stringResource(R.string.pack_cost_summary_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.settings_tap_configure),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (showBreakdown) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = ListItemDefaults.segmentedShapes(index = 1, count = 2).shape,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = if (dailyLimit > 0) {
                                val formattedDayCost = com.smokingtracker.util.CurrencyFormatter.formatMoney(
                                    amount = dailyCost,
                                    symbol = currentCurrencySymbol,
                                    locale = locale,
                                    decimals = 1,
                                )
                                val formattedMonthCost = com.smokingtracker.util.CurrencyFormatter.formatMoney(
                                    amount = monthlyCost,
                                    symbol = currentCurrencySymbol,
                                    locale = locale,
                                    decimals = 0,
                                )
                                stringResource(
                                    R.string.pack_daily_monthly_cost,
                                    dailyLimit,
                                    formattedDayCost,
                                    formattedMonthCost,
                                )
                            } else {
                                val formattedPerCig = com.smokingtracker.util.CurrencyFormatter.formatMoney(
                                    amount = pricePerCig,
                                    symbol = currentCurrencySymbol,
                                    locale = locale,
                                    decimals = 2,
                                )
                                stringResource(
                                    R.string.pack_per_cigarette_cost,
                                    formattedPerCig,
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.lg)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = priceInput,
                onValueChange = { input ->
                    priceInput = sanitizePriceInput(input)
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = if (isCustomSize) ImeAction.Next else ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.settings_pack_price)) },
                leadingIcon = {
                    Text(
                        text = currentCurrencySymbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = Spacing.md, end = Spacing.xs)
                    )
                },
                trailingIcon = {
                    if (priceInput.isNotEmpty()) {
                        IconButton(onClick = { priceInput = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.btn_clear), modifier = Modifier.size(18.dp))
                        }
                    }
                },
                shape = MaterialTheme.shapes.large,
                singleLine = true,
                isError = !priceValid,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                supportingText = if (!priceValid) {
                    { Text(stringResource(R.string.error_invalid_price)) }
                } else null
            )

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = stringResource(R.string.pack_size_presets),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = Spacing.xs)
                )

                SegmentedSelector(
                    options = packSizeOptions,
                    selected = if (isCustomSize) null else selectedStandardSize,
                    onSelect = { size ->
                        if (size == null) {
                            isCustomSize = true
                        } else {
                            isCustomSize = false
                            selectedStandardSize = size
                        }
                    },
                    label = { it?.toString() ?: customSizeLabel },
                    itemWeight = { if (it == null) 1.5f else 1f },
                    vibrationEnabled = vibrationEnabled,
                )

                AnimatedVisibility(
                    visible = isCustomSize,
                    enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) + fadeIn(animationSpec = motion.defaultEffectsSpec()),
                    exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) + fadeOut(animationSpec = motion.fastEffectsSpec())
                ) {
                    OutlinedTextField(
                        value = customSizeInput,
                        onValueChange = { customSizeInput = it.filter { c -> c.isDigit() }.take(4) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        ),
                        modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs),
                        label = { Text(stringResource(R.string.settings_pack_size)) },
                        leadingIcon = {
                            Icon(Icons.Filled.Numbers, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        },
                        shape = MaterialTheme.shapes.large,
                        singleLine = true,
                        isError = !sizeValid,
                        supportingText = if (!sizeValid) {
                            { Text(stringResource(R.string.error_invalid_pack_size)) }
                        } else {
                            null
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = stringResource(R.string.settings_currency),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = Spacing.xs)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(AVAILABLE_CURRENCIES, key = { _, code -> code }) { index, code ->
                        val isSelected = selectedCurrency == code
                        val symbol = currencySymbol(code)
                        ToggleButton(
                            checked = isSelected,
                            onCheckedChange = {
                                if (!isSelected) {
                                    HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                                    selectedCurrency = code
                                }
                            },
                            shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                AVAILABLE_CURRENCIES.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            colors = ToggleButtonDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            ),
                            modifier = Modifier.semantics { role = Role.RadioButton }
                        ) {
                            Text(
                                text = "$symbol $code",
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(Spacing.xs))

            Button(
                onClick = {
                    val price = priceInput.toFloatOrNull() ?: 0.0f
                    val size = if (currentSizeVal > 0) currentSizeVal else 20
                    onUpdatePackDetails(price, size, selectedCurrency)
                    Toast.makeText(context, savedStr, Toast.LENGTH_SHORT).show()
                    onDismissRequest()
                },
                enabled = priceValid && sizeValid,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(text = stringResource(R.string.pack_save_button))
            }
        }
    }
}
