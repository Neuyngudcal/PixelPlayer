package com.theveloper.pixelplay.data.preferences

/** A physical corner of the bottom navigation bar that the user can choose to round. */
enum class NavBarCorner(val storageKey: String) {
    TOP_LEFT("top_left"),
    TOP_RIGHT("top_right"),
    BOTTOM_LEFT("bottom_left"),
    BOTTOM_RIGHT("bottom_right");

    companion object {
        fun fromStorageKeys(keys: Set<String>): Set<NavBarCorner> =
            entries.filterTo(mutableSetOf()) { it.storageKey in keys }
    }
}

/** Corners rounded until the user picks others: the ones that face the edge of the bar's own shape. */
fun defaultNavBarCorners(navBarStyle: String): Set<NavBarCorner> =
    if (navBarStyle == NavBarStyle.FULL_WIDTH) {
        setOf(NavBarCorner.TOP_LEFT, NavBarCorner.TOP_RIGHT)
    } else {
        setOf(NavBarCorner.BOTTOM_LEFT, NavBarCorner.BOTTOM_RIGHT)
    }
