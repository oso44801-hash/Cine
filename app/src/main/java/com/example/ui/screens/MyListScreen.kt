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
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatalogItem
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.MediaCardPortrait
import com.example.ui.components.SectionHeader
import com.example.viewmodel.ContinueWatchingItem

@Composable
fun MyListScreen(
    bookmarkedItems: List<CatalogItem>,
    continueWatching: List<ContinueWatchingItem>,
    isAdmin: Boolean,
    onSelectItem: (CatalogItem) -> Unit,
    onWatchItem: (CatalogItem) -> Unit,
    onToggleBookmark: (CatalogItem) -> Unit,
    onQuickEditLink: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columnCount = when {
            maxWidth >= 900.dp -> 5
            maxWidth >= 680.dp -> 4
            maxWidth >= 460.dp -> 3
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columnCount),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("my_list_screen")
        ) {
            item(span = { GridItemSpan(columnCount) }, key = "privacy_banner") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Lista privada sincronizada con tu cuenta Google. El catálogo global es de solo lectura.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (continueWatching.isNotEmpty()) {
                item(span = { GridItemSpan(columnCount) }, key = "cw_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = stringResource(R.string.section_continue_watching),
                            modifier = Modifier.padding(horizontal = 0.dp)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(continueWatching, key = { it.item.id }) { cw ->
                                ContinueWatchingCard(
                                    data = cw,
                                    onClick = { onSelectItem(cw.item) },
                                    onPlayClick = { onWatchItem(cw.item) }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }

            item(span = { GridItemSpan(columnCount) }, key = "saved_header") {
                SectionHeader(
                    title = "GUARDADOS (${bookmarkedItems.size})",
                    modifier = Modifier.padding(horizontal = 0.dp)
                )
            }

            if (bookmarkedItems.isEmpty()) {
                item(span = { GridItemSpan(columnCount) }, key = "empty_mylist") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = stringResource(R.string.empty_mylist_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.empty_mylist_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(bookmarkedItems, key = { it.id }) { item ->
                    MediaCardPortrait(
                        item = item,
                        isAdmin = isAdmin,
                        isBookmarked = true,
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
