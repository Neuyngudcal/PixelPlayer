package com.theveloper.pixelplay.presentation.screens

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.presentation.components.brickbreaker.BrickBreakerOverlay
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel

@Composable
fun EasterEggScreen(
    viewModel: PlayerViewModel,
    onNavigationIconClick: () -> Unit,
) {
    val context = LocalContext.current
    var hasShownFanToast by rememberSaveable { mutableStateOf(false) }

    val stablePlayerState by viewModel.stablePlayerState.collectAsStateWithLifecycle()
    val currentSong = stablePlayerState.currentSong

    LaunchedEffect(hasShownFanToast) {
        if (hasShownFanToast) return@LaunchedEffect
        Toast.makeText(context, context.getString(R.string.easter_egg_thank_you), Toast.LENGTH_SHORT).show()
        hasShownFanToast = true
    }

    // Rely on NavHost transition rather than stacking a second screen-level enter animation.
    BrickBreakerOverlay(
        isMiniPlayerVisible = currentSong != null,
        onPlayRandom = { viewModel.playRandomSong() },
        onClose = onNavigationIconClick,
    )
}
