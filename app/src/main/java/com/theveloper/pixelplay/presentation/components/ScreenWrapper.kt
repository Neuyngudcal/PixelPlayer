package com.theveloper.pixelplay.presentation.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.util.UnstableApi
import androidx.navigation.compose.currentBackStackEntryAsState
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import com.theveloper.pixelplay.presentation.navigation.AOSP_TRANSITION_DURATION
import com.theveloper.pixelplay.presentation.navigation.LocalNavAnimatedVisibilityScope
import com.theveloper.pixelplay.presentation.navigation.M3EmphasizedEasing
import com.theveloper.pixelplay.presentation.navigation.isMainRootRoute
import com.theveloper.pixelplay.ui.theme.LocalPixelPlayWindowInfo
import com.theveloper.pixelplay.ui.theme.PixelPlayStatusBarStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState


// Dim/blur ramp in late (accelerate) so the screen behind stays readable at the start of a push.
private val DepthEffectEasing = CubicBezierEasing(0.5f, 0f, 0.8f, 0.2f)

@OptIn(UnstableApi::class)
@Composable
fun ScreenWrapper(
    navController: androidx.navigation.NavController,
    playerViewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    wrapInTabletFloatingPane: Boolean = false,
    content: @Composable () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    
    // Lifecycle State
    val initialCurrentState = lifecycleOwner.lifecycle.currentStateAsState().value
    var isResumed by remember { mutableStateOf(initialCurrentState.isAtLeast(Lifecycle.State.RESUMED)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isResumed = true
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                isResumed = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Collect states to subscribe Compose to their updates. Every event that changes the back
    // stack (navigate / pop commit) emits currentBackStackEntry, so reading these here is what
    // triggers recomposition; the synchronous navController properties below are then re-read
    // with frame-perfect values.
    val syncVisibleEntries by navController.visibleEntries.collectAsStateWithLifecycle()
    val currentBackStackEntryState by navController.currentBackStackEntryAsState()

    val useNavigationRail = LocalPixelPlayWindowInfo.current.useNavigationRail
    val myEntry = lifecycleOwner as? androidx.navigation.NavBackStackEntry
    val myRoute = myEntry?.destination?.route
    val isMainRootScreen = isMainRootRoute(myRoute, useNavigationRail = useNavigationRail)
    val hasVisibleNonMainRootScreen = syncVisibleEntries.any { entry ->
        entry.destination.route?.let { route ->
            !isMainRootRoute(route, useNavigationRail = useNavigationRail)
        } == true
    }
    val shouldRunDepthEffects = !isMainRootScreen || hasVisibleNonMainRootScreen

    // Dim/Blur Logic: the screen "behind" during any transition — forward push, committed pop,
    // or an in-progress predictive back gesture — is always the entry directly below the top of
    // the back stack, i.e. previousBackStackEntry. The incoming screen of a committed pop is
    // currentBackStackEntry (never previous), so it stays clear, and the exiting screen of a pop
    // is no longer in the back stack at all, so it stays clear too.
    //
    // We deliberately do NOT detect "behind" through visibleEntries: when a predictive back
    // gesture starts, prepareForTransition() raises the previous entry to STARTED without
    // re-emitting the visibleEntries StateFlow (NavHost composes the previous entry directly,
    // bypassing visibleEntries — see the comment inside NavHost's AnimatedContent). On a clean
    // gesture the behind screen therefore never appeared in visibleEntries, but after a
    // CANCELLED gesture the entry lingered in the transition set and the next flow emission
    // included it — which made the blur/dim work only on every other back gesture.
    //
    // previousBackStackEntry is a plain synchronous property; the currentBackStackEntryState
    // reference makes Compose re-read it on every navigate/pop commit (both change together).
    val previousEntryId = navController.previousBackStackEntry?.id.also { _ -> currentBackStackEntryState }
    val shouldDim = myEntry != null && previousEntryId == myEntry.id

    val disableBlurAllOver by playerViewModel.disableBlurAllOver.collectAsStateWithLifecycle()

    val transition = animatedVisibilityScope?.transition

    // Declarative Animations
    val targetRadius = if (shouldRunDepthEffects && !isResumed) 32f else 0f
    val animatedCornerRadius = if (transition != null) {
        val animatedValue by transition.animateFloat(
            // Same duration + easing as the AOSP slide/scale so the rounded corners never lag the motion.
            transitionSpec = { tween(durationMillis = AOSP_TRANSITION_DURATION, easing = M3EmphasizedEasing) },
            label = "cornerRadius"
        ) { state ->
            if (shouldRunDepthEffects && (state == EnterExitState.PostExit || state == EnterExitState.PreEnter)) {
                32f
            } else {
                0f
            }
        }
        animatedValue
    } else {
        val fallbackCornerRadius = remember { Animatable(targetRadius) }
        LaunchedEffect(targetRadius) {
            fallbackCornerRadius.animateTo(targetRadius, animationSpec = tween(durationMillis = AOSP_TRANSITION_DURATION, easing = M3EmphasizedEasing))
        }
        fallbackCornerRadius.value
    }

    // Dim: If strictly behind Top -> 0.4f (or 0.75f if blur is disabled). Else -> 0f.
    val targetDim = if (shouldRunDepthEffects && shouldDim) {
        if (disableBlurAllOver) 0.75f else 0.4f
    } else {
        0f
    }
    val animatedDimAlphaState = if (transition != null) {
        transition.animateFloat(
            transitionSpec = { tween(durationMillis = AOSP_TRANSITION_DURATION, easing = DepthEffectEasing) },
            label = "dimAlpha"
        ) { state ->
            if (shouldRunDepthEffects && shouldDim && (state == EnterExitState.PostExit || state == EnterExitState.PreEnter)) {
                if (disableBlurAllOver) 0.75f else 0.4f
            } else {
                0f
            }
        }
    } else {
        val fallbackDimAlpha = remember { Animatable(targetDim) }
        LaunchedEffect(targetDim) {
            fallbackDimAlpha.animateTo(targetDim, animationSpec = tween(durationMillis = AOSP_TRANSITION_DURATION, easing = DepthEffectEasing))
        }
        fallbackDimAlpha.asState()
    }

    // Blur: If strictly behind Top -> 24dp. Else -> 0dp. Disabled if disableBlurAllOver is true.
    val targetBlur = if (shouldRunDepthEffects && shouldDim && !disableBlurAllOver) 24f else 0f
    val animatedBlurRadiusState = if (transition != null) {
        transition.animateDp(
            transitionSpec = { tween(durationMillis = AOSP_TRANSITION_DURATION, easing = DepthEffectEasing) },
            label = "blurRadius"
        ) { state ->
            if (shouldRunDepthEffects && shouldDim && !disableBlurAllOver && (state == EnterExitState.PostExit || state == EnterExitState.PreEnter)) {
                24.dp
            } else {
                0.dp
            }
        }
    } else {
        val fallbackBlurRadius = remember { Animatable(targetBlur) }
        LaunchedEffect(targetBlur) {
            fallbackBlurRadius.animateTo(targetBlur, animationSpec = tween(durationMillis = AOSP_TRANSITION_DURATION, easing = DepthEffectEasing))
        }
        androidx.compose.runtime.remember {
            androidx.compose.runtime.derivedStateOf { fallbackBlurRadius.value.dp }
        }
    }
    val blurEffectCache = remember { HashMap<Int, RenderEffect>() }

    val scrimColor = MaterialTheme.colorScheme.scrim

    if (useNavigationRail) {
        PixelPlayStatusBarStyle(color = MaterialTheme.colorScheme.surfaceContainerLow)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            // Keep both the graphicsLayer modifier AND its compositingStrategy stable across
            // the full lifecycle of the screen. Apply blur inside graphicsLayer so animating
            // blur radius never recomposes the screen subtree per frame.
            .graphicsLayer {
                compositingStrategy = if (shouldRunDepthEffects) {
                    CompositingStrategy.Offscreen
                } else {
                    CompositingStrategy.Auto
                }
                if (shouldRunDepthEffects && animatedCornerRadius > 0.5f) {
                    this.shape = RoundedCornerShape(animatedCornerRadius.dp)
                    this.clip = true
                } else {
                    this.clip = false
                }
                renderEffect = if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    shouldRunDepthEffects &&
                    !disableBlurAllOver
                ) {
                    val radiusPx = animatedBlurRadiusState.value.toPx()
                    val quantizedPx = kotlin.math.round(radiusPx).toInt()
                    if (quantizedPx > 0) {
                        blurEffectCache.getOrPut(quantizedPx) {
                            AndroidRenderEffect.createBlurEffect(
                                quantizedPx.toFloat(),
                                quantizedPx.toFloat(),
                                Shader.TileMode.CLAMP
                            ).asComposeRenderEffect()
                        }
                    } else {
                        null
                    }
                } else {
                    null
                }
            }
            .background(
                if (useNavigationRail) {
                    MaterialTheme.colorScheme.surfaceContainerLow
                } else {
                    MaterialTheme.colorScheme.background
                }
            )
    ) {
        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides animatedVisibilityScope) {
            if (useNavigationRail && wrapInTabletFloatingPane) {
                AdaptiveFloatingPane {
                    content()
                }
            } else {
                content()
            }
        }

        // Dim Layer Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = animatedDimAlphaState.value }
                .background(scrimColor)
        )
    }
}
