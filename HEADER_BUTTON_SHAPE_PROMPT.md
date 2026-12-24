# Fix: header icon buttons in Now Playing are cut into a wrong shape

You are editing the PixelPlayer Android app (Kotlin, Jetpack Compose). Read `AGENTS.md` first (Step 3 and Step 5 apply).
Apply the steps below exactly, in order. The same edits were already compiled on a copy of this project.

## Cause

`IconButton` clips its whole content to `IconButtonDefaults.standardShape`, which is a circle. The header puts a 46 x 42 dp connected
segment (6 dp inner corners) inside a 48 dp `IconButton`, so the circle cuts the inner corners off. The segment looks like a deformed
circle instead of the trailing half of a connected button group. The same nesting is used by the queue button and by the
compact phone landscape row.

The fix lets the button container itself carry the segment shape, with the corner sizes of the Material 3
connected button group. On tap the inner corners tighten from 8 dp to 4 dp, then spring back to the resting shape. The shape never stays
changed after a tap: these are action buttons, not toggles.

## Rules

- Change only the two files named below. Do not reformat, rename or "improve" anything else.
- Each FIND text occurs exactly once in the file. If one does not match, stop and report it; do not guess.
- Do not touch the round `IconButton`s (collapse button, portrait lyrics button): a circle inside a circle is correct.
- Do not add a selected or checked shape to any segment.
- Do not change colors, callbacks, string resources or the cast label logic.
- Use LF line endings.

## Steps

### Step 1. Create `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/ConnectedHeaderButton.kt`

```kotlin
package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

internal enum class ConnectedHeaderPosition { LEADING, MIDDLE, TRAILING }

/** Inner corner sizes of the Material 3 connected button group. */
internal val ConnectedInnerCorner: Dp = 8.dp
internal val ConnectedInnerCornerPressed: Dp = 4.dp

/** How long the pressed shape stays after release, so that a quick tap still plays the full morph. */
private const val PRESS_HOLD_MILLIS = 120L

/** Pressed state for the shape morph: true on press, false again [PRESS_HOLD_MILLIS] after release. */
@Composable
internal fun InteractionSource.collectMorphPressedAsState(): State<Boolean> {
    val isPressed = remember(this) { mutableStateOf(false) }
    LaunchedEffect(this) {
        interactions.collectLatest { interaction ->
            when (interaction) {
                is PressInteraction.Press -> isPressed.value = true
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    delay(PRESS_HOLD_MILLIS)
                    isPressed.value = false
                }
            }
        }
    }
    return isPressed
}

/**
 * One segment of a connected icon button group in the player header. Pressing it tightens the inner
 * corners, then they spring back to the resting shape.
 *
 * The button container itself carries the segment shape. Do not nest a shaped box inside a plain
 * `IconButton` instead: `IconButton` clips its content to a circle, which cuts the inner corners.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ConnectedHeaderButton(
    onClick: () -> Unit,
    position: ConnectedHeaderPosition,
    containerColor: Color,
    contentColor: Color,
    visualSize: DpSize,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectMorphPressedAsState()
    val innerCorner by animateDpAsState(
        targetValue = if (isPressed) ConnectedInnerCornerPressed else ConnectedInnerCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "connectedHeaderInnerCorner"
    )
    val inner = CornerSize(innerCorner.coerceAtLeast(0.dp))
    val outer = CornerSize(percent = 50)
    val start = if (position == ConnectedHeaderPosition.LEADING) outer else inner
    val end = if (position == ConnectedHeaderPosition.TRAILING) outer else inner

    FilledIconButton(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(visualSize),
        shape = RoundedCornerShape(topStart = start, topEnd = end, bottomEnd = end, bottomStart = start),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        interactionSource = interactionSource,
        content = content
    )
}
```

All following steps edit `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`.

### Step 2. Imports: ripple

FIND:

```kotlin
import androidx.compose.foundation.clickable
```

REPLACE WITH:

```kotlin
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
```

### Step 3. Imports: DpSize

FIND:

```kotlin
import androidx.compose.ui.unit.dp
```

REPLACE WITH:

```kotlin
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
```

### Step 4. End margin

FIND:

```kotlin
                                .padding(end = 11.dp),
```

REPLACE WITH:

```kotlin
                                .padding(end = 14.dp),
```

### Step 5. Cast inner corner

FIND:

```kotlin
                            val castCornersCompact = 6.dp
```

REPLACE WITH:

```kotlin
                            val castInteractionSource = remember { MutableInteractionSource() }
                            val isCastPressed by castInteractionSource.collectMorphPressedAsState()
                            val castCornersCompact = if (isCastPressed) ConnectedInnerCornerPressed else ConnectedInnerCorner
```

### Step 6. Cast click

FIND:

```kotlin
                                    .clickable { onShowCastClicked() },
```

REPLACE WITH:

```kotlin
                                    .clickable(
                                        interactionSource = castInteractionSource,
                                        indication = LocalIndication.current
                                    ) { onShowCastClicked() },
```

### Step 7. Cast width

FIND:

```kotlin
                                            min = 46.dp,
```

REPLACE WITH:

```kotlin
                                            min = 48.dp,
```

### Step 8. Cast icon centering

FIND:

```kotlin
.padding(start = 13.dp)
```

REPLACE WITH:

```kotlin
.padding(start = 12.dp)
```

### Step 9. Portrait queue

FIND:

```kotlin
                                IconButton(
                                    onClick = onShowQueueClicked,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(height = 42.dp, width = 46.dp)
                                            .clip(
                                                RoundedCornerShape(
                                                    topStart = 6.dp,
                                                    topEnd = if (layoutMetrics.supportsSideDockedMode) 6.dp else 50.dp,
                                                    bottomStart = 6.dp,
                                                    bottomEnd = if (layoutMetrics.supportsSideDockedMode) 6.dp else 50.dp
                                                )
                                            )
                                            .background(buttonContainerColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.rounded_queue_music_24),
                                            contentDescription = stringResource(R.string.player_cd_open_queue),
                                            tint = buttonContentColor
                                        )
                                    }
                                }
```

REPLACE WITH:

```kotlin
                                ConnectedHeaderButton(
                                    onClick = onShowQueueClicked,
                                    position = if (layoutMetrics.supportsSideDockedMode) {
                                        ConnectedHeaderPosition.MIDDLE
                                    } else {
                                        ConnectedHeaderPosition.TRAILING
                                    },
                                    containerColor = buttonContainerColor,
                                    contentColor = buttonContentColor,
                                    visualSize = DpSize(width = 48.dp, height = 42.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.rounded_queue_music_24),
                                        contentDescription = stringResource(R.string.player_cd_open_queue)
                                    )
                                }
```

### Step 10. Expand / dock (the circled button)

FIND:

```kotlin
                                IconButton(
                                    onClick = onToggleTabletDisplayMode,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(height = 42.dp, width = 46.dp)
                                            .clip(
                                                RoundedCornerShape(
                                                    topStart = 6.dp,
                                                    topEnd = 50.dp,
                                                    bottomStart = 6.dp,
                                                    bottomEnd = 50.dp
                                                )
                                            )
                                            .background(buttonContainerColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSideDockedCard) {
                                                Icons.Rounded.OpenInFull
                                            } else {
                                                Icons.Rounded.CloseFullscreen
                                            },
                                            contentDescription = stringResource(
                                                if (isSideDockedCard) {
                                                    R.string.player_mode_expand_fullscreen
                                                } else {
                                                    R.string.player_mode_dock_corner
                                                }
                                            ),
                                            tint = buttonContentColor,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
```

REPLACE WITH:

```kotlin
                                ConnectedHeaderButton(
                                    onClick = onToggleTabletDisplayMode,
                                    position = ConnectedHeaderPosition.TRAILING,
                                    containerColor = buttonContainerColor,
                                    contentColor = buttonContentColor,
                                    visualSize = DpSize(width = 48.dp, height = 42.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSideDockedCard) {
                                            Icons.Rounded.OpenInFull
                                        } else {
                                            Icons.Rounded.CloseFullscreen
                                        },
                                        contentDescription = stringResource(
                                            if (isSideDockedCard) {
                                                R.string.player_mode_expand_fullscreen
                                            } else {
                                                R.string.player_mode_dock_corner
                                            }
                                        ),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
```

### Step 11. Compact landscape cast

FIND:

```kotlin
                    IconButton(
                        onClick = onShowCastClicked,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(height = 40.dp, width = 40.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 50.dp,
                                        topEnd = 6.dp,
                                        bottomStart = 50.dp,
                                        bottomEnd = 6.dp
                                    )
                                )
                                .background(chipColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(castIconRes),
                                contentDescription = stringResource(castContentDescriptionRes),
                                tint = chipContentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
```

REPLACE WITH:

```kotlin
                    ConnectedHeaderButton(
                        onClick = onShowCastClicked,
                        position = ConnectedHeaderPosition.LEADING,
                        containerColor = chipColor,
                        contentColor = chipContentColor,
                        visualSize = DpSize(width = 46.dp, height = 40.dp)
                    ) {
                        Icon(
                            painter = painterResource(castIconRes),
                            contentDescription = stringResource(castContentDescriptionRes),
                            modifier = Modifier.size(20.dp)
                        )
                    }
```

### Step 12. Compact landscape lyrics

FIND:

```kotlin
                    IconButton(
                        onClick = onClickLyrics,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(height = 40.dp, width = 42.dp)
                                .clip(ShapeCache.smooth6)
                                .background(chipColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.rounded_lyrics_24),
                                contentDescription = stringResource(R.string.common_lyrics),
                                tint = chipContentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
```

REPLACE WITH:

```kotlin
                    ConnectedHeaderButton(
                        onClick = onClickLyrics,
                        position = ConnectedHeaderPosition.MIDDLE,
                        containerColor = chipColor,
                        contentColor = chipContentColor,
                        visualSize = DpSize(width = 46.dp, height = 40.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.rounded_lyrics_24),
                            contentDescription = stringResource(R.string.common_lyrics),
                            modifier = Modifier.size(20.dp)
                        )
                    }
```

### Step 13. Compact landscape queue

FIND:

```kotlin
                    IconButton(
                        onClick = onClickQueue,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(height = 40.dp, width = 42.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 6.dp,
                                        topEnd = 50.dp,
                                        bottomStart = 6.dp,
                                        bottomEnd = 50.dp
                                    )
                                )
                                .background(chipColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.rounded_queue_music_24),
                                contentDescription = stringResource(R.string.player_cd_open_queue),
                                tint = chipContentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
```

REPLACE WITH:

```kotlin
                    ConnectedHeaderButton(
                        onClick = onClickQueue,
                        position = ConnectedHeaderPosition.TRAILING,
                        containerColor = chipColor,
                        contentColor = chipContentColor,
                        visualSize = DpSize(width = 46.dp, height = 40.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.rounded_queue_music_24),
                            contentDescription = stringResource(R.string.player_cd_open_queue),
                            modifier = Modifier.size(20.dp)
                        )
                    }
```

## Check

1. `ConnectedHeaderButton(` occurs exactly 5 times in `FullPlayerContent.kt`.
2. `width = 46.dp)` followed by `.clip(` no longer occurs in `FullPlayerContent.kt`.
3. If you can run commands: `./gradlew :app:compileDebugKotlin` and `scripts/check-standards.sh`. If you cannot, say so.
4. On a device, look at the header in: tablet docked card, tablet fullscreen, phone portrait, phone landscape. Each group must read as
   one pill with 2 dp gaps, and a tap must tighten the inner corners and then return them to the resting shape.

## Report

List every file you changed, every step that did not match, and which checks you ran. Nothing else.
