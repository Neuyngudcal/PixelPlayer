package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.lerp
import com.theveloper.pixelplay.ui.theme.LocalPixelPlayDarkTheme
import kotlin.math.max

/**
 * Ambient glow of the player sheet. It is part of the sheet surface, not of the player content, so
 * the sheet stays one continuous panel while the content scales and fades during a drag.
 *
 * The glow is measured at [canvasSize], which covers every width the sheet can have, and its geometry
 * comes from the expanded size of the sheet. A drag therefore only changes its alpha and position:
 * the brushes are not rebuilt and no edge of the glow can show up inside the sheet.
 *
 * @param landscapeFractionProvider 0 for the portrait glow, 1 for the two-column glow.
 */
@Composable
internal fun NowPlayingAmbientGlow(
    colorScheme: ColorScheme,
    canvasSize: IntSize,
    expandedWidthPxProvider: () -> Float,
    expandedHeightPxProvider: () -> Float,
    landscapeFractionProvider: () -> Float,
    alphaProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val latestColorScheme = rememberUpdatedState(colorScheme)
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(
                    Constraints.fixed(canvasSize.width.coerceAtLeast(1), canvasSize.height.coerceAtLeast(1))
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.place((constraints.maxWidth - placeable.width) / 2, 0)
                }
            }
            .graphicsLayer {
                alpha = alphaProvider()
                // The glow is three translucent fills: no offscreen buffer needed to fade it.
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .nowPlayingAmbientGlow(
                colorSchemeProvider = { latestColorScheme.value },
                isDarkTheme = LocalPixelPlayDarkTheme.current,
                expandedWidthPxProvider = expandedWidthPxProvider,
                expandedHeightPxProvider = expandedHeightPxProvider,
                landscapeFractionProvider = landscapeFractionProvider
            )
    )
}

/** The same glow for a screen that covers the player: it is fitted to the bounds of [modifier]. */
@Composable
internal fun NowPlayingAmbientFill(
    colorScheme: ColorScheme,
    isTwoColumnPlayer: Boolean,
    modifier: Modifier = Modifier
) {
    val latestColorScheme = rememberUpdatedState(colorScheme)
    Spacer(
        modifier = modifier.nowPlayingAmbientGlow(
            colorSchemeProvider = { latestColorScheme.value },
            isDarkTheme = LocalPixelPlayDarkTheme.current,
            expandedWidthPxProvider = null,
            expandedHeightPxProvider = null,
            landscapeFractionProvider = { if (isTwoColumnPlayer) 1f else 0f }
        )
    )
}

/**
 * Draws the Material 3 Expressive radial glow, horizontally centered and aligned to the top.
 *
 * Reads [ColorScheme] strictly inside [drawWithCache] so album palette crossfades
 * (`rememberBatchAnimatedColorScheme`) never trigger composition or layout passes,
 * while gradient [Brush] instances are cached across non-palette redraws.
 *
 * Without size providers the glow uses the size of the layout.
 */
private fun Modifier.nowPlayingAmbientGlow(
    colorSchemeProvider: () -> ColorScheme,
    isDarkTheme: Boolean,
    expandedWidthPxProvider: (() -> Float)?,
    expandedHeightPxProvider: (() -> Float)?,
    landscapeFractionProvider: () -> Float
): Modifier = this.drawWithCache {
    val w = expandedWidthPxProvider?.invoke() ?: size.width
    val h = expandedHeightPxProvider?.invoke() ?: size.height
    if (w <= 0f || h <= 0f) {
        return@drawWithCache onDrawBehind {}
    }

    val scheme = colorSchemeProvider()
    val left = (size.width - w) / 2f
    val maxDim = max(w, h)
    val landscapeFraction = landscapeFractionProvider().coerceIn(0f, 1f)

    val focalBrush = Brush.radialGradient(
        colors = listOf(
            scheme.tertiaryContainer.copy(alpha = if (isDarkTheme) 0.34f else 0.28f),
            Color.Transparent
        ),
        center = Offset(
            x = left + w * lerp(0.50f, 0.26f, landscapeFraction),
            y = h * lerp(0.32f, 0.50f, landscapeFraction)
        ),
        radius = (maxDim * 0.72f).coerceAtLeast(1f)
    )

    val secondaryBrush = Brush.radialGradient(
        colors = listOf(
            scheme.secondaryContainer.copy(alpha = if (isDarkTheme) 0.28f else 0.22f),
            Color.Transparent
        ),
        center = Offset(x = left + w * 0.84f, y = h * 0.82f),
        radius = (maxDim * 0.65f).coerceAtLeast(1f)
    )

    val vignetteBrush = Brush.verticalGradient(
        colors = listOf(
            Color.Transparent,
            scheme.surfaceContainerLowest.copy(alpha = if (isDarkTheme) 0.18f else 0.08f)
        ),
        startY = h * 0.45f,
        endY = h
    )

    onDrawBehind {
        // 1. Primary hero focal glow behind album art
        drawRect(brush = focalBrush)
        // 2. Counter-balance secondary ambient glow at bottom-end
        drawRect(brush = secondaryBrush)
        // 3. Subtle bottom depth vignette to anchor transport controls
        drawRect(brush = vignetteBrush)
    }
}
