package com.theveloper.pixelplay.presentation.navigation

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import java.net.URLDecoder

class ScreenRouteEncodingTest {

    private fun simulateNavigationSingleDecode(route: String): String {
        val encodedArg = route.substringAfter("genre_detail/")
        // Navigation Compose uses Uri.decode() which decodes %XX without converting '+' to space.
        return URLDecoder.decode(encodedArg.replace("+", "%2B"), "UTF-8")
    }

    @Test
    fun `GenreDetail createRoute preserves spaces, plus, percent, and slash through single decode`() {
        val rawGenres = listOf(
            "Hip Hop",
            "R&B+Soul",
            "100% Hits",
            "Pop/Rock",
            "Drum & Bass"
        )

        rawGenres.forEach { rawGenre ->
            val route = Screen.GenreDetail.createRoute(rawGenre)
            assertThat(route).startsWith("genre_detail/")
            assertThat(route.substringAfter("genre_detail/")).doesNotContain("+")
            assertThat(simulateNavigationSingleDecode(route)).isEqualTo(rawGenre)
        }
    }

    @Test
    fun `Experimental and NavBarCrRad routes match expected constants`() {
        assertThat(Screen.Experimental.route).isEqualTo("experimental_settings")
        assertThat(Screen.NavBarCrRad.route).isEqualTo("nav_bar_corner_radius")
    }
}
