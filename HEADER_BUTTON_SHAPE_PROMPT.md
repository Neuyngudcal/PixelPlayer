# Fix: header icon buttons in Now Playing are cut into a wrong shape

You are editing the PixelPlayer Android app (Kotlin, Jetpack Compose). Read `AGENTS.md` first (Step 3 and Step 5 apply).
Apply the steps below exactly, in order. The same edits were already compiled on a copy of this project.

## Cause

`IconButton` clips its whole content to `IconButtonDefaults.standardShape`, which is a circle. The header puts a 46 x 42 dp connected
segment (6 dp inner corners) inside a 48 dp `IconButton`, so the circle cuts the inner corners off. The segment looks like a deformed
circle instead of the trailing half of a connected button group. The same nesting is used by the queue button and by the
compact phone landscape row.

The fix lets the button container itself carry the segment shape, with the official Material 3 connected button group shapes.

## Rules

- Change only the two files named below. Do not reformat, rename or "improve" anything else.
- Each FIND text occurs exactly once in the file. If one does not match, stop and report it; do not guess.
- Do not touch the round `IconButton`s (collapse button, portrait lyrics button): a circle inside a circle is correct.
- Do not change colors, callbacks, string resources or the cast label logic.
- Use LF line endings.

## Steps

### Step 1. Create `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/ConnectedHeaderButton.kt`

```kotlin
package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize

internal enum class ConnectedHeaderPosition { LEADING, MIDDLE, TRAILING }

/**
 * One segment of a connected icon button group in the player header.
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
    val segmentShapes = when (position) {
        ConnectedHeaderPosition.LEADING -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        ConnectedHeaderPosition.MIDDLE -> ButtonGroupDefaults.connectedMiddleButtonShapes()
        ConnectedHeaderPosition.TRAILING -> ButtonGroupDefaults.connectedTrailingButtonShapes()
    }
    FilledIconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(
            shape = segmentShapes.shape,
            pressedShape = segmentShapes.pressedShape
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(visualSize),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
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

### Step 3. Imports: interaction

FIND:

```kotlin
import androidx.compose.foundation.interaction.MutableInteractionSource
```

REPLACE WITH:

```kotlin
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
```

### Step 4. Imports: DpSize

FIND:

```kotlin
import androidx.compose.ui.unit.dp
```

REPLACE WITH:

```kotlin
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
```

### Step 5. End margin

FIND:

```kotlin
                                .padding(end = 11.dp),
```

REPLACE WITH:

```kotlin
                                .padding(end = 14.dp),
```

### Step 6. Cast inner corner

FIND:

```kotlin
                            val castCornersCompact = 6.dp
```

REPLACE WITH:

```kotlin
                            val castInteractionSource = remember { MutableInteractionSource() }
                            val isCastPressed by castInteractionSource.collectIsPressedAsState()
                            val castCornersCompact = if (isCastPressed) 4.dp else 8.dp
```

### Step 7. Cast click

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

### Step 8. Cast width

FIND:

```kotlin
                                            min = 46.dp,
```

REPLACE WITH:

```kotlin
                                            min = 48.dp,
```

### Step 9. Cast icon centering

FIND:

```kotlin
.padding(start = 13.dp)
```

REPLACE WITH:

```kotlin
.padding(start = 12.dp)
```

### Step 10. Portrait queue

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

### Step 11. Expand / dock (the circled button)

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

### Step 12. Compact landscape cast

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

### Step 13. Compact landscape lyrics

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

### Step 14. Compact landscape queue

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
   one pill with 2 dp gaps, and pressing a segment must tighten its inner corners.

## Report

List every file you changed, every step that did not match, and which checks you ran. Nothing else.
