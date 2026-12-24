package com.theveloper.pixelplay.presentation.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.theveloper.pixelplay.presentation.components.LocalMaterialTheme
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.roundToInt

@Composable
fun ToggleSegmentButton(
    modifier: Modifier,
    active: Boolean,
    enabled: Boolean = true,
    activeColor: Color,
    inactiveColor: Color = Color.Gray,
    activeContentColor: Color = LocalMaterialTheme.current.onPrimary,
    inactiveContentColor: Color = LocalMaterialTheme.current.onSurfaceVariant,
    activeCornerRadius: Dp = 8.dp,
    onClick: () -> Unit,
    iconId: Int,
    contentDesc: String
) {
    ToggleSegmentButtonContainer(
        modifier = modifier,
        active = active,
        enabled = enabled,
        activeColor = activeColor,
        inactiveColor = inactiveColor,
        activeCornerRadius = activeCornerRadius,
        onClick = onClick
    ) { showActiveColors ->
        Icon(
            painter = painterResource(iconId),
            contentDescription = contentDesc,
            tint = if (showActiveColors) activeContentColor else inactiveContentColor,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun ToggleSegmentButton(
    modifier: Modifier,
    active: Boolean,
    enabled: Boolean = true,
    activeColor: Color,
    inactiveColor: Color = Color.Gray,
    activeContentColor: Color = LocalMaterialTheme.current.onPrimary,
    inactiveContentColor: Color = LocalMaterialTheme.current.onSurfaceVariant,
    activeCornerRadius: Dp = 8.dp,
    onClick: () -> Unit,
    imageVector: ImageVector,
    contentDesc: String
) {
    ToggleSegmentButtonContainer(
        modifier = modifier,
        active = active,
        enabled = enabled,
        activeColor = activeColor,
        inactiveColor = inactiveColor,
        activeCornerRadius = activeCornerRadius,
        onClick = onClick
    ) { showActiveColors ->
        Icon(
            imageVector = imageVector,
            contentDescription = contentDesc,
            tint = if (showActiveColors) activeContentColor else inactiveContentColor,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun ToggleSegmentButton(
    modifier: Modifier,
    active: Boolean,
    enabled: Boolean = true,
    activeColor: Color,
    inactiveColor: Color = Color.Gray,
    activeContentColor: Color = LocalMaterialTheme.current.onPrimary,
    inactiveContentColor: Color = LocalMaterialTheme.current.primary,
    activeCornerRadius: Dp = 8.dp,
    onClick: () -> Unit,
    text: String,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign = TextAlign.Center
) {
    ToggleSegmentButtonContainer(
        modifier = modifier,
        active = active,
        enabled = enabled,
        activeColor = activeColor,
        inactiveColor = inactiveColor,
        activeCornerRadius = activeCornerRadius,
        onClick = onClick
    ) { showActiveColors ->
        Text(
            text = text,
            color = if (showActiveColors) activeContentColor else inactiveContentColor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign
        )
    }
}

@Composable
fun ToggleSegmentButton(
    modifier: Modifier,
    active: Boolean,
    enabled: Boolean = true,
    activeColor: Color,
    inactiveColor: Color = Color.Gray,
    activeContentColor: Color = LocalMaterialTheme.current.onPrimary,
    inactiveContentColor: Color = LocalMaterialTheme.current.onSurfaceVariant,
    activeCornerRadius: Dp = 8.dp,
    onClick: () -> Unit,
    text: String,
    imageVector: ImageVector,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign = TextAlign.Center
) {
    ToggleSegmentButtonContainer(
        modifier = modifier,
        active = active,
        enabled = enabled,
        activeColor = activeColor,
        inactiveColor = inactiveColor,
        activeCornerRadius = activeCornerRadius,
        onClick = onClick
    ) { showActiveColors ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = imageVector,
                contentDescription = null,
                tint = if (showActiveColors) activeContentColor else inactiveContentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                color = if (showActiveColors) activeContentColor else inactiveContentColor,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = maxLines,
                overflow = overflow,
                textAlign = textAlign
            )
        }
    }
}


/** Reveal fraction at which the active fill covers the icon, so its color can switch unseen. */
private const val TOGGLE_CONTENT_SWITCH_FRACTION = 0.5f

/** Slightly larger than the button, so the tail of the spring never shows a gap at the edge. */
private const val TOGGLE_REVEAL_OVERSCAN = 1.02f

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ToggleSegmentButtonContainer(
    modifier: Modifier,
    active: Boolean,
    enabled: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    activeCornerRadius: Dp,
    onClick: () -> Unit,
    content: @Composable (showActiveColors: Boolean) -> Unit
) {
    val motionScheme = androidx.compose.material3.MaterialTheme.motionScheme
    // The active color grows from the center at full strength. Never lerp the two fills: the inactive
    // one is often a near-white color at low alpha, and the blend shows up as a milky flash.
    val activeRevealState = animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "segmentActiveReveal"
    )
    val cornerRadiusState = animateDpAsState(
        targetValue = if (active) activeCornerRadius else 14.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "segmentCornerRadius"
    )
    val contentScaleState = animateFloatAsState(
        targetValue = if (active) 1f else 0.93f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "segmentContentScale"
    )
    // Animated so that a very short disabled period does not flicker.
    val enabledFractionState = animateFloatAsState(
        targetValue = if (enabled) 1f else 0f,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "segmentEnabledFraction"
    )
    val showActiveColors by remember {
        derivedStateOf { activeRevealState.value >= TOGGLE_CONTENT_SWITCH_FRACTION }
    }
    val latestActiveColor = rememberUpdatedState(activeColor)
    val latestInactiveColor = rememberUpdatedState(inactiveColor)
    val shapeCache = remember { HashMap<Int, RoundedCornerShape>(32) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val quantizedHalfDp = (cornerRadiusState.value.value.coerceAtLeast(0f) * 2f).roundToInt()
                shape = shapeCache.getOrPut(quantizedHalfDp) { RoundedCornerShape((quantizedHalfDp / 2f).dp) }
                clip = true
            }
            .drawBehind {
                val fillAlpha = lerp(0.5f, 1f, enabledFractionState.value)
                val restColor = latestInactiveColor.value
                drawRect(color = restColor.copy(alpha = restColor.alpha * fillAlpha))

                val reveal = activeRevealState.value.coerceAtLeast(0f) * TOGGLE_REVEAL_OVERSCAN
                if (reveal > 0f) {
                    val revealColor = latestActiveColor.value
                    val revealSize = Size(size.width * reveal, size.height * reveal)
                    val revealRadius = (cornerRadiusState.value.toPx() * reveal)
                        .coerceIn(0f, revealSize.minDimension / 2f)
                    drawRoundRect(
                        color = revealColor.copy(alpha = revealColor.alpha * fillAlpha),
                        topLeft = Offset(
                            x = (size.width - revealSize.width) / 2f,
                            y = (size.height - revealSize.height) / 2f
                        ),
                        size = revealSize,
                        cornerRadius = CornerRadius(revealRadius)
                    )
                }
            }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    alpha = lerp(0.38f, 1f, enabledFractionState.value)
                    val scale = contentScaleState.value
                    scaleX = scale
                    scaleY = scale
                }
                .padding(horizontal = 10.dp)
        ) {
            content(showActiveColors)
        }
    }
}
