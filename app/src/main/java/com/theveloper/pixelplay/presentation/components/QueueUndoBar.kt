package com.theveloper.pixelplay.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import com.theveloper.pixelplay.ui.theme.ShapeCache
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Immutable
data class QueueUndoBarState(
    val isVisible: Boolean = false,
    val removedSongTitle: String = ""
)

@Composable
internal fun collectQueueUndoBarState(playerViewModel: PlayerViewModel): State<QueueUndoBarState> =
    remember(playerViewModel) {
        playerViewModel.playerUiState
            .map { state ->
                QueueUndoBarState(
                    isVisible = state.showQueueItemUndoBar,
                    removedSongTitle = state.lastRemovedQueueSong?.title.orEmpty()
                )
            }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = QueueUndoBarState())

/** Offers to put back the song that was just removed from the queue. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun QueueUndoBar(
    state: QueueUndoBarState,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMaterialTheme.current
    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = state.isVisible,
        modifier = modifier,
        enter = fadeIn(motionScheme.defaultEffectsSpec()) +
            slideInVertically(motionScheme.defaultSpatialSpec()) { it },
        exit = fadeOut(motionScheme.defaultEffectsSpec()) +
            slideOutVertically(motionScheme.defaultSpatialSpec()) { it }
    ) {
        Surface(
            shape = ShapeCache.smooth16,
            color = colors.inverseSurface,
            tonalElevation = 6.dp,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.removedSongTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inverseOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.queue_song_removed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inverseOnSurface.copy(alpha = 0.7f)
                )
                TextButton(onClick = onUndo) {
                    Text(
                        text = stringResource(R.string.common_undo),
                        color = colors.inversePrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
