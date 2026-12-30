package com.theveloper.pixelplay.data.genre

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import java.text.Normalizer
import org.junit.jupiter.api.Test

class GenreClassifierTest {

    private val classifier = GenreClassifier()

    private fun tiles(tag: String?, with: GenreClassifier = classifier) = with.resolve(tag).tiles.map { it.id }

    private fun assertTiles(vararg expected: Pair<String?, List<String>>) {
        expected.forEach { (tag, ids) ->
            assertWithMessage("tag <$tag>").that(tiles(tag)).containsExactlyElementsIn(ids).inOrder()
        }
    }

    @Test
    fun `spellings of one genre share a card`() {
        listOf("Rap/Hip Hop", "Hip-Hop/Rap", "hiphop", "HIP HOP", "Hip‐Hop", "Rap", "  hip  hop ").forEach {
            assertWithMessage(it).that(tiles(it)).containsExactly("hiphop")
        }
        listOf("Electro", "Electronic", "Edm", "Dance", "Techno/House").forEach {
            assertWithMessage(it).that(tiles(it)).containsExactly("electronic")
        }
        listOf("R&B", "RnB", "R'n'B", "R & B", "R&B/Soul", "Contemporary R&B").forEach {
            assertWithMessage(it).that(tiles(it)).containsExactly("rnb")
        }
    }

    @Test
    fun `every common separator splits a tag`() {
        listOf("Rock,Jazz", "Rock, Jazz", "Rock;Jazz", "Rock ; Jazz", "Rock/Jazz", "Rock|Jazz", "Rock\u0000Jazz", "Rock、Jazz", "Rock；Jazz", "Rock & Jazz")
            .forEach { assertWithMessage(it).that(tiles(it)).containsExactly("rock", "jazz").inOrder() }
    }

    @Test
    fun `a combined label gives way to a precise one in the same tag`() {
        assertTiles(
            "Pop/Rock; Pop" to listOf("pop"),
            "Pop/Rock; Rock" to listOf("rock"),
            "Pop/Rock" to listOf("pop", "rock"),
            "Folk, World, & Country" to listOf("folk", "world", "country"),
            "Folk, World, & Country, Bluegrass" to listOf("country")
        )
    }

    @Test
    fun `a country or region counts only when nothing else is known`() {
        assertTiles(
            "Asian Music, K-Pop" to listOf("kpop"),
            "World; Asia; Japanese music; J-Pop" to listOf("jpop"),
            "Asian Music" to listOf("world"),
            "World; Japanese music" to listOf("jpop"),
            "Việt Nam, Rap Việt" to listOf("hiphop"),
            "Việt Nam" to listOf("vpop"),
            "Âu Mỹ, Pop" to listOf("pop"),
            "Âu Mỹ" to listOf("usuk")
        )
    }

    @Test
    fun `accents and unicode forms do not matter`() {
        val composed = "Nhạc Trẻ"
        val decomposed = Normalizer.normalize(composed, Normalizer.Form.NFD)
        assertThat(decomposed).isNotEqualTo(composed)
        listOf(composed, decomposed, "nhac tre", "NHẠC TRẺ", "V-Pop").forEach {
            assertWithMessage(it).that(tiles(it)).containsExactly("vpop")
        }
        assertTiles(
            "Nhạc Trữ Tình" to listOf("trutinh"),
            "Cải Lương" to listOf("danca"),
            "Nhạc Đỏ" to listOf("nhacdo"),
            "ＪＰＯＰ" to listOf("jpop"),
            "ロック" to listOf("rock"),
            "힙합" to listOf("hiphop"),
            "Eletrônica" to listOf("electronic")
        )
    }

    @Test
    fun `old numeric tags are read as ID3v1 genres`() {
        assertThat(GenreCatalog.id3v1).hasSize(192)
        assertThat(GenreCatalog.id3v1[17]).isEqualTo("Rock")
        assertThat(GenreCatalog.id3v1[79]).isEqualTo("Hard Rock")
        assertThat(GenreCatalog.id3v1[191]).isEqualTo("Psybient")
        assertTiles(
            "17" to listOf("rock"),
            "(17)" to listOf("rock"),
            "(17)(8)" to listOf("rock", "jazz"),
            "(17)Jazz" to listOf("jazz"),
            "(12)" to emptyList(),
            "9999" to listOf("9999")
        )
    }

    @Test
    fun `tags without information count as no genre`() {
        listOf(null, "", "   ", "Unknown", "<unknown>", "Other", "N/A", "Music", "Khác", "Ringtone", "Alert Tone", "???", "♪", ",;/", "NhacCuaTui.Com", "https://example.net/a", "www.example.org")
            .forEach { assertWithMessage("<$it>").that(classifier.resolve(it).isUnknown).isTrue() }
        assertTiles("Other, Jazz" to listOf("jazz"), "Pop, www.example.org" to listOf("pop"))
    }

    @Test
    fun `an unlisted tag keeps its own card and is never dropped`() {
        val mix = classifier.resolve("My Gym Mix").tiles.single()
        assertThat(mix).isEqualTo(GenreTile("mygymmix", "My Gym Mix"))
        assertThat(tiles("my gym-mix")).containsExactly("mygymmix")
        // Names that only look like a list.
        assertThat(classifier.resolve("AC/DC").tiles.single().name).isEqualTo("AC/DC")
        assertThat(classifier.resolve("Salt & Pepper").tiles.single().name).isEqualTo("Salt & Pepper")
    }

    @Test
    fun `an unlisted subgenre joins its group by its main word`() {
        assertTiles(
            "Swedish Death Metal" to listOf("metal"),
            "Rock argentino" to listOf("rock"),
            "Nhạc Rock Việt" to listOf("rock"),
            "80s Pop" to listOf("pop"),
            "Rocket" to listOf("rocket"),
            "Popular" to listOf("popular")
        )
    }

    @Test
    fun `subgenres stay available inside the group`() {
        val resolved = classifier.resolve("Electro, Techno/House, Pop")
        assertThat(resolved.tiles.map { it.id }).containsExactly("electronic", "pop").inOrder()
        assertThat(resolved.subgenres.getValue("electronic").map { it.name }).containsExactly("Techno", "House")
        assertThat(resolved.subgenres).doesNotContainKey("pop")
    }

    @Test
    fun `a genre the user created keeps its card`() {
        val withHouse = GenreClassifier(listOf("House", " Chill ", "Rock", "Unknown", ""))
        assertThat(tiles("House", withHouse)).containsExactly("house")
        assertThat(tiles("Techno/House", withHouse)).containsExactly("electronic", "house").inOrder()
        assertThat(withHouse.tileFor("chill")).isEqualTo(GenreTile("chill", "Chill"))
        assertThat(tiles("Rock", withHouse)).containsExactly("rock")
        assertThat(withHouse.resolve("Unknown").isUnknown).isTrue()
    }

    @Test
    fun `every card can be found again by its id and by its name`() {
        GenreCatalog.groups.forEach { group ->
            assertWithMessage(group.id).that(classifier.tileFor(group.id)?.id).isEqualTo(group.id)
            assertWithMessage(group.name).that(classifier.tileFor(group.name)?.id).isEqualTo(group.id)
        }
        listOf("My Gym Mix", "AC/DC", "9999").forEach { tag ->
            val tile = classifier.resolve(tag).tiles.single()
            assertWithMessage(tag).that(classifier.tileFor(tile.id)?.id).isEqualTo(tile.id)
            assertWithMessage(tag).that(classifier.tileFor(tile.name)?.id).isEqualTo(tile.id)
        }
        assertThat(classifier.tileFor("unknown")).isNull()
    }

    @Test
    fun `the catalog has no conflicting entries`() {
        assertThat(GenreCatalog.groups.map { it.id }).containsNoDuplicates()
        assertThat(GenreCatalog.groups.map { genreKey(it.name) }).containsNoDuplicates()

        fun keys(list: String) = list.split(',').map { genreKey(it) }.filter { it.isNotEmpty() }
        val placeholders = keys(GenreCatalog.PLACEHOLDERS).toSet()
        val coreOwner = mutableMapOf<String, String>()
        GenreCatalog.groups.forEach { group ->
            keys(group.core).forEach { key ->
                assertWithMessage("$key in ${group.id}").that(coreOwner.put(key, group.id) ?: group.id).isEqualTo(group.id)
                assertWithMessage(key).that(placeholders).doesNotContain(key)
            }
        }
        GenreCatalog.groups.forEach { group ->
            keys(group.weak).forEach { assertWithMessage(it).that(coreOwner).doesNotContainKey(it) }
            group.subgenres.lines().filter { it.isNotBlank() }.forEach { line ->
                keys(line.replace('=', ',')).forEach {
                    assertWithMessage("$it in ${group.id}").that(coreOwner).doesNotContainKey(it)
                    assertWithMessage(it).that(placeholders).doesNotContain(it)
                }
            }
        }
        val ids = GenreCatalog.groups.map { it.id }.toSet()
        assertThat(ids).containsAtLeastElementsIn(GenreCatalog.headWords.values.toSet())
    }
}
