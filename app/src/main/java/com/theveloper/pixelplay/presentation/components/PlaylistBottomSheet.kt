package com.theveloper.pixelplay.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MediumExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.presentation.components.player.PlayerCardOverlaySheet
import com.theveloper.pixelplay.presentation.components.subcomps.LibraryActionRow
import com.theveloper.pixelplay.presentation.viewmodel.PlaylistUiState
import com.theveloper.pixelplay.ui.theme.GoogleSansRounded
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlaylistBottomSheet(
    playlistUiState: PlaylistUiState,
    songs: List<Song>,
    onDismiss: () -> Unit,
    bottomBarHeight: Dp,
    hasActiveAiProviderApiKey: Boolean,
    hasCurrentSong: Boolean,
    observeSongs: (List<String>) -> Flow<List<Song>>,
    onCreatePlaylist: (name: String, songIds: List<String>) -> Unit,
    onAddOrRemoveSongFromPlaylists: (songId: String, playlistIds: List<String>, currentPlaylistId: String?) -> Unit,
    onAddSongsToPlaylists: (songIds: List<String>, playlistIds: List<String>) -> Unit,
    onShowAiPlaylistSheet: () -> Unit,
    onSendToast: (String) -> Unit,
    onClearMultiSelection: () -> Unit,
    modifier: Modifier = Modifier,
    currentPlaylistId: String? = null,
    isContainedInCard: Boolean = false
) {
    val playlistCreatedAndSongsAddedMessage = stringResource(R.string.playlist_sheet_created_and_songs_added)
    val setAiProviderApiKeyFirstMessage = stringResource(R.string.library_toast_set_ai_provider_api_key_first)
    val songAddedToPlaylistsMessage = stringResource(R.string.playlist_sheet_song_added_to_playlists)
    val commonSavedMessage = stringResource(R.string.common_saved)
    val saveActionText = stringResource(R.string.common_save)
    val internalStorageText = stringResource(R.string.playlist_sheet_internal_storage)

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { true }
    )

    var searchQuery by remember { mutableStateOf("") }
    val filteredPlaylists = remember(searchQuery, playlistUiState.playlists) {
        if (searchQuery.isBlank()) playlistUiState.playlists
        else playlistUiState.playlists.filter { it.name.contains(searchQuery, true) }
    }

    val selectedPlaylists = remember(songs) {
        mutableStateMapOf<String, Boolean>().apply {
            if (songs.size == 1) {
                // Single song: pre-select playlists containing it
                val songId = songs.first().id
                playlistUiState.playlists.forEach {
                    put(it.id, it.songIds.contains(songId))
                }
            } else {
                // Multiple songs: start empty (additive only)
                playlistUiState.playlists.forEach {
                    put(it.id, false)
                }
            }
        }
    }

    // One song: saving is allowed as soon as the selection differs from the current state, so the song
    // can also be removed from its last playlist. Several songs: additive only.
    val canSave = if (songs.size == 1) {
        val songId = songs.first().id
        playlistUiState.playlists.any { (selectedPlaylists[it.id] == true) != (songId in it.songIds) }
    } else {
        selectedPlaylists.values.any { it }
    }

    val alpha by animateFloatAsState(
        targetValue = if (canSave) 1f else 0.4f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "fab_alpha"
    )

    val sheetBody: @Composable () -> Unit = {
        Box(modifier = Modifier.fillMaxSize()) {

            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isContainedInCard) 18.dp else 26.dp,
                            vertical = 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                     Text(
                        if (songs.size > 1) {
                            stringResource(R.string.playlist_sheet_add_songs_title, songs.size)
                        } else {
                            stringResource(R.string.playlist_sheet_select_playlists)
                        },
                        style = if (isContainedInCard) {
                            MaterialTheme.typography.headlineSmall
                        } else {
                            MaterialTheme.typography.displaySmall
                        },
                        fontFamily = GoogleSansRounded
                    )
                }
                OutlinedTextField(
                    value = searchQuery,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        unfocusedTrailingIconColor = Color.Transparent,
                        focusedSupportingTextColor = Color.Transparent,
                    ),
                    onValueChange = { searchQuery = it },
                    label = { Text(stringResource(R.string.playlist_sheet_search_playlists_hint)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = CircleShape,
                    singleLine = true,
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) IconButton(onClick = {
                            searchQuery = ""
                        }) { Icon(Icons.Filled.Clear, stringResource(R.string.common_clear_search)) }
                    }
                )




                LibraryActionRow(
                    modifier = Modifier.padding(
                        top = 10.dp,
                        start = 10.dp,
                        end = 10.dp
                    ),
                    //currentPage = pagerState.currentPage,
                    onMainActionClick = {
                        showCreatePlaylistDialog = true
                    },
                    iconRotation = 0f,
                    showSortButton = false,
                    showImportButton = false,
                    onSortClick = { },
                    isPlaylistTab = true,
                    isFoldersTab = false,
                    currentFolder = null,
                    folderRootPath = "",
                    folderRootLabel = internalStorageText,
                    onFolderClick = { },
                    onNavigateBack = { }
                )

                Spacer(modifier = Modifier.height(8.dp))

                PlaylistContainer(
                    playlistUiState = playlistUiState,
                    isRefreshing = false,
                    onRefresh = { },
                    bottomBarHeight = bottomBarHeight,
                    hasCurrentSong = hasCurrentSong,
                    observeSongs = observeSongs,
                    isAddingToPlaylist = true,
                    currentSong = songs.firstOrNull() ?: Song.emptySong(), // Safe fallback
                    filteredPlaylists = filteredPlaylists,
                    selectedPlaylists = selectedPlaylists
                )

                if (showCreatePlaylistDialog) {
                    CreatePlaylistDialogRedesigned(
                        onDismiss = { showCreatePlaylistDialog = false },
                        onCreate = { name ->
                            // Pass all selected songs to the new playlist
                            onCreatePlaylist(name, songs.map { it.id })
                            showCreatePlaylistDialog = false
                            onDismiss() // Close sheet after creation + add
                            onSendToast(playlistCreatedAndSongsAddedMessage)
                        },
                        onGenerateClick = {
                            showCreatePlaylistDialog = false
                            if (hasActiveAiProviderApiKey) {
                                onShowAiPlaylistSheet()
                            } else {
                                onSendToast(setAiProviderApiKeyFirstMessage)
                            }
                        }
                    )
                }
            }

            MediumExtendedFloatingActionButton(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 18.dp, end = 8.dp)
                    .graphicsLayer {
                        this.alpha = alpha
                    },
                shape = CircleShape,
                onClick = {
                    if (!canSave) return@MediumExtendedFloatingActionButton

                    if (songs.size == 1) {
                        onAddOrRemoveSongFromPlaylists(
                            songs.first().id,
                            selectedPlaylists.filter { it.value }.keys.toList(),
                            currentPlaylistId
                        )
                    } else {
                        // Batch add
                        val selectedPlaylistIds = selectedPlaylists.filter { it.value }.keys.toList()
                        if (selectedPlaylistIds.isNotEmpty()) {
                            onAddSongsToPlaylists(
                                songs.map { it.id },
                                selectedPlaylistIds
                            )
                        }
                    }
                    onDismiss()
                    onSendToast(if (songs.size > 1) songAddedToPlaylistsMessage else commonSavedMessage)
                    onClearMultiSelection()
                },
                icon = { Icon(Icons.Rounded.Save, saveActionText) },
                text = { Text(if (songs.size > 1) stringResource(R.string.common_add) else saveActionText) },
            )
        }
    }

    if (isContainedInCard) {
        PlayerCardOverlaySheet(
            onDismissRequest = onDismiss,
            modifier = modifier,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            maxHeightFraction = 0.92f
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp)
            ) {
                sheetBody()
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            modifier = modifier,
            sheetState = sheetState,
            contentWindowInsets = { BottomSheetDefaults.modalWindowInsets } // Inset handling such as keyboard
        ) {
            sheetBody()
        }
    }
}
