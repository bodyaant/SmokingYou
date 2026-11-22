package com.smokingtracker.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Press-scale feedback for clickable cards and tiles only; buttons and chips use native feedback. */
@Stable
class BouncyPressState(
    val scale: State<Float>,
    private val onBounce: () -> Unit = {}
) {
    fun bounce() {
        onBounce()
    }
}

fun Modifier.bouncyPress(state: BouncyPressState): Modifier = this.graphicsLayer {
    scaleX = state.scale.value
    scaleY = state.scale.value
}

private class BouncyPressTracker {
    var isCurrentlyPressed = false
    var compressJob: Job? = null
    var releaseJob: Job? = null
}

// Keeps a quick tap visible: the card stays compressed at least this long before releasing.
private const val MIN_HOLD_MS = 35L

@Composable
fun rememberBouncyPress(
    interactionSource: MutableInteractionSource,
    targetScale: Float = 0.95f
): BouncyPressState {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val tracker = remember { BouncyPressTracker() }
    val motion = MaterialTheme.motionScheme
    val compressSpec = motion.fastSpatialSpec<Float>()
    val releaseSpec = motion.defaultSpatialSpec<Float>()

    val onBounce: () -> Unit = remember(tracker, targetScale, compressSpec, releaseSpec) {
        {
            val isBusy = tracker.isCurrentlyPressed || tracker.releaseJob?.isActive == true
            if (!isBusy) {
                tracker.compressJob?.cancel()
                tracker.releaseJob?.cancel()
                tracker.releaseJob = scope.launch {
                    scale.animateTo(targetScale, compressSpec)
                    delay(MIN_HOLD_MS)
                    scale.animateTo(1f, releaseSpec)
                }
            }
        }
    }

    LaunchedEffect(interactionSource, targetScale, compressSpec, releaseSpec) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    tracker.releaseJob?.cancel()
                    tracker.isCurrentlyPressed = true
                    tracker.compressJob?.cancel()
                    tracker.compressJob = launch { scale.animateTo(targetScale, compressSpec) }
                }
                is PressInteraction.Release -> {
                    tracker.isCurrentlyPressed = false
                    tracker.releaseJob?.cancel()
                    tracker.releaseJob = launch {
                        tracker.compressJob?.join()
                        delay(MIN_HOLD_MS)
                        scale.animateTo(1f, releaseSpec)
                    }
                }
                is PressInteraction.Cancel -> {
                    tracker.isCurrentlyPressed = false
                    tracker.compressJob?.cancel()
                    tracker.releaseJob?.cancel()
                    tracker.releaseJob = launch { scale.animateTo(1f, compressSpec) }
                }
            }
        }
    }

    return remember(scale, onBounce) {
        BouncyPressState(scale.asState(), onBounce)
    }
}
