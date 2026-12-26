package com.theveloper.pixelplay.presentation.components.scoped

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val LabelMinFontSize = 6.sp

/**
 * A destination of the bottom navigation bar and of the navigation rail.
 *
 * The pill of the selected destination opens sideways from its center while the previous one closes
 * the same way, and the icon plays its own animation. See [NavIcon].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AnimatedNavigationItem(
    icon: NavIcon,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showLabel: Boolean = true,
    labelMaxLines: Int = 1
) {
    val motionScheme = MaterialTheme.motionScheme
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pillInteractions = remember(interactionSource) { PillInteractionSource(interactionSource) }

    val target = if (selected) 1f else 0f
    val pillWidth = animateFloatAsState(target, motionScheme.defaultSpatialSpec(), label = "NavPillWidth")
    val pillAlpha = animateFloatAsState(target, motionScheme.defaultEffectsSpec(), label = "NavPillAlpha")
    // Slower than the pill, so that the icon is still seen moving once the pill is open.
    val iconProgress = animateFloatAsState(target, motionScheme.slowSpatialSpec(), label = "NavIconProgress")
    val iconColor = animateColorAsState(
        targetValue = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "NavIconColor"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) colors.secondary else colors.onSurfaceVariant,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "NavLabelColor"
    )
    val pillColor = colors.secondaryContainer

    Column(
        modifier = modifier
            .onGloballyPositioned { pillInteractions.itemCoordinates = it }
            .semantics(mergeDescendants = true) {
                this.selected = selected
                if (!showLabel) contentDescription = label
            }
            .clickable(
                interactionSource = interactionSource,
                // Drawn by the pill.
                indication = null,
                enabled = enabled,
                role = Role.Tab,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 32.dp)
                .onGloballyPositioned { pillInteractions.pillCoordinates = it }
                .clip(CircleShape)
                .drawBehind {
                    val width = size.width * pillWidth.value.coerceIn(0f, 1f)
                    drawRoundRect(
                        color = pillColor,
                        topLeft = Offset((size.width - width) / 2f, 0f),
                        size = Size(width, size.height),
                        cornerRadius = CornerRadius(size.height / 2f),
                        alpha = pillAlpha.value.coerceIn(0f, 1f)
                    )
                }
                .indication(pillInteractions, ripple(bounded = true)),
            contentAlignment = Alignment.Center
        ) {
            AnimatedNavIcon(
                icon = icon,
                progressProvider = { iconProgress.value },
                colorProvider = { iconColor.value }
            )
        }
        AnimatedVisibility(
            visible = showLabel,
            enter = fadeIn(motionScheme.fastEffectsSpec()),
            exit = fadeOut(motionScheme.fastEffectsSpec())
        ) {
            val labelStyle = MaterialTheme.typography.labelMedium
            // A single word is never broken over two lines, it shrinks when the system text is large.
            val maxLines = if (label.any(Char::isWhitespace)) labelMaxLines else 1
            Text(
                text = label,
                style = labelStyle,
                color = labelColor,
                autoSize = remember(labelStyle) {
                    TextAutoSize.StepBased(
                        minFontSize = LabelMinFontSize,
                        maxFontSize = labelStyle.fontSize,
                        stepSize = 0.5.sp
                    )
                },
                maxLines = maxLines,
                softWrap = maxLines > 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}

/** Presses on the whole item, placed where they are on the pill so that its ripple starts there. */
private class PillInteractionSource(source: InteractionSource) : InteractionSource {
    var itemCoordinates: LayoutCoordinates? = null
    var pillCoordinates: LayoutCoordinates? = null

    private val pressesOnPill = mutableMapOf<PressInteraction.Press, PressInteraction.Press>()

    override val interactions: Flow<Interaction> = source.interactions.map { interaction ->
        when (interaction) {
            is PressInteraction.Press -> {
                PressInteraction.Press(toPill(interaction.pressPosition)).also { pressesOnPill[interaction] = it }
            }
            is PressInteraction.Release -> {
                pressesOnPill.remove(interaction.press)?.let(PressInteraction::Release) ?: interaction
            }
            is PressInteraction.Cancel -> {
                pressesOnPill.remove(interaction.press)?.let(PressInteraction::Cancel) ?: interaction
            }
            else -> interaction
        }
    }

    private fun toPill(position: Offset): Offset {
        val item = itemCoordinates?.takeIf { it.isAttached } ?: return position
        val pill = pillCoordinates?.takeIf { it.isAttached } ?: return position
        return pill.localPositionOf(item, position)
    }
}
