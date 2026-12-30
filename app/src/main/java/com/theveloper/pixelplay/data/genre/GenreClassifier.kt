package com.theveloper.pixelplay.data.genre

import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** One genre card: a group of [GenreCatalog], or a tag the catalog does not know. */
data class GenreTile(val id: String, val name: String)

/** A finer genre inside a tile, such as House inside Dance & Electronic. */
data class Subgenre(val id: String, val name: String)

/**
 * What a genre tag means.
 *
 * @property tiles the cards the song belongs to, in the order of the tag. Empty when the tag says
 * nothing about the music.
 * @property subgenres the finer genres named by the tag, by tile id.
 */
data class ResolvedGenre(
    val tiles: List<GenreTile>,
    val subgenres: Map<String, List<Subgenre>>
) {
    val isUnknown: Boolean get() = tiles.isEmpty()
    val primary: GenreTile? get() = tiles.firstOrNull()

    fun belongsTo(tileId: String): Boolean = tiles.any { it.id == tileId }

    companion object {
        val Unknown = ResolvedGenre(emptyList(), emptyMap())
    }
}

/**
 * Turns the free text of a genre tag into genre cards. Every screen must go through this class, so
 * that a song counts for the same genre everywhere.
 *
 * @param customGenres genres the user created. They keep a card of their own, even when the catalog
 * would file the name under a larger group.
 */
class GenreClassifier(customGenres: Collection<String> = emptyList()) {

    private val customTiles: Map<String, GenreTile> = customGenres
        .map { it.trim() }
        .sorted()
        .mapNotNull { name ->
            val key = genreKey(name)
            if (key.isEmpty() || key in groupNameKeys || key in placeholderKeys) null else key to GenreTile(key, name)
        }
        .distinctBy { it.first }
        .toMap()

    private val cache = ConcurrentHashMap<String, ResolvedGenre>()

    fun resolve(rawTag: String?): ResolvedGenre {
        if (rawTag.isNullOrBlank()) return ResolvedGenre.Unknown
        cache[rawTag]?.let { return it }
        // Tags are few and repeat a lot. The limit only guards against files with junk tags.
        if (cache.size >= MAX_CACHED_TAGS) cache.clear()
        return parse(rawTag).also { cache[rawTag] = it }
    }

    /**
     * Finds the card for a value that may be a card id, a card name or a whole tag.
     * Null means the songs without a genre.
     */
    fun tileFor(idNameOrTag: String): GenreTile? =
        groupTiles[idNameOrTag.trim().lowercase(Locale.ROOT)]
            ?: customTiles[genreKey(idNameOrTag)]
            ?: resolve(idNameOrTag).primary

    private fun parse(rawTag: String): ResolvedGenre {
        val strong = mutableListOf<Match>()
        val weak = mutableListOf<Match>()
        val loose = mutableListOf<List<String>>()

        var rest: String = rawTag
        looseLabels.forEach { label ->
            if (label.text.contains(',') && rest.contains(label.text, ignoreCase = true)) {
                loose += label.groupIds
                rest = rest.replace(label.text, ",", ignoreCase = true)
            }
        }

        splitLabels(rest).forEach { label ->
            val key = genreKey(label)
            val looseGroups = looseLabels.firstOrNull { it.key == key }?.groupIds
            when {
                key in customTiles -> strong += Match(customTiles.getValue(key), null)
                looseGroups != null -> loose += looseGroups
                key in weakAliases -> weak += Match(groupTile(weakAliases.getValue(key)), null)
                else -> strong += matchLabel(label, key)
            }
        }

        loose.forEach { groupIds ->
            val settled = strong.any { it.tile.id in groupIds }
            if (!settled) groupIds.forEach { strong += Match(groupTile(it), null) }
        }

        val matches = when {
            strong.isNotEmpty() -> strong
            // A country says more than "World".
            else -> weak.filter { it.tile.id != GenreCatalog.WORLD }.ifEmpty { weak }
        }
        if (matches.isEmpty()) return ResolvedGenre.Unknown

        return ResolvedGenre(
            tiles = matches.map { it.tile }.distinctBy { it.id },
            subgenres = matches
                .mapNotNull { match -> match.subgenre?.let { match.tile.id to it } }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, subgenres) -> subgenres.distinctBy { it.id } }
        )
    }

    /** Resolves one label. An unknown label keeps its own card, so no song disappears. */
    private fun matchLabel(label: String, key: String): List<Match> {
        knownMatches(label)?.let { return it }

        // "Techno/House" and "Jazz & Blues" name two genres; "AC/DC" and "Salt & Pepper" do not.
        val slashParts = label.split('/', '\\').map { it.trim() }.filter { it.isNotEmpty() }
        if (slashParts.size > 1) {
            val known = slashParts.mapNotNull(::knownMatches).flatten()
            if (known.isNotEmpty()) return known
        }
        val andParts = label.split(AND_SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }
        if (andParts.size > 1) {
            val known = andParts.map(::knownMatches)
            if (known.all { it != null }) return known.filterNotNull().flatten()
        }

        headWordGroup(label)?.let { groupId ->
            return listOf(Match(groupTile(groupId), Subgenre(key, label)))
        }
        return listOf(Match(GenreTile(key, label), null))
    }

    private fun knownMatches(label: String): List<Match>? {
        val withoutNote = label.replace(PARENTHESES, " ").trim()
        return sequenceOf(label, withoutNote)
            .map(::genreKey)
            .filter { it.isNotEmpty() }
            .distinct()
            .firstNotNullOfOrNull { key -> customTiles[key]?.let { listOf(Match(it, null)) } ?: aliases[key] }
    }

    private fun headWordGroup(label: String): String? {
        val words = label.split(WORD_SEPARATOR).map(::genreKey).filter { it.isNotEmpty() }
        if (words.size !in 2..MAX_HEAD_WORD_LABEL_WORDS) return null
        val head = if (words.first() in MUSIC_WORDS) words.drop(1) else words
        return GenreCatalog.headWords[head.takeLast(2).joinToString("")]
            ?: GenreCatalog.headWords[head.last()]
            ?: GenreCatalog.headWords[head.take(2).joinToString("")]
            ?: GenreCatalog.headWords[head.first()]
    }

    internal data class Match(val tile: GenreTile, val subgenre: Subgenre?)

    private class LooseLabel(val text: String, val key: String, val groupIds: List<String>)

    companion object {
        private const val MAX_CACHED_TAGS = 4_000
        private const val MAX_HEAD_WORD_LABEL_WORDS = 4
        private val MUSIC_WORDS = setOf("nhac", "musica", "musique", "music")
        private val PARENTHESES = Regex("""[(\[][^)\]]*[)\]]""")
        private val WORD_SEPARATOR = Regex("""[\s\-_/]+""")
        private val AND_SEPARATOR = Regex("""\s+(?:&|\+|and|y|und|et|và)\s+|\s*&\s*""", RegexOption.IGNORE_CASE)
        private val LABEL_SEPARATOR = Regex("[,;|\\u0000\\r\\n\\t•·>、，；｜､]+")
        private val ID3_REFERENCE = Regex("""\((\d{1,3}|RX|CR)\)""")
        private val WEB_ADDRESS = Regex(
            """(?:https?://|www\.)|(?:^|\s|\w)\.(?:com|net|org|vn|info|me|co|mobi|biz|ru|tv|cc|xyz)(?:\W|$)""",
            RegexOption.IGNORE_CASE
        )

        private fun entries(list: String): List<String> =
            list.split(',').map { it.trim() }.filter { it.isNotEmpty() }

        private val placeholderKeys: Set<String> = entries(GenreCatalog.PLACEHOLDERS).map(::genreKey).toSet()

        private val groupTiles: Map<String, GenreTile> =
            GenreCatalog.groups.associate { it.id to GenreTile(it.id, it.name) }

        private val groupNameKeys: Set<String> =
            GenreCatalog.groups.flatMap { listOf(it.id, genreKey(it.name)) }.toSet()

        private fun groupTile(id: String): GenreTile = groupTiles.getValue(id)

        private val looseLabels: List<LooseLabel> =
            GenreCatalog.looseLabels.map { (text, groupIds) -> LooseLabel(text, genreKey(text), groupIds) }

        private val weakAliases: Map<String, String> = buildMap {
            GenreCatalog.groups.forEach { group ->
                entries(group.weak).forEach { put(genreKey(it), group.id) }
            }
        }

        private val aliases: Map<String, List<Match>> = buildMap<String, MutableList<Match>> {
            fun add(spelling: String, match: Match) {
                val matches = getOrPut(genreKey(spelling)) { mutableListOf() }
                if (matches.none { it.tile.id == match.tile.id }) matches += match
            }
            GenreCatalog.groups.forEach { group ->
                val tile = groupTile(group.id)
                (entries(group.core) + group.id + group.name).forEach { add(it, Match(tile, null)) }
            }
            GenreCatalog.groups.forEach { group ->
                val tile = groupTile(group.id)
                group.subgenres.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
                    val name = line.substringBefore('=').trim()
                    val match = Match(tile, Subgenre(genreKey(name), name))
                    (entries(line.substringAfter('=', "")) + name).forEach { add(it, match) }
                }
            }
        }

        /** Splits a tag into labels and drops the ones that say nothing about the music. */
        internal fun splitLabels(rawTag: String): List<String> =
            rawTag.split(LABEL_SEPARATOR)
                .flatMap(::expandId3References)
                .map { it.trim().replace(WHITESPACE, " ") }
                .filter { label ->
                    val key = genreKey(label)
                    key.isNotEmpty() && key !in placeholderKeys && !WEB_ADDRESS.containsMatchIn(label)
                }

        /** "(17)" and "17" are Rock in ID3v1, and "(17)Indie Rock" refines it. */
        private fun expandId3References(label: String): List<String> {
            val text = label.trim()
            text.toIntOrNull()?.let { return listOf(GenreCatalog.id3v1.getOrNull(it) ?: text) }
            if (!text.startsWith("(")) return listOf(text)

            val names = mutableListOf<String>()
            var rest = text
            while (true) {
                val reference = ID3_REFERENCE.matchAt(rest, 0) ?: break
                reference.groupValues[1].toIntOrNull()?.let(GenreCatalog.id3v1::getOrNull)?.let(names::add)
                rest = rest.substring(reference.range.last + 1).trim()
            }
            return if (rest.isEmpty()) names else listOf(rest)
        }

        /** For callers that have no access to the user's own genres. Declared last: it uses the tables above. */
        val Default = GenreClassifier()
    }
}

private val WHITESPACE = Regex("""\s+""")
private val COMBINING_MARKS = Regex("[\\u0300-\\u036F]")
private val NOT_LETTER_OR_DIGIT = Regex("""[^\p{L}\p{N}\p{M}]+""")

/**
 * The form in which genre names are compared: no case, accents, spaces or punctuation.
 * Empty when the text has no letter or digit.
 */
internal fun genreKey(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFKD)
        .lowercase(Locale.ROOT)
        .replace(COMBINING_MARKS, "")
        .replace('đ', 'd')
        .replace("&", "and")
        .replace(NOT_LETTER_OR_DIGIT, "")
