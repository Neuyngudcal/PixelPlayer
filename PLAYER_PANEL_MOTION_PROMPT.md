# Fix: milky flash on toggle buttons, and Lyrics / Up Next panel opening without motion

You are editing the PixelPlayer Android app (Kotlin, Jetpack Compose). Read `AGENTS.md` first (Step 3, 4 and 5 apply).
Apply the steps below exactly, in order. The same edits were already compiled and tested on a copy of this project.

## Cause

1. `ToggleSegmentButton` blends the inactive fill (a near-white color at 8% alpha) into the active fill. The alpha rises before the
   hue changes, so the hidden white shows up for about 150 ms. The icon color changes at once, out of step with the fill.
2. `FullPlayerLandscapeContent` swaps two separate layouts with an `if` when the side panel opens or closes. Art and controls jump in
   one frame; only the panel fades in, and nothing animates on close.

## Rules

- Change only the files named below. Do not reformat, rename or "improve" anything else.
- Each FIND text occurs exactly once in its file unless the step says otherwise. If one does not match, stop and report it; do not guess.
- Use LF line endings. Do not run any shell command (no git, sed, python, grep or Gradle): the session cannot approve commands.
  Use only your file viewing, searching and editing tools.

## Steps

### Step 1. Create `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/NowPlayingSplitLayout.kt`

```kotlin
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
```

### Step 2. Create `app/src/test/java/com/theveloper/pixelplay/presentation/components/player/NowPlayingSplitGeometryTest.kt`

```kotlin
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
```

### Step 3. `app/src/main/java/com/theveloper/pixelplay/presentation/components/ToggleSegmentButton.kt`

FIND:
```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
```

REPLACE WITH:
```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
```

### Step 4. `app/src/main/java/com/theveloper/pixelplay/presentation/components/ToggleSegmentButton.kt`

FIND:
```kotlin
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
```

REPLACE WITH:
```kotlin
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
```

### Step 5. `app/src/main/java/com/theveloper/pixelplay/presentation/components/ToggleSegmentButton.kt`

FIND:
```kotlin
import androidx.compose.ui.unit.dp
import com
```

REPLACE WITH:
```kotlin
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com
```

### Step 6. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
                    sidePanelContent = { panelModifier ->
```

REPLACE WITH:
```kotlin
                    sidePanelContent = { visiblePanel, panelModifier ->
```

### Step 7. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
                            activePanel = activeSidePanel,
                            onSelectPanel
```

REPLACE WITH:
```kotlin
                            activePanel = visiblePanel,
                            onSelectPanel
```

### Step 8. `app/src/main/java/com/theveloper/pixelplay/presentation/components/ToggleSegmentButton.kt`

In the four public `ToggleSegmentButton` overloads (everything above `ToggleSegmentButtonContainer`):

- Replace all 4 occurrences of `onClick = onClick` + newline + `    ) {` with `onClick = onClick` + newline + `    ) { showActiveColors ->`.
- Replace all 5 occurrences of `if (active) activeContentColor` with `if (showActiveColors) activeContentColor`.

### Step 9. `app/src/main/java/com/theveloper/pixelplay/presentation/components/ToggleSegmentButton.kt`

Replace the whole private composable `ToggleSegmentButtonContainer`, from its `@OptIn` line to the end of the file, with:

```kotlin
/** Reveal fraction at which the active fill covers the icon, so its color can switch unseen. */
private const val TOGGLE_CONTENT_SWITCH_FRACTION = 0.5f

/** Slightly larger than the button, so the tail of the spring never shows a gap at the edge. */
private const val TOGGLE_REVEAL_OVERSCAN = 1.02f

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ToggleSegmentButtonContainer(
    modifier: Modifier,
    active: Boolean,
    enabled: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    activeCornerRadius: Dp,
    onClick: () -> Unit,
    content: @Composable (showActiveColors: Boolean) -> Unit
) {
    val motionScheme = androidx.compose.material3.MaterialTheme.motionScheme
    // The active color grows from the center at full strength. Never lerp the two fills: the inactive
    // one is often a near-white color at low alpha, and the blend shows up as a milky flash.
    val activeRevealState = animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "segmentActiveReveal"
    )
    val cornerRadiusState = animateDpAsState(
        targetValue = if (active) activeCornerRadius else 14.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "segmentCornerRadius"
    )
    val contentScaleState = animateFloatAsState(
        targetValue = if (active) 1f else 0.93f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "segmentContentScale"
    )
    // Animated so that a very short disabled period does not flicker.
    val enabledFractionState = animateFloatAsState(
        targetValue = if (enabled) 1f else 0f,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "segmentEnabledFraction"
    )
    val showActiveColors by remember {
        derivedStateOf { activeRevealState.value >= TOGGLE_CONTENT_SWITCH_FRACTION }
    }
    val latestActiveColor = rememberUpdatedState(activeColor)
    val latestInactiveColor = rememberUpdatedState(inactiveColor)
    val shapeCache = remember { HashMap<Int, RoundedCornerShape>(32) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val quantizedHalfDp = (cornerRadiusState.value.value.coerceAtLeast(0f) * 2f).roundToInt()
                shape = shapeCache.getOrPut(quantizedHalfDp) { RoundedCornerShape((quantizedHalfDp / 2f).dp) }
                clip = true
            }
            .drawBehind {
                val fillAlpha = lerp(0.5f, 1f, enabledFractionState.value)
                val restColor = latestInactiveColor.value
                drawRect(color = restColor.copy(alpha = restColor.alpha * fillAlpha))

                val reveal = activeRevealState.value.coerceAtLeast(0f) * TOGGLE_REVEAL_OVERSCAN
                if (reveal > 0f) {
                    val revealColor = latestActiveColor.value
                    val revealSize = Size(size.width * reveal, size.height * reveal)
                    val revealRadius = (cornerRadiusState.value.toPx() * reveal)
                        .coerceIn(0f, revealSize.minDimension / 2f)
                    drawRoundRect(
                        color = revealColor.copy(alpha = revealColor.alpha * fillAlpha),
                        topLeft = Offset(
                            x = (size.width - revealSize.width) / 2f,
                            y = (size.height - revealSize.height) / 2f
                        ),
                        size = revealSize,
                        cornerRadius = CornerRadius(revealRadius)
                    )
                }
            }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    alpha = lerp(0.38f, 1f, enabledFractionState.value)
                    val scale = contentScaleState.value
                    scaleX = scale
                    scaleY = scale
                }
                .padding(horizontal = 10.dp)
        ) {
            content(showActiveColors)
        }
    }
}
```

### Step 10. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

Replace the whole private composable `FullPlayerLandscapeContent`, from the line `private fun FullPlayerLandscapeContent(` to its closing brace, with the code below.
Keep the annotation lines above it and the declaration after it unchanged.

```kotlin
private fun FullPlayerLandscapeContent(
    paddingValues: PaddingValues,
    layoutMetrics: NowPlayingLayoutMetrics,
    activeSidePanel: NowPlayingSidePanel,
    albumCoverSection: @Composable (Modifier) -> Unit,
    songMetadataSection: @Composable () -> Unit,
    playerProgressSection: @Composable () -> Unit,
    controlsSection: @Composable () -> Unit,
    sidePanelContent: @Composable (NowPlayingSidePanel, Modifier) -> Unit
) {
    val windowInfo = LocalPixelPlayWindowInfo.current
    val spacing = LocalSpacing.current
    val motionScheme = MaterialTheme.motionScheme
    val isLargeTablet = windowInfo.widthTier.ordinal >= WindowWidthTier.LARGE.ordinal
    val isSplitPanelOpen =
        layoutMetrics.supportsInlineSidePanel && activeSidePanel != NowPlayingSidePanel.NONE
    val statusBarTopPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentTopPad = maxOf(paddingValues.calculateTopPadding(), statusBarTopPad + 8.dp)
    val contentBottomPad = maxOf(paddingValues.calculateBottomPadding(), navBarBottomPad + 8.dp)
    // Mirror the top bar height at the bottom so the two columns stay centered on the screen, but only
    // when that leaves enough height for full-size album art.
    val centersOnScreen = layoutMetrics.mode == NowPlayingLayoutMode.TABLET_LANDSCAPE_FULLSCREEN &&
        windowInfo.heightDp.dp - contentTopPad * 2 >= layoutMetrics.albumArtMaxSize

    // Single owner of the open/close motion: art, controls and panel all follow this value.
    val splitProgress = remember { Animatable(if (isSplitPanelOpen) 1f else 0f) }
    // Keeps the last panel on screen until it has slid out.
    var isPanelRetained by remember { mutableStateOf(isSplitPanelOpen) }
    var lastSidePanel by remember { mutableStateOf(activeSidePanel) }
    LaunchedEffect(activeSidePanel) {
        if (activeSidePanel != NowPlayingSidePanel.NONE) lastSidePanel = activeSidePanel
    }
    LaunchedEffect(isSplitPanelOpen) {
        if (isSplitPanelOpen) isPanelRetained = true
        splitProgress.animateTo(
            targetValue = if (isSplitPanelOpen) 1f else 0f,
            animationSpec = motionScheme.defaultSpatialSpec()
        )
        if (!isSplitPanelOpen) isPanelRetained = false
    }
    val visibleSidePanel = if (isSplitPanelOpen) activeSidePanel else lastSidePanel

    NowPlayingSplitLayout(
        isOpen = isSplitPanelOpen,
        progressProvider = { splitProgress.value },
        horizontalPad = if (isLargeTablet) spacing.xxxl else 24.dp,
        columnGap = if (isLargeTablet) spacing.xxxl else 16.dp,
        deckSpacing = layoutMetrics.deckSpacing,
        artMaxSize = layoutMetrics.albumArtMaxSize,
        closedBottomPad = if (centersOnScreen) maxOf(contentTopPad, contentBottomPad) else contentBottomPad,
        openBottomPad = contentBottomPad,
        albumCover = albumCoverSection,
        songMetadata = songMetadataSection,
        playerProgress = playerProgressSection,
        controls = controlsSection,
        sidePanel = if (isSplitPanelOpen || isPanelRetained) {
            { panelModifier -> sidePanelContent(visibleSidePanel, panelModifier) }
        } else {
            null
        },
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentTopPad)
    )
}
```

## Check

1. `movableSongMetadata`, `panelEnterProgress` and `isSplitPanelOpen) {` followed by a two-column `Row` no longer occur in `FullPlayerContent.kt`.
2. `if (active) activeContentColor` and `segmentActiveFraction` no longer occur in `ToggleSegmentButton.kt`.
3. The build, the unit tests and `scripts/check-standards.sh` are run separately by the person who gave you this file.

## Report

List every file you changed and every step that did not match. Nothing else.
