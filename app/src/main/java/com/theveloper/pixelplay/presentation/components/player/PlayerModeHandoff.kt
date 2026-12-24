package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt

/**
 * Final on-screen bounds of the two tablet Now Playing modes. Constant while the sheet morphs, so
 * each layout can be measured once at its final size and stay still while the sheet edge moves.
 */
@Immutable
internal data class PlayerModeHandoffBounds(
    val dockedWidthPx: Float,
    val dockedHeightPx: Float,
    val dockedTopMarginPx: Float,
    val dockedEndMarginPx: Float,
    val fullWidthPx: Float,
    val fullHeightPx: Float
)

/** Fraction of the docked -> fullscreen morph at which the inner layout is swapped. */
internal const val PLAYER_MODE_SWAP_FRACTION = 0.5f

/** Length of each fade, as a fraction of the morph. The gap to the swap point keeps the swap unseen. */
private const val PLAYER_MODE_FADE_LENGTH = 0.45f

/**
 * Fade-through: the outgoing layout reaches 0 before [PLAYER_MODE_SWAP_FRACTION] and the incoming
 * one starts from 0 after it, so the two layouts are never visible together.
 */
internal fun playerModeHandoffAlpha(fullScreenFraction: Float, isFullscreenLayout: Boolean): Float {
    val fraction = fullScreenFraction.coerceIn(0f, 1f)
    val distanceFromRest = if (isFullscreenLayout) 1f - fraction else fraction
    val progress = (1f - distanceFromRest / PLAYER_MODE_FADE_LENGTH).coerceIn(0f, 1f)
    return progress * progress * (3f - 2f * progress)
}

/** Offset, inside the morphing sheet, that keeps a layout at its final position on screen. */
internal fun playerModeHandoffOffset(
    bounds: PlayerModeHandoffBounds,
    fullScreenFraction: Float,
    isFullscreenLayout: Boolean
): IntOffset {
    val fraction = fullScreenFraction.coerceIn(0f, 1f)
    val dockedStart = bounds.fullWidthPx - bounds.dockedEndMarginPx - bounds.dockedWidthPx
    val sheetStart = lerp(dockedStart, 0f, fraction)
    val sheetTop = lerp(bounds.dockedTopMarginPx, 0f, fraction)
    val targetStart = if (isFullscreenLayout) 0f else dockedStart
    val targetTop = if (isFullscreenLayout) 0f else bounds.dockedTopMarginPx
    return IntOffset(
        x = (targetStart - sheetStart).roundToInt(),
        y = (targetTop - sheetTop).roundToInt()
    )
}

/** Measures the content at the final size of its own mode and pins it to its final position. */
internal fun Modifier.playerModeHandoffBounds(
    bounds: PlayerModeHandoffBounds?,
    isFullscreenLayout: Boolean,
    fullScreenFractionProvider: () -> Float
): Modifier = if (bounds == null) {
    this
} else {
    layout { measurable, constraints ->
        val width = if (isFullscreenLayout) bounds.fullWidthPx else bounds.dockedWidthPx
        val height = if (isFullscreenLayout) bounds.fullHeightPx else bounds.dockedHeightPx
        val placeable = measurable.measure(
            Constraints.fixed(
                width = width.roundToInt().coerceAtLeast(1),
                height = height.roundToInt().coerceAtLeast(1)
            )
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.placeRelative(
                playerModeHandoffOffset(bounds, fullScreenFractionProvider(), isFullscreenLayout)
            )
        }
    }
}

/** Draw-phase fade for the parts that differ between the two modes. */
internal fun Modifier.playerModeHandoffFade(
    enabled: Boolean,
    isFullscreenLayout: Boolean,
    fullScreenFractionProvider: () -> Float
): Modifier = if (!enabled) {
    this
} else {
    graphicsLayer {
        alpha = playerModeHandoffAlpha(fullScreenFractionProvider(), isFullscreenLayout)
    }
}
