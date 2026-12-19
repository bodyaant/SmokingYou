package com.smokingtracker.ui.statistics.dialogs

import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import com.smokingtracker.ui.designsystem.AppAlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.theme.Spacing
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SavingsGoalDialog(
    savingsGoalTitle: String = "",
    savingsGoalAmount: Float = 0f,
    currencySymbol: String = "",
    currentSaved: Float = 0f,
    onSaveGoal: (title: String, amount: Float) -> Unit,
    onDismissRequest: () -> Unit
) {
    var goalName by rememberSaveable(savingsGoalTitle) { mutableStateOf(savingsGoalTitle) }
    var goalAmountStr by rememberSaveable(savingsGoalAmount) {
        mutableStateOf(
            when {
                savingsGoalAmount <= 0f -> ""
                savingsGoalAmount % 1f == 0f -> String.format(Locale.US, "%.0f", savingsGoalAmount)
                else -> String.format(Locale.US, "%.2f", savingsGoalAmount)
            }
        )
    }

    val hasGoal = savingsGoalAmount > 0f && savingsGoalTitle.isNotBlank()
    val goalProgress = if (savingsGoalAmount > 0f) (currentSaved / savingsGoalAmount).coerceIn(0f, 1f) else 0f
    val goalPercent = (goalProgress * 100f).roundToInt()

    val parsedAmount = goalAmountStr.replace(',', '.').toFloatOrNull() ?: 0f
    val isGoalValid = goalName.isNotBlank() && parsedAmount.isFinite() && parsedAmount > 0f

    AppAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.stats_financial_goal_title),
        confirmText = stringResource(R.string.stats_save_goal),
        onConfirm = {
            if (isGoalValid) {
                onSaveGoal(goalName.trim(), parsedAmount)
                onDismissRequest()
            }
        },
        icon = Icons.Filled.Flag,
        confirmEnabled = isGoalValid,
        neutralText = if (hasGoal) stringResource(R.string.stats_clear_goal) else null,
        onNeutral = {
            onSaveGoal("", 0f)
            onDismissRequest()
        },
    ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                if (hasGoal) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = savingsGoalTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.stats_goal_progress, goalPercent),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        LinearWavyProgressIndicator(
                            progress = { goalProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                }

                OutlinedTextField(
                    value = goalName,
                    onValueChange = { if (it.length <= 60) goalName = it },
                    label = { Text(stringResource(R.string.stats_goal_name_label)) },
                    placeholder = { Text(stringResource(R.string.stats_goal_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = goalAmountStr,
                    onValueChange = { input ->
                        val normalized = input.replace(',', '.')
                        if (normalized.length <= 10 && normalized.count { it == '.' } <= 1 && normalized.all { it.isDigit() || it == '.' }) {
                            goalAmountStr = input
                        }
                    },
                    label = { Text(stringResource(R.string.stats_goal_amount_label)) },
                    trailingIcon = {
                        if (currencySymbol.isNotBlank()) {
                            Text(
                                text = currencySymbol,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(end = Spacing.md)
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
    }
}
