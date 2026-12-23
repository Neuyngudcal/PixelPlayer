package com.theveloper.pixelplay.utils.shapes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private fun Path.addRoundedPolygon(vertices: List<Offset>, cornerRadiusPx: Float) {
    if (vertices.size < 3) return
    val count = vertices.size
    for (i in 0 until count) {
        val prev = vertices[(i - 1 + count) % count]
        val curr = vertices[i]
        val next = vertices[(i + 1) % count]

        val toPrevX = prev.x - curr.x
        val toPrevY = prev.y - curr.y
        val prevLen = hypot(toPrevX, toPrevY)

        val toNextX = next.x - curr.x
        val toNextY = next.y - curr.y
        val nextLen = hypot(toNextX, toNextY)

        if (prevLen == 0f || nextLen == 0f) {
            if (i == 0) moveTo(curr.x, curr.y) else lineTo(curr.x, curr.y)
            continue
        }

        // Clamp the corner setback so adjacent corners never cross on short edges.
        val setback = cornerRadiusPx.coerceIn(0f, min(prevLen, nextLen) * 0.45f)
        val startX = curr.x + (toPrevX / prevLen) * setback
        val startY = curr.y + (toPrevY / prevLen) * setback
        val endX = curr.x + (toNextX / nextLen) * setback
        val endY = curr.y + (toNextY / nextLen) * setback

        if (i == 0) {
            moveTo(startX, startY)
        } else {
            lineTo(startX, startY)
        }
        if (setback > 0f) {
            quadraticTo(curr.x, curr.y, endX, endY)
        }
    }
    close()
}

fun createHexagonShape() = object : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = min(size.width, size.height) / 2f
        val angleStep = 2.0 * PI / 6.0
        val path = Path().apply {
            moveTo(cx + radius, cy)
            for (i in 1 until 6) {
                lineTo(
                    cx + radius * cos(angleStep * i).toFloat(),
                    cy + radius * sin(angleStep * i).toFloat()
                )
            }
            close()
        }
        return Outline.Generic(path)
    }
}

fun createRoundedTriangleShape() = createRoundedTriangleShape(cornerRadius = Dp(0f))

fun createSemiCircleShape() = createSemiCircleShape(cornerRadius = Dp(0f))

/**
 * Creates a regular hexagon shape with rounded corners strictly bounded inside [size].
 */
fun createRoundedHexagonShape(cornerRadius: Dp) = object : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = min(size.width, size.height) / 2f
        val cornerRadiusPx = with(density) { cornerRadius.toPx() }.coerceAtLeast(0f)

        val vertices = (0 until 6).map { i ->
            val angle = (PI / 3.0) * i
            Offset(
                x = cx + radius * cos(angle).toFloat(),
                y = cy + radius * sin(angle).toFloat()
            )
        }

        val path = Path().apply {
            addRoundedPolygon(vertices, cornerRadiusPx)
        }
        return Outline.Generic(path)
    }
}

/**
 * Creates a triangle shape with rounded corners strictly bounded inside [size].
 */
fun createRoundedTriangleShape(cornerRadius: Dp) = object : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cornerRadiusPx = with(density) { cornerRadius.toPx() }.coerceAtLeast(0f)
        val vertices = listOf(
            Offset(size.width / 2f, 0f),
            Offset(size.width, size.height),
            Offset(0f, size.height)
        )
        val path = Path().apply {
            addRoundedPolygon(vertices, cornerRadiusPx)
        }
        return Outline.Generic(path)
    }
}

/**
 * Creates an upper semicircle shape with optional rounded bottom corners bounded inside [size].
 */
fun createSemiCircleShape(cornerRadius: Dp) = object : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val width = size.width
        val height = size.height
        val radius = min(width / 2f, height).coerceAtLeast(0f)
        val cornerPx = with(density) { cornerRadius.toPx() }.coerceIn(0f, radius * 0.5f)
        val cx = width / 2f
        val baseY = (height + radius) / 2f
        val topY = baseY - radius

        val path = Path().apply {
            if (radius <= 0f) return@apply
            val arcRect = Rect(
                left = cx - radius,
                top = topY,
                right = cx + radius,
                bottom = baseY + radius
            )
            // Sweep along the upper arc from left (180°) to right (0°).
            arcTo(
                rect = arcRect,
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = true
            )
            if (cornerPx > 0f) {
                quadraticTo(cx + radius, baseY, cx + radius - cornerPx, baseY)
                lineTo(cx - radius + cornerPx, baseY)
                quadraticTo(cx - radius, baseY, cx - radius, baseY - cornerPx)
            } else {
                lineTo(cx - radius, baseY)
            }
            close()
        }
        return Outline.Generic(path)
    }
}