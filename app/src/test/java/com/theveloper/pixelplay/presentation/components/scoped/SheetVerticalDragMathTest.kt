package com.theveloper.pixelplay.presentation.components.scoped

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SheetVerticalDragMathTest {

    private val collapsedY = 1600f

    private fun drag(from: Float, amount: Float, fraction: Float) = computeSheetVerticalDragFrame(
        currentTranslationY = from,
        dragAmount = amount,
        expandedY = 0f,
        collapsedY = collapsedY,
        miniHeightPx = 128f,
        initialFractionOnDragStart = fraction,
        initialYOnDragStart = from
    )

    @Test
    fun `dragging up on an open sheet does not move it`() {
        assertEquals(SheetVerticalDragFrame(0f, 1f), drag(from = 0f, amount = -500f, fraction = 1f))
    }

    @Test
    fun `dragging up from the mini player stops at the top`() {
        assertEquals(SheetVerticalDragFrame(0f, 1f), drag(from = collapsedY, amount = -2000f, fraction = 0f))
    }

    @Test
    fun `dragging down on an open sheet follows the finger`() {
        assertEquals(SheetVerticalDragFrame(400f, 0.75f), drag(from = 0f, amount = 400f, fraction = 1f))
    }
}
