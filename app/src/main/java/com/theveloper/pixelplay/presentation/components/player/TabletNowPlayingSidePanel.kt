package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.PointerEventPass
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
import com.theveloper.pixelplay.data.network.lyrics.LyricsProviderType
import com.theveloper.pixelplay.data.preferences.PlayerButtonStyle
import com.theveloper.pixelplay.data.preferences.LyricsUiPreferences
import com.theveloper.pixelplay.presentation.components.LocalMaterialTheme
import com.theveloper.pixelplay.presentation.components.LyricsSheetColors
import com.theveloper.pixelplay.presentation.components.LyricsSyncControls
import com.theveloper.pixelplay.presentation.components.QueueDragHandle
import com.theveloper.pixelplay.presentation.components.QueuePlaylistSongItem
import com.theveloper.pixelplay.presentation.components.QueueReorderableRow
import com.theveloper.pixelplay.presentation.components.QueueUndoBar
import com.theveloper.pixelplay.presentation.components.QueueUndoBarState
import com.theveloper.pixelplay.presentation.components.SyncedLyricsList
import com.theveloper.pixelplay.presentation.components.hasRomanization
import com.theveloper.pixelplay.presentation.components.hasTranslation
import com.theveloper.pixelplay.presentation.components.lyricsSheetColors
import com.theveloper.pixelplay.presentation.components.rememberQueueReorderState
import com.theveloper.pixelplay.presentation.components.resolveSeekPositionMs
import com.theveloper.pixelplay.presentation.components.subcomps.LyricsMoreBottomSheet
import com.theveloper.pixelplay.ui.theme.PixelPlayGroupShapes
import com.theveloper.pixelplay.ui.theme.ShapeCache
import com.theveloper.pixelplay.utils.ProviderText
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import com.theveloper.pixelplay.presentation.components.contentSwitch

/** What the lyrics menu of [TabletNowPlayingSidePanel] can do; the choices match the phone menu. */
internal class SidePanelLyricsActions(
    val onSyncOffsetChange: (Int) -> Unit,
    val onSaveAsLrc: () -> Unit,
    val onReset: () -> Unit,
    val onTranslateViaAi: () -> Unit,
    val onShareCard: () -> Unit,
    val onOpenProviders: () -> Unit,
    val onKeepScreenOnChange: (Boolean) -> Unit,
    val onAlignmentChange: (String) -> Unit,
    val onShowTranslationChange: (Boolean) -> Unit,
    val onShowRomanizationChange: (Boolean) -> Unit,
    val onImmersiveTemporarilyDisabledChange: (Boolean) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TabletNowPlayingSidePanel(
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
    lyricsPrefs: LyricsUiPreferences,
    lyricsActions: SidePanelLyricsActions,
    immersiveLyricsEnabled: Boolean,
    immersiveLyricsTimeout: Long,
    isImmersiveTemporarilyDisabled: Boolean,
    onSeekTo: (Long) -> Unit,
    onFetchLyricsClick: () -> Unit,
    onPlayQueueSong: (Song, Int) -> Unit,
    onRemoveQueueSong: (String, Int) -> Unit,
    onReorderQueueSong: (from: Int, to: Int) -> Unit,
    onQueueSongInfoClick: (Song, Int) -> Unit,
    queueUndoBarState: QueueUndoBarState,
    onUndoRemoveQueueSong: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = LocalMaterialTheme.current
    val motionScheme = MaterialTheme.motionScheme
    val isLyricsPanel = activePanel == NowPlayingSidePanel.LYRICS
    val isBlended = lyricsPrefs.playerButtonStyle == PlayerButtonStyle.BLENDED
    val panelColors = remember(scheme, isBlended) { lyricsSheetColors(scheme, isBlended) }
    var showLyricsMenu by remember { mutableStateOf(false) }
    var showSyncControls by remember { mutableStateOf(false) }

    // Immersive lyrics, as on the full lyrics screen: the header hides and the text grows until a touch.
    val canBeImmersive = immersiveLyricsEnabled && !isImmersiveTemporarilyDisabled && isLyricsPanel &&
        !lyrics?.synced.isNullOrEmpty() && !showLyricsMenu && !showSyncControls
    var interactionCount by remember { mutableIntStateOf(0) }
    var isImmersive by remember { mutableStateOf(false) }
    LaunchedEffect(canBeImmersive, immersiveLyricsTimeout, interactionCount) {
        isImmersive = false
        if (canBeImmersive) {
            delay(immersiveLyricsTimeout)
            isImmersive = true
        }
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
        Surface(
            modifier = modifier
                .pointerInput(Unit) {
                    // Counted on release: the header coming back must not move a line under the finger.
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                        } while (event.changes.any { it.pressed })
                        interactionCount++
                    }
                }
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
            // Tonal layer on the ambient background in every style, so panel and player read as one surface.
            color = scheme.onPrimaryContainer.copy(alpha = 0.08f),
            contentColor = panelColors.content,
            border = BorderStroke(1.dp, scheme.onPrimaryContainer.copy(alpha = 0.12f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                // Header: Morphing Lyrics / Up Next segmented tabs + Menu (lyrics) or Expand (queue) & Close buttons
                AnimatedVisibility(
                    visible = !isImmersive,
                    enter = expandVertically(motionScheme.defaultSpatialSpec()) +
                        fadeIn(motionScheme.fastEffectsSpec()),
                    exit = shrinkVertically(motionScheme.defaultSpatialSpec()) +
                        fadeOut(motionScheme.fastEffectsSpec())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .height(48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(ShapeCache.smoothPill)
                                .background(if (isBlended) scheme.onPrimaryContainer.copy(alpha = 0.10f) else panelColors.controlContainer)
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SidePanelTabPill(
                                selected = activePanel == NowPlayingSidePanel.LYRICS,
                                label = stringResource(R.string.player_panel_lyrics),
                                colors = panelColors,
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
                                colors = panelColors,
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

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PlayerRoundIconButton(
                                onClick = {
                                    if (isLyricsPanel) showLyricsMenu = true else onExpandFullPanel(activePanel)
                                },
                                colors = panelColors.iconButton,
                                visualSize = 38.dp
                            ) {
                                Icon(
                                    imageVector = if (isLyricsPanel) {
                                        Icons.Filled.MoreVert
                                    } else {
                                        Icons.Rounded.OpenInFull
                                    },
                                    contentDescription = stringResource(
                                        if (isLyricsPanel) {
                                            R.string.queue_cd_more_action
                                        } else {
                                            R.string.player_panel_expand_fullscreen
                                        }
                                    ),
                                    modifier = Modifier.size(if (isLyricsPanel) 22.dp else 18.dp)
                                )
                            }
                            PlayerRoundIconButton(
                                onClick = onClosePanel,
                                colors = panelColors.iconButton,
                                visualSize = 38.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.player_panel_close),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = activePanel,
                    transitionSpec = { contentSwitch() },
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
                                lyricsPrefs = lyricsPrefs,
                                colors = panelColors,
                                immersiveMode = isImmersive,
                                onSeekTo = { positionMs ->
                                    // Also brings the header back for accessibility services, which send no touch.
                                    interactionCount++
                                    onSeekTo(positionMs)
                                },
                                onFetchLyricsClick = onFetchLyricsClick
                            )
                        }
                        NowPlayingSidePanel.QUEUE, NowPlayingSidePanel.NONE -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                InlineQueuePanelContent(
                                    currentSong = currentSong,
                                    queue = queue,
                                    currentQueueSourceName = currentQueueSourceName,
                                    currentMediaItemIndex = currentMediaItemIndex,
                                    isPlaying = isPlaying,
                                    onPlayQueueSong = onPlayQueueSong,
                                    onRemoveQueueSong = onRemoveQueueSong,
                                    onReorderQueueSong = onReorderQueueSong,
                                    onQueueSongInfoClick = onQueueSongInfoClick
                                )
                                QueueUndoBar(
                                    state = queueUndoBarState,
                                    onUndo = onUndoRemoveQueueSong,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(horizontal = 12.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isLyricsPanel && showSyncControls && !lyrics?.synced.isNullOrEmpty(),
                    enter = expandVertically(motionScheme.defaultSpatialSpec()) +
                        fadeIn(motionScheme.fastEffectsSpec()),
                    exit = shrinkVertically(motionScheme.defaultSpatialSpec()) +
                        fadeOut(motionScheme.fastEffectsSpec())
                ) {
                    LyricsSyncControls(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        offsetMillis = lyricsSyncOffset,
                        onOffsetChange = lyricsActions.onSyncOffsetChange,
                        backgroundColor = panelColors.controlContainer,
                        accentColor = panelColors.syncButtonContainer,
                        onAccentColor = panelColors.syncButtonContent,
                        onBackgroundColor = panelColors.controlContent
                    )
                }
            }

            if (isLyricsPanel && showLyricsMenu) {
                LyricsMoreBottomSheet(
                    onDismissRequest = { showLyricsMenu = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    lyrics = lyrics,
                    showSyncedLyrics = !lyrics?.synced.isNullOrEmpty(),
                    isSyncControlsVisible = showSyncControls,
                    onSaveLyricsAsLrc = lyricsActions.onSaveAsLrc,
                    onResetImportedLyrics = lyricsActions.onReset,
                    onTranslateViaAi = lyricsActions.onTranslateViaAi,
                    onToggleSyncControls = { showSyncControls = !showSyncControls },
                    onOpenShareCardClick = lyricsActions.onShareCard,
                    onOpenProvidersChainClick = lyricsActions.onOpenProviders,
                    onOpenFullViewClick = { onExpandFullPanel(NowPlayingSidePanel.LYRICS) },
                    // The shuffle, repeat and favorite buttons are already next to the panel.
                    showPlaybackToggles = false,
                    isImmersiveTemporarilyDisabled = isImmersiveTemporarilyDisabled,
                    onSetImmersiveTemporarilyDisabled = lyricsActions.onImmersiveTemporarilyDisabledChange,
                    keepScreenOn = lyricsPrefs.keepScreenOn,
                    onKeepScreenOnChange = lyricsActions.onKeepScreenOnChange,
                    lyricsAlignment = lyricsPrefs.lyricsAlignment,
                    onLyricsAlignmentChange = lyricsActions.onAlignmentChange,
                    hasTranslatedLyrics = remember(lyrics) { lyrics.hasTranslation() },
                    hasRomanizedLyrics = remember(lyrics) { lyrics.hasRomanization() },
                    showTranslation = lyricsPrefs.showLyricsTranslation,
                    showRomanization = lyricsPrefs.showLyricsRomanization,
                    onShowTranslationChange = lyricsActions.onShowTranslationChange,
                    onShowRomanizationChange = lyricsActions.onShowRomanizationChange,
                    immersiveLyricsEnabled = immersiveLyricsEnabled,
                    isShuffleEnabled = false,
                    repeatMode = 0,
                    isFavoriteProvider = { false },
                    onShuffleToggle = {},
                    onRepeatToggle = {},
                    onFavoriteToggle = {},
                    isContainedInCard = true
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SidePanelTabPill(
    selected: Boolean,
    label: String,
    colors: LyricsSheetColors,
    onClick: () -> Unit,
    leadingIcon: @Composable () -> Unit
) {
    val motionScheme = MaterialTheme.motionScheme
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 50.dp else 14.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "SidePanelTabCorner"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            colors.accent
        } else {
            colors.accent.copy(alpha = 0f)
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "SidePanelTabContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            colors.accentContent
        } else {
            colors.controlContent.copy(alpha = 0.82f)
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

@Composable
private fun InlineLyricsPanelContent(
    lyrics: Lyrics?,
    isLoadingLyrics: Boolean,
    playbackPositionFlow: StateFlow<Long>,
    isPlaying: Boolean,
    lyricsSyncOffset: Int,
    lyricsPrefs: LyricsUiPreferences,
    colors: LyricsSheetColors,
    immersiveMode: Boolean,
    onSeekTo: (Long) -> Unit,
    onFetchLyricsClick: () -> Unit
) {
    AnimatedContent(
        targetState = lyrics to isLoadingLyrics,
        transitionSpec = { contentSwitch() },
        modifier = Modifier.fillMaxSize(),
        label = "SidePanelLyricsState"
    ) { (shownLyrics, isLoading) ->
        InlineLyricsPanelBody(
            lyrics = shownLyrics,
            isLoadingLyrics = isLoading,
            playbackPositionFlow = playbackPositionFlow,
            isPlaying = isPlaying,
            lyricsSyncOffset = lyricsSyncOffset,
            lyricsPrefs = lyricsPrefs,
            colors = colors,
            immersiveMode = immersiveMode,
            onSeekTo = onSeekTo,
            onFetchLyricsClick = onFetchLyricsClick
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun InlineLyricsPanelBody(
    lyrics: Lyrics?,
    isLoadingLyrics: Boolean,
    playbackPositionFlow: StateFlow<Long>,
    isPlaying: Boolean,
    lyricsSyncOffset: Int,
    lyricsPrefs: LyricsUiPreferences,
    colors: LyricsSheetColors,
    immersiveMode: Boolean,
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
                accentColor = colors.lyricHighlight,
                textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = null),
                onLineClick = { line ->
                    onSeekTo(resolveSeekPositionMs(line.time.toLong(), lyricsSyncOffset))
                },
                highlightZoneFraction = 0.24f,
                highlightOffsetDp = 16.dp,
                autoscrollAnimationSpec = motionScheme.defaultSpatialSpec(),
                useAnimatedLyrics = lyricsPrefs.useAnimatedLyrics,
                animatedLyricsBlurEnabled = lyricsPrefs.animatedLyricsBlurEnabled && !lyricsPrefs.disableBlurAllOver,
                animatedLyricsBlurStrength = lyricsPrefs.animatedLyricsBlurStrength,
                immersiveMode = immersiveMode,
                lyricsAlignment = lyricsPrefs.lyricsAlignment,
                showTranslation = lyricsPrefs.showLyricsTranslation,
                showRomanization = lyricsPrefs.showLyricsRomanization,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 24.dp, horizontal = 8.dp),
                footer = {
                    lyrics.provider?.takeIf { it.isNotBlank() }?.let { providerName ->
                        item(key = "provider_text") {
                            ProviderText(
                                providerText = stringResource(R.string.lyrics_provided_by),
                                uri = LyricsProviderType.resolveWebsiteUri(providerName),
                                providerName = providerName,
                                textAlign = TextAlign.Center,
                                accentColor = colors.lyricHighlight,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp)
                            )
                        }
                    }
                }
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
    onRemoveQueueSong: (String, Int) -> Unit,
    onReorderQueueSong: (from: Int, to: Int) -> Unit,
    onQueueSongInfoClick: (Song, Int) -> Unit
) {
    val scheme = LocalMaterialTheme.current
    val isSolidStyle = LocalSolidPlayerControls.current
    val moreButtonColors = playerIconButtonColors(scheme, isSolidStyle)
    // The playing song uses the same accent as the switched-on buttons next to the panel.
    val currentColors = if (isSolidStyle) {
        PlayerControlColors(container = scheme.primary, content = scheme.onPrimary)
    } else {
        PlayerControlColors(container = scheme.onPrimaryContainer, content = scheme.primaryContainer)
    }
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
    val reorder = rememberQueueReorderState(
        queue = queue,
        displaySongs = queue,
        queueIndexOffset = 0,
        lazyListState = listState,
        onReorder = onReorderQueueSong
    )
    LaunchedEffect(resolvedCurrentIndex) {
        if (resolvedCurrentIndex >= 0 && !reorder.isActive) {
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
            userScrollEnabled = !reorder.isActive,
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                count = queue.size,
                key = { index -> reorder.keyAt(index) },
                contentType = { "queue_song" }
            ) { index ->
                val song = reorder.songAt(index) ?: return@items
                val queueIndex = reorder.queueIndexAt(index)
                val rowKey = reorder.keyAt(index)
                val isCurrent = queueIndex == resolvedCurrentIndex
                // Same rule as the phone queue: only songs that are still to come can move.
                val canReorder = queueIndex > resolvedCurrentIndex
                QueueReorderableRow(
                    reorder = reorder,
                    rowKey = rowKey,
                    canReorder = canReorder
                ) { rowModifier, isDragging ->
                    // The row is see-through at rest; it turns solid so the rows below it do not show.
                    val restingContainer = scheme.onPrimaryContainer.copy(alpha = 0.10f)
                    val rowContainer by animateColorAsState(
                        targetValue = if (isDragging) {
                            scheme.onPrimaryContainer.copy(alpha = 0.28f).compositeOver(scheme.primaryContainer)
                        } else {
                            restingContainer
                        },
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "queueRowContainer"
                    )
                    QueuePlaylistSongItem(
                        modifier = rowModifier,
                        onClick = { onPlayQueueSong(song, queueIndex) },
                        song = song,
                        isCurrentSong = isCurrent,
                        isPlaying = isPlaying,
                        isDragging = isDragging,
                        onRemoveClick = { onRemoveQueueSong(song.id, queueIndex) },
                        dragHandle = {
                            QueueDragHandle(
                                reorder = reorder,
                                tint = scheme.onPrimaryContainer.copy(alpha = 0.72f)
                            )
                        },
                        isReorderModeEnabled = false,
                        onMoreOptionsClick = { onQueueSongInfoClick(song, queueIndex) },
                        isDragHandleVisible = canReorder,
                        isRemoveButtonVisible = !isCurrent,
                        enableSwipeToDismiss = !isCurrent,
                        swipeStateIdentity = rowKey,
                        onDismissSong = { onRemoveQueueSong(song.id, queueIndex) },
                        isFromPlaylist = true,
                        containerColorOverride = if (isCurrent) {
                            currentColors.container
                        } else {
                            rowContainer
                        },
                        titleColorOverride = if (isCurrent) {
                            currentColors.content
                        } else {
                            scheme.onPrimaryContainer
                        },
                        artistColorOverride = if (isCurrent) {
                            currentColors.content.copy(alpha = 0.78f)
                        } else {
                            scheme.onPrimaryContainer.copy(alpha = 0.72f)
                        },
                        playingEqColorOverride = currentColors.content,
                        moreButtonContainerColorOverride = if (isCurrent) {
                            currentColors.content.copy(alpha = 0.16f)
                        } else {
                            moreButtonColors.container
                        },
                        moreButtonContentColorOverride = if (isCurrent) {
                            currentColors.content
                        } else {
                            moreButtonColors.content
                        },
                        flatElevation = true
                    )
                }
            }
        }
    }
}
