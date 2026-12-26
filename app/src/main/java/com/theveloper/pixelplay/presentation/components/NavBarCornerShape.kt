package com.theveloper.pixelplay.presentation.components

import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.data.preferences.NavBarCorner
import com.theveloper.pixelplay.data.preferences.NavBarStyle
import com.theveloper.pixelplay.data.preferences.defaultNavBarCorners
import racra.compose.smooth_corner_rect_library.AbsoluteSmoothCornerShape

/** Radius of a floating bar corner that the user did not choose to round. */
private val NavBarFloatingRestCornerRadius = 10.dp

@Immutable
internal data class NavBarCornerRadii(
    val topLeft: Dp,
    val topRight: Dp,
    val bottomLeft: Dp,
    val bottomRight: Dp
)

/**
 * Radius of each corner of the bottom navigation bar.
 *
 * @param joinedToMiniPlayer true while the mini player sits on top of the bar. With the default
 * corners, the floating bar is fully round as soon as nothing sits on it.
 */
internal fun resolveNavBarCornerRadii(
    navBarStyle: String,
    radius: Dp,
    roundedCorners: Set<NavBarCorner>,
    joinedToMiniPlayer: Boolean
): NavBarCornerRadii {
    val isFullWidth = navBarStyle == NavBarStyle.FULL_WIDTH
    val rest = if (isFullWidth) 0.dp else NavBarFloatingRestCornerRadius
    val topRest = if (
        !isFullWidth && !joinedToMiniPlayer && roundedCorners == defaultNavBarCorners(navBarStyle)
    ) {
        radius
    } else {
        rest
    }
    fun radiusOf(corner: NavBarCorner, restRadius: Dp) = if (corner in roundedCorners) radius else restRadius
    return NavBarCornerRadii(
        topLeft = radiusOf(NavBarCorner.TOP_LEFT, topRest),
        topRight = radiusOf(NavBarCorner.TOP_RIGHT, topRest),
        bottomLeft = radiusOf(NavBarCorner.BOTTOM_LEFT, rest),
        bottomRight = radiusOf(NavBarCorner.BOTTOM_RIGHT, rest)
    )
}

/** Corners are physical (left stays left in RTL), because they are matched to the device's own corners. */
internal fun navBarCornerShape(radii: NavBarCornerRadii, useSmoothCorners: Boolean): Shape =
    if (useSmoothCorners) {
        // Legacy: the user picks the radius of each corner, so no fixed ShapeCache shape fits.
        AbsoluteSmoothCornerShape(
            cornerRadiusTL = radii.topLeft,
            smoothnessAsPercentTL = 60,
            cornerRadiusTR = radii.topRight,
            smoothnessAsPercentTR = 60,
            cornerRadiusBL = radii.bottomLeft,
            smoothnessAsPercentBL = 60,
            cornerRadiusBR = radii.bottomRight,
            smoothnessAsPercentBR = 60
        )
    } else {
        AbsoluteRoundedCornerShape(
            topLeft = radii.topLeft,
            topRight = radii.topRight,
            bottomRight = radii.bottomRight,
            bottomLeft = radii.bottomLeft
        )
    }
