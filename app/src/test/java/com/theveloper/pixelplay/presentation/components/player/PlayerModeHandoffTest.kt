package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.ui.unit.IntOffset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PlayerModeHandoffTest {

    // Galaxy Tab S10 Ultra, landscape, 2 px per dp.
    private val bounds = PlayerModeHandoffBounds(
        dockedWidthPx = 816f,
        dockedHeightPx = 1700f,
        dockedTopMarginPx = 84f,
        dockedEndMarginPx = 32f,
        fullWidthPx = 2960f,
        fullHeightPx = 1848f
    )
    private val fractions = (0..100).map { it / 100f }

    @Test
    fun `resting modes are fully visible and not offset`() {
        assertEquals(1f, playerModeHandoffAlpha(0f, isFullscreenLayout = false))
        assertEquals(1f, playerModeHandoffAlpha(1f, isFullscreenLayout = true))
        assertEquals(IntOffset.Zero, playerModeHandoffOffset(bounds, 0f, isFullscreenLayout = false))
        assertEquals(IntOffset.Zero, playerModeHandoffOffset(bounds, 1f, isFullscreenLayout = true))
    }

    @Test
    fun `the two layouts are never visible together and the swap is invisible`() {
        fractions.forEach { fraction ->
            val docked = playerModeHandoffAlpha(fraction, isFullscreenLayout = false)
            val full = playerModeHandoffAlpha(fraction, isFullscreenLayout = true)
            assertTrue(docked == 0f || full == 0f, "both visible at $fraction")
        }
        assertEquals(0f, playerModeHandoffAlpha(PLAYER_MODE_SWAP_FRACTION, isFullscreenLayout = false))
        assertEquals(0f, playerModeHandoffAlpha(PLAYER_MODE_SWAP_FRACTION, isFullscreenLayout = true))
    }

    @Test
    fun `both layouts keep the same screen position during the whole morph`() {
        val dockedStart = 2960f - 32f - 816f
        fractions.forEach { fraction ->
            val sheetStart = dockedStart * (1f - fraction)
            val sheetTop = 84f * (1f - fraction)
            val docked = playerModeHandoffOffset(bounds, fraction, isFullscreenLayout = false)
            val full = playerModeHandoffOffset(bounds, fraction, isFullscreenLayout = true)
            assertEquals(dockedStart, sheetStart + docked.x, 1f)
            assertEquals(84f, sheetTop + docked.y, 1f)
            assertEquals(0f, sheetStart + full.x, 1f)
            assertEquals(0f, sheetTop + full.y, 1f)
        }
    }

    @Test
    fun `spring overshoot is clamped`() {
        assertEquals(1f, playerModeHandoffAlpha(1.02f, isFullscreenLayout = true))
        assertEquals(IntOffset.Zero, playerModeHandoffOffset(bounds, 1.02f, isFullscreenLayout = true))
        assertEquals(1f, playerModeHandoffAlpha(-0.02f, isFullscreenLayout = false))
    }
}
