package com.smokingtracker.ui.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene

internal const val MetadataTopLevelKey = "smoking_you_top_level"
internal val TopLevelEntryMetadata = mapOf<String, Any>(MetadataTopLevelKey to true)

internal fun Scene<NavKey>.isTopLevelScene(): Boolean =
    entries.lastOrNull()?.metadata?.get(MetadataTopLevelKey) == true

@Composable
internal fun rememberPredictiveExitSpec(): FiniteAnimationSpec<IntOffset> =
    // custom: critical damping (dampingRatio = 1f) so predictive-back exit never bounces back.
    remember {
        spring<IntOffset>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 800f,
        )
    }

internal fun fadeThroughTransform(motion: MotionScheme): ContentTransform =
    (fadeIn(motion.defaultEffectsSpec()) +
        scaleIn(initialScale = 0.94f, animationSpec = motion.defaultSpatialSpec())) togetherWith
        fadeOut(motion.fastEffectsSpec())

internal fun sharedAxisXForward(
    motion: MotionScheme,
    layoutDirection: LayoutDirection,
): ContentTransform {
    val dir = if (layoutDirection == LayoutDirection.Ltr) 1 else -1
    return (slideInHorizontally(motion.defaultSpatialSpec()) { dir * it } +
        fadeIn(motion.defaultEffectsSpec())) togetherWith
        (slideOutHorizontally(motion.fastSpatialSpec()) { -dir * it / 4 } +
            fadeOut(motion.fastEffectsSpec()))
}

internal fun sharedAxisXBackward(
    motion: MotionScheme,
    layoutDirection: LayoutDirection,
    exitSlideSpec: FiniteAnimationSpec<IntOffset>,
): ContentTransform {
    val dir = if (layoutDirection == LayoutDirection.Ltr) 1 else -1
    return (slideInHorizontally(motion.defaultSpatialSpec()) { -dir * it / 4 } +
        fadeIn(motion.defaultEffectsSpec())) togetherWith
        (slideOutHorizontally(exitSlideSpec) { dir * it } +
            fadeOut(motion.fastEffectsSpec()))
}
