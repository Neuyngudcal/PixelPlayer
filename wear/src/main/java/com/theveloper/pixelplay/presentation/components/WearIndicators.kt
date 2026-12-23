package com.theveloper.pixelplay.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator

/**
 * Scroll indicator wrapper for ScalingLazyColumn lists (Wear Material 2).
 */
@Composable
fun AlwaysOnScalingPositionIndicator(
    listState: ScalingLazyListState,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    val baseColors = MaterialTheme.colors
    val indicatorColors = remember(baseColors, color) {
        if (color == Color.Unspecified) baseColors else baseColors.copy(onBackground = color)
    }
    MaterialTheme(colors = indicatorColors) {
        PositionIndicator(
            scalingLazyListState = listState,
            modifier = modifier,
        )
    }
}
