# R2 device-test fixes: apply prompt

You are editing the Android app **PixelPlayer** (Kotlin, Jetpack Compose). Apply the fixes below exactly as written. They come from tests on a real tablet (docs/testing/R3-report.md).

## Rules

1. Read `AGENTS.md` first. It overrides this file if they conflict.
2. Locate code by the quoted FIND text, not by line number. Each FIND block must match exactly the stated number of times. If it does not, stop work on that bug, leave its files unchanged and report it.
3. Do not reformat, rename or "improve" anything outside the REPLACE blocks. Keep each file's line endings.
4. Do not touch: `:wear`, `:shared`, Gradle files, `AndroidManifest.xml`, string resources, `.github/`.
5. Do not commit, push or create a branch.
6. Work in the order given. After each bug run `./gradlew :app:compileDebugKotlin`. If it fails, fix only a missing import; otherwise revert that bug and report the error.

## Overview

| Bug | Priority | Problem | Status of this fix |
| :-- | :-: | :-- | :-- |
| B38 | P0 | Backup drops smart playlists and restore deletes them (data loss) | Verified on the tablet |
| B25 | P0 | Tablet: "expand to fullscreen" freezes the player UI until the app restarts | Verified on the tablet |
| B29 | P0 | Opening an audio file from another app kills Search until the app restarts | Verified on the tablet |
| B20 | P0 | Lyrics never load for a song started from a new queue | Verified on the tablet |
| B51 | P1 | Every track change stalls the main thread 100-280 ms with a large queue | Verified on the tablet: main-thread binder traffic 67 MB -> 0.9 MB in 5 track changes. Android Auto not tested |
| B67 | P1 | Native memory grows by about 7-10 MB on every visit to Search and is never released | Main leak verified as fixed on the tablet (Search visits no longer grow memory). A mixed 18-minute soak still grows about 8.6 MB per round (13.3 MB before), but memory drops to 133 MB in the background (about 290 MB before). The rest may be cache; not proven |
| B31 | P1 | Pause / next / audio-focus loss during a crossfade (also B32, B58) | Verified on the tablet (pause, next, focus loss, later crossfades) |
| B08 | P1 | A navigation item does not return to the root of its section | Verified on the tablet |
| B43 | P1 | Library loses its scroll position when the sort order is not the default | Verified on the tablet |
| B50 | P1 | Phone layout: opening Settings pops up the keyboard | Verified on the tablet |
| B24 | P1 | Tablet: "save queue as playlist" shows nothing | Verified on the tablet |
| B11 | P1 | A song cannot be removed from its only playlist | Verified on the tablet |
| B06 | P1 | Two-pane album screen never takes the album colours | Verified on the tablet |
| B23 | P1 | Tablet: the custom sleep-timer clock is cut off | Verified on the tablet |
| B26 | P1 | External player: the seek bar thumb stays at 0 | Verified on the tablet |
| B13 | P1 | Multi-selection in Search and Genre: the Edit button does nothing | Search verified on the tablet; the Genre screen only compiles |
| B14 | P1 | Multi-selection of playlists in Search: the Merge button does nothing | Verified on the tablet |
| B52 | P1 | "Play" on a playlist does not update the launcher shortcut or the tile | Shortcut verified on the tablet; the Quick Settings tile was not checked |
| B53 | P1 | A shortcut runs again after Android kills and restores the app | Verified on the tablet against the original build |
| B60 | P1 | Next / Previous on a widget does nothing when the app is closed | Verified on the tablet (Next on the 4x1 widget, Previous on the 2x2 widget) |
| B73 | P1 | "Play it" keeps the old song playing when shuffle is on | Verified on the tablet (Android 17) and on an Android 16 emulator; all four buttons |
| B79 | P1 | Library: Back leaves the screen instead of going up a folder or clearing the selection | Verified on the tablet (Android 17) and on an Android 16 emulator |
| B100 | P1 | .ttml lyrics can never be read on Android | Verified on the tablet (Android 17) and on an Android 16 emulator |
| B106 | P1 | ReplayGain is lost about 1.2 s after playback starts when crossfade is off | Verified on the tablet (Android 17) and on an Android 16 emulator. The volume-slider part was checked on the emulator only |
| B110 | P1 | Headset play / next does nothing when the app is closed | Verified on the tablet (Android 17) and on an Android 16 emulator with simulated keys; not with a real headset |
| B66 | P2 | No crossfade from the last song to the first with "repeat all" | Verified on the tablet |
| B57 | P2 | Search keeps the old scroll position after changing the filter | Verified on the tablet |
| B69 | P2 | "Recent backups" entries cannot be opened after the app restarts | Verified on the tablet |
| B68 | P3 | The seek bar thumb shows 0 when the player is opened while paused | Verified on the tablet |

## B38 (P0): Backup drops smart playlists and restore deletes them (data loss)

**Cause.** Smart playlists are stored with `source = "SMART"`, which is missing from `LOCAL_SOURCES`, so `export()` skips them. `restore()` then calls `replaceAllPlaylists(...)` and wipes them from the device.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/data/backup/module/PlaylistsModuleHandler.kt`** (FIND matches once)

FIND:
```kotlin
private val LOCAL_SOURCES = setOf("LOCAL", "AI")
```
REPLACE WITH:
```kotlin
private val LOCAL_SOURCES = setOf("LOCAL", "AI", SMART_SOURCE)
        private const val SMART_SOURCE = "SMART"
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/data/backup/module/PlaylistsModuleHandler.kt`** (FIND matches once)

FIND:
```kotlin
    override suspend fun restore(payload: String) = withContext(Dispatchers.IO) {
```
REPLACE WITH:
```kotlin
    override suspend fun restore(payload: String): Unit =
        restoreInternal(payload, keepSmartPlaylistsMissingFromPayload = true)

    private suspend fun restoreInternal(
        payload: String,
        keepSmartPlaylistsMissingFromPayload: Boolean
    ): Unit = withContext(Dispatchers.IO) {
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/data/backup/module/PlaylistsModuleHandler.kt`** (FIND matches once)

FIND:
```kotlin
            playlistPreferencesRepository.replaceAllPlaylists(finalPlaylists)
```
REPLACE WITH:
```kotlin
            // Backups made before smart playlists were exported do not contain them:
            // keep the ones on this device instead of deleting them.
            val keptSmartPlaylists = if (
                keepSmartPlaylistsMissingFromPayload && finalPlaylists.none { it.source == SMART_SOURCE }
            ) {
                val restoredIds = finalPlaylists.mapTo(HashSet()) { it.id }
                playlistPreferencesRepository.getPlaylistsOnce()
                    .filter { it.source == SMART_SOURCE && it.id !in restoredIds }
            } else {
                emptyList()
            }
            playlistPreferencesRepository.replaceAllPlaylists(finalPlaylists + keptSmartPlaylists)
```

**Step 4. `app/src/main/java/com/theveloper/pixelplay/data/backup/module/PlaylistsModuleHandler.kt`** (FIND matches once)

FIND:
```kotlin
override suspend fun rollback(snapshot: String) = restore(snapshot)
```
REPLACE WITH:
```kotlin
override suspend fun rollback(snapshot: String): Unit =
        restoreInternal(snapshot, keepSmartPlaylistsMissingFromPayload = false)
```

## B25 (P0): Tablet: "expand to fullscreen" freezes the player UI until the app restarts

**Cause.** The progress, controls and metadata slots are `movableContentOf` blocks moved between the portrait and landscape layouts. After the first move they stop recomposing. Only the album carousel needs its state to survive the move, so only the carousel stays movable.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`** (FIND matches 2 times; replace all of them)

FIND:
```kotlin
playerProgressSection = movablePlayerProgress,
```
REPLACE WITH:
```kotlin
playerProgressSection = playerProgressSection,
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`** (FIND matches 2 times; replace all of them)

FIND:
```kotlin
controlsSection = movableControls,
```
REPLACE WITH:
```kotlin
controlsSection = controlsSection,
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`** (FIND matches once)

FIND:
```kotlin
songMetadataSection = movablePortraitSongMetadata,
```
REPLACE WITH:
```kotlin
songMetadataSection = portraitSongMetadataSection,
```

**Step 4. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`** (FIND matches once)

FIND:
```kotlin
    val movablePlayerProgress = remember {
        movableContentOf {
            latestPlayerProgressSection()
        }
    }
    val movableControls = remember {
        movableContentOf {
            latestControlsSection()
        }
    }
    val movablePortraitSongMetadata = remember {
        movableContentOf {
            latestPortraitSongMetadataSection()
        }
    }
```
REPLACE WITH: nothing (delete the block).

**Step 5. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`** (FIND matches once)

FIND:
```kotlin
    val latestPlayerProgressSection by rememberUpdatedState(playerProgressSection)
    val latestControlsSection by rememberUpdatedState(controlsSection)
    val latestPortraitSongMetadataSection by rememberUpdatedState(portraitSongMetadataSection)
```
REPLACE WITH: nothing (delete the block).

## B29 (P0): Opening an audio file from another app kills Search until the app restarts

**Cause.** `ExternalPlayerActivity` creates a second `PlayerViewModel`. When it closes, `onCleared()` tears down the `@Singleton` state holders that `MainActivity` still uses.

**Step 1. Create `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/SharedPlayerViewModelStore.kt`** with this content:

```kotlin
package com.theveloper.pixelplay.presentation.viewmodel

import androidx.activity.ComponentActivity
import androidx.annotation.MainThread
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore

/**
 * One [PlayerViewModel] for the whole process.
 *
 * [PlayerViewModel] drives `@Singleton` state holders (search, lyrics, library, sleep timer, ...) and
 * tears them down in `onCleared()`. If two activities each own an instance, closing one of them kills
 * the holders the other one is still using. The store is cleared once the last activity is gone.
 */
private object SharedPlayerViewModelStore {
    private val viewModelStore = ViewModelStore()
    private var attachedActivities = 0

    @MainThread
    fun attach(activity: ComponentActivity): ViewModelStore {
        attachedActivities++
        activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                attachedActivities--
                if (attachedActivities == 0 && !activity.isChangingConfigurations) {
                    viewModelStore.clear()
                }
            }
        })
        return viewModelStore
    }
}

@MainThread
fun ComponentActivity.sharedPlayerViewModel(): Lazy<PlayerViewModel> = lazy(LazyThreadSafetyMode.NONE) {
    ViewModelProvider(
        SharedPlayerViewModelStore.attach(this),
        defaultViewModelProviderFactory,
        defaultViewModelCreationExtras
    )[PlayerViewModel::class.java]
}
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/ExternalPlayerActivity.kt`** (FIND matches once)

FIND:
```kotlin
private val playerViewModel: PlayerViewModel by viewModels()
```
REPLACE WITH:
```kotlin
private val playerViewModel: PlayerViewModel by sharedPlayerViewModel()
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/MainActivity.kt`** (FIND matches once)

FIND:
```kotlin
private val playerViewModel: PlayerViewModel by viewModels()
```
REPLACE WITH:
```kotlin
private val playerViewModel: PlayerViewModel by sharedPlayerViewModel()
```

**Step 4. `app/src/main/java/com/theveloper/pixelplay/ExternalPlayerActivity.kt`** (FIND matches once)

FIND:
```kotlin
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
```
REPLACE WITH:
```kotlin
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import com.theveloper.pixelplay.presentation.viewmodel.sharedPlayerViewModel
```

**Step 5. `app/src/main/java/com/theveloper/pixelplay/MainActivity.kt`** (FIND matches once)

FIND:
```kotlin
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
```
REPLACE WITH:
```kotlin
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import com.theveloper.pixelplay.presentation.viewmodel.sharedPlayerViewModel
```

## B20 (P0): Lyrics never load for a song started from a new queue

**Cause.** `onMediaItemTransition` waits 180 ms inside `transitionSchedulerJob` before loading lyrics, but `onTimelineChanged` cancels that job when the new queue is prepared. On phones the lyrics button then offers an online download although the file has embedded lyrics.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/components/player/FullPlayerContent.kt`** (FIND matches once)

FIND:
```kotlin
    val onOpenFullLyricsSheet = remember {
        {
            val lyrics = latestLyricsProvider()
            if (!latestIsSideDockedCard && lyrics?.synced.isNullOrEmpty() && lyrics?.plain.isNullOrEmpty()) {
```
REPLACE WITH:
```kotlin
    val onOpenFullLyricsSheet = remember(playerViewModel) {
        {
            val lyrics = latestLyricsProvider()
            val isLoadingLyrics = playerViewModel.stablePlayerState.value.isLoadingLyrics
            if (!latestIsSideDockedCard && !isLoadingLyrics &&
                lyrics?.synced.isNullOrEmpty() && lyrics?.plain.isNullOrEmpty()
            ) {
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/MediaControllerSyncStateHolder.kt`** (FIND matches once)

FIND:
```kotlin
    private var transitionSchedulerJob: Job? = null
```
REPLACE WITH:
```kotlin
    private var transitionSchedulerJob: Job? = null
    private var lyricsLoadJob: Job? = null
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/MediaControllerSyncStateHolder.kt`** (FIND matches once)

FIND:
```kotlin
                        song?.let {
                            // Defer lyrics loading slightly so rapid skip bursts cancel obsolete
                            // DB/LRC parsing and Frame 1-10 of carousel/theme motion stay uncontested.
                            delay(180L)
                            cb.loadLyricsForCurrentSong()
                        }
```
REPLACE WITH:
```kotlin
                        if (song != null) {
                            // Defer lyrics loading slightly so rapid skip bursts cancel obsolete
                            // DB/LRC parsing and Frame 1-10 of carousel/theme motion stay uncontested.
                            // Kept out of transitionSchedulerJob: onTimelineChanged cancels that job, and a
                            // timeline update always follows within 180 ms when a new queue is prepared.
                            lyricsLoadJob = cb.scope.launch {
                                delay(180L)
                                cb.loadLyricsForCurrentSong()
                            }
                        }
```

**Step 4. `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/MediaControllerSyncStateHolder.kt`** (FIND matches once)

FIND:
```kotlin
                transitionSchedulerJob?.cancel()
                lyricsStateHolder.cancelLoading()
                transitionSchedulerJob = cb.scope.launch {
```
REPLACE WITH:
```kotlin
                transitionSchedulerJob?.cancel()
                lyricsLoadJob?.cancel()
                lyricsStateHolder.cancelLoading()
                transitionSchedulerJob = cb.scope.launch {
```

**Step 5. `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/MediaControllerSyncStateHolder.kt`** (FIND matches once)

FIND:
```kotlin
        transitionSchedulerJob?.cancel()
        lyricsStateHolder.cancelLoading()
        cb.resetLyricsSearchState()
```
REPLACE WITH:
```kotlin
        transitionSchedulerJob?.cancel()
        lyricsLoadJob?.cancel()
        lyricsStateHolder.cancelLoading()
        cb.resetLyricsSearchState()
```

## B51 (P1): Every track change stalls the main thread 100-280 ms with a large queue

**Cause.** Media3 mirrors the whole queue to the platform session on each timeline change. Documented Media3 behaviour: the queue is not published when the media notification controller lacks `COMMAND_GET_TIMELINE`. Known trade-off: Android Auto no longer shows its queue button.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/data/service/MusicService.kt`** (FIND matches once)

FIND:
```kotlin
                return MediaSession.ConnectionResult.accept(
                    sessionCommandsBuilder.build(),
                    defaultResult.availablePlayerCommands
                )
```
REPLACE WITH:
```kotlin
                // Media3 mirrors the whole queue to the platform session (over binder, on the main
                // thread) whenever the timeline changes, unless the media notification controller
                // lacks COMMAND_GET_TIMELINE. With thousands of songs that costs 100-280 ms per track.
                val playerCommands = if (session.isMediaNotificationController(controller)) {
                    defaultResult.availablePlayerCommands.buildUpon()
                        .remove(Player.COMMAND_GET_TIMELINE)
                        .build()
                } else {
                    defaultResult.availablePlayerCommands
                }

                return MediaSession.ConnectionResult.accept(
                    sessionCommandsBuilder.build(),
                    playerCommands
                )
```

## B67 (P1): Native memory grows by about 7-10 MB on every visit to Search and is never released

**Cause.** Each genre card builds its own variable-font variations. Compose caches only 16 resolved variable typefaces, so with more genre styles than that every visit creates new native font instances. Holding the resolved `Typeface` in the existing style cache stops the growth. The styles become `Lazy` so that only the ones that are used get resolved.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches once)

FIND:
```kotlin
import androidx.compose.ui.text.AnnotatedString
```
REPLACE WITH:
```kotlin
import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import androidx.compose.ui.text.AnnotatedString
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches once)

FIND:
```kotlin
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
```
REPLACE WITH:
```kotlin
import androidx.compose.ui.text.font.FontFamily
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches once)

FIND:
```kotlin
    fun resolveTitlePresentation(
```
REPLACE WITH:
```kotlin
    fun resolveTitlePresentation(
        context: Context,
```

**Step 4. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches once)

FIND:
```kotlin
        val styleCandidates = buildStyleCandidates(hash = hash, profile = profile, isGridView = isGridView)

        styleCandidates.forEach { style ->
```
REPLACE WITH:
```kotlin
        val styleCandidates = buildStyleCandidates(context, hash = hash, profile = profile, isGridView = isGridView)

        styleCandidates.forEach { candidate ->
            val style = candidate.value
```

**Step 5. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches once)

FIND:
```kotlin
val fallbackStyle = styleCandidates.last()
```
REPLACE WITH:
```kotlin
val fallbackStyle = styleCandidates.last().value
```

**Step 6. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches once)

FIND:
```kotlin
fun getGenreStyle(genreId: String, genreName: String): TextStyle {
```
REPLACE WITH:
```kotlin
fun getGenreStyle(context: Context, genreId: String, genreName: String): TextStyle {
```

**Step 7. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches once)

FIND:
```kotlin
return buildStyleCandidates(hash = hash, profile = profile, isGridView = true).first()
```
REPLACE WITH:
```kotlin
return buildStyleCandidates(context, hash = hash, profile = profile, isGridView = true).first().value
```

**Step 8. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches once)

FIND:
```kotlin
java.util.concurrent.ConcurrentHashMap<StyleCacheKey, List<TextStyle>>()
```
REPLACE WITH:
```kotlin
java.util.concurrent.ConcurrentHashMap<StyleCacheKey, List<Lazy<TextStyle>>>()
```

**Step 9. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches once)

FIND:
```kotlin
    private fun buildStyleCandidates(
        hash: Long,
        profile: GenreTitleProfile,
        isGridView: Boolean
    ): List<TextStyle> = styleCandidatesCache.getOrPut(StyleCacheKey(hash, profile, isGridView)) {
        buildStyleCandidatesUncached(hash = hash, profile = profile, isGridView = isGridView)
    }
```
REPLACE WITH:
```kotlin
    private fun buildStyleCandidates(
        context: Context,
        hash: Long,
        profile: GenreTitleProfile,
        isGridView: Boolean
    ): List<Lazy<TextStyle>> = styleCandidatesCache.getOrPut(StyleCacheKey(hash, profile, isGridView)) {
        buildStyleCandidatesUncached(
            context = context.applicationContext,
            hash = hash,
            profile = profile,
            isGridView = isGridView
        )
    }
```

**Step 10. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches once)

FIND:
```kotlin
    private fun buildStyleCandidatesUncached(
        hash: Long,
        profile: GenreTitleProfile,
        isGridView: Boolean
    ): List<TextStyle> {
```
REPLACE WITH:
```kotlin
    private fun buildStyleCandidatesUncached(
        context: Context,
        hash: Long,
        profile: GenreTitleProfile,
        isGridView: Boolean
    ): List<Lazy<TextStyle>> {
```

**Step 11. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches 6 times; replace all of them)

FIND:
```kotlin
            expressiveStyle(
                fontSize
```
REPLACE WITH:
```kotlin
            expressiveStyle(
                context = context,
                fontSize
```

**Step 12. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches once)

FIND:
```kotlin
    private fun expressiveStyle(
        fontSize: Float,
```
REPLACE WITH:
```kotlin
    private fun expressiveStyle(
        context: Context,
        fontSize: Float,
```

**Step 13. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches once)

FIND:
```kotlin
    ): TextStyle {
        return TextStyle(
            fontFamily = FontFamily(
                Font(
                    resId = R.font.gflex_variable,
                    variationSettings = FontVariation.Settings(
                        FontVariation.weight(weight),
                        FontVariation.width(width),
                        FontVariation.slant(slant),
                        FontVariation.grade(grade),
                        FontVariation.Setting("ROND", rond),
                        FontVariation.Setting("XTRA", xtra),
                        FontVariation.Setting("YOPQ", yopq),
                        FontVariation.Setting("YTLC", ytlc)
                    )
                )
            ),
```
REPLACE WITH:
```kotlin
    ): Lazy<TextStyle> = lazy {
        TextStyle(
            // Hold the resolved typeface. Compose keeps only 16 resolved variable fonts, so with more
            // genre styles than that every visit to Search created new native font instances (about
            // 7 MB each time) that were not released.
            fontFamily = FontFamily(
                variationTypeface(
                    context = context,
                    settings = "'wght' $weight, 'wdth' $width, 'slnt' $slant, 'GRAD' $grade, " +
                        "'ROND' $rond, 'XTRA' $xtra, 'YOPQ' $yopq, 'YTLC' $ytlc"
                )
            ),
```

**Step 14. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreTypography.kt`** (FIND matches once)

FIND:
```kotlin
    private fun slantVariant(
```
REPLACE WITH:
```kotlin
    private fun variationTypeface(context: Context, settings: String): Typeface {
        val paint = Paint().apply {
            typeface = ResourcesCompat.getFont(context, R.font.gflex_variable)
            fontVariationSettings = settings
        }
        return paint.typeface ?: Typeface.DEFAULT
    }

    private fun slantVariant(
```

**Step 15. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreCategoriesGrid.kt`** (FIND matches once)

FIND:
```kotlin
                GenreTypography.resolveTitlePresentation(
```
REPLACE WITH:
```kotlin
                GenreTypography.resolveTitlePresentation(
                    context = context,
```

**Step 16. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreCategoriesGrid.kt`** (FIND matches once)

FIND:
```kotlin
            val textMeasurer = rememberTextMeasurer()
```
REPLACE WITH:
```kotlin
            val textMeasurer = rememberTextMeasurer()
            val context = LocalContext.current
```

**Step 17. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/search/components/GenreCategoriesGrid.kt`** (FIND matches once)

FIND:
```kotlin
import androidx.compose.ui.platform.LocalDensity
```
REPLACE WITH:
```kotlin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
```

## B31 (P1): Pause / next / audio-focus loss during a crossfade (also B32, B58)

**Cause.** The published player during a crossfade is the incoming one. Pausing it left the outgoing player audible, "next" kept both playing, and resuming cancelled the crossfade and jumped back to the old track.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/data/service/player/TransitionController.kt`** (FIND matches once)

FIND:
```kotlin
                if (!isPlaying) {
                    // Cancel transition job while paused to prevent spinning coroutine loops on Main
```
REPLACE WITH:
```kotlin
                // While two players overlap, the engine owns pause/resume of both of them.
                // Rescheduling here would cancel the crossfade and jump back to the old track.
                if (engine.isTransitionRunning()) return
                if (!isPlaying) {
                    // Cancel transition job while paused to prevent spinning coroutine loops on Main
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/data/service/player/DualPlayerEngine.kt`** (FIND matches once)

FIND:
```kotlin
        val startedAtMs = SystemClock.elapsedRealtime()

        while (true) {
            val elapsed = (SystemClock.elapsedRealtime() - startedAtMs).coerceAtMost(duration)
```
REPLACE WITH:
```kotlin
        val incomingStartIndex = incomingPlayer.currentMediaItemIndex
        var elapsed = 0L
        var lastTickMs = SystemClock.elapsedRealtime()
        var outgoingPausedWithIncoming = false

        while (true) {
            val nowMs = SystemClock.elapsedRealtime()

            // Pausing (user or audio focus) reaches the incoming player, which is the one published
            // to the session. Freeze the fade and hold the outgoing player too.
            if (!incomingPlayer.playWhenReady) {
                if (outgoingPlayer.playWhenReady) {
                    outgoingPlayer.playWhenReady = false
                    outgoingPausedWithIncoming = true
                }
                lastTickMs = nowMs
                delay(stepMs)
                continue
            }
            if (outgoingPausedWithIncoming) {
                outgoingPausedWithIncoming = false
                outgoingPlayer.playWhenReady = true
            }

            // Next/previous/queue jump during the fade: the outgoing track must stop right away.
            if (incomingPlayer.currentMediaItemIndex != incomingStartIndex) break

            elapsed = (elapsed + nowMs - lastTickMs).coerceAtMost(duration)
            lastTickMs = nowMs
```

## B08 (P1): A navigation item does not return to the root of its section

**Cause.** `navigateToTopLevelSafely` always uses `saveState` + `restoreState`, so tapping the item of the current section saves the detail screen and restores it at once.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/navigation/NavControllerExtensions.kt`** (FIND matches once)

FIND:
```kotlin
    val startDestinationId = runCatching { graph.startDestinationId }.getOrNull() ?: return false
    return runCatching {
```
REPLACE WITH:
```kotlin
    val startDestinationId = runCatching { graph.startDestinationId }.getOrNull() ?: return false

    // Already inside this section, below a detail screen: go back to its root. Navigating with
    // restoreState would save the detail screen and immediately restore it again.
    if (activeTopLevelRoute() == route && currentBackStackEntry?.destination?.route != route) {
        return popBackStack(route, inclusive = false, saveState = false)
    }

    return runCatching {
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/navigation/NavControllerExtensions.kt`** (FIND matches once)

FIND:
```kotlin
fun NavController.navigateToTopLevelSafely(route: String): Boolean {
```
REPLACE WITH:
```kotlin
private val topLevelRoutes = listOf(
    Screen.Search.route,
    Screen.Library.route,
    Screen.Equalizer.route,
    Screen.Settings.route,
    Screen.Home.route
)

/**
 * The section the user is in. The back stack is always `start [section] [details...]`, so the start
 * destination (Home) is checked last: it is present in every section.
 */
private fun NavController.activeTopLevelRoute(): String? = topLevelRoutes.firstOrNull { route ->
    runCatching { getBackStackEntry(route) }.isSuccess
}

fun NavController.navigateToTopLevelSafely(route: String): Boolean {
```

## B43 (P1): Library loses its scroll position when the sort order is not the default

**Cause.** The first frame uses a default projection, so the sort order appears to change and the list scrolls to the top.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryScreen.kt`** (FIND matches once)

FIND:
```kotlin
}.collectAsStateWithLifecycle(initialValue = LibraryScreenPlayerProjection())
```
REPLACE WITH:
```kotlin
}.collectAsStateWithLifecycle(
            initialValue = playerViewModel.playerUiState.value.toLibraryScreenProjection()
        )
```

## B50 (P1): Phone layout: opening Settings pops up the keyboard

**Cause.** `ThreePaneScaffold` requests focus for its pane and the search field is the only focusable child, so it takes the focus and opens the keyboard.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/settings/SettingsAdaptiveScreen.kt`** (FIND matches once)

FIND:
```kotlin
) {
    val spacing = LocalSpacing.current
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
```
REPLACE WITH:
```kotlin
) {
    val spacing = LocalSpacing.current
    // ThreePaneScaffold requests focus for the pane it shows. In touch mode this field is the only
    // focusable element, so it would open the keyboard. Refuse focus until the user touches the bar;
    // the timeout keeps the field reachable for TalkBack and hardware keyboards.
    var acceptsFocus by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1_000L)
        acceptsFocus = true
    }
    Surface(
        modifier = modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                awaitPointerEvent(PointerEventPass.Initial)
                acceptsFocus = true
            }
        },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/settings/SettingsAdaptiveScreen.kt`** (FIND matches once)

FIND:
```kotlin
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
```
REPLACE WITH:
```kotlin
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusProperties { canFocus = acceptsFocus }
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/settings/SettingsAdaptiveScreen.kt`** (FIND matches once)

FIND:
```kotlin
import androidx.compose.runtime.setValue
```
REPLACE WITH:
```kotlin
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
```

## B24 (P1): Tablet: "save queue as playlist" shows nothing

**Cause.** The player card is collapsed first, but in side-docked mode the save sheet is drawn inside that card.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/components/UnifiedPlayerSheetV2.kt`** (FIND matches once)

FIND:
```kotlin
onCollapsePlayerSheet = { playerViewModel.collapsePlayerSheet() }
    )
    val pendingSaveQueueOverlay
```
REPLACE WITH:
```kotlin
onCollapsePlayerSheet = {
            // In side-docked mode the save-queue sheet is drawn inside the player card:
            // collapsing the card would remove the sheet's host.
            if (!sheetBoundsSpec.supportsSideDockedMode) playerViewModel.collapsePlayerSheet()
        }
    )
    val pendingSaveQueueOverlay
```

## B11 (P1): A song cannot be removed from its only playlist

**Cause.** The save button is disabled when no playlist is ticked.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/components/PlaylistBottomSheet.kt`** (FIND matches once)

FIND:
```kotlin
    val isAnyPlaylistSelected = selectedPlaylists.values.any { it }
```
REPLACE WITH:
```kotlin
    // One song: saving is allowed as soon as the selection differs from the current state, so the song
    // can also be removed from its last playlist. Several songs: additive only.
    val canSave = if (songs.size == 1) {
        val songId = songs.first().id
        playlistUiState.playlists.any { (selectedPlaylists[it.id] == true) != (songId in it.songIds) }
    } else {
        selectedPlaylists.values.any { it }
    }
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/components/PlaylistBottomSheet.kt`** (FIND matches once)

FIND:
```kotlin
targetValue = if (isAnyPlaylistSelected) 1f else 0.4f,
```
REPLACE WITH:
```kotlin
targetValue = if (canSave) 1f else 0.4f,
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/presentation/components/PlaylistBottomSheet.kt`** (FIND matches once)

FIND:
```kotlin
if (!isAnyPlaylistSelected) return@MediumExtendedFloatingActionButton
```
REPLACE WITH:
```kotlin
if (!canSave) return@MediumExtendedFloatingActionButton
```

## B06 (P1): Two-pane album screen never takes the album colours

**Cause.** The two-pane artwork does not report that it finished loading, so the colour scheme is never requested.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/AlbumDetailScreen.kt`** (FIND matches once)

FIND:
```kotlin
                                model = album.albumArtUriString,
                                contentDescription = album.title,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
```
REPLACE WITH:
```kotlin
                                model = album.albumArtUriString,
                                contentDescription = album.title,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                onState = { state ->
                                    if (state is AsyncImagePainter.State.Success) {
                                        headerArtworkLoaded = true
                                    }
                                },
```

## B23 (P1): Tablet: the custom sleep-timer clock is cut off

**Cause.** `TimePicker` picks its layout from the screen orientation, not from the width of the docked player card.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/components/TimerOptionsBottomSheet.kt`** (FIND matches once)

FIND:
```kotlin
                        contentAlignment = Alignment.Center
                    ) {
                        TimePicker(state = timePickerState)
```
REPLACE WITH:
```kotlin
                        contentAlignment = Alignment.Center
                    ) {
                        // The default layout follows the screen orientation, not the narrow card.
                        TimePicker(
                            state = timePickerState,
                            layoutType = TimePickerLayoutType.Vertical
                        )
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/components/TimerOptionsBottomSheet.kt`** (FIND matches once)

FIND:
```kotlin
import androidx.compose.material3.rememberTimePickerState
```
REPLACE WITH:
```kotlin
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.rememberTimePickerState
```

## B26 (P1): External player: the seek bar thumb stays at 0

**Cause.** The slider keeps the position lambda of its first composition.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/components/WavySliderExpressive.kt`** (FIND matches once)

FIND:
```kotlin
    val normalizedValueState = remember(valueRange) {
        derivedStateOf {
            val v = value()
```
REPLACE WITH:
```kotlin
    // The caller may pass a new lambda (for example one that reads a state re-created per song).
    val latestValue by rememberUpdatedState(value)
    val normalizedValueState = remember(valueRange) {
        derivedStateOf {
            val v = latestValue()
```

## B13 (P1): Multi-selection in Search and Genre: the Edit button does nothing

**Cause.** `onEditAll` only closes the selection sheet; it never opens the batch edit sheet that Library uses.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
            onBatchEdit = {
                showMultiSelectionSheet = false
            }
```
REPLACE WITH:
```kotlin
            onBatchEdit = {
                showMultiSelectionSheet = false
                showBatchEditSheet = true
            }
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
    var showMultiSelectionSheet by remember { mutableStateOf(false) }
```
REPLACE WITH:
```kotlin
    var showMultiSelectionSheet by remember { mutableStateOf(false) }
    var showBatchEditSheet by remember { mutableStateOf(false) }
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
    // Album Multi-Selection Option Sheet
    if (showAlbumMultiSelectionSheet
```
REPLACE WITH:
```kotlin
    // Batch Edit Sheet
    if (showBatchEditSheet && selectedSongs.isNotEmpty()) {
        EditMultipleSongsSheet(
            visible = showBatchEditSheet,
            songs = selectedSongs,
            onDismiss = { showBatchEditSheet = false },
            onSave = { songs, title, artist, album, albumArtist, composer, genre, lyrics, trackNumber, discNumber, replayGainTrackGainDb, replayGainAlbumGainDb, coverArtUpdate ->
                playerViewModel.saveBatchMetadata(
                    songs = songs,
                    title = title,
                    artist = artist,
                    album = album,
                    albumArtist = albumArtist,
                    composer = composer,
                    genre = genre,
                    lyrics = lyrics,
                    trackNumber = trackNumber,
                    discNumber = discNumber,
                    replayGainTrackGainDb = replayGainTrackGainDb,
                    replayGainAlbumGainDb = replayGainAlbumGainDb,
                    coverArtUpdate = coverArtUpdate
                )
            }
        )
    }

    // Album Multi-Selection Option Sheet
    if (showAlbumMultiSelectionSheet
```

**Step 4. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
```
REPLACE WITH:
```kotlin
import com.theveloper.pixelplay.presentation.components.EditMultipleSongsSheet
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
```

**Step 5. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/GenreDetailScreen.kt`** (FIND matches once)

FIND:
```kotlin
            onBatchEdit = {
                showMultiSelectionSheet = false
            }
```
REPLACE WITH:
```kotlin
            onBatchEdit = {
                showMultiSelectionSheet = false
                showBatchEditSheet = true
            }
```

**Step 6. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/GenreDetailScreen.kt`** (FIND matches once)

FIND:
```kotlin
    var showMultiSelectionSheet by remember { mutableStateOf(false) }
```
REPLACE WITH:
```kotlin
    var showMultiSelectionSheet by remember { mutableStateOf(false) }
    var showBatchEditSheet by remember { mutableStateOf(false) }
```

**Step 7. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/GenreDetailScreen.kt`** (FIND matches once)

FIND:
```kotlin
    // Playlist Bottom Sheet (Single or Multi additions)
    if (showPlaylistBottomSheet)
```
REPLACE WITH:
```kotlin
    // Batch Edit Sheet
    if (showBatchEditSheet && selectedSongs.isNotEmpty()) {
        EditMultipleSongsSheet(
            visible = showBatchEditSheet,
            songs = selectedSongs,
            onDismiss = { showBatchEditSheet = false },
            onSave = { songs, title, artist, album, albumArtist, composer, genre, lyrics, trackNumber, discNumber, replayGainTrackGainDb, replayGainAlbumGainDb, coverArtUpdate ->
                playerViewModel.saveBatchMetadata(
                    songs = songs,
                    title = title,
                    artist = artist,
                    album = album,
                    albumArtist = albumArtist,
                    composer = composer,
                    genre = genre,
                    lyrics = lyrics,
                    trackNumber = trackNumber,
                    discNumber = discNumber,
                    replayGainTrackGainDb = replayGainTrackGainDb,
                    replayGainAlbumGainDb = replayGainAlbumGainDb,
                    coverArtUpdate = coverArtUpdate
                )
            }
        )
    }

    // Playlist Bottom Sheet (Single or Multi additions)
    if (showPlaylistBottomSheet)
```

**Step 8. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/GenreDetailScreen.kt`** (FIND matches once)

FIND:
```kotlin
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
```
REPLACE WITH:
```kotlin
import com.theveloper.pixelplay.presentation.components.EditMultipleSongsSheet
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
```

## B14 (P1): Multi-selection of playlists in Search: the Merge button does nothing

**Cause.** `onMergeAll` only clears the selection; it never opens the name dialog that Library uses.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
import androidx.compose.material3.TextButton
```
REPLACE WITH:
```kotlin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
    var showPlaylistMultiSelectionSheet by remember { mutableStateOf(false) }
```
REPLACE WITH:
```kotlin
    var showPlaylistMultiSelectionSheet by remember { mutableStateOf(false) }
    var pendingMergePlaylistIds by remember { mutableStateOf(emptyList<String>()) }
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
            onMergeAll = {
                showPlaylistMultiSelectionSheet = false
                playlistSelectionState.clearSelection()
            },
```
REPLACE WITH:
```kotlin
            onMergeAll = {
                pendingMergePlaylistIds = selectedPlaylistIds.toList()
                showPlaylistMultiSelectionSheet = false
            },
```

**Step 4. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
    // Genre Multi-Selection Option Sheet
```
REPLACE WITH:
```kotlin
    // Merge Playlists Dialog
    if (pendingMergePlaylistIds.isNotEmpty()) {
        var mergePlaylistName by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { pendingMergePlaylistIds = emptyList() },
            title = { Text(stringResource(R.string.merge_playlists_dialog_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.merge_playlists_dialog_prompt))
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = mergePlaylistName,
                        onValueChange = { mergePlaylistName = it },
                        placeholder = { Text(stringResource(R.string.merge_playlists_dialog_placeholder)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            R.string.merge_playlists_dialog_body,
                            pendingMergePlaylistIds.size
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = mergePlaylistName.isNotBlank(),
                    onClick = {
                        playlistViewModel.mergePlaylistsIntoOne(
                            pendingMergePlaylistIds,
                            mergePlaylistName.trim()
                        )
                        playlistSelectionState.clearSelection()
                        pendingMergePlaylistIds = emptyList()
                    }
                ) {
                    Text(stringResource(R.string.common_merge))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingMergePlaylistIds = emptyList() }) {
                    Text(stringResource(R.string.common_cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        )
    }

    // Genre Multi-Selection Option Sheet
```

## B52 (P1): "Play" on a playlist does not update the launcher shortcut or the tile

**Cause.** The two "Play" buttons call `playSongs` without the playlist id.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/PlaylistDetailScreen.kt`** (FIND matches once)

FIND:
```kotlin
                                        localReorderableSongs.first(),
                                        currentPlaylist.name
                                    )
```
REPLACE WITH:
```kotlin
                                        localReorderableSongs.first(),
                                        currentPlaylist.name,
                                        currentPlaylist.id
                                    )
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/PlaylistDetailScreen.kt`** (FIND matches once)

FIND:
```kotlin
                                localReorderableSongs.first(),
                                currentPlaylist.name
                            )
```
REPLACE WITH:
```kotlin
                                localReorderableSongs.first(),
                                currentPlaylist.name,
                                currentPlaylist.id
                            )
```

## B53 (P1): A shortcut runs again after Android kills and restores the app

**Cause.** `onCreate` always handles the launch intent, also when the activity is being restored.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/MainActivity.kt`** (FIND matches once)

FIND:
```kotlin
        handleIntent(intent)
    }

    override fun onNewIntent
```
REPLACE WITH:
```kotlin
        // A restored activity gets its original launch intent again (shortcut, tile, shared file).
        // That request was already handled before the process was killed.
        if (savedInstanceState == null) handleIntent(intent)
    }

    override fun onNewIntent
```

## B60 (P1): Next / Previous on a widget does nothing when the app is closed

**Cause.** The buffered cold-start action seeks but never starts playback.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/data/service/MusicService.kt`** (FIND matches once)

FIND:
```kotlin
                        player.seekToNext()
                    }
                    widgetUpdateManager.requestFullUpdate(true)
```
REPLACE WITH:
```kotlin
                        player.seekToNext()
                        player.play()
                    }
                    widgetUpdateManager.requestFullUpdate(true)
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/data/service/MusicService.kt`** (FIND matches once)

FIND:
```kotlin
                        player.seekToPrevious()
                    }
                    widgetUpdateManager.requestFullUpdate(true)
```
REPLACE WITH:
```kotlin
                        player.seekToPrevious()
                        player.play()
                    }
                    widgetUpdateManager.requestFullUpdate(true)
```

## B73 (P1): "Play it" keeps the old song playing when shuffle is on

**Cause.** The buttons call `playSongs()` and then `toggleShuffle()`. `toggleShuffle()` starts with `cancelPendingFullQueuePlayback()`, which cancels the playback request that was just started. **Apply B52 first:** its text is part of two FIND blocks here.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/PlaybackDispatchStateHolder.kt`** (FIND matches once)

FIND:
```kotlin
    fun playSongs(songsToPlay: List<Song>, startSong: Song, queueName: String = "None", playlistId: String? = null) {
```
REPLACE WITH:
```kotlin
    /**
     * @param forceSequential turns shuffle off and plays the list in order, even when persistent
     * shuffle is on. Do not call `toggleShuffle()` after `playSongs()` instead: it cancels the
     * playback request that was just started.
     */
    fun playSongs(
        songsToPlay: List<Song>,
        startSong: Song,
        queueName: String = "None",
        playlistId: String? = null,
        forceSequential: Boolean = false
    ) {
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/PlaybackDispatchStateHolder.kt`** (FIND matches once)

FIND:
```kotlin
            val isPersistent = userPreferencesRepository.persistentShuffleEnabledFlow.first()
            throwIfDirectPlaybackRequestIsStale(requestToken)
            // Check if shuffle is currently active in the player
```
REPLACE WITH:
```kotlin
            val isPersistent = !forceSequential &&
                userPreferencesRepository.persistentShuffleEnabledFlow.first()
            throwIfDirectPlaybackRequestIsStale(requestToken)
            // Check if shuffle is currently active in the player
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/PlayerViewModel.kt`** (FIND matches once)

FIND:
```kotlin
    fun playSongs(songsToPlay: List<Song>, startSong: Song, queueName: String = "None", playlistId: String? = null) =
        playbackDispatchStateHolder.playSongs(songsToPlay, startSong, queueName, playlistId)
```
REPLACE WITH:
```kotlin
    fun playSongs(
        songsToPlay: List<Song>,
        startSong: Song,
        queueName: String = "None",
        playlistId: String? = null,
        forceSequential: Boolean = false
    ) = playbackDispatchStateHolder.playSongs(songsToPlay, startSong, queueName, playlistId, forceSequential)
```

**Step 4. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/DailyMixScreen.kt`** (FIND matches once)

FIND:
```kotlin
                                    playerViewModel.playSongs(dailyMixSongs, dailyMixSongs.first(), dailyMixTitle)
                                    if (isShuffleEnabled) playerViewModel.toggleShuffle() // Desactivar shuffle si estaba activo
```
REPLACE WITH:
```kotlin
                                    playerViewModel.playSongs(
                                        dailyMixSongs,
                                        dailyMixSongs.first(),
                                        dailyMixTitle,
                                        forceSequential = true
                                    )
```

**Step 5. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/DailyMixScreen.kt`** (FIND matches once)

FIND:
```kotlin
    val isShuffleEnabled by remember { playerViewModel.stablePlayerState.map { it.isShuffleEnabled }.distinctUntilChanged() }.collectAsStateWithLifecycle(initialValue = false)
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
```
REPLACE WITH:
```kotlin
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
```

**Step 6. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/PlaylistDetailScreen.kt`** (FIND matches once)

FIND:
```kotlin
                                        currentPlaylist.name,
                                        currentPlaylist.id
                                    )
                                    if (playerStableState.isShuffleEnabled) playerViewModel.toggleShuffle()
```
REPLACE WITH:
```kotlin
                                        currentPlaylist.name,
                                        currentPlaylist.id,
                                        forceSequential = true
                                    )
```

**Step 7. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/PlaylistDetailScreen.kt`** (FIND matches once)

FIND:
```kotlin
                                currentPlaylist.name,
                                currentPlaylist.id
                            )
                            if (playerStableState.isShuffleEnabled) playerViewModel.toggleShuffle()
```
REPLACE WITH:
```kotlin
                                currentPlaylist.name,
                                currentPlaylist.id,
                                forceSequential = true
                            )
```

**Step 8. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
                                                item.playlist.name
                                            )
                                            if (playerStableState.isShuffleEnabled) playerViewModel.toggleShuffle()
```
REPLACE WITH:
```kotlin
                                                item.playlist.name,
                                                forceSequential = true
                                            )
```

## B79 (P1): Library: Back leaves the screen instead of going up a folder or clearing the selection

**Cause.** `remember { derivedStateOf { ... } }` has no key, but reads `currentTabId`, which is a plain value. It keeps the tab that was open when the screen first appeared.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/LibraryScreen.kt`** (FIND matches once)

FIND:
```kotlin
    // P1-1: derivedStateOf ensures BackHandler only recomposes when the boolean RESULT changes,
    // not every time any individual selection state emits.
    val hasSelectionInCurrentTab by remember {
        derivedStateOf {
            when (currentTabId) {
                LibraryTabId.PLAYLISTS -> isPlaylistSelectionMode
                LibraryTabId.ALBUMS -> isAlbumSelectionMode
                LibraryTabId.SONGS,
                LibraryTabId.LIKED,
                LibraryTabId.FOLDERS -> isSelectionMode
                LibraryTabId.ARTISTS -> false
            }
        }
    }
    val canHandleFolderBack by remember {
        derivedStateOf {
            currentTabId == LibraryTabId.FOLDERS &&
                    canNavigateBackInFolders &&
                    !isSortSheetVisible
        }
    }
```
REPLACE WITH:
```kotlin
    // Plain values on purpose: currentTabId and isAlbumSelectionMode are not State objects, so a
    // remembered derivedStateOf would keep the tab that was open when the screen first appeared.
    val hasSelectionInCurrentTab = when (currentTabId) {
        LibraryTabId.PLAYLISTS -> isPlaylistSelectionMode
        LibraryTabId.ALBUMS -> isAlbumSelectionMode
        LibraryTabId.SONGS,
        LibraryTabId.LIKED,
        LibraryTabId.FOLDERS -> isSelectionMode
        LibraryTabId.ARTISTS -> false
    }
    val canHandleFolderBack = currentTabId == LibraryTabId.FOLDERS &&
        canNavigateBackInFolders &&
        !isSortSheetVisible
```

## B100 (P1): .ttml lyrics can never be read on Android

**Cause.** `DocumentBuilderFactory` on Android throws for the hardening features that the parser sets, and `runCatching` hides the error. The JVM used by unit tests supports them, so the tests stay green. Each switch becomes optional and DTDs are rejected before parsing, so the protection stays.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/utils/TtmlLyricsParser.kt`** (FIND matches once)

FIND:
```kotlin
    private const val MAX_TTML_PARAGRAPHS = 5_000
```
REPLACE WITH:
```kotlin
    private const val MAX_TTML_PARAGRAPHS = 5_000
    private const val DOCTYPE_MARKER = "<!DOCTYPE"
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/utils/TtmlLyricsParser.kt`** (FIND matches once)

FIND:
```kotlin
            val builder = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                isXIncludeAware = false
                setExpandEntityReferences(false)
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
                runCatching { setAttribute("http://javax.xml.XMLConstants/property/accessExternalDTD", "") }
                runCatching { setAttribute("http://javax.xml.XMLConstants/property/accessExternalSchema", "") }
            }.newDocumentBuilder().apply {
                setEntityResolver(EntityResolver { _, _ -> InputSource(StringReader("")) })
            }
```
REPLACE WITH:
```kotlin
            // Android's XML parser has no "disallow-doctype-decl" feature, so reject DTDs here:
            // lyrics never need one, and it is the only way to declare entities.
            if (normalizedTtml.contains(DOCTYPE_MARKER, ignoreCase = true)) {
                return null
            }

            val builder = newHardenedDocumentBuilder(DocumentBuilderFactory.newInstance())
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/utils/TtmlLyricsParser.kt`** (FIND matches once)

FIND:
```kotlin
    private fun collectParagraphPieces(
        node: Node,
```
REPLACE WITH:
```kotlin
    /**
     * Every hardening switch is optional: Android's [DocumentBuilderFactory] throws for the ones it
     * does not know, while the JVM used by unit tests supports them all.
     */
    internal fun newHardenedDocumentBuilder(factory: DocumentBuilderFactory): DocumentBuilder {
        factory.isNamespaceAware = true
        factory.setExpandEntityReferences(false)
        runCatching { factory.isXIncludeAware = false }
        listOf(
            XMLConstants.FEATURE_SECURE_PROCESSING to true,
            "http://apache.org/xml/features/disallow-doctype-decl" to true,
            "http://xml.org/sax/features/external-general-entities" to false,
            "http://xml.org/sax/features/external-parameter-entities" to false,
            "http://apache.org/xml/features/nonvalidating/load-external-dtd" to false
        ).forEach { (feature, enabled) ->
            runCatching { factory.setFeature(feature, enabled) }
        }
        listOf(
            "http://javax.xml.XMLConstants/property/accessExternalDTD",
            "http://javax.xml.XMLConstants/property/accessExternalSchema"
        ).forEach { attribute ->
            runCatching { factory.setAttribute(attribute, "") }
        }
        return factory.newDocumentBuilder().apply {
            setEntityResolver(EntityResolver { _, _ -> InputSource(StringReader("")) })
        }
    }

    private fun collectParagraphPieces(
        node: Node,
```

**Step 4. `app/src/main/java/com/theveloper/pixelplay/utils/TtmlLyricsParser.kt`** (FIND matches once)

FIND:
```kotlin
import javax.xml.parsers.DocumentBuilderFactory
```
REPLACE WITH:
```kotlin
import javax.xml.parsers.DocumentBuilder
import javax.xml.parsers.DocumentBuilderFactory
```

**Step 5. `app/src/test/java/com/theveloper/pixelplay/utils/LyricsImportSecurityTest.kt`** (FIND matches once)

FIND:
```kotlin
    @Test
    fun validateImportedLyricsFile_rejectsTtmlWithDoctype() {
```
REPLACE WITH:
```kotlin
    @Test
    fun ttmlDocumentBuilder_worksWhenThePlatformRejectsHardeningFeatures() {
        // Same behaviour as Android's DocumentBuilderFactory, which the JVM one does not reproduce.
        val androidLikeFactory = object : DocumentBuilderFactory() {
            private val delegate = DocumentBuilderFactory.newInstance()

            override fun newDocumentBuilder(): DocumentBuilder {
                delegate.isNamespaceAware = isNamespaceAware
                return delegate.newDocumentBuilder()
            }

            override fun setXIncludeAware(state: Boolean) = throw UnsupportedOperationException()
            override fun setFeature(name: String, value: Boolean) = throw ParserConfigurationException(name)
            override fun getFeature(name: String): Boolean = throw ParserConfigurationException(name)
            override fun setAttribute(name: String, value: Any?) = throw IllegalArgumentException(name)
            override fun getAttribute(name: String): Any = throw IllegalArgumentException(name)
        }

        val document = TtmlLyricsParser.newHardenedDocumentBuilder(androidLikeFactory)
            .parse("<tt xmlns=\"http://www.w3.org/ns/ttml\"><body><p>Hi</p></body></tt>".byteInputStream())

        assertThat(document.getElementsByTagNameNS("*", "p").length).isEqualTo(1)
    }

    @Test
    fun validateImportedLyricsFile_rejectsTtmlWithDoctype() {
```

**Step 6. `app/src/test/java/com/theveloper/pixelplay/utils/LyricsImportSecurityTest.kt`** (FIND matches once)

FIND:
```kotlin
import java.io.File
```
REPLACE WITH:
```kotlin
import java.io.File
import javax.xml.parsers.DocumentBuilder
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.ParserConfigurationException
```

## B106 (P1): ReplayGain is lost about 1.2 s after playback starts when crossfade is off

**Cause.** `cancelNext()` always sets the volume to 1, also when no fade was running, and `TransitionController` calls it after each track change. The volume slider in the output sheet (`setLocalDeviceVolume`) resets the player gain to 1 as well. A queue restored after an app restart also has no file path, so its tags cannot be read. A queue that was saved before this fix gets its ReplayGain back when the next new queue is played.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/data/service/player/DualPlayerEngine.kt`** (FIND matches once)

FIND:
```kotlin
        if (::playerA.isInitialized) {
            playerA.volume = 1f
            if (shouldPublishMasterPlayer) {
                onPlayerSwappedListeners.forEach { it(playerA) }
            }
        }
```
REPLACE WITH:
```kotlin
        // Only a fade that was cut short leaves the volume half-way. In every other case keep it:
        // this also runs after each track change with crossfade off, and the volume may hold ReplayGain.
        if (::playerA.isInitialized && shouldPublishMasterPlayer) {
            playerA.volume = 1f
            onPlayerSwappedListeners.forEach { it(playerA) }
        }
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/data/model/PlaybackQueueSnapshot.kt`** (FIND matches once)

FIND:
```kotlin
    val durationMs: Long? = null,
)
```
REPLACE WITH:
```kotlin
    val durationMs: Long? = null,
    val filePath: String? = null,
)
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/data/service/MusicService.kt`** (FIND matches once)

FIND:
```kotlin
                    artworkUri = resolveStoredArtworkUriString(metadata),
                    durationMs = durationMs,
                )
```
REPLACE WITH:
```kotlin
                    artworkUri = resolveStoredArtworkUriString(metadata),
                    durationMs = durationMs,
                    filePath = metadata.extras
                        ?.getString(MediaItemBuilder.EXTERNAL_EXTRA_FILE_PATH)
                        ?.takeIf { it.isNotBlank() },
                )
```

**Step 4. `app/src/main/java/com/theveloper/pixelplay/data/service/MusicService.kt`** (FIND matches once)

FIND:
```kotlin
            snapshotItem.durationMs?.takeIf { it > 0L }?.let {
                putLong(MediaItemBuilder.EXTERNAL_EXTRA_DURATION, it)
            }
```
REPLACE WITH:
```kotlin
            snapshotItem.durationMs?.takeIf { it > 0L }?.let {
                putLong(MediaItemBuilder.EXTERNAL_EXTRA_DURATION, it)
            }
            // ReplayGain reads its tags from the file, so a restored queue needs the path too.
            snapshotItem.filePath?.takeIf { it.isNotBlank() }?.let {
                putString(MediaItemBuilder.EXTERNAL_EXTRA_FILE_PATH, it)
            }
```

**Step 5. `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/PlayerViewModel.kt`** (FIND matches once)

FIND:
```kotlin
        connectivityStateHolder.setLocalDeviceVolume(clampedVolume)
        // Ensure ExoPlayer internal gain is at 1.0f so it never attenuates system volume
        mediaController?.let { controller ->
            if (controller.volume < 1f) {
                controller.volume = 1f
                _trackVolume.value = 1f
            }
        }
```
REPLACE WITH:
```kotlin
        // Leave the player gain alone: ReplayGain and crossfade own it.
        connectivityStateHolder.setLocalDeviceVolume(clampedVolume)
```

## B110 (P1): Headset play / next does nothing when the app is closed

**Cause.** Media3 handles the media button asynchronously. The service checks whether playback started before that happens and stops itself. The key is now turned into a buffered cold-start action, like the widget buttons.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/data/service/MusicService.kt`** (FIND matches once)

FIND:
```kotlin
internal sealed interface ColdStartPendingAction {
```
REPLACE WITH:
```kotlin
internal sealed interface ColdStartPendingAction {
    data object Play : ColdStartPendingAction
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/data/service/MusicService.kt`** (FIND matches once)

FIND:
```kotlin
internal class ColdStartActionBuffer {
```
REPLACE WITH:
```kotlin
/**
 * Transport keys received while the app was closed. Media3 handles media buttons asynchronously, so
 * the service would stop itself before playback starts; these run directly once the queue is back.
 * Nothing is playing at that point, so play/pause and the headset hook can only mean "play".
 */
internal fun coldStartActionForMediaKey(keyCode: Int): ColdStartPendingAction? = when (keyCode) {
    KeyEvent.KEYCODE_MEDIA_PLAY,
    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
    KeyEvent.KEYCODE_HEADSETHOOK -> ColdStartPendingAction.Play
    KeyEvent.KEYCODE_MEDIA_NEXT -> ColdStartPendingAction.Next
    KeyEvent.KEYCODE_MEDIA_PREVIOUS -> ColdStartPendingAction.Previous
    else -> null
}

internal class ColdStartActionBuffer {
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/data/service/MusicService.kt`** (FIND matches once)

FIND:
```kotlin
                    deferMediaButtonDispatch = coldStartActionBuffer.enqueueIfPending(
                        ColdStartPendingAction.MediaButton(Intent(intent)),
                        hasQueueItems
                    )
```
REPLACE WITH:
```kotlin
                    val keyEvent = IntentCompat.getParcelableExtra(
                        intent,
                        Intent.EXTRA_KEY_EVENT,
                        KeyEvent::class.java
                    )
                    val transportAction = keyEvent
                        ?.takeIf { it.action == KeyEvent.ACTION_DOWN && it.repeatCount == 0 }
                        ?.let { coldStartActionForMediaKey(it.keyCode) }
                    deferMediaButtonDispatch = coldStartActionBuffer.enqueueIfPending(
                        transportAction ?: ColdStartPendingAction.MediaButton(Intent(intent)),
                        hasQueueItems
                    )
```

**Step 4. `app/src/main/java/com/theveloper/pixelplay/data/service/MusicService.kt`** (FIND matches once)

FIND:
```kotlin
        pendingActions.forEach { action ->
            when (action) {
```
REPLACE WITH:
```kotlin
        pendingActions.forEach { action ->
            when (action) {
                ColdStartPendingAction.Play -> {
                    isPlaybackUnloadInProgress = false
                    unloadFlushJob?.cancel()
                    if (player.mediaItemCount > 0) {
                        if (player.playbackState == Player.STATE_IDLE) {
                            player.prepare()
                        }
                        player.play()
                    }
                    widgetUpdateManager.requestFullUpdate(true)
                }
```

**Step 5. `app/src/main/java/com/theveloper/pixelplay/data/service/MusicService.kt`** (FIND matches once)

FIND:
```kotlin
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
```
REPLACE WITH:
```kotlin
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.IntentCompat
```

**Step 6. `app/src/test/java/com/theveloper/pixelplay/data/service/MusicServiceColdStartAndSecurityTest.kt`** (FIND matches once)

FIND:
```kotlin
    @Test
    fun isAllowedArtworkHttpUrl_allowsHttpsAndLanHttpButBlocksPublicCleartextHttp() {
```
REPLACE WITH:
```kotlin
    @Test
    fun coldStartActionForMediaKey_mapsTransportKeysAndNeverPauses() {
        listOf(
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK
        ).forEach { keyCode ->
            assertThat(coldStartActionForMediaKey(keyCode)).isEqualTo(ColdStartPendingAction.Play)
        }
        assertThat(coldStartActionForMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)).isEqualTo(ColdStartPendingAction.Next)
        assertThat(coldStartActionForMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS))
            .isEqualTo(ColdStartPendingAction.Previous)
        assertThat(coldStartActionForMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE)).isNull()
        assertThat(coldStartActionForMediaKey(KeyEvent.KEYCODE_MEDIA_STOP)).isNull()
    }

    @Test
    fun isAllowedArtworkHttpUrl_allowsHttpsAndLanHttpButBlocksPublicCleartextHttp() {
```

**Step 7. `app/src/test/java/com/theveloper/pixelplay/data/service/MusicServiceColdStartAndSecurityTest.kt`** (FIND matches once)

FIND:
```kotlin
import android.content.Intent
```
REPLACE WITH:
```kotlin
import android.content.Intent
import android.view.KeyEvent
```

## B66 (P2): No crossfade from the last song to the first with "repeat all"

**Cause.** The next index runs past the end of the queue.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/data/service/player/DualPlayerEngine.kt`** (FIND matches once)

FIND:
```kotlin
            Player.REPEAT_MODE_ONE -> currentAbsoluteIndex
            else -> currentAbsoluteIndex + 1
```
REPLACE WITH:
```kotlin
            Player.REPEAT_MODE_ONE -> currentAbsoluteIndex
            Player.REPEAT_MODE_ALL -> (currentAbsoluteIndex + 1) % snapshot.size
            else -> currentAbsoluteIndex + 1
```

## B57 (P2): Search keeps the old scroll position after changing the filter

**Cause.** The results list is never scrolled to the top when the filter changes. The new results arrive later, and `LazyColumn` stays anchored to the old first item, so it must scroll again once they are there.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .clip(
                RoundedCornerShape(
                    topStart = 28.dp,
                    topEnd = 28.dp
                )
            ),
```
REPLACE WITH:
```kotlin
    val listState = rememberLazyListState()
    val latestResults by rememberUpdatedState(results)
    LaunchedEffect(resultsFilter) {
        listState.scrollToItem(0)
        // The results for the new filter arrive later. LazyColumn would keep the old first item in
        // place by its key, so go back to the top once they are here.
        withTimeoutOrNull(2_000L) {
            snapshotFlow { latestResults }.drop(1).first()
        } ?: return@LaunchedEffect
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .clip(
                RoundedCornerShape(
                    topStart = 28.dp,
                    topEnd = 28.dp
                )
            ),
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
fun SearchResultsList(
    results: List<SearchResultItem>,
```
REPLACE WITH:
```kotlin
fun SearchResultsList(
    results: List<SearchResultItem>,
    resultsFilter: SearchFilterType,
```

**Step 3. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
                                        results = searchResults,
                                        searchQuery = searchQuery,
```
REPLACE WITH:
```kotlin
                                        results = searchResults,
                                        resultsFilter = currentFilter,
                                        searchQuery = searchQuery,
```

**Step 4. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
import androidx.compose.foundation.lazy.LazyColumn
```
REPLACE WITH:
```kotlin
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
```

**Step 5. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SearchScreen.kt`** (FIND matches once)

FIND:
```kotlin
import kotlinx.coroutines.flow.distinctUntilChanged
```
REPLACE WITH:
```kotlin
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
```

## B69 (P2): "Recent backups" entries cannot be opened after the app restarts

**Cause.** The file is picked with `GetContent`, whose read permission ends with the process. `OpenDocument` plus `takePersistableUriPermission` keeps it.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt`** (FIND matches once)

FIND:
```kotlin
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            importFileUri = uri
```
REPLACE WITH:
```kotlin
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            // Keep read access, otherwise the "recent backups" entry stops working after a restart.
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            importFileUri = uri
```

**Step 2. `app/src/main/java/com/theveloper/pixelplay/presentation/screens/SettingsCategoryScreen.kt`** (FIND matches once)

FIND:
```kotlin
onBrowseFile = { importFilePicker.launch("*/*") },
```
REPLACE WITH:
```kotlin
onBrowseFile = { importFilePicker.launch(arrayOf("*/*")) },
```

## B68 (P3): The seek bar thumb shows 0 when the player is opened while paused

**Cause.** The slider only reads the position while music is playing.

**Step 1. `app/src/main/java/com/theveloper/pixelplay/presentation/components/WavySliderExpressive.kt`** (FIND matches once)

FIND:
```kotlin
        if (!enabled || !isVisible || !isPlaying) {
            renderedNormalizedProgress.floatValue = normalizedValueState.value
            return@LaunchedEffect
        }
```
REPLACE WITH:
```kotlin
        if (!isVisible) {
            renderedNormalizedProgress.floatValue = normalizedValueState.value
            return@LaunchedEffect
        }
        if (!enabled || !isPlaying) {
            // The position can still change while paused: restored session, seek, sheet just opened.
            snapshotFlow { normalizedValueState.value }.collect { renderedNormalizedProgress.floatValue = it }
        }
```

## Final checks

```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest
bash scripts/check-standards.sh
git diff --stat
```

Fix every `ERROR` from `check-standards.sh`. Existing unit tests must stay green; do not edit a test to make it pass.

## Report format

Reply with one table: `Bug | Applied / Skipped | Files changed | Note`. Then paste the last 20 lines of each check above. List every FIND block that did not match. Do not claim that something was tested on a device.
