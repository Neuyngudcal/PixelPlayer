package com.theveloper.pixelplay.presentation.components.lyrics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.model.Lyrics
import com.theveloper.pixelplay.presentation.components.player.PlayerCardOverlayDialog

/** Asks whether to export the synced or the plain version of [lyrics]. */
@Composable
internal fun SaveLyricsDialog(
    lyrics: Lyrics,
    onSave: (preferSynced: Boolean) -> Unit,
    onDismissRequest: () -> Unit,
    isContainedInCard: Boolean = false
) {
    val options: @Composable () -> Unit = {
        if (!lyrics.synced.isNullOrEmpty()) {
            FilledTonalButton(
                onClick = {
                    onDismissRequest()
                    onSave(true)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.lyrics_save_synced))
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
        if (!lyrics.plain.isNullOrEmpty()) {
            OutlinedButton(
                onClick = {
                    onDismissRequest()
                    onSave(false)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.lyrics_save_plain))
            }
        }
    }
    val cancelButton: @Composable () -> Unit = {
        TextButton(onClick = onDismissRequest) {
            Text(
                stringResource(R.string.common_cancel),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (isContainedInCard) {
        PlayerCardOverlayDialog(
            onDismissRequest = onDismissRequest,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = stringResource(R.string.lyrics_save_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.lyrics_save_dialog_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            options()
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                cancelButton()
            }
        }
    } else {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text(stringResource(R.string.lyrics_save_dialog_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.lyrics_save_dialog_message))
                    Spacer(modifier = Modifier.height(16.dp))
                    options()
                }
            },
            confirmButton = {},
            dismissButton = cancelButton
        )
    }
}
