package com.theveloper.pixelplay.presentation.components.subcomps

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** The fade reaches the full card color here, just above the bottom edge of the artwork. */
private const val ArtworkFadeEnd = 0.98f
private val ArtworkFadeOverlap = 2.dp

/**
 * Fades card artwork into [cardColor], the color of the text area right below it.
 *
 * A card that is being scaled or moved has edges between two pixels. If the fade ended exactly where the
 * artwork does, the last row of the image would show through as a thin line, so the fade ends early and
 * covers the first pixels of the text area too.
 */
internal fun Modifier.cardArtworkFade(cardColor: Color): Modifier = drawWithCache {
    val brush = Brush.verticalGradient(
        0f to Color.Transparent,
        ArtworkFadeEnd to cardColor,
        startY = 0f,
        endY = size.height
    )
    val fadeSize = Size(size.width, size.height + ArtworkFadeOverlap.toPx())
    onDrawBehind { drawRect(brush = brush, size = fadeSize) }
}
