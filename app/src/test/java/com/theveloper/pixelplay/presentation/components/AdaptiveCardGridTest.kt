package com.theveloper.pixelplay.presentation.components

import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.theveloper.pixelplay.presentation.components.player.resolveNowPlayingSheetBoundsSpec
import com.theveloper.pixelplay.ui.theme.PixelPlayWindowInfo
import com.theveloper.pixelplay.ui.theme.computeEffectiveContentWindowInfo
import com.theveloper.pixelplay.ui.theme.computePixelPlayWindowInfo
import com.theveloper.pixelplay.ui.theme.spacingForWidthTier
import org.junit.jupiter.api.Test

class AdaptiveCardGridTest {

    private val gap = 12.dp

    @Test
    fun `phones and narrow pop-up windows always show two columns`() {
        listOf(320, 360, 392, 411, 448).forEach { widthDp ->
            val spec = resolveCardGridSpec(contentWidth = widthDp.dp - 32.dp, gap = gap)
            assertThat(spec.columns).isEqualTo(2)
        }
    }

    @Test
    fun `two cards and their gap fill the phone width`() {
        val spec = resolveCardGridSpec(contentWidth = 328.dp, gap = gap)
        assertThat(spec.cardWidth).isEqualTo(158.dp)
    }

    @Test
    fun `column counts follow the space on every tablet size`() {
        // Window size in dp to the columns with the player collapsed and with it open beside the grid.
        mapOf(
            (1480 to 924) to (6 to 4), // 14.6" landscape
            (924 to 1480) to (4 to 2),
            (1400 to 876) to (6 to 4), // 12.4" landscape
            (1280 to 800) to (5 to 3), // 10-11" landscape
            (1152 to 720) to (5 to 3),
            (960 to 600) to (4 to 2), // 8.7" landscape
            (800 to 1280) to (3 to 3), // 10-11" portrait: the player opens full screen
            (600 to 960) to (2 to 2)
        ).forEach { (window, columns) ->
            val pane = paneInfo(widthDp = window.first, heightDp = window.second)
            val sides = 24.dp + spacingForWidthTier(pane.hostWidthTier).screenHorizontal * 2 + 10.dp
            val wide = resolveCardGridSpec(pane.undockedWidthDp.dp - sides, gap)
            val docked = resolveCardGridSpec(pane.dockedWidthDp.dp - sides, gap)
            assertWithMessage("$window").that(wide.columns to docked.columns).isEqualTo(columns)
            assertWithMessage("$window").that(minOf(wide.cardWidth, docked.cardWidth)).isAtLeast(140.dp)
        }
    }

    @Test
    fun `a grid without a header starts at its first card`() {
        val grid = wideGrid.copy(hasHeader = false)
        assertThat(grid.cardTop(0, headerHeight = 0)).isEqualTo(0)
        assertThat(grid.positionOf(0, headerHeight = 0)).isEqualTo(0 to 0)
        val scroll = grid.cardTop(12, headerHeight = 0) + 30
        assertThat(grid.positionOf(scroll, headerHeight = 0)).isEqualTo(12 to 30)
        assertThat(grid.scrollOf(12, 30, headerHeight = 0)).isEqualTo(scroll)
    }

    @Test
    fun `an unusably narrow pane never yields a negative card width`() {
        assertThat(resolveCardGridSpec(contentWidth = 0.dp, gap = gap).cardWidth).isEqualTo(0.dp)
    }

    @Test
    fun `cards start and end on the grid edges`() {
        val grid = wideGrid.copy(gridWidth = 2659)
        assertThat(grid.cardLeft(0)).isEqualTo(0)
        assertThat(grid.cardLeft(5) + grid.cardWidth(5)).isEqualTo(2659)
        assertThat(grid.cardLeft(6)).isEqualTo(0)
    }

    @Test
    fun `scroll distance and lazy grid position convert both ways`() {
        listOf(0, 90, 143, 144, 300, 1234).forEach { scroll ->
            val (item, offset) = wideGrid.positionOf(scroll, HEADER)
            assertThat(wideGrid.scrollOf(item, offset, HEADER)).isEqualTo(scroll)
        }
        assertThat(wideGrid.positionOf(144, HEADER)).isEqualTo(1 to 0)
    }

    @Test
    fun `the top of the list stays at the top when the player opens`() {
        assertThat(wideGrid.scrollIn(dockedGrid, scroll = 0, headerHeight = HEADER)).isEqualTo(0)
        assertThat(dockedGrid.scrollIn(wideGrid, scroll = 60, headerHeight = HEADER)).isEqualTo(60)
    }

    @Test
    fun `opening and closing keep the first visible cards on screen`() {
        // Third row of six starts at card 12, the start of the fourth row of four.
        val wideScroll = wideGrid.cardTop(12, HEADER)
        val dockedScroll = wideGrid.scrollIn(dockedGrid, wideScroll, HEADER)
        assertThat(dockedScroll).isEqualTo(dockedGrid.cardTop(12, HEADER))
        assertThat(dockedGrid.scrollIn(wideGrid, dockedScroll, HEADER)).isEqualTo(wideScroll)
    }

    @Test
    fun `a list shorter than the screen does not scroll`() {
        assertThat(wideGrid.maxScroll(6, HEADER, verticalPadding = 200, viewportHeight = 1600)).isEqualTo(0)
        assertThat(wideGrid.maxScroll(60, HEADER, verticalPadding = 200, viewportHeight = 1600)).isGreaterThan(0)
    }

    private val wideGrid = CardGridGeometry(columns = 6, paneWidth = 2752, gridWidth = 2656, gap = 24, cardHeight = 264, hasHeader = true)
    private val dockedGrid = CardGridGeometry(columns = 4, paneWidth = 1904, gridWidth = 1808, gap = 24, cardHeight = 271, hasHeader = true)

    private fun paneInfo(widthDp: Int, heightDp: Int): PixelPlayWindowInfo {
        val window = computePixelPlayWindowInfo(widthDp = widthDp, heightDp = heightDp)
        val player = resolveNowPlayingSheetBoundsSpec(window)
        val dockedWidth = if (player.supportsSideDockedMode) player.sideDockedWidth + player.sideDockedEndMargin else 0.dp
        return computeEffectiveContentWindowInfo(
            windowInfo = window,
            navigationRailWidthDp = 80,
            sideDockedReservedWidthDp = 0,
            sideDockedWidthDp = dockedWidth.value.toInt()
        )
    }

    private companion object {
        const val HEADER = 120
    }
}
