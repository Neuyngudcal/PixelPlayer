package com.theveloper.pixelplay.presentation.components.subcomps

import androidx.compose.animation.core.Animatable
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

/**
 * Border of a selected or playing card. It fades in and out at its full [width].
 *
 * Do not animate the width instead: a border is never thinner than one pixel, so a spring that swings
 * around zero makes a border that has already gone flash once more, and a growing one gets too thick.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun Modifier.cardStateBorder(visible: Boolean, width: Dp, color: Color, shape: Shape): Modifier {
    val startsVisible = remember { visible }
    var everVisible by remember { mutableStateOf(visible) }
    if (visible) everVisible = true
    // Most cards never get a border: do not run an animation for them.
    if (!everVisible) return this

    val alpha = remember { Animatable(if (startsVisible) 1f else 0f) }
    val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    LaunchedEffect(visible) { alpha.animateTo(if (visible) 1f else 0f, fadeSpec) }

    return drawWithCache {
        val outline = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
        // Twice as wide and clipped to the card, so that the inner half with the full width remains.
        val stroke = Stroke(width = width.toPx() * 2)
        onDrawWithContent {
            drawContent()
            if (alpha.value > 0f) {
                clipPath(outline) { drawPath(outline, color, alpha = alpha.value, style = stroke) }
            }
        }
    }
}

/**
 * Scales a card with artwork as one flat picture. Scaled piece by piece, the artwork ends between two
 * pixels and the card color below it shows as a bright line along its edge.
 */
internal fun Modifier.cardScale(scale: Float): Modifier = if (scale == 1f) {
    this
} else {
    graphicsLayer {
        scaleX = scale
        scaleY = scale
        compositingStrategy = CompositingStrategy.Offscreen
    }
}
