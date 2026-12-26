package com.theveloper.pixelplay.presentation.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class PaneBottomSheetTest {

    private fun placement(paneLeft: Dp, paneWidth: Dp, isPaneExpanded: Boolean) = resolvePaneSheetPlacement(
        paneLeft = paneLeft,
        paneWidth = paneWidth,
        windowWidth = 1480.dp,
        isPaneExpanded = isPaneExpanded,
        defaultMaxWidth = 640.dp
    )

    @Test
    fun `sheet is as wide as a card that shares the screen and sits on it`() {
        // Beside the docked player the card ends left of the window center.
        assertThat(placement(paneLeft = 410.dp, paneWidth = 630.dp, isPaneExpanded = false))
            .isEqualTo(PaneSheetPlacement(maxWidth = 630.dp, offsetX = (-15).dp))
        // Wider than a usual sheet, still as wide as the card.
        assertThat(placement(paneLeft = 410.dp, paneWidth = 1050.dp, isPaneExpanded = false))
            .isEqualTo(PaneSheetPlacement(maxWidth = 1050.dp, offsetX = 195.dp))
    }

    @Test
    fun `sheet is centered at its usual width in an expanded card`() {
        assertThat(placement(paneLeft = 80.dp, paneWidth = 960.dp, isPaneExpanded = true))
            .isEqualTo(PaneSheetPlacement(maxWidth = 640.dp, offsetX = (-180).dp))
        // Never wider than the card.
        assertThat(placement(paneLeft = 80.dp, paneWidth = 500.dp, isPaneExpanded = true))
            .isEqualTo(PaneSheetPlacement(maxWidth = 500.dp, offsetX = (-410).dp))
    }

    @Test
    fun `sheet stays centered in the window until the card is measured`() {
        assertThat(placement(paneLeft = 0.dp, paneWidth = 0.dp, isPaneExpanded = false))
            .isEqualTo(PaneSheetPlacement(maxWidth = 640.dp, offsetX = 0.dp))
    }
}
