package com.theveloper.pixelplay.presentation.components.scoped

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Icons of the navigation bar and rail. Each one has its own way to become selected. */
enum class NavIcon { HOME, SEARCH, LIBRARY, EQUALIZER, SETTINGS }

private const val IconViewport = 960f
private const val IconCenter = 480f

/** How much of the outline is filled in. The shape moves first and fills up on the way. */
internal fun navIconFill(progress: Float): Float = ((progress - 0.3f) / 0.55f).coerceIn(0f, 1f)

/** Width of the magnifier lens as it turns around its handle: edge-on halfway, whole at both ends. */
internal fun searchLensScale(progress: Float): Float = abs(cos(PI.toFloat() * progress))

private val EqualizerRestHeights = floatArrayOf(80f, 240f, 400f, 240f, 80f)
private val EqualizerPeakHeights = floatArrayOf(240f, 100f, 160f, 340f, 220f)

/** Half the height of an equalizer bar. A wave runs through the bars and leaves them as they were. */
internal fun equalizerBarHalfHeight(index: Int, progress: Float): Float {
    val wave = sin(PI.toFloat() * (progress * 1.6f - index * 0.15f).coerceIn(0f, 1f))
    return lerp(EqualizerRestHeights[index], EqualizerPeakHeights[index], wave)
}

/**
 * Draws [icon] on its way from its outline, at 0, to its selected look, at 1.
 *
 * Both providers are read while drawing, so a running animation does not recompose the icon.
 */
@Composable
internal fun AnimatedNavIcon(
    icon: NavIcon,
    progressProvider: () -> Float,
    colorProvider: () -> Color,
    modifier: Modifier = Modifier
) {
    val drawing = remember(icon) { icon.createDrawing() }
    Canvas(modifier = modifier.size(24.dp)) {
        scale(scale = size.width / IconViewport, pivot = Offset.Zero) {
            with(drawing) { draw(progressProvider(), colorProvider()) }
        }
    }
}

private fun NavIcon.createDrawing(): NavIconDrawing = when (this) {
    NavIcon.HOME -> HomeDrawing()
    NavIcon.SEARCH -> SearchDrawing()
    NavIcon.LIBRARY -> LibraryDrawing()
    NavIcon.EQUALIZER -> EqualizerDrawing()
    NavIcon.SETTINGS -> SettingsDrawing()
}

private interface NavIconDrawing {
    fun DrawScope.draw(progress: Float, color: Color)
}

private fun parsePath(data: String): Path = PathParser().parsePathString(data).toPath()

/** The house stretches, lands on its base and is filled in, while its door gets wider. */
private class HomeDrawing : NavIconDrawing {
    private val room = parsePath(HomeRoomPath)
    private val outline = Path()

    override fun DrawScope.draw(progress: Float, color: Color) {
        val fill = navIconFill(progress)
        val stretch = sin(2f * PI.toFloat() * progress)
        outline.setHouse(fill)
        if (fill < 1f) outline.addPath(room)

        scale(
            scaleX = 1f - 0.07f * stretch,
            scaleY = 1f + 0.12f * stretch,
            pivot = Offset(IconCenter, 840f)
        ) {
            drawPath(outline, color)
            if (fill > 0f && fill < 1f) {
                scale(scale = fill, pivot = Offset(IconCenter, IconCenter)) { drawPath(room, color) }
            }
        }
    }

    private fun Path.setHouse(fill: Float) {
        val doorLeft = lerp(440f, 400f, fill)
        val doorRight = lerp(520f, 560f, fill)
        val doorTop = lerp(600f, 560f, fill)
        val doorCorner = lerp(0f, 40f, fill)
        rewind()
        fillType = PathFillType.EvenOdd
        moveTo(160f, 760f)
        lineTo(160f, 400f)
        quadraticTo(160f, 381f, 168.5f, 364f)
        quadraticTo(177f, 347f, 192f, 336f)
        lineTo(432f, 156f)
        quadraticTo(453f, 140f, 480f, 140f)
        quadraticTo(507f, 140f, 528f, 156f)
        lineTo(768f, 336f)
        quadraticTo(783f, 347f, 791.5f, 364f)
        quadraticTo(800f, 381f, 800f, 400f)
        lineTo(800f, 760f)
        quadraticTo(800f, 793f, 776.5f, 816.5f)
        quadraticTo(753f, 840f, 720f, 840f)
        lineTo(doorRight + 40f, 840f)
        quadraticTo(doorRight + 23f, 840f, doorRight + 11.5f, 828.5f)
        quadraticTo(doorRight, 817f, doorRight, 800f)
        lineTo(doorRight, doorTop + doorCorner)
        quadraticTo(doorRight, doorTop, doorRight - doorCorner, doorTop)
        lineTo(doorLeft + doorCorner, doorTop)
        quadraticTo(doorLeft, doorTop, doorLeft, doorTop + doorCorner)
        lineTo(doorLeft, 800f)
        quadraticTo(doorLeft, 817f, doorLeft - 11.5f, 828.5f)
        quadraticTo(doorLeft - 23f, 840f, doorLeft - 40f, 840f)
        lineTo(240f, 840f)
        quadraticTo(207f, 840f, 183.5f, 816.5f)
        quadraticTo(160f, 793f, 160f, 760f)
        close()
    }
}

/** The lens turns once around the line of its handle. */
private class SearchDrawing : NavIconDrawing {
    private val stroke = Stroke(width = 80f, cap = StrokeCap.Round)

    override fun DrawScope.draw(progress: Float, color: Color) {
        val halfHeight = LensRadius * searchLensScale(progress)
        rotate(degrees = 45f, pivot = Offset(LensCenter, LensCenter)) {
            drawOval(
                color = color,
                topLeft = Offset(LensCenter - LensRadius, LensCenter - halfHeight),
                size = Size(LensRadius * 2f, halfHeight * 2f),
                style = stroke
            )
        }
        val handleStart = LensCenter + LensRadius * sqrt(0.5f)
        drawLine(
            color = color,
            start = Offset(handleStart, handleStart),
            end = Offset(784f, 784f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
    }

    private companion object {
        const val LensCenter = 380f
        const val LensRadius = 220f
    }
}

/** The back cover slides behind the front one and out again, and the front one is filled in. */
private class LibraryDrawing : NavIconDrawing {
    private val backCover = parsePath(LibraryBackCoverPath)
    private val frontCover = parsePath(LibraryFrontCoverPath)
    private val note = parsePath(LibraryNotePath)
    private val front = Path()

    override fun DrawScope.draw(progress: Float, color: Color) {
        val fill = navIconFill(progress)
        val slide = 80f * sin(PI.toFloat() * progress.coerceIn(0f, 1f))
        translate(left = slide, top = -slide) { drawPath(backCover, color) }

        // Even-odd: the note is drawn on the empty cover and cut out of the filled part.
        front.rewind()
        front.fillType = PathFillType.EvenOdd
        front.addPath(frontCover)
        if (fill > 0f) {
            val half = 240f * fill
            front.moveTo(560f - half, 400f - half)
            front.lineTo(560f + half, 400f - half)
            front.lineTo(560f + half, 400f + half)
            front.lineTo(560f - half, 400f + half)
            front.close()
        }
        front.addPath(note)
        drawPath(front, color)
    }
}

/** A wave runs through the bars from the start to the end. */
private class EqualizerDrawing : NavIconDrawing {
    override fun DrawScope.draw(progress: Float, color: Color) {
        repeat(EqualizerRestHeights.size) { index ->
            val x = 160f * (index + 1)
            // The round caps add half of the bar's width at both ends.
            val halfLine = equalizerBarHalfHeight(index, progress) - 40f
            drawLine(
                color = color,
                start = Offset(x, IconCenter - halfLine),
                end = Offset(x, IconCenter + halfLine),
                strokeWidth = 80f,
                cap = StrokeCap.Round
            )
        }
    }
}

/** The gear turns by one tooth and is filled in from its hub, which opens. */
private class SettingsDrawing : NavIconDrawing {
    private val teeth = parsePath(SettingsOuterPath)
    private val inside = parsePath(SettingsInnerPath)
    private val hub = parsePath(SettingsHubPath)
    private val filled = Path()
    private val gear = Path()
    private val matrix = Matrix()

    override fun DrawScope.draw(progress: Float, color: Color) {
        val fill = navIconFill(progress)
        gear.rewind()
        gear.fillType = PathFillType.EvenOdd
        gear.addPath(teeth)
        gear.addPath(inside)
        if (fill > 0f) {
            matrix.reset()
            matrix.translate(IconCenter, IconCenter)
            matrix.scale(fill, fill)
            matrix.translate(-IconCenter, -IconCenter)
            filled.rewind()
            filled.addPath(inside)
            filled.transform(matrix)
            gear.addPath(filled)
        }
        gear.addPath(hub)
        rotate(degrees = 60f * progress, pivot = Offset(IconCenter, IconCenter)) { drawPath(gear, color) }
    }
}

// The outlines below are those of rounded_home_24, rounded_library_music_24 and rounded_settings_24,
// split into the parts that move.
private const val HomeRoomPath =
    "M240,760L360,760L360,560Q360,543 371.5,531.5Q383,520 400,520L560,520Q577,520 588.5,531.5" +
        "Q600,543 600,560L600,760L720,760L720,400L480,220L240,400Z"

private const val LibraryBackCoverPath =
    "M160,880Q127,880 103.5,856.5Q80,833 80,800L80,280Q80,263 91.5,251.5Q103,240 120,240" +
        "Q137,240 148.5,251.5Q160,263 160,280L160,800L680,800Q697,800 708.5,811.5Q720,823 720,840" +
        "Q720,857 708.5,868.5Q697,880 680,880Z"

private const val LibraryFrontCoverPath =
    "M320,720Q287,720 263.5,696.5Q240,673 240,640L240,160Q240,127 263.5,103.5Q287,80 320,80" +
        "L800,80Q833,80 856.5,103.5Q880,127 880,160L880,640Q880,673 856.5,696.5Q833,720 800,720Z" +
        "M320,640L800,640L800,160L320,160Z"

private const val LibraryNotePath =
    "M500,600Q542,600 571,571Q600,542 600,500L600,280L680,280Q697,280 708.5,268.5Q720,257 720,240" +
        "Q720,223 708.5,211.5Q697,200 680,200L600,200Q583,200 571.5,211.5Q560,223 560,240L560,420" +
        "Q547,410 532,405Q517,400 500,400Q458,400 429,429Q400,458 400,500Q400,542 429,571" +
        "Q458,600 500,600Z"

private const val SettingsOuterPath =
    "M433,880Q406,880 386.5,862Q367,844 363,818L354,752Q341,747 329.5,740Q318,733 307,725L245,751" +
        "Q220,762 195,753Q170,744 156,721L109,639Q95,616 101,590Q107,564 128,547L181,507" +
        "Q180,500 180,493.5Q180,487 180,480Q180,473 180,466.5Q180,460 181,453L128,413" +
        "Q107,396 101,370Q95,344 109,321L156,239Q170,216 195,207Q220,198 245,209L307,235" +
        "Q318,227 330,220Q342,213 354,208L363,142Q367,116 386.5,98Q406,80 433,80L527,80" +
        "Q554,80 573.5,98Q593,116 597,142L606,208Q619,213 630.5,220Q642,227 653,235L715,209" +
        "Q740,198 765,207Q790,216 804,239L851,321Q865,344 859,370Q853,396 832,413L779,453" +
        "Q780,460 780,466.5Q780,473 780,480Q780,487 780,493.5Q780,500 778,507L831,547" +
        "Q852,564 858,590Q864,616 850,639L802,721Q788,744 763,753Q738,762 713,751L653,725" +
        "Q642,733 630,740Q618,747 606,752L597,818Q593,844 573.5,862Q554,880 527,880Z"

private const val SettingsInnerPath =
    "M440,800L519,800L533,694Q564,686 590.5,670.5Q617,655 639,633L738,674L777,606L691,541" +
        "Q696,527 698,511.5Q700,496 700,480Q700,464 698,448.5Q696,433 691,419L777,354L738,286" +
        "L639,328Q617,305 590.5,289.5Q564,274 533,266L520,160L441,160L427,266Q396,274 369.5,289.5" +
        "Q343,305 321,327L222,286L183,354L269,418Q264,433 262,448Q260,463 260,480" +
        "Q260,496 262,511Q264,526 269,541L183,606L222,674L321,632Q343,655 369.5,670.5" +
        "Q396,686 427,694Z"

private const val SettingsHubPath =
    "M482,620Q540,620 581,579Q622,538 622,480Q622,422 581,381Q540,340 482,340Q423,340 382.5,381" +
        "Q342,422 342,480Q342,538 382.5,579Q423,620 482,620Z"
