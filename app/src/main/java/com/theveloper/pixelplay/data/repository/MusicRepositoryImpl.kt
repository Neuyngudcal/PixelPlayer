package com.theveloper.pixelplay.data.repository

// import kotlinx.coroutines.withContext // May not be needed for Flow transformations

// import kotlinx.coroutines.sync.withLock // May not be needed if directoryScanMutex logic changes

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Log

import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.data.repository.ArtistImageRepository
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import androidx.core.net.toUri
import com.theveloper.pixelplay.data.database.FavoritesDao
import com.theveloper.pixelplay.data.database.MusicDao
import com.theveloper.pixelplay.data.database.SearchHistoryDao
import com.theveloper.pixelplay.data.database.SearchHistoryEntity
import com.theveloper.pixelplay.data.database.SongEntity
import com.theveloper.pixelplay.data.database.toAlbum
import com.theveloper.pixelplay.data.database.toArtist
import com.theveloper.pixelplay.data.database.toSearchHistoryItem
import com.theveloper.pixelplay.data.database.toSong
import com.theveloper.pixelplay.data.model.Album
import com.theveloper.pixelplay.data.model.Artist
import com.theveloper.pixelplay.data.model.Genre
import com.theveloper.pixelplay.data.model.Lyrics
import com.theveloper.pixelplay.data.model.LyricsSourcePreference
import com.theveloper.pixelplay.data.model.MusicFolder
import com.theveloper.pixelplay.data.model.Playlist
import com.theveloper.pixelplay.data.model.SearchFilterType
import com.theveloper.pixelplay.data.model.SearchHistoryItem
import com.theveloper.pixelplay.data.model.SearchResultItem
import com.theveloper.pixelplay.data.model.SortOption
import com.theveloper.pixelplay.data.model.FolderSource
import com.theveloper.pixelplay.data.model.StorageFilter
import com.theveloper.pixelplay.data.preferences.PlaylistPreferencesRepository
import com.theveloper.pixelplay.data.preferences.UserPreferencesRepository
import com.theveloper.pixelplay.ui.theme.GenreThemeUtils
import com.theveloper.pixelplay.utils.DirectoryFilterUtils
import com.theveloper.pixelplay.utils.LogUtils
import com.theveloper.pixelplay.utils.StorageType
import com.theveloper.pixelplay.utils.StorageUtils
import com.theveloper.pixelplay.utils.toHexString
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import androidx.paging.filter
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CoroutineScope

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class MusicRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val playlistPreferencesRepository: PlaylistPreferencesRepository,
    private val searchHistoryDao: SearchHistoryDao,
    private val musicDao: MusicDao,
    private val lyricsRepository: LyricsRepository,
    private val songRepository: SongRepository,
    private val favoritesDao: FavoritesDao,
    private val artistImageRepository: ArtistImageRepository,
    private val folderTreeBuilder: FolderTreeBuilder
) : MusicRepository {

    companion object {
        /** Maximum number of search results to load at once to avoid memory issues with large libraries. */
        private const val SEARCH_RESULTS_LIMIT = 100
        private const val UNKNOWN_GENRE_NAME = "Unknown"
        private const val UNKNOWN_GENRE_ID = "unknown"
    }

    private val directoryScanMutex = Mutex()
    private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val defaultLibraryPagingConfig = PagingConfig(
        pageSize = 50,
        enablePlaceholders = true,
        maxSize = 250
    )
    // Tracks the active prefetch job so a new flow emission cancels the previous one.
    @Volatile private var prefetchJob: Job? = null
    @Volatile private var currentSongArtistPrefetchJob: Job? = null
    @Volatile private var currentSongArtistPrefetchSongId: Long? = null

    private val normalizedPathCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private fun normalizePath(path: String): String =
        normalizedPathCache.getOrPut(path) {
            runCatching { File(path).canonicalPath }.getOrElse { File(path).absolutePath }
        }

    private data class AllowedDirsCacheEntry(
        val allowedDirs: Set<String>,
        val blockedDirs: Set<String>,
        val allParentDirs: List<String>,
        val result: Pair<List<String>, Boolean>
    )

    @Volatile
    private var lastAllowedDirsCache: AllowedDirsCacheEntry? = null

    /** Cached directory filter — recomputed when allowed/blocked dirs preferences change or when the set of song folders changes. */
    data class CachedDirFilter(val allowedParentDirs: List<String> = emptyList(), val applyFilter: Boolean = false)

    private val directoryFilterFlow: Flow<CachedDirFilter>
        get() = combine(
            userPreferencesRepository.allowedDirectoriesFlow.distinctUntilChanged(),
            userPreferencesRepository.blockedDirectoriesFlow.distinctUntilChanged()
        ) { allowedDirs, blockedDirs ->
            val (allowedParentDirs, applyFilter) = computeAllowedDirs(allowedDirs, blockedDirs)
            CachedDirFilter(allowedParentDirs, applyFilter)
        }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cachedDirFilter: StateFlow<CachedDirFilter> = combine(
        userPreferencesRepository.allowedDirectoriesFlow,
        userPreferencesRepository.blockedDirectoriesFlow
    ) { allowed, blocked -> allowed to blocked }
        .flatMapLatest { (allowed, blocked) ->
            if (blocked.isEmpty()) {
                // No blocked dirs => no directory filter is applied. Avoid observing the
                // songs table at all in this (common) case.
                flowOf(CachedDirFilter(emptyList(), false))
            } else {
                // Recompute whenever the set of song folders changes (e.g. after a sync),
                // so the filter never freezes at a stale/empty snapshot. Previously this
                // was computed once, eagerly at construction — before the first sync — which
                // on some devices left allowedParentDirs empty while applyFilter stayed true,
                // making queue-building queries (getSongIdsSorted) return nothing and collapse
                // the playback queue to just the tapped song.
                musicDao.getDistinctParentDirectoriesFlow()
                    .distinctUntilChanged()
                    .map { parentDirs ->
                        val (dirs, apply) = DirectoryFilterUtils.computeAllowedParentDirs(
                            allowedDirs = allowed,
                            blockedDirs = blocked,
                            getAllParentDirs = { parentDirs },
                            normalizePath = ::normalizePath
                        )
                        CachedDirFilter(dirs, apply)
                    }
            }
        }
        .stateIn(repositoryScope, SharingStarted.Eagerly, CachedDirFilter())

    private fun List<Artist>.missingImageCandidates(): List<Pair<Long, String>> =
        asSequence()
            .filter { it.imageUrl == null && it.customImageUri.isNullOrBlank() && it.name.isNotBlank() }
            .map { it.id to it.name }
            .distinctBy { (_, name) -> name.trim().lowercase() }
            .toList()

    private fun shouldFilterDirsInMemory(allowedParentDirs: List<String>, applyFilter: Boolean): Boolean {
        return applyFilter && allowedParentDirs.size > MusicDao.SAFE_DIRECTORY_FILTER_BIND_LIMIT
    }

    private fun SongEntity.isAllowedByDirs(allowedDirSet: Set<String>): Boolean {
        return id < 0 || parentDirectoryPath in allowedDirSet
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getAudioFiles(): Flow<List<Song>> {
        return directoryFilterFlow.flatMapLatest { filter ->
            if (shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)) {
                val allowedDirSet = filter.allowedParentDirs.toHashSet()
                musicDao.getAllSongs(
                    allowedParentDirs = emptyList(),
                    applyDirectoryFilter = false
                ).map { entities ->
                    entities.filter { it.isAllowedByDirs(allowedDirSet) }.map { it.toSong() }
                }
            } else {
                musicDao.getAllSongs(
                    allowedParentDirs = filter.allowedParentDirs,
                    applyDirectoryFilter = filter.applyFilter
                ).map { entities ->
                    entities.map { it.toSong() }
                }
            }
        }.distinctUntilChanged().conflate().flowOn(Dispatchers.IO)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getPaginatedSongs(sortOption: SortOption, storageFilter: com.theveloper.pixelplay.data.model.StorageFilter): Flow<PagingData<Song>> {
        return songRepository.getPaginatedSongs(sortOption, storageFilter)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getPaginatedAlbums(
        sortOption: SortOption,
        storageFilter: StorageFilter,
        minTracks: Int
    ): Flow<PagingData<Album>> {
        return directoryFilterFlow.flatMapLatest { filter ->
            val filterInMemory = shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)
            val allowedAlbumIds = if (filterInMemory) {
                val allowedDirSet = filter.allowedParentDirs.toHashSet()
                musicDao.getAllSongs(emptyList(), false).first()
                    .asSequence()
                    .filter { it.isAllowedByDirs(allowedDirSet) }
                    .map { it.albumId }
                    .toHashSet()
            } else {
                null
            }
            Pager(
                config = defaultLibraryPagingConfig,
                pagingSourceFactory = {
                    musicDao.getAlbumsPaginated(
                        allowedParentDirs = if (filterInMemory) emptyList() else filter.allowedParentDirs,
                        applyDirectoryFilter = filter.applyFilter && !filterInMemory,
                        filterMode = storageFilter.toFilterMode(),
                        sortOrder = sortOption.storageKey,
                        minTracks = minTracks
                    )
                }
            ).flow.map { pagingData ->
                val filtered = if (allowedAlbumIds != null) {
                    pagingData.filter { it.id in allowedAlbumIds }
                } else {
                    pagingData
                }
                filtered.map { entity -> entity.toAlbum() }
            }
        }.flowOn(Dispatchers.IO)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getPaginatedArtists(
        sortOption: SortOption,
        storageFilter: StorageFilter
    ): Flow<PagingData<Artist>> {
        return directoryFilterFlow.flatMapLatest { filter ->
            val filterInMemory = shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)
            Pager(
                config = defaultLibraryPagingConfig,
                pagingSourceFactory = {
                    musicDao.getArtistsPaginated(
                        allowedParentDirs = if (filterInMemory) emptyList() else filter.allowedParentDirs,
                        applyDirectoryFilter = filter.applyFilter && !filterInMemory,
                        filterMode = storageFilter.toFilterMode(),
                        sortOrder = sortOption.storageKey
                    )
                }
            ).flow
        }.map { pagingData ->
            pagingData.map { entity -> entity.toArtist() }
        }.flowOn(Dispatchers.IO)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getPaginatedFavoriteSongs(sortOption: SortOption, storageFilter: StorageFilter): Flow<PagingData<Song>> {
        return songRepository.getPaginatedFavoriteSongs(sortOption, storageFilter)
    }

    override suspend fun getFavoriteSongsOnce(storageFilter: StorageFilter): List<Song> {
        return songRepository.getFavoriteSongsOnce(storageFilter)
    }

    override suspend fun getFavoriteSongsPage(
        limit: Int,
        offset: Int,
        sortOption: SortOption,
        storageFilter: StorageFilter
    ): List<Song> = withContext(Dispatchers.IO) {
        val filter = cachedDirFilter.value
        if (shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)) {
            val allowedDirSet = filter.allowedParentDirs.toHashSet()
            musicDao.getFavoriteSongsPage(
                allowedParentDirs = emptyList(),
                applyDirectoryFilter = false,
                sortOrder = sortOption.storageKey,
                filterMode = storageFilter.toFilterMode(),
                limit = Int.MAX_VALUE,
                offset = 0
            )
                .asSequence()
                .filter { it.isAllowedByDirs(allowedDirSet) }
                .drop(offset)
                .take(limit)
                .map { it.toSong() }
                .toList()
        } else {
            musicDao.getFavoriteSongsPage(
                allowedParentDirs = filter.allowedParentDirs,
                applyDirectoryFilter = filter.applyFilter,
                sortOrder = sortOption.storageKey,
                filterMode = storageFilter.toFilterMode(),
                limit = limit,
                offset = offset
            ).map { it.toSong() }
        }
    }

    override fun getFavoriteSongCountFlow(storageFilter: StorageFilter): Flow<Int> {
        return songRepository.getFavoriteSongCountFlow(storageFilter)
    }

    override fun getSongCountFlow(): Flow<Int> {
        return musicDao.getSongCount().distinctUntilChanged()
    }

    override fun getCloudSongCountFlow(): Flow<Int> {
        return musicDao.getCloudSongCount().distinctUntilChanged()
    }

    override suspend fun getRandomSongs(limit: Int): List<Song> = withContext(Dispatchers.IO) {
        val filter = cachedDirFilter.value
        if (shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)) {
            val allowedDirSet = filter.allowedParentDirs.toHashSet()
            musicDao.getAllSongs(emptyList(), false)
                .first()
                .asSequence()
                .filter { it.isAllowedByDirs(allowedDirSet) }
                .shuffled()
                .take(limit)
                .map { it.toSong() }
                .toList()
        } else {
            musicDao.getRandomSongs(limit, filter.allowedParentDirs, filter.applyFilter).map { it.toSong() }
        }
    }

    override suspend fun getSongsPage(
        limit: Int,
        offset: Int,
        sortOption: SortOption,
        storageFilter: StorageFilter
    ): List<Song> = withContext(Dispatchers.IO) {
        val filter = cachedDirFilter.value
        if (shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)) {
            val allowedDirSet = filter.allowedParentDirs.toHashSet()
            musicDao.getSongsPage(
                allowedParentDirs = emptyList(),
                applyDirectoryFilter = false,
                sortOrder = sortOption.storageKey,
                filterMode = storageFilter.toFilterMode(),
                limit = Int.MAX_VALUE,
                offset = 0
            )
                .asSequence()
                .filter { it.isAllowedByDirs(allowedDirSet) }
                .drop(offset)
                .take(limit)
                .map { it.toSong() }
                .toList()
        } else {
            musicDao.getSongsPage(
                allowedParentDirs = filter.allowedParentDirs,
                applyDirectoryFilter = filter.applyFilter,
                sortOrder = sortOption.storageKey,
                filterMode = storageFilter.toFilterMode(),
                limit = limit,
                offset = offset
            ).map { it.toSong() }
        }
    }

    override suspend fun getAlbumsPage(
        limit: Int,
        offset: Int,
        sortOption: SortOption,
        storageFilter: StorageFilter,
        minTracks: Int
    ): List<Album> = withContext(Dispatchers.IO) {
        val filter = cachedDirFilter.value
        if (shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)) {
            val allowedDirSet = filter.allowedParentDirs.toHashSet()
            val allowedAlbumIds = musicDao.getAllSongs(emptyList(), false)
                .first()
                .asSequence()
                .filter { it.isAllowedByDirs(allowedDirSet) }
                .map { it.albumId }
                .toHashSet()
            musicDao.getAlbumsPage(
                allowedParentDirs = emptyList(),
                applyDirectoryFilter = false,
                sortOrder = sortOption.storageKey,
                filterMode = storageFilter.toFilterMode(),
                minTracks = minTracks,
                limit = Int.MAX_VALUE,
                offset = 0
            )
                .asSequence()
                .filter { it.id in allowedAlbumIds }
                .drop(offset)
                .take(limit)
                .map { it.toAlbum() }
                .toList()
        } else {
            musicDao.getAlbumsPage(
                allowedParentDirs = filter.allowedParentDirs,
                applyDirectoryFilter = filter.applyFilter,
                sortOrder = sortOption.storageKey,
                filterMode = storageFilter.toFilterMode(),
                minTracks = minTracks,
                limit = limit,
                offset = offset
            ).map { it.toAlbum() }
        }
    }

    override suspend fun getArtistsPage(
        limit: Int,
        offset: Int,
        sortOption: SortOption,
        storageFilter: StorageFilter
    ): List<Artist> = withContext(Dispatchers.IO) {
        val filter = cachedDirFilter.value
        val filterInMemory = shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)
        musicDao.getArtistsPage(
            allowedParentDirs = if (filterInMemory) emptyList() else filter.allowedParentDirs,
            applyDirectoryFilter = filter.applyFilter && !filterInMemory,
            sortOrder = sortOption.storageKey,
            filterMode = storageFilter.toFilterMode(),
            limit = limit,
            offset = offset
        ).map { it.toArtist() }
    }

    override suspend fun getFirstPlayableSong(): Song? = withContext(Dispatchers.IO) {
        val allowedDirs = userPreferencesRepository.allowedDirectoriesFlow.first()
        val blockedDirs = userPreferencesRepository.blockedDirectoriesFlow.first()
        val (allowedParentDirs, applyDirectoryFilter) =
            computeAllowedDirs(allowedDirs, blockedDirs)
        if (shouldFilterDirsInMemory(allowedParentDirs, applyDirectoryFilter)) {
            val allowedDirSet = allowedParentDirs.toHashSet()
            musicDao.getSongsPage(
                allowedParentDirs = emptyList(),
                applyDirectoryFilter = false,
                sortOrder = SortOption.SongTitleAZ.storageKey,
                filterMode = 0,
                limit = Int.MAX_VALUE,
                offset = 0
            ).firstOrNull { it.isAllowedByDirs(allowedDirSet) }?.toSong()
        } else {
            musicDao.getFirstPlayableSong(
                allowedParentDirs = allowedParentDirs,
                applyDirectoryFilter = applyDirectoryFilter
            )?.toSong()
        }
    }

    /**
     * Compute allowed parent directories by subtracting blocked dirs from all known dirs.
     * Returns Pair(allowedDirs, applyFilter) for use with Room DAO filtered queries.
     */
    private suspend fun computeAllowedDirs(
        allowedDirs: Set<String>,
        blockedDirs: Set<String>
    ): Pair<List<String>, Boolean> {
        if (blockedDirs.isEmpty()) return Pair(emptyList(), false)
        val allParentDirs = musicDao.getDistinctParentDirectories()
        val cached = lastAllowedDirsCache
        if (cached != null &&
            cached.allowedDirs == allowedDirs &&
            cached.blockedDirs == blockedDirs &&
            cached.allParentDirs == allParentDirs
        ) {
            return cached.result
        }
        val computed = DirectoryFilterUtils.computeAllowedParentDirs(
            allowedDirs = allowedDirs,
            blockedDirs = blockedDirs,
            getAllParentDirs = { allParentDirs },
            normalizePath = ::normalizePath
        )
        lastAllowedDirsCache = AllowedDirsCacheEntry(
            allowedDirs = allowedDirs,
            blockedDirs = blockedDirs,
            allParentDirs = allParentDirs,
            result = computed
        )
        return computed
    }

    private fun StorageFilter.toFilterMode(): Int = when (this) {
        StorageFilter.ALL -> 0
        StorageFilter.OFFLINE -> 1
        StorageFilter.ONLINE -> 2
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getAlbums(storageFilter: StorageFilter, minTracks: Int): Flow<List<Album>> {
        return directoryFilterFlow.flatMapLatest { filter ->
            if (shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)) {
                val allowedDirSet = filter.allowedParentDirs.toHashSet()
                combine(
                    musicDao.getAlbums(emptyList(), false, storageFilter.toFilterMode(), minTracks),
                    musicDao.getAllSongs(emptyList(), false)
                ) { albums, songs ->
                    val allowedAlbumIds = songs
                        .asSequence()
                        .filter { it.isAllowedByDirs(allowedDirSet) }
                        .map { it.albumId }
                        .toHashSet()
                    albums.filter { it.id in allowedAlbumIds }.map { it.toAlbum() }
                }.distinctUntilChanged()
            } else {
                musicDao.getAlbums(filter.allowedParentDirs, filter.applyFilter, storageFilter.toFilterMode(), minTracks)
                    .map { entities -> entities.map { it.toAlbum() } }
                    .distinctUntilChanged()
            }
        }.conflate().flowOn(Dispatchers.IO)
    }

    override fun getAlbumById(id: Long): Flow<Album?> {
        return musicDao.getAlbumById(id).map { it?.toAlbum() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getArtists(storageFilter: StorageFilter): Flow<List<Artist>> {
        return directoryFilterFlow.flatMapLatest { filter ->
            val filterInMemory = shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)
            musicDao.getArtistsWithSongCountsFiltered(
                allowedParentDirs = if (filterInMemory) emptyList() else filter.allowedParentDirs,
                applyDirectoryFilter = filter.applyFilter && !filterInMemory,
                filterMode = storageFilter.toFilterMode()
            )
                .distinctUntilChanged()
                .map { entities ->
                    val artists = entities.map { it.toArtist() }
                    // Trigger prefetch for missing images (non-blocking)
                    val missingImages = artists.missingImageCandidates()
                    if (missingImages.isNotEmpty()) {
                        // Cancel any in-flight prefetch before starting a new one — the flow
                        // can emit multiple times during sync, and concurrent launches would
                        // create N × artist-count coroutines simultaneously.
                        prefetchJob?.cancel()
                        prefetchJob = repositoryScope.launch {
                            artistImageRepository.prefetchArtistImages(missingImages)
                        }
                    }
                    artists
                }
        }.conflate().flowOn(Dispatchers.IO)
    }

    override fun getSongsForAlbum(albumId: Long): Flow<List<Song>> {
        return musicDao.getSongsByAlbumId(albumId).map { entities ->
            entities.map { it.toSong() }.sortedBy { it.trackNumber }
        }.flowOn(Dispatchers.IO)
    }

    override fun getArtistById(artistId: Long): Flow<Artist?> {
        return musicDao.getArtistById(artistId).map { it?.toArtist() }
    }

    override suspend fun getArtistIdByName(name: String): Long? = withContext(Dispatchers.IO) {
        musicDao.getArtistIdByName(name)
    }

    override fun getArtistsForSong(songId: Long): Flow<List<Artist>> {
        return musicDao.getArtistsForSong(songId)
            .map { entities -> entities.map { it.toArtist() } }
            .distinctUntilChanged()
            .onEach { artists ->
                val missingImages = artists.missingImageCandidates()
                if (missingImages.isNotEmpty()) {
                    val isNewSong = currentSongArtistPrefetchSongId != songId
                    if (isNewSong) {
                        currentSongArtistPrefetchJob?.cancel()
                        currentSongArtistPrefetchSongId = songId
                    } else if (currentSongArtistPrefetchJob?.isActive == true) {
                        // Room re-emits as artist rows are updated; keep the current song batch
                        // alive so one successful image write does not cancel the remaining fetches.
                        return@onEach
                    }

                    currentSongArtistPrefetchJob = repositoryScope.launch {
                        artistImageRepository.prefetchArtistImages(missingImages)
                    }
                }
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getSongsForArtist(artistId: Long): Flow<List<Song>> {
        return musicDao.getSongsForArtist(artistId).map { entities ->
            entities.map { it.toSong() }
        }.flowOn(Dispatchers.IO)
    }

    override suspend fun getAllUniqueAudioDirectories(): Set<String> = withContext(Dispatchers.IO) {
        LogUtils.d(this, "getAllUniqueAudioDirectories")
        directoryScanMutex.withLock {
            val directories = mutableSetOf<String>()
            val projection = arrayOf(MediaStore.Audio.Media.DATA)
            val selection = "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DATA} LIKE '%.m4a' OR ${MediaStore.Audio.Media.DATA} LIKE '%.flac')"
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection, selection, null, null
            )?.use { c ->
                val dataColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                while (c.moveToNext()) {
                    File(c.getString(dataColumn)).parent?.let { directories.add(it) }
                }
            }
            LogUtils.i(this, "Found ${directories.size} unique audio directories")
            return@withLock directories
        }
    }

    override fun getAllUniqueAlbumArtUris(): Flow<List<Uri>> {
        return musicDao.getAllUniqueAlbumArtUrisFromSongs().map { uriStrings ->
            uriStrings.mapNotNull { it.toUri() }
        }.flowOn(Dispatchers.IO)
    }

    // --- Métodos de Búsqueda ---

    override fun searchSongs(query: String, titleOnly: Boolean): Flow<List<Song>> {
        if (query.isBlank()) return flowOf(emptyList())
        return directoryFilterFlow.flatMapLatest { filter ->
            if (shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)) {
                val allowedDirSet = filter.allowedParentDirs.toHashSet()
                musicDao.searchSongsLimited(
                    query = query,
                    allowedParentDirs = emptyList(),
                    applyDirectoryFilter = false,
                    limit = Int.MAX_VALUE,
                    titleOnly = titleOnly
                ).map { entities ->
                    entities
                        .asSequence()
                        .filter { it.isAllowedByDirs(allowedDirSet) }
                        .take(SEARCH_RESULTS_LIMIT)
                        .map { it.toSong() }
                        .toList()
                }
            } else {
                musicDao.searchSongsLimited(
                    query = query,
                    allowedParentDirs = filter.allowedParentDirs,
                    applyDirectoryFilter = filter.applyFilter,
                    limit = SEARCH_RESULTS_LIMIT,
                    titleOnly = titleOnly
                ).map { entities ->
                    entities.map { it.toSong() }
                }
            }
        }.flowOn(Dispatchers.IO)
    }


    override fun searchAlbums(query: String, minTracks: Int): Flow<List<Album>> {
        if (query.isBlank()) return flowOf(emptyList())
        return musicDao.searchAlbums(query, emptyList(), false, minTracks).map { entities ->
            entities.map { it.toAlbum() }
        }.flowOn(Dispatchers.IO)
    }

    override fun searchArtists(query: String): Flow<List<Artist>> {
        if (query.isBlank()) return flowOf(emptyList())
        return musicDao.searchArtists(query, emptyList(), false).map { entities ->
            entities.map { it.toArtist() }
        }.flowOn(Dispatchers.IO)
    }

    override suspend fun searchPlaylists(query: String): List<Playlist> {
        if (query.isBlank()) return emptyList()
        return playlistPreferencesRepository.userPlaylistsFlow.first()
            .filter { playlist ->
                playlist.name.contains(query, ignoreCase = true)
            }
    }

    override fun searchAll(query: String, filterType: SearchFilterType): Flow<List<SearchResultItem>> {
        if (query.isBlank()) return flowOf(emptyList())
        val playlistsFlow = flow { emit(searchPlaylists(query)) }

        return combine(
            userPreferencesRepository.minTracksPerAlbumFlow
        ) { (minTracks) ->
            minTracks
        }.flatMapLatest { minTracks ->
            when (filterType) {
                SearchFilterType.ALL -> {
                    combine(
                        searchSongs(query),
                        searchAlbums(query, minTracks),
                        searchArtists(query),
                        playlistsFlow
                    ) { songs, albums, artists, playlists ->
                        mutableListOf<SearchResultItem>().apply {
                            songs.forEach { add(SearchResultItem.SongItem(it)) }
                            albums.forEach { add(SearchResultItem.AlbumItem(it)) }
                            artists.forEach { add(SearchResultItem.ArtistItem(it)) }
                            playlists.forEach { add(SearchResultItem.PlaylistItem(it)) }
                        }
                    }
                }
                SearchFilterType.SONGS -> searchSongs(query, titleOnly = true).map { songs -> songs.map { SearchResultItem.SongItem(it) } }
                SearchFilterType.ALBUMS -> searchAlbums(query, minTracks).map { albums -> albums.map { SearchResultItem.AlbumItem(it) } }
                SearchFilterType.ARTISTS -> searchArtists(query).map { artists -> artists.map { SearchResultItem.ArtistItem(it) } }
                SearchFilterType.PLAYLISTS -> playlistsFlow.map { playlists -> playlists.map { SearchResultItem.PlaylistItem(it) } }
            }
        }.flowOn(Dispatchers.Default)
    }

    override suspend fun addSearchHistoryItem(query: String) {
        withContext(Dispatchers.IO) {
            searchHistoryDao.deleteByQuery(query)
            searchHistoryDao.insert(SearchHistoryEntity(query = query, timestamp = System.currentTimeMillis()))
        }
    }

    override suspend fun getRecentSearchHistory(limit: Int): List<SearchHistoryItem> {
        return withContext(Dispatchers.IO) {
            searchHistoryDao.getRecentSearches(limit).map { it.toSearchHistoryItem() }
        }
    }

    override suspend fun deleteSearchHistoryItemByQuery(query: String) {
        withContext(Dispatchers.IO) {
            searchHistoryDao.deleteByQuery(query)
        }
    }

    override suspend fun clearSearchHistory() {
        withContext(Dispatchers.IO) {
            searchHistoryDao.clearAll()
        }
    }

    override fun getMusicByGenre(genreId: String): Flow<List<Song>> {
        return combine(
            userPreferencesRepository.mockGenresEnabledFlow.distinctUntilChanged(),
            directoryFilterFlow
        ) { mockEnabled, filter ->
            mockEnabled to filter
        }.flatMapLatest { (mockEnabled, filter) ->
            val genreName = if (mockEnabled) "Mock" else genreId
            val filterInMemory = shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)
            val daoDirs = if (filterInMemory) emptyList() else filter.allowedParentDirs
            val daoApply = filter.applyFilter && !filterInMemory
            val rawFlow = if (genreName.equals("unknown", ignoreCase = true)) {
                musicDao.getSongsWithNullGenre(
                    allowedParentDirs = daoDirs,
                    applyDirectoryFilter = daoApply
                )
            } else {
                // getSongsByGenreContaining uses a LIKE query so that a song stored as
                // "Rock, Pop" is returned when browsing either "Rock" or "Pop".
                musicDao.getSongsByGenreContaining(
                    genreName = genreName,
                    genrePrefix = "$genreName,%",          // "Rock,..." / "Rock, ..."
                    genreSuffixWithSpace = "%, $genreName", // "..., Rock"
                    genreSuffix = "%,$genreName",          // "...,Rock"
                    genreMiddleWithSpace = "%, $genreName,%", // "..., Rock,..."
                    genreMiddle = "%,$genreName,%",        // "...,Rock,..."
                    allowedParentDirs = daoDirs,
                    applyDirectoryFilter = daoApply
                )
            }
            if (filterInMemory) {
                val allowedDirSet = filter.allowedParentDirs.toHashSet()
                rawFlow.map { entities -> entities.filter { it.isAllowedByDirs(allowedDirSet) } }
            } else {
                rawFlow
            }
        }.map { entities ->
            entities.map { it.toSong() }
        }.flowOn(Dispatchers.IO)
    }

    override fun getSongsByIds(songIds: List<String>): Flow<List<Song>> {
        if (songIds.isEmpty()) return flowOf(emptyList())
        val longIds = songIds.mapNotNull { it.toLongOrNull() }
        if (longIds.isEmpty()) return flowOf(emptyList())
        return querySongsByIdsSafely(
            songIds = longIds,
            allowedParentDirs = emptyList(),
            applyDirectoryFilter = false
        ).map { entities ->
            val songMap = entities.associate { it.id.toString() to it.toSong() }
            // Preserve the requested order
            songIds.mapNotNull { songMap[it] }
        }.flowOn(Dispatchers.IO)
    }

    internal fun querySongsByIdsSafely(
        songIds: List<Long>,
        allowedParentDirs: List<String>,
        applyDirectoryFilter: Boolean
    ): Flow<List<SongEntity>> {
        if (songIds.isEmpty()) return flowOf(emptyList())
        val distinctIds = songIds.distinct()
        val shouldFilterInMemory = applyDirectoryFilter &&
            allowedParentDirs.size > MusicDao.SAFE_DIRECTORY_FILTER_BIND_LIMIT
        val effectiveAllowedDirs = if (shouldFilterInMemory) emptyList() else allowedParentDirs
        val effectiveApplyFilter = applyDirectoryFilter && !shouldFilterInMemory
        val maxBatchSize = if (effectiveApplyFilter) {
            (MusicDao.SAFE_IN_CLAUSE_BATCH_SIZE - effectiveAllowedDirs.size).coerceAtLeast(1)
        } else {
            MusicDao.SAFE_IN_CLAUSE_BATCH_SIZE
        }
        val chunks = distinctIds.chunked(maxBatchSize)
        val baseFlow = if (chunks.size == 1) {
            musicDao.getSongsByIds(chunks[0], effectiveAllowedDirs, effectiveApplyFilter)
        } else {
            combine(
                chunks.map { chunk ->
                    musicDao.getSongsByIds(chunk, effectiveAllowedDirs, effectiveApplyFilter)
                }
            ) { results ->
                results.flatMap { it }
            }
        }
        if (!shouldFilterInMemory) return baseFlow
        val allowedDirSet = allowedParentDirs.toHashSet()
        return baseFlow.map { entities ->
            entities.filter { it.id < 0 || it.parentDirectoryPath in allowedDirSet }
        }
    }

    override suspend fun getSongByPath(path: String): Song? {
        return withContext(Dispatchers.IO) {
            musicDao.getSongByPath(path)?.toSong()
        }
    }

    override suspend fun invalidateCachesDependentOnAllowedDirectories() {
        Log.i("MusicRepo", "invalidateCachesDependentOnAllowedDirectories called. Reactive flows will update automatically.")
    }

    // Implementación de las nuevas funciones suspend para carga única
    override suspend fun getAllSongsOnce(): List<Song> = withContext(Dispatchers.IO) {
        val allowedDirs = userPreferencesRepository.allowedDirectoriesFlow.first()
        val blockedDirs = userPreferencesRepository.blockedDirectoriesFlow.first()
        val (allowedParentDirs, applyDirectoryFilter) =
            computeAllowedDirs(allowedDirs, blockedDirs)
        if (shouldFilterDirsInMemory(allowedParentDirs, applyDirectoryFilter)) {
            val allowedDirSet = allowedParentDirs.toHashSet()
            musicDao.getAllSongs(
                allowedParentDirs = emptyList(),
                applyDirectoryFilter = false
            ).first().filter { it.isAllowedByDirs(allowedDirSet) }.map { it.toSong() }
        } else {
            musicDao.getAllSongs(
                allowedParentDirs = allowedParentDirs,
                applyDirectoryFilter = applyDirectoryFilter
            ).first().map { it.toSong() }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getDistinctAlbumArtSongs(): Flow<List<Song>> {
        return directoryFilterFlow.flatMapLatest { filter ->
            if (shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)) {
                val allowedDirSet = filter.allowedParentDirs.toHashSet()
                musicDao.getDistinctAlbumArtSongs(
                    allowedParentDirs = emptyList(),
                    applyDirectoryFilter = false
                ).map { entities ->
                    entities.filter { it.isAllowedByDirs(allowedDirSet) }
                }
            } else {
                musicDao.getDistinctAlbumArtSongs(
                    allowedParentDirs = filter.allowedParentDirs,
                    applyDirectoryFilter = filter.applyFilter
                )
            }
        }.map { entities ->
            entities.map { it.toSong() }
        }.distinctUntilChanged().flowOn(Dispatchers.IO)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getHomeMixPreviewSongs(limit: Int): Flow<List<Song>> {
        return directoryFilterFlow.flatMapLatest { filter ->
            if (shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)) {
                val allowedDirSet = filter.allowedParentDirs.toHashSet()
                musicDao.getAllSongs(
                    allowedParentDirs = emptyList(),
                    applyDirectoryFilter = false
                ).map { entities ->
                    entities
                        .asSequence()
                        .filter { it.isAllowedByDirs(allowedDirSet) }
                        .sortedWith(compareByDescending<SongEntity> { it.dateAdded }.thenByDescending { it.id })
                        .take(limit)
                        .toList()
                }
            } else {
                musicDao.getHomeMixPreviewSongs(
                    limit = limit,
                    allowedParentDirs = filter.allowedParentDirs,
                    applyDirectoryFilter = filter.applyFilter
                )
            }
        }.map { entities ->
            entities.map { it.toSong() }
        }.distinctUntilChanged().flowOn(Dispatchers.IO)
    }

    override suspend fun getAllAlbumsOnce(storageFilter: StorageFilter, minTracks: Int): List<Album> = withContext(Dispatchers.IO) {
        val filter = cachedDirFilter.value
        if (shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)) {
            val allowedDirSet = filter.allowedParentDirs.toHashSet()
            val allowedAlbumIds = musicDao.getAllSongs(emptyList(), false)
                .first()
                .asSequence()
                .filter { it.isAllowedByDirs(allowedDirSet) }
                .map { it.albumId }
                .toHashSet()
            musicDao.getAlbumsPage(
                allowedParentDirs = emptyList(),
                applyDirectoryFilter = false,
                sortOrder = SortOption.AlbumTitleAZ.storageKey,
                filterMode = storageFilter.toFilterMode(),
                minTracks = minTracks,
                limit = Int.MAX_VALUE,
                offset = 0
            ).filter { it.id in allowedAlbumIds }.map { it.toAlbum() }
        } else {
            musicDao.getAlbumsPage(
                allowedParentDirs = filter.allowedParentDirs,
                applyDirectoryFilter = filter.applyFilter,
                sortOrder = SortOption.AlbumTitleAZ.storageKey,
                filterMode = storageFilter.toFilterMode(),
                minTracks = minTracks,
                limit = Int.MAX_VALUE,
                offset = 0
            ).map { it.toAlbum() }
        }
    }

    override suspend fun getAllArtistsOnce(): List<Artist> = withContext(Dispatchers.IO) {
        val filter = cachedDirFilter.value
        val filterInMemory = shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)
        musicDao.getArtistsWithSongCountsFiltered(
            allowedParentDirs = if (filterInMemory) emptyList() else filter.allowedParentDirs,
            applyDirectoryFilter = filter.applyFilter && !filterInMemory,
            filterMode = StorageFilter.ALL.toFilterMode()
        ).first().map { it.toArtist() }
    }

    override suspend fun setFavoriteStatus(songId: String, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        val id = songId.toLongOrNull() ?: return@withContext
        if (isFavorite) {
            favoritesDao.setFavorite(
                com.theveloper.pixelplay.data.database.FavoritesEntity(
                    songId = id,
                    isFavorite = true
                )
            )
        } else {
            favoritesDao.removeFavorite(id)
        }
    }

    override suspend fun getFavoriteSongIdsOnce(): Set<String> = withContext(Dispatchers.IO) {
        favoritesDao.getFavoriteSongIdsOnce()
            .map { it.toString() }
            .toSet()
    }

    override fun getFavoriteSongIdsFlow(): Flow<Set<String>> {
        return favoritesDao.getFavoriteSongIds()
            .map { ids -> ids.asSequence().map(Long::toString).toSet() }
            .distinctUntilChanged()
    }

    override suspend fun toggleFavoriteStatus(songId: String): Boolean = withContext(Dispatchers.IO) {
        val id = songId.toLongOrNull() ?: return@withContext false
        val isFav = favoritesDao.isFavorite(id) ?: false
        val newFav = !isFav
        setFavoriteStatus(songId, newFav)
        return@withContext newFav
    }

    override fun getSong(songId: String): Flow<Song?> {
        val longId = songId.toLongOrNull() ?: return flowOf(null)
        return musicDao.getSongById(longId).map { it?.toSong() }.flowOn(Dispatchers.IO)
    }

    override fun getGenres(): Flow<List<Genre>> {
        return directoryFilterFlow.flatMapLatest { filter ->
            val genreFlow = if (shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)) {
                val allowedDirSet = filter.allowedParentDirs.toHashSet()
                musicDao.getAllSongs(emptyList(), false).map { entities ->
                    val allowedSongs = entities.filter { it.isAllowedByDirs(allowedDirSet) }
                    val names = allowedSongs
                        .mapNotNull { it.genre?.takeIf { g -> g.isNotEmpty() } }
                        .distinct()
                        .sorted()
                    val hasUnknown = allowedSongs.any { it.genre.isNullOrEmpty() }
                    names to hasUnknown
                }
            } else {
                combine(
                    musicDao.getUniqueGenres(
                        allowedParentDirs = filter.allowedParentDirs,
                        applyDirectoryFilter = filter.applyFilter
                    ),
                    musicDao.hasUnknownGenre(
                        allowedParentDirs = filter.allowedParentDirs,
                        applyDirectoryFilter = filter.applyFilter
                    )
                ) { genreNames, hasUnknown ->
                    genreNames to hasUnknown
                }
            }
            genreFlow.map { (genreNames, hasUnknown) ->
                val knownGenres = genreNames
                    .asSequence()
                    .flatMap { raw -> raw.split(",") } // split "Rock, Pop" → ["Rock", "Pop"]
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .map { buildGenre(it) }
                    .distinctBy { it.id }
                    .sortedBy { it.name.lowercase() }
                    .toList()
                val unknownAlreadyPresent = knownGenres.any { it.id == UNKNOWN_GENRE_ID }
                if (hasUnknown && !unknownAlreadyPresent) {
                    knownGenres + buildGenre(UNKNOWN_GENRE_NAME)
                } else {
                    knownGenres
                }
            }
        }.conflate().flowOn(Dispatchers.IO)
    }

    private fun buildGenre(genreName: String): Genre {
        val id = if (genreName.equals(UNKNOWN_GENRE_NAME, ignoreCase = true)) {
            UNKNOWN_GENRE_ID
        } else {
            genreName
                .lowercase()
                .replace(" ", "_")
                .replace("/", "_")
        }
        val lightThemeColor = GenreThemeUtils.getGenreThemeColor(id, isDark = false)
        val darkThemeColor = GenreThemeUtils.getGenreThemeColor(id, isDark = true)
        return Genre(
            id = id,
            name = genreName,
            lightColorHex = lightThemeColor.container.toHexString(),
            onLightColorHex = lightThemeColor.onContainer.toHexString(),
            darkColorHex = darkThemeColor.container.toHexString(),
            onDarkColorHex = darkThemeColor.onContainer.toHexString()
        )
    }

    override suspend fun getLyrics(
        song: Song,
        sourcePreference: LyricsSourcePreference,
        forceRefresh: Boolean
    ): Lyrics? {
        return lyricsRepository.getLyrics(song, sourcePreference, forceRefresh)
    }

    override suspend fun getStoredLyrics(song: Song): Pair<Lyrics, String>? {
        return lyricsRepository.getStoredLyrics(song)
    }

    /**
     * Obtiene la letra de una canción desde la API de LRCLIB, la persiste en la base de datos
     * y la devuelve como un objeto Lyrics parseado.
     *
     * @param song La canción para la cual se buscará la letra.
     * @return Un objeto Result que contiene el objeto Lyrics si se encontró, o un error.
     */
    override suspend fun getLyricsFromRemote(song: Song): Result<Pair<Lyrics, String>> {
        return lyricsRepository.fetchFromRemote(song)
    }

    override suspend fun searchRemoteLyrics(song: Song): Result<Pair<String, List<LyricsSearchResult>>> {
        return lyricsRepository.searchRemote(song)
    }

    override suspend fun searchRemoteLyricsByQuery(title: String, artist: String?): Result<Pair<String, List<LyricsSearchResult>>> {
        return lyricsRepository.searchRemoteByQuery(title, artist)
    }

    override suspend fun updateLyrics(songId: Long, lyrics: String) {
        lyricsRepository.updateLyrics(songId, lyrics)
    }

    override suspend fun resetLyrics(songId: Long) {
        lyricsRepository.resetLyrics(songId)
    }

    override suspend fun resetAllLyrics() {
        lyricsRepository.resetAllLyrics()
    }

    override fun getMusicFolders(storageFilter: StorageFilter): Flow<List<MusicFolder>> {
        return combine(
            userPreferencesRepository.allowedDirectoriesFlow.distinctUntilChanged(),
            userPreferencesRepository.blockedDirectoriesFlow.distinctUntilChanged(),
            userPreferencesRepository.isFolderFilterActiveFlow.distinctUntilChanged(),
            userPreferencesRepository.foldersSourceFlow.distinctUntilChanged()
        ) { allowedDirs, blockedDirs, isFolderFilterActive, folderSource ->
            FolderFlowConfig(
                allowedDirs = allowedDirs,
                blockedDirs = blockedDirs,
                isFolderFilterActive = isFolderFilterActive,
                folderSource = folderSource
            )
        }.distinctUntilChanged().flatMapLatest { config ->
            val (allowedParentDirs, applyDirectoryFilter) = computeAllowedDirs(
                allowedDirs = config.allowedDirs,
                blockedDirs = config.blockedDirs
            )
            val filterInMemory = shouldFilterDirsInMemory(allowedParentDirs, applyDirectoryFilter)
            val allowedDirSet = if (filterInMemory) allowedParentDirs.toHashSet() else emptySet()
            musicDao.getFolderSongs(
                allowedParentDirs = if (filterInMemory) emptyList() else allowedParentDirs,
                applyDirectoryFilter = applyDirectoryFilter && !filterInMemory,
                filterMode = storageFilter.toFilterMode()
            ).map { folderSongs ->
                val filteredFolderSongs = if (filterInMemory) {
                    folderSongs.filter { it.id < 0 || it.parentDirectoryPath in allowedDirSet }
                } else {
                    folderSongs
                }
                folderTreeBuilder.buildFolderTree(
                    folderSongs = filteredFolderSongs,
                    allowedDirs = config.allowedDirs,
                    blockedDirs = config.blockedDirs,
                    isFolderFilterActive = config.isFolderFilterActive,
                    folderSource = config.folderSource,
                    context = context
                )
            }
        }.conflate().flowOn(Dispatchers.IO)
    }

    private data class FolderFlowConfig(
        val allowedDirs: Set<String>,
        val blockedDirs: Set<String>,
        val isFolderFilterActive: Boolean,
        val folderSource: FolderSource
    )

    override suspend fun deleteById(id: Long) {
        musicDao.deleteById(id)
    }

    override suspend fun getSongIdsSorted(
        sortOption: SortOption,
        storageFilter: com.theveloper.pixelplay.data.model.StorageFilter
    ): List<Long> = withContext(Dispatchers.IO) {
        val filter = cachedDirFilter.value
        if (shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)) {
            val allowedDirSet = filter.allowedParentDirs.toHashSet()
            musicDao.getSongsPage(
                allowedParentDirs = emptyList(),
                applyDirectoryFilter = false,
                sortOrder = sortOption.storageKey,
                filterMode = storageFilter.toFilterMode(),
                limit = Int.MAX_VALUE,
                offset = 0
            ).asSequence().filter { it.isAllowedByDirs(allowedDirSet) }.map { it.id }.toList()
        } else {
            musicDao.getSongIdsSorted(
                allowedParentDirs = filter.allowedParentDirs,
                applyDirectoryFilter = filter.applyFilter,
                sortOrder = sortOption.storageKey,
                filterMode = storageFilter.toFilterMode()
            )
        }
    }

    override suspend fun getFavoriteSongIdsSorted(
        sortOption: SortOption,
        storageFilter: com.theveloper.pixelplay.data.model.StorageFilter
    ): List<Long> = withContext(Dispatchers.IO) {
        val filter = cachedDirFilter.value
        if (shouldFilterDirsInMemory(filter.allowedParentDirs, filter.applyFilter)) {
            val allowedDirSet = filter.allowedParentDirs.toHashSet()
            musicDao.getFavoriteSongsPage(
                allowedParentDirs = emptyList(),
                applyDirectoryFilter = false,
                sortOrder = sortOption.storageKey,
                filterMode = storageFilter.toFilterMode(),
                limit = Int.MAX_VALUE,
                offset = 0
            ).asSequence().filter { it.isAllowedByDirs(allowedDirSet) }.map { it.id }.toList()
        } else {
            musicDao.getFavoriteSongIdsSorted(
                allowedParentDirs = filter.allowedParentDirs,
                applyDirectoryFilter = filter.applyFilter,
                sortOrder = sortOption.storageKey,
                filterMode = storageFilter.toFilterMode()
            )
        }
    }

    override suspend fun getSongIdByContentUri(contentUri: String): Long? =
        withContext(Dispatchers.IO) {
            musicDao.getSongIdByContentUri(contentUri)
        }
}
