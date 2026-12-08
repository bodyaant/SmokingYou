package com.smokingtracker.ui.components.statistics.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackYearsBottomSheet(
    packYears: Float,
    riskLevel: StatisticsManager.PackYearsRiskLevel,
    onDismissRequest: () -> Unit
) {
    val (riskColor, riskContainer, riskOnContainer) = when (riskLevel) {
        StatisticsManager.PackYearsRiskLevel.LOW -> Triple(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        StatisticsManager.PackYearsRiskLevel.MODERATE -> Triple(
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        StatisticsManager.PackYearsRiskLevel.HIGH -> Triple(
            MaterialTheme.colorScheme.error,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
    }
    val (riskTitleRes, riskDescRes) = when (riskLevel) {
        StatisticsManager.PackYearsRiskLevel.LOW -> R.string.baseline_risk_low to R.string.baseline_risk_low_desc
        StatisticsManager.PackYearsRiskLevel.MODERATE -> R.string.baseline_risk_moderate to R.string.baseline_risk_moderate_desc
        StatisticsManager.PackYearsRiskLevel.HIGH -> R.string.baseline_risk_high to R.string.baseline_risk_high_desc
    }

    AppBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.stats_sheet_pack_years_title)
    ) {
        val locale = LocalLocale.current.platformLocale
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            Surface(
                shape = MaterialTheme.shapes.largeIncreased,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    Text(
                        text = String.format(locale, "%.1f", packYears),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
                        color = riskColor
                    )
                    Surface(
                        shape = CircleShape,
                        color = riskContainer
                    ) {
                        Text(
                            text = stringResource(riskTitleRes),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = riskOnContainer,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    text = stringResource(R.string.stats_sheet_pack_years_calc_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.stats_sheet_pack_years_calc_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SheetHint(stringResource(riskDescRes))

            SheetHint(stringResource(R.string.medical_disclaimer_short_hint))
        }
    }
}
