package com.theveloper.pixelplay.presentation.components

import timber.log.Timber
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.theveloper.pixelplay.presentation.components.player.LocalMulticolorPlaybackButtons
import com.theveloper.pixelplay.presentation.components.player.LocalSolidPlayerControls
import com.theveloper.pixelplay.presentation.components.scoped.QueueSongSelection
import com.theveloper.pixelplay.data.preferences.PlayerButtonStyle
import com.theveloper.pixelplay.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import com.theveloper.pixelplay.presentation.viewmodel.PlaylistViewModel
import com.theveloper.pixelplay.presentation.viewmodel.SettingsViewModel
import com.theveloper.pixelplay.presentation.viewmodel.SongInfoBottomSheetViewModel
import com.theveloper.pixelplay.presentation.viewmodel.StablePlayerState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class SaveQueueOverlayData(
    val songs: List<Song>,
    val defaultName: String,
    val onConfirm: (String, Set<String>) -> Unit
)

@Composable
internal fun UnifiedPlayerQueueLayer(
    shouldRenderLayer: Boolean,
    keepQueueSheetWarm: Boolean,
    albumColorScheme: ColorScheme,
    isQueueScrimVisible: Boolean,
    queueScrimAlphaProvider: () -> Float,
    showQueueSheet: Boolean,
    isQueueCollapsing: Boolean,
    queueHiddenOffsetPx: Float,
    queueSheetOffset: Animatable<Float, AnimationVector1D>,
    queueSheetHeightPx: Float,
    onQueueSheetHeightPxChange: (Float) -> Unit,
    configurationResetKey: Any,
    currentPlaybackQueue: ImmutableList<Song>,
    currentQueueSourceName: String,
    currentMediaItemIndex: Int,
    infrequentPlayerState: StablePlayerState,
    activeTimerValueDisplay: State<String?>,
    activeTimerDurationMinutes: State<Int?>,
    playCount: State<Float>,
    isEndOfTrackTimerActive: State<Boolean>,
    onDismissQueue: () -> Unit,
    onSongInfoClick: (Song, Int) -> Unit,
    onPlaySong: (Song, Int) -> Unit,
    onRemoveSong: (String, Int) -> Unit,
    onReorder: (Int, Int) -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onClearQueue: () -> Unit,
    showQueueHistory: Boolean,
    queueUndoBarState: QueueUndoBarState,
    onPreviousSong: () -> Unit,
    onPlayPause: () -> Unit,
    onNextSong: () -> Unit,
    onUndoRemoveSongFromQueue: () -> Unit,
    onCreatePlaylist: (name: String, songIds: List<String>) -> Unit,
    onSetPredefinedTimer: (Int) -> Unit,
    onSetEndOfTrackTimer: (Boolean) -> Unit,
    onOpenCustomTimePicker: () -> Unit,
    onCancelTimer: () -> Unit,
    onCancelCountedPlay: () -> Unit,
    onPlayCounter: (Int) -> Unit,
    onRequestSaveAsPlaylist: (List<Song>, String, (String, Set<String>) -> Unit) -> Unit,
    onQueueDragStart: () -> Unit,
    onQueueDrag: (Float) -> Unit,
    onQueueRelease: (Float, Float) -> Unit,
    queuePredictiveBackProgress: Animatable<Float, AnimationVector1D>,
    queuePredictiveBackSwipeEdge: State<Int?>,
    isContainedInCard: Boolean = false,
    minMeasuredQueueHeightPx: Float = 0f
) {
    if (!shouldRenderLayer) return

    LaunchedEffect(configurationResetKey) {
        onQueueSheetHeightPxChange(0f)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (isQueueScrimVisible) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f)
                    .graphicsLayer { alpha = queueScrimAlphaProvider() }
                    .background(MaterialTheme.colorScheme.scrim)
                    .then(
                        if (showQueueSheet) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onDismissQueue()
                            }
                        } else {
                            Modifier
                        }
                    )
            )
        }

        val shouldRenderQueueSheet = remember(showQueueSheet, keepQueueSheetWarm, queueSheetHeightPx) {
            showQueueSheet || keepQueueSheetWarm || queueSheetHeightPx == 0f
        }

        if (shouldRenderQueueSheet) {
            MaterialTheme(
                colorScheme = albumColorScheme,
                typography = MaterialTheme.typography,
                shapes = MaterialTheme.shapes
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    QueueBottomSheet(
                        modifier = Modifier
                            .then(
                                if (!isContainedInCard) {
                                    Modifier.widthIn(max = 720.dp)
                                } else {
                                    Modifier
                                }
                            )
                            .fillMaxSize()
                            .offset {
                                val offsetVal = if (!showQueueSheet && !isQueueCollapsing && queueHiddenOffsetPx > 0f) {
                                    queueHiddenOffsetPx.roundToInt()
                                } else {
                                    queueSheetOffset.value.roundToInt().coerceAtLeast(0)
                                }
                                IntOffset(0, offsetVal)
                            }
                            .graphicsLayer {
                                alpha = if (showQueueSheet || isQueueCollapsing) 1f else 0f
                            }
                            .onSizeChanged { intSize ->
                                val measuredHeight = intSize.height.toFloat()
                                if (measuredHeight >= minMeasuredQueueHeightPx && abs(queueSheetHeightPx - measuredHeight) > 1f) {
                                    onQueueSheetHeightPxChange(measuredHeight)
                                }
                            },
                        queue = currentPlaybackQueue,
                        currentQueueSourceName = currentQueueSourceName,
                        currentSongId = infrequentPlayerState.currentSong?.id,
                        currentMediaItemIndex = currentMediaItemIndex,
                        isVisible = showQueueSheet,
                        isPlaying = infrequentPlayerState.isPlaying,
                        onDismiss = onDismissQueue,
                        onSongInfoClick = onSongInfoClick,
                        onPlaySong = onPlaySong,
                        onRemoveSong = onRemoveSong,
                        onReorder = onReorder,
                        repeatMode = infrequentPlayerState.repeatMode,
                        isShuffleOn = infrequentPlayerState.isShuffleEnabled,
                        showQueueHistory = showQueueHistory,
                        queueUndoBarState = queueUndoBarState,
                        onToggleRepeat = onToggleRepeat,
                        onToggleShuffle = onToggleShuffle,
                        onClearQueue = onClearQueue,
                        onPreviousSong = onPreviousSong,
                        onPlayPause = onPlayPause,
                        onNextSong = onNextSong,
                        onUndoRemoveSongFromQueue = onUndoRemoveSongFromQueue,
                        onCreatePlaylist = onCreatePlaylist,
                        activeTimerValueDisplay = activeTimerValueDisplay,
                        activeTimerDurationMinutes = activeTimerDurationMinutes,
                        playCount = playCount,
                        isEndOfTrackTimerActive = isEndOfTrackTimerActive,
                        onSetPredefinedTimer = onSetPredefinedTimer,
                        onSetEndOfTrackTimer = onSetEndOfTrackTimer,
                        onOpenCustomTimePicker = onOpenCustomTimePicker,
                        onCancelTimer = onCancelTimer,
                        onCancelCountedPlay = onCancelCountedPlay,
                        onPlayCounter = onPlayCounter,
                        onRequestSaveAsPlaylist = onRequestSaveAsPlaylist,
                        onQueueDragStart = onQueueDragStart,
                        onQueueDrag = onQueueDrag,
                        onQueueRelease = onQueueRelease,
                        predictiveBackProgress = queuePredictiveBackProgress,
                        predictiveBackSwipeEdge = queuePredictiveBackSwipeEdge,
                        queueSheetOffset = queueSheetOffset,
                        isContainedInCard = isContainedInCard
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
internal fun UnifiedPlayerSongInfoLayer(
    selectedSongForInfo: QueueSongSelection?,
    albumColorScheme: ColorScheme,
    playerViewModel: PlayerViewModel,
    playlistViewModel: PlaylistViewModel,
    songInfoBottomSheetViewModel: SongInfoBottomSheetViewModel,
    hasCurrentSong: Boolean,
    currentPlaybackQueueProvider: () -> ImmutableList<Song>,
    currentQueueSourceNameProvider: () -> String,
    onDismissSongInfo: () -> Unit,
    onNavigateToAlbum: (Song) -> Unit,
    onNavigateToArtist: (Song) -> Unit,
    onNavigateToGenre: (Song) -> Unit,
    isContainedInCard: Boolean = false
) {
    selectedSongForInfo?.let { selection ->
        val staticSong = selection.song
        val context = LocalContext.current
        val toastAddedToQueue = stringResource(R.string.library_toast_added_to_queue)
        val toastPlayingNext = stringResource(R.string.library_toast_playing_next)
        var showPlaylistBottomSheet by remember(staticSong.id) { mutableStateOf(false) }
        val playlistUiState by playlistViewModel.uiState.collectAsStateWithLifecycle()
        val hasActiveAiProviderApiKey by playerViewModel.hasActiveAiProviderApiKey.collectAsStateWithLifecycle()
        val audioMeta by songInfoBottomSheetViewModel.audioMeta.collectAsStateWithLifecycle()
        val resolvedArtists by songInfoBottomSheetViewModel.resolvedArtists.collectAsStateWithLifecycle()
        val liveSongState by remember(playerViewModel, staticSong.id) {
            playerViewModel.observeSong(staticSong.id).map { it ?: staticSong }
        }.collectAsStateWithLifecycle(initialValue = staticSong)

        val liveSong = liveSongState
        val songLocationInfo = remember(
            liveSong.id,
            liveSong.contentUriString,
            liveSong.path,
            songInfoBottomSheetViewModel
        ) {
            songInfoBottomSheetViewModel.getSongLocationInfo(liveSong)
        }
        val isSongEditable = remember(
            liveSong.id,
            liveSong.contentUriString,
            liveSong.path,
            songInfoBottomSheetViewModel
        ) {
            songInfoBottomSheetViewModel.isSongEditable(liveSong)
        }

        MaterialTheme(
            colorScheme = albumColorScheme,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes
        ) {
            SongInfoBottomSheet(
                song = liveSong,
                isFavorite = liveSong.isFavorite,
                audioMeta = audioMeta,
                resolvedArtists = resolvedArtists,
                songLocationInfo = songLocationInfo,
                isSongEditable = isSongEditable,
                hasSystemWritePermission = songInfoBottomSheetViewModel::hasSystemWritePermission,
                systemWriteSettingsIntent = songInfoBottomSheetViewModel::createSystemWriteSettingsIntent,
                onLoadAudioMeta = songInfoBottomSheetViewModel::loadAudioMeta,
                onLoadArtistsForSong = songInfoBottomSheetViewModel::loadArtistsForSong,
                onSetSongAsTone = songInfoBottomSheetViewModel::setSongAsTone,
                onToggleFavorite = { playerViewModel.toggleFavoriteSpecificSong(liveSong) },
                onDismiss = {
                    showPlaylistBottomSheet = false
                    onDismissSongInfo()
                },
                onPlaySong = {
                    val queue = currentPlaybackQueueProvider()
                    playerViewModel.showAndPlaySong(
                        song = liveSong,
                        contextSongs = queue,
                        queueName = currentQueueSourceNameProvider(),
                        indexInQueue = selection.indexIn(queue)
                    )
                },
                onAddToQueue = {
                    playerViewModel.addSongToQueue(liveSong)
                    Toast.makeText(context, toastAddedToQueue, Toast.LENGTH_SHORT).show()
                },
                onAddNextToQueue = {
                    playerViewModel.addSongNextToQueue(liveSong)
                    Toast.makeText(context, toastPlayingNext, Toast.LENGTH_SHORT).show()
                },
                onAddToPlayList = {
                    showPlaylistBottomSheet = true
                },
                onDeleteFromDevice = { activity, songToDelete, onResult ->
                    playerViewModel.deleteFromDevice(activity, songToDelete, onResult)
                    onDismissSongInfo()
                },
                onNavigateToAlbum = { onNavigateToAlbum(liveSong) },
                onNavigateToArtist = { onNavigateToArtist(liveSong) },
                onNavigateToGenre = { onNavigateToGenre(liveSong) },
                onEditSong = { title, artist, album, albumArtist, composer, genre, lyrics, trackNumber, discNumber, replayGainTrackGainDb, replayGainAlbumGainDb, coverArtUpdate ->
                    playerViewModel.editSongMetadata(
                        liveSong,
                        title,
                        artist,
                        album,
                        albumArtist,
                        composer,
                        genre,
                        lyrics,
                        trackNumber,
                        discNumber,
                        replayGainTrackGainDb,
                        replayGainAlbumGainDb,
                        coverArtUpdate
                    )
                    onDismissSongInfo()
                },
                removeFromListTrigger = {
                    playerViewModel.removeSongFromQueue(liveSong.id, selection.queueIndex)
                    onDismissSongInfo()
                },
                isContainedInCard = isContainedInCard
            )

            if (showPlaylistBottomSheet) {
                PlaylistBottomSheet(
                    playlistUiState = playlistUiState,
                    songs = listOf(liveSong),
                    onDismiss = { showPlaylistBottomSheet = false },
                    bottomBarHeight = 0.dp,
                    hasActiveAiProviderApiKey = hasActiveAiProviderApiKey,
                    hasCurrentSong = hasCurrentSong,
                    observeSongs = playerViewModel::observeSongs,
                    onCreatePlaylist = { name, songIds ->
                        playlistViewModel.createPlaylist(name = name, songIds = songIds)
                    },
                    onAddOrRemoveSongFromPlaylists = playlistViewModel::addOrRemoveSongFromPlaylists,
                    onAddSongsToPlaylists = playlistViewModel::addSongsToPlaylists,
                    onShowAiPlaylistSheet = playerViewModel::showAiPlaylistSheet,
                    onSendToast = playerViewModel::sendToast,
                    onClearMultiSelection = playerViewModel.multiSelectionStateHolder::clearSelection,
                    isContainedInCard = isContainedInCard
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
internal fun UnifiedPlayerQueueAndSongInfoHost(
    shouldRenderHost: Boolean,
    keepQueueSheetWarm: Boolean,
    isQueueTelemetryActive: Boolean,
    albumColorScheme: ColorScheme,
    isQueueScrimVisible: Boolean,
    queueScrimAlphaProvider: () -> Float,
    showQueueSheet: Boolean,
    isQueueCollapsing: Boolean,
    queueHiddenOffsetPx: Float,
    queueSheetOffset: Animatable<Float, AnimationVector1D>,
    queueSheetHeightPx: Float,
    onQueueSheetHeightPxChange: (Float) -> Unit,
    configurationResetKey: Any,
    currentQueueSourceName: String,
    infrequentPlayerState: StablePlayerState,
    playerViewModel: PlayerViewModel,
    selectedSongForInfo: QueueSongSelection?,
    onSelectedSongForInfoChange: (QueueSongSelection?) -> Unit,
    onAnimateQueueSheet: (Boolean) -> Unit,
    onBeginQueueDrag: () -> Unit,
    onDragQueueBy: (Float) -> Unit,
    onEndQueueDrag: (Float, Float) -> Unit,
    onLaunchSaveQueueOverlay: (List<Song>, String, (String, Set<String>) -> Unit) -> Unit,
    onNavigateToAlbum: (Song) -> Unit,
    onNavigateToArtist: (Song) -> Unit,
    onNavigateToGenre: (Song) -> Unit,
    queuePredictiveBackProgress: Animatable<Float, AnimationVector1D>,
    queuePredictiveBackSwipeEdge: State<Int?>,
    shouldRenderQueueLayer: Boolean = true,
    isContainedInCard: Boolean = false,
    minMeasuredQueueHeightPx: Float = 0f
) {
    if (!shouldRenderHost) return

    // Scoped queue collection: only the queue sheet / song-info host observes
    // the queue. The outer player sheet no longer recomposes on queue changes.
    val playlistViewModel: PlaylistViewModel = hiltViewModel()
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val songInfoBottomSheetViewModel: SongInfoBottomSheetViewModel = hiltViewModel()
    val hasCurrentSong = infrequentPlayerState.currentSong != null &&
        infrequentPlayerState.currentSong != Song.emptySong()
    val currentPlaybackQueue by playerViewModel.queueFlow.collectAsStateWithLifecycle()
    val initialShowQueueHistory = remember(settingsViewModel) {
        settingsViewModel.uiState.value.showQueueHistory
    }
    val showQueueHistory by remember(settingsViewModel) {
        settingsViewModel.uiState
            .map { it.showQueueHistory }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = initialShowQueueHistory)
    val queueUndoBarState by collectQueueUndoBarState(playerViewModel)
    val latestPlaybackQueue = rememberUpdatedState(currentPlaybackQueue)
    val latestQueueSourceName = rememberUpdatedState(currentQueueSourceName)
    val inactiveTimerValueDisplayState = rememberUpdatedState<String?>(null)
    val inactiveTimerDurationMinutesState = rememberUpdatedState<Int?>(null)
    val inactivePlayCountState = rememberUpdatedState(0f)
    val inactiveEndOfTrackTimerActiveState = rememberUpdatedState(false)
    val activeTimerValueDisplay: State<String?> =
        if (isQueueTelemetryActive) {
            playerViewModel.activeTimerValueDisplay.collectAsStateWithLifecycle()
        } else {
            inactiveTimerValueDisplayState
        }
    val activeTimerDurationMinutes: State<Int?> =
        if (isQueueTelemetryActive) {
            playerViewModel.activeTimerDurationMinutes.collectAsStateWithLifecycle()
        } else {
            inactiveTimerDurationMinutesState
        }
    val playCount: State<Float> =
        if (isQueueTelemetryActive) {
            playerViewModel.playCount.collectAsStateWithLifecycle()
        } else {
            inactivePlayCountState
        }
    val isEndOfTrackTimerActive: State<Boolean> =
        if (isQueueTelemetryActive) {
            playerViewModel.isEndOfTrackTimerActive.collectAsStateWithLifecycle()
        } else {
            inactiveEndOfTrackTimerActiveState
        }

    val lyricsPrefs by playerViewModel.lyricsUiPreferences.collectAsStateWithLifecycle()
    CompositionLocalProvider(
        LocalMaterialTheme provides albumColorScheme,
        LocalSolidPlayerControls provides (lyricsPrefs.playerButtonStyle == PlayerButtonStyle.SOLID),
        LocalMulticolorPlaybackButtons provides lyricsPrefs.multicolorPlaybackButtons
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val onDismissQueueRequest = remember(onAnimateQueueSheet) { { onAnimateQueueSheet(false) } }
            val onQueueSongInfoClick = remember(onSelectedSongForInfoChange) {
                { song: Song, index: Int -> onSelectedSongForInfoChange(QueueSongSelection(song, index)) }
            }
            val onPlayQueueSong = remember(playerViewModel) {
                { song: Song, index: Int ->
                    playerViewModel.showAndPlaySong(
                        song = song,
                        contextSongs = latestPlaybackQueue.value,
                        queueName = latestQueueSourceName.value,
                        indexInQueue = index
                    )
                }
            }
            val onRemoveQueueSong = remember(playerViewModel) {
                { id: String, index: Int -> playerViewModel.removeSongFromQueue(id, index) }
            }
            val onReorderQueue = remember(playerViewModel) {
                { from: Int, to: Int -> playerViewModel.reorderQueueItem(from, to) }
            }
            val onToggleRepeat = remember(playerViewModel) { { playerViewModel.cycleRepeatMode() } }
            val onToggleShuffle = remember(playerViewModel) { { playerViewModel.toggleShuffle() } }
            val onClearQueue = remember(playerViewModel) { { playerViewModel.clearQueueExceptCurrent() } }
            val onPreviousQueueSong = remember(playerViewModel) { { playerViewModel.previousSong() } }
            val onTogglePlayPauseQueue = remember(playerViewModel) { { playerViewModel.playPause() } }
            val onNextQueueSong = remember(playerViewModel) { { playerViewModel.nextSong() } }
            val onUndoRemoveQueueSong = remember(playerViewModel) { { playerViewModel.undoRemoveSongFromQueue() } }
            val onCreateQueuePlaylist = remember(playlistViewModel) {
                { name: String, songIds: List<String> ->
                    playlistViewModel.createPlaylist(
                        name = name,
                        songIds = songIds,
                        isQueueGenerated = true
                    )
                }
            }
            val onSetPredefinedTimer = remember(playerViewModel) {
                { minutes: Int -> playerViewModel.setSleepTimer(minutes) }
            }
            val onSetEndOfTrackTimer = remember(playerViewModel) {
                { enable: Boolean -> playerViewModel.setEndOfTrackTimer(enable) }
            }
            val onOpenCustomTimePicker: () -> Unit = remember {
                { Timber.tag("TimerOptions").d("OpenCustomTimePicker clicked") }
            }
            val onCancelTimer = remember(playerViewModel) { { playerViewModel.cancelSleepTimer() } }
            val onCancelCountedPlay = remember(playerViewModel) { playerViewModel::cancelCountedPlay }
            val onPlayCounter = remember(playerViewModel) { playerViewModel::playCounted }
            val onRequestSavePlaylist = remember(onLaunchSaveQueueOverlay) {
                { songs: List<Song>, defName: String, onConf: (String, Set<String>) -> Unit ->
                    onLaunchSaveQueueOverlay(songs, defName, onConf)
                }
            }
            val onQueueStartDrag = remember(onBeginQueueDrag) { { onBeginQueueDrag() } }
            val onQueueDrag = remember(onDragQueueBy) { { drag: Float -> onDragQueueBy(drag) } }
            val onQueueRelease = remember(onEndQueueDrag) {
                { drag: Float, vel: Float -> onEndQueueDrag(drag, vel) }
            }
            val playbackQueueProvider = remember {
                { latestPlaybackQueue.value }
            }
            val queueSourceNameProvider = remember {
                { latestQueueSourceName.value }
            }

            UnifiedPlayerQueueLayer(
                shouldRenderLayer = shouldRenderQueueLayer,
                keepQueueSheetWarm = keepQueueSheetWarm,
                albumColorScheme = albumColorScheme,
                isQueueScrimVisible = isQueueScrimVisible,
                queueScrimAlphaProvider = queueScrimAlphaProvider,
                showQueueSheet = showQueueSheet,
                isQueueCollapsing = isQueueCollapsing,
                queueHiddenOffsetPx = queueHiddenOffsetPx,
                queueSheetOffset = queueSheetOffset,
                queueSheetHeightPx = queueSheetHeightPx,
                onQueueSheetHeightPxChange = onQueueSheetHeightPxChange,
                configurationResetKey = configurationResetKey,
                currentPlaybackQueue = currentPlaybackQueue,
                currentQueueSourceName = currentQueueSourceName,
                currentMediaItemIndex = infrequentPlayerState.currentMediaItemIndex,
                infrequentPlayerState = infrequentPlayerState,
                activeTimerValueDisplay = activeTimerValueDisplay,
                activeTimerDurationMinutes = activeTimerDurationMinutes,
                playCount = playCount,
                isEndOfTrackTimerActive = isEndOfTrackTimerActive,
                onDismissQueue = onDismissQueueRequest,
                onSongInfoClick = onQueueSongInfoClick,
                onPlaySong = onPlayQueueSong,
                onRemoveSong = onRemoveQueueSong,
                onReorder = onReorderQueue,
                onToggleRepeat = onToggleRepeat,
                onToggleShuffle = onToggleShuffle,
                onClearQueue = onClearQueue,
                showQueueHistory = showQueueHistory,
                queueUndoBarState = queueUndoBarState,
                onPreviousSong = onPreviousQueueSong,
                onPlayPause = onTogglePlayPauseQueue,
                onNextSong = onNextQueueSong,
                onUndoRemoveSongFromQueue = onUndoRemoveQueueSong,
                onCreatePlaylist = onCreateQueuePlaylist,
                onSetPredefinedTimer = onSetPredefinedTimer,
                onSetEndOfTrackTimer = onSetEndOfTrackTimer,
                onOpenCustomTimePicker = onOpenCustomTimePicker,
                onCancelTimer = onCancelTimer,
                onCancelCountedPlay = onCancelCountedPlay,
                onPlayCounter = onPlayCounter,
                onRequestSaveAsPlaylist = onRequestSavePlaylist,
                onQueueDragStart = onQueueStartDrag,
                onQueueDrag = onQueueDrag,
                onQueueRelease = onQueueRelease,
                queuePredictiveBackProgress = queuePredictiveBackProgress,
                queuePredictiveBackSwipeEdge = queuePredictiveBackSwipeEdge,
                isContainedInCard = isContainedInCard,
                minMeasuredQueueHeightPx = minMeasuredQueueHeightPx
            )

            UnifiedPlayerSongInfoLayer(
                selectedSongForInfo = selectedSongForInfo,
                albumColorScheme = albumColorScheme,
                playerViewModel = playerViewModel,
                playlistViewModel = playlistViewModel,
                songInfoBottomSheetViewModel = songInfoBottomSheetViewModel,
                hasCurrentSong = hasCurrentSong,
                currentPlaybackQueueProvider = playbackQueueProvider,
                currentQueueSourceNameProvider = queueSourceNameProvider,
                onDismissSongInfo = { onSelectedSongForInfoChange(null) },
                onNavigateToAlbum = onNavigateToAlbum,
                onNavigateToArtist = onNavigateToArtist,
                onNavigateToGenre = onNavigateToGenre,
                isContainedInCard = isContainedInCard
            )
        }
    }
}

@Composable
internal fun UnifiedPlayerSaveQueueLayer(
    pendingOverlay: SaveQueueOverlayData?,
    onDismissOverlay: () -> Unit,
    isContainedInCard: Boolean = false
) {
    pendingOverlay?.let { overlay ->
        SaveQueueAsPlaylistSheet(
            songs = overlay.songs,
            defaultName = overlay.defaultName,
            onDismiss = onDismissOverlay,
            onConfirm = { name, selectedIds ->
                overlay.onConfirm(name, selectedIds)
                onDismissOverlay()
            },
            isContainedInCard = isContainedInCard
        )
    }
}

@OptIn(UnstableApi::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun UnifiedPlayerCastLayer(
    showCastSheet: Boolean,
    internalIsKeyboardVisible: Boolean,
    albumColorScheme: ColorScheme,
    playerViewModel: PlayerViewModel,
    onDismiss: () -> Unit,
    onExpansionChanged: (Float) -> Unit,
    isContainedInCard: Boolean = false
) {
    if (!showCastSheet || internalIsKeyboardVisible) return

    val routes by playerViewModel.castRoutes.collectAsStateWithLifecycle()
    val selectedRoute by playerViewModel.selectedRoute.collectAsStateWithLifecycle()
    val routeVolume by playerViewModel.routeVolume.collectAsStateWithLifecycle()
    val isRefreshingRoutes by playerViewModel.isRefreshingRoutes.collectAsStateWithLifecycle()
    val isWifiEnabled by playerViewModel.isWifiEnabled.collectAsStateWithLifecycle()
    val isWifiRadioOn by playerViewModel.isWifiRadioOn.collectAsStateWithLifecycle()
    val wifiName by playerViewModel.wifiName.collectAsStateWithLifecycle()
    val isBluetoothEnabled by playerViewModel.isBluetoothEnabled.collectAsStateWithLifecycle()
    val bluetoothName by playerViewModel.bluetoothName.collectAsStateWithLifecycle()
    val bluetoothAudioDeviceStates by playerViewModel.bluetoothAudioDeviceStates.collectAsStateWithLifecycle()
    val connectingBluetoothAddress by playerViewModel.connectingBluetoothAddress.collectAsStateWithLifecycle()
    val isRemotePlaybackActive by playerViewModel.isRemotePlaybackActive.collectAsStateWithLifecycle()
    val isCastConnecting by playerViewModel.isCastConnecting.collectAsStateWithLifecycle()
    val localDeviceVolume by playerViewModel.localDeviceVolume.collectAsStateWithLifecycle()
    val localDeviceVolumeLevels = remember(playerViewModel) { playerViewModel.localDeviceVolumeLevels }
    val initialIsPlaying = remember(playerViewModel) {
        playerViewModel.stablePlayerState.value.isPlaying
    }
    val isPlaying by remember(playerViewModel) {
        playerViewModel.stablePlayerState
            .map { it.isPlaying }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = initialIsPlaying)

    val immutableRoutes = remember(routes) { routes.toImmutableList() }
    val immutableBluetoothDevices = remember(bluetoothAudioDeviceStates) {
        bluetoothAudioDeviceStates.map { state ->
            CastBluetoothDevice(
                name = state.name,
                address = state.address,
                isConnected = state.isConnected,
                batteryPercent = state.batteryPercent
            )
        }.toImmutableList()
    }
    val controllerState = CastSheetControllerState(
        routes = immutableRoutes,
        selectedRoute = selectedRoute,
        routeVolume = routeVolume,
        isRefreshingRoutes = isRefreshingRoutes,
        isWifiEnabled = isWifiEnabled,
        isWifiRadioOn = isWifiRadioOn,
        wifiName = wifiName,
        isBluetoothEnabled = isBluetoothEnabled,
        bluetoothName = bluetoothName,
        bluetoothDevices = immutableBluetoothDevices,
        connectingBluetoothAddress = connectingBluetoothAddress,
        isRemotePlaybackActive = isRemotePlaybackActive,
        isCastConnecting = isCastConnecting,
        localDeviceVolume = localDeviceVolume,
        localDeviceVolumeLevels = localDeviceVolumeLevels,
        isPlaying = isPlaying
    )
    val actions = remember(playerViewModel) {
        CastSheetActions(
            onRefreshDevices = {
                playerViewModel.refreshCastRoutes()
                playerViewModel.refreshLocalConnectionInfo(refreshBluetoothDevices = true)
            },
            onSelectRoute = { route ->
                playerViewModel.selectRoute(route)
            },
            onConnectBluetooth = { address ->
                val started = playerViewModel.connectToBluetoothDevice(address)
                if (started) {
                    playerViewModel.refreshLocalConnectionInfo(refreshBluetoothDevices = false)
                }
                started
            },
            onDisconnect = {
                playerViewModel.disconnect()
            },
            onSetRouteVolume = { volume ->
                playerViewModel.setRouteVolume(volume)
            },
            onSetLocalVolume = { volume ->
                playerViewModel.setLocalDeviceVolume(volume)
            }
        )
    }

    CompositionLocalProvider(
        LocalMaterialTheme provides albumColorScheme
    ) {
        MaterialTheme(
            colorScheme = LocalMaterialTheme.current,
            motionScheme = androidx.compose.material3.MotionScheme.expressive(),
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes
        ) {
            CastBottomSheet(
                controllerState = controllerState,
                actions = actions,
                onDismiss = onDismiss,
                onExpansionChanged = onExpansionChanged,
                isContainedInCard = isContainedInCard
            )
        }
    }
}


