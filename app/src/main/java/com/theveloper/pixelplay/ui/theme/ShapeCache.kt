package com.theveloper.pixelplay.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import racra.compose.smooth_corner_rect_library.AbsoluteSmoothCornerShape
import java.util.concurrent.ConcurrentHashMap

/**
 * OPT #6 — Cached instances of frequently-used AbsoluteSmoothCornerShape.
 *
 * AbsoluteSmoothCornerShape is significantly more expensive than RoundedCornerShape because it
 * computes cubic Bézier curves analytically. In LazyColumn items (song cards, album cards, etc.)
 * each item pays this cost on first composition. By reusing singleton instances we avoid
 * repeated Path construction for the most common radii.
 *
 * Usage:
 *   Modifier.clip(ShapeCache.smooth12)
 *   Modifier.background(color, ShapeCache.smooth16)
 */
object ShapeCache {
    private const val DEFAULT_SMOOTHNESS = 60

    /** 4dp smooth corners — segmented inner edges, compact list items */
    val smooth4 = AbsoluteSmoothCornerShape(cornerRadius = 4.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 6dp smooth corners */
    val smooth6 = AbsoluteSmoothCornerShape(cornerRadius = 6.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 8dp smooth corners — compact chips, small surfaces */
    val smooth8 = AbsoluteSmoothCornerShape(cornerRadius = 8.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 10dp smooth corners */
    val smooth10 = AbsoluteSmoothCornerShape(cornerRadius = 10.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 12dp smooth corners — song list items, small cards */
    val smooth12 = AbsoluteSmoothCornerShape(cornerRadius = 12.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 14dp smooth corners */
    val smooth14 = AbsoluteSmoothCornerShape(cornerRadius = 14.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 16dp smooth corners — album cards, playlist items */
    val smooth16 = AbsoluteSmoothCornerShape(cornerRadius = 16.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 18dp smooth corners — action chips, compact cards */
    val smooth18 = AbsoluteSmoothCornerShape(cornerRadius = 18.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 20dp smooth corners — larger cards */
    val smooth20 = AbsoluteSmoothCornerShape(cornerRadius = 20.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 22dp smooth corners — settings cards, playlist cards */
    val smooth22 = AbsoluteSmoothCornerShape(cornerRadius = 22.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 24dp smooth corners — dialog surfaces */
    val smooth24 = AbsoluteSmoothCornerShape(cornerRadius = 24.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 26dp smooth corners — featured cards, selection pills */
    val smooth26 = AbsoluteSmoothCornerShape(cornerRadius = 26.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 28dp smooth corners */
    val smooth28 = AbsoluteSmoothCornerShape(cornerRadius = 28.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 30dp smooth corners — expressive hero banners, dialogs */
    val smooth30 = AbsoluteSmoothCornerShape(cornerRadius = 30.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 32dp smooth corners — bottom sheets, floating panels */
    val smooth32 = AbsoluteSmoothCornerShape(cornerRadius = 32.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 36dp smooth corners — large expressive containers */
    val smooth36 = AbsoluteSmoothCornerShape(cornerRadius = 36.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** Fully smooth (pill) — 50dp, used for buttons and chips */
    val smoothPill = AbsoluteSmoothCornerShape(cornerRadius = 50.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    /** 60dp smooth corners — extra-large pills and active items */
    val smooth60 = AbsoluteSmoothCornerShape(cornerRadius = 60.dp, smoothnessAsPercent = DEFAULT_SMOOTHNESS)

    // Directional top-rounded shapes (flat bottom)
    val smoothTop20 = directionalSmooth(top = 20.dp, bottom = 0.dp)
    val smoothTop24 = directionalSmooth(top = 24.dp, bottom = 0.dp)
    val smoothTop28 = directionalSmooth(top = 28.dp, bottom = 0.dp)
    val smoothTop32 = directionalSmooth(top = 32.dp, bottom = 0.dp)
    val smoothTop34 = directionalSmooth(top = 34.dp, bottom = 0.dp)
    val smoothTop36 = directionalSmooth(top = 36.dp, bottom = 0.dp)

    // Directional bottom-rounded shapes (flat top)
    val smoothBottom20 = directionalSmooth(top = 0.dp, bottom = 20.dp)
    val smoothBottom24 = directionalSmooth(top = 0.dp, bottom = 24.dp)
    val smoothBottom28 = directionalSmooth(top = 0.dp, bottom = 28.dp)
    val smoothBottom32 = directionalSmooth(top = 0.dp, bottom = 32.dp)

    // Horizontal split / pill-group shapes
    val smoothStart50End8 = horizontalSmooth(start = 50.dp, end = 8.dp)
    val smoothStart8End50 = horizontalSmooth(start = 8.dp, end = 50.dp)
    val smoothStart50End0 = horizontalSmooth(start = 50.dp, end = 0.dp)
    val smoothStart0End50 = horizontalSmooth(start = 0.dp, end = 50.dp)
    val smoothStart60End14 = horizontalSmooth(start = 60.dp, end = 14.dp)
    val smoothStart14End60 = horizontalSmooth(start = 14.dp, end = 60.dp)
    val smoothStart26End8 = horizontalSmooth(start = 26.dp, end = 8.dp)
    val smoothStart8End26 = horizontalSmooth(start = 8.dp, end = 26.dp)

    // Standard segmented list group shapes (20dp outer, 4dp inner)
    val smoothSegmentedSingle20 = smooth20
    val smoothSegmentedTop20_4 = directionalSmooth(top = 20.dp, bottom = 4.dp)
    val smoothSegmentedMiddle4 = smooth4
    val smoothSegmentedBottom20_4 = directionalSmooth(top = 4.dp, bottom = 20.dp)

    // Additional segmented presets (22/4, 22/8, 24/4, 16/4)
    val smoothSegmentedTop22_4 = directionalSmooth(top = 22.dp, bottom = 4.dp)
    val smoothSegmentedBottom22_4 = directionalSmooth(top = 4.dp, bottom = 22.dp)
    val smoothSegmentedTop22_8 = directionalSmooth(top = 22.dp, bottom = 8.dp)
    val smoothSegmentedBottom22_8 = directionalSmooth(top = 8.dp, bottom = 22.dp)
    val smoothSegmentedTop24_4 = directionalSmooth(top = 24.dp, bottom = 4.dp)
    val smoothSegmentedBottom24_4 = directionalSmooth(top = 4.dp, bottom = 24.dp)
    val smoothSegmentedTop16_4 = directionalSmooth(top = 16.dp, bottom = 4.dp)
    val smoothSegmentedBottom16_4 = directionalSmooth(top = 4.dp, bottom = 16.dp)

    private enum class SegmentPosition {
        SINGLE,
        TOP,
        MIDDLE,
        BOTTOM,
    }

    private data class SegmentedShapeKey(
        val position: SegmentPosition,
        val outerValue: Float,
        val innerValue: Float,
    )

    private val segmentedCache = ConcurrentHashMap<SegmentedShapeKey, AbsoluteSmoothCornerShape>()

    /**
     * Returns a cached [AbsoluteSmoothCornerShape] for an item at [index] in a vertical
     * segmented group of [count] items, avoiding per-composition shape allocation.
     */
    fun segmentedSmooth(
        index: Int,
        count: Int,
        outerRadius: Dp = 20.dp,
        innerRadius: Dp = 4.dp,
    ): AbsoluteSmoothCornerShape {
        val position = when {
            count <= 1 -> SegmentPosition.SINGLE
            index <= 0 -> SegmentPosition.TOP
            index >= count - 1 -> SegmentPosition.BOTTOM
            else -> SegmentPosition.MIDDLE
        }

        if (outerRadius == 20.dp && innerRadius == 4.dp) {
            return when (position) {
                SegmentPosition.SINGLE -> smoothSegmentedSingle20
                SegmentPosition.TOP -> smoothSegmentedTop20_4
                SegmentPosition.MIDDLE -> smoothSegmentedMiddle4
                SegmentPosition.BOTTOM -> smoothSegmentedBottom20_4
            }
        }
        if (outerRadius == 22.dp && innerRadius == 4.dp) {
            return when (position) {
                SegmentPosition.SINGLE -> smooth22
                SegmentPosition.TOP -> smoothSegmentedTop22_4
                SegmentPosition.MIDDLE -> smoothSegmentedMiddle4
                SegmentPosition.BOTTOM -> smoothSegmentedBottom22_4
            }
        }
        if (outerRadius == 22.dp && innerRadius == 8.dp) {
            return when (position) {
                SegmentPosition.SINGLE -> smooth22
                SegmentPosition.TOP -> smoothSegmentedTop22_8
                SegmentPosition.MIDDLE -> smooth8
                SegmentPosition.BOTTOM -> smoothSegmentedBottom22_8
            }
        }
        if (outerRadius == 24.dp && innerRadius == 4.dp) {
            return when (position) {
                SegmentPosition.SINGLE -> smooth24
                SegmentPosition.TOP -> smoothSegmentedTop24_4
                SegmentPosition.MIDDLE -> smoothSegmentedMiddle4
                SegmentPosition.BOTTOM -> smoothSegmentedBottom24_4
            }
        }
        if (outerRadius == 16.dp && innerRadius == 4.dp) {
            return when (position) {
                SegmentPosition.SINGLE -> smooth16
                SegmentPosition.TOP -> smoothSegmentedTop16_4
                SegmentPosition.MIDDLE -> smoothSegmentedMiddle4
                SegmentPosition.BOTTOM -> smoothSegmentedBottom16_4
            }
        }

        val key = SegmentedShapeKey(position, outerRadius.value, innerRadius.value)
        return segmentedCache.getOrPut(key) {
            when (position) {
                SegmentPosition.SINGLE -> AbsoluteSmoothCornerShape(
                    cornerRadius = outerRadius,
                    smoothnessAsPercent = DEFAULT_SMOOTHNESS,
                )
                SegmentPosition.TOP -> directionalSmooth(top = outerRadius, bottom = innerRadius)
                SegmentPosition.MIDDLE -> AbsoluteSmoothCornerShape(
                    cornerRadius = innerRadius,
                    smoothnessAsPercent = DEFAULT_SMOOTHNESS,
                )
                SegmentPosition.BOTTOM -> directionalSmooth(top = innerRadius, bottom = outerRadius)
            }
        }
    }

    private fun directionalSmooth(top: Dp, bottom: Dp): AbsoluteSmoothCornerShape =
        AbsoluteSmoothCornerShape(
            cornerRadiusTL = top,
            cornerRadiusTR = top,
            cornerRadiusBL = bottom,
            cornerRadiusBR = bottom,
            smoothnessAsPercentTL = DEFAULT_SMOOTHNESS,
            smoothnessAsPercentTR = DEFAULT_SMOOTHNESS,
            smoothnessAsPercentBL = DEFAULT_SMOOTHNESS,
            smoothnessAsPercentBR = DEFAULT_SMOOTHNESS,
        )

    private fun horizontalSmooth(start: Dp, end: Dp): AbsoluteSmoothCornerShape =
        AbsoluteSmoothCornerShape(
            cornerRadiusTL = start,
            cornerRadiusBL = start,
            cornerRadiusTR = end,
            cornerRadiusBR = end,
            smoothnessAsPercentTL = DEFAULT_SMOOTHNESS,
            smoothnessAsPercentBL = DEFAULT_SMOOTHNESS,
            smoothnessAsPercentTR = DEFAULT_SMOOTHNESS,
            smoothnessAsPercentBR = DEFAULT_SMOOTHNESS,
        )
}
