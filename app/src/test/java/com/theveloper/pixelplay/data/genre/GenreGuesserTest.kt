package com.theveloper.pixelplay.data.genre

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class GenreGuesserTest {

    private fun guesser(vararg songs: Pair<String, String?>) =
        GenreGuesser(songs.asSequence().map { (artist, tag) -> artist to GenreClassifier.Default.resolve(tag) })

    @Test
    fun `guesses from an artist who mostly plays one genre`() {
        val guesser = guesser("Ana" to "EDM", "Ana" to "House", "ana" to "Pop, Dance", "Ana" to null)
        assertThat(guesser.guess("Ana")?.id).isEqualTo("electronic")
        assertThat(guesser.guess("ANA feat. Bob")?.id).isEqualTo("electronic")
    }

    @Test
    fun `stays silent when there are too few songs or no clear genre`() {
        assertThat(guesser("Ana" to "Pop", "Ana" to "Pop").guess("Ana")).isNull()
        assertThat(guesser("Ana" to "Pop", "Ana" to "Rock", "Ana" to "Jazz").guess("Ana")).isNull()
        assertThat(guesser().guess("Ana")).isNull()
    }

    @Test
    fun `never guesses from a name that is not an artist`() {
        listOf("Various Artists", "Unknown Artist", "<unknown>", "Nhiều ca sĩ", "").forEach { name ->
            assertThat(guesser(name to "Pop", name to "Pop", name to "Pop").guess(name)).isNull()
        }
    }

    @Test
    fun `a comma inside an artist name does not hide the artist`() {
        val songs = Array(3) { "Tyler, The Creator" to "Hip Hop" }
        assertThat(guesser(*songs).guess("Tyler, The Creator")?.id).isEqualTo("hiphop")
    }
}
