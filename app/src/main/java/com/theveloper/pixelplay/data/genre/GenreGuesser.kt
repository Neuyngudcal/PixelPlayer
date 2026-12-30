package com.theveloper.pixelplay.data.genre

/**
 * Guesses the genre of songs whose tag is missing, from the other songs of the same artist.
 *
 * It stays silent when in doubt: an artist with few tagged songs, or with songs spread over
 * several genres, gives no guess. The file and the database are never changed.
 */
internal class GenreGuesser(taggedSongs: Sequence<Pair<String, ResolvedGenre>>) {

    private val genreByArtist: Map<String, GenreTile>

    init {
        val songCounts = HashMap<String, Int>()
        val tileCounts = HashMap<String, HashMap<GenreTile, Int>>()
        taggedSongs.forEach { (artistName, genre) ->
            if (genre.isUnknown) return@forEach
            artistKeys(artistName).forEach { artist ->
                songCounts.merge(artist, 1, Int::plus)
                val tiles = tileCounts.getOrPut(artist) { HashMap() }
                genre.tiles.forEach { tiles.merge(it, 1, Int::plus) }
            }
        }
        genreByArtist = buildMap {
            tileCounts.forEach { (artist, tiles) ->
                val songCount = songCounts.getValue(artist)
                if (songCount < MIN_TAGGED_SONGS) return@forEach
                val (tile, count) = tiles.entries
                    .sortedWith(compareByDescending<Map.Entry<GenreTile, Int>> { it.value }.thenBy { it.key.id })
                    .first()
                if (count >= songCount * MIN_SHARE) put(artist, tile)
            }
        }
    }

    fun guess(artistName: String): GenreTile? =
        artistKeys(artistName).firstNotNullOfOrNull { genreByArtist[it] }

    companion object {
        private const val MIN_TAGGED_SONGS = 3
        private const val MIN_SHARE = 0.6
        private val ARTIST_SEPARATOR = Regex("""\s*[,;/&]\s*|\s+(?:feat\.?|ft\.?|featuring|x|vs\.?)\s+""", RegexOption.IGNORE_CASE)
        private val NOT_AN_ARTIST = setOf(
            "", "unknown", "unknownartist", "variousartists", "various", "va", "nhieucasi", "nhieunghesi", "soundtrack", "karaoke"
        )

        /** The full credit first ("Tyler, The Creator"), then its lead artist ("A feat. B"). */
        private fun artistKeys(artistName: String): List<String> =
            listOf(artistName, artistName.split(ARTIST_SEPARATOR, limit = 2).first())
                .map(::genreKey)
                .distinct()
                .filter { it !in NOT_AN_ARTIST }
    }
}
