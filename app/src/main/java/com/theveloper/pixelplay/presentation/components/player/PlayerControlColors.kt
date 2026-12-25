package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.presentation.components.preferredContrastColor

/**
 * True when the user picked the solid color style: every player button is black (white in a light
 * theme) and takes the one accent color of the album art while it is pressed or switched on.
 */
internal val LocalSolidPlayerControls = staticCompositionLocalOf { false }

/** True when previous, play/pause and next keep their own album colors instead of the button style. */
internal val LocalMulticolorPlaybackButtons = staticCompositionLocalOf { false }

/** Colors of a player button at rest and while it is pressed or switched on. */
@Immutable
internal data class PlayerControlColors(
    val container: Color,
    val content: Color,
    val activeContainer: Color = container,
    val activeContent: Color = content
)

internal fun solidPlayerControlColors(colorScheme: ColorScheme) = PlayerControlColors(
    container = colorScheme.surfaceContainerLowest,
    content = colorScheme.onSurface,
    activeContainer = colorScheme.primary,
    activeContent = colorScheme.onPrimary
)

/** Translucent buttons on the ambient background; the active color is the text color of the player. */
internal fun blendedPlayerControlColors(colorScheme: ColorScheme) = PlayerControlColors(
    container = colorScheme.onPrimaryContainer.copy(alpha = 0.14f),
    content = colorScheme.onPrimaryContainer,
    activeContainer = colorScheme.onPrimaryContainer,
    activeContent = colorScheme.primaryContainer
)

internal fun playerControlColors(colorScheme: ColorScheme, isSolid: Boolean): PlayerControlColors =
    if (isSolid) solidPlayerControlColors(colorScheme) else blendedPlayerControlColors(colorScheme)

internal fun multicolorPlayPauseColors(colorScheme: ColorScheme) = PlayerControlColors(
    container = colorScheme.tertiaryFixedDim,
    content = colorScheme.onTertiaryFixed
)

internal fun multicolorSkipColors(colorScheme: ColorScheme) = PlayerControlColors(
    container = colorScheme.secondaryFixedDim,
    content = colorScheme.onSecondaryFixed
)

/** Colors of the plain icon buttons of the player: header, lyrics and queue shortcuts. */
internal fun playerIconButtonColors(colorScheme: ColorScheme, isSolid: Boolean): PlayerControlColors =
    if (isSolid) {
        solidPlayerControlColors(colorScheme)
    } else {
        PlayerControlColors(
            container = colorScheme.onPrimaryContainer.copy(alpha = 0.14f),
            content = colorScheme.onPrimaryContainer
        )
    }

/** Song title and seek bar. The solid style uses its accent color here too, when it is readable. */
internal fun playerTextColor(colorScheme: ColorScheme, isSolid: Boolean): Color =
    if (isSolid) {
        preferredContrastColor(
            background = colorScheme.primaryContainer,
            preferred = colorScheme.primary,
            fallback = colorScheme.onPrimaryContainer
        )
    } else {
        colorScheme.onPrimaryContainer
    }

/**
 * Fades between the resting and the active colors. Only the fraction is animated, so a button at rest
 * follows a theme change without lagging behind it.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PlayerControlColors.animated(isActive: Boolean): PlayerControlColors {
    val fraction by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "playerControlActive"
    )
    return copy(
        container = lerp(container, activeContainer, fraction),
        content = lerp(content, activeContent, fraction)
    )
}

/** Round icon button of the player with a 48 dp touch target around a circle of [visualSize]. */
@Composable
internal fun PlayerRoundIconButton(
    onClick: () -> Unit,
    colors: PlayerControlColors,
    visualSize: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectMorphPressedAsState()
    val current = colors.animated(isPressed)
    IconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        interactionSource = interactionSource
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .clip(CircleShape)
                .background(current.container),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides current.content, content = content)
        }
    }
}
