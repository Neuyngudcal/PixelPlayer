package com.theveloper.pixelplay.ui.theme

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import racra.compose.smooth_corner_rect_library.AbsoluteSmoothCornerShape

class ShapeCacheTest {

    @Test
    fun `segmentedSmooth single item returns smoothSegmentedSingle20 for default radii`() {
        val single = ShapeCache.segmentedSmooth(index = 0, count = 1)

        assertThat(single).isSameInstanceAs(ShapeCache.smoothSegmentedSingle20)
        assertThat(single.topStart).isEqualTo(CornerSize(20.dp))
        assertThat(single.topEnd).isEqualTo(CornerSize(20.dp))
        assertThat(single.bottomStart).isEqualTo(CornerSize(20.dp))
        assertThat(single.bottomEnd).isEqualTo(CornerSize(20.dp))
    }

    @Test
    fun `segmentedSmooth multi-item maps first middle and last to outer and inner corners`() {
        val first = ShapeCache.segmentedSmooth(index = 0, count = 3)
        val middle = ShapeCache.segmentedSmooth(index = 1, count = 3)
        val last = ShapeCache.segmentedSmooth(index = 2, count = 3)

        assertThat(first).isSameInstanceAs(ShapeCache.smoothSegmentedTop20_4)
        assertThat(first.topStart).isEqualTo(CornerSize(20.dp))
        assertThat(first.topEnd).isEqualTo(CornerSize(20.dp))
        assertThat(first.bottomStart).isEqualTo(CornerSize(4.dp))
        assertThat(first.bottomEnd).isEqualTo(CornerSize(4.dp))

        assertThat(middle).isSameInstanceAs(ShapeCache.smoothSegmentedMiddle4)
        assertThat(middle.topStart).isEqualTo(CornerSize(4.dp))
        assertThat(middle.topEnd).isEqualTo(CornerSize(4.dp))
        assertThat(middle.bottomStart).isEqualTo(CornerSize(4.dp))
        assertThat(middle.bottomEnd).isEqualTo(CornerSize(4.dp))

        assertThat(last).isSameInstanceAs(ShapeCache.smoothSegmentedBottom20_4)
        assertThat(last.topStart).isEqualTo(CornerSize(4.dp))
        assertThat(last.topEnd).isEqualTo(CornerSize(4.dp))
        assertThat(last.bottomStart).isEqualTo(CornerSize(20.dp))
        assertThat(last.bottomEnd).isEqualTo(CornerSize(20.dp))
    }

    @Test
    fun `segmentedSmooth reuses cached instances across supported presets and smoothness 60`() {
        val presets = listOf(
            20.dp to 4.dp,
            22.dp to 4.dp,
            24.dp to 4.dp,
            16.dp to 4.dp,
        )

        presets.forEach { (outer, inner) ->
            val singleA = ShapeCache.segmentedSmooth(index = 0, count = 1, outerRadius = outer, innerRadius = inner)
            val singleB = ShapeCache.segmentedSmooth(index = 0, count = 1, outerRadius = outer, innerRadius = inner)
            val topA = ShapeCache.segmentedSmooth(index = 0, count = 3, outerRadius = outer, innerRadius = inner)
            val topB = ShapeCache.segmentedSmooth(index = 0, count = 3, outerRadius = outer, innerRadius = inner)
            val middleA = ShapeCache.segmentedSmooth(index = 1, count = 3, outerRadius = outer, innerRadius = inner)
            val middleB = ShapeCache.segmentedSmooth(index = 1, count = 3, outerRadius = outer, innerRadius = inner)
            val bottomA = ShapeCache.segmentedSmooth(index = 2, count = 3, outerRadius = outer, innerRadius = inner)
            val bottomB = ShapeCache.segmentedSmooth(index = 2, count = 3, outerRadius = outer, innerRadius = inner)

            assertThat(singleA).isSameInstanceAs(singleB)
            assertThat(topA).isSameInstanceAs(topB)
            assertThat(middleA).isSameInstanceAs(middleB)
            assertThat(bottomA).isSameInstanceAs(bottomB)

            assertThat(singleA).isEqualTo(
                AbsoluteSmoothCornerShape(cornerRadius = outer, smoothnessAsPercent = 60)
            )
            assertThat(topA).isEqualTo(
                AbsoluteSmoothCornerShape(
                    cornerRadiusTL = outer,
                    cornerRadiusTR = outer,
                    cornerRadiusBL = inner,
                    cornerRadiusBR = inner,
                    smoothnessAsPercentTL = 60,
                    smoothnessAsPercentTR = 60,
                    smoothnessAsPercentBL = 60,
                    smoothnessAsPercentBR = 60,
                )
            )
            assertThat(middleA).isEqualTo(
                AbsoluteSmoothCornerShape(cornerRadius = inner, smoothnessAsPercent = 60)
            )
            assertThat(bottomA).isEqualTo(
                AbsoluteSmoothCornerShape(
                    cornerRadiusTL = inner,
                    cornerRadiusTR = inner,
                    cornerRadiusBL = outer,
                    cornerRadiusBR = outer,
                    smoothnessAsPercentTL = 60,
                    smoothnessAsPercentTR = 60,
                    smoothnessAsPercentBL = 60,
                    smoothnessAsPercentBR = 60,
                )
            )
        }

        // Also verify dynamic/non-preset cache reuse and smoothnessAsPercent == 60
        val customTopA = ShapeCache.segmentedSmooth(index = 0, count = 2, outerRadius = 18.dp, innerRadius = 6.dp)
        val customTopB = ShapeCache.segmentedSmooth(index = 0, count = 2, outerRadius = 18.dp, innerRadius = 6.dp)
        assertThat(customTopA).isSameInstanceAs(customTopB)
        assertThat(customTopA).isEqualTo(
            AbsoluteSmoothCornerShape(
                cornerRadiusTL = 18.dp,
                cornerRadiusTR = 18.dp,
                cornerRadiusBL = 6.dp,
                cornerRadiusBR = 6.dp,
                smoothnessAsPercentTL = 60,
                smoothnessAsPercentTR = 60,
                smoothnessAsPercentBL = 60,
                smoothnessAsPercentBR = 60,
            )
        )
    }
}
