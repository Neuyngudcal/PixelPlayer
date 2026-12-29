package com.theveloper.pixelplay.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.theveloper.pixelplay.data.model.Album
import com.theveloper.pixelplay.ui.theme.AppMotion

// M3 "Container transform" (m3.material.io/styles/motion/transitions) on phones: the Library album
// card itself grows into the AlbumDetail page, and shrinks back into the card on the way back.
//
// The page is laid out once at its final size. While it opens it is only drawn differently: clipped
// to a window that grows from the card to the full screen, with the artwork filling the top of that
// window and the rest of the page fading in near the end. Library stays still behind it.

/** Set to false to switch the feature off: AlbumDetail then opens with the normal page slide. */
const val EnableAlbumHeroTransition = true

/** Card shape of AlbumGridItemRedesigned. */
private val AlbumCardCorner = 20.dp

/** Width / height of the artwork on that card. */
private const val AlbumCardArtworkRatio = 1.5f

/** Share of the growth in which the page and the real card swap. Tiny, or they show side by side. */
private const val CardSwapFraction = 0.015f

/** Share of the growth in which the card color gives way to the page color. */
private const val CardTintFraction = 0.35f

/** The window keeps the corners of the card until it nearly fills the screen. */
private const val CornerReleaseFraction = 0.8f

/** The page content waits for this share of the opening. */
private const val ContentDelayFraction = 0.35f

val LocalAlbumHeroHandoff = staticCompositionLocalOf<AlbumHeroHandoff?> { null }

/** The running card <-> page transform for the AlbumDetail page below, or null for a normal page. */
val LocalAlbumContainerTransform = staticCompositionLocalOf<AlbumContainerTransform?> { null }

/** Where an album card is in the window, and its color. Remembers its last place once it is gone. */
@Stable
class AlbumCardAnchor {
    internal var coordinates: LayoutCoordinates? = null
    internal var color: Color = Color.Unspecified
    private var lastBounds: Rect? = null

    internal fun boundsInWindow(): Rect? {
        coordinates?.takeIf { it.isAttached }?.let { lastBounds = Rect(it.positionInWindow(), it.size.toSize()) }
        return lastBounds
    }
}

/** Hands the Album and its card from the Library grid to AlbumDetail, and knows which page is the hero. */
@Stable
class AlbumHeroHandoff {
    private var pendingAlbumId: Long? = null
    private var heroEntryId: String? = null
    private var seedAlbum: Album? = null
    private var heroCard: AlbumCardAnchor? = null
    private val cards = HashMap<Long, AlbumCardAnchor>()

    /** From the tap on the card until Library is back. Library must not dim or blur meanwhile. */
    var isActive by mutableStateOf(false)
        private set

    /** A Library grid card was tapped. */
    fun offer(album: Album) {
        pendingAlbumId = album.id
        seedAlbum = album
        heroCard = cards[album.id]
        isActive = true
    }

    /** Library is RESUMED again, so any hero transition (forward or back) has finished. */
    fun clear() {
        pendingAlbumId = null
        heroEntryId = null
        seedAlbum = null
        heroCard = null
        isActive = false
    }

    /** Album to draw on AlbumDetail's first frame, before Room answers. Only for the hero album. */
    fun seedFor(albumId: Long): Album? = seedAlbum?.takeIf { it.id == albumId }

    internal fun register(albumId: Long, card: AlbumCardAnchor) {
        cards[albumId] = card
    }

    internal fun unregister(albumId: Long, card: AlbumCardAnchor) {
        if (cards[albumId] === card) cards.remove(albumId)
    }

    /** The card on screen now, or the last place it had: Library is composed anew on the way back. */
    internal fun cardOf(albumId: Long): AlbumCardAnchor? =
        cards[albumId]?.takeIf { it.boundsInWindow() != null }?.also { heroCard = it } ?: heroCard

    internal fun isHeroForward(albumId: Long, entryId: String): Boolean {
        if (pendingAlbumId != albumId) return false
        heroEntryId = entryId // idempotent: enter and exit lambdas both call this
        return true
    }

    internal fun isHeroPop(entryId: String): Boolean = heroEntryId == entryId
}

/**
 * True for Library -> AlbumDetail opened from a Library grid card, and for the pop back from that
 * same AlbumDetail entry. Every other way into or out of AlbumDetail keeps the forward/backward slide.
 */
internal fun AnimatedContentTransitionScope<NavBackStackEntry>.isAlbumHeroTransition(
    albumHeroHandoff: AlbumHeroHandoff,
    heroAllowed: Boolean
): Boolean {
    if (!heroAllowed) return false
    val fromRoute = initialState.destination.route
    val toRoute = targetState.destination.route
    return when {
        fromRoute == Screen.Library.route && toRoute == Screen.AlbumDetail.route -> {
            val albumId = targetState.arguments?.getString("albumId")?.toLongOrNull() ?: return false
            albumHeroHandoff.isHeroForward(albumId, targetState.id)
        }
        fromRoute == Screen.AlbumDetail.route && toRoute == Screen.Library.route ->
            albumHeroHandoff.isHeroPop(initialState.id)
        else -> false
    }
}

/** Marks a Library grid card as a possible start of the transform. */
@Composable
internal fun Modifier.albumHeroCard(albumId: Long, cardColor: Color): Modifier {
    val handoff = LocalAlbumHeroHandoff.current ?: return this
    val anchor = remember { AlbumCardAnchor() }
    SideEffect { anchor.color = cardColor }
    DisposableEffect(handoff, albumId) {
        handoff.register(albumId, anchor)
        onDispose { handoff.unregister(albumId, anchor) }
    }
    return onPlaced { anchor.coordinates = it }
}

/** Progress of the transform, read only while drawing. */
@Stable
class AlbumContainerTransform internal constructor(
    private val albumId: Long,
    private val handoff: AlbumHeroHandoff,
    private val growth: State<Float>,
    private val content: State<Float>
) {
    internal var pageCoordinates: LayoutCoordinates? = null

    /** 0 = the card, 1 = the full page. */
    internal val progress: Float get() = growth.value.coerceIn(0f, 1f)

    /** Alpha of everything on the page except its background and artwork. */
    val contentAlpha: Float get() = content.value.coerceIn(0f, 1f)

    internal val isRunning: Boolean get() = progress < 1f

    /** Bounds of the card inside the page. */
    internal fun cardBounds(page: Size): Rect {
        val card = handoff.cardOf(albumId)?.boundsInWindow() ?: return Rect(Offset.Zero, page)
        val origin = pageCoordinates?.takeIf { it.isAttached }?.positionInWindow() ?: Offset.Zero
        return card.translate(-origin)
    }

    internal fun cardColor(): Color = handoff.cardOf(albumId)?.color ?: Color.Unspecified

    /** The part of the page that shows now. */
    internal fun window(page: Size): Rect = lerp(cardBounds(page), Rect(Offset.Zero, page), progress)
}

/**
 * Creates the transform for the AlbumDetail entry [entry], or null if it was not opened from a Library
 * grid card. Call it inside the destination, so that it runs on the transition of the NavHost and
 * follows the finger during predictive back.
 */
@Composable
internal fun AnimatedVisibilityScope.rememberAlbumContainerTransform(
    handoff: AlbumHeroHandoff,
    navController: NavController,
    entry: NavBackStackEntry,
    heroAllowed: Boolean
): AlbumContainerTransform? {
    val albumId = entry.arguments?.getString("albumId")?.toLongOrNull()
    val isHero = remember(entry.id) { handoff.isHeroPop(entry.id) }
    if (albumId == null || !isHero || !heroAllowed) return null

    // Coming back here from a page further on is a normal "back", not an opening card.
    var hasOpened by rememberSaveable(entry.id) { mutableStateOf(false) }
    LaunchedEffect(transition.currentState) {
        if (transition.currentState == EnterExitState.Visible) hasOpened = true
    }
    // Decided once per exit: the back stack changes in the middle of a back gesture.
    val isLeaving = transition.targetState == EnterExitState.PostExit
    val leavesByGesture = remember(isLeaving) { isLeaving && navController.currentBackStackEntry?.id == entry.id }
    val leavesToLibrary = remember(isLeaving) {
        isLeaving && (leavesByGesture || navController.currentBackStackEntry?.destination?.route == Screen.Library.route)
    }
    val valueFor: (EnterExitState) -> Float = { state ->
        when (state) {
            EnterExitState.PreEnter -> if (hasOpened) 1f else 0f
            EnterExitState.Visible -> 1f
            EnterExitState.PostExit -> if (leavesToLibrary) 0f else 1f
        }
    }

    val growth = transition.animateFloat(
        transitionSpec = {
            when {
                targetState != EnterExitState.PostExit ->
                    tween(AppMotion.DURATION_CONTAINER, easing = AppMotion.EasingEmphasized)
                // Barely shrinks under the finger, then finishes quickly once it is released.
                leavesByGesture -> tween(AppMotion.DURATION_PAGE, easing = AppMotion.EasingEmphasizedAccelerate)
                else -> tween(AppMotion.DURATION_SWITCH, easing = AppMotion.EasingEmphasized)
            }
        },
        label = "albumContainerGrowth"
    ) { valueFor(it) }
    val content = transition.animateFloat(
        transitionSpec = {
            when {
                targetState != EnterExitState.PostExit -> {
                    val wait = (AppMotion.DURATION_CONTAINER * ContentDelayFraction).toInt()
                    tween(AppMotion.DURATION_CONTAINER - wait, delayMillis = wait, easing = LinearEasing)
                }
                leavesByGesture -> tween(AppMotion.DURATION_PAGE, easing = AppMotion.EasingEmphasizedAccelerate)
                // Gone before the page is small, so that no text is left on the artwork.
                else -> tween(AppMotion.DURATION_QUICK, easing = LinearEasing)
            }
        },
        label = "albumContainerContent"
    ) { valueFor(it) }

    return remember(albumId, handoff, growth, content) {
        AlbumContainerTransform(albumId = albumId, handoff = handoff, growth = growth, content = content)
    }
}

private class WindowShape(private val window: Rect, private val corner: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(window, CornerRadius(corner)))
}

/** Goes around the whole AlbumDetail page, background included: shows only the growing window. */
internal fun Modifier.albumContainerWindow(transform: AlbumContainerTransform?): Modifier {
    if (transform == null) return this
    return this
        .onPlaced { transform.pageCoordinates = it }
        .graphicsLayer {
            if (transform.isRunning) {
                val progress = transform.progress
                val released = ((progress - CornerReleaseFraction) / (1f - CornerReleaseFraction)).coerceIn(0f, 1f)
                shape = WindowShape(transform.window(size), AlbumCardCorner.toPx() * (1f - released))
                clip = true
                // The real card shows through at both ends, so its text does not blink.
                alpha = (progress / CardSwapFraction).coerceIn(0f, 1f)
            }
        }
        .drawWithContent {
            drawContent()
            val tint = (1f - transform.progress / CardTintFraction).coerceIn(0f, 1f)
            val cardColor = transform.cardColor()
            if (tint > 0f && cardColor != Color.Unspecified) {
                val window = transform.window(size)
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to cardColor,
                        startY = window.top,
                        endY = window.top + window.width / AlbumCardArtworkRatio
                    ),
                    topLeft = window.topLeft,
                    size = window.size,
                    alpha = tint
                )
            }
        }
}

/** The artwork area of the page header: fills the top of the growing window. */
internal fun Modifier.albumContainerArtwork(transform: AlbumContainerTransform?): Modifier {
    if (transform == null) return this
    return graphicsLayer {
        val page = transform.pageCoordinates
        if (transform.isRunning && page != null && size.width > 0f) {
            val pageSize = page.size.toSize()
            val window = transform.window(pageSize)
            val card = transform.cardBounds(pageSize)
            val scale = window.width / size.width
            // Both crop the artwork around its center, the header to a taller area than the card.
            val cropShift = (card.width / AlbumCardArtworkRatio - size.height * (card.width / size.width)) / 2f
            transformOrigin = TransformOrigin(0f, 0f)
            // One flat picture: scaled apart, the shade ends before the artwork and leaves a thin line.
            compositingStrategy = CompositingStrategy.Offscreen
            scaleX = scale
            scaleY = scale
            translationX = window.left
            translationY = window.top + lerp(cropShift, 0f, transform.progress)
        }
    }
}

/** Everything on the page that is not artwork: fades in once the window is nearly open. */
internal fun Modifier.albumContainerContent(transform: AlbumContainerTransform?): Modifier =
    if (transform == null) this else graphicsLayer { alpha = transform.contentAlpha }
