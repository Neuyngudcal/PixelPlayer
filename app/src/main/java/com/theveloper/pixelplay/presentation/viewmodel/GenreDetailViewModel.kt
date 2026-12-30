package com.theveloper.pixelplay.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theveloper.pixelplay.data.genre.GenreClassifier
import com.theveloper.pixelplay.data.genre.Subgenre
import com.theveloper.pixelplay.data.genre.genreKey
import com.theveloper.pixelplay.data.model.Genre
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.data.repository.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

// --- Model Types for Sectioned Display ---

enum class SortOption { ARTIST, ALBUM, TITLE }

data class AlbumData(
    val name: String,
    val artUri: String?,
    val songs: List<Song>
)

sealed class SectionData {
    abstract val id: String

    data class ArtistSection(
        override val id: String,
        val artistName: String,
        val albums: List<AlbumData>
    ) : SectionData()

    data class AlbumSection(
        override val id: String,
        val album: AlbumData
    ) : SectionData()

    data class FlatList(
        val songs: List<Song>
    ) : SectionData() {
        override val id = "flat_list"
    }
}

/**
 * Representa un elemento visual en la lista aplanada para mejorar el rendimiento de LazyColumn.
 */
sealed class GenreDetailListItem {
    abstract val key: String

    data class ArtistHeader(
        override val key: String,
        val artistName: String,
        val artistImageUrl: String? = null
    ) : GenreDetailListItem()

    data class AlbumHeader(
        override val key: String,
        val album: AlbumData,
        val useArtistStyle: Boolean
    ) : GenreDetailListItem()

    data class SongItem(
        override val key: String,
        val song: Song,
        val isFirstInAlbum: Boolean,
        val isLastInAlbum: Boolean,
        val isLastAlbumInSection: Boolean,
        val useArtistStyle: Boolean
    ) : GenreDetailListItem()

    data class Spacer(
        override val key: String,
        val heightDp: Int,
        val useSurfaceBackground: Boolean = false
    ) : GenreDetailListItem()

    data class Divider(
        override val key: String
    ) : GenreDetailListItem()
}

/** Narrows a genre page down to some of its songs. */
sealed interface GenreFilter {
    val songCount: Int

    data class BySubgenre(val id: String, val name: String, override val songCount: Int) : GenreFilter

    /** Songs without a genre tag, placed here because of their artist. */
    data class Guessed(override val songCount: Int) : GenreFilter
}

data class GenreDetailUiState(
    val genre: Genre? = null,
    val filters: ImmutableList<GenreFilter> = persistentListOf(),
    val selectedFilter: GenreFilter? = null,
    val songs: List<Song> = emptyList(),
    val sortedSongs: List<Song> = emptyList(), // 为播放逻辑预留的已排序副本
    val displaySections: List<SectionData> = emptyList(),
    val flattenedItems: List<GenreDetailListItem> = emptyList(),
    val sortOption: SortOption = SortOption.ARTIST,
    val isLoadingGenreName: Boolean = false,
    val isLoadingSongs: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class GenreDetailViewModel internal constructor(
    private val musicRepository: MusicRepository,
    private val savedStateHandle: SavedStateHandle,
    private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    @Inject
    constructor(
        musicRepository: MusicRepository,
        savedStateHandle: SavedStateHandle
    ) : this(musicRepository, savedStateHandle, Dispatchers.Default)

    private val _uiState = MutableStateFlow(GenreDetailUiState())
    val uiState: StateFlow<GenreDetailUiState> = _uiState.asStateFlow()

    /** Every song of the genre. The state holds the ones that pass the selected filter. */
    private var allSongs: List<Song> = emptyList()
    private var artistMap: Map<String, String?> = emptyMap()
    private var sortJob: Job? = null

    private companion object {
        const val UNKNOWN_GENRE_ID = "unknown"
    }

    init {
        savedStateHandle.get<String>("genreId")?.let { genreId ->
            loadGenreDetails(genreId)
        } ?: run {
            _uiState.update { it.copy(error = "Genre ID not found", isLoadingGenreName = false, isLoadingSongs = false) }
        }
    }

    private data class ProcessingResult(
        val genre: Genre,
        val allSongs: List<Song>,
        val filters: ImmutableList<GenreFilter>,
        val selectedFilter: GenreFilter?,
        val songs: List<Song>,
        val sortedSongs: List<Song>,
        val sections: List<SectionData>,
        val flattened: List<GenreDetailListItem>,
        val sortOption: SortOption
    )

    private class ProcessedList(
        val songs: List<Song>,
        val sortedSongs: List<Song>,
        val sections: List<SectionData>,
        val flattened: List<GenreDetailListItem>
    )

    private fun loadGenreDetails(genreId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingGenreName = true, isLoadingSongs = true, error = null) }

            try {
                // Step 1: Fast load of the Genre object to stabilize the UI theme as early as possible.
                // This prevents a major recomposition (theme switch) mid-animation.
                val initialGenre = withContext(defaultDispatcher) {
                    findGenre(musicRepository.getGenres().first(), genreId)
                }

                if (initialGenre != null) {
                    _uiState.update { it.copy(genre = initialGenre, isLoadingGenreName = false) }
                }

                // Step 2: Heavy data processing for songs and sections
                val result = withContext(defaultDispatcher) {
                    val genres = musicRepository.getGenres().first()
                    val genre = initialGenre ?: findGenre(genres, genreId)
                        ?: Genre(
                            id = genreId,
                            name = genreId.replace("_", " ").replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }, 
                            lightColorHex = "#9E9E9E", onLightColorHex = "#000000",
                            darkColorHex = "#616161", onDarkColorHex = "#FFFFFF"
                        )

                    val genreSongs = musicRepository.getMusicByGenre(genre.name).first()
                    val filters = buildFilters(genre, genreSongs)
                    // A song tagged "House" opens the Dance & Electronic page on its House songs.
                    val selectedFilter = findRequestedFilter(genreId, genre, filters)
                    val songs = genreSongs.passing(selectedFilter, genre)
                    val artists = musicRepository.getArtists().first()
                    artistMap = artists.associate { it.name.trim().lowercase() to it.imageUrl }

                    val currentSort = _uiState.value.sortOption
                    val sections = buildDisplaySections(songs, currentSort)
                    val flattened = flattenSections(sections, artistMap)
                    val sorted = sortSongs(songs, currentSort)
                    
                    ProcessingResult(genre, genreSongs, filters, selectedFilter, songs, sorted, sections, flattened, currentSort)
                }

                allSongs = result.allSongs
                _uiState.update {
                    it.copy(
                        genre = result.genre,
                        filters = result.filters,
                        selectedFilter = result.selectedFilter,
                        songs = result.songs,
                        sortedSongs = result.sortedSongs,
                        displaySections = result.sections,
                        flattenedItems = result.flattened,
                        isLoadingGenreName = false,
                        isLoadingSongs = false
                    )
                }
                if (_uiState.value.sortOption != result.sortOption) rebuildList()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.update {
                    it.copy(
                        error = "Failed to load genre details: ${e.message}",
                        isLoadingGenreName = false,
                        isLoadingSongs = false
                    )
                }
            }
        }
    }

    /** The route may hold a card id, or the whole tag of a song such as "Pop/Rock; Pop". */
    private fun findGenre(genres: List<Genre>, idOrTag: String): Genre? {
        genres.find { it.id.equals(idOrTag, ignoreCase = true) }?.let { return it }

        val genresById = genres.associateBy { it.id }
        val tagGenre = GenreClassifier.Default.resolve(idOrTag)
        if (tagGenre.isUnknown) return genresById[UNKNOWN_GENRE_ID]
        return GenreClassifier.splitLabels(idOrTag).firstNotNullOfOrNull { label ->
            val key = genreKey(label)
            // A genre the user created has a card under its own name, which the catalog cannot know.
            val ownCard = genresById[key].takeIf { GenreClassifier.Default.tileFor(key)?.id != key }
            ownCard ?: GenreClassifier.Default.resolve(label).tiles
                .firstOrNull { tagGenre.belongsTo(it.id) && it.id in genresById }
                ?.let { genresById[it.id] }
        } ?: tagGenre.tiles.firstNotNullOfOrNull { genresById[it.id] }
    }

    private fun buildFilters(genre: Genre, songs: List<Song>): ImmutableList<GenreFilter> {
        if (genre.id == UNKNOWN_GENRE_ID) return persistentListOf()
        val guessedCount = songs.count { it.isGenreGuessed() }
        val subgenres = songs
            .flatMap { it.subgenresIn(genre) }
            // Spellings of an unlisted subgenre ("rap core", "Rap Core") share one filter.
            .groupBy { it.id }
            .map { (id, matches) -> GenreFilter.BySubgenre(id, matches.minOf { it.name }, matches.size) }
            // A filter that keeps every song would do nothing.
            .filter { it.songCount < songs.size }
            .sortedWith(compareByDescending<GenreFilter.BySubgenre> { it.songCount }.thenBy { it.name.lowercase() })
        return buildList {
            addAll(subgenres)
            if (guessedCount in 1 until songs.size) add(GenreFilter.Guessed(guessedCount))
        }.toImmutableList()
    }

    private fun findRequestedFilter(idOrTag: String, genre: Genre, filters: List<GenreFilter>): GenreFilter? {
        if (idOrTag.equals(genre.id, ignoreCase = true) || idOrTag == genre.name) return null
        val requested = GenreClassifier.Default.resolve(idOrTag).subgenres[genre.id]?.singleOrNull() ?: return null
        return filters.firstOrNull { it is GenreFilter.BySubgenre && it.id == requested.id }
    }

    private fun Song.subgenresIn(genre: Genre): List<Subgenre> =
        GenreClassifier.Default.resolve(this.genre).subgenres[genre.id].orEmpty()

    private fun Song.isGenreGuessed(): Boolean = GenreClassifier.Default.resolve(genre).isUnknown

    private fun List<Song>.passing(filter: GenreFilter?, genre: Genre): List<Song> = when (filter) {
        null -> this
        is GenreFilter.BySubgenre -> filter { song -> song.subgenresIn(genre).any { it.id == filter.id } }
        is GenreFilter.Guessed -> filter { it.isGenreGuessed() }
    }

    fun updateSortOption(newSort: SortOption) {
        if (_uiState.value.sortOption == newSort) return
        _uiState.update { it.copy(sortOption = newSort) }
        rebuildList()
    }

    /** Null shows every song of the genre again. */
    fun selectFilter(filter: GenreFilter?) {
        if (_uiState.value.selectedFilter == filter) return
        _uiState.update { it.copy(selectedFilter = filter) }
        rebuildList()
    }

    /** Regroups the songs after a change of order or filter. The last change wins. */
    private fun rebuildList() {
        val genre = _uiState.value.genre ?: return
        // Still loading: loadGenreDetails applies the newest order when it finishes.
        if (allSongs.isEmpty()) return
        sortJob?.cancel()
        sortJob = viewModelScope.launch {
            val sort = _uiState.value.sortOption
            val filter = _uiState.value.selectedFilter
            val songsSnapshot = allSongs
            val artistMapSnapshot = artistMap
            val result = withContext(defaultDispatcher) {
                val songs = songsSnapshot.passing(filter, genre)
                val sections = buildDisplaySections(songs, sort)
                ProcessedList(songs, sortSongs(songs, sort), sections, flattenSections(sections, artistMapSnapshot))
            }
            _uiState.update { current ->
                current.copy(
                    songs = result.songs,
                    sortedSongs = result.sortedSongs,
                    displaySections = result.sections,
                    flattenedItems = result.flattened
                )
            }
        }
    }

    private fun sortSongs(songs: List<Song>, sort: SortOption): List<Song> = when (sort) {
        SortOption.ARTIST -> songs.sortedBy { it.artist ?: "Unknown Artist" }
        SortOption.ALBUM -> songs.sortedBy { it.album ?: "Unknown Album" }
        SortOption.TITLE -> songs.sortedBy { it.title }
    }

    private fun flattenSections(sections: List<SectionData>, artistMap: Map<String, String?> = emptyMap()): List<GenreDetailListItem> {
        val items = mutableListOf<GenreDetailListItem>()
        sections.forEach { section ->
            when (section) {
                is SectionData.ArtistSection -> {
                    items.add(GenreDetailListItem.ArtistHeader(
                        key = "header_${section.id}", 
                        artistName = section.artistName,
                        artistImageUrl = artistMap[section.artistName.trim().lowercase()]
                    ))
                    section.albums.forEachIndexed { albumIndex, album ->
                        if (albumIndex > 0) {
                            items.add(GenreDetailListItem.Divider("divider_${section.id}_$albumIndex"))
                        }
                        
                        items.add(GenreDetailListItem.AlbumHeader("${section.id}_album_header_${album.name}", album, true))
                        items.add(GenreDetailListItem.Spacer("${section.id}_album_spacer_${album.name}", 10, true))
                        
                        album.songs.forEachIndexed { songIndex, song ->
                            items.add(GenreDetailListItem.SongItem(
                                key = "${section.id}_${album.name}_${song.id}",
                                song = song,
                                isFirstInAlbum = songIndex == 0,
                                isLastInAlbum = songIndex == album.songs.lastIndex,
                                isLastAlbumInSection = albumIndex == section.albums.lastIndex,
                                useArtistStyle = true
                            ))
                        }
                    }
                }
                is SectionData.AlbumSection -> {
                    val album = section.album
                    items.add(GenreDetailListItem.AlbumHeader("${section.id}_album_header_${album.name}", album, false))
                    items.add(GenreDetailListItem.Spacer("${section.id}_album_spacer_${album.name}", 10, true))
                    
                    album.songs.forEachIndexed { songIndex, song ->
                        items.add(GenreDetailListItem.SongItem(
                            key = "${section.id}_${song.id}",
                            song = song,
                            isFirstInAlbum = songIndex == 0,
                            isLastInAlbum = songIndex == album.songs.lastIndex,
                            isLastAlbumInSection = true,
                            useArtistStyle = false
                        ))
                    }
                }
                is SectionData.FlatList -> {
                    section.songs.forEach { song ->
                        items.add(GenreDetailListItem.SongItem(
                            key = "flat_${song.id}",
                            song = song,
                            isFirstInAlbum = false,
                            isLastInAlbum = false,
                            isLastAlbumInSection = false,
                            useArtistStyle = false
                        ))
                    }
                }
            }
            items.add(GenreDetailListItem.Spacer("section_spacer_${section.id}", 16))
        }
        return items
    }

    private fun buildDisplaySections(songs: List<Song>, sort: SortOption): List<SectionData> {
        return when (sort) {
            SortOption.ARTIST -> {
                val sorted = songs.sortedBy { it.artist ?: "Unknown Artist" }
                val grouped = sorted.groupBy { it.artist ?: "Unknown Artist" }
                grouped.map { (artist, artistSongs) ->
                    val albums = artistSongs.groupBy { it.album ?: "Unknown Album" }.map { (albumName, albumSongs) ->
                        val sortedAlbumSongs = albumSongs.sortedWith(
                            compareBy<Song> { it.discNumber ?: 1 }
                                .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                                .thenBy { it.title.lowercase() }
                        )
                        AlbumData(albumName, sortedAlbumSongs.firstOrNull()?.albumArtUriString, sortedAlbumSongs)
                    }
                    SectionData.ArtistSection("artist_$artist", artist, albums)
                }
            }
            SortOption.ALBUM -> {
                val sorted = songs.sortedBy { it.album ?: "Unknown Album" }
                val grouped = sorted.groupBy { it.album ?: "Unknown Album" }
                grouped.map { (album, albumSongs) ->
                    val sortedAlbumSongs = albumSongs.sortedWith(
                        compareBy<Song> { it.discNumber ?: 1 }
                            .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                            .thenBy { it.title.lowercase() }
                    )
                    SectionData.AlbumSection(
                        "album_$album",
                        AlbumData(album, sortedAlbumSongs.firstOrNull()?.albumArtUriString, sortedAlbumSongs)
                    )
                }
            }
            SortOption.TITLE -> {
                listOf(SectionData.FlatList(songs.sortedBy { it.title }))
            }
        }
    }
}

