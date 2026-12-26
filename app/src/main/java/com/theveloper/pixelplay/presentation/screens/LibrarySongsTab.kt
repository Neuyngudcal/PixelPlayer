package com.theveloper.pixelplay.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.theveloper.pixelplay.data.model.LibraryTabId
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.data.model.StorageFilter
import com.theveloper.pixelplay.data.model.SortOption
import com.theveloper.pixelplay.presentation.components.MiniPlayerHeight
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import com.theveloper.pixelplay.presentation.components.subcomps.EnhancedSongListItem
import com.theveloper.pixelplay.presentation.components.subcomps.SongAlbumGridItem
import com.theveloper.pixelplay.presentation.components.subcomps.songAlbumGridCardHeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.paging.compose.LazyPagingItems
import androidx.paging.LoadState
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.presentation.components.ExpressiveScrollBar
import com.theveloper.pixelplay.ui.theme.LocalPixelPlayWindowInfo
import com.theveloper.pixelplay.ui.theme.LocalShowScrollbar
import com.theveloper.pixelplay.ui.theme.LocalSpacing
import com.theveloper.pixelplay.presentation.components.rememberAdaptiveCardGrid
import com.theveloper.pixelplay.presentation.components.songFastScrollLabel
import androidx.compose.ui.text.style.TextOverflow


private const val SkeletonCardCount = 8

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibrarySongsTab(
    songs: LazyPagingItems<Song>, // Changed from ImmutableList<Song>
    isLoading: Boolean, // Kept for initial load or other states, though Paging has its own
    playerViewModel: PlayerViewModel,
    bottomBarHeight: Dp,
    onMoreOptionsClick: (Song) -> Unit,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    sortOption: SortOption, // Added sortOption parameter
    // Multi-selection parameters
    isSelectionMode: Boolean = false,
    selectedSongIds: Set<String> = emptySet(),
    onSongLongPress: (Song) -> Unit = {},
    onSongSelectionToggle: (Song) -> Unit = {},
    getSelectionIndex: (String) -> Int? = { null },
    onLocateCurrentSongVisibilityChanged: (Boolean) -> Unit = {},
    onRegisterLocateCurrentSongAction: ((() -> Unit)?) -> Unit = {},
    storageFilter: StorageFilter = StorageFilter.ALL,
    hasCurrentSong: Boolean = false,
    isAlbumView: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    gridState: LazyGridState = rememberLazyGridState()
) {
    val dummyListState = rememberLazyListState()
    val dummyGridState = rememberLazyGridState()
    val dockedGridState = rememberSaveable { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()
    val coroutineScope = rememberCoroutineScope()
    val visibilityCallback by rememberUpdatedState(onLocateCurrentSongVisibilityChanged)
    val registerActionCallback by rememberUpdatedState(onRegisterLocateCurrentSongAction)
    val songFastScrollLabelProvider = remember(songs, sortOption) {
        { index: Int ->
            songFastScrollLabel(
                song = songs.peek(index),
                sortOption = sortOption
            )
        }
    }
    var lastHandledSongSortKey by remember { mutableStateOf(sortOption.storageKey) }
    var pendingSongSortScrollReset by remember { mutableStateOf(false) }
    var songSortSawRefreshLoading by remember { mutableStateOf(false) }
    val currentSongId by remember(playerViewModel) {
        playerViewModel.stablePlayerState
            .map { it.currentSong?.id }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)
    val isPlaying by remember(playerViewModel) {
        playerViewModel.stablePlayerState
            .map { it.isPlaying }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    // Scroll Handler from ViewModel
    LaunchedEffect(isAlbumView) {
        playerViewModel.scrollToIndexEvent.collect { index ->
            if (index >= 0) {
                if (isAlbumView) {
                    val firstVisible = gridState.firstVisibleItemIndex
                    if (Math.abs(index - firstVisible) > 20) {
                        gridState.scrollToItem(index)
                    } else {
                        gridState.animateScrollToItem(index)
                    }
                } else {
                    val firstVisible = listState.firstVisibleItemIndex
                    if (Math.abs(index - firstVisible) > 20) {
                        listState.scrollToItem(index)
                    } else {
                        listState.animateScrollToItem(index)
                    }
                }
            }
        }
    }

    // New action just triggers the ViewModel request
    val locateCurrentSongAction: (() -> Unit)? = remember(currentSongId) {
        if (currentSongId == null) {
            null
        } else {
            {
                playerViewModel.requestLocateCurrentSong()
            }
        }
    }

    LaunchedEffect(locateCurrentSongAction) {
        registerActionCallback(locateCurrentSongAction)
    }

    LaunchedEffect(sortOption) {
        val currentSortKey = sortOption.storageKey
        if (currentSortKey == lastHandledSongSortKey) return@LaunchedEffect
        lastHandledSongSortKey = currentSortKey
        pendingSongSortScrollReset = true
        songSortSawRefreshLoading = false
        if (isAlbumView) {
            gridState.scrollToItem(0)
        } else {
            listState.scrollToItem(0)
        }
    }

    // Apply a second reset after paging finishes refresh, to avoid key-anchor jumps.
    LaunchedEffect(songs.loadState.refresh, pendingSongSortScrollReset, isAlbumView) {
        if (!pendingSongSortScrollReset) return@LaunchedEffect
        if (songs.loadState.refresh is LoadState.Loading) {
            songSortSawRefreshLoading = true
            return@LaunchedEffect
        }
        if (!songSortSawRefreshLoading) return@LaunchedEffect
        if (isAlbumView) {
            gridState.scrollToItem(0)
        } else {
            listState.scrollToItem(0)
        }
        pendingSongSortScrollReset = false
    }

    // Visibility Logic:
    // Compute currentSongListIndex off the Main Thread to avoid snapshot list allocation & scan during composition.
    LaunchedEffect(songs.itemCount, isLoading, listState, gridState, isAlbumView, currentSongId) {
        if (songs.itemCount == 0 || isLoading || currentSongId == null) {
            visibilityCallback(false)
            return@LaunchedEffect
        }

        val snapshot = songs.itemSnapshotList
        val currentSongListIndex = withContext(Dispatchers.Default) {
            val indexInSnapshot = snapshot.items.indexOfFirst { it.id == currentSongId }
            if (indexInSnapshot != -1) {
                indexInSnapshot + snapshot.placeholdersBefore
            } else {
                -1
            }
        }

        if (currentSongListIndex == -1) {
            visibilityCallback(true)
            return@LaunchedEffect
        }

        // If song IS loaded, check visibility using layout info
        snapshotFlow {
            if (isAlbumView) {
                val visibleItems = gridState.layoutInfo.visibleItemsInfo
                if (visibleItems.isEmpty()) {
                    false
                } else {
                    currentSongListIndex in visibleItems.first().index..visibleItems.last().index
                }
            } else {
                val visibleItems = listState.layoutInfo.visibleItemsInfo
                if (visibleItems.isEmpty()) {
                    false
                } else {
                    // Consider it visible if it's within the range of visible indices
                    currentSongListIndex in visibleItems.first().index..visibleItems.last().index
                }
            }
        }
            .distinctUntilChanged()
            .collect { isVisible ->
                visibilityCallback(!isVisible)
            }
    }

    DisposableEffect(Unit) {
        onDispose {
            visibilityCallback(false)
            registerActionCallback(null)
        }
    }

    val refreshState = songs.loadState.refresh
    val reachedEndOfPagination = songs.loadState.append.endOfPaginationReached
    val shouldShowInitialLoading = songs.itemCount == 0 && isLoading

    when {
        refreshState is LoadState.Error && songs.itemCount == 0 -> {
            val error = (refreshState as LoadState.Error).error
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.library_error_loading_songs), style = MaterialTheme.typography.titleMedium)
                    Text(
                        error.localizedMessage ?: stringResource(R.string.common_error_unknown),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { songs.retry() }) {
                        Text(stringResource(R.string.library_action_retry), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        shouldShowInitialLoading -> {
            // Initial loading - show skeleton placeholders
            if (isAlbumView) {
                val windowInfo = LocalPixelPlayWindowInfo.current
                val spacing = LocalSpacing.current
                val gridSpacing = if (windowInfo.isTabletLayout) spacing.md else spacing.sm
                val gridBottomPadding = bottomBarHeight + MiniPlayerHeight + ListExtraBottomGap + 4.dp
                val cardGrid = rememberAdaptiveCardGrid(
                    gridState = dummyGridState,
                    itemCount = SkeletonCardCount,
                    gap = gridSpacing,
                    startPadding = spacing.screenHorizontal,
                    endPadding = spacing.screenHorizontal,
                    verticalPadding = gridBottomPadding + 6.dp,
                    dockedGridState = remember { mutableStateOf(false) },
                    cardHeightFor = ::songAlbumGridCardHeight
                )
                LazyVerticalGrid(
                    state = dummyGridState,
                    modifier = cardGrid.paneModifier
                        .padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, bottom = 6.dp)
                        .clip(
                            RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = PlayerSheetCollapsedCornerRadius,
                                bottomEnd = PlayerSheetCollapsedCornerRadius
                            )
                        )
                        .fillMaxSize(),
                    columns = GridCells.Fixed(cardGrid.columns),
                    contentPadding = PaddingValues(bottom = gridBottomPadding),
                    verticalArrangement = Arrangement.spacedBy(gridSpacing),
                    horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                ) {
                    items(SkeletonCardCount, key = { "skeleton_song_grid_$it" }) { index ->
                        SongAlbumGridItem(
                            modifier = remember(cardGrid, index) { cardGrid.cardModifier(index) },
                            song = Song.emptySong(),
                            albumColorSchemePairFlow = playerViewModel.themeStateHolder.emptyAlbumColorSchemeFlow,
                            isPlaying = false,
                            isLoading = true,
                            onMoreOptionsClick = {},
                            onClick = {}
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .padding(start = 12.dp, end = 24.dp, bottom = 6.dp)
                        .clip(
                            RoundedCornerShape(
                                topStart = 26.dp,
                                topEnd = 26.dp,
                                bottomStart = PlayerSheetCollapsedCornerRadius,
                                bottomEnd = PlayerSheetCollapsedCornerRadius
                            )
                        )
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = bottomBarHeight + MiniPlayerHeight + ListExtraBottomGap)
                ) {
                    items(12, key = { "skeleton_song_$it" }) { // Show 12 skeleton items
                        EnhancedSongListItem(
                            song = Song.emptySong(),
                            isPlaying = false,
                            isLoading = true,
                            isCurrentSong = false,
                            onMoreOptionsClick = {},
                            onClick = {}
                        )
                    }
                }
            }
        }
        songs.itemCount == 0 && refreshState is LoadState.NotLoading && reachedEndOfPagination -> {
            LibraryExpressiveEmptyState(
                tabId = LibraryTabId.SONGS,
                storageFilter = storageFilter,
                bottomBarHeight = bottomBarHeight
            )
        }
        else -> {
            // Songs loaded
            Box(modifier = Modifier.fillMaxSize()) {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    state = pullToRefreshState,
                    modifier = Modifier.fillMaxSize(),
                    indicator = {
                        PullToRefreshDefaults.LoadingIndicator(
                            state = pullToRefreshState,
                            isRefreshing = isRefreshing,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val bottomPadding = if (hasCurrentSong)
                            bottomBarHeight + MiniPlayerHeight + 16.dp
                        else
                            bottomBarHeight + 16.dp

                        if (isAlbumView) {
                            val windowInfo = LocalPixelPlayWindowInfo.current
                            val spacing = LocalSpacing.current
                            val activeGridState = if (songs.itemCount > 0) gridState else dummyGridState
                            val gridSpacing = if (windowInfo.isTabletLayout) spacing.md else spacing.sm

                            LibraryGridScrollIdleEffects(
                                gridState = activeGridState,
                                itemCount = songs.itemCount,
                                peekArtUri = { index -> songs.peek(index)?.albumArtUriString },
                                themeStateHolder = playerViewModel.themeStateHolder
                            )

                            val gridEndPadding = if (LocalShowScrollbar.current && (activeGridState.canScrollForward || activeGridState.canScrollBackward)) {
                                spacing.screenHorizontal + 10.dp
                            } else {
                                spacing.screenHorizontal
                            }
                            val gridBottomPadding = bottomBarHeight + MiniPlayerHeight + ListExtraBottomGap + 4.dp
                            val cardGrid = rememberAdaptiveCardGrid(
                                gridState = activeGridState,
                                itemCount = songs.itemCount,
                                gap = gridSpacing,
                                startPadding = spacing.screenHorizontal,
                                endPadding = gridEndPadding,
                                verticalPadding = gridBottomPadding + 6.dp,
                                dockedGridState = dockedGridState,
                                cardHeightFor = ::songAlbumGridCardHeight
                            )

                            LazyVerticalGrid(
                                modifier = cardGrid.paneModifier
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = gridEndPadding,
                                        bottom = 6.dp
                                    )
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = PlayerSheetCollapsedCornerRadius,
                                            bottomEnd = PlayerSheetCollapsedCornerRadius
                                        )
                                    ),
                                state = activeGridState,
                                columns = GridCells.Fixed(cardGrid.columns),
                                contentPadding = PaddingValues(bottom = gridBottomPadding),
                                verticalArrangement = Arrangement.spacedBy(gridSpacing),
                                horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                            ) {
                                items(
                                    count = songs.itemCount,
                                    key = { index -> songs.peek(index)?.id ?: "song_grid_placeholder_$index" },
                                    contentType = { "song_album_grid_item" }
                                ) { index ->
                                    val cardModifier = remember(cardGrid, index) { cardGrid.cardModifier(index) }
                                    val song = songs[index]
                                    if (song != null) {
                                        val isSelected = selectedSongIds.contains(song.id)
                                        val isCurrent = currentSongId == song.id
                                        val songColorSchemeFlow = remember(song.albumArtUriString) {
                                            playerViewModel.themeStateHolder.getAlbumColorSchemeFlow(
                                                song.albumArtUriString ?: "",
                                                eager = false
                                            )
                                        }
                                        val rememberedOnMoreOptionsClick: (Song) -> Unit = remember(onMoreOptionsClick) {
                                            { songFromItem -> onMoreOptionsClick(songFromItem) }
                                        }
                                        val rememberedOnClick: () -> Unit = remember(song, isSelectionMode) {
                                            if (isSelectionMode) {
                                                { onSongSelectionToggle(song) }
                                            } else {
                                                { playerViewModel.showAndPlaySongFromLibrary(song) }
                                            }
                                        }
                                        val rememberedOnLongPress: () -> Unit = remember(song) {
                                            { onSongLongPress(song) }
                                        }

                                        SongAlbumGridItem(
                                            modifier = cardModifier,
                                            song = song,
                                            albumColorSchemePairFlow = songColorSchemeFlow,
                                            isPlaying = isCurrent && isPlaying,
                                            isCurrentSong = isCurrent,
                                            isLoading = false,
                                            isSelected = isSelected,
                                            selectionIndex = if (isSelectionMode) getSelectionIndex(song.id) else null,
                                            isSelectionMode = isSelectionMode,
                                            onLongPress = rememberedOnLongPress,
                                            onMoreOptionsClick = rememberedOnMoreOptionsClick,
                                            onClick = rememberedOnClick
                                        )
                                    } else {
                                        SongAlbumGridItem(
                                            modifier = cardModifier,
                                            song = Song.emptySong(),
                                            albumColorSchemePairFlow = playerViewModel.themeStateHolder.emptyAlbumColorSchemeFlow,
                                            isPlaying = false,
                                            isLoading = true,
                                            onMoreOptionsClick = {},
                                            onClick = {}
                                        )
                                    }
                                }
                            }

                            ExpressiveScrollBar(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 4.dp, top = 16.dp, bottom = bottomPadding),
                                gridState = activeGridState,
                                dragLabelProvider = songFastScrollLabelProvider
                            )
                        } else {
                        val activeListState = if (songs.itemCount > 0) listState else dummyListState
                        LazyColumn(
                            modifier = Modifier
                                .padding(start = 12.dp, end = if (LocalShowScrollbar.current && (activeListState.canScrollForward || activeListState.canScrollBackward)) 22.dp else 12.dp, bottom = 6.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 26.dp,
                                        topEnd = 26.dp,
                                        bottomStart = PlayerSheetCollapsedCornerRadius,
                                        bottomEnd = PlayerSheetCollapsedCornerRadius
                                    )
                                ),
                            state = activeListState,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = bottomBarHeight + MiniPlayerHeight + 30.dp)
                        ) {
                            //item(key = "songs_top_spacer") { Spacer(Modifier.height(0.dp)) }

                            items(
                                count = songs.itemCount,
                                key = { index -> songs.peek(index)?.id ?: index },
                                contentType = { "song" }
                            ) { index ->
                                val song = songs[index]
                                
                                if (song != null) {
                                    val isSelected = selectedSongIds.contains(song.id)
                                    
                                    val rememberedOnMoreOptionsClick: (Song) -> Unit = remember(onMoreOptionsClick) {
                                        { songFromListItem -> onMoreOptionsClick(songFromListItem) }
                                    }
                                    
                                    // In selection mode, click toggles selection instead of playing
                                    val rememberedOnClick: () -> Unit = remember(song, isSelectionMode) {
                                        if (isSelectionMode) {
                                            { onSongSelectionToggle(song) }
                                        } else {
                                            { playerViewModel.showAndPlaySongFromLibrary(song) }
                                        }
                                    }
                                    
                                    val rememberedOnLongPress: () -> Unit = remember(song) {
                                        { onSongLongPress(song) }
                                    }

                                    LibraryPlaybackAwareSongItem(
                                        song = song,
                                        playerViewModel = playerViewModel,
                                        isSelected = isSelected,
                                        //albumArtSize = 46.dp,
                                        isSelectionMode = isSelectionMode,
                                        selectionIndex = if (isSelectionMode) getSelectionIndex(song.id) else null,
                                        useExternalPlaybackState = true,
                                        currentSongId = currentSongId,
                                        isPlaying = isPlaying,
                                        onLongPress = rememberedOnLongPress,
                                        onMoreOptionsClick = rememberedOnMoreOptionsClick,
                                        onClick = rememberedOnClick
                                    )
                                } else {
                                     // Placeholder
                                     EnhancedSongListItem(
                                        song = Song.emptySong(),
                                        isPlaying = false,
                                        isLoading = true,
                                        isCurrentSong = false,
                                        onMoreOptionsClick = {},
                                        onClick = {}
                                     )
                                }
                            }
                        }
                        
                            ExpressiveScrollBar(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 4.dp, top = 16.dp, bottom = bottomPadding),
                                listState = activeListState,
                                dragLabelProvider = songFastScrollLabelProvider
                            )
                        }
                    }
                }
            }
        }
    }
}
