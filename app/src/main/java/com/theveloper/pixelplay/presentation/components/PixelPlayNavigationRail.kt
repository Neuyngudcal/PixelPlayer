package com.theveloper.pixelplay.presentation.components

import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.presentation.components.scoped.AnimatedNavigationItem
import com.theveloper.pixelplay.presentation.components.scoped.NavIcon
import com.theveloper.pixelplay.presentation.navigation.Screen
import com.theveloper.pixelplay.presentation.navigation.navigateToTopLevelSafely
import com.theveloper.pixelplay.presentation.navigation.popBackStackSafely
import com.theveloper.pixelplay.ui.theme.LocalSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val NavigationRailWidth: Dp = 80.dp

enum class PixelPlayRailDestination(val rootRoute: String) {
    HOME(Screen.Home.route),
    SEARCH(Screen.Search.route),
    LIBRARY(Screen.Library.route),
    EQUALIZER(Screen.Equalizer.route),
    SETTINGS(Screen.Settings.route)
}

fun resolveSelectedRailDestination(currentRoute: String?): PixelPlayRailDestination {
    if (currentRoute == null) return PixelPlayRailDestination.HOME
    val editTransitionBase = Screen.EditTransition.route.substringBefore("?")
    return when {
        currentRoute == Screen.Search.route ||
            currentRoute.startsWith(Screen.GenreDetail.route.substringBefore("{")) -> {
            PixelPlayRailDestination.SEARCH
        }
        currentRoute == Screen.Library.route ||
            currentRoute.startsWith(Screen.AlbumDetail.route.substringBefore("{")) ||
            currentRoute.startsWith(Screen.ArtistDetail.route.substringBefore("{")) ||
            currentRoute.startsWith(Screen.PlaylistDetail.route.substringBefore("{")) ||
            currentRoute == editTransitionBase ||
            currentRoute.startsWith("$editTransitionBase?") -> {
            PixelPlayRailDestination.LIBRARY
        }
        currentRoute == Screen.Equalizer.route -> {
            PixelPlayRailDestination.EQUALIZER
        }
        currentRoute == Screen.Settings.route ||
            currentRoute.startsWith(Screen.SettingsCategory.route.substringBefore("{")) ||
            currentRoute == Screen.About.route ||
            currentRoute == Screen.PaletteStyle.route ||
            currentRoute == Screen.ArtistSettings.route ||
            currentRoute == Screen.DelimiterConfig.route ||
            currentRoute == Screen.WordDelimiterConfig.route ||
            currentRoute == Screen.NavBarCrRad.route ||
            currentRoute == Screen.OpenSourceLicenses.route ||
            currentRoute == Screen.DeviceCapabilities.route ||
            currentRoute == Screen.Experimental.route ||
            currentRoute == Screen.OfflineModelHub.route ||
            currentRoute == Screen.EasterEgg.route -> {
            PixelPlayRailDestination.SETTINGS
        }
        else -> PixelPlayRailDestination.HOME
    }
}

@Immutable
private data class RailItemSpec(
    val destination: PixelPlayRailDestination,
    @StringRes val labelRes: Int,
    val icon: NavIcon
)

private val RailItems = listOf(
    RailItemSpec(PixelPlayRailDestination.HOME, R.string.nav_bar_home, NavIcon.HOME),
    RailItemSpec(PixelPlayRailDestination.SEARCH, R.string.nav_bar_search, NavIcon.SEARCH),
    RailItemSpec(PixelPlayRailDestination.LIBRARY, R.string.nav_bar_library, NavIcon.LIBRARY),
    RailItemSpec(
        PixelPlayRailDestination.EQUALIZER,
        R.string.settings_category_equalizer_title,
        NavIcon.EQUALIZER
    ),
    RailItemSpec(PixelPlayRailDestination.SETTINGS, R.string.common_settings, NavIcon.SETTINGS)
)

/**
 * Navigation rail for tablets (Medium+ >= 600dp). Always narrow, with its destinations in the middle
 * of its height; they scroll when the window is too short for them.
 */
@Composable
fun PixelPlayNavigationRail(
    navController: NavHostController,
    currentRoute: String?,
    onSearchDoubleTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    val scope = rememberCoroutineScope()
    val selectedDestination = remember(currentRoute) { resolveSelectedRailDestination(currentRoute) }
    var lastSearchTapTimestamp by remember { mutableLongStateOf(0L) }

    fun onDestinationClick(destination: PixelPlayRailDestination) {
        if (currentRoute == null) return
        val targetRoute = destination.rootRoute
        val isAtRoot = currentRoute == targetRoute

        if (destination == PixelPlayRailDestination.SEARCH) {
            val now = SystemClock.elapsedRealtime()
            val isDoubleTap = now - lastSearchTapTimestamp <= 350L
            lastSearchTapTimestamp = now

            if (!isAtRoot) {
                val popped = if (selectedDestination == PixelPlayRailDestination.SEARCH) {
                    navController.popBackStackSafely(targetRoute, inclusive = false)
                } else {
                    false
                }
                val movedToSearch = popped || navController.navigateToTopLevelSafely(targetRoute)
                if (!movedToSearch) {
                    lastSearchTapTimestamp = 0L
                    return
                }
            }
            if (isDoubleTap) {
                lastSearchTapTimestamp = 0L
                if (isAtRoot) {
                    onSearchDoubleTap()
                } else {
                    scope.launch {
                        delay(160L)
                        onSearchDoubleTap()
                    }
                }
            }
            return
        }

        lastSearchTapTimestamp = 0L
        if (isAtRoot) return

        // If user is inside a child route of the same section (e.g. AlbumDetail inside Library),
        // pop back to that section's root cleanly when possible.
        if (selectedDestination == destination) {
            val popped = navController.popBackStackSafely(targetRoute, inclusive = false)
            if (popped) return
        }
        navController.navigateToTopLevelSafely(targetRoute)
    }

    Surface(
        modifier = modifier
            .width(NavigationRailWidth)
            .fillMaxHeight(),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Vertical + WindowInsetsSides.Start
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                RailItems.forEach { item ->
                    AnimatedNavigationItem(
                        icon = item.icon,
                        label = stringResource(item.labelRes),
                        selected = selectedDestination == item.destination,
                        onClick = { onDestinationClick(item.destination) },
                        labelMaxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                    )
                }
            }
        }
    }
}
