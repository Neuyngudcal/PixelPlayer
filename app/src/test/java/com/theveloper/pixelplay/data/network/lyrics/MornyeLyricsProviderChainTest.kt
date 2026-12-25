package com.theveloper.pixelplay.data.network.lyrics

// Legacy: the provider chain reads its answers with Gson.
import com.google.gson.JsonParser
import com.theveloper.pixelplay.data.model.Lyrics
import com.theveloper.pixelplay.data.model.SyncedLine
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MornyeLyricsProviderChainTest {

    private val chain = MornyeLyricsProviderChain(OkHttpClient())

    private fun matches(metadata: String?) = chain.isLyricsPlusMatch(
        metadata = metadata?.let { JsonParser.parseString(it).asJsonObject },
        title = "superstar",
        artist = "jjean",
        durationSec = 198.564
    )

    @Test
    fun `same song is accepted`() {
        assertTrue(matches("""{"title":"Superstar","artist":"jjean","totalDuration":"3:18.500"}"""))
    }

    @Test
    fun `same title by another artist is rejected`() {
        assertFalse(matches("""{"title":"Superstar","artist":"Someone Else","totalDuration":"3:18.500"}"""))
    }

    @Test
    fun `recording of another length is rejected`() {
        assertFalse(matches("""{"title":"Superstar","artist":"jjean","totalDuration":"03:58.467"}"""))
    }

    @Test
    fun `answer that does not name its song is rejected`() {
        assertFalse(matches(null))
        assertFalse(matches("""{"source":"QQ Music"}"""))
        assertFalse(matches("""{"title":"Superstar","totalDuration":"3:18.500"}"""))
    }

    @Test
    fun `ttml of another length is rejected`() {
        assertTrue(chain.isTtmlLengthCompatible("""<tt><body dur="3:18.5"><div/></body></tt>""", 198.564))
        assertFalse(chain.isTtmlLengthCompatible("""<tt><body dur="238.467s"><div/></body></tt>""", 198.564))
        assertFalse(chain.isTtmlLengthCompatible("<tt><body><div/></body></tt>", 198.564))
    }

    private fun fits(
        found: Triple<String, String, Double>,
        requested: Triple<String, String, Double>
    ) = chain.scoreTrackCandidate(
        found.first, found.second, found.third,
        requested.first, requested.second, requested.third
    ) != null

    @Test
    fun `the same song under another spelling is accepted`() {
        assertTrue(fits(Triple("Song (feat. B)", "A, B", 200.4), Triple("Song", "A", 200.0)))
        assertTrue(fits(Triple("Song - Remastered 2011", "A Band", 201.0), Triple("Song", "A Band", 200.0)))
        assertTrue(fits(Triple("Mang Tiền Về Cho Mẹ", "Đen, Nguyên Thảo", 405.0), Triple("mang tien ve cho me", "Den", 406.0)))
        assertTrue(fits(Triple("Super Star", "The Band", 200.0), Triple("Superstar", "The Band", 200.0)))
        assertTrue(fits(Triple("Dynamite", "BTS (방탄소년단)", 199.0), Triple("Dynamite", "BTS", 199.0)))
        assertTrue(fits(Triple("起风了", "买辣椒也用券", 325.0), Triple("起风了", "买辣椒也用券", 325.0)))
    }

    @Test
    fun `a remix with other words is not the original`() {
        val remix = Triple("360 featuring robyn & yung lean", "Charli xcx, Robyn, Yung Lean", 129.8)

        assertFalse(fits(Triple("360", "Charli xcx", 133.8), remix))
        assertTrue(fits(Triple("360 featuring robyn & yung lean", "Charli xcx", 129.8), remix))
    }

    @Test
    fun `a common word in the artist name is not a match`() {
        assertFalse(fits(Triple("House Party", "House Party Band", 196.0), Triple("House Party", "Snail's House", 196.0)))
        assertFalse(fits(Triple("Hello", "The Killers", 200.0), Triple("Hello", "The Beatles", 200.0)))
        assertFalse(fits(Triple("Hello", "Heart", 200.0), Triple("Hello", "Art", 200.0)))
    }

    @Test
    fun `a title that only contains the requested one is rejected`() {
        assertFalse(fits(Triple("Superstar of the Night", "jjean", 198.0), Triple("superstar", "jjean", 198.0)))
        assertFalse(fits(Triple("Legendary (feat. JJean)", "모네토", 169.8), Triple("jjean", "jjean", 169.8)))
    }

    @Test
    fun `without a known length only the same title and artist is accepted`() {
        assertTrue(fits(Triple("Hello", "Adele", 0.0), Triple("Hello", "Adele", 295.0)))
        assertFalse(fits(Triple("Hello", "Adele Tribute", 0.0), Triple("Hello", "Adele", 295.0)))
    }

    @Test
    fun `without an artist the length must be nearly the same`() {
        assertTrue(fits(Triple("Hello", "Adele", 295.0), Triple("Hello", "", 296.0)))
        assertFalse(fits(Triple("Hello", "Adele", 295.0), Triple("Hello", "", 300.0)))
    }

    @Test
    fun `lyrics that go on after the song are rejected`() {
        val lyrics = Lyrics(synced = listOf(SyncedLine(1_000, "a"), SyncedLine(205_000, "b")))

        assertTrue(chain.endsWithinSong(lyrics, 204.0))
        assertFalse(chain.endsWithinSong(lyrics, 198.0))
    }
}
