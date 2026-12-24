package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirst
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt

private const val DECK_WIDTH_FRACTION = 0.45f
private val SplitPanelGap = 24.dp
private val SplitVerticalPad = 8.dp
private val SplitArtDeckGap = 12.dp
private val SplitDeckSpacing = 10.dp

/** Vertical padding that the album art section keeps inside its slot, both sides together. */
private val AlbumArtSlotInset = 8.dp

private enum class SplitSlot { ART, METADATA, PROGRESS, CONTROLS, PANEL }

/**
 * Pixel geometry of the two resting states of the landscape player: `closed` is the two-column
 * showcase, `open` has the art and the controls on the left and the side panel on the right.
 */
@Immutable
internal data class NowPlayingSplitGeometry(
    val width: Float,
    val closedHeight: Float,
    val openHeight: Float,
    val horizontalPad: Float,
    val columnGap: Float,
    val panelGap: Float,
    val verticalPad: Float,
    val artDeckGap: Float,
    val artMaxSize: Float,
    val artInset: Float
) {
    private val innerWidth = (width - horizontalPad * 2f).coerceAtLeast(0f)
    private val closedColumnWidth = ((innerWidth - columnGap) / 2f).coerceAtLeast(0f)
    private val openDeckWidth = (innerWidth - panelGap).coerceAtLeast(0f) * DECK_WIDTH_FRACTION

    val panel: Rect = Rect(
        left = horizontalPad + openDeckWidth + panelGap,
        top = verticalPad,
        right = width - horizontalPad,
        bottom = openHeight - verticalPad
    )

    fun artSlot(open: Boolean, openDeckHeight: Float): Rect = if (open) {
        val height = openHeight - verticalPad * 2f - artDeckGap - openDeckHeight
        Rect(Offset(horizontalPad, verticalPad), Size(openDeckWidth, height.coerceAtLeast(0f)))
    } else {
        val slotWidth = minOf(closedColumnWidth, artMaxSize)
        Rect(
            offset = Offset(horizontalPad + (closedColumnWidth - slotWidth) / 2f, 0f),
            size = Size(slotWidth, closedHeight)
        )
    }

    /** Side of the square art that the album art section draws inside [slot]. */
    fun artSide(slot: Rect): Float = minOf(slot.width, slot.height - artInset).coerceAtLeast(1f)

    fun deckWidth(progress: Float): Float = lerp(closedColumnWidth, openDeckWidth, progress)

    fun deckTopLeft(progress: Float, closedDeckHeight: Float, openDeckHeight: Float): Offset = lerp(
        Offset(
            x = horizontalPad + closedColumnWidth + columnGap,
            y = ((closedHeight - closedDeckHeight) / 2f).coerceAtLeast(0f)
        ),
        Offset(horizontalPad, openHeight - verticalPad - openDeckHeight),
        progress
    )

    /** The panel comes in from the screen edge at the pace of the controls that make room for it. */
    fun panelLeft(progress: Float): Float = lerp(width, panel.left, progress)
}

/**
 * Landscape Now Playing content with one layout for both states. [progressProvider] (0 = closed,
 * 1 = open) is the only driver: art, controls and side panel always move together.
 *
 * It is read in the layout phase only. The art and the panel are measured once at their resting
 * size and then only moved (and the art scaled), so no image is reloaded while animating.
 */
@Composable
internal fun NowPlayingSplitLayout(
    isOpen: Boolean,
    progressProvider: () -> Float,
    horizontalPad: Dp,
    columnGap: Dp,
    deckSpacing: Dp,
    artMaxSize: Dp,
    closedBottomPad: Dp,
    openBottomPad: Dp,
    albumCover: @Composable (Modifier) -> Unit,
    songMetadata: @Composable () -> Unit,
    playerProgress: @Composable () -> Unit,
    controls: @Composable () -> Unit,
    sidePanel: (@Composable (Modifier) -> Unit)?,
    modifier: Modifier = Modifier
) {
    Layout(
        modifier = modifier,
        content = {
            Box(Modifier.layoutId(SplitSlot.ART), contentAlignment = Alignment.Center) {
                albumCover(Modifier.fillMaxSize())
            }
            Box(Modifier.layoutId(SplitSlot.METADATA), contentAlignment = Alignment.TopCenter) {
                songMetadata()
            }
            Box(Modifier.layoutId(SplitSlot.PROGRESS), contentAlignment = Alignment.TopCenter) {
                playerProgress()
            }
            Box(Modifier.layoutId(SplitSlot.CONTROLS), contentAlignment = Alignment.TopCenter) {
                controls()
            }
            if (sidePanel != null) {
                Box(Modifier.layoutId(SplitSlot.PANEL)) {
                    sidePanel(Modifier.fillMaxSize())
                }
            }
        }
    ) { measurables, constraints ->
        val progress = progressProvider()
        val geometry = NowPlayingSplitGeometry(
            width = constraints.maxWidth.toFloat(),
            closedHeight = (constraints.maxHeight - closedBottomPad.toPx()).coerceAtLeast(0f),
            openHeight = (constraints.maxHeight - openBottomPad.toPx()).coerceAtLeast(0f),
            horizontalPad = horizontalPad.toPx(),
            columnGap = columnGap.toPx(),
            panelGap = SplitPanelGap.toPx(),
            verticalPad = SplitVerticalPad.toPx(),
            artDeckGap = SplitArtDeckGap.toPx(),
            artMaxSize = artMaxSize.toPx(),
            artInset = AlbumArtSlotInset.toPx()
        )

        val deckWidth = geometry.deckWidth(progress).roundToInt().coerceAtLeast(0)
        var deckHeightLeft = (if (isOpen) geometry.openHeight else geometry.closedHeight).roundToInt()
        val deck = arrayOf(SplitSlot.METADATA, SplitSlot.PROGRESS, SplitSlot.CONTROLS).map { slot ->
            measurables.slot(slot)
                .measure(Constraints(minWidth = deckWidth, maxWidth = deckWidth, maxHeight = deckHeightLeft))
                .also { deckHeightLeft = (deckHeightLeft - it.height).coerceAtLeast(0) }
        }
        val deckContentHeight = deck.sumOf { it.height }
        val closedDeckHeight = deckContentHeight + deckSpacing.toPx() * 2f
        val openDeckHeight = deckContentHeight + SplitDeckSpacing.toPx() * 2f

        val closedArtSlot = geometry.artSlot(open = false, openDeckHeight = openDeckHeight)
        val openArtSlot = geometry.artSlot(open = true, openDeckHeight = openDeckHeight)
        val art = measurables.slot(SplitSlot.ART).measure(
            fixedConstraints(if (isOpen) openArtSlot else closedArtSlot)
        )
        val panel = measurables.fastFirstOrNull { it.layoutId == SplitSlot.PANEL }
            ?.measure(fixedConstraints(geometry.panel))

        layout(constraints.maxWidth, constraints.maxHeight) {
            val closedArtSide = geometry.artSide(closedArtSlot)
            val openArtSide = geometry.artSide(openArtSlot)
            val artScale = lerp(closedArtSide, openArtSide, progress) /
                (if (isOpen) openArtSide else closedArtSide)
            val artCenter = lerp(closedArtSlot.center, openArtSlot.center, progress)
            art.placeRelativeWithLayer(
                x = (artCenter.x - art.width / 2f).roundToInt(),
                y = (artCenter.y - art.height / 2f).roundToInt()
            ) {
                scaleX = artScale
                scaleY = artScale
            }

            val deckTopLeft = geometry.deckTopLeft(progress, closedDeckHeight, openDeckHeight)
            val deckGap = lerp(deckSpacing.toPx(), SplitDeckSpacing.toPx(), progress)
            var deckY = deckTopLeft.y
            deck.forEach { section ->
                section.placeRelative(deckTopLeft.x.roundToInt(), deckY.roundToInt())
                deckY += section.height + deckGap
            }

            panel?.placeRelativeWithLayer(
                x = geometry.panelLeft(progress).roundToInt(),
                y = geometry.panel.top.roundToInt()
            )
        }
    }
}

private fun List<Measurable>.slot(slot: SplitSlot): Measurable = fastFirst { it.layoutId == slot }

private fun fixedConstraints(rect: Rect): Constraints = Constraints.fixed(
    width = rect.width.roundToInt().coerceAtLeast(0),
    height = rect.height.roundToInt().coerceAtLeast(0)
)
