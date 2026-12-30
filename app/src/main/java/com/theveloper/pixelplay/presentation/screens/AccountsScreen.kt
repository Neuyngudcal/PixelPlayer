@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.theveloper.pixelplay.presentation.screens

import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.sync.google.GoogleAccountProfile
import com.theveloper.pixelplay.data.sync.google.GoogleRemoteBackupInfo
import com.theveloper.pixelplay.data.sync.google.GoogleRemoteRestorePreview
import com.theveloper.pixelplay.data.sync.google.GoogleSyncPhase
import com.theveloper.pixelplay.data.sync.google.GoogleSyncState
import com.theveloper.pixelplay.presentation.components.MiniPlayerHeight
import com.theveloper.pixelplay.presentation.components.SmartImage
import com.theveloper.pixelplay.presentation.viewmodel.AccountsViewModel
import com.theveloper.pixelplay.ui.theme.GoogleSansRounded
import com.theveloper.pixelplay.ui.theme.ShapeCache
import kotlinx.coroutines.flow.collectLatest
import java.text.DateFormat
import java.util.Date

@Composable
fun AccountsScreen(
    onBackClick: () -> Unit,
    embeddedInPane: Boolean = false,
    viewModel: AccountsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        viewModel.onDriveConsentResult(
            activityContext = context,
            resultCode = activityResult.resultCode,
            data = activityResult.data
        )
    }

    LaunchedEffect(viewModel, context) {
        viewModel.driveConsentEvent.collectLatest { pendingIntent ->
            val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
            consentLauncher.launch(request)
        }
    }

    val cardShape = ShapeCache.smooth24
    val bannerShape = ShapeCache.smooth20

    val content: @Composable (PaddingValues) -> Unit = { innerPadding ->
        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = navBarBottom + MiniPlayerHeight + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!uiState.isConfigured) {
                item(key = "config_notice") {
                    GoogleConfigNoticeCard(shape = bannerShape)
                }
            }

            if (uiState.errorMessage != null || uiState.statusMessage != null) {
                item(key = "feedback_banner") {
                    SyncFeedbackBanner(
                        statusMessage = uiState.statusMessage,
                        errorMessage = uiState.errorMessage,
                        shape = bannerShape,
                        onDismiss = viewModel::clearFeedback
                    )
                }
            }

            item(key = "google_account_card") {
                GoogleAccountCard(
                    state = uiState,
                    shape = cardShape,
                    onSignIn = { viewModel.signIn(context) },
                    onSignOut = { viewModel.signOut(context) }
                )
            }

            if (uiState.account != null) {
                item(key = "settings_sync_card") {
                    SettingsSyncActionsCard(
                        state = uiState,
                        shape = cardShape,
                        onToggleIncludePlaylists = viewModel::setIncludePlaylistsAndFavorites,
                        onToggleAutoSync = viewModel::setAutoSyncEnabled,
                        onSyncNow = { viewModel.syncNow(context) },
                        onRequestRestore = { viewModel.prepareRestorePreview(context) }
                    )
                }
            }
        }
    }

    if (embeddedInPane) {
        content(PaddingValues(0.dp))
    } else {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.settings_google_sync_title),
                            fontFamily = GoogleSansRounded,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        FilledIconButton(
                            onClick = onBackClick,
                            modifier = Modifier.padding(start = 8.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.common_back)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            content = content
        )
    }

    val pendingPreview = uiState.pendingRestorePreview
    if (pendingPreview != null) {
        RestorePreviewDialog(
            preview = pendingPreview,
            onConfirm = { viewModel.confirmRestoreFromGoogle(context) },
            onDismiss = viewModel::dismissRestorePreview
        )
    }
}

@Composable
private fun RestorePreviewDialog(
    preview: GoogleRemoteRestorePreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val deviceLabel = preview.deviceName.ifBlank {
        stringResource(R.string.google_sync_restore_preview_unknown_device)
    }
    val formattedDate = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        .format(Date(preview.createdAtMs))
    val formattedSize = Formatter.formatShortFileSize(context, preview.remoteInfo.sizeBytes)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.google_sync_restore_dialog_title),
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.google_sync_restore_dialog_body),
                    style = MaterialTheme.typography.bodyMedium
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                Text(
                    text = stringResource(
                        R.string.google_sync_restore_preview_device_fmt,
                        deviceLabel
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(
                        R.string.google_sync_restore_preview_version_fmt,
                        preview.appVersion
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(
                        R.string.google_sync_restore_preview_date_fmt,
                        formattedDate
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(
                        R.string.google_sync_restore_preview_size_fmt,
                        formattedSize
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (preview.sections.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.google_sync_restore_preview_sections_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    preview.sections.forEach { section ->
                        Text(
                            text = "• ${stringResource(section.titleRes)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (preview.warnings.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.google_sync_restore_preview_warnings_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    preview.warnings.forEach { warning ->
                        Text(
                            text = "• $warning",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(text = stringResource(R.string.google_sync_restore_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.common_cancel))
            }
        }
    )
}

@Composable
private fun GoogleConfigNoticeCard(
    shape: Shape
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.google_sync_config_missing_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = GoogleSansRounded,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.google_sync_config_missing_body),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun SyncFeedbackBanner(
    statusMessage: String?,
    errorMessage: String?,
    shape: Shape,
    onDismiss: () -> Unit
) {
    val isError = errorMessage != null
    val containerColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val message = errorMessage ?: statusMessage ?: return

    Surface(
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.Info else Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.common_dismiss),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun GoogleAccountCard(
    state: GoogleSyncState,
    shape: Shape,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val account = state.account
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.google_sync_account_section_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )

            if (account == null) {
                SignedOutAccountContent(
                    state = state,
                    onSignIn = onSignIn
                )
            } else {
                SignedInAccountContent(
                    account = account,
                    state = state,
                    onSignOut = onSignOut
                )
            }

            AnimatedVisibility(
                visible = state.isBusy,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                PhaseProgressRow(phase = state.phase)
            }
        }
    }
}

@Composable
private fun SignedOutAccountContent(
    state: GoogleSyncState,
    onSignIn: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(32.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.google_sync_signed_out_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = GoogleSansRounded,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.google_sync_signed_out_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Button(
            onClick = onSignIn,
            enabled = state.isConfigured && !state.isBusy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.google_sync_action_sign_in))
        }
    }
}

@Composable
private fun SignedInAccountContent(
    account: GoogleAccountProfile,
    state: GoogleSyncState,
    onSignOut: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!account.avatarUrl.isNullOrBlank()) {
                SmartImage(
                    model = account.avatarUrl,
                    contentDescription = account.displayName,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = account.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = GoogleSansRounded,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = account.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (state.isDriveAuthorized) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (state.isDriveAuthorized) {
                            Icons.Rounded.CloudDone
                        } else {
                            Icons.Rounded.CloudQueue
                        },
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (state.isDriveAuthorized) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = stringResource(
                            if (state.isDriveAuthorized) {
                                R.string.google_sync_drive_connected_badge
                            } else {
                                R.string.google_sync_drive_pending_badge
                            }
                        ),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            OutlinedButton(
                onClick = onSignOut,
                enabled = !state.isBusy
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.google_sync_action_sign_out))
            }
        }
    }
}

@Composable
private fun SettingsSyncActionsCard(
    state: GoogleSyncState,
    shape: Shape,
    onToggleIncludePlaylists: (Boolean) -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onRequestRestore: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.google_sync_preferences_section_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = stringResource(R.string.google_sync_scope_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            SyncToggleRow(
                title = stringResource(R.string.google_sync_include_playlists_title),
                subtitle = stringResource(R.string.google_sync_include_playlists_subtitle),
                checked = state.includePlaylistsAndFavorites,
                enabled = !state.isBusy,
                onCheckedChange = onToggleIncludePlaylists
            )

            SyncToggleRow(
                title = stringResource(R.string.google_sync_auto_sync_title),
                subtitle = stringResource(R.string.google_sync_auto_sync_subtitle),
                checked = state.autoSyncEnabled,
                enabled = !state.isBusy,
                onCheckedChange = onToggleAutoSync
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val lastSyncedText = state.lastSyncedAtMs?.let { timestamp ->
                    stringResource(
                        R.string.google_sync_last_synced_fmt,
                        formatRelativeTimestamp(timestamp)
                    )
                } ?: stringResource(R.string.google_sync_last_synced_never)

                Text(
                    text = lastSyncedText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val remoteText = formatRemoteSnapshotSummary(
                    remoteInfo = state.remoteBackupInfo,
                    formatter = { timeText, sizeText ->
                        stringResource(R.string.google_sync_remote_snapshot_fmt, timeText, sizeText)
                    },
                    emptyText = stringResource(R.string.google_sync_remote_snapshot_none),
                    sizeFormatter = { bytes -> Formatter.formatShortFileSize(context, bytes) }
                )
                Text(
                    text = remoteText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onSyncNow,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.google_sync_action_sync_now))
                }

                FilledTonalButton(
                    onClick = onRequestRestore,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.google_sync_action_restore))
                }
            }
        }
    }
}

@Composable
private fun SyncToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
private fun PhaseProgressRow(phase: GoogleSyncPhase) {
    val labelRes = when (phase) {
        GoogleSyncPhase.IDLE -> return
        GoogleSyncPhase.SIGNING_IN -> R.string.google_sync_phase_signing_in
        GoogleSyncPhase.AUTHORIZING_DRIVE -> R.string.google_sync_phase_authorizing
        GoogleSyncPhase.SYNCING_UP -> R.string.google_sync_phase_uploading
        GoogleSyncPhase.INSPECTING_REMOTE -> R.string.google_sync_phase_inspecting
        GoogleSyncPhase.RESTORING -> R.string.google_sync_phase_restoring
        GoogleSyncPhase.SIGNING_OUT -> R.string.google_sync_phase_signing_out
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LoadingIndicator(modifier = Modifier.size(28.dp))
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatRelativeTimestamp(timestampMs: Long): String {
    return DateUtils.getRelativeTimeSpanString(
        timestampMs,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS
    ).toString()
}

@Composable
private fun formatRemoteSnapshotSummary(
    remoteInfo: GoogleRemoteBackupInfo?,
    formatter: @Composable (timeText: String, sizeText: String) -> String,
    emptyText: String,
    sizeFormatter: (Long) -> String
): String {
    if (remoteInfo == null) return emptyText
    val timeText = if (remoteInfo.modifiedTimeMs > 0L) {
        formatRelativeTimestamp(remoteInfo.modifiedTimeMs)
    } else {
        stringResource(R.string.google_sync_last_synced_never)
    }
    return formatter(timeText, sizeFormatter(remoteInfo.sizeBytes))
}
