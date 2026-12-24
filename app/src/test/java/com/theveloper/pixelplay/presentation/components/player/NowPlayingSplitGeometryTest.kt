package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.ui.geometry.Offset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NowPlayingSplitGeometryTest {

    // Galaxy Tab S10 Ultra, landscape, 2 px per dp.
    private val geometry = NowPlayingSplitGeometry(
        width = 2960f,
        closedHeight = 1480f,
        openHeight = 1640f,
        horizontalPad = 64f,
        columnGap = 64f,
        panelGap = 48f,
        verticalPad = 16f,
        artDeckGap = 24f,
        artMaxSize = 1080f,
        artInset = 16f
    )
    private val closedDeckHeight = 776f
    private val openDeckHeight = 720f
    private val fractions = (0..100).map { it / 100f }

    @Test
    fun `closed state is two equal columns with centered controls`() {
        val art = geometry.artSlot(open = false, openDeckHeight = openDeckHeight)
        val deck = geometry.deckTopLeft(0f, closedDeckHeight, openDeckHeight)
        assertEquals(1080f, geometry.artSide(art), 0.5f)
        assertEquals(1384f, geometry.deckWidth(0f), 0.5f)
        assertEquals(Offset(1512f, 352f), deck)
        assertEquals(2960f, geometry.panelLeft(0f), 0.5f)
    }

    @Test
    fun `open state keeps art, controls and panel apart`() {
        val art = geometry.artSlot(open = true, openDeckHeight = openDeckHeight)
        val deck = geometry.deckTopLeft(1f, closedDeckHeight, openDeckHeight)
        assertEquals(24f, deck.y - art.bottom, 0.5f)
        assertEquals(1640f - 16f, deck.y + openDeckHeight, 0.5f)
        assertEquals(48f, geometry.panelLeft(1f) - (deck.x + geometry.deckWidth(1f)), 0.5f)
        assertEquals(2960f - 64f, geometry.panel.right, 0.5f)
    }

    @Test
    fun `the panel never covers the controls while they make room for it`() {
        fractions.forEach { fraction ->
            val deck = geometry.deckTopLeft(fraction, closedDeckHeight, openDeckHeight)
            val deckRight = deck.x + geometry.deckWidth(fraction)
            assertTrue(deckRight < geometry.panelLeft(fraction), "overlap at $fraction")
        }
    }

    @Test
    fun `art slot never gets a negative size on short windows`() {
        val short = geometry.copy(closedHeight = 500f, openHeight = 600f)
        val art = short.artSlot(open = true, openDeckHeight = openDeckHeight)
        assertEquals(0f, art.height, 0.01f)
        assertEquals(1f, short.artSide(art), 0.01f)
    }
}
