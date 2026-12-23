package com.theveloper.pixelplay.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.ui.theme.PixelPlayStatusBarStyle
import kotlin.math.roundToInt

@Composable
fun CollapsibleCommonTopBar(
    title: String,
    collapseFraction: Float,
    headerHeight: Dp,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
    subtitle: String? = null,
    collapsedTitleStartPadding: Dp = 68.dp,
    expandedTitleStartPadding: Dp = 20.dp,
    collapsedTitleEndPadding: Dp = 24.dp,
    expandedTitleEndPadding: Dp = 24.dp,
    containerHeightRange: Pair<Dp, Dp> = 88.dp to 56.dp,
    titleStyle: TextStyle = MaterialTheme.typography.headlineMedium,
    titleScaleRange: Pair<Float, Float> = 1.2f to 0.8f,
    titleFontSizeRange: Pair<TextUnit, TextUnit>? = null,
    maxLines: Int = 1,
    collapsedSubtitleMaxLines: Int = 1,
    expandedSubtitleMaxLines: Int = 1,
    containerColor: Color? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    fadeSubtitleOnCollapse: Boolean = true,
    enableCollapsedTitleWidthCompression: Boolean = true,
    enableExpandedTitleWidthCompression: Boolean = true,
    titleWidthCompressionThreshold: Dp? = null,
    titleMinWidthAxis: Float = 78f,
    syncStatusBarWithContainer: Boolean = true,
    supportingContent: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val density = LocalDensity.current
    val headerHeightPx = with(density) { headerHeight.toPx() }
    CollapsibleCommonTopBar(
        title = title,
        collapseFractionProvider = { collapseFraction },
        headerHeightPxProvider = { headerHeightPx },
        onBackClick = onBackClick,
        modifier = modifier,
        showBackButton = showBackButton,
        subtitle = subtitle,
        collapsedTitleStartPadding = collapsedTitleStartPadding,
        expandedTitleStartPadding = expandedTitleStartPadding,
        collapsedTitleEndPadding = collapsedTitleEndPadding,
        expandedTitleEndPadding = expandedTitleEndPadding,
        containerHeightRange = containerHeightRange,
        titleStyle = titleStyle,
        titleScaleRange = titleScaleRange,
        titleFontSizeRange = titleFontSizeRange,
        maxLines = maxLines,
        collapsedSubtitleMaxLines = collapsedSubtitleMaxLines,
        expandedSubtitleMaxLines = expandedSubtitleMaxLines,
        containerColor = containerColor,
        contentColor = contentColor,
        subtitleColor = subtitleColor,
        fadeSubtitleOnCollapse = fadeSubtitleOnCollapse,
        enableCollapsedTitleWidthCompression = enableCollapsedTitleWidthCompression,
        enableExpandedTitleWidthCompression = enableExpandedTitleWidthCompression,
        titleWidthCompressionThreshold = titleWidthCompressionThreshold,
        titleMinWidthAxis = titleMinWidthAxis,
        syncStatusBarWithContainer = syncStatusBarWithContainer,
        supportingContent = supportingContent,
        actions = actions
    )
}

@Composable
fun CollapsibleCommonTopBar(
    title: String,
    collapseFractionProvider: () -> Float,
    headerHeightPxProvider: () -> Float,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
    subtitle: String? = null,
    collapsedTitleStartPadding: Dp = 68.dp,
    expandedTitleStartPadding: Dp = 20.dp,
    collapsedTitleEndPadding: Dp = 24.dp,
    expandedTitleEndPadding: Dp = 24.dp,
    containerHeightRange: Pair<Dp, Dp> = 88.dp to 56.dp,
    titleStyle: TextStyle = MaterialTheme.typography.headlineMedium,
    titleScaleRange: Pair<Float, Float> = 1.2f to 0.8f,
    titleFontSizeRange: Pair<TextUnit, TextUnit>? = null,
    maxLines: Int = 1,
    collapsedSubtitleMaxLines: Int = 1,
    expandedSubtitleMaxLines: Int = 1,
    containerColor: Color? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    fadeSubtitleOnCollapse: Boolean = true,
    enableCollapsedTitleWidthCompression: Boolean = true,
    enableExpandedTitleWidthCompression: Boolean = true,
    titleWidthCompressionThreshold: Dp? = null,
    titleMinWidthAxis: Float = 78f,
    syncStatusBarWithContainer: Boolean = true,
    supportingContent: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val insideFloatingPane = LocalInsideFloatingPane.current
    val defaultSurfaceContainerHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val surfaceColor = MaterialTheme.colorScheme.surface

    if (syncStatusBarWithContainer && !insideFloatingPane) {
        val isStatusBarCollapsed by remember(collapseFractionProvider) {
            derivedStateOf { collapseFractionProvider() >= 0.5f }
        }
        val statusBarSolidAlpha = if (isStatusBarCollapsed) 1f else 0f
        val statusBarOverlayColor = containerColor ?: defaultSurfaceContainerHigh.copy(alpha = statusBarSolidAlpha)
        val statusBarFallbackColor = statusBarOverlayColor.compositeOver(surfaceColor)
        PixelPlayStatusBarStyle(color = statusBarFallbackColor)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val heightPx = headerHeightPxProvider().roundToInt().coerceIn(0, constraints.maxHeight)
                val placeable = measurable.measure(
                    constraints.copy(minHeight = heightPx, maxHeight = heightPx)
                )
                layout(placeable.width, heightPx) {
                    placeable.placeRelative(0, 0)
                }
            }
            .drawBehind {
                val solidAlpha = (collapseFractionProvider() * 2f).coerceIn(0f, 1f)
                val backgroundColor = containerColor ?: defaultSurfaceContainerHigh.copy(alpha = solidAlpha)
                if (backgroundColor.alpha > 0f) {
                    drawRect(backgroundColor)
                }
            }
            .zIndex(5f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!insideFloatingPane) Modifier.statusBarsPadding() else Modifier)
        ) {
            ExpressiveTopBarContent(
                title = title,
                collapseFractionProvider = collapseFractionProvider,
                modifier = Modifier.fillMaxSize(),
                subtitle = subtitle,
                collapsedTitleStartPadding = if (showBackButton) collapsedTitleStartPadding else expandedTitleStartPadding,
                expandedTitleStartPadding = expandedTitleStartPadding,
                collapsedTitleEndPadding = collapsedTitleEndPadding,
                expandedTitleEndPadding = expandedTitleEndPadding,
                containerHeightRange = containerHeightRange,
                titleStyle = titleStyle,
                titleScaleRange = titleScaleRange,
                titleFontSizeRange = titleFontSizeRange,
                maxLines = maxLines,
                collapsedSubtitleMaxLines = collapsedSubtitleMaxLines,
                expandedSubtitleMaxLines = expandedSubtitleMaxLines,
                contentColor = contentColor,
                subtitleColor = subtitleColor,
                fadeSubtitleOnCollapse = fadeSubtitleOnCollapse,
                enableCollapsedTitleWidthCompression = enableCollapsedTitleWidthCompression,
                enableExpandedTitleWidthCompression = enableExpandedTitleWidthCompression,
                titleWidthCompressionThreshold = titleWidthCompressionThreshold,
                titleMinWidthAxis = titleMinWidthAxis,
                supportingContent = supportingContent
            )

            if (showBackButton) {
                FilledIconButton(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 4.dp)
                        .zIndex(1f),
                    onClick = onBackClick,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.common_back)
                    )
                }
            }

            // Actions (e.g. Equalizer toggle)
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp) // Align with back button
                    .zIndex(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                actions()
            }
        }
    }
}
