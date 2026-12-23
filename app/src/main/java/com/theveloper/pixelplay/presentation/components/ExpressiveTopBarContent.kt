package com.theveloper.pixelplay.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.theveloper.pixelplay.R
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

private const val DefaultTopBarTitleWidthAxis = 100f
private const val DefaultTopBarTitleCompressedWidthAxis = 78f
private const val TopBarTitleRoundedAxis = 100f
private const val TopBarTitleXtraAxis = 520f
private const val TopBarTitleYopqAxis = 90f
private const val TopBarTitleYtlcAxis = 505f

@Composable
fun ExpressiveTopBarContent(
    title: String,
    collapseFraction: Float,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    collapsedTitleStartPadding: Dp = 56.dp, // Default safe for standard Nav Icon
    expandedTitleStartPadding: Dp = 16.dp,
    collapsedTitleEndPadding: Dp = 24.dp,
    expandedTitleEndPadding: Dp = 24.dp,
    containerHeightRange: Pair<Dp, Dp> = 88.dp to 56.dp,
    collapsedTitleVerticalBias: Float = -1f,
    titleStyle: TextStyle = MaterialTheme.typography.headlineMedium,
    titleScaleRange: Pair<Float, Float> = 1.2f to 0.8f,
    titleFontSizeRange: Pair<TextUnit, TextUnit>? = null,
    maxLines: Int = 2,
    collapsedSubtitleMaxLines: Int = 1,
    expandedSubtitleMaxLines: Int = 1,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    fadeSubtitleOnCollapse: Boolean = true,
    enableCollapsedTitleWidthCompression: Boolean = true,
    enableExpandedTitleWidthCompression: Boolean = true,
    titleWidthCompressionThreshold: Dp? = null,
    titleMinWidthAxis: Float = DefaultTopBarTitleCompressedWidthAxis,
    supportingContent: (@Composable () -> Unit)? = null
) {
    ExpressiveTopBarContent(
        title = title,
        collapseFractionProvider = { collapseFraction },
        modifier = modifier,
        subtitle = subtitle,
        collapsedTitleStartPadding = collapsedTitleStartPadding,
        expandedTitleStartPadding = expandedTitleStartPadding,
        collapsedTitleEndPadding = collapsedTitleEndPadding,
        expandedTitleEndPadding = expandedTitleEndPadding,
        containerHeightRange = containerHeightRange,
        collapsedTitleVerticalBias = collapsedTitleVerticalBias,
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
}

@Composable
fun ExpressiveTopBarContent(
    title: String,
    collapseFractionProvider: () -> Float,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    collapsedTitleStartPadding: Dp = 56.dp, // Default safe for standard Nav Icon
    expandedTitleStartPadding: Dp = 16.dp,
    collapsedTitleEndPadding: Dp = 24.dp,
    expandedTitleEndPadding: Dp = 24.dp,
    containerHeightRange: Pair<Dp, Dp> = 88.dp to 56.dp,
    collapsedTitleVerticalBias: Float = -1f,
    titleStyle: TextStyle = MaterialTheme.typography.headlineMedium,
    titleScaleRange: Pair<Float, Float> = 1.2f to 0.8f,
    titleFontSizeRange: Pair<TextUnit, TextUnit>? = null,
    maxLines: Int = 2,
    collapsedSubtitleMaxLines: Int = 1,
    expandedSubtitleMaxLines: Int = 1,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    fadeSubtitleOnCollapse: Boolean = true,
    enableCollapsedTitleWidthCompression: Boolean = true,
    enableExpandedTitleWidthCompression: Boolean = true,
    titleWidthCompressionThreshold: Dp? = null,
    titleMinWidthAxis: Float = DefaultTopBarTitleCompressedWidthAxis,
    supportingContent: (@Composable () -> Unit)? = null
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val sanitizedMinWidthAxis = titleMinWidthAxis.coerceIn(1f, DefaultTopBarTitleWidthAxis)
    val expandedMinWidthAxis = if (enableExpandedTitleWidthCompression) sanitizedMinWidthAxis else DefaultTopBarTitleWidthAxis
    val collapsedMinWidthAxis = if (enableCollapsedTitleWidthCompression) sanitizedMinWidthAxis else DefaultTopBarTitleWidthAxis
    val titleFontWeight = FontWeight.Bold

    val baseFontSize = if (titleStyle.fontSize.isSpecified) titleStyle.fontSize else 28.sp
    val expandedFontSize = (titleFontSizeRange?.first ?: baseFontSize) * titleScaleRange.first
    val collapsedFontSize = (titleFontSizeRange?.second ?: baseFontSize) * titleScaleRange.second
    val referenceFontSize = if (expandedFontSize.value >= collapsedFontSize.value) {
        expandedFontSize
    } else {
        collapsedFontSize
    }
    val referenceFontSizePx = with(density) { referenceFontSize.toPx() }
    val expandedFontSizePx = with(density) { expandedFontSize.toPx() }
    val collapsedFontSizePx = with(density) { collapsedFontSize.toPx() }

    // Discrete threshold so subtitle maxLines / width-axis compression never recompose per pixel.
    val isHalfCollapsed by remember(collapseFractionProvider) {
        derivedStateOf { collapseFractionProvider().coerceIn(0f, 1f) >= 0.5f }
    }

    val currentMinWidthAxis = if (isHalfCollapsed) collapsedMinWidthAxis else expandedMinWidthAxis
    val referenceFontFamily = rememberGoogleSansFlexFontFamily(
        fontWeight = titleFontWeight,
        widthAxis = DefaultTopBarTitleWidthAxis
    )
    val measureTitleStyle = remember(titleStyle, referenceFontSize, titleFontWeight, referenceFontFamily) {
        titleStyle.copy(
            fontSize = referenceFontSize,
            lineHeight = referenceFontSize * 1.1f,
            fontWeight = titleFontWeight,
            fontFamily = referenceFontFamily
        )
    }
    val referenceTitleWidthPx = remember(title, measureTitleStyle, density) {
        textMeasurer.measure(
            text = AnnotatedString(title),
            style = measureTitleStyle,
            overflow = TextOverflow.Clip,
            softWrap = false,
            maxLines = 1
        ).size.width
    }
    val activeStateFontSize = if (isHalfCollapsed) collapsedFontSize else expandedFontSize
    val fontScaleRatio = if (referenceFontSize.value > 0f) {
        activeStateFontSize.value / referenceFontSize.value
    } else {
        1f
    }
    val naturalTitleWidthPx = (referenceTitleWidthPx * fontScaleRatio).roundToInt()

    var quantizedContainerWidthPx by remember { mutableIntStateOf(0) }
    val activePaddingHorizontalPx = with(density) {
        val start = if (isHalfCollapsed) collapsedTitleStartPadding else expandedTitleStartPadding
        val end = if (isHalfCollapsed) collapsedTitleEndPadding else expandedTitleEndPadding
        (start + end).roundToPx()
    }
    val availableTitleWidthPx = (quantizedContainerWidthPx - activePaddingHorizontalPx).coerceAtLeast(0)
    val thresholdWidthPx = with(density) {
        titleWidthCompressionThreshold?.coerceAtLeast(0.dp)?.roundToPx()
    }
    val compressionTargetWidthPx = if (availableTitleWidthPx > 0) {
        thresholdWidthPx?.coerceAtMost(availableTitleWidthPx) ?: availableTitleWidthPx
    } else {
        thresholdWidthPx ?: 0
    }
    val shouldCompressTitle = currentMinWidthAxis < DefaultTopBarTitleWidthAxis &&
            compressionTargetWidthPx > 0 &&
            naturalTitleWidthPx > compressionTargetWidthPx
    val resolvedWidthAxis = if (shouldCompressTitle && naturalTitleWidthPx > 0) {
        (DefaultTopBarTitleWidthAxis * compressionTargetWidthPx.toFloat() / naturalTitleWidthPx.toFloat())
            .coerceIn(currentMinWidthAxis, DefaultTopBarTitleWidthAxis)
            .roundToInt()
            .toFloat()
    } else {
        DefaultTopBarTitleWidthAxis
    }
    val resolvedFontFamily = rememberGoogleSansFlexFontFamily(
        fontWeight = titleFontWeight,
        widthAxis = resolvedWidthAxis
    )
    val resolvedTitleStyle = remember(titleStyle, referenceFontSize, titleFontWeight, resolvedFontFamily) {
        titleStyle.copy(
            fontSize = referenceFontSize,
            lineHeight = referenceFontSize * 1.1f,
            fontWeight = titleFontWeight,
            fontFamily = resolvedFontFamily
        )
    }

    Layout(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                if (size.width > 0) {
                    val quantized = ((size.width + 8) / 16) * 16
                    if (quantized != quantizedContainerWidthPx) {
                        quantizedContainerWidthPx = quantized
                    }
                }
            },
        content = {
            Column {
                Text(
                    text = title,
                    style = resolvedTitleStyle,
                    color = contentColor,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            val fraction = collapseFractionProvider().coerceIn(0f, 1f)
                            val currentFontSizePx = lerp(expandedFontSizePx, collapsedFontSizePx, fraction)
                            val scale = if (referenceFontSizePx > 0f) {
                                (currentFontSizePx / referenceFontSizePx).coerceIn(0.01f, 2f)
                            } else {
                                1f
                            }
                            val maxUnscaledWidth = if (constraints.hasBoundedWidth) {
                                (constraints.maxWidth / scale).roundToInt().coerceAtLeast(constraints.minWidth)
                            } else {
                                Constraints.Infinity
                            }
                            val placeable = measurable.measure(
                                Constraints(
                                    minWidth = 0,
                                    maxWidth = maxUnscaledWidth,
                                    minHeight = 0,
                                    maxHeight = Constraints.Infinity
                                )
                            )
                            val scaledWidth = (placeable.width * scale).roundToInt()
                                .coerceIn(constraints.minWidth, constraints.maxWidth)
                            val scaledHeight = (placeable.height * scale).roundToInt()
                                .coerceIn(constraints.minHeight, constraints.maxHeight)
                            layout(scaledWidth, scaledHeight) {
                                placeable.place(0, 0)
                            }
                        }
                        .graphicsLayer {
                            val fraction = collapseFractionProvider().coerceIn(0f, 1f)
                            val currentFontSizePx = lerp(expandedFontSizePx, collapsedFontSizePx, fraction)
                            val scale = if (referenceFontSizePx > 0f) {
                                (currentFontSizePx / referenceFontSizePx).coerceIn(0.01f, 2f)
                            } else {
                                1f
                            }
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                )
                if (!subtitle.isNullOrEmpty()) {
                    val subtitleMaxLines = if (isHalfCollapsed) collapsedSubtitleMaxLines else expandedSubtitleMaxLines
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = subtitleColor,
                        maxLines = subtitleMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            alpha = if (fadeSubtitleOnCollapse) {
                                1f - collapseFractionProvider().coerceIn(0f, 1f)
                            } else {
                                1f
                            }
                        }
                    )
                }
                if (supportingContent != null) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            alpha = 1f - collapseFractionProvider().coerceIn(0f, 1f)
                        }
                    ) {
                        supportingContent()
                    }
                }
            }
        }
    ) { measurables, constraints ->
        val totalW = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
        val totalH = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight
        val fraction = collapseFractionProvider().coerceIn(0f, 1f)
        val startPadPx = lerp(expandedTitleStartPadding, collapsedTitleStartPadding, fraction).roundToPx()
        val endPadPx = lerp(expandedTitleEndPadding, collapsedTitleEndPadding, fraction).roundToPx()
        val titleContainerHeightPx = lerp(containerHeightRange.first, containerHeightRange.second, fraction)
            .roundToPx()
            .coerceAtLeast(0)
        val titleVerticalBias = lerp(1f, collapsedTitleVerticalBias, fraction)
        val availableWidthPx = (totalW - startPadPx - endPadPx).coerceAtLeast(0)

        val columnPlaceable = measurables.first().measure(
            Constraints(
                minWidth = 0,
                maxWidth = availableWidthPx,
                minHeight = 0,
                maxHeight = titleContainerHeightPx
            )
        )

        val containerTopY = ((totalH - titleContainerHeightPx) * (1f + titleVerticalBias) / 2f).roundToInt()
        val columnY = containerTopY + (titleContainerHeightPx - columnPlaceable.height) / 2

        layout(totalW, totalH) {
            columnPlaceable.placeRelative(startPadPx, columnY)
        }
    }
}

private val GoogleSansFlexFontFamilyCache =
    ConcurrentHashMap<Pair<Int, Int>, FontFamily>()

@OptIn(ExperimentalTextApi::class)
@Composable
private fun rememberGoogleSansFlexFontFamily(
    fontWeight: FontWeight,
    widthAxis: Float
): FontFamily {
    // Quantize width axis to 2-unit steps and cache process-wide so animations never allocate
    // FontFamily/Font instances or resolve variable typefaces on the UI thread per frame.
    val quantizedWidthAxis =
        ((widthAxis.coerceIn(1f, DefaultTopBarTitleWidthAxis).roundToInt() + 1) / 2) * 2
    return remember(fontWeight.weight, quantizedWidthAxis) {
        GoogleSansFlexFontFamilyCache.getOrPut(fontWeight.weight to quantizedWidthAxis) {
            FontFamily(
                Font(
                    resId = R.font.gflex_variable,
                    weight = fontWeight,
                    variationSettings = FontVariation.Settings(
                        FontVariation.weight(fontWeight.weight),
                        FontVariation.width(quantizedWidthAxis.toFloat()),
                        FontVariation.Setting("ROND", TopBarTitleRoundedAxis),
                        FontVariation.Setting("XTRA", TopBarTitleXtraAxis),
                        FontVariation.Setting("YOPQ", TopBarTitleYopqAxis),
                        FontVariation.Setting("YTLC", TopBarTitleYtlcAxis)
                    )
                )
            )
        }
    }
}
