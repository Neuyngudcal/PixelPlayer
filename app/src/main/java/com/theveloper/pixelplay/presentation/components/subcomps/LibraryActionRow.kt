package com.theveloper.pixelplay.presentation.components.subcomps

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dataset
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.model.MusicFolder
import com.theveloper.pixelplay.ui.theme.GoogleSansRounded
import java.io.File
import androidx.compose.ui.res.stringResource

val defaultShape = RoundedCornerShape(26.dp) // Fallback shape
val genHeight = 42.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibraryActionRow(
    onMainActionClick: () -> Unit,
    iconRotation: Float,
    onSortClick: () -> Unit,
    onLocateClick: () -> Unit = {},
    showSortButton: Boolean,
    showLocateButton: Boolean = false,
    showImportButton: Boolean = true,
    isPlaylistTab: Boolean,
    onImportM3uClick: () -> Unit = {},
    isFoldersTab: Boolean,
    modifier: Modifier = Modifier,
    // Breadcrumb parameters
    currentFolder: MusicFolder?,
    folderRootPath: String,
    folderRootLabel: String,
    onFolderClick: (String) -> Unit,
    onNavigateBack: () -> Unit,
    isShuffleEnabled: Boolean = false,
    // Storage Filter
    showStorageFilterButton: Boolean = false,
    currentStorageFilter: com.theveloper.pixelplay.data.model.StorageFilter = com.theveloper.pixelplay.data.model.StorageFilter.ALL,
    onStorageFilterClick: () -> Unit = {},
    // View Mode Toggle
    showViewModeButton: Boolean = false,
    isGridViewActive: Boolean = false,
    viewModeTooltipText: String = "",
    onViewModeToggleClick: () -> Unit = {}
) {
    val shouldShowImport = isPlaylistTab && showImportButton

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedContent(
            targetState = isFoldersTab,
            label = "ActionRowContent",
            transitionSpec = {
                if (targetState) { // Transition to Folders (Breadcrumbs)
                    slideInVertically { height -> height } + fadeIn() togetherWith
                            slideOutVertically { height -> -height } + fadeOut()
                } else { // Transition to other tabs (Buttons)
                    slideInVertically { height -> -height } + fadeIn() togetherWith
                            slideOutVertically { height -> height } + fadeOut()
                }
            },
            modifier = Modifier.weight(1f)
        ) { isFolders ->
            if (isFolders) {
                Breadcrumbs(
                    currentFolder = currentFolder,
                    rootPath = folderRootPath,
                    rootLabel = folderRootLabel,
                    onFolderClick = onFolderClick,
                    onNavigateBack = onNavigateBack
                )
            } else {
                val outerCorner = 26.dp
                val innerCorner = 8.dp

                val newButtonEndCorner by animateDpAsState(
                    targetValue = if (shouldShowImport) innerCorner else outerCorner,
                    label = "NewButtonEndCorner"
                )

                val importButtonStartCorner by animateDpAsState(
                    targetValue = innerCorner,
                    label = "ImportButtonStartCorner"
                )
                val mainActionInteraction = remember { MutableInteractionSource() }
                val importActionInteraction = remember { MutableInteractionSource() }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Determine button colors based on shuffle state (not for playlist tab)
                    val buttonContainerColor = MaterialTheme.colorScheme.tertiaryContainer
                    val buttonContentColor = MaterialTheme.colorScheme.onTertiaryContainer

                    val mainButtonShape = RoundedCornerShape(
                        topStart = 26.dp, bottomStart = 26.dp,
                        topEnd = newButtonEndCorner, bottomEnd = newButtonEndCorner
                    )
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(
                                interactionSource = mainActionInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = onMainActionClick
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = mainButtonShape,
                            color = buttonContainerColor,
                            contentColor = buttonContentColor,
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .height(genHeight)
                                .clip(mainButtonShape)
                                .indication(mainActionInteraction, ripple())
                        ) {
                            val icon = if (isPlaylistTab) Icons.AutoMirrored.Rounded.PlaylistAdd else Icons.Rounded.Shuffle
                            val text = if (isPlaylistTab) {
                                stringResource(R.string.library_action_new)
                            } else {
                                stringResource(R.string.common_shuffle)
                            }
                            val contentDesc = if (isPlaylistTab) {
                                stringResource(R.string.library_cd_create_new_playlist)
                            } else {
                                stringResource(R.string.common_shuffle_play)
                            }

                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = contentDesc,
                                    modifier = Modifier.size(20.dp).rotate(iconRotation)
                                )
                                Text(
                                    modifier = Modifier.animateContentSize(),
                                    text = text,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = shouldShowImport,
                        enter = fadeIn() + expandHorizontally(
                            expandFrom = Alignment.Start,
                            clip = false, // <— evita el 「corte」 durante la expansión
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            )
                        ),
                        exit = fadeOut() + shrinkHorizontally(
                            shrinkTowards = Alignment.Start,
                            clip = false, // <— evita el 「corte」 durante la expansión
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    ) {
                        Row(modifier = Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(8.dp))

                            val importButtonShape = RoundedCornerShape(
                                topStart = importButtonStartCorner,
                                bottomStart = importButtonStartCorner,
                                topEnd = 26.dp,
                                bottomEnd = 26.dp
                            )
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable(
                                        interactionSource = importActionInteraction,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = onImportM3uClick
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = importButtonShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .height(genHeight)
                                        .clip(importButtonShape)
                                        .indication(importActionInteraction, ripple())
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = 14.dp,
                                            vertical = 10.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.rounded_upload_file_24),
                                            contentDescription = stringResource(R.string.library_cd_import_m3u_playlist),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.common_import),
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }


        Spacer(modifier = Modifier.width(8.dp))

        if (showSortButton) {
            val outerCorner = 26.dp
            val innerCorner = 8.dp
            val cornerMotionSpec = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()

            // Logic for Sort Button (Rightmost)
            val sortStartCorner by animateDpAsState(
                targetValue = if (showLocateButton || showStorageFilterButton || showViewModeButton) innerCorner else outerCorner,
                animationSpec = cornerMotionSpec,
                label = "SortStartCorner"
            )

            // Logic for View Mode Button (Left of Sort)
            val viewModeStartCorner by animateDpAsState(
                targetValue = if (showLocateButton || showStorageFilterButton) innerCorner else outerCorner,
                animationSpec = cornerMotionSpec,
                label = "ViewModeStartCorner"
            )

            // Logic for Filter Button (Middle or Left if Locate hidden)
            val filterEndCorner = innerCorner
            val filterStartCorner by animateDpAsState(
                targetValue = if (showLocateButton) innerCorner else outerCorner,
                animationSpec = cornerMotionSpec,
                label = "FilterStartCorner"
            )

            // Logic for Locate Button (Leftmost)
            val locateEndCorner = innerCorner

            Row(verticalAlignment = Alignment.CenterVertically) {
                val locateInteraction = remember { MutableInteractionSource() }
                val storageFilterInteraction = remember { MutableInteractionSource() }
                val viewModeInteraction = remember { MutableInteractionSource() }
                val sortInteraction = remember { MutableInteractionSource() }

                // Locate Button
                AnimatedVisibility(
                    visible = showLocateButton,
                    enter = slideInHorizontally(initialOffsetX = { it / 2 }) + fadeIn(),
                    exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut()
                ) {
                    val locateShape = RoundedCornerShape(
                        topStart = outerCorner,
                        bottomStart = outerCorner,
                        topEnd = locateEndCorner,
                        bottomEnd = locateEndCorner
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(
                                interactionSource = locateInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = onLocateClick
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = locateShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .size(genHeight)
                                .clip(locateShape)
                                .indication(locateInteraction, ripple())
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = stringResource(R.string.library_cd_locate_current_song)
                                )
                            }
                        }
                    }
                }

                // Storage Filter Button
                AnimatedVisibility(
                    visible = showStorageFilterButton,
                    enter = slideInHorizontally(initialOffsetX = { it / 2 }) + fadeIn(),
                    exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut()
                ) {
                    val finalIcon = when (currentStorageFilter) {
                        com.theveloper.pixelplay.data.model.StorageFilter.ALL -> Icons.Rounded.Dataset
                        com.theveloper.pixelplay.data.model.StorageFilter.ONLINE -> Icons.Rounded.Cloud
                        com.theveloper.pixelplay.data.model.StorageFilter.OFFLINE -> Icons.Rounded.PhoneAndroid
                    }
                    val tooltipText = when (currentStorageFilter) {
                        com.theveloper.pixelplay.data.model.StorageFilter.ALL -> stringResource(R.string.library_storage_filter_all_songs)
                        com.theveloper.pixelplay.data.model.StorageFilter.ONLINE -> stringResource(R.string.library_storage_filter_online)
                        com.theveloper.pixelplay.data.model.StorageFilter.OFFLINE -> stringResource(R.string.library_storage_filter_offline)
                    }
                    val filterShape = RoundedCornerShape(
                        topStart = filterStartCorner,
                        bottomStart = filterStartCorner,
                        topEnd = filterEndCorner,
                        bottomEnd = filterEndCorner
                    )
                    val tooltipState = rememberTooltipState()

                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                        tooltip = {
                            PlainTooltip {
                                Text(tooltipText)
                            }
                        },
                        state = tooltipState
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(
                                    interactionSource = storageFilterInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onStorageFilterClick
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = filterShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier
                                    .size(genHeight)
                                    .clip(filterShape)
                                    .indication(storageFilterInteraction, ripple())
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = finalIcon,
                                        contentDescription = tooltipText
                                    )
                                }
                            }
                        }
                    }
                }

                // View Mode Toggle Button (1-tap List <-> Grid/Album View)
                AnimatedVisibility(
                    visible = showViewModeButton,
                    enter = slideInHorizontally(initialOffsetX = { it / 2 }) + fadeIn(),
                    exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut()
                ) {
                    val viewModeIcon = if (isGridViewActive) {
                        Icons.AutoMirrored.Rounded.ViewList
                    } else {
                        Icons.Rounded.ViewModule
                    }
                    val viewModeShape = RoundedCornerShape(
                        topStart = viewModeStartCorner,
                        bottomStart = viewModeStartCorner,
                        topEnd = innerCorner,
                        bottomEnd = innerCorner
                    )
                    val viewModeContentDesc = viewModeTooltipText.ifBlank {
                        stringResource(
                            if (isGridViewActive) {
                                R.string.library_cd_switch_to_list_view
                            } else {
                                R.string.library_cd_switch_to_grid_view
                            }
                        )
                    }
                    if (viewModeTooltipText.isNotBlank()) {
                        val viewTooltipState = rememberTooltipState()
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                            tooltip = {
                                PlainTooltip {
                                    Text(viewModeTooltipText)
                                }
                            },
                            state = viewTooltipState
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable(
                                        interactionSource = viewModeInteraction,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = onViewModeToggleClick
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = viewModeShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier
                                        .size(genHeight)
                                        .clip(viewModeShape)
                                        .indication(viewModeInteraction, ripple())
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = viewModeIcon,
                                            contentDescription = viewModeContentDesc
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(
                                    interactionSource = viewModeInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onViewModeToggleClick
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = viewModeShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier
                                    .size(genHeight)
                                    .clip(viewModeShape)
                                    .indication(viewModeInteraction, ripple())
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = viewModeIcon,
                                        contentDescription = viewModeContentDesc
                                    )
                                }
                            }
                        }
                    }
                }

                // Sort Button
                val sortShape = RoundedCornerShape(
                    topStart = sortStartCorner,
                    bottomStart = sortStartCorner,
                    topEnd = outerCorner,
                    bottomEnd = outerCorner
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(
                            interactionSource = sortInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onSortClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = sortShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .size(genHeight)
                            .clip(sortShape)
                            .indication(sortInteraction, ripple())
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = stringResource(R.string.library_cd_sort_options),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Breadcrumbs(
    currentFolder: MusicFolder?,
    rootPath: String,
    rootLabel: String,
    onFolderClick: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val rowState = rememberLazyListState()
    val pathSegments = remember(currentFolder?.path, rootPath, rootLabel) {
        val path = currentFolder?.path ?: rootPath
        val normalizedRoot = rootPath.removeSuffix("/")
        val normalizedPath = path.removeSuffix("/")
        val relativePath = normalizedPath
            .removePrefix(normalizedRoot)
            .removePrefix("/")

        if (!normalizedPath.startsWith(normalizedRoot) || relativePath.isEmpty() || normalizedPath == normalizedRoot) {
            listOf(rootLabel to rootPath)
        } else {
            listOf(rootLabel to rootPath) + relativePath.split("/").scan("") { acc, segment ->
                "$acc/$segment"
            }.drop(1).map {
                val file = File(rootPath, it)
                file.name to file.path
            }
        }
    }

    val showStartFade by remember { derivedStateOf { rowState.canScrollBackward } }
    val showEndFade by remember { derivedStateOf { rowState.canScrollForward } }

    LaunchedEffect(pathSegments.size) {
        if (pathSegments.isNotEmpty()) {
            rowState.animateScrollToItem(pathSegments.lastIndex + 1)
        }
    }

    val backInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable(
                    enabled = currentFolder != null,
                    interactionSource = backInteraction,
                    indication = null,
                    role = Role.Button,
                    onClick = onNavigateBack
                ),
            contentAlignment = Alignment.Center
        ) {
            val isBackEnabled = currentFolder != null
            Surface(
                shape = CircleShape,
                color = if (isBackEnabled) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                },
                contentColor = if (isBackEnabled) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                },
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .indication(backInteraction, ripple())
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val icon = if (currentFolder == null) Icons.Rounded.Home else Icons.AutoMirrored.Rounded.ArrowBack
                    Icon(
                        imageVector = icon,
                        contentDescription = stringResource(if (currentFolder == null) R.string.nav_bar_home else R.string.common_back)
                    )
                }
            }
        }
        Spacer(Modifier.width(4.dp))

        LazyRow(
            state = rowState,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                // 1. Forzamos que el contenido se dibuje en una capa separada.
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    // 2. Dibujamos el contenido original (el LazyRow).
                    drawContent()

                    // 3. Dibujamos los gradientes que actúan como "máscaras de borrado".
                    val gradientWidth = 24.dp.toPx()

                    // Máscara para el borde IZQUIERDO
                    if (showStartFade) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                // Gradiente de transparente a opaco (negro)
                                colors = listOf(Color.Transparent, Color.Black),
                                endX = gradientWidth
                            ),
                            // DstIn mantiene el contenido del LazyRow solo donde esta capa es opaca.
                            blendMode = BlendMode.DstIn
                        )
                    }

                    // Máscara para el borde DERECHO
                    if (showEndFade) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                // Gradiente de opaco (negro) a transparente
                                colors = listOf(Color.Black, Color.Transparent),
                                startX = this.size.width - gradientWidth
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                }
        ) {
            item { Spacer(modifier = Modifier.width(12.dp)) }

            items(pathSegments.size, key = { pathSegments[it].second }) { index ->
                val (name, path) = pathSegments[index]
                val isLast = index == pathSegments.lastIndex
                val segmentInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(
                            enabled = !isLast,
                            interactionSource = segmentInteraction,
                            indication = null,
                            role = Role.Button
                        ) { onFolderClick(path) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = GoogleSansRounded,
                        color = if (isLast) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(CircleShape)
                            .indication(segmentInteraction, ripple())
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (!isLast) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            item { Spacer(modifier = Modifier.width(12.dp)) }
        }
    }
}
