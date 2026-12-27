package com.theveloper.pixelplay.presentation.screens

import com.theveloper.pixelplay.presentation.navigation.navigateSafely
import com.theveloper.pixelplay.presentation.navigation.navigateSafelyReplacing

import android.content.Intent
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeExtendedFloatingActionButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.theveloper.pixelplay.presentation.components.TabletPaneTokens
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.data.preferences.CollagePattern
import com.theveloper.pixelplay.presentation.components.AdaptiveFloatingPane
import com.theveloper.pixelplay.presentation.components.AlbumArtCollage
import com.theveloper.pixelplay.presentation.components.DailyMixSection
import com.theveloper.pixelplay.presentation.components.HomeGradientTopBar
import com.theveloper.pixelplay.presentation.components.PlaylistBottomSheet
import com.theveloper.pixelplay.presentation.components.SongInfoBottomSheet
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.widthIn
import com.theveloper.pixelplay.ui.theme.LocalPixelPlayWindowInfo
import com.theveloper.pixelplay.ui.theme.LocalSpacing
import com.theveloper.pixelplay.ui.theme.ShapeCache
import com.theveloper.pixelplay.presentation.components.MiniPlayerHeight
import com.theveloper.pixelplay.presentation.components.RecentlyPlayedSection
import com.theveloper.pixelplay.presentation.components.RecentlyPlayedSectionMinSongsToShow
import com.theveloper.pixelplay.presentation.components.SmartImage
import com.theveloper.pixelplay.presentation.components.StatsOverviewCard
import com.theveloper.pixelplay.presentation.components.resolveMainScreenBottomGradientHeight
import com.theveloper.pixelplay.presentation.components.resolveNavBarOccupiedHeight
import com.theveloper.pixelplay.presentation.model.collectRecentlyPlayedSongIds
import com.theveloper.pixelplay.presentation.model.mapRecentlyPlayedSongs
import com.theveloper.pixelplay.presentation.components.subcomps.PlayingEqIcon
import com.theveloper.pixelplay.presentation.navigation.Screen
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import com.theveloper.pixelplay.presentation.viewmodel.PlaylistViewModel
import com.theveloper.pixelplay.presentation.viewmodel.SettingsViewModel
import com.theveloper.pixelplay.presentation.viewmodel.SongInfoBottomSheetViewModel
import com.theveloper.pixelplay.presentation.viewmodel.StatsViewModel
import com.theveloper.pixelplay.ui.theme.ExpTitleTypography
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource

private const val HomeLoadingPlaceholderMinDurationMillis = 1200L
private val HomeFeedMaxWidth = 1280.dp

/** Share of the two-column home dashboard that holds the "Your Mix" header and collage. */
private const val YourMixColumnWeight = 0.45f
private val YourMixHeaderPadding = 16.dp
private val YourMixTitleStartPadding = 12.dp
private val YourMixTitleEndPadding = 4.dp
private const val YourMixTitleMaxFontSizeSp = 64f

// Modern HomeScreen with collapsible top bar and staggered grid layout
@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    paddingValuesParent: PaddingValues,
    playerViewModel: PlayerViewModel = hiltViewModel(),
    playlistViewModel: PlaylistViewModel = hiltViewModel(),
    songInfoBottomSheetViewModel: SongInfoBottomSheetViewModel = hiltViewModel(),
    onOpenSidebar: () -> Unit
) {
    val context = LocalContext.current
    // DETECTAR MODO BENCHMARK
    val isBenchmarkMode = remember {
        (context as? android.app.Activity)?.intent?.getBooleanExtra("is_benchmark", false) ?: false
    }
    val statsViewModel: StatsViewModel = hiltViewModel()
    val collagePattern by playerViewModel.collagePattern.collectAsStateWithLifecycle()
    val collageAutoRotate by playerViewModel.collageAutoRotate.collectAsStateWithLifecycle()
    val dailyMixSongs by playerViewModel.dailyMixSongs.collectAsStateWithLifecycle()
    val curatedYourMixSongs by playerViewModel.yourMixSongs.collectAsStateWithLifecycle()
    val homeMixPreviewSongs by playerViewModel.homeMixPreviewSongs.collectAsStateWithLifecycle()
    val playbackHistory by playerViewModel.playbackHistory.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    val usesFallbackHomeMix = remember(curatedYourMixSongs, dailyMixSongs) {
        curatedYourMixSongs.isEmpty() && dailyMixSongs.isEmpty()
    }
    val yourMixSongs = remember(curatedYourMixSongs, dailyMixSongs, homeMixPreviewSongs) {
        when {
            curatedYourMixSongs.isNotEmpty() -> curatedYourMixSongs
            dailyMixSongs.isNotEmpty() -> dailyMixSongs
            else -> homeMixPreviewSongs
        }
    }
    var homePlaceholderRefreshGeneration by rememberSaveable { mutableIntStateOf(0) }
    var hasHomeLoadingMinimumElapsed by rememberSaveable(homePlaceholderRefreshGeneration) {
        mutableStateOf(false)
    }

    LaunchedEffect(homePlaceholderRefreshGeneration, yourMixSongs.isEmpty()) {
        if (yourMixSongs.isEmpty()) {
            hasHomeLoadingMinimumElapsed = false
            delay(HomeLoadingPlaceholderMinDurationMillis)
            hasHomeLoadingMinimumElapsed = true
        } else {
            hasHomeLoadingMinimumElapsed = true
        }
    }

    val shouldShowYourMixLoadingPlaceholder = yourMixSongs.isEmpty() && !hasHomeLoadingMinimumElapsed
    val recentSongIds = remember(playbackHistory) {
        collectRecentlyPlayedSongIds(
            playbackHistory = playbackHistory,
            maxItems = 64
        )
    }
    val recentlyPlayedSourceSongsInitialValue = remember(recentSongIds, playerViewModel) {
        if (recentSongIds.isEmpty()) {
            persistentListOf<Song>()
        } else {
            val loadedSongs = playerViewModel.allSongsFlow.value
            if (loadedSongs.isNotEmpty()) {
                val songById = loadedSongs.associateBy { it.id }
                recentSongIds.mapNotNull { songById[it] }
            } else {
                null
            }
        }
    }
    val recentlyPlayedSourceSongs by remember(recentSongIds, playerViewModel) {
        playerViewModel.observeSongs(recentSongIds)
            .map<List<Song>, List<Song>?> { it }
    }.collectAsStateWithLifecycle(initialValue = recentlyPlayedSourceSongsInitialValue)
    val latestRecentlyPlayedSongs = remember(playbackHistory, recentlyPlayedSourceSongs) {
        val sourceSongs = recentlyPlayedSourceSongs ?: return@remember emptyList()
        mapRecentlyPlayedSongs(
            playbackHistory = playbackHistory,
            songs = sourceSongs,
            maxItems = 64
        )
    }
    // Keep the visible Home snapshot stable and only refresh it once the screen is off-screen.
    var recentlyPlayedSongs by rememberSaveable { mutableStateOf(latestRecentlyPlayedSongs) }
    val latestRecentlyPlayedSongsState = rememberUpdatedState(latestRecentlyPlayedSongs)

    LaunchedEffect(latestRecentlyPlayedSongs, lifecycleOwner) {
        val isHomeVisible = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        if (recentlyPlayedSongs.isEmpty() || !isHomeVisible) {
            recentlyPlayedSongs = latestRecentlyPlayedSongs
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                recentlyPlayedSongs = latestRecentlyPlayedSongsState.value
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val recentlyPlayedQueue = remember(recentlyPlayedSongs) {
        recentlyPlayedSongs.map { it.song }.toImmutableList()
    }

    ReportDrawnWhen {
        yourMixSongs.isNotEmpty() || hasHomeLoadingMinimumElapsed || isBenchmarkMode
    }

    val yourMixSong: String = stringResource(R.string.home_your_mix_subtitle)
    val yourMixQueueName = stringResource(R.string.home_your_mix_queue_name)
    val dailyMixQueueName = stringResource(R.string.home_daily_mix_queue_name)
    val recentlyPlayedQueueName = stringResource(R.string.recently_played_queue_name)

    // 2) Observe sliced currentSongId & isPlaying cleanly
    val currentSongId by remember(playerViewModel.stablePlayerState) {
        playerViewModel.stablePlayerState
            .map { it.currentSong?.id }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)
    val isPlaying by remember(playerViewModel.stablePlayerState) {
        playerViewModel.stablePlayerState
            .map { it.isPlaying }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    var selectedSongForInfo by remember { mutableStateOf<Song?>(null) }
    var showPlaylistBottomSheet by remember { mutableStateOf(false) }

    // 3) Observe shuffle state for sync
    val isShuffleEnabled by remember(playerViewModel.stablePlayerState) {
        playerViewModel.stablePlayerState
            .map { it.isShuffleEnabled }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    // Padding inferior si hay canción en reproducción
    val windowInfo = LocalPixelPlayWindowInfo.current
    val bottomPadding = if (currentSongId != null) MiniPlayerHeight else 0.dp
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
    val bottomGradientHeight = resolveMainScreenBottomGradientHeight(
        compactMode = navBarCompactMode,
        useNavigationRail = windowInfo.useNavigationRail
    )

    val homeStatsOverview by statsViewModel.homeOverview.collectAsStateWithLifecycle()

    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val density = LocalDensity.current
    val scrollThresholdPx = remember(density) { with(density) { 180.dp.toPx() } }
    val isScrolledPastThreshold = remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > scrollThresholdPx }
    }

    // Persist the scroll position across navigation away/back. The Stats card and other
    // conditional sections can shift indices while data re-emits when returning, which
    // would otherwise leave the list scrolled to the wrong place or jump to the top.
    var savedScrollIndex by rememberSaveable { mutableIntStateOf(0) }
    var savedScrollOffset by rememberSaveable { mutableIntStateOf(0) }
    var needsScrollRestore by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, listState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                savedScrollIndex = listState.firstVisibleItemIndex
                savedScrollOffset = listState.firstVisibleItemScrollOffset
                needsScrollRestore = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(
        needsScrollRestore,
        yourMixSongs.isNotEmpty(),
        dailyMixSongs.isNotEmpty(),
        recentlyPlayedSongs.size,
        homeStatsOverview
    ) {
        if (!needsScrollRestore) return@LaunchedEffect
        val totalItems = listState.layoutInfo.totalItemsCount
        if (totalItems == 0) return@LaunchedEffect
        val targetIndex = savedScrollIndex.coerceIn(0, (totalItems - 1).coerceAtLeast(0))
        listState.scrollToItem(targetIndex, savedScrollOffset)
        needsScrollRestore = false
    }

    // Drawer state for sidebar
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val spacing = LocalSpacing.current
    // Narrowest width of the "Your Mix" header while a player opens and closes beside this pane. The
    // header is laid out for it once, so its text never wraps differently during the movement.
    val yourMixHeaderBaseWidth = if (windowInfo.useNavigationRail) {
        val paneWidth = windowInfo.widthDp.dp - TabletPaneTokens.StartMargin - TabletPaneTokens.EndMargin
        if (windowInfo.useTwoColumnHome) {
            (minOf(paneWidth, HomeFeedMaxWidth) - spacing.sm * 2 - spacing.xl) * YourMixColumnWeight
        } else {
            paneWidth
        }
    } else {
        null
    }
    val homeFeedList: @Composable (Modifier, PaddingValues) -> Unit = { listMod, listPadding ->
        LazyColumn(
            state = listState,
            modifier = listMod,
            contentPadding = listPadding,
            verticalArrangement = Arrangement.spacedBy(spacing.xxl)
        ) {
            if (windowInfo.useTwoColumnHome && yourMixSongs.isNotEmpty() && (dailyMixSongs.isNotEmpty() || homeStatsOverview != null)) {
                // Tablet 2-Column Hero Dashboard: Left = Your Mix Collage, Right = Daily Mix & Quick Stats
                item(
                    key = "tablet_hero_two_column",
                    contentType = "tablet_hero_two_column"
                ) {
                    val basePattern = collagePattern
                    val isAutoRotate = collageAutoRotate
                    val patterns = remember { CollagePattern.entries }
                    val activePattern = if (isAutoRotate) {
                        var rotationIndex by rememberSaveable { mutableIntStateOf(-1) }
                        LaunchedEffect(Unit) { rotationIndex++ }
                        remember(rotationIndex) {
                            patterns[rotationIndex.coerceAtLeast(0) % patterns.size]
                        }
                    } else {
                        basePattern
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(spacing.xl),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(YourMixColumnWeight),
                            verticalArrangement = Arrangement.spacedBy(spacing.lg)
                        ) {
                            YourMixHeader(
                                song = yourMixSong,
                                baseWidth = yourMixHeaderBaseWidth,
                                isShuffleEnabled = isShuffleEnabled,
                                onPlayShuffled = {
                                    if (usesFallbackHomeMix) {
                                        playerViewModel.shuffleAllSongs(queueName = yourMixQueueName)
                                    } else {
                                        playerViewModel.playSongsShuffled(
                                            songsToPlay = yourMixSongs,
                                            queueName = yourMixQueueName,
                                            startAtZero = true,
                                        )
                                    }
                                }
                            )
                            AlbumArtCollage(
                                modifier = Modifier.fillMaxWidth(),
                                songs = yourMixSongs,
                                padding = 14.dp,
                                height = 360.dp,
                                pattern = activePattern,
                                onSongClick = { song ->
                                    if (usesFallbackHomeMix) {
                                        playerViewModel.showAndPlaySongFromLibrary(song, queueName = yourMixQueueName)
                                    } else {
                                        playerViewModel.showAndPlaySong(song, yourMixSongs, yourMixQueueName)
                                    }
                                }
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f - YourMixColumnWeight),
                            verticalArrangement = Arrangement.spacedBy(spacing.xl)
                        ) {
                            if (dailyMixSongs.isNotEmpty()) {
                                DailyMixSection(
                                    songs = dailyMixSongs,
                                    currentSongId = currentSongId,
                                    isPlaying = isPlaying,
                                    onPlaySong = { song, contextSongs, queueName ->
                                        playerViewModel.showAndPlaySong(
                                            song = song,
                                            contextSongs = contextSongs,
                                            queueName = queueName,
                                            isVoluntaryPlay = false
                                        )
                                    },
                                    onMoreOptionsClick = { song ->
                                        selectedSongForInfo = song
                                    },
                                    onClickOpen = {
                                        navController.navigateSafely(Screen.DailyMixScreen.route)
                                    }
                                )
                            }
                            if (homeStatsOverview != null) {
                                StatsOverviewCard(
                                    summary = homeStatsOverview,
                                    onClick = { navController.navigateSafely(Screen.Stats.route) }
                                )
                            }
                        }
                    }
                }

                if (recentlyPlayedSongs.size >= RecentlyPlayedSectionMinSongsToShow) {
                    item(
                        key = "recently_played_section",
                        contentType = "recently_played_section"
                    ) {
                        RecentlyPlayedSection(
                            songs = recentlyPlayedSongs,
                            onSongClick = { song ->
                                if (recentlyPlayedQueue.isNotEmpty()) {
                                    playerViewModel.playSongs(
                                        songsToPlay = recentlyPlayedQueue,
                                        startSong = song,
                                        queueName = recentlyPlayedQueueName
                                    )
                                }
                            },
                            onOpenAllClick = {
                                navController.navigateSafely(Screen.RecentlyPlayed.route)
                            },
                            themeStateHolder = playerViewModel.themeStateHolder,
                            currentSongId = currentSongId,
                            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal)
                        )
                    }
                }
            } else {
                if (yourMixSongs.isEmpty()) {
                    item(
                        key = "your_mix_placeholder",
                        contentType = "your_mix_placeholder"
                    ) {
                        if (shouldShowYourMixLoadingPlaceholder) {
                            YourMixLoadingPlaceholder()
                        } else {
                            YourMixEmptyPlaceholder(
                                onRefresh = {
                                    homePlaceholderRefreshGeneration++
                                    playerViewModel.refreshLibrary()
                                    playerViewModel.forceUpdateDailyMix()
                                }
                            )
                        }
                    }
                } else {
                    item(
                        key = "your_mix_header",
                        contentType = "your_mix_header"
                    ) {
                        YourMixHeader(
                            song = yourMixSong,
                            baseWidth = yourMixHeaderBaseWidth,
                            isShuffleEnabled = isShuffleEnabled,
                            onPlayShuffled = {
                                if (usesFallbackHomeMix) {
                                    playerViewModel.shuffleAllSongs(queueName = yourMixQueueName)
                                } else {
                                    playerViewModel.playSongsShuffled(
                                        songsToPlay = yourMixSongs,
                                        queueName = yourMixQueueName,
                                        startAtZero = true,
                                    )
                                }
                            }
                        )
                    }
                }

                // Collage
                if (yourMixSongs.isNotEmpty()) {
                    item(
                        key = "album_art_collage",
                        contentType = "album_art_collage"
                    ) {
                        val basePattern = collagePattern
                        val isAutoRotate = collageAutoRotate
                        val patterns = remember { CollagePattern.entries }

                        val activePattern = if (isAutoRotate) {
                            var rotationIndex by rememberSaveable { mutableIntStateOf(-1) }
                            LaunchedEffect(Unit) { rotationIndex++ }
                            remember(rotationIndex) {
                                patterns[rotationIndex.coerceAtLeast(0) % patterns.size]
                            }
                        } else {
                            basePattern
                        }

                        AlbumArtCollage(
                            modifier = Modifier.fillMaxWidth(),
                            songs = yourMixSongs,
                            padding = 14.dp,
                            height = 400.dp,
                            pattern = activePattern,
                            onSongClick = { song ->
                                if (usesFallbackHomeMix) {
                                    playerViewModel.showAndPlaySongFromLibrary(song, queueName = yourMixQueueName)
                                } else {
                                    playerViewModel.showAndPlaySong(song, yourMixSongs, yourMixQueueName)
                                }
                            }
                        )
                    }
                }

                // Daily Mix
                if (dailyMixSongs.isNotEmpty()) {
                    item(
                        key = "daily_mix_section",
                        contentType = "daily_mix_section"
                    ) {
                        DailyMixSection(
                            songs = dailyMixSongs,
                            currentSongId = currentSongId,
                            isPlaying = isPlaying,
                            onPlaySong = { song, contextSongs, queueName ->
                                playerViewModel.showAndPlaySong(
                                    song = song,
                                    contextSongs = contextSongs,
                                    queueName = queueName,
                                    isVoluntaryPlay = false
                                )
                            },
                            onMoreOptionsClick = { song ->
                                selectedSongForInfo = song
                            },
                            onClickOpen = {
                                navController.navigateSafely(Screen.DailyMixScreen.route)
                            }
                        )
                    }
                }

                if (recentlyPlayedSongs.size >= RecentlyPlayedSectionMinSongsToShow) {
                    item(
                        key = "recently_played_section",
                        contentType = "recently_played_section"
                    ) {
                        RecentlyPlayedSection(
                            songs = recentlyPlayedSongs,
                            onSongClick = { song ->
                                if (recentlyPlayedQueue.isNotEmpty()) {
                                    playerViewModel.playSongs(
                                        songsToPlay = recentlyPlayedQueue,
                                        startSong = song,
                                        queueName = recentlyPlayedQueueName
                                    )
                                }
                            },
                            onOpenAllClick = {
                                navController.navigateSafely(Screen.RecentlyPlayed.route)
                            },
                            themeStateHolder = playerViewModel.themeStateHolder,
                            currentSongId = currentSongId,
                            contentPadding = PaddingValues(start = 8.dp, end = 24.dp)
                        )
                    }
                }

                if (homeStatsOverview != null) {
                    item(
                        key = "listening_stats_preview",
                        contentType = "listening_stats_preview"
                    ) {
                        StatsOverviewCard(
                            summary = homeStatsOverview,
                            onClick = { navController.navigateSafely(Screen.Stats.route) }
                        )
                    }
                }
            }
        }
    }

    val bottomFadeColor = if (windowInfo.useNavigationRail) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        MaterialTheme.colorScheme.background
    }
    val bottomFadeBrush = remember(bottomFadeColor) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.2f to Color.Transparent,
                0.8f to bottomFadeColor,
                1.0f to bottomFadeColor
            )
        )
    }

    if (windowInfo.useNavigationRail) {
        AdaptiveFloatingPane(
            enabled = true,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                homeFeedList(
                    Modifier
                        .fillMaxSize()
                        .then(if (windowInfo.useTwoColumnHome) Modifier.widthIn(max = HomeFeedMaxWidth) else Modifier),
                    PaddingValues(
                        top = spacing.lg,
                        bottom = bottomPadding + 24.dp
                    )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .height(bottomGradientHeight)
                        .background(brush = bottomFadeBrush)
                )
            }
        }
    } else {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            val effectiveBottomContentPadding = paddingValuesParent.calculateBottomPadding() + 38.dp + bottomPadding

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    HomeGradientTopBar(
                        onNavigationIconClick = {
                            navController.navigateSafely(Screen.Settings.route)
                        },
                        isScrolled = isScrolledPastThreshold.value,
                        showSettingsButton = true
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.TopCenter
                ) {
                    homeFeedList(
                        Modifier.fillMaxSize(),
                        PaddingValues(
                            top = innerPadding.calculateTopPadding(),
                            bottom = effectiveBottomContentPadding
                        )
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .height(bottomGradientHeight)
                    .background(brush = bottomFadeBrush)
            )
        }
    }

    selectedSongForInfo?.let { staticSong ->
        val song by remember(playerViewModel, staticSong.id) {
            playerViewModel.observeSong(staticSong.id).map { it ?: staticSong }
        }.collectAsStateWithLifecycle(initialValue = staticSong)
        val favoriteSongIds by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
        val audioMeta by songInfoBottomSheetViewModel.audioMeta.collectAsStateWithLifecycle()
        val resolvedArtists by songInfoBottomSheetViewModel.resolvedArtists.collectAsStateWithLifecycle()
        val songLocationInfo = remember(
            song.id,
            song.contentUriString,
            song.path,
            songInfoBottomSheetViewModel
        ) {
            songInfoBottomSheetViewModel.getSongLocationInfo(song)
        }
        val isSongEditable = remember(
            song.id,
            song.contentUriString,
            song.path,
            songInfoBottomSheetViewModel
        ) {
            songInfoBottomSheetViewModel.isSongEditable(song)
        }

        SongInfoBottomSheet(
            song = song,
            isFavorite = favoriteSongIds.contains(song.id),
            audioMeta = audioMeta,
            resolvedArtists = resolvedArtists,
            songLocationInfo = songLocationInfo,
            isSongEditable = isSongEditable,
            hasSystemWritePermission = songInfoBottomSheetViewModel::hasSystemWritePermission,
            systemWriteSettingsIntent = songInfoBottomSheetViewModel::createSystemWriteSettingsIntent,
            onLoadAudioMeta = songInfoBottomSheetViewModel::loadAudioMeta,
            onLoadArtistsForSong = songInfoBottomSheetViewModel::loadArtistsForSong,
            onSetSongAsTone = songInfoBottomSheetViewModel::setSongAsTone,
            onToggleFavorite = { playerViewModel.toggleFavoriteSpecificSong(song) },
            onDismiss = {
                showPlaylistBottomSheet = false
                selectedSongForInfo = null
            },
            onPlaySong = {
                playerViewModel.showAndPlaySong(song, dailyMixSongs, dailyMixQueueName)
            },
            onAddToQueue = {
                playerViewModel.addSongToQueue(song)
            },
            onAddNextToQueue = {
                playerViewModel.addSongNextToQueue(song)
            },
            onAddToPlayList = {
                showPlaylistBottomSheet = true
            },
            onDeleteFromDevice = playerViewModel::deleteFromDevice,
            onNavigateToAlbum = {
                navController.navigateSafelyReplacing(
                    route = Screen.AlbumDetail.createRoute(song.albumId),
                    patternToPop = Screen.AlbumDetail.route
                )
                selectedSongForInfo = null
            },
            onNavigateToArtist = {
                navController.navigateSafelyReplacing(
                    route = Screen.ArtistDetail.createRoute(song.artistId),
                    patternToPop = Screen.ArtistDetail.route
                )
                selectedSongForInfo = null
            },
            onNavigateToArtistById = { artistId ->
                navController.navigateSafelyReplacing(
                    route = Screen.ArtistDetail.createRoute(artistId),
                    patternToPop = Screen.ArtistDetail.route
                )
                selectedSongForInfo = null
            },
            onNavigateToGenre = {
                song.genre?.takeIf { it.isNotBlank() }?.let {
                    navController.navigateSafely(Screen.GenreDetail.createRoute(it))
                }
                selectedSongForInfo = null
            },
            onEditSong = { newTitle, newArtist, newAlbum, newAlbumArtist, newComposer, newGenre, newLyrics, newTrackNumber, newDiscNumber, replayGainTrackGainDb, replayGainAlbumGainDb, coverArtUpdate ->
                playerViewModel.editSongMetadata(
                    song,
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
            removeFromListTrigger = {
                playerViewModel.removeFromDailyMix(song.id)
                selectedSongForInfo = null
            }
        )

        if (showPlaylistBottomSheet) {
            val playlistUiState by playlistViewModel.uiState.collectAsStateWithLifecycle()
            val hasActiveAiProviderApiKey by playerViewModel.hasActiveAiProviderApiKey.collectAsStateWithLifecycle()
            val bottomBarHeightDp = if (windowInfo.useNavigationRail) {
                0.dp
            } else {
                val systemNavBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                resolveNavBarOccupiedHeight(systemNavBarInset, navBarCompactMode)
            }

            PlaylistBottomSheet(
                playlistUiState = playlistUiState,
                songs = listOf(song),
                onDismiss = { showPlaylistBottomSheet = false },
                bottomBarHeight = bottomBarHeightDp,
                hasActiveAiProviderApiKey = hasActiveAiProviderApiKey,
                hasCurrentSong = currentSongId != null,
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun YourMixLoadingPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(256.dp)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        LoadingIndicator(
            modifier = Modifier.size(128.dp),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun YourMixEmptyPlaceholder(
    onRefresh: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 256.dp)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.size(76.dp),
                shape = ShapeCache.smooth28,
                color = colors.secondaryContainer,
                contentColor = colors.onSecondaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_empty_placeholder_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.home_empty_placeholder_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            FilledTonalButton(
                onClick = onRefresh,
                shape = ShapeCache.smooth22
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.home_empty_placeholder_refresh))
            }
        }
    }
}

/**
 * Title, subtitle and shuffle button above the album collage.
 *
 * With [baseWidth] the header is laid out for that width, and in a wider column the title only grows
 * evenly. Without it, the header follows the width it is given.
 */
@Composable
fun YourMixHeader(
    song: String,
    baseWidth: Dp? = null,
    isShuffleEnabled: Boolean = false,
    onPlayShuffled: () -> Unit
) {
    val modifier = Modifier
        .fillMaxWidth()
        .padding(YourMixHeaderPadding)

    if (baseWidth != null) {
        Box(modifier = modifier) {
            YourMixHeaderContent(
                song = song,
                layoutWidth = baseWidth - YourMixHeaderPadding * 2,
                scaleTitle = true,
                isShuffleEnabled = isShuffleEnabled,
                onPlayShuffled = onPlayShuffled
            )
        }
    } else {
        BoxWithConstraints(modifier = modifier) {
            YourMixHeaderContent(
                song = song,
                layoutWidth = maxWidth,
                scaleTitle = false,
                isShuffleEnabled = isShuffleEnabled,
                onPlayShuffled = onPlayShuffled
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun YourMixHeaderContent(
    song: String,
    layoutWidth: Dp,
    scaleTitle: Boolean,
    isShuffleEnabled: Boolean,
    onPlayShuffled: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isCompactWidth = layoutWidth < 340.dp
    val isMediumWidth = layoutWidth < 430.dp
    val titleFontSizeSp = when {
        isCompactWidth -> 40f
        isMediumWidth -> 50f
        else -> YourMixTitleMaxFontSizeSp
    }
    val titleStyle = rememberYourMixTitleStyle(
        fontSizeSp = titleFontSizeSp,
        lineHeightSp = when {
            isCompactWidth -> 42f
            isMediumWidth -> 50f
            else -> 62f
        },
        variableWidth = when {
            isCompactWidth -> 125f
            isMediumWidth -> 138f
            else -> 152f
        }
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isCompactWidth) 168.dp else 212.dp)
            .padding(top = if (isCompactWidth) 20.dp else 36.dp, start = YourMixTitleStartPadding, end = YourMixTitleEndPadding),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Your Mix Title spans the full header width to avoid narrow multi-line clipping.
        Text(
            text = stringResource(R.string.home_your_mix_title),
            style = titleStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = if (scaleTitle) {
                Modifier.scaleTextToWidth(
                    textWidth = layoutWidth - YourMixTitleStartPadding - YourMixTitleEndPadding,
                    maxScale = YourMixTitleMaxFontSizeSp / titleFontSizeSp
                )
            } else {
                Modifier.fillMaxWidth()
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Artist/Song subtitle stays clear of the shuffle FAB across locales and font scales.
            Text(
                text = song,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp, bottom = 6.dp)
            )

            // Play Button - color changes based on shuffle state
            LargeExtendedFloatingActionButton(
                modifier = Modifier.padding(end = 8.dp),
                onClick = onPlayShuffled,
                containerColor = if (isShuffleEnabled) colors.primary else colors.tertiaryContainer,
                contentColor = if (isShuffleEnabled) colors.onPrimary else colors.onTertiaryContainer,
                shape = ShapeCache.smooth60
            ) {
                Icon(
                    painter = painterResource(R.drawable.rounded_shuffle_24),
                    contentDescription = stringResource(R.string.common_shuffle_play),
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

/**
 * Lays text out at [textWidth] and scales it evenly to the width it is given, up to [maxScale]. The line
 * breaks stay the same at every width, and a new width needs no recomposition.
 */
private fun Modifier.scaleTextToWidth(textWidth: Dp, maxScale: Float): Modifier =
    layout { measurable, constraints ->
        val textWidthPx = textWidth.roundToPx().coerceAtLeast(1)
        val scale = (constraints.maxWidth.toFloat() / textWidthPx).coerceAtMost(maxScale)
        val placeable = measurable.measure(Constraints.fixedWidth(textWidthPx))
        val isRtl = layoutDirection == LayoutDirection.Rtl
        layout(constraints.maxWidth, (placeable.height * scale).roundToInt()) {
            placeable.placeRelativeWithLayer(0, 0) {
                transformOrigin = TransformOrigin(if (isRtl) 1f else 0f, 0f)
                scaleX = scale
                scaleY = scale
            }
        }
    }


// SongListItem (modificado para aceptar parámetros individuales)
@Composable
fun SongListItemFavs(
    modifier: Modifier = Modifier,
    cardCorners: Dp = 12.dp,
    title: String,
    artist: String,
    albumArtUrl: String?,
    isPlaying: Boolean,
    isCurrentSong: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val containerColor = if (isCurrentSong) colors.primaryContainer.copy(alpha = 0.46f) else colors.surfaceContainer
    val contentColor = if (isCurrentSong) colors.primary else colors.onSurface

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(cardCorners),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(0.9f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmartImage(
                    model = albumArtUrl,
                    contentDescription = stringResource(R.string.common_album_art_for_title, title),
                    contentScale = ContentScale.Crop,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isCurrentSong) FontWeight.Bold else FontWeight.Normal,
                        color = contentColor,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist, style = MaterialTheme.typography.bodyMedium,
                        color = contentColor.copy(alpha = 0.7f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            if (isCurrentSong) {
                PlayingEqIcon(
                    modifier = Modifier
                        .weight(0.1f)
                        .padding(start = 8.dp)
                        .size(width = 18.dp, height = 16.dp), // similar al tamaño del ícono
                    color = colors.primary,
                    isPlaying = isPlaying  // o conectalo a tu estado real de reproducción
                )
            }
        }
    }
}

// Wrapper Composable for SongListItemFavs to isolate state observation
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun SongListItemFavsWrapper(
    song: Song,
    playerViewModel: PlayerViewModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Collect the stablePlayerState once
    val stablePlayerState by playerViewModel.stablePlayerState.collectAsStateWithLifecycle()

    // Derive isThisSongPlaying using remember
    val isThisSongPlaying = remember(song.id, stablePlayerState.currentSong?.id, stablePlayerState.isPlaying) {
        song.id == stablePlayerState.currentSong?.id
    }

    // Call the presentational composable
    SongListItemFavs(
        modifier = modifier,
        cardCorners = 0.dp,
        title = song.title,
        artist = song.displayArtist,
        albumArtUrl = song.albumArtUriString,
        isPlaying = stablePlayerState.isPlaying,
        isCurrentSong = song.id == stablePlayerState.currentSong?.id,
        onClick = onClick
    )
}


@OptIn(ExperimentalTextApi::class)
@Composable
private fun rememberYourMixTitleStyle(
    fontSizeSp: Float = 64f,
    lineHeightSp: Float = 62f,
    variableWidth: Float = 152f
): TextStyle {
    return remember(fontSizeSp, lineHeightSp, variableWidth) {
        TextStyle(
            fontFamily = FontFamily(
                Font(
                    resId = R.font.gflex_variable,
                    variationSettings = FontVariation.Settings(
                        FontVariation.weight(636),
                        FontVariation.width(variableWidth),
                        FontVariation.Setting("ROND", 50f),
                        FontVariation.Setting("XTRA", 520f),
                        FontVariation.Setting("YOPQ", 90f),
                        FontVariation.Setting("YTLC", 505f)
                    )
                )
            ),
            fontWeight = FontWeight(760),
            fontSize = fontSizeSp.sp,
            lineHeight = lineHeightSp.sp
        )
    }
}
