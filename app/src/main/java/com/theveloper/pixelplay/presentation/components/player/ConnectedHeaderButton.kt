package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

internal enum class ConnectedHeaderPosition { LEADING, MIDDLE, TRAILING }

/** Inner corner sizes of the Material 3 connected button group. */
internal val ConnectedInnerCorner: Dp = 8.dp
internal val ConnectedInnerCornerPressed: Dp = 4.dp

/** How long the pressed shape stays after release, so that a quick tap still plays the full morph. */
private const val PRESS_HOLD_MILLIS = 120L

/** Pressed state for the shape morph: true on press, false again [PRESS_HOLD_MILLIS] after release. */
@Composable
internal fun InteractionSource.collectMorphPressedAsState(): State<Boolean> {
    val isPressed = remember(this) { mutableStateOf(false) }
    LaunchedEffect(this) {
        interactions.collectLatest { interaction ->
            when (interaction) {
                is PressInteraction.Press -> isPressed.value = true
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    delay(PRESS_HOLD_MILLIS)
                    isPressed.value = false
                }
            }
        }
    }
    return isPressed
}

/**
 * One segment of a connected icon button group in the player header. Pressing it tightens the inner
 * corners, then they spring back to the resting shape.
 *
 * The button container itself carries the segment shape. Do not nest a shaped box inside a plain
 * `IconButton` instead: `IconButton` clips its content to a circle, which cuts the inner corners.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ConnectedHeaderButton(
    onClick: () -> Unit,
    position: ConnectedHeaderPosition,
    colors: PlayerControlColors,
    visualSize: DpSize,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectMorphPressedAsState()
    val innerCorner by animateDpAsState(
        targetValue = if (isPressed) ConnectedInnerCornerPressed else ConnectedInnerCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "connectedHeaderInnerCorner"
    )
    val currentColors = colors.animated(isPressed)
    val inner = CornerSize(innerCorner.coerceAtLeast(0.dp))
    val outer = CornerSize(percent = 50)
    val start = if (position == ConnectedHeaderPosition.LEADING) outer else inner
    val end = if (position == ConnectedHeaderPosition.TRAILING) outer else inner

    FilledIconButton(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(visualSize),
        shape = RoundedCornerShape(topStart = start, topEnd = end, bottomEnd = end, bottomStart = start),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = currentColors.container,
            contentColor = currentColors.content
        ),
        interactionSource = interactionSource,
        content = content
    )
}
