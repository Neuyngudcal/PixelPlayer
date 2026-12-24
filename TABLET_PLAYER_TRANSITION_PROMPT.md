# Fix: tablet player buttons jump and the player looks shrunk while switching card <-> fullscreen

You are editing the PixelPlayer Android app (Kotlin, Jetpack Compose). Read `AGENTS.md` first (Step 4 and Step 5 apply).
Apply the steps below exactly, in order. The same edits were already compiled and tested on a copy of this project.

## Cause

1. `FullPlayerContent.kt` swaps two different layouts at 52% of the morph. The outgoing and incoming layouts have their
   buttons in different places, and the fade around the swap only goes down to 15% opacity.
2. The content is re-measured at the changing sheet width on every frame, so all buttons stretch and slide.
3. The card has a `TopAppBar`; fullscreen has a second button row in another place and order. Both are visible for a few frames.
4. The fullscreen layout appears while the sheet covers only about 3/4 of the screen, with an extra 0.97 scale, then grows.

## Fix

- One `TopAppBar` for both modes. Cast and expand/dock stay at the same screen position.
- Each layout is measured once at its final size and pinned to its final position; only the sheet edge moves.
- Fade-through: old content is fully gone before the new content starts to show. No extra scale.

## Rules

- Change only the files named below. The working tree has other uncommitted changes: keep them. Do not run `git add`, `git commit`,
  `git checkout`, `git restore`, `git stash`, `git reset` or `git clean`, and do not create a branch.
- Each FIND text occurs exactly once in its file. If one does not match, stop and report it; do not guess.
- Keep the CRLF line endings of the existing files, and use CRLF in the new files.
- Do not reformat, rename or "improve" anything else. Do not run any shell command (no git, sed,
  python, grep or Gradle): the session cannot approve commands. Use only your file viewing, searching and editing tools.

## New files

### Step 1. Create `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/PlayerModeHandoff.kt`

```kotlin
package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt

/**
 * Final on-screen bounds of the two tablet Now Playing modes. Constant while the sheet morphs, so
 * each layout can be measured once at its final size and stay still while the sheet edge moves.
 */
@Immutable
internal data class PlayerModeHandoffBounds(
    val dockedWidthPx: Float,
    val dockedHeightPx: Float,
    val dockedTopMarginPx: Float,
    val dockedEndMarginPx: Float,
    val fullWidthPx: Float,
    val fullHeightPx: Float
)

/** Fraction of the docked -> fullscreen morph at which the inner layout is swapped. */
internal const val PLAYER_MODE_SWAP_FRACTION = 0.5f

/** Length of each fade, as a fraction of the morph. The gap to the swap point keeps the swap unseen. */
private const val PLAYER_MODE_FADE_LENGTH = 0.45f

/**
 * Fade-through: the outgoing layout reaches 0 before [PLAYER_MODE_SWAP_FRACTION] and the incoming
 * one starts from 0 after it, so the two layouts are never visible together.
 */
internal fun playerModeHandoffAlpha(fullScreenFraction: Float, isFullscreenLayout: Boolean): Float {
    val fraction = fullScreenFraction.coerceIn(0f, 1f)
    val distanceFromRest = if (isFullscreenLayout) 1f - fraction else fraction
    val progress = (1f - distanceFromRest / PLAYER_MODE_FADE_LENGTH).coerceIn(0f, 1f)
    return progress * progress * (3f - 2f * progress)
}

/** Offset, inside the morphing sheet, that keeps a layout at its final position on screen. */
internal fun playerModeHandoffOffset(
    bounds: PlayerModeHandoffBounds,
    fullScreenFraction: Float,
    isFullscreenLayout: Boolean
): IntOffset {
    val fraction = fullScreenFraction.coerceIn(0f, 1f)
    val dockedStart = bounds.fullWidthPx - bounds.dockedEndMarginPx - bounds.dockedWidthPx
    val sheetStart = lerp(dockedStart, 0f, fraction)
    val sheetTop = lerp(bounds.dockedTopMarginPx, 0f, fraction)
    val targetStart = if (isFullscreenLayout) 0f else dockedStart
    val targetTop = if (isFullscreenLayout) 0f else bounds.dockedTopMarginPx
    return IntOffset(
        x = (targetStart - sheetStart).roundToInt(),
        y = (targetTop - sheetTop).roundToInt()
    )
}

/** Measures the content at the final size of its own mode and pins it to its final position. */
internal fun Modifier.playerModeHandoffBounds(
    bounds: PlayerModeHandoffBounds?,
    isFullscreenLayout: Boolean,
    fullScreenFractionProvider: () -> Float
): Modifier = if (bounds == null) {
    this
} else {
    layout { measurable, constraints ->
        val width = if (isFullscreenLayout) bounds.fullWidthPx else bounds.dockedWidthPx
        val height = if (isFullscreenLayout) bounds.fullHeightPx else bounds.dockedHeightPx
        val placeable = measurable.measure(
            Constraints.fixed(
                width = width.roundToInt().coerceAtLeast(1),
                height = height.roundToInt().coerceAtLeast(1)
            )
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.placeRelative(
                playerModeHandoffOffset(bounds, fullScreenFractionProvider(), isFullscreenLayout)
            )
        }
    }
}

/** Draw-phase fade for the parts that differ between the two modes. */
internal fun Modifier.playerModeHandoffFade(
    enabled: Boolean,
    isFullscreenLayout: Boolean,
    fullScreenFractionProvider: () -> Float
): Modifier = if (!enabled) {
    this
} else {
    graphicsLayer {
        alpha = playerModeHandoffAlpha(fullScreenFractionProvider(), isFullscreenLayout)
    }
}
```

### Step 2. Create `app/src/test/java/com/theveloper/pixelplay/presentation/components/player/PlayerModeHandoffTest.kt`

```kotlin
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
```

## Edits

### Step 3. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/NowPlayingAmbientBackdrop.kt`

FIND:
```kotlin
    focalCenterXFraction: Float = 0.28f,
    focalCenterYFraction: Float = 0.42f
```
REPLACE WITH:
```kotlin
    focalCenterXFraction: () -> Float = { 0.28f },
    focalCenterYFraction: () -> Float = { 0.42f }
```

### Step 4. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/NowPlayingAmbientBackdrop.kt`

FIND (part of a line):
```kotlin
x = w * focalCenterXFraction.coerceIn
```
REPLACE WITH:
```kotlin
x = w * focalCenterXFraction().coerceIn
```

### Step 5. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/NowPlayingAmbientBackdrop.kt`

FIND (part of a line):
```kotlin
y = h * focalCenterYFraction.coerceIn
```
REPLACE WITH:
```kotlin
y = h * focalCenterYFraction().coerceIn
```

### Step 6. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/NowPlayingLayoutPolicy.kt`

FIND:
```kotlin
            mode = NowPlayingLayoutMode.TABLET_LANDSCAPE_FULLSCREEN,
            showTopUtilityBar = false,
```
REPLACE WITH:
```kotlin
            mode = NowPlayingLayoutMode.TABLET_LANDSCAPE_FULLSCREEN,
            showTopUtilityBar = true,
```

### Step 7. `app/src/test/java/com/theveloper/pixelplay/presentation/components/player/NowPlayingLayoutPolicyTest.kt`

FIND:
```kotlin
        assertFalse(fullscreenMetrics.showTopUtilityBar)
```
REPLACE WITH:
```kotlin
        assertTrue(fullscreenMetrics.showTopUtilityBar)
```

### Step 8. `app/src/main/java/com/theveloper/pixelplay/presentation/components/scoped/SheetVisualState.kt`

FIND:
```kotlin
import com.theveloper.pixelplay.data.preferences.NavBarStyle
```
REPLACE WITH:
```kotlin
import com.theveloper.pixelplay.data.preferences.NavBarStyle
import com.theveloper.pixelplay.presentation.components.player.PlayerModeHandoffBounds
```

### Step 9. `app/src/main/java/com/theveloper/pixelplay/presentation/components/scoped/SheetVisualState.kt`

FIND:
```kotlin
    val targetExpandedHeightPxProvider: () -> Float
)
```
REPLACE WITH:
```kotlin
    val targetExpandedHeightPxProvider: () -> Float,
    /** Resting bounds of both tablet modes; null when the window has no Side-Docked mode. */
    val modeHandoffBounds: PlayerModeHandoffBounds?
)
```

### Step 10. `app/src/main/java/com/theveloper/pixelplay/presentation/components/scoped/SheetVisualState.kt`

FIND:
```kotlin
    val playerContentAreaHeightPxProvider: () -> Float = remember(
```
REPLACE WITH:
```kotlin
    val modeHandoffBounds = remember(
        supportsSideDockedMode,
        containerWidthPx,
        containerHeightPx,
        miniHeightPx,
        sideDockedWidthPx,
        sideDockedEndMarginPx,
        sideDockedTopMarginPx,
        sideDockedBottomMarginPx
    ) {
        if (!supportsSideDockedMode || containerWidthPx <= 0f) {
            null
        } else {
            PlayerModeHandoffBounds(
                dockedWidthPx = sideDockedWidthPx.coerceAtMost(
                    (containerWidthPx - sideDockedEndMarginPx * 2f).coerceAtLeast(1f)
                ),
                dockedHeightPx = (containerHeightPx - sideDockedTopMarginPx - sideDockedBottomMarginPx)
                    .coerceAtLeast(miniHeightPx),
                dockedTopMarginPx = sideDockedTopMarginPx,
                dockedEndMarginPx = sideDockedEndMarginPx,
                fullWidthPx = containerWidthPx,
                fullHeightPx = containerHeightPx
            )
        }
    }

    val playerContentAreaHeightPxProvider: () -> Float = remember(
```

### Step 11. `app/src/main/java/com/theveloper/pixelplay/presentation/components/scoped/SheetVisualState.kt`

FIND:
```kotlin
        targetExpandedHeightPxProvider = targetExpandedHeightPxProvider
    )
```
REPLACE WITH:
```kotlin
        targetExpandedHeightPxProvider = targetExpandedHeightPxProvider,
        modeHandoffBounds = modeHandoffBounds
    )
```

### Step 12. `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetLayers.kt`

FIND:
```kotlin
import com.theveloper.pixelplay.presentation.components.player.FullPlayerContent
```
REPLACE WITH:
```kotlin
import com.theveloper.pixelplay.presentation.components.player.FullPlayerContent
import com.theveloper.pixelplay.presentation.components.player.PlayerModeHandoffBounds
```

### Step 13. `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetLayers.kt`

FIND (the last line is only the start of that line):
```kotlin
    fullScreenFractionProvider: () -> Float = { 1f },
    onOverlayVisibilityChanged
```
REPLACE WITH:
```kotlin
    fullScreenFractionProvider: () -> Float = { 1f },
    modeHandoffBounds: PlayerModeHandoffBounds? = null,
    onOverlayVisibilityChanged
```

### Step 14. `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetLayers.kt`

FIND:
```kotlin
                        fullScreenFractionProvider = fullScreenFractionProvider,
```
REPLACE WITH:
```kotlin
                        fullScreenFractionProvider = fullScreenFractionProvider,
                        modeHandoffBounds = modeHandoffBounds,
```

### Step 15. `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetV2.kt`

FIND:
```kotlin
                                fullScreenFractionProvider = fullScreenFractionProvider,
                                onOverlayVisibilityChanged = { isFullPlayerInternalOverlayOpen = it }
```
REPLACE WITH:
```kotlin
                                fullScreenFractionProvider = fullScreenFractionProvider,
                                modeHandoffBounds = sheetVisualState.modeHandoffBounds,
                                onOverlayVisibilityChanged = { isFullPlayerInternalOverlayOpen = it }
```

### Step 16. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND (the last line is only the start of that line):
```kotlin
fun FullPlayerContent(
    currentSong
```
REPLACE WITH:
```kotlin
internal fun FullPlayerContent(
    currentSong
```

### Step 17. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND (the last line is only the start of that line):
```kotlin
    fullScreenFractionProvider: () -> Float = { 1f },
    onOverlayVisibilityChanged
```
REPLACE WITH:
```kotlin
    fullScreenFractionProvider: () -> Float = { 1f },
    modeHandoffBounds: PlayerModeHandoffBounds? = null,
    onOverlayVisibilityChanged
```

### Step 18. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
    // Gate the internal layout swap at 52% of fullScreenFraction so 2-column landscape UI never
    // crushes into 408dp on Frame 1 of expand, and portrait card UI never floats in 1280dp on Frame 1 of collapse.
```
REPLACE WITH:
```kotlin
    // The inner layout is swapped mid-morph, while both layouts are faded out (see PlayerModeHandoff.kt).
```

### Step 19. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND (part of a line):
```kotlin
fullScreenFractionProvider() >= 0.52f
```
REPLACE WITH:
```kotlin
fullScreenFractionProvider() >= PLAYER_MODE_SWAP_FRACTION
```

### Step 20. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
    LaunchedEffect(layoutMetrics.supportsInlineSidePanel, tabletDisplayMode) {
        if ((!layoutMetrics.supportsInlineSidePanel || tabletDisplayMode != TabletPlayerDisplayMode.FULLSCREEN) &&
            activeSidePanel != NowPlayingSidePanel.NONE
        ) {
```
REPLACE WITH:
```kotlin
    // Closes with the layout swap (not on the tap) so the split panel never re-lays out while visible.
    LaunchedEffect(layoutMetrics.supportsInlineSidePanel) {
        if (!layoutMetrics.supportsInlineSidePanel && activeSidePanel != NowPlayingSidePanel.NONE) {
```

### Step 21. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
    val latestAmbientSchemeState = rememberUpdatedState(LocalMaterialTheme.current)

    Scaffold(
        containerColor = Color.Transparent,
        modifier = Modifier
            .nowPlayingAmbientBackdrop(
                colorSchemeProvider = { latestAmbientSchemeState.value },
                isDarkTheme = isDarkTheme,
                focalCenterXFraction = if (isLandscape) 0.26f else 0.50f,
                focalCenterYFraction = if (isLandscape) 0.50f else 0.32f
            ),
```
REPLACE WITH:
```kotlin
    val latestAmbientSchemeState = rememberUpdatedState(LocalMaterialTheme.current)
    val isFullscreenLayout = effectiveDisplayMode == TabletPlayerDisplayMode.FULLSCREEN
    val hasModeHandoff = modeHandoffBounds != null
    // The glow follows the morph instead of jumping when the inner layout is swapped.
    val landscapeGlowFractionProvider: () -> Float = {
        when {
            hasModeHandoff && windowInfo.useTwoColumnPlayer -> fullScreenFractionProvider().coerceIn(0f, 1f)
            isLandscape -> 1f
            else -> 0f
        }
    }
    val handoffFade = Modifier.playerModeHandoffFade(
        enabled = hasModeHandoff,
        isFullscreenLayout = isFullscreenLayout,
        fullScreenFractionProvider = fullScreenFractionProvider
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .nowPlayingAmbientBackdrop(
                colorSchemeProvider = { latestAmbientSchemeState.value },
                isDarkTheme = isDarkTheme,
                focalCenterXFraction = {
                    androidx.compose.ui.util.lerp(0.50f, 0.26f, landscapeGlowFractionProvider())
                },
                focalCenterYFraction = {
                    androidx.compose.ui.util.lerp(0.32f, 0.50f, landscapeGlowFractionProvider())
                }
            )
    )

    Scaffold(
        containerColor = Color.Transparent,
        modifier = Modifier.playerModeHandoffBounds(
            bounds = modeHandoffBounds,
            isFullscreenLayout = isFullscreenLayout,
            fullScreenFractionProvider = fullScreenFractionProvider
        ),
```

### Step 22. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
                TopAppBar(
                    modifier = Modifier.graphicsLayer {
                        val fraction = expansionFractionProvider()
                        val startThreshold = 0f
                        val endThreshold = 1f
                        alpha = ((fraction - startThreshold) / (endThreshold - startThreshold)).coerceIn(0f, 1f)
                    },
                    windowInsets = if (keepSideDockedHeaderChrome) WindowInsets(0, 0, 0, 0) else TopAppBarDefaults.windowInsets,
```
REPLACE WITH:
```kotlin
                // One bar for both tablet modes: in fullscreen it gets the docked card's margins, so the
                // cast and expand/dock buttons stay at the same screen position during the whole morph.
                val alignsWithDockedCard = modeHandoffBounds != null && isFullscreenLayout
                val dockedCardPadding = if (modeHandoffBounds != null && isFullscreenLayout) {
                    with(LocalDensity.current) {
                        PaddingValues(
                            start = modeHandoffBounds.dockedEndMarginPx.toDp(),
                            top = modeHandoffBounds.dockedTopMarginPx.toDp(),
                            end = modeHandoffBounds.dockedEndMarginPx.toDp()
                        )
                    }
                } else {
                    PaddingValues(0.dp)
                }
                TopAppBar(
                    modifier = Modifier
                        .padding(dockedCardPadding)
                        .graphicsLayer {
                            alpha = expansionFractionProvider().coerceIn(0f, 1f)
                        },
                    windowInsets = if (keepSideDockedHeaderChrome || alignsWithDockedCard) {
                        WindowInsets(0, 0, 0, 0)
                    } else {
                        TopAppBarDefaults.windowInsets
                    },
```

### Step 23. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
                                // Keep the queue title stable while the tablet TopAppBar exits into
                                // fullscreen landscape so it never flashes "Now Playing" mid-morph.
```
REPLACE WITH:
```kotlin
                                // Both tablet landscape modes show the queue name, so the title never
                                // flashes "Now Playing" mid-morph.
```

### Step 24. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND (the last line is only the start of that line):
```kotlin
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        modifier = Modifier.padding(start = if
```
REPLACE WITH:
```kotlin
                                Row(
                                    modifier = handoffFade,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        modifier = Modifier.padding(start = if
```

### Step 25. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
                        Box(
                            modifier = Modifier
                                .width(59.dp)
```
REPLACE WITH:
```kotlin
                        Box(
                            modifier = handoffFade
                                .width(59.dp)
```

### Step 26. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
                            // Queue Button (omitted in Side-Docked Phone Card and exiting tablet header)
```
REPLACE WITH:
```kotlin
                            // Queue Button (omitted in both tablet landscape modes)
```

### Step 27. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
                .fillMaxSize()
                .graphicsLayer {
                    // Tight M3 Expressive handoff dip centered at the 52% deck swap threshold so the
                    // portrait-card <-> 2-column-landscape switch never flashes a prolonged blank slab.
                    if (boundsSpec.supportsSideDockedMode) {
                        val f = fullScreenFractionProvider().coerceIn(0f, 1f)
                        if (f > 0.005f && f < 0.995f) {
                            val distFromSwap = kotlin.math.abs(f - 0.52f)
                            val dipProgress = (1f - (distFromSwap / 0.10f)).coerceIn(0f, 1f)
                            val smoothDip = dipProgress * dipProgress * (3f - 2f * dipProgress)
                            alpha = 1f - (smoothDip * 0.85f)
                            val handoffScale = 1f - (smoothDip * 0.03f)
                            scaleX = handoffScale
                            scaleY = handoffScale
                        }
                    }
                }
```
REPLACE WITH:
```kotlin
                .fillMaxSize()
                .then(handoffFade)
```

### Step 28. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
                    tabletUtilityButtons = if (layoutMetrics.mode == NowPlayingLayoutMode.TABLET_LANDSCAPE_FULLSCREEN) {
                        {
                            TabletFullscreenUtilityButtons(
                                castIconRes = landscapeCastIconRes,
                                castContentDescriptionRes = landscapeCastDescRes,
                                supportsSideDockedMode = layoutMetrics.supportsSideDockedMode,
                                onShowCastClicked = onShowCastClicked,
                                onToggleTabletDisplayMode = onToggleTabletDisplayMode,
                                onCollapse = onCollapse
                            )
                        }
                    } else {
                        null
                    },
```
REPLACE WITH: nothing (delete it)

### Step 29. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
    tabletUtilityButtons: (@Composable () -> Unit)? = null,
```
REPLACE WITH: nothing (delete it)

### Step 30. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
    val latestUtilityButtons by rememberUpdatedState(tabletUtilityButtons)
```
REPLACE WITH: nothing (delete it)

### Step 31. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
    val movableUtilityButtons = remember {
        movableContentOf {
            latestUtilityButtons?.invoke()
        }
    }
```
REPLACE WITH: nothing (delete it)

### Step 32. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin

                if (tabletUtilityButtons != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = horizontalPad, top = 4.dp)
                    ) {
                        movableUtilityButtons()
                    }
                }
```
REPLACE WITH: nothing (delete it)

### Step 33. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
                    if (tabletUtilityButtons != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            movableUtilityButtons()
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

```
REPLACE WITH: nothing (delete it)

### Step 34. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND (part of a line):
```kotlin
(Left: Top utility bar + Large 1:1 album art
```
REPLACE WITH:
```kotlin
(Left: Large 1:1 album art
```

### Step 35. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
import androidx.compose.ui.platform.LocalContext
```
REPLACE WITH:
```kotlin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
```

### Step 36. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND (the last line is only the start of that line):
```kotlin
    val navBarBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val latestSongMetadataSection
```
REPLACE WITH:
```kotlin
    val navBarBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentTopPad = maxOf(paddingValues.calculateTopPadding(), statusBarTopPad + 8.dp)
    val contentBottomPad = maxOf(paddingValues.calculateBottomPadding(), navBarBottomPad + 8.dp)
    // Mirror the top bar height at the bottom so the two columns stay centered on the screen, but only
    // when that leaves enough height for full-size album art.
    val centersOnScreen = layoutMetrics.mode == NowPlayingLayoutMode.TABLET_LANDSCAPE_FULLSCREEN &&
        !isSplitPanelOpen &&
        windowInfo.heightDp.dp - contentTopPad * 2 >= layoutMetrics.albumArtMaxSize

    val latestSongMetadataSection
```

### Step 37. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:
```kotlin
                top = maxOf(paddingValues.calculateTopPadding(), statusBarTopPad + 8.dp),
                bottom = maxOf(paddingValues.calculateBottomPadding(), navBarBottomPad + 8.dp)
```
REPLACE WITH:
```kotlin
                top = contentTopPad,
                bottom = if (centersOnScreen) maxOf(contentTopPad, contentBottomPad) else contentBottomPad
```

### Step 38. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

Delete the whole private composable `TabletFullscreenUtilityButtons`: from its `@Composable` line to its closing brace,
plus the blank line after it. The next declaration (`SongMetadataDisplaySection`, with its annotations) must stay unchanged.

### Step 39. `docs/testing/03-player-sheet-lyrics-queue.md`

FIND (part of a line):
```text
bố cục 2 cột hiển thị `TabletFullscreenUtilityButtons` (Cast, Dock, Collapse), `BottomToggleRow`
```
REPLACE WITH:
```text
bố cục 2 cột dùng chung một `TopAppBar` với thẻ dock (Collapse bên trái; Cast, Dock bên phải, hai nút này không đổi vị trí khi chuyển chế độ), `BottomToggleRow`
```

## Check

1. `TabletFullscreenUtilityButtons`, `movableUtilityButtons`, `tabletUtilityButtons`, `handoffScale` and `0.52f` no longer occur in
   `FullPlayerContent.kt`.
2. The build, the unit tests and `scripts/check-standards.sh` are run separately by the person who gave you this file.

## Report

List every file you changed and every step that did not match. Nothing else.
