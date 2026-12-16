package com.theveloper.pixelplay.presentation

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class WearNavigationTest {

    @Test
    fun encodeRouteArg_preservesSpacesAsPercent20AndEscapesSpecialCharacters() {
        assertThat(WearScreens.encodeRouteArg("100% Hits + More / Live?x=1#2"))
            .isEqualTo("100%25%20Hits%20%2B%20More%20%2F%20Live%3Fx%3D1%232")
    }

    @Test
    fun songListRoute_encodesContextIdAndTitleWithoutBreakingPathSegments() {
        val route = WearScreens.songListRoute(
            browseType = "album_songs",
            contextId = "album/1+2%3",
            title = "100% Acoustic + Live",
        )

        val segments = route.split("/")
        assertThat(segments).hasSize(4)
        assertThat(segments[0]).isEqualTo("song_list")
        assertThat(segments[1]).isEqualTo("album_songs")
        assertThat(segments[2]).isEqualTo("album%2F1%2B2%253")
        assertThat(segments[3]).isEqualTo("100%25%20Acoustic%20%2B%20Live")
        assertThat(segments[3]).doesNotContain("+")
    }

    @Test
    fun libraryListRoute_encodesTitleWithPercentAndPlus() {
        val route = WearScreens.libraryListRoute(
            browseType = "playlists",
            title = "50% + 50%",
        )

        val segments = route.split("/")
        assertThat(segments).hasSize(3)
        assertThat(segments[0]).isEqualTo("library_list")
        assertThat(segments[1]).isEqualTo("playlists")
        assertThat(segments[2]).isEqualTo("50%25%20%2B%2050%25")
    }

    @Test
    fun routes_guardEmptyAndBlankArgumentsAgainstEmptyPathSegments() {
        val emptySongRoute = WearScreens.songListRoute(
            browseType = "",
            contextId = "",
            title = "",
        )
        val songSegments = emptySongRoute.split("/")
        assertThat(songSegments).hasSize(4)
        assertThat(songSegments).doesNotContain("")
        assertThat(songSegments[1]).isEqualTo("all_songs")
        assertThat(songSegments[2]).isEqualTo("none")
        assertThat(songSegments[3]).isEqualTo("%20")

        val emptyLibraryRoute = WearScreens.libraryListRoute(
            browseType = "   ",
            title = "   ",
        )
        val librarySegments = emptyLibraryRoute.split("/")
        assertThat(librarySegments).hasSize(3)
        assertThat(librarySegments).doesNotContain("")
        assertThat(librarySegments[1]).isEqualTo("albums")
        assertThat(librarySegments[2]).isEqualTo("%20")
    }
}
