package com.smokingtracker.ui

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.domain.statistics.TaperingPlan
import com.smokingtracker.ui.components.charts.rememberChartColorPalette
import com.smokingtracker.ui.tapering.TaperingChartCanvas
import com.smokingtracker.ui.tapering.TaperingChartHeader
import com.smokingtracker.ui.tapering.TaperingChartProjection
import com.smokingtracker.ui.tapering.TaperingChartSummaryCard
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TaperingChartPreview(
    plan: TaperingPlan,
    modifier: Modifier = Modifier,
    packPrice: Float = 0f,
    packSize: Int = 20,
    currencySymbol: String = "",
    vibrationEnabled: Boolean = LocalVibrationEnabled.current,
) {
    val palette = rememberChartColorPalette()
    val cardContainerColor = MaterialTheme.colorScheme.surfaceContainer

    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(plan.initialLimit, plan.intervalDays) {
        selectedIndex = null
    }

    val drawProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        drawProgress.animateTo(
            targetValue = 1f,
            // custom: chart line draw-in
            animationSpec = tween(650, easing = FastOutSlowInEasing),
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ListItemDefaults.segmentedShapes(index = 0, count = 2).shape,
            color = cardContainerColor,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                TaperingChartHeader(
                    plan = plan,
                    selectedIndex = selectedIndex,
                    palette = palette,
                )

                if (TaperingChartProjection.canRenderChart(plan)) {
                    TaperingChartCanvas(
                        plan = plan,
                        selectedIndex = selectedIndex,
                        onSelectIndex = { selectedIndex = it },
                        drawProgressProvider = { drawProgress.value },
                        palette = palette,
                        cardContainerColor = cardContainerColor,
                        vibrationEnabled = vibrationEnabled,
                    )
                }
            }
        }

        TaperingChartSummaryCard(
            plan = plan,
            packPrice = packPrice,
            packSize = packSize,
            currencySymbol = currencySymbol,
            palette = palette,
            containerColor = cardContainerColor,
        )
    }
}

@PreviewLightDark
@Composable
private fun TaperingChartWithSavingsPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            val plan = TaperingCalculator.calculatePlan(
                initialLimit = 15,
                intervalDays = 7,
                locale = Locale.US,
                fromDate = LocalDate.of(2026, 5, 1),
            )
            TaperingChartPreview(
                plan = plan,
                packPrice = 200f,
                packSize = 20,
                currencySymbol = "₽",
                vibrationEnabled = false,
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun TaperingChartNoPackPricePreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            val plan = TaperingCalculator.calculatePlan(
                initialLimit = 20,
                intervalDays = 10,
                locale = Locale.US,
                fromDate = LocalDate.of(2026, 5, 1),
            )
            TaperingChartPreview(
                plan = plan,
                vibrationEnabled = false,
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}

@Preview(name = "Compact Large Font", widthDp = 320, fontScale = 1.3f, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TaperingChartCompactLargeFontPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            val plan = TaperingCalculator.calculatePlan(
                initialLimit = 12,
                intervalDays = 7,
                locale = Locale.US,
                fromDate = LocalDate.of(2026, 5, 1),
            )
            TaperingChartPreview(
                plan = plan,
                packPrice = 250f,
                packSize = 20,
                currencySymbol = "₽",
                vibrationEnabled = false,
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}
