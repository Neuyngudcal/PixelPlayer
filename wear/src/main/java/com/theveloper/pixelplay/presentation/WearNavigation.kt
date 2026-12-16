package com.theveloper.pixelplay.presentation

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.theveloper.pixelplay.presentation.screens.BrowseScreen
import com.theveloper.pixelplay.presentation.screens.DownloadsScreen
import com.theveloper.pixelplay.presentation.screens.LibraryListScreen
import com.theveloper.pixelplay.presentation.screens.MoreScreen
import com.theveloper.pixelplay.presentation.screens.OutputScreen
import com.theveloper.pixelplay.presentation.screens.PlayerScreen
import com.theveloper.pixelplay.presentation.screens.QueueScreen
import com.theveloper.pixelplay.presentation.screens.SongListScreen
import com.theveloper.pixelplay.presentation.screens.TimerScreen
import com.theveloper.pixelplay.presentation.screens.VolumeScreen
import com.theveloper.pixelplay.presentation.viewmodel.WearPlayerViewModel
import java.net.URLEncoder

/**
 * Navigation host for the Wear OS app.
 * Routes:
 * - PLAYER: Main player controls (start destination)
 * - VOLUME: Volume control
 * - BROWSE: Library category picker
 * - LIBRARY_LIST: List of albums/artists/playlists
 * - SONG_LIST: Songs within a context (album/artist/playlist/favorites/all)
 */
object WearScreens {
    const val PLAYER = "player"
    const val VOLUME = "volume"
    const val OUTPUT = "output"
    const val MORE = "more"
    const val QUEUE = "queue"
    const val TIMER = "timer"
    const val BROWSE = "browse"
    const val DOWNLOADS = "downloads"
    const val LIBRARY_LIST = "library_list/{browseType}/{title}"
    const val SONG_LIST = "song_list/{browseType}/{contextId}/{title}"

    internal fun encodeRouteArg(value: String, fallback: String = "%20"): String =
        URLEncoder.encode(value, "UTF-8")
            .replace("+", "%20")
            .ifEmpty { fallback }

    fun libraryListRoute(browseType: String, title: String): String {
        val safeBrowseType = encodeRouteArg(browseType.ifBlank { "albums" })
        val safeTitle = encodeRouteArg(title.ifBlank { " " })
        return "library_list/$safeBrowseType/$safeTitle"
    }

    fun songListRoute(browseType: String, contextId: String, title: String): String {
        val safeBrowseType = encodeRouteArg(browseType.ifBlank { "all_songs" })
        val safeContextId = encodeRouteArg(contextId.ifBlank { "none" })
        val safeTitle = encodeRouteArg(title.ifBlank { " " })
        return "song_list/$safeBrowseType/$safeContextId/$safeTitle"
    }
}

@Composable
fun WearNavigation(
    playerViewModel: WearPlayerViewModel = hiltViewModel(),
) {
    val navController = rememberSwipeDismissableNavController()
    val navigateToBrowseCategory: (browseType: String, title: String) -> Unit = { browseType, title ->
        when (browseType) {
            "downloads" -> {
                navController.navigate(WearScreens.DOWNLOADS)
            }
            "favorites", "all_songs" -> {
                navController.navigate(
                    WearScreens.songListRoute(browseType, "none", title)
                )
            }
            else -> {
                navController.navigate(
                    WearScreens.libraryListRoute(browseType, title)
                )
            }
        }
    }

    SwipeDismissableNavHost(
        navController = navController,
        startDestination = WearScreens.PLAYER,
    ) {
        composable(WearScreens.PLAYER) {
            PlayerScreen(
                onBrowseCategoryClick = navigateToBrowseCategory,
                onVolumeClick = {
                    navController.navigate(WearScreens.VOLUME) {
                        launchSingleTop = true
                    }
                },
                onOutputClick = {
                    navController.navigate(WearScreens.OUTPUT) {
                        launchSingleTop = true
                    }
                },
                onMoreClick = {
                    navController.navigate(WearScreens.MORE) {
                        launchSingleTop = true
                    }
                },
                onQueueClick = {
                    navController.navigate(WearScreens.QUEUE) {
                        launchSingleTop = true
                    }
                },
                viewModel = playerViewModel,
            )
        }

        composable(WearScreens.VOLUME) {
            VolumeScreen(viewModel = playerViewModel)
        }

        composable(WearScreens.OUTPUT) {
            OutputScreen(viewModel = playerViewModel)
        }

        composable(WearScreens.MORE) {
            MoreScreen(
                onQueueClick = {
                    navController.navigate(WearScreens.QUEUE) {
                        launchSingleTop = true
                    }
                },
                onSettingsClick = {
                    navController.navigate(WearScreens.OUTPUT) {
                        launchSingleTop = true
                    }
                },
                playerViewModel = playerViewModel,
            )
        }

        composable(WearScreens.QUEUE) {
            QueueScreen(
                onTimerClick = {
                    navController.navigate(WearScreens.TIMER) {
                        launchSingleTop = true
                    }
                },
                viewModel = playerViewModel,
            )
        }

        composable(WearScreens.TIMER) {
            TimerScreen(viewModel = playerViewModel)
        }

        composable(WearScreens.DOWNLOADS) {
            DownloadsScreen(playerViewModel = playerViewModel)
        }

        composable(WearScreens.BROWSE) {
            BrowseScreen(
                onCategoryClick = navigateToBrowseCategory,
            )
        }

        composable(
            route = WearScreens.LIBRARY_LIST,
            arguments = listOf(
                navArgument("browseType") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            val browseType = backStackEntry.arguments?.getString("browseType") ?: ""
            val rawTitle = backStackEntry.arguments?.getString("title") ?: ""
            val title = if (rawTitle.isBlank()) "" else rawTitle
            LibraryListScreen(
                browseType = browseType,
                title = title,
                onItemClick = { item, subBrowseType, itemTitle ->
                    navController.navigate(
                        WearScreens.songListRoute(
                            browseType = subBrowseType,
                            contextId = item.id.ifBlank { "none" },
                            title = itemTitle.ifBlank { " " },
                        )
                    )
                },
            )
        }

        composable(
            route = WearScreens.SONG_LIST,
            arguments = listOf(
                navArgument("browseType") { type = NavType.StringType },
                navArgument("contextId") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            val browseType = backStackEntry.arguments?.getString("browseType") ?: ""
            val contextId = backStackEntry.arguments?.getString("contextId")?.takeIf { it.isNotBlank() }
            val rawTitle = backStackEntry.arguments?.getString("title") ?: ""
            val title = if (rawTitle.isBlank()) "" else rawTitle
            SongListScreen(
                browseType = browseType,
                contextId = contextId,
                title = title,
                playerViewModel = playerViewModel,
            )
        }
    }
}
