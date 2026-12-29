package com.theveloper.pixelplay.presentation.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Where the card that opens a [PaneBottomSheet] is on screen. */
@Stable
class PaneSheetAnchor {
    var boundsInWindow by mutableStateOf(Rect.Zero)

    /** True while the card fills the whole content area instead of sharing it with a list. */
    var isPaneExpanded by mutableStateOf(false)
}

/** The card that sheets opened below it line up with, or null to center them in the window. */
val LocalPaneSheetAnchor = staticCompositionLocalOf<PaneSheetAnchor?> { null }

@Immutable
internal data class PaneSheetPlacement(
    val maxWidth: Dp,
    /** Shift from the center of the window, positive to the right. */
    val offsetX: Dp
)

/**
 * Lines a bottom sheet up with its card: as wide as a card that shares the screen, and centered at
 * the usual sheet width in a card that fills it.
 */
internal fun resolvePaneSheetPlacement(
    paneLeft: Dp,
    paneWidth: Dp,
    windowWidth: Dp,
    isPaneExpanded: Boolean,
    defaultMaxWidth: Dp
): PaneSheetPlacement {
    if (paneWidth <= 0.dp || windowWidth <= 0.dp) return PaneSheetPlacement(defaultMaxWidth, 0.dp)
    return PaneSheetPlacement(
        maxWidth = if (isPaneExpanded) minOf(paneWidth, defaultMaxWidth) else paneWidth,
        offsetX = paneLeft + paneWidth / 2 - windowWidth / 2
    )
}

/** A [ModalBottomSheet] that lines up with the card it was opened from. See [LocalPaneSheetAnchor]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaneBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    /** Widest the sheet gets in a card that fills the screen. */
    maxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    contentColor: Color = contentColorFor(containerColor),
    content: @Composable ColumnScope.() -> Unit
) {
    val anchor = LocalPaneSheetAnchor.current
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    val placement = if (anchor == null) {
        PaneSheetPlacement(maxWidth, 0.dp)
    } else {
        with(LocalDensity.current) {
            resolvePaneSheetPlacement(
                paneLeft = anchor.boundsInWindow.left.toDp(),
                paneWidth = anchor.boundsInWindow.width.toDp(),
                windowWidth = windowWidthPx.toDp(),
                isPaneExpanded = anchor.isPaneExpanded,
                defaultMaxWidth = maxWidth
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = Modifier
            .absoluteOffset(x = placement.offsetX)
            .then(modifier),
        sheetState = sheetState,
        sheetMaxWidth = placement.maxWidth,
        containerColor = containerColor,
        contentColor = contentColor,
        content = content
    )
}
