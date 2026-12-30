package com.theveloper.pixelplay.presentation.screens.setup

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import com.theveloper.pixelplay.ui.theme.AppMotion
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

// Motion modelled on the Android 17 setup, drawn from the theme colours so it follows light and dark
// mode and stays sharp in every window size. None of it carries information: all are decorative.

private const val BEATS_PER_LOOP = 4
private const val BEAT_MILLIS = AppMotion.DURATION_HERO
private const val DEGREES_PER_BEAT = 360f / BEATS_PER_LOOP

/** Part of a beat in which things move; they rest for the remainder. */
private const val BEAT_MOVE_SHARE = 0.7f

private const val SHAPE_HOLD_MILLIS = 500L
private const val ICON_HOLD_MILLIS = 1100L

/** [MaterialShapes] are one unit wide with their centre at 0.5. */
private fun shapeMatrix(diameter: Float) = Matrix().apply {
    scale(diameter, diameter)
    translate(-0.5f, -0.5f)
}

internal fun RoundedPolygon.toCenteredPath(diameter: Float): Path =
    toPath().asComposePath().apply { transform(shapeMatrix(diameter)) }

/** Draws a [Morph] around the origin without a new path for every frame. */
private class MorphPainter(start: RoundedPolygon, end: RoundedPolygon) {
    private val morph = Morph(start, end)
    private val androidPath = android.graphics.Path()
    private val path = androidPath.asComposePath()

    fun DrawScope.drawMorph(progress: Float, diameter: Float, color: Color) {
        androidPath.rewind()
        morph.toPath(progress.coerceIn(0f, 1f), androidPath)
        path.transform(shapeMatrix(diameter))
        drawPath(path, color)
    }
}

/** Runs from 0 to [BEATS_PER_LOOP]; [onBeat] turns it into steps. */
@Composable
private fun rememberBeats(): State<Float> = rememberInfiniteTransition(label = "SetupBeats").animateFloat(
    initialValue = 0f,
    targetValue = BEATS_PER_LOOP.toFloat(),
    animationSpec = InfiniteRepeatableSpec(tween(BEAT_MILLIS * BEATS_PER_LOOP, easing = LinearEasing)),
    label = "SetupBeat"
)

/** Moves at the start of a beat, then waits for the next one. */
private fun onBeat(beats: Float): Float {
    val beat = floor(beats)
    val moved = ((beats - beat) / BEAT_MOVE_SHARE).coerceAtMost(1f)
    return beat + AppMotion.EasingEmphasized.transform(moved)
}

@Immutable
internal data class SetupBadge(
    val shape: RoundedPolygon,
    @param:DrawableRes val icon: Int,
    val color: (ColorScheme) -> Color
)

/**
 * One solid shape at a time slides in, hops, and lands as an icon. With a single badge the icon stays.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SetupBadgeIllustration(badges: List<SetupBadge>, modifier: Modifier = Modifier) {
    var index by remember(badges) { mutableIntStateOf(0) }
    // 0 = before the start edge, 1 = in the middle, 2 = past the end edge.
    val slide = remember(badges) { Animatable(0f) }
    val hop = remember(badges) { Animatable(0f) }
    val slideInSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    LaunchedEffect(badges) {
        while (true) {
            hop.snapTo(0f)
            slide.snapTo(0f)
            slide.animateTo(1f, slideInSpec)
            delay(SHAPE_HOLD_MILLIS)
            hop.animateTo(1f, AppMotion.emphasized(AppMotion.DURATION_HERO))
            if (badges.size == 1) awaitCancellation()
            delay(ICON_HOLD_MILLIS)
            slide.animateTo(2f, tween(AppMotion.DURATION_EXIT, easing = AppMotion.EasingEmphasizedAccelerate))
            index = (index + 1) % badges.size
        }
    }

    val badge = badges[index]
    val color = badge.color(MaterialTheme.colorScheme)
    val icon = painterResource(badge.icon)
    val morph = remember(badge) { MorphPainter(badge.shape, MaterialShapes.Circle) }

    Canvas(modifier) {
        val badgeSize = min(size.width, size.height) * 0.46f
        val fromMiddle = slide.value - 1f
        val hopped = hop.value
        val x = size.width / 2f + fromMiddle * (size.width + badgeSize) / 2f
        val y = size.height / 2f - 4f * hopped * (1f - hopped) * size.height * 0.2f

        translate(x, y) {
            if (hopped < 0.5f) {
                val shrink = hopped * 2f
                scale(
                    scaleX = (1f + 0.2f * abs(fromMiddle)) * lerp(1f, 0.65f, shrink),
                    scaleY = lerp(1f, 0.65f, shrink),
                    pivot = Offset.Zero
                ) {
                    rotate(fromMiddle * 60f, pivot = Offset.Zero) {
                        with(morph) { drawMorph(shrink, badgeSize, color) }
                    }
                }
            } else {
                val iconSize = badgeSize * lerp(0.65f, 1f, (hopped - 0.5f) * 2f)
                translate(-iconSize / 2f, -iconSize / 2f) {
                    with(icon) { draw(Size(iconSize, iconSize), colorFilter = ColorFilter.tint(color)) }
                }
            }
        }
    }
}

/** A small mixing desk in line art: a fader, a record and a dial that move on the same beat. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SetupMixerIllustration(modifier: Modifier = Modifier) {
    val beats = rememberBeats()
    val line = MaterialTheme.colorScheme.onSurfaceVariant
    val knobColor = MaterialTheme.colorScheme.primary
    val needleColor = MaterialTheme.colorScheme.tertiary
    val dialColor = MaterialTheme.colorScheme.secondary
    val record = remember { MaterialShapes.Cookie12Sided }
    val knob = remember { MaterialShapes.Cookie6Sided }

    Spacer(
        modifier = modifier.drawWithCache {
            val side = min(size.width, size.height)
            val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
            val stroke = Stroke(width = 1.5.dp.toPx())
            val recordPath = record.toCenteredPath(side * 0.42f)
            val knobPath = knob.toCenteredPath(side * 0.2f)

            onDrawBehind {
                val position = onBeat(beats.value)
                translate(origin.x, origin.y) {
                    val faderTop = side * 0.24f
                    val faderBottom = side * 0.76f
                    val faderX = side * 0.22f
                    drawRoundRect(
                        color = line,
                        topLeft = Offset(faderX - side * 0.09f, faderTop - side * 0.09f),
                        size = Size(side * 0.18f, faderBottom - faderTop + side * 0.18f),
                        cornerRadius = CornerRadius(side * 0.09f),
                        style = stroke
                    )
                    translate(faderX, lerp(faderBottom, faderTop, faderLevel(position))) {
                        drawPath(knobPath, knobColor)
                    }

                    val recordCenter = Offset(side * 0.65f, side * 0.29f)
                    translate(recordCenter.x, recordCenter.y) { drawPath(recordPath, line, style = stroke) }
                    val angle = Math.toRadians((position * DEGREES_PER_BEAT).toDouble())
                    drawCircle(
                        color = needleColor,
                        radius = side * 0.07f,
                        center = recordCenter +
                            Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (side * 0.11f)
                    )

                    val dialRadius = side * 0.17f
                    val dialCenter = Offset(side * 0.65f, side * 0.74f)
                    drawCircle(line, dialRadius, dialCenter, style = stroke)
                    drawArc(
                        color = dialColor,
                        startAngle = position * DEGREES_PER_BEAT - 25f,
                        sweepAngle = 50f,
                        useCenter = true,
                        topLeft = dialCenter - Offset(dialRadius, dialRadius) * 0.86f,
                        size = Size(dialRadius, dialRadius) * (2f * 0.86f)
                    )
                }
            }
        }
    )
}

private val FaderLevels = floatArrayOf(0.15f, 0.85f, 0.45f, 1f)

private fun faderLevel(position: Float): Float {
    val from = floor(position).toInt()
    return lerp(
        FaderLevels[from % FaderLevels.size],
        FaderLevels[(from + 1) % FaderLevels.size],
        position - from
    )
}

/**
 * A miniature of the app that follows the choices on the page. [showRail] draws the tablet layout,
 * which has no bottom bar.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SetupAppPreview(
    showRail: Boolean,
    compactLibrary: Boolean,
    fullWidthBar: Boolean,
    modifier: Modifier = Modifier
) {
    val beats = rememberBeats()
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val compact by animateFloatAsState(if (compactLibrary) 1f else 0f, spec, label = "SetupPreviewTabs")
    val fullWidth by animateFloatAsState(if (fullWidthBar) 1f else 0f, spec, label = "SetupPreviewBar")
    val colors = MaterialTheme.colorScheme
    val cardMorph = remember { MorphPainter(MaterialShapes.Square, MaterialShapes.Cookie9Sided) }

    Canvas(modifier) {
        val ratio = if (showRail) 1.5f else 0.62f
        val frameHeight = min(size.height, size.width / ratio)
        val frame = Rect(
            offset = Offset((size.width - frameHeight * ratio) / 2f, (size.height - frameHeight) / 2f),
            size = Size(frameHeight * ratio, frameHeight)
        )
        val corner = CornerRadius(20.dp.toPx())
        val outline = Path().apply { addRoundRect(RoundRect(frame, corner)) }

        drawPath(outline, colors.surface)
        clipPath(outline) {
            val pad = frame.width * if (showRail) 0.04f else 0.08f
            val unit = frame.height * 0.055f
            var left = frame.left + pad
            if (showRail) {
                repeat(4) { item ->
                    drawRoundRect(
                        color = if (item == 2) colors.primary else colors.surfaceContainerHighest,
                        topLeft = Offset(left, frame.top + pad + unit * 2f + item * unit * 2.6f),
                        size = Size(unit * 1.8f, unit),
                        cornerRadius = CornerRadius(unit / 2f)
                    )
                }
                left += unit * 1.8f + pad
            }

            val contentWidth = frame.right - pad - left
            val tabGap = unit * 0.4f
            val tabWidth = (contentWidth * if (showRail) 0.6f else 1f) / 3f - tabGap
            val tabTop = frame.top + pad
            repeat(3) { tab ->
                val shown = if (tab == 0) 1f else (1f - compact).coerceIn(0f, 1f)
                drawRoundRect(
                    color = if (tab == 0) colors.primary else colors.surfaceContainerHighest,
                    topLeft = Offset(left + tab * (tabWidth + tabGap), tabTop),
                    size = Size(tabWidth * if (tab == 0) lerp(1f, 1.6f, compact) else 1f, unit * 1.3f),
                    cornerRadius = CornerRadius(unit * 0.65f),
                    alpha = shown
                )
            }

            drawPreviewCards(
                area = Rect(left, tabTop + unit * 2.4f, frame.right - pad, frame.bottom),
                columns = if (showRail) 4 else 2,
                beats = beats.value,
                colors = colors,
                morph = cardMorph
            )

            if (!showRail) {
                val inset = pad * (1f - fullWidth)
                val height = unit * lerp(2f, 2.4f, fullWidth)
                val bar = Rect(
                    left = frame.left + inset,
                    top = frame.bottom - inset - height,
                    right = frame.right - inset,
                    bottom = frame.bottom - inset
                )
                drawRoundRect(
                    color = colors.surfaceContainerHighest,
                    topLeft = bar.topLeft,
                    size = bar.size,
                    cornerRadius = CornerRadius(height / 2f * (1f - 0.7f * fullWidth).coerceAtLeast(0f))
                )
                repeat(3) { item ->
                    drawCircle(
                        color = if (item == 2) colors.primary else colors.onSurfaceVariant,
                        radius = unit * 0.4f,
                        center = Offset(bar.left + bar.width * (item + 1) / 4f, bar.center.y)
                    )
                }
            }
        }
        drawPath(outline, colors.onSurfaceVariant, style = Stroke(width = 1.5.dp.toPx()))
    }
}

/** Album covers in a grid. On every beat another one swells into a cookie, as if it was playing. */
private fun DrawScope.drawPreviewCards(
    area: Rect,
    columns: Int,
    beats: Float,
    colors: ColorScheme,
    morph: MorphPainter
) {
    val palette = listOf(
        colors.primaryContainer,
        colors.tertiaryContainer,
        colors.secondaryContainer,
        colors.primaryFixedDim
    )
    val gap = area.width * 0.05f
    val cover = (area.width - gap * (columns - 1)) / columns
    val beat = floor(beats).toInt()
    // Up in the first half of the beat, back in the second.
    val swell = 1f - abs((beats - beat) * 2f - 1f)
    repeat(columns * 2) { card ->
        val playing = card % BEATS_PER_LOOP == beat && card / columns == if (columns < BEATS_PER_LOOP) beat / columns else 0
        val center = Offset(
            x = area.left + cover / 2f + (card % columns) * (cover + gap),
            y = area.top + cover / 2f + (card / columns) * (cover + gap)
        )
        translate(center.x, center.y) {
            with(morph) {
                drawMorph(if (playing) swell else 0f, cover, palette[(card + card / columns) % palette.size])
            }
        }
    }
}
