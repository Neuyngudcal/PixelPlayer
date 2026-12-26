package com.theveloper.pixelplay.presentation.screens.search.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theveloper.pixelplay.data.model.Genre
import com.theveloper.pixelplay.presentation.components.LocalInsideFloatingPane
import com.theveloper.pixelplay.presentation.components.MiniPlayerHeight
import com.theveloper.pixelplay.presentation.components.SmartImage
import com.theveloper.pixelplay.presentation.components.getNavigationBarHeight
import com.theveloper.pixelplay.presentation.components.rememberAdaptiveCardGrid
import com.theveloper.pixelplay.presentation.components.resolveNavBarOccupiedHeight
import com.theveloper.pixelplay.presentation.utils.GenreIconProvider
import com.theveloper.pixelplay.ui.theme.LocalPixelPlayDarkTheme
import com.theveloper.pixelplay.ui.theme.LocalPixelPlayWindowInfo
import com.theveloper.pixelplay.ui.theme.LocalSpacing
import androidx.compose.ui.res.stringResource
import com.theveloper.pixelplay.R
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween

/** Wide, short cards, so a phone fits several rows on screen. */
private const val GenreCardAspectRatio = 1.6f

private val GenreListCardHeight = 100.dp

/** Below this the title style stops shrinking and long names end in an ellipsis. */
private val GenreTitleMinCardWidth = 140.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GenreCategoriesGrid(
    genres: List<Genre>,
    onGenreClick: (Genre) -> Unit,
    customGenreIcons: Map<String, Int>,
    isGridView: Boolean,
    navBarCompactMode: Boolean,
    onToggleViewMode: () -> Unit,
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    selectedGenreIds: Set<String> = emptySet(),
    onGenreLongPress: (Genre) -> Unit = {},
    onGenreSelectionToggle: (Genre) -> Unit = {},
    getSelectionIndex: (String) -> Int? = { null }
) {
    if (genres.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(R.string.no_genres_available), style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    val systemNavBarHeight = getNavigationBarHeight()

    val windowInfo = LocalPixelPlayWindowInfo.current
    val spacing = LocalSpacing.current
    val insideFloatingPane = LocalInsideFloatingPane.current
    val bottomClearance = if (windowInfo.useNavigationRail) {
        (if (insideFloatingPane) 0.dp else systemNavBarHeight) + MiniPlayerHeight + 28.dp
    } else {
        28.dp + resolveNavBarOccupiedHeight(systemNavBarHeight, navBarCompactMode) + MiniPlayerHeight
    }

    val gap = spacing.md
    // Two title lines must still fit at large font scales.
    val twoLineTitleHeight = with(LocalDensity.current) { 56.sp.toDp() } + 28.dp
    val gridState = rememberLazyGridState()
    val headerHeight = rememberSaveable { mutableIntStateOf(0) }
    val dockedGridState = rememberSaveable { mutableStateOf(false) }
    val cardGrid = rememberAdaptiveCardGrid(
        gridState = gridState,
        itemCount = genres.size,
        gap = gap,
        startPadding = spacing.screenHorizontal,
        endPadding = spacing.screenHorizontal,
        verticalPadding = spacing.sm + bottomClearance,
        dockedGridState = dockedGridState,
        headerHeight = headerHeight,
        isCardLayout = isGridView,
        cardHeightFor = { cardWidth -> maxOf(cardWidth / GenreCardAspectRatio, twoLineTitleHeight) }
    )
    // One title width for both grids, so names keep their size and line breaks.
    val titleCardWidth = if (isGridView) {
        cardGrid.narrowestCardWidth.coerceAtLeast(GenreTitleMinCardWidth)
    } else {
        cardGrid.narrowestContentWidth
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (isGridView) cardGrid.columns else 1),
        state = gridState,
        modifier = modifier
            .then(cardGrid.paneModifier)
            .fillMaxSize()
            .padding(horizontal = spacing.screenHorizontal)
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
        contentPadding = PaddingValues(
            top = spacing.sm,
            bottom = bottomClearance
        ),
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalArrangement = Arrangement.spacedBy(gap)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .then(cardGrid.headerModifier)
                    .onSizeChanged { headerHeight.intValue = it.height }
                    .fillMaxWidth()
                    .padding(start = 6.dp, top = 6.dp, bottom = 6.dp, end = 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.browse_by_genre),
                    style = MaterialTheme.typography.titleLarge
                )
                
                // Toggle Button with persistence and styling
                // Animate between rounded corners in list mode and circular appearance in grid mode.
                val animatedCornerRadius = animateDpAsState(
                    targetValue = if (!isGridView) 12.dp else 50.dp,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "shapeAnimation"
                )

                androidx.compose.material3.FilledIconButton(
                    onClick = onToggleViewMode,
                    modifier = cardGrid.headerEndModifier,
                    colors = androidx.compose.material3.IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    shape = RoundedCornerShape(animatedCornerRadius.value)
                ) {
                androidx.compose.material3.Icon(
                        imageVector = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = stringResource(R.string.genre_cd_toggle_view_mode)
                    )
                }
            }
        }
        itemsIndexed(
            items = genres,
            key = { _, genre -> genre.id },
            contentType = { _, _ -> "genre" }
        ) { index, genre ->
            GenreCard(
                modifier = remember(cardGrid, index, isGridView) {
                    if (isGridView) cardGrid.cardModifier(index) else Modifier.height(GenreListCardHeight)
                },
                genre = genre,
                customIcons = customGenreIcons,
                onClick = { onGenreClick(genre) },
                isGridView = isGridView,
                titleCardWidth = titleCardWidth,
                isSelectionMode = isSelectionMode,
                isSelected = selectedGenreIds.contains(genre.id),
                selectionIndex = getSelectionIndex(genre.id),
                onLongPress = { onGenreLongPress(genre) },
                onSelectionToggle = { onGenreSelectionToggle(genre) }
            )
        }
    }
}

@Composable
private fun GenreCard(
    genre: Genre,
    customIcons: Map<String, Int>,
    onClick: () -> Unit,
    isGridView: Boolean,
    titleCardWidth: Dp,
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    selectionIndex: Int? = null,
    onLongPress: () -> Unit = {},
    onSelectionToggle: () -> Unit = {}
) {
    val isDark = LocalPixelPlayDarkTheme.current
    val themeColor = remember(genre, isDark) {
        com.theveloper.pixelplay.ui.theme.GenreThemeUtils.getGenreThemeColor(
            genre = genre,
            isDark = isDark,
            fallbackGenreId = genre.id
        )
    }
    val backgroundColor = themeColor.container
    val onBackgroundColor = themeColor.onContainer

    val shape = RoundedCornerShape(20.dp)

    val selectionScale by animateFloatAsState(
        targetValue = if (isSelected) 0.98f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "genreCardSelectionScale"
    )
    val selectionBorderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.5.dp else 0.dp,
        animationSpec = tween(durationMillis = 200),
        label = "genreCardSelectionBorder"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .scale(selectionScale)
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = selectionBorderWidth,
                        color = MaterialTheme.colorScheme.primary,
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .combinedClickable(
                onClick = {
                    if (isSelectionMode) {
                        onSelectionToggle()
                    } else {
                        onClick()
                    }
                },
                onLongClick = {
                    onLongPress()
                }
            ),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(backgroundColor)
        ) {
            val textMeasurer = rememberTextMeasurer()
            val context = LocalContext.current
            val density = LocalDensity.current
            val titleStartPadding = 14.dp
            val titleEndPadding = if (isGridView) 14.dp else 96.dp
            val titlePresentation = remember(
                genre.id,
                genre.name,
                isGridView,
                titleCardWidth,
                density.density,
                density.fontScale
            ) {
                val startPaddingPx = with(density) { titleStartPadding.roundToPx() }
                val endPaddingPx = with(density) { titleEndPadding.roundToPx() }
                GenreTypography.resolveTitlePresentation(
                    context = context,
                    genreId = genre.id,
                    genreName = genre.name,
                    isGridView = isGridView,
                    // Slightly narrower than the card, so rounding never cuts off the last letter.
                    cardWidthPx = with(density) { (titleCardWidth - 2.dp).coerceAtLeast(0.dp).roundToPx() },
                    horizontalPaddingPx = (startPaddingPx + endPaddingPx) / 2,
                    textMeasurer = textMeasurer
                )
            }

            // Imagen del género en esquina inferior derecha
            Box(
                modifier = Modifier
                    .size(if (isGridView) 76.dp else 90.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 16.dp, y = 16.dp)
            ) {
                SmartImage(
                    model = GenreIconProvider.getGenreImageResource(genre.name, customIcons),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (isGridView) 0.45f else 0.55f),
                    colorFilter = ColorFilter.tint(onBackgroundColor),
                    contentScale = ContentScale.Crop
                )
            }

            // Nombre del género en esquina superior izquierda
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(start = titleStartPadding, top = 14.dp, end = titleEndPadding),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Text(
                    text = titlePresentation.firstLine,
                    style = titlePresentation.style,
                    color = onBackgroundColor,
                    softWrap = false,
                    minLines = 1,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                titlePresentation.secondLine?.let { secondLine ->
                    Text(
                        text = secondLine,
                        style = titlePresentation.style,
                        color = onBackgroundColor,
                        softWrap = false,
                        minLines = 1,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(titlePresentation.secondLineWidthFraction)
                    )
                }
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (selectionIndex != null && selectionIndex >= 0) {
                        Text(
                            text = selectionIndex.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = stringResource(R.string.common_selected),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}
