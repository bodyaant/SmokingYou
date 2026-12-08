package com.smokingtracker.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.toPath
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import kotlin.math.min

/**
 * Remembered [Shape] interpolating between two normalized [RoundedPolygon]s. Reads [progress]
 * inside [Shape.createOutline] so morph frames invalidate only the draw/clip pass, returning a
 * distinct [Path] per outline so concurrent consumers and Compose outline caches stay isolated.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberPolygonMorphShape(
    from: RoundedPolygon,
    to: RoundedPolygon,
    progress: State<Float>,
    startAngle: Int = 0,
): Shape {
    if (from === to) {
        return from.toShape()
    }
    val morph = remember(from, to) { Morph(from, to) }
    return remember(morph, progress, startAngle) {
        object : Shape {
            private val scaleMatrix = Matrix()

            override fun createOutline(
                size: Size,
                layoutDirection: LayoutDirection,
                density: Density,
            ): Outline {
                if (size.width <= 0f || size.height <= 0f) {
                    return Outline.Rectangle(Rect(Offset.Zero, size))
                }
                val path = Path()
                morph.toPath(
                    progress = progress.value.coerceIn(0f, 1f),
                    path = path,
                    startAngle = startAngle,
                )
                val minDim = min(size.width, size.height)
                scaleMatrix.reset()
                scaleMatrix.scale(x = minDim, y = minDim)
                path.transform(scaleMatrix)
                path.translate(size.center - path.getBounds().center)
                return Outline.Generic(path)
            }
        }
    }
}

/**
 * Smoothly morphs a [Shape] whenever [target] changes to a different [RoundedPolygon].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberStepMorphShape(
    target: RoundedPolygon,
    animationSpec: FiniteAnimationSpec<Float>,
): Shape {
    var previousPolygon by remember { mutableStateOf(target) }
    var currentTarget by remember { mutableStateOf(target) }
    val anim = remember { Animatable(1f) }

    LaunchedEffect(target) {
        if (target !== currentTarget) {
            previousPolygon = currentTarget
            currentTarget = target
            anim.snapTo(0f)
            anim.animateTo(1f, animationSpec = animationSpec)
        }
    }

    return rememberPolygonMorphShape(
        from = previousPolygon,
        to = currentTarget,
        progress = anim.asState(),
    )
}
