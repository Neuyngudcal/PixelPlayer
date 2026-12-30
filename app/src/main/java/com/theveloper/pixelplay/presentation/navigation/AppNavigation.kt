package com.theveloper.pixelplay.presentation.navigation

import androidx.lifecycle.compose.dropUnlessResumed
import DelimiterConfigScreen
import com.theveloper.pixelplay.presentation.screens.WordDelimiterConfigScreen
import android.annotation.SuppressLint
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.R
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.theveloper.pixelplay.data.preferences.LaunchTab
import com.theveloper.pixelplay.data.preferences.UserPreferencesRepository
import com.theveloper.pixelplay.presentation.screens.AlbumDetailScreen
import com.theveloper.pixelplay.presentation.screens.ArtistDetailScreen
import com.theveloper.pixelplay.presentation.screens.ArtistSettingsScreen
import com.theveloper.pixelplay.presentation.screens.DailyMixScreen
import com.theveloper.pixelplay.presentation.screens.EditTransitionScreen
import com.theveloper.pixelplay.presentation.screens.ExperimentalSettingsScreen
import com.theveloper.pixelplay.presentation.screens.GenreDetailScreen
import com.theveloper.pixelplay.presentation.screens.HomeScreen
import com.theveloper.pixelplay.presentation.screens.LibraryScreen
import com.theveloper.pixelplay.presentation.screens.NavBarCornerRadiusScreen
import com.theveloper.pixelplay.presentation.screens.PaletteStyleSettingsScreen
import com.theveloper.pixelplay.presentation.screens.PlaylistDetailScreen
import com.theveloper.pixelplay.presentation.screens.RecentlyPlayedScreen

import com.theveloper.pixelplay.presentation.screens.AboutScreen
import com.theveloper.pixelplay.presentation.screens.OpenSourceLicensesScreen
import com.theveloper.pixelplay.presentation.screens.SearchScreen
import com.theveloper.pixelplay.presentation.screens.StatsScreen
import com.theveloper.pixelplay.presentation.screens.SettingsScreen
import com.theveloper.pixelplay.presentation.screens.SettingsCategoryScreen
import com.theveloper.pixelplay.presentation.screens.settings.SettingsFeature
import com.theveloper.pixelplay.presentation.screens.settings.SettingsFeatureScreen
import com.theveloper.pixelplay.presentation.screens.EqualizerScreen
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import com.theveloper.pixelplay.presentation.viewmodel.PlaylistViewModel
import kotlinx.coroutines.flow.first
import com.theveloper.pixelplay.presentation.components.ScreenWrapper
import com.theveloper.pixelplay.ui.theme.LocalPixelPlayWindowInfo
import androidx.compose.runtime.CompositionLocalProvider

@OptIn(UnstableApi::class)
@SuppressLint("UnrememberedGetBackStackEntry")
@Composable
fun AppNavigation(
    playerViewModel: PlayerViewModel,
    navController: NavHostController,
    paddingValues: PaddingValues,
    userPreferencesRepository: UserPreferencesRepository,
    onSearchBarActiveChange: (Boolean) -> Unit,
    onMiniPlayerHiddenChange: (Boolean) -> Unit,
    onOpenSidebar: () -> Unit,
    initialLaunchTab: String? = null
) {
    var startDestination by remember {
        mutableStateOf(initialLaunchTab?.toRoute())
    }
    if (startDestination == null && initialLaunchTab != null) {
        startDestination = initialLaunchTab.toRoute()
    }

    LaunchedEffect(Unit) {
        if (startDestination == null) {
            startDestination = userPreferencesRepository.launchTabFlow
                .first()
                .toRoute()
        }
    }

    // Read through a State so a fold/unfold does not re-key (and rebuild) the NavHost graph; the
    // transition lambdas always see the latest value when a navigation starts.
    val useNavigationRailState = rememberUpdatedState(LocalPixelPlayWindowInfo.current.useNavigationRail)

    // M3 container transform (Library album card -> AlbumDetail): phone single-pane layout only.
    val albumHeroHandoff = remember { AlbumHeroHandoff() }
    val heroWindowInfo = LocalPixelPlayWindowInfo.current
    val heroAllowedState = rememberUpdatedState(
        EnableAlbumHeroTransition &&
            !heroWindowInfo.useNavigationRail &&
            !heroWindowInfo.useTwoPaneDetail
    )

    // Top-level destinations (bottom bar: Home/Search/Library; rail adds Equalizer/Settings) use the
    // M3 "Top level" fade through when switching between each other, and the AOSP push/pop otherwise.
    val mainRootEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition =
        remember(useNavigationRailState) {
            {
                if (isTopLevelChange(useNavigationRailState.value, isPop = false)) {
                    topLevelFadeThroughEnter()
                } else {
                    aospSharedAxisEnter()
                }
            }
        }
    val mainRootExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition =
        remember(useNavigationRailState) {
            {
                when {
                    // Stays as it is, the album page grows over it.
                    isAlbumHeroTransition(albumHeroHandoff, heroAllowedState.value) ->
                        ExitTransition.KeepUntilTransitionsFinished
                    isTopLevelChange(useNavigationRailState.value, isPop = false) -> topLevelFadeThroughExit()
                    else -> aospSharedAxisExit()
                }
            }
        }
    val mainRootPopEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition =
        remember(useNavigationRailState, navController) {
            {
                when {
                    // Also after a tap on the bar: the page shrinks back into its card either way.
                    isAlbumHeroTransition(albumHeroHandoff, heroAllowedState.value) -> EnterTransition.None
                    isTopLevelChange(useNavigationRailState.value, isPop = true) -> topLevelFadeThroughEnter()
                    else -> backwardEnter(navController)
                }
            }
        }
    val mainRootPopExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition =
        remember(useNavigationRailState, navController) {
            {
                if (isTopLevelChange(useNavigationRailState.value, isPop = true)) {
                    topLevelFadeThroughExit()
                } else {
                    backwardExit(navController)
                }
            }
        }

    startDestination?.let { initialRoute ->
        CompositionLocalProvider(
            LocalAlbumHeroHandoff provides albumHeroHandoff.takeIf { heroAllowedState.value }
        ) {
        NavHost(
            navController = navController,
            startDestination = initialRoute,
            enterTransition = {
                if (isTopLevelChange(useNavigationRailState.value, isPop = false)) {
                    topLevelFadeThroughEnter()
                } else {
                    aospSharedAxisEnter()
                }
            },
            exitTransition = {
                if (isTopLevelChange(useNavigationRailState.value, isPop = false)) {
                    topLevelFadeThroughExit()
                } else {
                    aospSharedAxisExit()
                }
            },
            popEnterTransition = {
                if (isTopLevelChange(useNavigationRailState.value, isPop = true)) {
                    topLevelFadeThroughEnter()
                } else {
                    backwardEnter(navController)
                }
            },
            popExitTransition = {
                if (isTopLevelChange(useNavigationRailState.value, isPop = true)) {
                    topLevelFadeThroughExit()
                } else {
                    backwardExit(navController)
                }
            }
        ) {
            composable(
                Screen.Home.route,
                enterTransition = mainRootEnter,
                exitTransition = mainRootExit,
                popEnterTransition = mainRootPopEnter,
                popExitTransition = mainRootPopExit,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this) {
                    HomeScreen(
                        navController = navController, 
                        paddingValuesParent = paddingValues, 
                        playerViewModel = playerViewModel,
                        onOpenSidebar = onOpenSidebar
                    )
                }
            }
            composable(
                Screen.Search.route,
                enterTransition = mainRootEnter,
                exitTransition = mainRootExit,
                popEnterTransition = mainRootPopEnter,
                popExitTransition = mainRootPopExit,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this) {
                    SearchScreen(
                        paddingValues = paddingValues,
                        playerViewModel = playerViewModel,
                        navController = navController,
                        onSearchBarActiveChange = onSearchBarActiveChange
                    )
                }
            }
            composable(
                Screen.Library.route,
                enterTransition = mainRootEnter,
                exitTransition = mainRootExit,
                popEnterTransition = mainRootPopEnter,
                popExitTransition = mainRootPopExit,
            ) {
                ScreenWrapper(
                    navController = navController,
                    playerViewModel = playerViewModel,
                    animatedVisibilityScope = this,
                    allowDepthEffects = !(heroAllowedState.value && albumHeroHandoff.isActive)
                ) {
                    LibraryScreen(navController = navController, playerViewModel = playerViewModel)
                }
            }
            composable(
                Screen.Settings.route,
                enterTransition = mainRootEnter,
                exitTransition = mainRootExit,
                popEnterTransition = mainRootPopEnter,
                popExitTransition = mainRootPopExit,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this) {
                    SettingsScreen(
                        navController = navController,
                        playerViewModel = playerViewModel,
                        onMiniPlayerHiddenChange = onMiniPlayerHiddenChange,
                        onNavigationIconClick = dropUnlessResumed { navController.popBackStackSafely() }
                    )
                }
            }
            composable(
                route = Screen.SettingsCategory.route,
                arguments = listOf(navArgument("categoryId") { type = NavType.StringType }),
            ) { backStackEntry ->
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    val categoryId = backStackEntry.arguments?.getString("categoryId")
                    if (categoryId != null) {
                        SettingsCategoryScreen(
                            categoryId = categoryId,
                            navController = navController,
                            playerViewModel = playerViewModel,
                            onBackClick = dropUnlessResumed { navController.popBackStackSafely() }
                        )
                    } else {
                        MissingRouteArgumentFallback(
                            message = stringResource(R.string.nav_error_category_id_missing),
                            onBackClick = dropUnlessResumed { navController.popBackStackSafely() }
                        )
                    }
                }
            }
            composable(
                route = Screen.SettingsFeature.route,
                arguments = listOf(navArgument("featureId") { type = NavType.StringType }),
            ) { backStackEntry ->
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    val feature = SettingsFeature.fromId(backStackEntry.arguments?.getString("featureId"))
                    if (feature != null) {
                        SettingsFeatureScreen(
                            feature = feature,
                            onBackClick = dropUnlessResumed { navController.popBackStackSafely() }
                        )
                    } else {
                        MissingRouteArgumentFallback(
                            message = stringResource(R.string.nav_error_category_id_missing),
                            onBackClick = dropUnlessResumed { navController.popBackStackSafely() }
                        )
                    }
                }
            }
            composable(
                Screen.PaletteStyle.route,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    PaletteStyleSettingsScreen(
                        playerViewModel = playerViewModel,
                        onBackClick = dropUnlessResumed { navController.popBackStackSafely() }
                    )
                }
            }
            composable(
                Screen.DailyMixScreen.route,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    DailyMixScreen(
                        playerViewModel = playerViewModel,
                        navController = navController
                    )
                }
            }
            composable(
                Screen.RecentlyPlayed.route,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    RecentlyPlayedScreen(
                        playerViewModel = playerViewModel,
                        navController = navController
                    )
                }
            }
            composable(
                Screen.Stats.route,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    StatsScreen(
                        navController = navController
                    )
                }
            }
            composable(
                route = Screen.PlaylistDetail.route,
                arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
            ) { backStackEntry ->
                val playlistId = backStackEntry.arguments?.getString("playlistId")
                val playlistViewModel: PlaylistViewModel = hiltViewModel()
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this) {
                    if (playlistId != null) {
                        PlaylistDetailScreen(
                            playlistId = playlistId,
                            playerViewModel = playerViewModel,
                            playlistViewModel = playlistViewModel,
                            onBackClick = dropUnlessResumed { navController.popBackStackSafely() },
                            onDeletePlayListClick = { navController.popBackStackSafely() },
                            navController = navController
                        )
                    } else {
                        MissingRouteArgumentFallback(
                            message = stringResource(R.string.nav_error_playlist_id_missing),
                            onBackClick = dropUnlessResumed { navController.popBackStackSafely() }
                        )
                    }
                }
            }

            composable(
                route = Screen.GenreDetail.route,
                arguments = listOf(navArgument("genreId") { type = NavType.StringType }),
            ) { backStackEntry ->
                val genreId = backStackEntry.arguments?.getString("genreId")
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this) {
                    if (genreId != null) {
                        GenreDetailScreen(
                            navController = navController,
                            genreId = genreId,
                            playerViewModel = playerViewModel
                        )
                    } else {
                        MissingRouteArgumentFallback(
                            message = stringResource(R.string.nav_error_genre_id_missing),
                            onBackClick = dropUnlessResumed { navController.popBackStackSafely() }
                        )
                    }
                }
            }
            composable(
                route = Screen.AlbumDetail.route,
                arguments = listOf(navArgument("albumId") { type = NavType.StringType }),
                enterTransition = {
                    when {
                        isAlbumHeroTransition(albumHeroHandoff, heroAllowedState.value) -> EnterTransition.None
                        isTopLevelChange(useNavigationRailState.value, isPop = false) -> topLevelFadeThroughEnter()
                        else -> aospSharedAxisEnter()
                    }
                },
                popExitTransition = {
                    when {
                        isAlbumHeroTransition(albumHeroHandoff, heroAllowedState.value) ->
                            ExitTransition.KeepUntilTransitionsFinished
                        isTopLevelChange(useNavigationRailState.value, isPop = true) -> topLevelFadeThroughExit()
                        else -> backwardExit(navController)
                    }
                },
            ) { backStackEntry ->
                val albumId = backStackEntry.arguments?.getString("albumId")
                val containerTransform = rememberAlbumContainerTransform(
                    handoff = albumHeroHandoff,
                    navController = navController,
                    entry = backStackEntry,
                    heroAllowed = heroAllowedState.value
                )
                ScreenWrapper(
                    navController = navController,
                    playerViewModel = playerViewModel,
                    modifier = Modifier.albumContainerWindow(containerTransform),
                    animatedVisibilityScope = this
                ) {
                    if (albumId != null) {
                        CompositionLocalProvider(LocalAlbumContainerTransform provides containerTransform) {
                            AlbumDetailScreen(
                                albumId = albumId,
                                navController = navController,
                                playerViewModel = playerViewModel
                            )
                        }
                    } else {
                        MissingRouteArgumentFallback(
                            message = stringResource(R.string.nav_error_album_id_missing),
                            onBackClick = dropUnlessResumed { navController.popBackStackSafely() }
                        )
                    }
                }
            }
            composable(
                route = Screen.ArtistDetail.route,
                arguments = listOf(navArgument("artistId") { type = NavType.StringType }),
            ) { backStackEntry ->
                val artistId = backStackEntry.arguments?.getString("artistId")
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this) {
                    if (artistId != null) {
                        ArtistDetailScreen(
                            artistId = artistId,
                            navController = navController,
                            playerViewModel = playerViewModel
                        )
                    } else {
                        MissingRouteArgumentFallback(
                            message = stringResource(R.string.nav_error_artist_id_missing),
                            onBackClick = dropUnlessResumed { navController.popBackStackSafely() }
                        )
                    }
                }
            }
            composable(
                Screen.NavBarCrRad.route,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    NavBarCornerRadiusScreen(navController)
                }
            }
            composable(
                Screen.Experimental.route,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    ExperimentalSettingsScreen(
                        navController = navController,
                        playerViewModel = playerViewModel,
                        onNavigationIconClick = dropUnlessResumed { navController.popBackStackSafely() }
                    )
                }
            }
            composable(
                route = Screen.EditTransition.route,
                arguments = listOf(navArgument("playlistId") {
                    type = NavType.StringType
                    nullable = true
                }),
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    EditTransitionScreen(navController = navController)
                }
            }
            composable(
                Screen.About.route,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    AboutScreen(
                        navController = navController,
                        viewModel = playerViewModel,
                        onNavigationIconClick = dropUnlessResumed { navController.popBackStackSafely() }
                    )
                }
            }
            composable(
                Screen.OpenSourceLicenses.route,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    OpenSourceLicensesScreen(
                        onBackClick = dropUnlessResumed { navController.popBackStackSafely() },
                    )
                }
            }
            composable(
                Screen.ArtistSettings.route,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    ArtistSettingsScreen(navController = navController)
                }
            }
            composable(
                Screen.DelimiterConfig.route,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    DelimiterConfigScreen(navController = navController)
                }
            }
            composable(
                Screen.WordDelimiterConfig.route,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    WordDelimiterConfigScreen(navController = navController)
                }
            }
            composable(
                Screen.Equalizer.route,
                enterTransition = mainRootEnter,
                exitTransition = mainRootExit,
                popEnterTransition = mainRootPopEnter,
                popExitTransition = mainRootPopExit,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this) {
                    EqualizerScreen(
                        navController = navController,
                        playerViewModel = playerViewModel
                    )
                }
            }
            composable(
                Screen.OfflineModelHub.route,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    com.theveloper.pixelplay.presentation.screens.OfflineModelHubScreen(
                        navController = navController
                    )
                }
            }
            composable(
                Screen.GoogleSync.route,
            ) {
                ScreenWrapper(navController = navController, playerViewModel = playerViewModel, animatedVisibilityScope = this, wrapInTabletFloatingPane = true) {
                    com.theveloper.pixelplay.presentation.screens.AccountsScreen(
                        onBackClick = dropUnlessResumed { navController.popBackStackSafely() }
                    )
                }
            }
        }
        } // CompositionLocalProvider
    }
}

private fun String.toRoute(): String = when (this) {
    LaunchTab.SEARCH -> Screen.Search.route
    LaunchTab.LIBRARY -> Screen.Library.route
    else -> Screen.Home.route
}

@Composable
private fun MissingRouteArgumentFallback(
    message: String,
    onBackClick: () -> Unit
) {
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
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            FilledTonalButton(onClick = onBackClick) {
                Text(stringResource(R.string.common_back))
            }
        }
    }
}

/**
 * M3 "Top level" transition pattern: switching between navigation bar / rail destinations is a
 * fade through, never a lateral slide (a slide implies the destinations can be swiped, which
 * conflicts with carousels and swipeable list items). Applies to both navigate and pop, so a
 * predictive back gesture between two top-level destinations scrubs the same fade through.
 */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTopLevelSwitch(
    useNavigationRail: Boolean
): Boolean {
    val fromRoute = initialState.destination.route
    val toRoute = targetState.destination.route
    return fromRoute != toRoute &&
        isMainRootRoute(fromRoute, useNavigationRail) &&
        isMainRootRoute(toRoute, useNavigationRail)
}

/** From a pushed screen straight to a top-level destination. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.isJumpToTopLevel(
    useNavigationRail: Boolean
): Boolean =
    !isMainRootRoute(initialState.destination.route, useNavigationRail) &&
        isMainRootRoute(targetState.destination.route, useNavigationRail)

/**
 * The user moves to another section: between two top-level destinations, or by a tap on the navigation
 * bar or rail while a detail screen is open on either side. A jump that is a pop without such a tap is
 * a real "back" and keeps the backward slide.
 */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTopLevelChange(
    useNavigationRail: Boolean,
    isPop: Boolean
): Boolean =
    isTopLevelSwitch(useNavigationRail) ||
        isLeavingByTopLevelTap(initialState.id) ||
        (!isPop && isJumpToTopLevel(useNavigationRail))

/**
 * True while the finger drives the predictive back gesture. NavHost asks for the transition before it
 * pops the entry then; with a back button the entry is already gone from the back stack.
 */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.isBackGesture(
    navController: NavHostController
): Boolean = navController.currentBackStackEntry?.id == initialState.id

private fun AnimatedContentTransitionScope<NavBackStackEntry>.backwardEnter(
    navController: NavHostController
): EnterTransition = if (isBackGesture(navController)) backGestureEnter() else aospSharedAxisPopEnter()

private fun AnimatedContentTransitionScope<NavBackStackEntry>.backwardExit(
    navController: NavHostController
): ExitTransition = if (isBackGesture(navController)) backGestureExit() else aospSharedAxisPopExit()
