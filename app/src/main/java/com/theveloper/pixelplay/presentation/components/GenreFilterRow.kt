package com.theveloper.pixelplay.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.presentation.viewmodel.GenreFilter
import com.theveloper.pixelplay.ui.theme.LocalSpacing
import kotlinx.collections.immutable.ImmutableList

/** Narrows a genre page down to one of its subgenres, or to the songs whose genre was guessed. */
@Composable
internal fun GenreFilterRow(
    filters: ImmutableList<GenreFilter>,
    selectedFilter: GenreFilter?,
    onFilterSelected: (GenreFilter?) -> Unit,
    modifier: Modifier = Modifier
) {
    // Opened from a song's menu, the page starts on a filter that may lie past the right edge.
    // "All" is item 0, so this index is the chip before the selected one.
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = filters.indexOf(selectedFilter).coerceAtLeast(0)
    )
    LazyRow(
        state = listState,
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(LocalSpacing.current.sm)
    ) {
        item(key = "all") {
            GenreFilterChip(
                label = stringResource(R.string.common_all),
                selected = selectedFilter == null,
                onClick = { onFilterSelected(null) }
            )
        }
        items(filters, key = { it.key }) { filter ->
            val name = when (filter) {
                is GenreFilter.BySubgenre -> filter.name
                is GenreFilter.Guessed -> stringResource(R.string.genre_filter_guessed)
            }
            val selected = filter == selectedFilter
            GenreFilterChip(
                label = stringResource(R.string.genre_filter_with_count, name, filter.songCount),
                selected = selected,
                onClick = { onFilterSelected(if (selected) null else filter) }
            )
        }
    }
}

@Composable
private fun GenreFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        shape = CircleShape,
        border = BorderStroke(width = 0.dp, color = Color.Transparent),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
        ),
        leadingIcon = if (selected) {
            {
                Icon(
                    painter = painterResource(R.drawable.rounded_check_circle_24),
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                )
            }
        } else {
            null
        }
    )
}

private val GenreFilter.key: String
    get() = when (this) {
        is GenreFilter.BySubgenre -> "subgenre_$id"
        is GenreFilter.Guessed -> "guessed"
    }
