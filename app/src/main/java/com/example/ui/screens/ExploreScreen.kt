package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AVAILABLE_GENRES
import com.example.data.CatalogItem
import com.example.data.MediaType
import com.example.data.SortOption
import com.example.data.WatchlistEntry
import com.example.ui.components.MediaCardPortrait
import com.example.ui.theme.LocalCinePulseColors
import com.example.viewmodel.FilterState
import java.util.Locale

@Composable
fun ExploreScreen(
    items: List<CatalogItem>,
    filterState: FilterState,
    watchlist: Map<String, WatchlistEntry>,
    isAdmin: Boolean,
    onQueryChange: (String) -> Unit,
    onMediaTypeChange: (MediaType?) -> Unit,
    onToggleGenre: (String) -> Unit,
    onMinRatingChange: (Float) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onClearFilters: () -> Unit,
    onSelectItem: (CatalogItem) -> Unit,
    onWatchItem: (CatalogItem) -> Unit,
    onToggleBookmark: (CatalogItem) -> Unit,
    onQuickEditLink: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalCinePulseColors.current
    val hasActiveFilters = filterState.query.isNotBlank() ||
        filterState.mediaType != null ||
        filterState.selectedGenres.isNotEmpty() ||
        filterState.minRating > 0f

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columnCount = when {
            maxWidth >= 900.dp -> 5
            maxWidth >= 680.dp -> 4
            maxWidth >= 460.dp -> 3
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columnCount),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("explore_grid")
        ) {
            item(span = { GridItemSpan(columnCount) }, key = "search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Search input
                    OutlinedTextField(
                        value = filterState.query,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text(
                                text = "Buscar películas, series o géneros...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.cd_search),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (filterState.query.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explore_search_input")
                    )

                    // Media type pills (Todo / Películas / Series)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TypePill(
                            label = "Todo",
                            selected = filterState.mediaType == null,
                            onClick = { onMediaTypeChange(null) },
                            tag = "filter_type_all"
                        )
                        TypePill(
                            label = "Películas",
                            selected = filterState.mediaType == MediaType.MOVIE,
                            onClick = { onMediaTypeChange(MediaType.MOVIE) },
                            tag = "filter_type_movie"
                        )
                        TypePill(
                            label = "Series",
                            selected = filterState.mediaType == MediaType.SERIES,
                            onClick = { onMediaTypeChange(MediaType.SERIES) },
                            tag = "filter_type_series"
                        )
                        Spacer(Modifier.weight(1f))
                        if (hasActiveFilters) {
                            TextButton(
                                onClick = onClearFilters,
                                modifier = Modifier.testTag("clear_filters_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FilterAltOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Limpiar")
                            }
                        }
                    }

                    // Multi-select genre pill carousel (Screenshot 2 inspired)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AVAILABLE_GENRES) { genre ->
                            val selected = genre in filterState.selectedGenres
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleGenre(genre) },
                                label = {
                                    Text(
                                        text = genre,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outline,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("genre_chip_$genre")
                            )
                        }
                    }

                    // Sort + Gold Rating Slider card (Screenshot 2 inspired)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item {
                                    Text(
                                        text = "Ordenar:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                items(SortOption.entries) { option ->
                                    val selected = filterState.sortOption == option
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSortChange(option) },
                                        label = {
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = extended.starGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Nota mín.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Slider(
                                    value = filterState.minRating,
                                    onValueChange = { onMinRatingChange((it * 2f).toInt() / 2f) },
                                    valueRange = 0f..9.5f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = extended.starGold,
                                        activeTrackColor = extended.starGold,
                                        inactiveTrackColor = MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 10.dp)
                                        .testTag("rating_filter_slider")
                                )
                                Text(
                                    text = if (filterState.minRating == 0f) "Todas"
                                    else String.format(Locale.US, "%.1f+", filterState.minRating),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = extended.starGold
                                )
                            }
                        }
                    }

                    Text(
                        text = "${items.size} ${if (items.size == 1) "título" else "títulos"} disponibles",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (items.isEmpty()) {
                item(span = { GridItemSpan(columnCount) }, key = "empty_search") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = stringResource(R.string.empty_search_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.empty_search_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(items, key = { it.id }) { item ->
                    MediaCardPortrait(
                        item = item,
                        isAdmin = isAdmin,
                        isBookmarked = watchlist[item.id]?.bookmarked == true,
                        showBookmarkButton = true,
                        cardWidth = null,
                        onClick = { onSelectItem(item) },
                        onWatchClick = { onWatchItem(item) },
                        onQuickEditLink = { onQuickEditLink(item) },
                        onToggleBookmark = { onToggleBookmark(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TypePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        },
        shape = RoundedCornerShape(10.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            labelColor = MaterialTheme.colorScheme.onSurface
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline,
            selectedBorderColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.testTag(tag)
    )
}
