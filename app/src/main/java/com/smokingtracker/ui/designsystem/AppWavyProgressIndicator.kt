package com.smokingtracker.ui.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing

object AppWavyProgressIndicatorDefaults {
    const val TrackAlpha: Float = 0.18f

    fun trackColor(color: Color): Color = color.copy(alpha = TrackAlpha)
}

/**
 * Standardized Material 3 Expressive linear wavy progress indicator.
 *
 * Keeps M3 defaults intact:
 * - container height `10.dp` (do not override via `Modifier.height`, which compresses wave amplitude);
 * - `amplitude = WavyProgressIndicatorDefaults.indicatorAmplitude` (flat at <= 10% and >= 95%, avoiding idle redraws at 0% and calming completed bars);
 * - `waveSpeed = WavyProgressIndicatorDefaults.LinearDeterminateWavelength` (`40.dp/s`);
 * - `stopSize` default dot for track-end contrast.
 *
 * Clamps [progress] into `0f..1f` inside the draw lambda so spring overshoot from `slowSpatialSpec()` stays safe.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppLinearWavyProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = AppWavyProgressIndicatorDefaults.trackColor(color),
) {
    LinearWavyProgressIndicator(
        progress = { progress().coerceIn(0f, 1f) },
        modifier = modifier,
        color = color,
        trackColor = trackColor,
    )
}

@PreviewLightDark
@Composable
private fun AppLinearWavyProgressIndicatorEmptyPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            AppLinearWavyProgressIndicator(
                progress = { 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun AppLinearWavyProgressIndicatorBelowThresholdPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            AppLinearWavyProgressIndicator(
                progress = { 0.07f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun AppLinearWavyProgressIndicatorWavyPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            AppLinearWavyProgressIndicator(
                progress = { 0.55f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun AppLinearWavyProgressIndicatorCompletePreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            AppLinearWavyProgressIndicator(
                progress = { 1f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun AppLinearWavyProgressIndicatorAccentsPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                AppLinearWavyProgressIndicator(
                    progress = { 0.62f },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.secondary,
                )
                AppLinearWavyProgressIndicator(
                    progress = { 0.42f },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.tertiary,
                )
                AppLinearWavyProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
