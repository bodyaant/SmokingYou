package com.smokingtracker.ui.graph.triggers

import androidx.compose.animation.core.Animatable
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.smokingtracker.ui.designsystem.AppLinearWavyProgressIndicator
import com.smokingtracker.ui.designsystem.AppWavyProgressIndicatorDefaults

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AnimatedTriggerProgressBar(
    targetProgress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = AppWavyProgressIndicatorDefaults.trackColor(color)
) {
    val animProgress = remember { Animatable(0f) }
    val motion = MaterialTheme.motionScheme

    LaunchedEffect(targetProgress) {
        if (targetProgress > 0f) {
            animProgress.animateTo(
                targetValue = targetProgress,
                animationSpec = motion.slowSpatialSpec()
            )
        } else {
            animProgress.snapTo(0f)
        }
    }

    AppLinearWavyProgressIndicator(
        progress = { animProgress.value },
        modifier = modifier,
        color = color,
        trackColor = trackColor,
    )
}
