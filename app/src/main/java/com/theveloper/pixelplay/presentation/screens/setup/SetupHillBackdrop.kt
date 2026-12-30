package com.theveloper.pixelplay.presentation.screens.setup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.ui.theme.AppMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val RIPPLE_MILLIS = AppMotion.DURATION_HERO * 3
private const val ROLL_MILLIS = AppMotion.DURATION_HERO * 48
private const val TURN_PER_MOVE = 45f

/** Where the record is above the hill, and how far the sound of its last landing has travelled. */
@Stable
internal class SetupRecordState {
    /** 0 = floating above the hill, 1 = touching it. */
    val fall = Animatable(0f)
    val turn = Animatable(0f)

    /** 1 = the hill is still. */
    val ripple = Animatable(1f)

    /** The record drops on the hill. Returns as soon as they touch; [startRipple] shows the sound. */
    suspend fun land() = coroutineScope {
        launch { turn.animateTo(turn.value + TURN_PER_MOVE, AppMotion.emphasized(AppMotion.DURATION_SHEET)) }
        fall.animateTo(
            targetValue = 1f,
            animationSpec = tween(AppMotion.DURATION_SHEET, easing = AppMotion.EasingEmphasizedAccelerate)
        )
    }

    suspend fun startRipple() {
        ripple.snapTo(0f)
        ripple.animateTo(1f, tween(RIPPLE_MILLIS, easing = LinearEasing))
    }

    suspend fun lift(spec: FiniteAnimationSpec<Float>) = coroutineScope {
        launch { turn.animateTo(turn.value + TURN_PER_MOVE, spec) }
        fall.animateTo(0f, spec)
    }
}

/**
 * Backdrop of the first and the last setup page, after the thin line art of the Android 17 setup: a
 * scalloped record above a long hill. When the record lands, the hill carries the sound away as a wave.
 *
 * [rolling] keeps the record turning on the hill once it has landed. The hill stays above [textTop], in px.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SetupHillBackdrop(
    state: SetupRecordState,
    rolling: Boolean,
    textTop: () -> Float,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelColor = MaterialTheme.colorScheme.primaryContainer
    val noteTint = ColorFilter.tint(MaterialTheme.colorScheme.onPrimaryContainer)
    val note = painterResource(R.drawable.rounded_music_note_24)
    val edge = remember { MaterialShapes.Cookie12Sided }

    val roll = if (rolling) {
        rememberInfiniteTransition(label = "SetupRecordRoll").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = InfiniteRepeatableSpec(tween(ROLL_MILLIS, easing = LinearEasing)),
            label = "SetupRecordRollAngle"
        )
    } else {
        null
    }

    Spacer(
        modifier = modifier.drawWithCache {
            val stroke = Stroke(width = 1.5.dp.toPx())
            val hill = SetupHill(size, bottom = textTop() - 16.dp.toPx())
            val recordPath = edge.toCenteredPath(diameter = hill.recordRadius * 2f)
            val labelRadius = hill.recordRadius * 0.36f
            val wave = Path()
            val waveHeight = 12.dp.toPx()
            val waveLength = 40.dp.toPx()
            val wavePacket = 56.dp.toPx()
            val waveStep = 4.dp.toPx()

            onDrawBehind {
                val ripple = state.ripple.value
                if (ripple >= 1f) {
                    drawCircle(lineColor, hill.radius, hill.center, style = stroke)
                } else {
                    // The wave runs both ways from the point of impact and fades on its way out.
                    val front = ripple * size.width
                    val strength = (1f - ripple) * (1f - ripple) * waveHeight
                    wave.rewind()
                    var x = -waveStep
                    while (x <= size.width + waveStep) {
                        val distance = abs(x - hill.recordX)
                        val fromFront = (distance - front) / wavePacket
                        val offset = strength * exp(-fromFront * fromFront) *
                            sin((distance - front) / waveLength * TWO_PI)
                        val y = hill.yAt(x) - offset
                        if (wave.isEmpty) wave.moveTo(x, y) else wave.lineTo(x, y)
                        x += waveStep
                    }
                    drawPath(wave, lineColor, style = stroke)
                }

                val center = hill.recordCenter(state.fall.value)
                translate(center.x, center.y) {
                    rotate(state.turn.value + (roll?.value ?: 0f), pivot = Offset.Zero) {
                        drawPath(recordPath, lineColor, style = stroke)
                        drawCircle(lineColor, hill.recordRadius * 0.62f, Offset.Zero, style = stroke)
                        drawCircle(labelColor, labelRadius, Offset.Zero)
                        val noteSize = labelRadius * 1.2f
                        translate(-noteSize / 2f, -noteSize / 2f) {
                            with(note) { draw(Size(noteSize, noteSize), colorFilter = noteTint) }
                        }
                    }
                }
            }
        }
    )
}

private const val TWO_PI = 6.2831855f

/** The hill is a circle so large that only its top is on screen. It fits any window shape. */
private class SetupHill(size: Size, bottom: Float) {
    /** Where the hill leaves the window. */
    private val foot = min(size.height * 0.52f, bottom).coerceAtLeast(0f)
    private val drop = (foot * 0.31f).coerceAtLeast(1f)
    private val top = Offset(size.width * 0.22f, foot - drop)

    val radius: Float = run {
        val run = size.width - top.x
        (run * run + drop * drop) / (2f * drop)
    }
    val center = Offset(top.x, top.y + radius)

    val recordRadius = min(size.width, size.height * 0.6f) * 0.29f
    val recordX = size.width * 0.66f
    private val touching: Offset = run {
        val angle = asin(((recordX - center.x) / radius).coerceIn(-1f, 1f))
        val distance = radius + recordRadius
        Offset(center.x + sin(angle) * distance, center.y - cos(angle) * distance)
    }
    private val floating = touching + Offset(size.width * 0.08f, -recordRadius * 0.9f)

    fun yAt(x: Float): Float {
        val dx = x - center.x
        return center.y - sqrt((radius * radius - dx * dx).coerceAtLeast(0f))
    }

    fun recordCenter(fall: Float): Offset = floating + (touching - floating) * fall
}
