# Fix: the queue title shows "All Songs (Shuffled)" in English in every language

You are editing the PixelPlayer Android app (Kotlin, Jetpack Compose). Apply the steps below exactly, in order.

## Cause

`localizedQueueSourceName` translates the queue name `"All Songs"` but not `"All Songs (Shuffled)"`, the name used after shuffling the
whole library.

## Rules

- Change only the files named below. Do not reformat, reorder, rename or "improve" anything else.
- Each FIND text occurs exactly once in its file. If one does not match, stop and report it; do not guess.
- Do not change `"All Songs (Shuffled)"` in the view models: it is an identifier.
- Copy the translations exactly. Do not reword them.
- Keep the line endings each file already has.
- Do not run any shell command: no Gradle, no git (no add, commit or push), no adb. A build and a tablet test of earlier changes are
  running at the same time. Use only your file viewing, searching and editing tools.
- The working tree already has uncommitted changes. Leave them as they are.

## Steps

### Step 1. `app/src/main/res/values/strings_library.xml`

FIND:

```xml
    <string name="library_storage_filter_all_songs">All songs</string>
```

REPLACE WITH:

```xml
    <string name="library_storage_filter_all_songs">All songs</string>
    <string name="queue_source_all_songs_shuffled">All songs (shuffled)</string>
```

### Step 2. `app/src/main/res/values-ar/strings_presentation_batch_c.xml`

FIND:

```xml
    <string name="library_storage_filter_all_songs">جميع الأغاني</string>
```

REPLACE WITH:

```xml
    <string name="library_storage_filter_all_songs">جميع الأغاني</string>
    <string name="queue_source_all_songs_shuffled">جميع الأغاني (تشغيل عشوائي)</string>
```

### Step 3. `app/src/main/res/values-de/strings_library.xml`

FIND:

```xml
    <string name="library_storage_filter_all_songs">Alle Songs</string>
```

REPLACE WITH:

```xml
    <string name="library_storage_filter_all_songs">Alle Songs</string>
    <string name="queue_source_all_songs_shuffled">Alle Songs (gemischt)</string>
```

### Step 4. `app/src/main/res/values-es/strings_library.xml`

FIND:

```xml
    <string name="library_storage_filter_all_songs">Todas</string>
```

REPLACE WITH:

```xml
    <string name="library_storage_filter_all_songs">Todas</string>
    <string name="queue_source_all_songs_shuffled">Todas (aleatorio)</string>
```

### Step 5. `app/src/main/res/values-fr/strings_library.xml`

FIND:

```xml
    <string name="library_storage_filter_all_songs">Tous les titres</string>
```

REPLACE WITH:

```xml
    <string name="library_storage_filter_all_songs">Tous les titres</string>
    <string name="queue_source_all_songs_shuffled">Tous les titres (aléatoire)</string>
```

### Step 6. `app/src/main/res/values-in/strings_library.xml`

FIND:

```xml
    <string name="library_storage_filter_all_songs">Semua lagu</string>
```

REPLACE WITH:

```xml
    <string name="library_storage_filter_all_songs">Semua lagu</string>
    <string name="queue_source_all_songs_shuffled">Semua lagu (acak)</string>
```

### Step 7. `app/src/main/res/values-it/strings_library.xml`

FIND:

```xml
    <string name="library_storage_filter_all_songs">Tutti i brani</string>
```

REPLACE WITH:

```xml
    <string name="library_storage_filter_all_songs">Tutti i brani</string>
    <string name="queue_source_all_songs_shuffled">Tutti i brani (casuale)</string>
```

### Step 8. `app/src/main/res/values-ko/strings_library.xml`

FIND:

```xml
    <string name="library_storage_filter_all_songs">모든 곡</string>
```

REPLACE WITH:

```xml
    <string name="library_storage_filter_all_songs">모든 곡</string>
    <string name="queue_source_all_songs_shuffled">모든 곡 (셔플)</string>
```

### Step 9. `app/src/main/res/values-nb/strings_library.xml`

FIND:

```xml
    <string name="library_storage_filter_all_songs">Alle sanger</string>
```

REPLACE WITH:

```xml
    <string name="library_storage_filter_all_songs">Alle sanger</string>
    <string name="queue_source_all_songs_shuffled">Alle sanger (blandet)</string>
```

### Step 10. `app/src/main/res/values-ru/strings_library.xml`

FIND:

```xml
    <string name="library_storage_filter_all_songs">Все треки</string>
```

REPLACE WITH:

```xml
    <string name="library_storage_filter_all_songs">Все треки</string>
    <string name="queue_source_all_songs_shuffled">Все треки (вперемешку)</string>
```

### Step 11. `app/src/main/res/values-tr/strings_library.xml`

FIND:

```xml
    <string name="library_storage_filter_all_songs">Tüm şarkılar</string>
```

REPLACE WITH:

```xml
    <string name="library_storage_filter_all_songs">Tüm şarkılar</string>
    <string name="queue_source_all_songs_shuffled">Tüm şarkılar (karışık)</string>
```

### Step 12. `app/src/main/res/values-vi/strings_library.xml`

FIND:

```xml
    <string name="library_storage_filter_all_songs">Tất cả bài hát</string>
```

REPLACE WITH:

```xml
    <string name="library_storage_filter_all_songs">Tất cả bài hát</string>
    <string name="queue_source_all_songs_shuffled">Tất cả bài hát (trộn bài)</string>
```

### Step 13. `app/src/main/res/values-zh-rCN/strings_library.xml`

FIND:

```xml
    <string name="library_storage_filter_all_songs">所有歌曲</string>
```

REPLACE WITH:

```xml
    <string name="library_storage_filter_all_songs">所有歌曲</string>
    <string name="queue_source_all_songs_shuffled">所有歌曲（随机播放）</string>
```

### Step 14. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/QueueSourceLabel.kt`

Replace everything from the line that starts with `/** Name the playback layer` to the end of the file.

FIND:

```kotlin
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

REPLACE WITH:

```kotlin
/** Names the playback layer gives to the queues of the whole library. They are identifiers, not UI text. */
private const val ALL_SONGS_QUEUE_NAME = "All Songs"
private const val ALL_SONGS_SHUFFLED_QUEUE_NAME = "All Songs (Shuffled)"

/** Queue name to show to the user: translates the built-in library queues, keeps every other name as is. */
@Composable
internal fun localizedQueueSourceName(queueSourceName: String): String =
    when (queueSourceName) {
        ALL_SONGS_QUEUE_NAME -> stringResource(R.string.library_storage_filter_all_songs)
        ALL_SONGS_SHUFFLED_QUEUE_NAME -> stringResource(R.string.queue_source_all_songs_shuffled)
        else -> queueSourceName
    }
```

## Check

1. `queue_source_all_songs_shuffled` occurs exactly once in each of the 13 XML files and once in `QueueSourceLabel.kt`.
2. No other file changed.

## Report

List every file you changed and every step that did not match. Nothing else.
