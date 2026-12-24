package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.model.Lyrics
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.presentation.components.LocalMaterialTheme
import com.theveloper.pixelplay.presentation.components.QueuePlaylistSongItem
import com.theveloper.pixelplay.presentation.components.SyncedLyricsList
import com.theveloper.pixelplay.ui.theme.PixelPlayGroupShapes
import com.theveloper.pixelplay.ui.theme.ShapeCache
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TabletNowPlayingSidePanel(
    activePanel: NowPlayingSidePanel,
    onSelectPanel: (NowPlayingSidePanel) -> Unit,
    onExpandFullPanel: (NowPlayingSidePanel) -> Unit,
    onClosePanel: () -> Unit,
    currentSong: Song,
    queue: ImmutableList<Song>,
    currentQueueSourceName: String,
    currentMediaItemIndex: Int,
    lyrics: Lyrics?,
    isLoadingLyrics: Boolean,
    playbackPositionFlow: StateFlow<Long>,
    isPlaying: Boolean,
    lyricsSyncOffset: Int,
    useAnimatedLyrics: Boolean,
    animatedLyricsBlurEnabled: Boolean,
    animatedLyricsBlurStrength: Float,
    onSeekTo: (Long) -> Unit,
    onFetchLyricsClick: () -> Unit,
    onPlayQueueSong: (Song, Int) -> Unit,
    onRemoveQueueSong: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = LocalMaterialTheme.current
    val motionScheme = MaterialTheme.motionScheme

    MaterialTheme(
        colorScheme = scheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
        Surface(
            modifier = modifier
                .pointerInput(Unit) {
                    // Consume vertical drags inside the panel so the outer queue-open flick
                    // does not hijack scrolling inside inline Lyrics or Queue.
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, _ -> change.consume() },
                        onDragEnd = {},
                        onDragCancel = {}
                    )
                },
            shape = RoundedCornerShape(PixelPlayGroupShapes.PaneContainerRadius),
            color = scheme.onPrimaryContainer.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, scheme.onPrimaryContainer.copy(alpha = 0.12f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                // Header: Morphing Lyrics / Up Next segmented tabs + Expand & Close buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(ShapeCache.smoothPill)
                            .background(scheme.onPrimaryContainer.copy(alpha = 0.10f))
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SidePanelTabPill(
                            selected = activePanel == NowPlayingSidePanel.LYRICS,
                            label = stringResource(R.string.player_panel_lyrics),
                            onClick = { onSelectPanel(NowPlayingSidePanel.LYRICS) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Lyrics,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                        SidePanelTabPill(
                            selected = activePanel == NowPlayingSidePanel.QUEUE,
                            label = stringResource(R.string.player_panel_up_next),
                            onClick = { onSelectPanel(NowPlayingSidePanel.QUEUE) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.rounded_queue_music_24),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }

                    val expandInteraction = remember { MutableInteractionSource() }
                    val closeInteraction = remember { MutableInteractionSource() }
                    val actionIndication = remember { ripple(bounded = false, radius = 24.dp) }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(
                                    interactionSource = expandInteraction,
                                    indication = actionIndication,
                                    role = Role.Button
                                ) { onExpandFullPanel(activePanel) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onPrimaryContainer.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInFull,
                                    contentDescription = stringResource(R.string.player_panel_expand_fullscreen),
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(
                                    interactionSource = closeInteraction,
                                    indication = actionIndication,
                                    role = Role.Button
                                ) { onClosePanel() },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onPrimaryContainer.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.player_panel_close),
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedContent(
                    targetState = activePanel,
                    transitionSpec = {
                        fadeIn(animationSpec = motionScheme.fastEffectsSpec()) togetherWith
                            fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    label = "SidePanelBodyContent"
                ) { panel ->
                    when (panel) {
                        NowPlayingSidePanel.LYRICS -> {
                            InlineLyricsPanelContent(
                                lyrics = lyrics,
                                isLoadingLyrics = isLoadingLyrics,
                                playbackPositionFlow = playbackPositionFlow,
                                isPlaying = isPlaying,
                                lyricsSyncOffset = lyricsSyncOffset,
                                useAnimatedLyrics = useAnimatedLyrics,
                                animatedLyricsBlurEnabled = animatedLyricsBlurEnabled,
                                animatedLyricsBlurStrength = animatedLyricsBlurStrength,
                                onSeekTo = onSeekTo,
                                onFetchLyricsClick = onFetchLyricsClick
                            )
                        }
                        NowPlayingSidePanel.QUEUE, NowPlayingSidePanel.NONE -> {
                            InlineQueuePanelContent(
                                currentSong = currentSong,
                                queue = queue,
                                currentQueueSourceName = currentQueueSourceName,
                                currentMediaItemIndex = currentMediaItemIndex,
                                isPlaying = isPlaying,
                                onPlayQueueSong = onPlayQueueSong,
                                onRemoveQueueSong = onRemoveQueueSong,
                                onExpandQueueSheet = { onExpandFullPanel(NowPlayingSidePanel.QUEUE) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SidePanelTabPill(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    leadingIcon: @Composable () -> Unit
) {
    val scheme = LocalMaterialTheme.current
    val motionScheme = MaterialTheme.motionScheme
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 50.dp else 14.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "SidePanelTabCorner"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            scheme.onPrimaryContainer
        } else {
            scheme.onPrimaryContainer.copy(alpha = 0f)
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "SidePanelTabContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            scheme.primaryContainer
        } else {
            scheme.onPrimaryContainer.copy(alpha = 0.82f)
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "SidePanelTabContent"
    )

    val tabInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = tabInteraction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(38.dp)
                .clip(RoundedCornerShape(cornerRadius))
                .background(containerColor)
                .indication(tabInteraction, ripple())
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            androidx.compose.material3.LocalContentColor.provides(contentColor).let {
                androidx.compose.runtime.CompositionLocalProvider(it) {
                    leadingIcon()
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun InlineLyricsPanelContent(
    lyrics: Lyrics?,
    isLoadingLyrics: Boolean,
    playbackPositionFlow: StateFlow<Long>,
    isPlaying: Boolean,
    lyricsSyncOffset: Int,
    useAnimatedLyrics: Boolean,
    animatedLyricsBlurEnabled: Boolean,
    animatedLyricsBlurStrength: Float,
    onSeekTo: (Long) -> Unit,
    onFetchLyricsClick: () -> Unit
) {
    val scheme = LocalMaterialTheme.current
    val motionScheme = MaterialTheme.motionScheme
    val syncedLines = lyrics?.synced
    val plainLines = lyrics?.plain

    when {
        !syncedLines.isNullOrEmpty() -> {
            val listState = rememberLazyListState()
            SyncedLyricsList(
                lines = syncedLines,
                listState = listState,
                playbackPositionFlow = playbackPositionFlow,
                isPlaying = isPlaying,
                lyricsSyncOffset = lyricsSyncOffset,
                accentColor = scheme.onPrimaryContainer,
                textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = null),
                onLineClick = { line -> onSeekTo(line.time.toLong()) },
                highlightZoneFraction = 0.24f,
                highlightOffsetDp = 16.dp,
                autoscrollAnimationSpec = motionScheme.defaultSpatialSpec(),
                useAnimatedLyrics = useAnimatedLyrics,
                animatedLyricsBlurEnabled = animatedLyricsBlurEnabled,
                animatedLyricsBlurStrength = animatedLyricsBlurStrength,
                immersiveMode = false,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 24.dp, horizontal = 8.dp)
            )
        }
        !plainLines.isNullOrEmpty() -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 16.dp, horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(
                    items = plainLines,
                    key = { index, line -> "${index}_$line" }
                ) { _, line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = null),
                        color = scheme.onPrimaryContainer.copy(alpha = 0.88f)
                    )
                }
            }
        }
        isLoadingLyrics -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LoadingIndicator(color = scheme.onPrimaryContainer)
                    Text(
                        text = stringResource(R.string.lyrics_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.80f)
                    )
                }
            }
        }
        else -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = null,
                        tint = scheme.onPrimaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = stringResource(R.string.player_lyrics_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                    FilledTonalButton(
                        onClick = onFetchLyricsClick,
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = scheme.onPrimaryContainer,
                            contentColor = scheme.primaryContainer
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.player_lyrics_fetch_action),
                            style = MaterialTheme.typography.labelLargeEmphasized
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun InlineQueuePanelContent(
    currentSong: Song,
    queue: ImmutableList<Song>,
    currentQueueSourceName: String,
    currentMediaItemIndex: Int,
    isPlaying: Boolean,
    onPlayQueueSong: (Song, Int) -> Unit,
    onRemoveQueueSong: (String) -> Unit,
    onExpandQueueSheet: () -> Unit
) {
    val scheme = LocalMaterialTheme.current
    if (queue.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.player_queue_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onPrimaryContainer.copy(alpha = 0.80f),
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val resolvedCurrentIndex = remember(queue, currentSong.id, currentMediaItemIndex) {
        if (currentMediaItemIndex in queue.indices && queue[currentMediaItemIndex].id == currentSong.id) {
            currentMediaItemIndex
        } else {
            queue.indexOfFirst { it.id == currentSong.id }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(resolvedCurrentIndex) {
        if (resolvedCurrentIndex >= 0) {
            listState.scrollToItem((resolvedCurrentIndex - 1).coerceAtLeast(0))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = localizedQueueSourceName(currentQueueSourceName)
                    .ifBlank { stringResource(R.string.queue_next_up_label) },
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = scheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = pluralStringResource(R.plurals.queue_tracks_lined_up, queue.size, queue.size),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onPrimaryContainer.copy(alpha = 0.72f)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(
                items = queue,
                key = { index, song -> "${song.id}_$index" }
            ) { index, song ->
                val isCurrent = index == resolvedCurrentIndex
                QueuePlaylistSongItem(
                    onClick = { onPlayQueueSong(song, index) },
                    song = song,
                    isCurrentSong = isCurrent,
                    isPlaying = isPlaying,
                    isDragging = false,
                    onRemoveClick = { onRemoveQueueSong(song.id) },
                    dragHandle = {},
                    isReorderModeEnabled = false,
                    onMoreOptionsClick = { onExpandQueueSheet() },
                    isDragHandleVisible = false,
                    isRemoveButtonVisible = !isCurrent,
                    enableSwipeToDismiss = !isCurrent,
                    swipeStateIdentity = index.toLong(),
                    onDismissSong = { onRemoveQueueSong(song.id) },
                    isFromPlaylist = true,
                    containerColorOverride = if (isCurrent) {
                        scheme.onPrimaryContainer
                    } else {
                        scheme.onPrimaryContainer.copy(alpha = 0.10f)
                    },
                    titleColorOverride = if (isCurrent) {
                        scheme.primaryContainer
                    } else {
                        scheme.onPrimaryContainer
                    },
                    artistColorOverride = if (isCurrent) {
                        scheme.primaryContainer.copy(alpha = 0.78f)
                    } else {
                        scheme.onPrimaryContainer.copy(alpha = 0.72f)
                    },
                    playingEqColorOverride = scheme.primaryContainer,
                    moreButtonContainerColorOverride = if (isCurrent) {
                        scheme.primaryContainer.copy(alpha = 0.16f)
                    } else {
                        scheme.onPrimaryContainer.copy(alpha = 0.14f)
                    },
                    moreButtonContentColorOverride = if (isCurrent) {
                        scheme.primaryContainer
                    } else {
                        scheme.onPrimaryContainer
                    },
                    flatElevation = true
                )
            }
        }
    }
}
