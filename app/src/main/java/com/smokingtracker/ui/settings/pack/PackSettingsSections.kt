package com.smokingtracker.ui.settings.pack

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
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
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.CurrencyFormatter
import java.util.Locale

@Composable
internal fun PackSettingsHeader(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        modifier = modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(46.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_pack_params),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.pack_settings_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun PackCostSummarySection(
    breakdown: PackCostBreakdown,
    dailyLimit: Int,
    currencySymbol: String,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val showBreakdown = breakdown.showBreakdown
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ListItemDefaults.segmentedShapes(
                index = 0,
                count = if (showBreakdown) 2 else 1,
            ).shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            if (showBreakdown) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.pack_cost_summary_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    val formattedPricePerCig = CurrencyFormatter.formatMoney(
                        amount = breakdown.pricePerCigarette,
                        symbol = currencySymbol,
                        locale = locale,
                        decimals = 2,
                    )
                    Text(
                        text = stringResource(
                            R.string.pack_price_per_piece_format,
                            formattedPricePerCig,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(
                        text = stringResource(R.string.pack_cost_summary_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.settings_tap_configure),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (showBreakdown) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = ListItemDefaults.segmentedShapes(index = 1, count = 2).shape,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Text(
                    text = if (dailyLimit > 0) {
                        val formattedDayCost = CurrencyFormatter.formatMoney(
                            amount = breakdown.dailyCost,
                            symbol = currencySymbol,
                            locale = locale,
                            decimals = 1,
                        )
                        val formattedMonthCost = CurrencyFormatter.formatMoney(
                            amount = breakdown.monthlyCost,
                            symbol = currencySymbol,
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
                        val formattedPerCig = CurrencyFormatter.formatMoney(
                            amount = breakdown.pricePerCigarette,
                            symbol = currencySymbol,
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
                        .padding(Spacing.lg),
                )
            }
        }
    }
}

@Composable
internal fun PackPriceInputField(
    priceInput: String,
    currencySymbol: String,
    isCustomSize: Boolean,
    isPriceValid: Boolean,
    onPriceInputChange: (String) -> Unit,
    onClearPrice: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = priceInput,
        onValueChange = onPriceInputChange,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = if (isCustomSize) ImeAction.Next else ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(
            onDone = { onDone() },
        ),
        modifier = modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.settings_pack_price)) },
        leadingIcon = {
            Text(
                text = currencySymbol,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = Spacing.md, end = Spacing.xs),
            )
        },
        trailingIcon = {
            if (priceInput.isNotEmpty()) {
                IconButton(onClick = onClearPrice) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = stringResource(R.string.btn_clear),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        shape = MaterialTheme.shapes.large,
        singleLine = true,
        isError = !isPriceValid,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        supportingText = if (!isPriceValid) {
            { Text(stringResource(R.string.error_invalid_price)) }
        } else {
            null
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PackSizeSelectorSection(
    isCustomSize: Boolean,
    selectedSizeOption: Int?,
    customSizeInput: String,
    isSizeValid: Boolean,
    vibrationEnabled: Boolean,
    onSizeOptionSelect: (Int?) -> Unit,
    onCustomSizeInputChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val customSizeLabel = stringResource(R.string.pack_size_custom)
    val motion = MaterialTheme.motionScheme

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(
            text = stringResource(R.string.pack_size_presets),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Spacing.xs),
        )

        SegmentedSelector(
            options = PackSettingsFormState.PACK_SIZE_OPTIONS,
            selected = selectedSizeOption,
            onSelect = onSizeOptionSelect,
            label = { it?.toString() ?: customSizeLabel },
            itemWeight = { if (it == null) 1.5f else 1f },
            vibrationEnabled = vibrationEnabled,
        )

        AnimatedVisibility(
            visible = isCustomSize,
            enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) +
                fadeIn(animationSpec = motion.defaultEffectsSpec()),
            exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) +
                fadeOut(animationSpec = motion.fastEffectsSpec()),
        ) {
            OutlinedTextField(
                value = customSizeInput,
                onValueChange = onCustomSizeInputChange,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onDone() },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.xs),
                label = { Text(stringResource(R.string.settings_pack_size)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Numbers,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                },
                shape = MaterialTheme.shapes.large,
                singleLine = true,
                isError = !isSizeValid,
                supportingText = if (!isSizeValid) {
                    { Text(stringResource(R.string.error_invalid_pack_size)) }
                } else {
                    null
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CurrencySelectorSection(
    selectedCurrency: String,
    vibrationEnabled: Boolean,
    haptic: HapticFeedback,
    onCurrencySelect: (String) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val currencies = CurrencyFormatter.AVAILABLE_CURRENCIES

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(
            text = stringResource(R.string.settings_currency),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Spacing.xs),
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(currencies, key = { _, code -> code }) { index, code ->
                val isSelected = selectedCurrency == code
                ToggleButton(
                    checked = isSelected,
                    onCheckedChange = {
                        if (onCurrencySelect(code)) {
                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                        }
                    },
                    shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        currencies.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    colors = ToggleButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
                    modifier = Modifier.semantics { role = Role.RadioButton },
                ) {
                    Text(
                        text = PackSettingsFormState.formatCurrencyChipLabel(code),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
