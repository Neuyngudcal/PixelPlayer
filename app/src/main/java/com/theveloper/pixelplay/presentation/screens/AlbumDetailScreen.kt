@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.theveloper.pixelplay.presentation.screens

import androidx.lifecycle.compose.dropUnlessResumed
import com.theveloper.pixelplay.presentation.navigation.popBackStackSafely
import com.theveloper.pixelplay.presentation.components.AdaptiveMediaDetailSplitLayout
import com.theveloper.pixelplay.ui.theme.LocalPixelPlayWindowInfo
import com.theveloper.pixelplay.ui.theme.LocalSpacing
import com.theveloper.pixelplay.ui.theme.PixelPlayGroupShapes
import com.theveloper.pixelplay.presentation.navigation.navigateSafely
import com.theveloper.pixelplay.presentation.navigation.navigateSafelyReplacing

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.ui.theme.LocalPixelPlayDarkTheme
import com.theveloper.pixelplay.ui.theme.GoogleSansRounded
import com.theveloper.pixelplay.ui.theme.PixelPlayStatusBarStyle
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import coil.compose.AsyncImagePainter
import coil.size.Size
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.model.Album
import com.theveloper.pixelplay.presentation.components.AdaptiveFloatingPane
import com.theveloper.pixelplay.presentation.components.CollapsibleCommonTopBar
import com.theveloper.pixelplay.presentation.components.ExpressiveScrollBar
import com.theveloper.pixelplay.presentation.components.LocalInsideFloatingPane
import com.theveloper.pixelplay.ui.theme.LocalShowScrollbar
import com.theveloper.pixelplay.presentation.components.MiniPlayerHeight
import com.theveloper.pixelplay.presentation.components.PlaylistBottomSheet
import com.theveloper.pixelplay.presentation.components.SmartImage
import com.theveloper.pixelplay.presentation.components.SongInfoBottomSheet
import com.theveloper.pixelplay.presentation.components.rememberGridThumbnailPlaceholder
import com.theveloper.pixelplay.presentation.components.resolveNavBarOccupiedHeight
import com.theveloper.pixelplay.presentation.components.subcomps.EnhancedSongListItem
import com.theveloper.pixelplay.presentation.navigation.LocalAlbumHeroHandoff
import com.theveloper.pixelplay.presentation.navigation.Screen
import com.theveloper.pixelplay.presentation.navigation.LocalAlbumContainerTransform
import com.theveloper.pixelplay.presentation.navigation.albumContainerArtwork
import com.theveloper.pixelplay.presentation.navigation.albumContainerContent
import com.theveloper.pixelplay.presentation.viewmodel.AlbumDetailViewModel
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import com.theveloper.pixelplay.presentation.viewmodel.PlaylistViewModel
import com.theveloper.pixelplay.presentation.viewmodel.SongInfoBottomSheetViewModel
import com.theveloper.pixelplay.utils.formatSongCount
import com.theveloper.pixelplay.utils.shapes.RoundedStarShape
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import com.theveloper.pixelplay.ui.theme.AppMotion

private const val UseSharedCollapsibleTopBarProbe = true

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AlbumDetailScreen(
    albumId: String,
    navController: NavController,
    playerViewModel: PlayerViewModel,
    viewModel: AlbumDetailViewModel = hiltViewModel(),
    playlistViewModel: PlaylistViewModel = hiltViewModel(),
    songInfoBottomSheetViewModel: SongInfoBottomSheetViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val stablePlayerState by playerViewModel.stablePlayerState.collectAsStateWithLifecycle()
    val favoriteIds by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
    val hasActiveAiProviderApiKey by playerViewModel.hasActiveAiProviderApiKey.collectAsStateWithLifecycle()

    var showSongInfoBottomSheet by remember { mutableStateOf(false) }
    val selectedSongForInfo by playerViewModel.selectedSongForInfo.collectAsStateWithLifecycle()
    val systemNavBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomBarHeightDp = resolveNavBarOccupiedHeight(systemNavBarInset, navBarCompactMode)
    var showPlaylistBottomSheet by remember { mutableStateOf(false) }
    val isDarkTheme = LocalPixelPlayDarkTheme.current
    val baseColorScheme = MaterialTheme.colorScheme
    val albumHeroHandoff = LocalAlbumHeroHandoff.current
    val heroSeedAlbum = remember(albumId, albumHeroHandoff) {
        albumId.toLongOrNull()?.let { id -> albumHeroHandoff?.seedFor(id) }
    }
    // M3 container transform: until Room answers, draw the header from the Album the Library card
    // handed over, so the shared header exists on the first frame of the transition.
    val displayAlbum = uiState.album ?: heroSeedAlbum
    val albumArtUri = displayAlbum?.albumArtUriString?.takeIf { it.isNotBlank() }
    val albumColorSchemeFlow = remember(albumArtUri) {
        albumArtUri?.let { playerViewModel.themeStateHolder.getAlbumColorSchemeFlow(it, eager = false) }
    }
    val albumColorSchemePair = albumColorSchemeFlow?.collectAsStateWithLifecycle()?.value
    val albumColorScheme = remember(albumColorSchemePair, isDarkTheme, baseColorScheme) {
        albumColorSchemePair?.let { pair -> if (isDarkTheme) pair.dark else pair.light }
            ?: baseColorScheme
    }
    var headerArtworkLoaded by remember(albumArtUri) { mutableStateOf(albumArtUri == null) }
    var themeRequestIssued by remember(albumArtUri) { mutableStateOf(albumArtUri == null) }
    LaunchedEffect(albumArtUri, headerArtworkLoaded, themeRequestIssued) {
        if (!themeRequestIssued && headerArtworkLoaded && albumArtUri != null) {
            themeRequestIssued = true
            playerViewModel.themeStateHolder.ensureAlbumColorScheme(albumArtUri)
        }
    }
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val windowInfo = LocalPixelPlayWindowInfo.current
    val spacing = LocalSpacing.current

    MaterialTheme(
        colorScheme = albumColorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {

        val isMiniPlayerVisible = stablePlayerState.currentSong != null
        val fabBottomPadding by animateDpAsState(
            targetValue = if (isMiniPlayerVisible) MiniPlayerHeight + 16.dp else 16.dp,
            label = "fabPadding"
        )

        when {
            uiState.isLoading && displayAlbum == null -> {
                AdaptiveFloatingPane(
                    enabled = windowInfo.useNavigationRail,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ContainedLoadingIndicator(modifier = Modifier.align(Alignment.Center))
                        FilledIconButton(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .then(if (!LocalInsideFloatingPane.current) Modifier.statusBarsPadding() else Modifier)
                                .padding(start = 12.dp, top = 4.dp),
                            onClick = dropUnlessResumed { navController.popBackStackSafely() },
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
                        }
                    }
                }
            }

            uiState.error != null && uiState.album == null -> {
                AdaptiveFloatingPane(
                    enabled = windowInfo.useNavigationRail,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = uiState.error!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp)
                        )
                        FilledIconButton(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .then(if (!LocalInsideFloatingPane.current) Modifier.statusBarsPadding() else Modifier)
                                .padding(start = 12.dp, top = 4.dp),
                            onClick = dropUnlessResumed { navController.popBackStackSafely() },
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
                        }
                    }
                }
            }

            displayAlbum != null -> {
                val album = displayAlbum
                val songs = uiState.songs
                val songsByDisc = remember(songs) {
                    songs.groupBy { it.discNumber ?: 1 }
                }
                val lazyListState = rememberLazyListState()

                val statusBarHeight = if (windowInfo.useNavigationRail) {
                    0.dp
                } else {
                    WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                }
                val minTopBarHeight = 64.dp + statusBarHeight
                val maxTopBarHeight = 300.dp

                val minTopBarHeightPx = with(density) { minTopBarHeight.toPx() }
                val maxTopBarHeightPx = with(density) { maxTopBarHeight.toPx() }
                val headerImageRequestSize = remember(
                    configuration.screenWidthDp,
                    density.density,
                    maxTopBarHeightPx
                ) {
                    Size(
                        width = with(density) { configuration.screenWidthDp.dp.roundToPx() },
                        height = maxTopBarHeightPx.roundToInt()
                    )
                }

                val topBarHeight = remember { Animatable(maxTopBarHeightPx) }
                val collapseFractionState = remember(topBarHeight, minTopBarHeightPx, maxTopBarHeightPx) {
                    derivedStateOf {
                        1f - ((topBarHeight.value - minTopBarHeightPx) / (maxTopBarHeightPx - minTopBarHeightPx)).coerceIn(
                            0f,
                            1f
                        )
                    }
                }

                val nestedScrollConnection = remember(topBarHeight, minTopBarHeightPx, maxTopBarHeightPx) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(
                            available: Offset,
                            source: NestedScrollSource
                        ): Offset {
                            val delta = available.y
                            val isScrollingDown = delta < 0

                            if (!isScrollingDown && (lazyListState.firstVisibleItemIndex > 0 || lazyListState.firstVisibleItemScrollOffset > 0)) {
                                return Offset.Zero
                            }

                            val previousHeight = topBarHeight.value
                            val newHeight =
                                (previousHeight + delta).coerceIn(minTopBarHeightPx, maxTopBarHeightPx)
                            val consumed = newHeight - previousHeight

                            if (consumed.roundToInt() != 0) {
                                coroutineScope.launch {
                                    topBarHeight.snapTo(newHeight)
                                }
                            }

                            val canConsumeScroll = !(isScrollingDown && newHeight == minTopBarHeightPx)
                            return if (canConsumeScroll) Offset(0f, consumed) else Offset.Zero
                        }

                        override suspend fun onPostFling(
                            consumed: Velocity,
                            available: Velocity
                        ): Velocity {
                            return super.onPostFling(consumed, available)
                        }
                    }
                }

                LaunchedEffect(lazyListState.isScrollInProgress, topBarHeight, minTopBarHeightPx, maxTopBarHeightPx) {
                    if (!lazyListState.isScrollInProgress) {
                        val shouldExpand =
                            topBarHeight.value > (minTopBarHeightPx + maxTopBarHeightPx) / 2
                        val canExpand =
                            lazyListState.firstVisibleItemIndex == 0 && lazyListState.firstVisibleItemScrollOffset == 0

                        val targetValue = if (shouldExpand && canExpand) {
                            maxTopBarHeightPx
                        } else {
                            minTopBarHeightPx
                        }

                        if (topBarHeight.value != targetValue) {
                            coroutineScope.launch {
                                topBarHeight.animateTo(
                                    targetValue,
                                    AppMotion.headerSnap()
                                )
                            }
                        }
                    }
                }

                val isTwoPaneDetail = windowInfo.useTwoPaneDetail

                val albumTrackList: @Composable (Modifier, PaddingValues) -> Unit = { listMod, listPadding ->
                    LazyColumn(
                        state = lazyListState,
                        modifier = listMod,
                        contentPadding = listPadding,
                        verticalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        songsByDisc.forEach { (discNumber, discSongs) ->
                            if (songsByDisc.size > 1) {
                                item(key = "disc_header_$discNumber") {
                                    Text(
                                        text = stringResource(R.string.album_disc_number_header, discNumber),
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(top = spacing.lg, bottom = spacing.sm, start = spacing.sm)
                                    )
                                }
                            }
                            items(
                                items = discSongs,
                                key = { song -> "album_song_${song.id}" },
                                contentType = { "album_song" }
                            ) { song ->
                                EnhancedSongListItem(
                                    song = song,
                                    isCurrentSong = stablePlayerState.currentSong?.id == song.id,
                                    isPlaying = stablePlayerState.isPlaying,
                                    showAlbumArt = false,
                                    onMoreOptionsClick = {
                                        playerViewModel.selectSongForInfo(song)
                                        showSongInfoBottomSheet = true
                                    },
                                    onClick = { playerViewModel.showAndPlaySong(song, songs, album.title) }
                                )
                            }
                        }
                    }
                }

                if (isTwoPaneDetail) {
                    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    AdaptiveMediaDetailSplitLayout(
                        title = album.title,
                        subtitle = "${album.artist} • ${songs.size}",
                        onBackClick = dropUnlessResumed { navController.popBackStackSafely() },
                        onPlayClick = {
                            songs.firstOrNull()?.let { firstSong ->
                                playerViewModel.showAndPlaySong(firstSong, songs, album.title)
                            }
                        },
                        onShuffleClick = {
                            if (songs.isNotEmpty()) {
                                playerViewModel.playSongsShuffled(songs, album.title, startAtZero = true)
                            }
                        },
                        hasPlayableItems = songs.isNotEmpty(),
                        artwork = { artSize ->
                            SmartImage(
                                model = album.albumArtUriString,
                                contentDescription = album.title,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                onState = { state ->
                                    if (state is AsyncImagePainter.State.Success) {
                                        headerArtworkLoaded = true
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(PixelPlayGroupShapes.GroupOuterRadius))
                            )
                        }
                    ) {
                        val showTabletScrollBar = LocalShowScrollbar.current &&
                            (lazyListState.canScrollForward || lazyListState.canScrollBackward)
                        albumTrackList(
                            Modifier.fillMaxSize(),
                            PaddingValues(
                                top = spacing.xs,
                                start = spacing.xs,
                                end = if (showTabletScrollBar) spacing.xxl else spacing.xs,
                                bottom = MiniPlayerHeight + navBottomInset + spacing.xxl
                            )
                        )
                        if (showTabletScrollBar) {
                            ExpressiveScrollBar(
                                listState = lazyListState,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(
                                        top = spacing.md,
                                        bottom = MiniPlayerHeight + navBottomInset + spacing.xxl
                                    )
                            )
                        }
                    }
                } else {
                    AdaptiveFloatingPane(
                        enabled = windowInfo.useNavigationRail,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    color = if (windowInfo.useNavigationRail) {
                                        Color.Transparent
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                )
                                .nestedScroll(nestedScrollConnection)
                        ) {
                            val isScrollbarEnabled = LocalShowScrollbar.current
                            val showScrollBar by remember(isScrollbarEnabled, collapseFractionState) {
                                derivedStateOf {
                                    isScrollbarEnabled &&
                                        collapseFractionState.value > 0.95f &&
                                        (lazyListState.canScrollForward || lazyListState.canScrollBackward)
                                }
                            }

                            albumTrackList(
                                Modifier
                                    .fillMaxSize()
                                    .albumContainerContent(LocalAlbumContainerTransform.current)
                                    .offset {
                                        val extraHeight =
                                            (topBarHeight.value - minTopBarHeightPx).roundToInt()
                                        IntOffset(0, extraHeight)
                                    },
                                PaddingValues(
                                    top = minTopBarHeight + 8.dp,
                                    start = 16.dp,
                                    end = if (showScrollBar) 24.dp else 16.dp,
                                    bottom = fabBottomPadding + 80.dp // To account for FAB
                                )
                            )

                            if (showScrollBar) {
                                ExpressiveScrollBar(
                                    listState = lazyListState,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(
                                            top = minTopBarHeight + 12.dp,
                                            bottom = fabBottomPadding + 80.dp
                                        )
                                )
                            }

                            if (UseSharedCollapsibleTopBarProbe) {
                                SharedAlbumTopBarProbe(
                                    album = album,
                                    songsCount = if (uiState.album != null) songs.size else album.songCount,
                                    isHeroHeader = heroSeedAlbum != null,
                                    collapseFractionProvider = { collapseFractionState.value },
                                    headerHeightPxProvider = { topBarHeight.value },
                                    headerImageRequestSize = headerImageRequestSize,
                                    onHeaderArtworkState = { state ->
                                        if (state is AsyncImagePainter.State.Success) {
                                            headerArtworkLoaded = true
                                        }
                                    },
                                    onBackPressed = dropUnlessResumed { navController.popBackStackSafely() },
                                    onPlayClick = {
                                        if (songs.isNotEmpty()) {
                                            val randomSong = songs.random()
                                            playerViewModel.showAndPlaySong(randomSong, songs, album.title)
                                        }
                                    }
                                )
                            } else {
                                CollapsingAlbumTopBar(
                                    album = album,
                                    songsCount = songs.size,
                                    collapseFractionProvider = { collapseFractionState.value },
                                    headerHeightPxProvider = { topBarHeight.value },
                                    headerImageRequestSize = headerImageRequestSize,
                                    onHeaderArtworkState = { state ->
                                        if (state is AsyncImagePainter.State.Success) {
                                            headerArtworkLoaded = true
                                        }
                                    },
                                    onBackPressed = dropUnlessResumed { navController.popBackStackSafely() },
                                    onPlayClick = {
                                        if (songs.isNotEmpty()) {
                                            val randomSong = songs.random()
                                            playerViewModel.showAndPlaySong(randomSong, songs, album.title)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        if (showSongInfoBottomSheet && selectedSongForInfo != null) {
            val currentSong = selectedSongForInfo
            val isFavorite = remember(currentSong?.id, favoriteIds) {
                derivedStateOf { currentSong?.let { favoriteIds.contains(it.id) } }
            }.value ?: false

            if (currentSong != null) {
                val songInfoAudioMeta by songInfoBottomSheetViewModel.audioMeta.collectAsStateWithLifecycle()
                val songInfoResolvedArtists by songInfoBottomSheetViewModel.resolvedArtists.collectAsStateWithLifecycle()
                val songLocationInfo = remember(currentSong.id, currentSong.path, currentSong.contentUriString) {
                    songInfoBottomSheetViewModel.getSongLocationInfo(currentSong)
                }
                val isSongEditable = remember(currentSong.id, currentSong.path, currentSong.contentUriString) {
                    songInfoBottomSheetViewModel.isSongEditable(currentSong)
                }
                val removeFromListTrigger = remember(uiState.songs) {
                    {
                        viewModel.update(uiState.songs.filterNot { it.id == currentSong.id })
                    }
                }
                SongInfoBottomSheet(
                    song = currentSong,
                    isFavorite = isFavorite,
                    audioMeta = songInfoAudioMeta,
                    resolvedArtists = songInfoResolvedArtists,
                    songLocationInfo = songLocationInfo,
                    isSongEditable = isSongEditable,
                    hasSystemWritePermission = songInfoBottomSheetViewModel::hasSystemWritePermission,
                    systemWriteSettingsIntent = songInfoBottomSheetViewModel::createSystemWriteSettingsIntent,
                    onLoadAudioMeta = songInfoBottomSheetViewModel::loadAudioMeta,
                    onLoadArtistsForSong = songInfoBottomSheetViewModel::loadArtistsForSong,
                    onSetSongAsTone = songInfoBottomSheetViewModel::setSongAsTone,
                    onToggleFavorite = {
                        playerViewModel.toggleFavoriteSpecificSong(currentSong)
                    },
                    onDismiss = { showSongInfoBottomSheet = false },
                    onPlaySong = {
                        playerViewModel.showAndPlaySong(currentSong)
                    },
                    onAddToQueue = {
                        playerViewModel.addSongToQueue(currentSong)
                    },
                    onAddNextToQueue = {
                        playerViewModel.addSongNextToQueue(currentSong)
                    },
                    onAddToPlayList = {
                        showPlaylistBottomSheet = true;
                    },
                    onDeleteFromDevice = playerViewModel::deleteFromDevice,
                    onNavigateToAlbum = {
                        navController.navigateSafelyReplacing(
                            route = Screen.AlbumDetail.createRoute(currentSong.albumId),
                            patternToPop = Screen.AlbumDetail.route
                        )
                        showSongInfoBottomSheet = false
                    },
                    onNavigateToArtist = {
                        navController.navigateSafelyReplacing(
                            route = Screen.ArtistDetail.createRoute(currentSong.artistId),
                            patternToPop = Screen.ArtistDetail.route
                        )
                        showSongInfoBottomSheet = false
                    },
                    onNavigateToArtistById = { artistId ->
                        navController.navigateSafelyReplacing(
                            route = Screen.ArtistDetail.createRoute(artistId),
                            patternToPop = Screen.ArtistDetail.route
                        )
                        showSongInfoBottomSheet = false
                    },
                    onNavigateToGenre = {
                        currentSong.genre?.takeIf { it.isNotBlank() }?.let {
                            navController.navigateSafelyReplacing(
                                route = Screen.GenreDetail.createRoute(it),
                                patternToPop = Screen.GenreDetail.route
                            )
                        }
                        showSongInfoBottomSheet = false
                    },
                    onEditSong = { newTitle, newArtist, newAlbum, newAlbumArtist, newComposer, newGenre, newLyrics, newTrackNumber, newDiscNumber, replayGainTrackGainDb, replayGainAlbumGainDb, coverArtUpdate ->
                        playerViewModel.editSongMetadata(
                            currentSong,
                            newTitle,
                            newArtist,
                            newAlbum,
                            newAlbumArtist,
                            newComposer,
                            newGenre,
                            newLyrics,
                            newTrackNumber,
                            newDiscNumber,
                            replayGainTrackGainDb,
                            replayGainAlbumGainDb,
                            coverArtUpdate
                        )
                    },
                    removeFromListTrigger = removeFromListTrigger
                )
                if (showPlaylistBottomSheet) {
                    val playlistUiState by playlistViewModel.uiState.collectAsStateWithLifecycle()

                    PlaylistBottomSheet(
                        playlistUiState = playlistUiState,
                        songs = listOf(currentSong),
                        onDismiss = { showPlaylistBottomSheet = false },
                        bottomBarHeight = bottomBarHeightDp,
                        hasActiveAiProviderApiKey = hasActiveAiProviderApiKey,
                        hasCurrentSong = stablePlayerState.currentSong != null,
                        observeSongs = playerViewModel::observeSongs,
                        onCreatePlaylist = { name, songIds ->
                            playlistViewModel.createPlaylist(name = name, songIds = songIds)
                        },
                        onAddOrRemoveSongFromPlaylists = playlistViewModel::addOrRemoveSongFromPlaylists,
                        onAddSongsToPlaylists = playlistViewModel::addSongsToPlaylists,
                        onShowAiPlaylistSheet = playerViewModel::showAiPlaylistSheet,
                        onSendToast = playerViewModel::sendToast,
                        onClearMultiSelection = playerViewModel.multiSelectionStateHolder::clearSelection
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedAlbumTopBarProbe(
    album: Album,
    songsCount: Int,
    isHeroHeader: Boolean = false,
    collapseFractionProvider: () -> Float,
    headerHeightPxProvider: () -> Float,
    headerImageRequestSize: Size,
    onHeaderArtworkState: ((AsyncImagePainter.State) -> Unit)? = null,
    onBackPressed: () -> Unit,
    onPlayClick: () -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val statusBarColor =
        if (LocalPixelPlayDarkTheme.current) Color.Black.copy(alpha = 0.6f)
        else Color.White.copy(alpha = 0.4f)
    val headerOverlayBrush = remember(surfaceColor) {
        Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                surfaceColor.copy(alpha = 0.22f),
                surfaceColor.copy(alpha = 0.82f),
                surfaceColor
            )
        )
    }
    val statusBarBrush = remember(statusBarColor) {
        Brush.verticalGradient(colors = listOf(statusBarColor, Color.Transparent))
    }
    val expandedStatusBarFallback = remember(statusBarColor, surfaceColor) {
        statusBarColor.compositeOver(surfaceColor)
    }
    val isStatusBarCollapsed by remember(collapseFractionProvider) {
        derivedStateOf { collapseFractionProvider() >= 0.5f }
    }
    val isHalfCollapsed by remember(collapseFractionProvider) {
        derivedStateOf { collapseFractionProvider() >= 0.5f }
    }
    val showExpandedArtwork by remember(collapseFractionProvider) {
        derivedStateOf {
            val solidAlpha = (collapseFractionProvider().coerceIn(0f, 1f) * 2f).coerceIn(0f, 1f)
            (1f - solidAlpha) > 0.01f
        }
    }
    val fallbackStatusBarColor = if (isStatusBarCollapsed) surfaceColor else expandedStatusBarFallback
    val shuffleAlignment = remember(collapseFractionProvider) {
        Alignment { size, space, layoutDirection ->
            val fraction = collapseFractionProvider().coerceIn(0f, 1f)
            BiasAlignment(horizontalBias = 1f, verticalBias = lerp(1f, -1f, fraction))
                .align(size, space, layoutDirection)
        }
    }

    val insideFloatingPane = LocalInsideFloatingPane.current
    val containerTransform = LocalAlbumContainerTransform.current
    if (!insideFloatingPane) {
        PixelPlayStatusBarStyle(color = fallbackStatusBarColor)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val heightPx = headerHeightPxProvider().roundToInt().coerceIn(0, constraints.maxHeight)
                val placeable = measurable.measure(
                    constraints.copy(minHeight = heightPx, maxHeight = heightPx)
                )
                layout(placeable.width, heightPx) {
                    placeable.placeRelative(0, 0)
                }
            }
            // While the page grows out of its card, the artwork is drawn outside this header.
            .graphicsLayer { clip = containerTransform?.isRunning != true }
    ) {
        if (showExpandedArtwork) {
            Box(modifier = Modifier.fillMaxSize().albumContainerArtwork(containerTransform)) {
                SmartImage(
                    model = album.albumArtUriString,
                    contentDescription = stringResource(R.string.album_cover_for, album.title),
                    contentScale = ContentScale.Crop,
                    targetSize = headerImageRequestSize,
                    allowHardware = true,
                    crossfadeDurationMillis = 0,
                    // Only the hero header (opened from a Library grid card) has the grid thumbnail in
                    // memory; other entry points keep SmartImage's normal placeholder.
                    placeholderModel = if (isHeroHeader) {
                        rememberGridThumbnailPlaceholder(album.albumArtUriString)
                    } else {
                        null
                    },
                    onState = onHeaderArtworkState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val solidAlpha = (collapseFractionProvider().coerceIn(0f, 1f) * 2f).coerceIn(0f, 1f)
                            alpha = 1f - solidAlpha
                        }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val solidAlpha = (collapseFractionProvider().coerceIn(0f, 1f) * 2f).coerceIn(0f, 1f)
                            alpha = 1f - solidAlpha
                        }
                        .background(headerOverlayBrush)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val solidAlpha = (collapseFractionProvider().coerceIn(0f, 1f) * 2f).coerceIn(0f, 1f)
                    if (solidAlpha > 0f) {
                        drawRect(surfaceColor.copy(alpha = solidAlpha))
                    }
                }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .albumContainerContent(containerTransform)
                .background(statusBarBrush)
                .align(Alignment.TopCenter)
        )

        Box(modifier = Modifier.fillMaxSize().albumContainerContent(containerTransform)) {
            CollapsibleCommonTopBar(
                title = album.title,
                subtitle = "${album.artist} • ${formatSongCount(songsCount)}",
                collapseFractionProvider = collapseFractionProvider,
                headerHeightPxProvider = headerHeightPxProvider,
                onBackClick = onBackPressed,
                containerColor = Color.Transparent,
                collapsedTitleStartPadding = 68.dp,
                expandedTitleStartPadding = 24.dp,
                collapsedTitleEndPadding = 24.dp,
                expandedTitleEndPadding = 136.dp,
                containerHeightRange = 112.dp to 56.dp,
                titleStyle = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = GoogleSansRounded,
                    fontWeight = FontWeight.SemiBold,
                    textGeometricTransform = TextGeometricTransform(scaleX = 1.08f)
                ),
                titleScaleRange = 1f to 1f,
                titleFontSizeRange = 30.sp to 18.sp,
                maxLines = if (isHalfCollapsed) 1 else 2,
                collapsedSubtitleMaxLines = 1,
                expandedSubtitleMaxLines = 2,
                contentColor = MaterialTheme.colorScheme.onSurface,
                subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                fadeSubtitleOnCollapse = false,
                syncStatusBarWithContainer = false
            )
        }

        if (showExpandedArtwork) {
            LargeExtendedFloatingActionButton(
                onClick = onPlayClick,
                shape = RoundedStarShape(sides = 8, curve = 0.05, rotation = 0f),
                modifier = Modifier
                    .align(shuffleAlignment)
                    .then(if (!insideFloatingPane) Modifier.statusBarsPadding() else Modifier)
                    .padding(end = 16.dp)
                    .graphicsLayer {
                        val solidAlpha = (collapseFractionProvider().coerceIn(0f, 1f) * 2f).coerceIn(0f, 1f)
                        val expandedAlpha = 1f - solidAlpha
                        scaleX = expandedAlpha
                        scaleY = expandedAlpha
                        alpha = expandedAlpha * (containerTransform?.contentAlpha ?: 1f)
                    }
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = stringResource(R.string.common_shuffle_play_album))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollapsingAlbumTopBar(
    album: Album,
    songsCount: Int,
    collapseFractionProvider: () -> Float,
    headerHeightPxProvider: () -> Float,
    headerImageRequestSize: Size,
    onHeaderArtworkState: ((AsyncImagePainter.State) -> Unit)? = null,
    onBackPressed: () -> Unit,
    onPlayClick: () -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val statusBarColor =
        if (LocalPixelPlayDarkTheme.current) Color.Black.copy(alpha = 0.6f) else Color.White.copy(
            alpha = 0.4f
        )

    val headerOverlayBrush = remember(surfaceColor) {
        Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                surfaceColor.copy(alpha = 0.30f),
                surfaceColor.copy(alpha = 0.90f),
                surfaceColor
            )
        )
    }
    val statusBarBrush = remember(statusBarColor) {
        Brush.verticalGradient(
            colors = listOf(
                statusBarColor,
                Color.Transparent
            )
        )
    }
    val expandedStatusBarFallback = remember(statusBarColor, surfaceColor) {
        statusBarColor.compositeOver(surfaceColor)
    }
    val isStatusBarCollapsed by remember(collapseFractionProvider) {
        derivedStateOf { collapseFractionProvider() >= 0.5f }
    }
    val isHalfCollapsed by remember(collapseFractionProvider) {
        derivedStateOf { collapseFractionProvider() >= 0.5f }
    }
    val showExpandedArtwork by remember(collapseFractionProvider) {
        derivedStateOf { (1f - (collapseFractionProvider().coerceIn(0f, 1f) * 2f).coerceAtMost(1f)) > 0.01f }
    }
    val showFab by remember(collapseFractionProvider) {
        derivedStateOf { (1f - collapseFractionProvider().coerceIn(0f, 1f)) > 0.01f }
    }
    val fallbackStatusBarColor = if (isStatusBarCollapsed) surfaceColor else expandedStatusBarFallback
    val titleMaxLines = if (isHalfCollapsed) 1 else 2
    val animatedTitleAlignment = remember(collapseFractionProvider) {
        Alignment { size, space, layoutDirection ->
            val fraction = collapseFractionProvider().coerceIn(0f, 1f)
            BiasAlignment(horizontalBias = -1f, verticalBias = lerp(1f, -1f, fraction))
                .align(size, space, layoutDirection)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val heightPx = headerHeightPxProvider().roundToInt().coerceIn(0, constraints.maxHeight)
                val placeable = measurable.measure(
                    constraints.copy(minHeight = heightPx, maxHeight = heightPx)
                )
                layout(placeable.width, heightPx) {
                    placeable.placeRelative(0, 0)
                }
            }
            .clipToBounds()
    ) {
        val insideFloatingPane = LocalInsideFloatingPane.current
        if (!insideFloatingPane) {
            PixelPlayStatusBarStyle(color = fallbackStatusBarColor)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val bgAlpha = collapseFractionProvider().coerceIn(0f, 1f)
                    if (bgAlpha > 0f) {
                        drawRect(surfaceColor.copy(alpha = bgAlpha))
                    }
                }
        ) {
            if (showExpandedArtwork) {
                SmartImage(
                    model = album.albumArtUriString,
                    contentDescription = stringResource(R.string.album_cover_for, album.title),
                    contentScale = ContentScale.Crop,
                    targetSize = headerImageRequestSize,
                    allowHardware = true,
                    crossfadeDurationMillis = 0,
                    onState = onHeaderArtworkState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 1f - (collapseFractionProvider().coerceIn(0f, 1f) * 2f).coerceAtMost(1f)
                        }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 1f - (collapseFractionProvider().coerceIn(0f, 1f) * 2f).coerceAtMost(1f)
                        }
                        .background(headerOverlayBrush)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .background(statusBarBrush)
                    .align(Alignment.TopCenter)
            )

            // Top bar content (buttons, title, etc.)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (!insideFloatingPane) Modifier.statusBarsPadding() else Modifier)
            ) {
                FilledIconButton(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 4.dp),
                    onClick = onBackPressed,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
                }

                Box(
                    modifier = Modifier
                        .align(animatedTitleAlignment)
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val fraction = collapseFractionProvider().coerceIn(0f, 1f)
                            val titleContainerHeight = lerp(88.dp, 56.dp, fraction)
                            val containerHeightPx = titleContainerHeight.roundToPx().coerceIn(0, constraints.maxHeight)
                            val placeable = measurable.measure(
                                constraints.copy(minHeight = containerHeightPx, maxHeight = containerHeightPx)
                            )
                            val yOffsetCorrectionPx = lerp(
                                (titleContainerHeight / 2) - 64.dp,
                                0.dp,
                                fraction
                            ).roundToPx()
                            layout(placeable.width, containerHeightPx) {
                                placeable.placeRelative(0, yOffsetCorrectionPx)
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .layout { measurable, constraints ->
                                val fraction = collapseFractionProvider().coerceIn(0f, 1f)
                                val startPadPx = lerp(24.dp, 58.dp, fraction).roundToPx()
                                val endPadPx = 120.dp.roundToPx()
                                val maxW = (constraints.maxWidth - startPadPx - endPadPx).coerceAtLeast(0)
                                val placeable = measurable.measure(
                                    constraints.copy(minWidth = 0, maxWidth = maxW)
                                )
                                val totalWidth = (placeable.width + startPadPx + endPadPx)
                                    .coerceIn(constraints.minWidth, constraints.maxWidth)
                                layout(totalWidth, placeable.height) {
                                    placeable.placeRelative(startPadPx, 0)
                                }
                            }
                            .graphicsLayer {
                                val titleScale = lerp(1f, 0.75f, collapseFractionProvider().coerceIn(0f, 1f))
                                scaleX = titleScale
                                scaleY = titleScale
                            },
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = album.title,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 26.sp,
                                textGeometricTransform = TextGeometricTransform(scaleX = 1.2f),
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = titleMaxLines,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.album_detail_meta_line,
                                album.artist,
                                formatSongCount(songsCount)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (showFab) {
                    LargeExtendedFloatingActionButton(
                        onClick = onPlayClick,
                        shape = RoundedStarShape(sides = 8, curve = 0.05, rotation = 0f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .graphicsLayer {
                                val fabScale = 1f - collapseFractionProvider().coerceIn(0f, 1f)
                                scaleX = fabScale
                                scaleY = fabScale
                                alpha = fabScale
                            }
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = stringResource(R.string.common_shuffle_play_album))
                    }
                }
            }
        }
    }
}
