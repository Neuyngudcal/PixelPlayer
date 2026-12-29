package com.theveloper.pixelplay.presentation.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/** Half the height of a one-line tab, which makes its end a full half circle. */
private val ConnectedTabFullCorner = 24.dp
private val ConnectedTabInnerCorner = 8.dp

/** Each tab brings half of the gap to its neighbour. */
private val ConnectedTabHalfGap = 1.5.dp

/**
 * One tab of a row that reads as a single connected bar: the two ends of the bar are round, the corners
 * where two tabs meet are small, and the selected tab becomes a full pill.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ConnectedTab(
    selected: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val startCorner = animateDpAsState(
        targetValue = if (selected || isFirst) ConnectedTabFullCorner else ConnectedTabInnerCorner,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "connectedTabStartCorner"
    )
    val endCorner = animateDpAsState(
        targetValue = if (selected || isLast) ConnectedTabFullCorner else ConnectedTabInnerCorner,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "connectedTabEndCorner"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.surfaceContainerHighest,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "connectedTabContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else colors.onSurface,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "connectedTabContent"
    )

    Tab(
        selected = selected,
        onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove) // Legacy: already scoped to the app haptics setting in MainActivity
            onClick()
        },
        modifier = modifier
            .padding(horizontal = ConnectedTabHalfGap, vertical = 5.dp)
            .graphicsLayer {
                // The spring swings past its target, so keep the corners from going below zero.
                val start = startCorner.value.coerceAtLeast(0.dp)
                val end = endCorner.value.coerceAtLeast(0.dp)
                shape = RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)
                clip = true
            }
            .background(containerColor),
        text = content,
        selectedContentColor = contentColor,
        unselectedContentColor = contentColor
    )
}
