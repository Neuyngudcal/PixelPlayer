package com.theveloper.pixelplay.presentation.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.theveloper.pixelplay.ui.theme.LocalPixelPlayWindowInfo
import kotlin.math.abs
import androidx.compose.ui.graphics.CompositingStrategy

/** Narrowest card before the grid drops a column. */
private val CardMinWidth = 180.dp
private const val CardGridMinColumns = 2

/** From here on the pane counts as docked; it leaves room for rounding and display cutouts. */
private const val DockedFraction = 0.98f
private const val ScrollPairTolerancePx = 2

internal data class CardGridSpec(val columns: Int, val cardWidth: Dp)

/**
 * Column count and card width of a grid for [contentWidth], never fewer than two columns. Counting from
 * the space that is really there suits every phone, tablet and window without a list of screen sizes.
 */
internal fun resolveCardGridSpec(contentWidth: Dp, gap: Dp): CardGridSpec {
    val columns = ((contentWidth + gap) / (CardMinWidth + gap)).toInt()
        .coerceAtLeast(CardGridMinColumns)
    val cardWidth = ((contentWidth - gap * (columns - 1)) / columns).coerceAtLeast(0.dp)
    return CardGridSpec(columns = columns, cardWidth = cardWidth)
}

/**
 * Pixel positions of the cards in a fixed-column grid, below a full-width header if [hasHeader]. Matches
 * `GridCells.Fixed`, which gives the pixels left over by the division to the first columns.
 * Scroll values are distances from the top of the grid content.
 */
internal data class CardGridGeometry(
    val columns: Int,
    val paneWidth: Int,
    val gridWidth: Int,
    val gap: Int,
    val cardHeight: Int,
    val hasHeader: Boolean = false
) {
    private val usableWidth = (gridWidth - gap * (columns - 1)).coerceAtLeast(0)
    private val baseCardWidth = usableWidth / columns
    private val widerColumns = usableWidth % columns
    private val rowPitch = (cardHeight + gap).coerceAtLeast(1)
    private val headerItems = if (hasHeader) 1 else 0

    private fun cardsTop(headerHeight: Int): Int = if (hasHeader) headerHeight + gap else 0

    fun cardWidth(card: Int): Int = baseCardWidth + if (card % columns < widerColumns) 1 else 0

    fun cardLeft(card: Int): Int {
        val column = card % columns
        return column * (baseCardWidth + gap) + minOf(column, widerColumns)
    }

    fun cardTop(card: Int, headerHeight: Int): Int = cardsTop(headerHeight) + (card / columns) * rowPitch

    /** Scroll distance of a lazy grid from its first visible item. */
    fun scrollOf(firstVisibleItem: Int, offset: Int, headerHeight: Int): Int =
        if (firstVisibleItem < headerItems) {
            offset
        } else {
            cardTop(firstVisibleItem - headerItems, headerHeight) + offset
        }

    /** First visible lazy grid item and its offset for a [scroll] distance. */
    fun positionOf(scroll: Int, headerHeight: Int): Pair<Int, Int> {
        val intoCards = scroll - cardsTop(headerHeight)
        if (intoCards < 0) return 0 to scroll.coerceAtLeast(0)
        return (intoCards / rowPitch) * columns + headerItems to intoCards % rowPitch
    }

    fun maxScroll(cardCount: Int, headerHeight: Int, verticalPadding: Int, viewportHeight: Int): Int {
        val contentHeight = if (cardCount == 0) {
            cardsTop(headerHeight)
        } else {
            cardTop(cardCount - 1, headerHeight) + cardHeight
        }
        return (contentHeight + verticalPadding - viewportHeight).coerceAtLeast(0)
    }

    /** Scroll distance in [target] that keeps the cards at the top of this grid on screen. */
    fun scrollIn(target: CardGridGeometry, scroll: Int, headerHeight: Int): Int {
        val intoCards = scroll - cardsTop(headerHeight)
        if (intoCards < 0) return scroll
        val firstCard = (intoCards / rowPitch) * columns
        // With fewer columns, round up so that every card on screen is already composed.
        val targetRow = if (target.columns < columns) {
            (firstCard + target.columns - 1) / target.columns
        } else {
            firstCard / target.columns
        }
        val offset = (intoCards % rowPitch) * target.rowPitch / rowPitch
        return target.cardsTop(headerHeight) + targetRow * target.rowPitch + offset
    }
}

/** Column count and card size of a grid at its current width, with the modifiers that move the cards. */
@Stable
internal class AdaptiveCardGrid(
    val columns: Int,
    val cardHeight: Dp,
    /** Card width in the grid with the narrower cards, for text that must fit both grids. */
    val narrowestCardWidth: Dp,
    /** Content width of the narrower pane. */
    val narrowestContentWidth: Dp,
    private val morph: CardGridMorph?,
    private val isDockedGrid: Boolean,
    private val isCardLayout: Boolean
) {
    private val activeMorph = morph?.takeIf { isCardLayout && !isDockedGrid }

    /** Goes before the padding of the grid. */
    val paneModifier: Modifier =
        morph?.paneModifier(isDockedGrid = isDockedGrid, keepLiveWidth = !isCardLayout) ?: Modifier
    val headerModifier: Modifier = activeMorph?.headerModifier() ?: Modifier
    val headerEndModifier: Modifier = activeMorph?.headerEndModifier() ?: Modifier

    fun cardModifier(card: Int): Modifier =
        (activeMorph?.cardModifier(card) ?: Modifier).then(Modifier.height(cardHeight))
}

/**
 * Resolves a grid of equally sized cards for the space it really has. Beside the Side-Docked player the
 * pane has two resting widths, each with its own column count; [CardGridMorph] moves the cards between
 * them while the player opens and closes.
 *
 * [dockedGridState] tells which of the two grids the position of [gridState] belongs to, so it has to
 * live as long as [gridState]. [verticalPadding] is the part of the pane height without cards.
 * [headerHeight] is the measured height of a full-width first item, or null if there is none.
 */
@Composable
internal fun rememberAdaptiveCardGrid(
    gridState: LazyGridState,
    itemCount: Int,
    gap: Dp,
    startPadding: Dp,
    endPadding: Dp,
    verticalPadding: Dp,
    dockedGridState: MutableState<Boolean>,
    headerHeight: IntState? = null,
    isCardLayout: Boolean = true,
    cardHeightFor: (cardWidth: Dp) -> Dp
): AdaptiveCardGrid {
    val windowInfo = LocalPixelPlayWindowInfo.current
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val paneMargins = if (LocalInsideFloatingPane.current) {
        TabletPaneTokens.StartMargin + TabletPaneTokens.EndMargin
    } else {
        0.dp
    }
    val sidePadding = startPadding + endPadding
    val wideContentWidth = windowInfo.undockedWidthDp.dp - paneMargins - sidePadding
    val dockedContentWidth = windowInfo.dockedWidthDp.dp - paneMargins - sidePadding
    val wideSpec = resolveCardGridSpec(wideContentWidth, gap)
    val dockedSpec = resolveCardGridSpec(dockedContentWidth, gap)
    val wideCardHeight = cardHeightFor(wideSpec.cardWidth)
    val dockedCardHeight = cardHeightFor(dockedSpec.cardWidth)

    var isDockedGrid by dockedGridState
    val morph = remember(
        gridState,
        density,
        wideContentWidth,
        dockedContentWidth,
        gap,
        wideCardHeight,
        dockedCardHeight,
        verticalPadding,
        isRtl,
        itemCount
    ) {
        if (wideContentWidth <= dockedContentWidth) return@remember null
        with(density) {
            fun geometry(spec: CardGridSpec, windowWidthDp: Int, cardHeight: Dp): CardGridGeometry {
                val paneWidth = (windowWidthDp.dp - paneMargins).roundToPx()
                return CardGridGeometry(
                    columns = spec.columns,
                    paneWidth = paneWidth,
                    gridWidth = paneWidth - startPadding.roundToPx() - endPadding.roundToPx(),
                    gap = gap.roundToPx(),
                    cardHeight = cardHeight.roundToPx(),
                    hasHeader = headerHeight != null
                )
            }
            CardGridMorph(
                gridState = gridState,
                headerHeightState = headerHeight,
                wide = geometry(wideSpec, windowInfo.undockedWidthDp, wideCardHeight),
                docked = geometry(dockedSpec, windowInfo.dockedWidthDp, dockedCardHeight),
                cardCount = itemCount,
                verticalPadding = verticalPadding.roundToPx(),
                isRtl = isRtl,
                startDocked = isDockedGrid
            )
        }
    }
    val showDockedGrid by remember(morph) { derivedStateOf { morph?.isPaneDocked == true } }
    SideEffect {
        // Before this frame's layout, so the new columns and their scroll position arrive together.
        if (showDockedGrid != isDockedGrid) {
            if (isCardLayout) morph?.switchGrid(toDocked = showDockedGrid)
            isDockedGrid = showDockedGrid
        }
    }

    return remember(morph, showDockedGrid, isCardLayout, wideSpec, dockedSpec, wideCardHeight, dockedCardHeight) {
        AdaptiveCardGrid(
            columns = if (showDockedGrid) dockedSpec.columns else wideSpec.columns,
            cardHeight = if (showDockedGrid) dockedCardHeight else wideCardHeight,
            narrowestCardWidth = minOf(wideSpec.cardWidth, dockedSpec.cardWidth),
            narrowestContentWidth = minOf(wideContentWidth, dockedContentWidth),
            morph = morph,
            isDockedGrid = showDockedGrid,
            isCardLayout = isCardLayout
        )
    }
}

/**
 * Moves the cards between the grid of the full-width pane ([wide]) and the grid beside the
 * side-docked player ([docked]), following the live pane width. While the pane is resizing, the wide
 * grid stays laid out and the cards are only moved and scaled while drawing. The docked grid takes over
 * once the pane has its final width, with every card already in place.
 */
internal class CardGridMorph(
    private val gridState: LazyGridState,
    private val headerHeightState: IntState?,
    private val wide: CardGridGeometry,
    private val docked: CardGridGeometry,
    private val cardCount: Int,
    private val verticalPadding: Int,
    private val isRtl: Boolean,
    startDocked: Boolean
) {
    /** 0 = full-width pane, 1 = pane beside the docked player. */
    private var fraction by mutableFloatStateOf(if (startDocked) 1f else 0f)
    private val headerHeight: Int get() = headerHeightState?.intValue ?: 0
    private var viewportHeight = 0

    // Scroll distances of the last handover, so opening and closing the player returns to the same spot.
    private var pairedWideScroll = -1
    private var pairedDockedScroll = -1

    val isPaneDocked: Boolean get() = fraction >= DockedFraction

    fun paneModifier(isDockedGrid: Boolean, keepLiveWidth: Boolean): Modifier =
        Modifier.layout { measurable, constraints ->
            val liveWidth = constraints.maxWidth
            viewportHeight = constraints.maxHeight
            fraction = ((wide.paneWidth - liveWidth).toFloat() / (wide.paneWidth - docked.paneWidth))
                .coerceIn(0f, 1f)
            val width = when {
                keepLiveWidth -> liveWidth
                isDockedGrid -> docked.paneWidth
                else -> wide.paneWidth
            }
            val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
            layout(liveWidth, placeable.height) { placeable.placeRelative(0, 0) }
        }

    /** Hands the scroll position over when the grid changes its columns. */
    fun switchGrid(toDocked: Boolean) {
        val from = if (toDocked) wide else docked
        val to = if (toDocked) docked else wide
        val fromScroll = currentScroll(from)
        val toScroll = if (toDocked) dockedScrollFor(fromScroll) else wideScrollFor(fromScroll)
        pairedWideScroll = if (toDocked) fromScroll else toScroll
        pairedDockedScroll = if (toDocked) toScroll else fromScroll
        val (item, offset) = to.positionOf(toScroll, headerHeight)
        gridState.requestScrollToItem(item, offset)
    }

    fun headerModifier(): Modifier = Modifier.graphicsLayer {
        if (fraction > 0f) {
            val wideScroll = currentScroll(wide)
            translationY = (wideScroll - dockedScrollFor(wideScroll)) * fraction
        }
    }

    /** Keeps the button at the end of the header on the live edge of the pane. */
    fun headerEndModifier(): Modifier = Modifier.graphicsLayer {
        val shift = (docked.gridWidth - wide.gridWidth) * fraction
        translationX = if (isRtl) -shift else shift
    }

    fun cardModifier(card: Int): Modifier = Modifier.graphicsLayer {
        val progress = fraction
        if (progress > 0f) {
            // One flat picture per card: scaled piece by piece, the artwork ends between two pixels and
            // the card color below it flashes as a bright line along its edges.
            compositingStrategy = CompositingStrategy.Offscreen
            val wideScroll = currentScroll(wide)
            val shiftX = (docked.cardLeft(card) - wide.cardLeft(card)) * progress
            val wideY = wide.cardTop(card, headerHeight) - wideScroll
            val dockedY = docked.cardTop(card, headerHeight) - dockedScrollFor(wideScroll)
            transformOrigin = TransformOrigin(if (isRtl) 1f else 0f, 0f)
            translationX = if (isRtl) -shiftX else shiftX
            translationY = (dockedY - wideY) * progress
            scaleX = lerp(1f, docked.cardWidth(card).toFloat() / wide.cardWidth(card).coerceAtLeast(1), progress)
            scaleY = lerp(1f, docked.cardHeight.toFloat() / wide.cardHeight.coerceAtLeast(1), progress)
        }
    }

    private fun currentScroll(geometry: CardGridGeometry): Int = geometry.scrollOf(
        firstVisibleItem = gridState.firstVisibleItemIndex,
        offset = gridState.firstVisibleItemScrollOffset,
        headerHeight = headerHeight
    )

    private fun dockedScrollFor(wideScroll: Int): Int =
        if (pairedWideScroll >= 0 && abs(wideScroll - pairedWideScroll) <= ScrollPairTolerancePx) {
            pairedDockedScroll
        } else {
            wide.scrollIn(docked, wideScroll, headerHeight).coerceAtMost(maxScroll(docked))
        }

    private fun wideScrollFor(dockedScroll: Int): Int =
        if (pairedDockedScroll >= 0 && abs(dockedScroll - pairedDockedScroll) <= ScrollPairTolerancePx) {
            pairedWideScroll
        } else {
            docked.scrollIn(wide, dockedScroll, headerHeight).coerceAtMost(maxScroll(wide))
        }

    private fun maxScroll(geometry: CardGridGeometry): Int =
        geometry.maxScroll(cardCount, headerHeight, verticalPadding, viewportHeight)
}
