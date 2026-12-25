package com.theveloper.pixelplay.data.network.lyrics

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.theveloper.pixelplay.data.model.Lyrics
import com.theveloper.pixelplay.data.preferences.dataStore
import com.theveloper.pixelplay.data.preferences.safeData
import com.theveloper.pixelplay.utils.LyricsUtils
import com.theveloper.pixelplay.utils.TtmlLyricsParser
import java.io.IOException
import java.text.Normalizer
import java.util.Base64
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

enum class LyricsProviderType(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val websiteUri: String
) {
    ZARZ_LRC(
        id = "zarz_lrc",
        displayName = "Zarz-LRC",
        subtitle = "Apple Music v1 Syllable, Backing Vocals, Translation & Romaji",
        websiteUri = "https://api.zarz.moe"
    ),
    APPLE_MUSIC(
        id = "apple_music",
        displayName = "Apple Music",
        subtitle = "Word-by-word ELRC, Multi-singer & Supplements",
        websiteUri = "https://music.apple.com"
    ),
    LRCRED(
        id = "lrcred",
        displayName = "lrc.red",
        subtitle = "ISRC-verified Apple TTML word-synced lyrics",
        websiteUri = "https://lrc.red"
    ),
    LYRICSPLUS(
        id = "lyricsplus",
        displayName = "LyricsPlus",
        subtitle = "KPOE v2 Word-by-word & Backing Vocals",
        websiteUri = "https://lyricsplus.prjktla.my.id"
    ),
    BETTERLYRICS(
        id = "betterlyrics",
        displayName = "BetterLyrics",
        subtitle = "Cached Apple TTML word-synced lyrics",
        websiteUri = "https://lyrics-api.boidu.dev"
    ),
    LRCLIB(
        id = "lrclib",
        displayName = "LRCLIB",
        subtitle = "Community synced LRC database",
        websiteUri = "https://lrclib.net"
    ),
    NETEASE(
        id = "netease",
        displayName = "NetEase",
        subtitle = "Synced LRC + Translation & Romanization",
        websiteUri = "https://music.163.com"
    ),
    KUGOU(
        id = "kugou",
        displayName = "Kugou",
        subtitle = "Direct LRC & Karaoke lyrics",
        websiteUri = "https://www.kugou.com"
    ),
    QQMUSIC(
        id = "qqmusic",
        displayName = "QQ Music",
        subtitle = "Direct CJK & Asian music lyrics",
        websiteUri = "https://y.qq.com"
    );

    companion object {
        val DEFAULT_ORDER: List<LyricsProviderType> = listOf(
            ZARZ_LRC,
            APPLE_MUSIC,
            LRCRED,
            LYRICSPLUS,
            BETTERLYRICS,
            LRCLIB,
            NETEASE,
            KUGOU,
            QQMUSIC
        )

        fun fromId(id: String): LyricsProviderType? =
            entries.find { it.id.equals(id.trim(), ignoreCase = true) }
                ?: if (id.equals("mornye_lyrics", ignoreCase = true) || id.equals("spotiflac_lyrics", ignoreCase = true)) {
                    ZARZ_LRC
                } else {
                    null
                }

        fun resolveWebsiteUri(providerName: String?): String {
            if (providerName.isNullOrBlank()) return LRCLIB.websiteUri
            val normalized = providerName.trim()
            if (normalized.equals("AMLLDB", ignoreCase = true)) {
                return "https://github.com/Steve-xmh/amll-ttml-db"
            }
            return entries.find {
                it.displayName.equals(normalized, ignoreCase = true) ||
                    it.id.equals(normalized, ignoreCase = true)
            }?.websiteUri ?: LRCLIB.websiteUri
        }
    }
}

data class LyricsProviderConfig(
    val provider: LyricsProviderType,
    val enabled: Boolean
)

data class ProviderChainLyricsHit(
    val provider: LyricsProviderType,
    val rawLrc: String,
    val parsedLyrics: Lyrics
)

object LyricsProviderPreferences {
    private val KEY_PROVIDER_CHAIN = stringPreferencesKey("mornye_lyrics_provider_chain_v1")

    fun observeProviderConfigs(context: Context): Flow<List<LyricsProviderConfig>> {
        return context.dataStore.safeData.map { prefs ->
            decodeChain(prefs[KEY_PROVIDER_CHAIN])
        }
    }

    suspend fun getProviderConfigs(context: Context): List<LyricsProviderConfig> {
        return try {
            val raw = context.dataStore.safeData.first()[KEY_PROVIDER_CHAIN]
            decodeChain(raw)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            defaultConfigs()
        }
    }

    suspend fun saveProviderConfigs(context: Context, configs: List<LyricsProviderConfig>) {
        val safeConfigs = if (configs.none { it.enabled }) {
            configs.mapIndexed { index, item -> if (index == 0) item.copy(enabled = true) else item }
        } else {
            configs
        }
        val serialized = safeConfigs.joinToString(",") { "${it.provider.id}:${if (it.enabled) "1" else "0"}" }
        context.dataStore.edit { prefs ->
            prefs[KEY_PROVIDER_CHAIN] = serialized
        }
    }

    fun defaultConfigs(): List<LyricsProviderConfig> =
        LyricsProviderType.DEFAULT_ORDER.map { LyricsProviderConfig(it, enabled = true) }

    private fun decodeChain(raw: String?): List<LyricsProviderConfig> {
        if (raw.isNullOrBlank()) return defaultConfigs()
        val seen = mutableSetOf<LyricsProviderType>()
        val parsed = mutableListOf<LyricsProviderConfig>()
        raw.split(",").forEach { token ->
            val parts = token.split(":")
            val id = parts.getOrNull(0)?.trim().orEmpty()
            val enabled = parts.getOrNull(1)?.trim() != "0"
            val type = LyricsProviderType.fromId(id) ?: return@forEach
            if (seen.add(type)) {
                parsed += LyricsProviderConfig(type, enabled)
            }
        }
        LyricsProviderType.DEFAULT_ORDER.forEach { type ->
            if (seen.add(type)) {
                parsed += LyricsProviderConfig(type, enabled = true)
            }
        }
        if (parsed.none { it.enabled } && parsed.isNotEmpty()) {
            parsed[0] = parsed[0].copy(enabled = true)
        }
        return parsed
    }
}

/**
 * Port of Mornye's multi-provider lyrics engine (`BuiltinLyricsClient` + `LyricsService`):
 * - Supports Zarz-LRC (`api.zarz.moe`), Apple Music (`lyrics.paxsenix.org`), lrc.red, LyricsPlus (KPOE),
 *   BetterLyrics, LRCLIB, NetEase, Kugou, and QQ Music.
 * - Executes the user's reorderable chain with up to 3 concurrent workers and a 5-second priority
 *   grace window so higher-priority providers win without blocking fast fallbacks indefinitely.
 */
class MornyeLyricsProviderChain(
    private val baseOkHttpClient: OkHttpClient
) {
    companion object {
        private const val TAG = "MornyeLyricsChain"
        private const val BROWSER_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:128.0) Gecko/20100101 Firefox/128.0"
        private const val UNAVAILABLE_COOLDOWN_MS = 10 * 60 * 1000L // 10 minutes
        private const val PRIORITY_GRACE_MS = 5_000L // 5 seconds
        private const val APPLE_TOKEN_TTL_MS = 30 * 60 * 1000L // 30 minutes
        private const val MAX_DURATION_DIFF_SEC = 5.0
        private const val STRICT_DURATION_DIFF_SEC = 3.0
        private const val MAX_LYRICS_OVERHANG_MS = 3_000L

        private const val SAME_TITLE_SCORE = 70
        private const val SAME_BASE_TITLE_SCORE = 60
        private const val SIMILAR_TITLE_SCORE = 50
        private const val MIN_TITLE_COVERAGE = 0.75
        private const val SAME_ARTIST_SCORE = 30
        private const val SHARED_ARTIST_SCORE = 22
        private const val PARTIAL_ARTIST_SCORE = 15
        private const val UNKNOWN_ARTIST_SCORE = 10
        private val UNKNOWN_ARTIST_NAMES = setOf("", "unknown", "unknown artist", "various", "various artists")

        private val BRACKETED_TEXT_REGEX = Regex("""[\(\[\{][^\)\]\}]*[\)\]\}]""")
        private val COMBINING_MARK_REGEX = Regex("""\p{Mn}+""")
        private val APOSTROPHE_REGEX = Regex("""[\u2018\u2019'`]""")
        private val NON_WORD_REGEX = Regex("""[^\p{L}\p{N}]+""")
        private val ARTIST_SEPARATOR_REGEX = Regex(
            """[,;/&+、，]|\s(?:feat|ft|featuring|with|vs|x|and)\b\.?""",
            RegexOption.IGNORE_CASE
        )

        // " - Remastered 2011", " - Radio Edit", " feat. Someone": the same song under a longer name.
        private val TITLE_SUFFIX_REGEX = Regex(
            """\s(?:feat|ft|featuring)\b.*$|""" +
                """\s[\-–—]\s(?:\d{4}\s+)?(?:remaster(?:ed)?|live|acoustic|mono|stereo|single|radio|bonus)\b[^\-]*$|""" +
                """\s[\-–—]\s[^\-]*\b(?:remaster(?:ed)?|version|edit|mix|remix)(?:\s+\d{4})?\s*$""",
            RegexOption.IGNORE_CASE
        )

        private val APPLE_INDEX_SCRIPT_REGEX = Regex("""/assets/index[~.-][^"' <]+\.js""")
        private val APPLE_JWT_TOKEN_REGEX = Regex("""eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+""")
        private val TTML_BODY_DURATION_REGEX = Regex("""<body[^>]*\bdur="([^"]+)"""")
        private val ISRC_REGEX = Regex("""^[A-Z0-9]{12}$""")
        private val JSONP_WRAPPER_REGEX = Regex("""^\s*[a-zA-Z0-9_$.]+\s*\((.*)\)\s*;?\s*$""", RegexOption.DOT_MATCHES_ALL)
    }

    private val standardClient: OkHttpClient by lazy {
        baseOkHttpClient.newBuilder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val zarzClient: OkHttpClient by lazy {
        baseOkHttpClient.newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(65, TimeUnit.SECONDS)
            .build()
    }

    private val appleTokenMutex = Mutex()
    @Volatile
    private var cachedAppleToken: String? = null
    @Volatile
    private var cachedAppleTokenTimeMs: Long = 0L

    private val providerUnavailableUntil = ConcurrentHashMap<LyricsProviderType, Long>()

    private fun isProviderHealthy(provider: LyricsProviderType): Boolean {
        val until = providerUnavailableUntil[provider] ?: return true
        if (System.currentTimeMillis() >= until) {
            providerUnavailableUntil.remove(provider)
            return true
        }
        return false
    }

    private fun markProviderUnavailable(provider: LyricsProviderType) {
        providerUnavailableUntil[provider] = System.currentTimeMillis() + UNAVAILABLE_COOLDOWN_MS
    }

    /**
     * Searches the user's ordered provider chain using Mornye's bounded concurrency (max 3 workers)
     * + 5-second priority grace window.
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    suspend fun searchOrderedChain(
        context: Context,
        title: String,
        artist: String,
        durationMs: Long,
        candidatePairs: List<Pair<String, String>> = emptyList(),
        lrclibFetcher: suspend () -> Pair<Lyrics, String>?
    ): ProviderChainLyricsHit? = withContext(Dispatchers.IO) {
        val configs = LyricsProviderPreferences.getProviderConfigs(context)
        val enabledProviders = configs.filter { it.enabled }.map { it.provider }
        val healthyProviders = enabledProviders
            .filter { isProviderHealthy(it) }
            .ifEmpty { enabledProviders }
            .ifEmpty { listOf(LyricsProviderType.ZARZ_LRC, LyricsProviderType.LRCLIB) }

        val durationSec = if (durationMs > 0L) durationMs / 1000.0 else 0.0
        // A title alone fits many songs. Without an artist the user has to pick the lyrics.
        val searchablePairs = (listOf(title to artist) + candidatePairs)
            .filterNot { (_, candArtist) -> isUnknownArtist(candArtist) }
            .distinct()
        val (primaryTitle, primaryArtist) = searchablePairs.firstOrNull() ?: return@withContext null
        val semaphore = Semaphore(3)

        coroutineScope {
            // Launch tasks bounded by semaphore(3) in priority order
            val deferreds = healthyProviders.mapIndexed { index, provider ->
                async {
                    semaphore.withPermit {
                        runCatching {
                            fetchFromSingleProvider(
                                provider = provider,
                                title = primaryTitle,
                                artist = primaryArtist,
                                durationSec = durationSec,
                                candidatePairs = searchablePairs,
                                lrclibFetcher = lrclibFetcher
                            )
                        }.getOrNull()?.let { index to it }
                    }
                }
            }

            // Priority resolution with 5s grace window for earlier providers
            for (i in deferreds.indices) {
                val currentDeferred = deferreds[i]
                // Check if any lower-index (higher priority) is i itself, wait for it or check if a later one finished
                val firstCompletedLater = deferreds.drop(i + 1).firstOrNull { it.isCompleted && it.getCompleted() != null }
                val resultAtI = if (firstCompletedLater != null && !currentDeferred.isCompleted) {
                    // A lower-priority provider already succeeded! Give this higher-priority provider up to 5s grace
                    withTimeoutOrNull(PRIORITY_GRACE_MS) { currentDeferred.await() }
                } else {
                    currentDeferred.await()
                }

                if (resultAtI != null) {
                    deferreds.forEach { if (it.isActive) it.cancel() }
                    return@coroutineScope resultAtI.second
                }
            }
            null
        }
    }

    /**
     * Queries a single specific provider (used both by the chain and by manual provider picker).
     */
    suspend fun fetchFromSingleProvider(
        provider: LyricsProviderType,
        title: String,
        artist: String,
        durationSec: Double,
        candidatePairs: List<Pair<String, String>> = emptyList(),
        lrclibFetcher: (suspend () -> Pair<Lyrics, String>?)? = null
    ): ProviderChainLyricsHit? = withContext(Dispatchers.IO) {
        if (provider == LyricsProviderType.LRCLIB) {
            return@withContext try {
                val pair = lrclibFetcher?.invoke() ?: return@withContext null
                val taggedRaw = if (pair.second.contains("[source:", ignoreCase = true)) {
                    pair.second
                } else {
                    "[source:${provider.displayName}]\n${pair.second}"
                }
                ProviderChainLyricsHit(
                    provider = provider,
                    rawLrc = taggedRaw,
                    parsedLyrics = pair.first.copy(
                        areFromRemote = true,
                        provider = provider.displayName
                    )
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.d(TAG, "Provider ${provider.displayName} miss: ${e.message}")
                null
            }
        }

        val pairsToTry = buildList {
            val primaryTitle = title.trim()
            val primaryArtist = artist.trim()
            if (primaryTitle.isNotEmpty()) {
                add(primaryTitle to primaryArtist)
            }
            candidatePairs.forEach { (candTitle, candArtist) ->
                val ct = candTitle.trim()
                val ca = candArtist.trim()
                if (ct.isNotEmpty() && none { it.first == ct && it.second == ca }) {
                    add(ct to ca)
                }
            }
        }.take(3)
        if (pairsToTry.isEmpty()) return@withContext null

        for ((candTitle, candArtist) in pairsToTry) {
            try {
                val rawLrc = when (provider) {
                    LyricsProviderType.ZARZ_LRC -> fetchZarzLrc(candTitle, candArtist, durationSec)
                    LyricsProviderType.APPLE_MUSIC -> fetchAppleMusicPaxsenix(candTitle, candArtist, durationSec)
                    LyricsProviderType.LRCRED -> fetchLrcRed(candTitle, candArtist, durationSec)
                    LyricsProviderType.LYRICSPLUS -> fetchLyricsPlus(candTitle, candArtist, durationSec)
                    LyricsProviderType.BETTERLYRICS -> fetchBetterLyrics(candTitle, candArtist, durationSec)
                    LyricsProviderType.LRCLIB -> null
                    LyricsProviderType.NETEASE -> fetchNetease(candTitle, candArtist, durationSec)
                    LyricsProviderType.KUGOU -> fetchKugou(candTitle, candArtist, durationSec)
                    LyricsProviderType.QQMUSIC -> fetchQqMusic(candTitle, candArtist, durationSec)
                } ?: continue

                val taggedRaw = if (rawLrc.contains("[source:", ignoreCase = true)) {
                    rawLrc
                } else {
                    "[source:${provider.displayName}]\n$rawLrc"
                }
                val parsed = LyricsUtils.parseLyrics(taggedRaw).copy(
                    areFromRemote = true,
                    provider = provider.displayName
                )
                if (parsed.synced.isNullOrEmpty() && parsed.plain.isNullOrEmpty()) {
                    continue
                }
                if (LyricsUtils.isNoLyricsNotice(parsed)) continue
                if (!endsWithinSong(parsed, durationSec)) {
                    Log.d(TAG, "Provider ${provider.displayName} answered with a longer song, ignoring it")
                    continue
                }
                Log.d(TAG, "Successfully fetched lyrics from ${provider.displayName} for $candArtist - $candTitle")
                return@withContext ProviderChainLyricsHit(
                    provider = provider,
                    rawLrc = taggedRaw,
                    parsedLyrics = parsed
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: ProviderUnavailableException) {
                Log.w(TAG, "Provider ${provider.displayName} unavailable, cooling down: ${e.message}")
                markProviderUnavailable(provider)
                return@withContext null
            } catch (e: Exception) {
                Log.d(TAG, "Provider ${provider.displayName} miss for $candArtist - $candTitle: ${e.message}")
            }
        }
        null
    }

    // ─── 1. Apple Music Catalog & Token + Zarz-LRC + Apple Music (Paxsenix) ────

    private suspend fun getAppleMusicBearerToken(forceRefresh: Boolean = false): String? {
        return appleTokenMutex.withLock {
            val now = System.currentTimeMillis()
            if (!forceRefresh && !cachedAppleToken.isNullOrEmpty() && (now - cachedAppleTokenTimeMs) < APPLE_TOKEN_TTL_MS) {
                return@withLock cachedAppleToken
            }

            val homeReq = Request.Builder()
                .url("https://beta.music.apple.com")
                .header("User-Agent", BROWSER_UA)
                .get()
                .build()

            val html = standardClient.newCall(homeReq).execute().use { resp ->
                if (!resp.isSuccessful) return@withLock null
                resp.body.string()
            }

            val scriptPath = APPLE_INDEX_SCRIPT_REGEX.find(html)?.value ?: return@withLock null
            val scriptReq = Request.Builder()
                .url("https://beta.music.apple.com$scriptPath")
                .header("User-Agent", BROWSER_UA)
                .get()
                .build()

            val js = standardClient.newCall(scriptReq).execute().use { resp ->
                if (!resp.isSuccessful) return@withLock null
                resp.body.string()
            }

            val token = APPLE_JWT_TOKEN_REGEX.find(js)?.value ?: return@withLock null
            cachedAppleToken = token
            cachedAppleTokenTimeMs = System.currentTimeMillis()
            token
        }
    }

    private suspend fun resolveAppleCatalogSongId(
        title: String,
        artist: String,
        durationSec: Double
    ): String? {
        val query = "$title $artist".trim()
        if (query.isEmpty()) return null

        resolveAppleSongIdViaItunesSearch(title, artist, durationSec)?.let { return it }
        resolveAppleSongIdViaPaxsenix(title, artist, durationSec)?.let { return it }

        val token = getAppleMusicBearerToken(forceRefresh = false) ?: return null
        val searchJson = executeAppleCatalogSearch(token, query) ?: run {
            val refreshed = getAppleMusicBearerToken(forceRefresh = true) ?: return null
            executeAppleCatalogSearch(refreshed, query) ?: return null
        }

        val songsOrder = searchJson.getAsJsonObject("results")
            ?.getAsJsonObject("songs")
            ?.getAsJsonArray("data")
            ?: return null
        val resourcesSongs = searchJson.getAsJsonObject("resources")
            ?.getAsJsonObject("songs")
            ?: return null

        var bestId: String? = null
        var bestScore = -1

        for (item in songsOrder) {
            val id = item.asJsonObjectOrNull()?.getStringOrNull("id") ?: continue
            val attrs = resourcesSongs.getAsJsonObject(id)?.getAsJsonObject("attributes") ?: continue
            val candName = attrs.getStringOrNull("name") ?: continue
            val candArtist = attrs.getStringOrNull("artistName").orEmpty()
            val candDurSec = (attrs.getLongOrNull("durationInMillis") ?: 0L) / 1000.0

            val score = scoreTrackCandidate(
                candTitle = candName,
                candArtist = candArtist,
                candDurationSec = candDurSec,
                reqTitle = title,
                reqArtist = artist,
                reqDurationSec = durationSec
            ) ?: continue

            if (score > bestScore) {
                bestScore = score
                bestId = id
            }
        }

        return bestId
    }

    private fun resolveAppleSongIdViaItunesSearch(
        title: String,
        artist: String,
        durationSec: Double
    ): String? {
        val query = "$title $artist".trim()
        if (query.isEmpty()) return null

        val url = Uri.parse("https://itunes.apple.com/search")
            .buildUpon()
            .appendQueryParameter("term", query)
            .appendQueryParameter("media", "music")
            .appendQueryParameter("entity", "song")
            .appendQueryParameter("limit", "25")
            .build()
            .toString()

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "application/json")
            .get()
            .build()

        val json = runCatching {
            standardClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                JsonParser.parseString(resp.body.string()).asJsonObjectOrNull()
            }
        }.getOrNull() ?: return null

        val results = json.getAsJsonArray("results") ?: return null
        var bestId: String? = null
        var bestScore = -1

        for (itemEl in results) {
            val item = itemEl.asJsonObjectOrNull() ?: continue
            val trackId = item.getLongOrNull("trackId")?.toString()
                ?: item.getStringOrNull("trackId")
                ?: continue
            val candName = item.getStringOrNull("trackName") ?: continue
            val candArtist = item.getStringOrNull("artistName").orEmpty()
            val candDurSec = (item.getLongOrNull("trackTimeMillis") ?: 0L) / 1000.0

            val score = scoreTrackCandidate(
                candTitle = candName,
                candArtist = candArtist,
                candDurationSec = candDurSec,
                reqTitle = title,
                reqArtist = artist,
                reqDurationSec = durationSec
            ) ?: continue

            if (score > bestScore) {
                bestScore = score
                bestId = trackId
            }
        }
        return bestId
    }

    private fun resolveAppleSongIdViaPaxsenix(
        title: String,
        artist: String,
        durationSec: Double
    ): String? {
        val query = "$title $artist".trim()
        if (query.isEmpty()) return null

        val url = Uri.parse("https://lyrics.paxsenix.org/apple-music/search")
            .buildUpon()
            .appendQueryParameter("q", query)
            .build()
            .toString()

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "application/json")
            .get()
            .build()

        val rootEl = runCatching {
            standardClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                JsonParser.parseString(resp.body.string())
            }
        }.getOrNull() ?: return null

        val items = when {
            rootEl.isJsonArray -> rootEl.asJsonArray
            rootEl.isJsonObject -> {
                val obj = rootEl.asJsonObject
                obj.getAsJsonArray("results")
                    ?: obj.getAsJsonArray("songs")
                    ?: obj.getAsJsonArray("data")
            }
            else -> null
        } ?: return null

        var bestId: String? = null
        var bestScore = -1

        for (itemEl in items) {
            val item = itemEl.asJsonObjectOrNull() ?: continue
            val id = item.getStringOrNull("id")?.trim()?.takeIf { it.isNotEmpty() }
                ?: item.getLongOrNull("id")?.toString()
                ?: continue
            val candName = item.getStringOrNull("songName")
                ?: item.getStringOrNull("name")
                ?: item.getStringOrNull("title")
                ?: continue
            val candArtist = item.getStringOrNull("artistName")
                ?: item.getStringOrNull("artist")
                ?: ""
            val rawDur = item.getDoubleOrNull("duration")
                ?: item.getDoubleOrNull("durationInMillis")
                ?: 0.0
            val candDurSec = if (rawDur > 1000.0) rawDur / 1000.0 else rawDur

            val score = scoreTrackCandidate(
                candTitle = candName,
                candArtist = candArtist,
                candDurationSec = candDurSec,
                reqTitle = title,
                reqArtist = artist,
                reqDurationSec = durationSec
            ) ?: continue

            if (score > bestScore) {
                bestScore = score
                bestId = id
            }
        }
        return bestId
    }

    private fun executeAppleCatalogSearch(token: String, query: String): JsonObject? {
        val url = Uri.parse("https://amp-api.music.apple.com/v1/catalog/us/search")
            .buildUpon()
            .appendQueryParameter("term", query)
            .appendQueryParameter("types", "songs")
            .appendQueryParameter("limit", "25")
            .appendQueryParameter("l", "en-US")
            .appendQueryParameter("platform", "web")
            .appendQueryParameter("format[resources]", "map")
            .appendQueryParameter("include[songs]", "artists")
            .appendQueryParameter("extend", "artistUrl")
            .build()
            .toString()

        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Origin", "https://music.apple.com")
            .header("Referer", "https://music.apple.com/")
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "application/json")
            .header("Accept-Language", "en-US,en;q=0.5")
            .header("x-apple-renewal", "true")
            .get()
            .build()

        return standardClient.newCall(req).execute().use { resp ->
            when {
                resp.code == 401 -> null
                !resp.isSuccessful -> throw ProviderUnavailableException("Apple catalog HTTP ${resp.code}")
                else -> JsonParser.parseString(resp.body.string()).asJsonObjectOrNull()
            }
        }
    }

    private suspend fun fetchZarzLrc(title: String, artist: String, durationSec: Double): String? {
        val songId = resolveAppleCatalogSongId(title, artist, durationSec) ?: return null
        val url = Uri.parse("https://api.zarz.moe/apple-music/lyrics")
            .buildUpon()
            .appendQueryParameter("id", songId)
            .appendQueryParameter("v", "1")
            .build()
            .toString()

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "application/json")
            .get()
            .build()

        val raw = zarzClient.newCall(req).execute().use { resp ->
            when {
                resp.code == 404 -> return null
                resp.code == 429 || resp.code >= 500 -> throw ProviderUnavailableException("Zarz-LRC HTTP ${resp.code}")
                !resp.isSuccessful -> return null
                else -> resp.body.string().trim()
            }
        }
        if (raw.isEmpty() || raw.startsWith("<")) {
            throw ProviderUnavailableException("Zarz-LRC returned non-JSON payload")
        }
        return parseAppleJsonPayloadToEnhancedLrc(raw)
    }

    private suspend fun fetchAppleMusicPaxsenix(title: String, artist: String, durationSec: Double): String? {
        val songId = resolveAppleCatalogSongId(title, artist, durationSec) ?: return null
        val url = Uri.parse("https://lyrics.paxsenix.org/apple-music/lyrics")
            .buildUpon()
            .appendQueryParameter("id", songId)
            .build()
            .toString()

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "application/json")
            .get()
            .build()

        val raw = standardClient.newCall(req).execute().use { resp ->
            when {
                resp.code == 404 -> return null
                resp.code == 429 || resp.code >= 500 -> throw ProviderUnavailableException("Apple Music proxy HTTP ${resp.code}")
                !resp.isSuccessful -> return null
                else -> resp.body.string().trim()
            }
        }
        if (raw.isEmpty() || raw.startsWith("<")) {
            throw ProviderUnavailableException("Apple Music proxy returned invalid payload")
        }
        return parseAppleJsonPayloadToEnhancedLrc(raw)
    }

    /**
     * Parses Zarz-LRC / Apple Music v1 JSON (`type = Syllable | Line | Unsynced`, `content[]`,
     * `backgroundLines[]`, `elrcMultiPerson`, `elrc`, and `metadata.translations` / `transliterations`)
     * into Canonical Enhanced LRC.
     */
    internal fun parseAppleJsonPayloadToEnhancedLrc(raw: String): String? {
        val element = runCatching { JsonParser.parseString(raw) }.getOrNull() ?: return raw.takeIf { it.startsWith("[") }
        if (element.isJsonPrimitive && element.asJsonPrimitive.isString) {
            return element.asString.trim().takeIf { it.isNotEmpty() }
        }
        val obj = element.asJsonObjectOrNull() ?: return null

        val type = obj.getStringOrNull("type")?.lowercase(Locale.ROOT).orEmpty()
        val contentArray = obj.getAsJsonArray("content")
        val lineBuilder = mutableListOf<String>()
        val lineStartTimes = mutableListOf<Int>()

        if (contentArray != null && contentArray.size() > 0) {
            val isSyllable = type == "syllable" || type.isEmpty()
            for (lineEl in contentArray) {
                val lineObj = lineEl.asJsonObjectOrNull() ?: continue
                val lineStartMs = lineObj.getIntOrNull("timestamp") ?: continue
                val lineEndMs = lineObj.getIntOrNull("endtime")
                val oppositeTurn = lineObj.getBooleanOrNull("oppositeTurn") == true ||
                    lineObj.getStringOrNull("agent")?.equals("v2", ignoreCase = true) == true
                val voicePrefix = if (oppositeTurn) "v2:" else "v1:"

                val textArray = lineObj.getAsJsonArray("text")
                val formattedBody = formatAppleSyllableArray(textArray, isSyllable, lineEndMs)
                if (formattedBody.isNotBlank()) {
                    lineStartTimes += lineStartMs
                    lineBuilder += "[${formatLrcMs(lineStartMs)}]$voicePrefix$formattedBody"
                }

                // Background lines (Zarz-LRC `backgroundLines` or Paxsenix `backgroundText`)
                val bgLines = lineObj.getAsJsonArray("backgroundLines")
                if (bgLines != null && bgLines.size() > 0) {
                    for (bgEl in bgLines) {
                        val bgObj = bgEl.asJsonObjectOrNull() ?: continue
                        val bgStart = bgObj.getIntOrNull("timestamp") ?: lineStartMs
                        val bgEnd = bgObj.getIntOrNull("endtime") ?: lineEndMs
                        val bgBody = formatAppleSyllableArray(bgObj.getAsJsonArray("text"), isSyllable, bgEnd)
                        if (bgBody.isNotBlank()) {
                            lineBuilder += "[${formatLrcMs(bgStart)}][bg:$bgBody]"
                        }
                    }
                } else if (lineObj.getBooleanOrNull("background") == true) {
                    val bgText = lineObj.getAsJsonArray("backgroundText")
                    val bgBody = formatAppleSyllableArray(bgText, isSyllable, lineEndMs)
                    if (bgBody.isNotBlank()) {
                        lineBuilder += "[${formatLrcMs(lineStartMs)}][bg:$bgBody]"
                    }
                }
            }
        } else {
            val elrcMulti = obj.getStringOrNull("elrcMultiPerson")?.trim()
            val elrc = obj.getStringOrNull("elrc")?.trim()
            val ttml = obj.getStringOrNull("ttmlContent")?.trim()
            val plain = obj.getStringOrNull("plain")?.trim()
            when {
                !elrcMulti.isNullOrEmpty() -> lineBuilder += elrcMulti
                !elrc.isNullOrEmpty() -> lineBuilder += elrc
                !ttml.isNullOrEmpty() -> TtmlLyricsParser.parseToEnhancedLrc(ttml)?.let { lineBuilder += it }
                !plain.isNullOrEmpty() -> return plain
            }
        }

        if (lineBuilder.isEmpty()) return null

        // Extract metadata translations & transliterations (`apple_supplements`)
        val metadataObj = obj.getAsJsonObject("metadata")
        val headers = mutableListOf<String>()
        if (metadataObj != null) {
            val deviceLang = Locale.getDefault().language.lowercase(Locale.ROOT)
            extractAppleMetadataSupplement(
                groups = metadataObj.getAsJsonArray("transliterations"),
                languageRanker = { if (it.contains("latn", ignoreCase = true)) 2 else 0 }
            ).forEach { (ts, text) ->
                val b64 = Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))
                headers += "[x-romaji:$ts:$b64]"
            }
            extractAppleMetadataSupplement(
                groups = metadataObj.getAsJsonArray("translations"),
                languageRanker = { lang ->
                    val normalized = lang.trim().lowercase(Locale.ROOT)
                    when {
                        deviceLang.isNotEmpty() && normalized.startsWith(deviceLang) -> 2
                        normalized.startsWith("en") -> 1
                        else -> 0
                    }
                }
            ).forEach { (ts, text) ->
                val b64 = Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))
                headers += "[x-translation:$ts:$b64]"
            }
        }

        return if (headers.isEmpty()) {
            lineBuilder.joinToString("\n")
        } else {
            headers.joinToString("\n") + "\n" + lineBuilder.joinToString("\n")
        }
    }

    private fun formatAppleSyllableArray(
        details: com.google.gson.JsonArray?,
        wordTiming: Boolean,
        fallbackLineEndMs: Int?
    ): String {
        if (details == null || details.size() == 0) return ""
        val sb = StringBuilder()
        var lastTimestampTag = ""
        for (i in 0 until details.size()) {
            val detail = details[i].asJsonObjectOrNull() ?: continue
            val text = detail.getStringOrNull("text") ?: continue
            if (text.trim().isEmpty()) continue
            val part = detail.getBooleanOrNull("part") == true
            val startMs = detail.getIntOrNull("timestamp")
            val endMs = detail.getIntOrNull("endtime") ?: if (i == details.size() - 1) fallbackLineEndMs else null

            if (wordTiming && startMs != null) {
                val startTag = "<${formatLrcMs(startMs)}>"
                if (startTag != lastTimestampTag) {
                    sb.append(startTag)
                    lastTimestampTag = startTag
                }
            }
            sb.append(text)
            if (!part) {
                sb.append(' ')
            }
            if (wordTiming && endMs != null) {
                val endTag = "<${formatLrcMs(endMs)}>"
                sb.append(endTag)
                lastTimestampTag = endTag
            }
        }
        return sb.toString().trim()
    }

    private fun extractAppleMetadataSupplement(
        groups: com.google.gson.JsonArray?,
        languageRanker: (String) -> Int
    ): Map<Int, String> {
        if (groups == null || groups.size() == 0) return emptyMap()
        var bestMap = emptyMap<Int, String>()
        var bestRank = -1

        for (groupEl in groups) {
            val groupObj = groupEl.asJsonObjectOrNull() ?: continue
            val lang = groupObj.getStringOrNull("lang").orEmpty()
            val rank = languageRanker(lang)
            val linesArr = groupObj.getAsJsonArray("lines") ?: continue
            val map = mutableMapOf<Int, String>()
            for (lineEl in linesArr) {
                val lineObj = lineEl.asJsonObjectOrNull() ?: continue
                val ts = lineObj.getIntOrNull("timestamp") ?: continue
                val txt = lineObj.getStringOrNull("text")?.trim() ?: continue
                if (ts >= 0 && txt.isNotEmpty()) {
                    map[ts] = txt
                }
            }
            if (map.isNotEmpty()) {
                if (bestMap.isEmpty() || (rank > bestRank) || (rank == bestRank && map.size > bestMap.size)) {
                    bestMap = map
                    bestRank = rank
                }
            }
        }
        return bestMap
    }

    // ─── 2. lrc.red (ISRC-Verified Apple TTML) ─────────────────────────────────

    private fun fetchLrcRed(title: String, artist: String, durationSec: Double): String? {
        val query = "$title $artist".trim()
        val searchUrl = Uri.parse("https://lrc.red/search.json")
            .buildUpon()
            .appendQueryParameter("q", query)
            .build()
            .toString()

        val searchReq = Request.Builder()
            .url(searchUrl)
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "application/json")
            .get()
            .build()

        val searchJson = standardClient.newCall(searchReq).execute().use { resp ->
            when {
                resp.code == 429 || resp.code >= 500 -> throw ProviderUnavailableException("lrc.red HTTP ${resp.code}")
                !resp.isSuccessful -> return null
                else -> JsonParser.parseString(resp.body.string()).asJsonObjectOrNull()
            }
        } ?: return null

        val hits = searchJson.getAsJsonArray("hits") ?: return null
        var bestIsrc: String? = null
        var bestScore = -1

        for (hitEl in hits) {
            val hit = hitEl.asJsonObjectOrNull() ?: continue
            val rawIsrc = hit.getStringOrNull("isrc")?.trim()?.uppercase(Locale.ROOT).orEmpty()
            if (!ISRC_REGEX.matches(rawIsrc)) continue
            val hitTitle = hit.getStringOrNull("title").orEmpty()
            val hitArtist = hit.getStringOrNull("artist").orEmpty()
            val hitDuration = hit.getDoubleOrNull("duration") ?: 0.0

            val score = scoreTrackCandidate(
                candTitle = hitTitle,
                candArtist = hitArtist,
                candDurationSec = hitDuration,
                reqTitle = title,
                reqArtist = artist,
                reqDurationSec = durationSec
            ) ?: continue

            if (score > bestScore) {
                bestScore = score
                bestIsrc = rawIsrc
            }
        }

        val isrc = bestIsrc ?: return null
        val ttmlReq = Request.Builder()
            .url("https://lrc.red/s/$isrc.ttml")
            .header("Accept", "application/ttml+xml, application/xml")
            .header("User-Agent", BROWSER_UA)
            .get()
            .build()

        val ttml = standardClient.newCall(ttmlReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body.string()
        }
        return TtmlLyricsParser.parseToEnhancedLrc(ttml)
    }

    // ─── 3. LyricsPlus (KPOE v2 Word-Synced Servers) ───────────────────────────

    private fun fetchLyricsPlus(title: String, artist: String, durationSec: Double): String? {
        val endpoints = listOf(
            "https://lyricsplus.prjktla.my.id/v2/lyrics/get",
            "https://lyricsplus.binimum.org/v2/lyrics/get"
        )
        for (endpoint in endpoints) {
            val res = runCatching { fetchLyricsPlusFromServer(endpoint, title, artist, durationSec) }.getOrNull()
            if (!res.isNullOrBlank()) return res
        }
        return null
    }

    private fun fetchLyricsPlusFromServer(
        endpoint: String,
        title: String,
        artist: String,
        durationSec: Double
    ): String? {
        val urlBuilder = Uri.parse(endpoint).buildUpon()
            .appendQueryParameter("title", title)
        if (artist.isNotBlank()) {
            urlBuilder.appendQueryParameter("artist", artist)
        }
        if (durationSec > 0.0) {
            urlBuilder.appendQueryParameter("duration", String.format(Locale.US, "%.3f", durationSec))
        }

        val req = Request.Builder()
            .url(urlBuilder.build().toString())
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "application/json")
            .get()
            .build()

        val json = standardClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            JsonParser.parseString(resp.body.string()).asJsonObjectOrNull()
        } ?: return null

        // The server searches loosely and may answer with another song of the same name.
        if (!isLyricsPlusMatch(json.get("metadata").asJsonObjectOrNull(), title, artist, durationSec)) {
            Log.d(TAG, "LyricsPlus answered with a different song, ignoring it")
            return null
        }

        val kind = json.getStringOrNull("type")?.lowercase(Locale.ROOT).orEmpty()
        val isWordTimed = kind == "word" || kind == "syllable"
        val lyricsArr = json.getAsJsonArray("lyrics") ?: return null
        if (lyricsArr.size() == 0) return null

        val outLines = mutableListOf<String>()
        for (lineEl in lyricsArr) {
            val lineObj = lineEl.asJsonObjectOrNull() ?: continue
            val lineTimeMs = (lineObj.getDoubleOrNull("time") ?: continue).roundToLong().toInt()
            val lineDurMs = (lineObj.getDoubleOrNull("duration") ?: 0.0).roundToLong().toInt()
            val syllabus = lineObj.getAsJsonArray("syllabus")

            if (isWordTimed && syllabus != null && syllabus.size() > 0) {
                val leadSyllables = mutableListOf<JsonObject>()
                val bgSyllables = mutableListOf<JsonObject>()
                for (sylEl in syllabus) {
                    val sylObj = sylEl.asJsonObjectOrNull() ?: continue
                    if (sylObj.getBooleanOrNull("isBackground") == true) {
                        bgSyllables += sylObj
                    } else {
                        leadSyllables += sylObj
                    }
                }
                val mainList = if (leadSyllables.isEmpty()) bgSyllables else leadSyllables
                val mainFormatted = formatKpoeSyllables(mainList)
                if (mainFormatted.isNotBlank()) {
                    outLines += "[${formatLrcMs(lineTimeMs)}]$mainFormatted"
                }
                if (leadSyllables.isNotEmpty() && bgSyllables.isNotEmpty()) {
                    val bgStart = (bgSyllables.first().getDoubleOrNull("time") ?: lineTimeMs.toDouble()).roundToLong().toInt()
                    val bgFormatted = formatKpoeSyllables(bgSyllables)
                    if (bgFormatted.isNotBlank()) {
                        outLines += "[${formatLrcMs(bgStart)}][bg:$bgFormatted]"
                    }
                }
            } else {
                val text = lineObj.getStringOrNull("text")?.trim().orEmpty()
                if (text.isNotEmpty()) {
                    val endSuffix = if (lineDurMs > 0) "<${formatLrcMs(lineTimeMs + lineDurMs)}>" else ""
                    outLines += "[${formatLrcMs(lineTimeMs)}]$text$endSuffix"
                }
            }
        }
        return outLines.takeIf { it.isNotEmpty() }?.joinToString("\n")
    }

    /** True only when the answer names its song, and title, artist and length fit the request. */
    internal fun isLyricsPlusMatch(
        metadata: JsonObject?,
        title: String,
        artist: String,
        durationSec: Double
    ): Boolean {
        val foundTitle = metadata?.getStringOrNull("title")?.takeIf { it.isNotBlank() } ?: return false
        return scoreTrackCandidate(
            candTitle = foundTitle,
            candArtist = metadata.getStringOrNull("artist").orEmpty(),
            candDurationSec = parseClockSeconds(metadata.getStringOrNull("totalDuration")),
            reqTitle = title,
            reqArtist = artist,
            reqDurationSec = durationSec
        ) != null
    }

    /** This source does not name its song, so the length in `<body dur>` is the only proof it fits. */
    internal fun isTtmlLengthCompatible(ttml: String, durationSec: Double): Boolean {
        val ttmlSec = parseClockSeconds(TTML_BODY_DURATION_REGEX.find(ttml)?.groupValues?.get(1))
        if (durationSec <= 0.0) return true
        return abs(ttmlSec - durationSec) <= MAX_DURATION_DIFF_SEC
    }

    /** Parses `3:58.467`, `1:03:58` or `238.467s`; 0 when the length is missing or unreadable. */
    private fun parseClockSeconds(value: String?): Double =
        value?.trim()?.removeSuffix("s")?.split(":")
            ?.fold(0.0) { total, part -> total * 60 + (part.toDoubleOrNull() ?: return 0.0) }
            ?: 0.0

    private fun formatKpoeSyllables(syllables: List<JsonObject>): String {
        val sb = StringBuilder()
        var lastTag = ""
        for (syl in syllables) {
            val rawText = syl.getStringOrNull("text") ?: continue
            if (rawText.isEmpty()) continue
            val startMs = (syl.getDoubleOrNull("time") ?: continue).roundToLong().toInt()
            val durMs = (syl.getDoubleOrNull("duration") ?: 0.0).roundToLong().toInt()
            val startTag = "<${formatLrcMs(startMs)}>"
            if (startTag != lastTag) {
                sb.append(startTag)
                lastTag = startTag
            }
            sb.append(rawText)
            if (durMs > 0) {
                val endTag = "<${formatLrcMs(startMs + durMs)}>"
                sb.append(endTag)
                lastTag = endTag
            }
        }
        return sb.toString().trim()
    }

    // ─── 4. BetterLyrics (TTML) ────────────────────────────────────────────────

    private fun fetchBetterLyrics(title: String, artist: String, durationSec: Double): String? {
        val urlBuilder = Uri.parse("https://lyrics-api.boidu.dev/getLyrics").buildUpon()
            .appendQueryParameter("s", title)
        if (artist.isNotBlank()) {
            urlBuilder.appendQueryParameter("a", artist)
        }
        if (durationSec > 0.0) {
            urlBuilder.appendQueryParameter("d", durationSec.roundToLong().toString())
        }

        val req = Request.Builder()
            .url(urlBuilder.build().toString())
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "application/json")
            .get()
            .build()

        val json = standardClient.newCall(req).execute().use { resp ->
            when {
                resp.code == 401 || resp.code == 404 -> return null
                resp.code == 429 || resp.code >= 500 -> throw ProviderUnavailableException("BetterLyrics HTTP ${resp.code}")
                !resp.isSuccessful -> return null
                else -> JsonParser.parseString(resp.body.string()).asJsonObjectOrNull()
            }
        } ?: return null

        val ttml = json.getStringOrNull("ttml")?.trim().orEmpty()
        if (ttml.isEmpty() || !isTtmlLengthCompatible(ttml, durationSec)) return null
        return TtmlLyricsParser.parseToEnhancedLrc(ttml)
    }

    // ─── 5. NetEase (LRC + Translation + Romanization) ─────────────────────────

    private fun fetchNetease(title: String, artist: String, durationSec: Double): String? {
        val query = "$title $artist".trim()
        if (query.isEmpty()) return null

        val officialSearchUrl = Uri.parse("https://music.163.com/api/search/get")
            .buildUpon()
            .appendQueryParameter("s", query)
            .appendQueryParameter("type", "1")
            .appendQueryParameter("offset", "0")
            .appendQueryParameter("total", "true")
            .appendQueryParameter("limit", "15")
            .build()
            .toString()

        val paxSearchUrl = Uri.parse("https://lyrics.paxsenix.org/netease/search")
            .buildUpon()
            .appendQueryParameter("q", query)
            .build()
            .toString()

        var bestSongId: Long? = findBestNeteaseSongId(
            url = officialSearchUrl,
            referer = "https://music.163.com/",
            reqTitle = title,
            reqArtist = artist,
            reqDurationSec = durationSec
        )
        if (bestSongId == null) {
            bestSongId = findBestNeteaseSongId(
                url = paxSearchUrl,
                referer = null,
                reqTitle = title,
                reqArtist = artist,
                reqDurationSec = durationSec
            )
        }

        val songId = bestSongId ?: return null

        val officialLyricsUrl = Uri.parse("https://music.163.com/api/song/lyric")
            .buildUpon()
            .appendQueryParameter("id", songId.toString())
            .appendQueryParameter("lv", "1")
            .appendQueryParameter("kv", "1")
            .appendQueryParameter("tv", "-1")
            .appendQueryParameter("rv", "-1")
            .build()
            .toString()

        val paxLyricsUrl = Uri.parse("https://lyrics.paxsenix.org/netease/lyrics")
            .buildUpon()
            .appendQueryParameter("id", songId.toString())
            .build()
            .toString()

        return fetchNeteaseLyricsFromEndpoint(officialLyricsUrl, referer = "https://music.163.com/")
            ?: fetchNeteaseLyricsFromEndpoint(paxLyricsUrl, referer = null)
    }

    private fun findBestNeteaseSongId(
        url: String,
        referer: String?,
        reqTitle: String,
        reqArtist: String,
        reqDurationSec: Double
    ): Long? {
        val reqBuilder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", BROWSER_UA)
            .get()
        if (!referer.isNullOrBlank()) {
            reqBuilder.header("Referer", referer)
        }

        val rootEl = runCatching {
            standardClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return null
                JsonParser.parseString(resp.body.string())
            }
        }.getOrNull() ?: return null

        val songs = when {
            rootEl.isJsonArray -> rootEl.asJsonArray
            rootEl.isJsonObject -> {
                val obj = rootEl.asJsonObject
                obj.getAsJsonObject("result")?.getAsJsonArray("songs")
                    ?: obj.getAsJsonArray("songs")
                    ?: obj.getAsJsonArray("results")
            }
            else -> null
        } ?: return null

        var bestSongId: Long? = null
        var bestScore = -1

        for (songEl in songs) {
            val songObj = songEl.asJsonObjectOrNull() ?: continue
            val id = songObj.getLongOrNull("id") ?: continue
            val name = songObj.getStringOrNull("name")
                ?: songObj.getStringOrNull("songName")
                ?: songObj.getStringOrNull("title")
                ?: continue
            val artistsArr = songObj.getAsJsonArray("artists") ?: songObj.getAsJsonArray("ar")
            val artistJoined = if (artistsArr != null && artistsArr.size() > 0) {
                buildList {
                    for (a in artistsArr) {
                        a.asJsonObjectOrNull()?.getStringOrNull("name")?.let { add(it) }
                    }
                }.joinToString(", ")
            } else {
                songObj.getStringOrNull("artistName")
                    ?: songObj.getStringOrNull("artist")
                    ?: ""
            }
            val rawDur = songObj.getDoubleOrNull("duration")
                ?: songObj.getDoubleOrNull("dt")
                ?: 0.0
            val candDurSec = if (rawDur > 1000.0) rawDur / 1000.0 else rawDur

            val score = scoreTrackCandidate(
                candTitle = name,
                candArtist = artistJoined,
                candDurationSec = candDurSec,
                reqTitle = reqTitle,
                reqArtist = reqArtist,
                reqDurationSec = reqDurationSec
            ) ?: continue

            if (score > bestScore) {
                bestScore = score
                bestSongId = id
            }
        }
        return bestSongId
    }

    private fun fetchNeteaseLyricsFromEndpoint(url: String, referer: String?): String? {
        val reqBuilder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", BROWSER_UA)
            .get()
        if (!referer.isNullOrBlank()) {
            reqBuilder.header("Referer", referer)
        }

        val lyricsJson = runCatching {
            standardClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return null
                JsonParser.parseString(resp.body.string()).asJsonObjectOrNull()
            }
        }.getOrNull() ?: return null

        val mainLrc = lyricsJson.getAsJsonObject("lrc")?.getStringOrNull("lyric")?.trim().orEmpty()
        if (mainLrc.isEmpty()) return null

        val tlyric = lyricsJson.getAsJsonObject("tlyric")?.getStringOrNull("lyric")?.trim().orEmpty()
        return buildString {
            append(mainLrc)
            if (tlyric.isNotEmpty()) {
                append("\n\n")
                append(tlyric)
            }
        }
    }

    // ─── 6. Kugou (Direct LRC) ─────────────────────────────────────────────────

    private fun fetchKugou(title: String, artist: String, durationSec: Double): String? {
        val keyword = if (artist.isNotBlank()) "$artist - $title" else title
        var durationMs = if (durationSec > 0.0) (durationSec * 1000.0).roundToLong() else 0L
        var hash = ""
        var resolvedDurationSec = durationSec

        if (durationMs <= 0L) {
            val resolved = resolveKugouSongSearchMeta(keyword, title, artist, durationSec)
            if (resolved != null) {
                hash = resolved.first.orEmpty()
                if (resolved.second > 0L) {
                    durationMs = resolved.second
                    resolvedDurationSec = durationMs / 1000.0
                }
            }
        }

        var searchJson = executeKugouLyricsSearch(keyword, durationMs, hash)
        var candidates = searchJson?.getAsJsonArray("candidates")
        if ((candidates == null || candidates.size() == 0) && hash.isEmpty()) {
            val resolved = resolveKugouSongSearchMeta(keyword, title, artist, durationSec)
            if (resolved != null) {
                val newHash = resolved.first.orEmpty()
                val newDurMs = if (resolved.second > 0L) resolved.second else durationMs
                if (newDurMs > 0L) {
                    resolvedDurationSec = newDurMs / 1000.0
                }
                searchJson = executeKugouLyricsSearch(keyword, newDurMs, newHash)
                candidates = searchJson?.getAsJsonArray("candidates")
            }
        }
        if (candidates == null || candidates.size() == 0) return null

        var bestId: String? = null
        var bestAccessKey: String? = null
        var bestScore = -1

        for (candEl in candidates) {
            val cand = candEl.asJsonObjectOrNull() ?: continue
            val id = cand.getStringOrNull("id")?.trim().orEmpty()
            val accessKey = cand.getStringOrNull("accesskey")?.trim().orEmpty()
            if (id.isEmpty() || accessKey.isEmpty()) continue
            val candSong = cand.getStringOrNull("song").orEmpty()
            val candSinger = cand.getStringOrNull("singer").orEmpty()
            val candDurSec = (cand.getDoubleOrNull("duration") ?: 0.0) / 1000.0

            val score = scoreTrackCandidate(
                candTitle = candSong,
                candArtist = candSinger,
                candDurationSec = candDurSec,
                reqTitle = title,
                reqArtist = artist,
                reqDurationSec = if (durationSec > 0.0) durationSec else resolvedDurationSec
            ) ?: continue

            if (score > bestScore) {
                bestScore = score
                bestId = id
                bestAccessKey = accessKey
            }
        }

        val id = bestId ?: return null
        val accessKey = bestAccessKey ?: return null
        val dlUrl = Uri.parse("https://lyrics.kugou.com/download")
            .buildUpon()
            .appendQueryParameter("ver", "1")
            .appendQueryParameter("client", "pc")
            .appendQueryParameter("id", id)
            .appendQueryParameter("accesskey", accessKey)
            .appendQueryParameter("fmt", "lrc")
            .appendQueryParameter("charset", "utf8")
            .build()
            .toString()

        val dlReq = Request.Builder()
            .url(dlUrl)
            .header("User-Agent", BROWSER_UA)
            .get()
            .build()

        val dlJson = standardClient.newCall(dlReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            JsonParser.parseString(resp.body.string()).asJsonObjectOrNull()
        } ?: return null

        val contentB64 = dlJson.getStringOrNull("content")?.trim().orEmpty()
        if (contentB64.isEmpty()) return null
        return decodeBase64Lyrics(contentB64)
    }

    private fun resolveKugouSongSearchMeta(
        keyword: String,
        reqTitle: String,
        reqArtist: String,
        reqDurationSec: Double
    ): Pair<String?, Long>? {
        val songSearchUrl = Uri.parse("https://mobilecdn.kugou.com/api/v3/search/song")
            .buildUpon()
            .appendQueryParameter("format", "json")
            .appendQueryParameter("keyword", keyword)
            .appendQueryParameter("page", "1")
            .appendQueryParameter("pagesize", "10")
            .build()
            .toString()

        val req = Request.Builder()
            .url(songSearchUrl)
            .header("User-Agent", BROWSER_UA)
            .get()
            .build()

        val json = runCatching {
            standardClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                JsonParser.parseString(unwrapJsonp(resp.body.string())).asJsonObjectOrNull()
            }
        }.getOrNull() ?: return null

        val info = json.getAsJsonObject("data")?.getAsJsonArray("info") ?: return null
        var bestResult: Pair<String?, Long>? = null
        var bestScore = -1

        for (itemEl in info) {
            val item = itemEl.asJsonObjectOrNull() ?: continue
            val candTitle = item.getStringOrNull("songname") ?: continue
            val candArtist = item.getStringOrNull("singername").orEmpty()
            val rawDur = item.getLongOrNull("duration") ?: 0L
            val durMs = if (rawDur in 1L..5000L) rawDur * 1000L else rawDur
            val candDurSec = durMs / 1000.0
            val hash = item.getStringOrNull("hash")?.trim()

            val score = scoreTrackCandidate(
                candTitle = candTitle,
                candArtist = candArtist,
                candDurationSec = candDurSec,
                reqTitle = reqTitle,
                reqArtist = reqArtist,
                reqDurationSec = reqDurationSec
            ) ?: continue

            if (score > bestScore && durMs > 0L) {
                bestScore = score
                bestResult = hash to durMs
            }
        }
        return bestResult
    }

    private fun executeKugouLyricsSearch(keyword: String, durationMs: Long, hash: String): JsonObject? {
        val urlBuilder = Uri.parse("https://lyrics.kugou.com/search")
            .buildUpon()
            .appendQueryParameter("ver", "1")
            .appendQueryParameter("man", "yes")
            .appendQueryParameter("client", "pc")
            .appendQueryParameter("keyword", keyword)
        if (durationMs > 0L) {
            urlBuilder.appendQueryParameter("duration", durationMs.toString())
        }
        urlBuilder.appendQueryParameter("hash", hash)

        val searchReq = Request.Builder()
            .url(urlBuilder.build().toString())
            .header("User-Agent", BROWSER_UA)
            .get()
            .build()

        return standardClient.newCall(searchReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            JsonParser.parseString(resp.body.string()).asJsonObjectOrNull()
        }
    }

    // ─── 7. QQ Music (Direct LRC) ──────────────────────────────────────────────

    private fun fetchQqMusic(title: String, artist: String, durationSec: Double): String? {
        val query = "$title $artist".trim()
        val searchUrl = Uri.parse("https://c.y.qq.com/splcloud/fcgi-bin/smartbox_new.fcg")
            .buildUpon()
            .appendQueryParameter("format", "json")
            .appendQueryParameter("key", query)
            .build()
            .toString()

        val searchReq = Request.Builder()
            .url(searchUrl)
            .header("Referer", "https://y.qq.com/")
            .header("User-Agent", BROWSER_UA)
            .get()
            .build()

        val searchJson = standardClient.newCall(searchReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            JsonParser.parseString(unwrapJsonp(resp.body.string())).asJsonObjectOrNull()
        } ?: return null

        val itemList = searchJson.getAsJsonObject("data")
            ?.getAsJsonObject("song")
            ?.getAsJsonArray("itemlist")
            ?: return null

        var bestMid: String? = null
        var bestId: String? = null
        var bestScore = -1

        for (itemEl in itemList) {
            val item = itemEl.asJsonObjectOrNull() ?: continue
            val mid = item.getStringOrNull("mid")?.trim().orEmpty()
            val id = item.getStringOrNull("id")?.trim().orEmpty()
            if (mid.isEmpty()) continue
            val candName = item.getStringOrNull("name").orEmpty()
            val candSinger = item.getStringOrNull("singer").orEmpty()

            val score = scoreTrackCandidate(
                candTitle = candName,
                candArtist = candSinger,
                candDurationSec = 0.0,
                reqTitle = title,
                reqArtist = artist,
                reqDurationSec = 0.0
            ) ?: continue

            if (score > bestScore) {
                bestScore = score
                bestMid = mid
                bestId = id
            }
        }

        val songMid = bestMid ?: return null
        val lyricUrl = Uri.parse("https://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg")
            .buildUpon()
            .appendQueryParameter("format", "json")
            .appendQueryParameter("inCharset", "utf8")
            .appendQueryParameter("outCharset", "utf-8")
            .appendQueryParameter("notice", "0")
            .appendQueryParameter("platform", "yqq.json")
            .appendQueryParameter("needNewCode", "0")
            .appendQueryParameter("songmid", songMid)
            .apply {
                if (!bestId.isNullOrEmpty()) appendQueryParameter("songid", bestId)
            }
            .build()
            .toString()

        val lyricReq = Request.Builder()
            .url(lyricUrl)
            .header("Referer", "https://y.qq.com/")
            .header("User-Agent", BROWSER_UA)
            .get()
            .build()

        val lyricJson = standardClient.newCall(lyricReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            JsonParser.parseString(unwrapJsonp(resp.body.string())).asJsonObjectOrNull()
        } ?: return null

        val rawLyric = lyricJson.getStringOrNull("lyric")?.trim().orEmpty()
        if (rawLyric.isEmpty()) return null
        val mainLrc = if (rawLyric.startsWith("[")) rawLyric else decodeBase64Lyrics(rawLyric) ?: return null
        val rawTrans = lyricJson.getStringOrNull("trans")?.trim().orEmpty()
        val transLrc = if (rawTrans.isNotEmpty()) {
            if (rawTrans.startsWith("[")) rawTrans else decodeBase64Lyrics(rawTrans)
        } else null

        return if (!transLrc.isNullOrBlank()) "$mainLrc\n\n$transLrc" else mainLrc
    }

    private fun unwrapJsonp(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) return trimmed
        return JSONP_WRAPPER_REGEX.matchEntire(trimmed)?.groupValues?.getOrNull(1)?.trim() ?: trimmed
    }

    // ─── Helpers & Matching ────────────────────────────────────────────────────

    /**
     * Rates how well a search result fits the requested song, or null when it may be another song.
     * Showing no lyrics is better than showing those of a different song, so anything that is not
     * clearly the same title, artist and length is refused.
     */
    internal fun scoreTrackCandidate(
        candTitle: String,
        candArtist: String,
        candDurationSec: Double,
        reqTitle: String,
        reqArtist: String,
        reqDurationSec: Double
    ): Int? {
        val titleScore = scoreTitle(candTitle, reqTitle) ?: return null
        val artistScore = if (isUnknownArtist(reqArtist)) {
            UNKNOWN_ARTIST_SCORE
        } else {
            scoreArtist(candArtist, reqArtist) ?: return null
        }
        val isSameTitle = titleScore == SAME_TITLE_SCORE
        val isSureOfArtist = artistScore >= SHARED_ARTIST_SCORE
        if (!isSameTitle && !isSureOfArtist) return null

        if (reqDurationSec <= 0.0 || candDurationSec <= 0.0) {
            return (titleScore + artistScore).takeIf { isSameTitle && artistScore != PARTIAL_ARTIST_SCORE }
        }
        val maxDiff = if (isSameTitle && isSureOfArtist) MAX_DURATION_DIFF_SEC else STRICT_DURATION_DIFF_SEC
        val diff = abs(candDurationSec - reqDurationSec)
        if (diff > maxDiff) return null
        return titleScore + artistScore + (MAX_DURATION_DIFF_SEC - diff).toInt().coerceAtLeast(0)
    }

    private fun scoreTitle(candTitle: String, reqTitle: String): Int? {
        val fullCand = simplify(candTitle).withoutSpaces()
        if (fullCand.isNotEmpty() && fullCand == simplify(reqTitle).withoutSpaces()) return SAME_TITLE_SCORE

        // Equal except for a note such as "(feat. X)": usually the same song, but it can also be a
        // remix with other words, so the length has to be closer.
        val cand = normalizeMatchText(candTitle.replace(TITLE_SUFFIX_REGEX, ""))
        val req = normalizeMatchText(reqTitle.replace(TITLE_SUFFIX_REGEX, ""))
        if (cand.isEmpty() || req.isEmpty()) return null
        if (cand.withoutSpaces() == req.withoutSpaces()) return SAME_BASE_TITLE_SCORE
        if (isMostlyContainedUnspaced(cand, req)) return SIMILAR_TITLE_SCORE

        val candTokens = cand.split(" ").toSet()
        val reqTokens = req.split(" ").toSet()
        val coverage = candTokens.intersect(reqTokens).size.toDouble() / maxOf(candTokens.size, reqTokens.size)
        return SIMILAR_TITLE_SCORE.takeIf { coverage >= MIN_TITLE_COVERAGE }
    }

    private fun scoreArtist(candArtist: String, reqArtist: String): Int? {
        val cand = normalizeMatchText(candArtist)
        val req = normalizeMatchText(reqArtist)
        if (cand.isEmpty() || req.isEmpty()) return null
        if (cand.withoutSpaces() == req.withoutSpaces()) return SAME_ARTIST_SCORE

        val candNames = splitArtistNames(candArtist)
        val reqNames = splitArtistNames(reqArtist)
        if (candNames.intersect(reqNames).isNotEmpty()) return SHARED_ARTIST_SCORE

        val isPartOfName = " $cand ".contains(" $req ") || " $req ".contains(" $cand ") ||
            isMostlyContainedUnspaced(cand, req)
        return PARTIAL_ARTIST_SCORE.takeIf { isPartOfName }
    }

    private fun splitArtistNames(value: String): Set<String> =
        value.split(ARTIST_SEPARATOR_REGEX)
            .map { normalizeMatchText(it).withoutSpaces() }
            .filter { it.isNotEmpty() }
            .toSet()

    /** Containment for scripts that do not put spaces between words, such as Chinese or Japanese. */
    private fun isMostlyContainedUnspaced(a: String, b: String): Boolean {
        val (shorter, longer) = listOf(a.withoutSpaces(), b.withoutSpaces()).sortedBy { it.length }
        return shorter.length >= 2 &&
            shorter.length * 2 >= longer.length &&
            shorter.all { Character.isIdeographic(it.code) || it in '\u3040'..'\u30FF' || it in '\uAC00'..'\uD7A3' } &&
            longer.contains(shorter)
    }

    private fun String.withoutSpaces(): String = replace(" ", "")

    private fun isUnknownArtist(value: String): Boolean = normalizeMatchText(value) in UNKNOWN_ARTIST_NAMES

    /** Lyrics that go on after the song has ended belong to another recording. */
    internal fun endsWithinSong(lyrics: Lyrics, durationSec: Double): Boolean {
        val lastLineMs = lyrics.synced?.maxOfOrNull { it.time } ?: return true
        return durationSec <= 0.0 || lastLineMs <= durationSec * 1000 + MAX_LYRICS_OVERHANG_MS
    }

    private fun normalizeMatchText(value: String): String {
        val withoutBrackets = value.replace(BRACKETED_TEXT_REGEX, " ")
        return simplify(withoutBrackets.takeIf { kept -> kept.any { it.isLetterOrDigit() } } ?: value)
    }

    /** Drops case, accents and punctuation. */
    private fun simplify(text: String): String {
        return Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFKD)
            .replace(COMBINING_MARK_REGEX, "")
            .let { Normalizer.normalize(it, Normalizer.Form.NFC) }
            .replace('đ', 'd')
            .replace("&", " and ")
            .replace(APOSTROPHE_REGEX, "")
            .replace(NON_WORD_REGEX, " ")
            .trim()
    }

    private fun decodeBase64Lyrics(raw: String): String? {
        val cleaned = raw.filterNot { it == '\r' || it == '\n' || it == ' ' }
        return runCatching {
            String(Base64.getDecoder().decode(cleaned), Charsets.UTF_8)
        }.getOrElse {
            runCatching {
                String(Base64.getMimeDecoder().decode(raw), Charsets.UTF_8)
            }.getOrNull()
        }
    }

    private fun formatLrcMs(timeMs: Int): String {
        val clamped = timeMs.coerceAtLeast(0)
        val totalSeconds = clamped / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        val hundredths = (clamped % 1000) / 10
        return String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, hundredths)
    }

    private class ProviderUnavailableException(message: String) : IOException(message)
}

private fun JsonElement?.asJsonObjectOrNull(): JsonObject? =
    if (this != null && this.isJsonObject) this.asJsonObject else null

private fun JsonObject.getStringOrNull(key: String): String? {
    val el = this.get(key) ?: return null
    return if (el.isJsonPrimitive) runCatching { el.asString }.getOrNull() else null
}

private fun JsonObject.getIntOrNull(key: String): Int? {
    val el = this.get(key) ?: return null
    return if (el.isJsonPrimitive) runCatching { el.asInt }.getOrNull() else null
}

private fun JsonObject.getLongOrNull(key: String): Long? {
    val el = this.get(key) ?: return null
    return if (el.isJsonPrimitive) runCatching { el.asLong }.getOrNull() else null
}

private fun JsonObject.getDoubleOrNull(key: String): Double? {
    val el = this.get(key) ?: return null
    return if (el.isJsonPrimitive) runCatching { el.asDouble }.getOrNull() else null
}

private fun JsonObject.getBooleanOrNull(key: String): Boolean? {
    val el = this.get(key) ?: return null
    return if (el.isJsonPrimitive) runCatching { el.asBoolean }.getOrNull() else null
}
