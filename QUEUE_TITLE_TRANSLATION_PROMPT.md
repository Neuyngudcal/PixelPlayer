# Fix: the queue title shows "All Songs" in English in every language

You are editing the PixelPlayer Android app (Kotlin, Jetpack Compose). Apply the steps below exactly, in order.

## Cause

The playback layer names the queue of the whole library `"All Songs"`. The top bar of the player translates that name, but the
tablet queue panel and the queue sheet print it as is.

## Rules

- Change only the files named below. Do not reformat, rename or "improve" anything else.
- Each FIND text occurs exactly once in its file. If one does not match, stop and report it; do not guess.
- Do not change the stored queue name anywhere in the view models: other code compares against it.
- Use LF line endings. Do not run any shell command. Use only your file viewing, searching and editing tools.

## Steps

### Step 1. Create `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/QueueSourceLabel.kt`

```kotlin
package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.theveloper.pixelplay.R

/** Name the playback layer gives to the queue of the whole library. It is an identifier, not UI text. */
private const val ALL_SONGS_QUEUE_NAME = "All Songs"

/** Queue name to show to the user: translates the built-in library queue, keeps every other name as is. */
@Composable
internal fun localizedQueueSourceName(queueSourceName: String): String =
    if (queueSourceName == ALL_SONGS_QUEUE_NAME) {
        stringResource(R.string.library_storage_filter_all_songs)
    } else {
        queueSourceName
    }
```

### Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`

FIND:

```kotlin
                                    if (currentQueueSourceName == "All Songs") {
                                        stringResource(R.string.library_storage_filter_all_songs)
                                    } else {
                                        currentQueueSourceName
                                    }
```

REPLACE WITH:

```kotlin
                                    localizedQueueSourceName(currentQueueSourceName)
```

### Step 3. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/TabletNowPlayingSidePanel.kt`

FIND:

```kotlin
                text = currentQueueSourceName.ifBlank { stringResource(R.string.queue_next_up_label) },
```

REPLACE WITH:

```kotlin
                text = localizedQueueSourceName(currentQueueSourceName)
                    .ifBlank { stringResource(R.string.queue_next_up_label) },
```

### Step 4. `app/src/main/java/com/theveloper/pixelplay/presentation/components/QueueBottomSheet.kt`

FIND:

```kotlin
import com.theveloper.pixelplay.presentation.components.player.PlayerCardOverlaySheet
```

REPLACE WITH:

```kotlin
import com.theveloper.pixelplay.presentation.components.player.PlayerCardOverlaySheet
import com.theveloper.pixelplay.presentation.components.player.localizedQueueSourceName
```

### Step 5. `app/src/main/java/com/theveloper/pixelplay/presentation/components/QueueBottomSheet.kt`

FIND:

```kotlin
                text = queueSourceName.ifBlank { stringResource(R.string.queue_source_fallback_label) },
```

REPLACE WITH:

```kotlin
                text = localizedQueueSourceName(queueSourceName)
                    .ifBlank { stringResource(R.string.queue_source_fallback_label) },
```

## Check

1. `localizedQueueSourceName(` occurs once in each of `FullPlayerContent.kt`, `TabletNowPlayingSidePanel.kt` and `QueueBottomSheet.kt`.
2. `"All Songs"` no longer occurs in `FullPlayerContent.kt`.

## Report

List every file you changed and every step that did not match. Nothing else.
