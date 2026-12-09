package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.CatalogItem
import com.example.data.WatchlistEntry
import com.example.ui.components.CatalogImage
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.MediaCardPortrait
import com.example.ui.components.OriginalWideCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TopTenCard
import com.example.ui.theme.LocalCinePulseColors
import com.example.viewmodel.CatalogUiState
import com.example.viewmodel.HomeShelfData
import java.util.Locale

@Composable
fun HomeScreen(
    catalogState: CatalogUiState,
    shelves: HomeShelfData,
    settings: AppSettings,
    watchlist: Map<String, WatchlistEntry>,
    userDisplayName: String,
    isAdmin: Boolean,
    isBusy: Boolean,
    onSelectItem: (CatalogItem) -> Unit,
    onWatchItem: (CatalogItem) -> Unit,
    onToggleBookmark: (CatalogItem) -> Unit,
    onQuickEditLink: (CatalogItem) -> Unit,
    onOpenExplore: () -> Unit,
    onOpenCreateTitle: () -> Unit,
    onSeedSampleCatalog: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (catalogState) {
        CatalogUiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Cargando catálogo...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            return
        }

        is CatalogUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = catalogState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.testTag("retry_catalog_button")
                    ) {
                        Text(stringResource(R.string.action_retry))
                    }
                }
            }
            return
        }

        is CatalogUiState.Success -> {
            if (shelves.allPublished.isEmpty()) {
                EmptyCatalogState(
                    isAdmin = isAdmin,
                    isBusy = isBusy,
                    onCreateTitle = onOpenCreateTitle,
                    onSeedSampleCatalog = onSeedSampleCatalog,
                    modifier = modifier
                )
                return
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_feed"),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        // Optional Admin Broadcast Announcement Banner
        if (settings.announcementBanner.isNotBlank()) {
            item(key = "announcement") {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = settings.announcementBanner,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Featured Hero Carousel
        if (shelves.heroItems.isNotEmpty()) {
            item(key = "hero_carousel") {
                HeroCarousel(
                    items = shelves.heroItems,
                    watchlist = watchlist,
                    isAdmin = isAdmin,
                    onSelectItem = onSelectItem,
                    onWatchItem = onWatchItem,
                    onToggleBookmark = onToggleBookmark,
                    onQuickEditLink = onQuickEditLink
                )
            }
        }

        // Continue Watching (user's private personal progress)
        if (settings.showContinueWatching && shelves.continueWatching.isNotEmpty()) {
            item(key = "continue_watching") {
                val firstName = userDisplayName.substringBefore(" ").uppercase()
                val label = if (firstName.isNotBlank()) {
                    "${stringResource(R.string.section_continue_watching)} · $firstName"
                } else {
                    stringResource(R.string.section_continue_watching)
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = label)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(shelves.continueWatching, key = { it.item.id }) { cw ->
                            ContinueWatchingCard(
                                data = cw,
                                onClick = { onSelectItem(cw.item) },
                                onPlayClick = { onWatchItem(cw.item) }
                            )
                        }
                    }
                }
            }
        }

        // Trending Now
        if (shelves.trending.isNotEmpty()) {
            item(key = "trending") {
                PortraitShelf(
                    title = stringResource(R.string.section_trending),
                    items = shelves.trending,
                    isAdmin = isAdmin,
                    onSeeAll = onOpenExplore,
                    onSelectItem = onSelectItem,
                    onWatchItem = onWatchItem,
                    onQuickEditLink = onQuickEditLink
                )
            }
        }

        // New Releases
        if (shelves.newReleases.isNotEmpty()) {
            item(key = "new_releases") {
                PortraitShelf(
                    title = stringResource(R.string.section_new_releases),
                    items = shelves.newReleases,
                    isAdmin = isAdmin,
                    onSeeAll = onOpenExplore,
                    onSelectItem = onSelectItem,
                    onWatchItem = onWatchItem,
                    onQuickEditLink = onQuickEditLink
                )
            }
        }

        // Top 10 Ranked Row (FlixStream outlined numbers)
        if (settings.showTopTen && shelves.topTen.isNotEmpty()) {
            item(key = "top_ten") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = stringResource(R.string.section_top_ten))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(shelves.topTen, key = { it.id }) { item ->
                            TopTenCard(
                                item = item,
                                rank = item.topRank.toInt().coerceIn(1, 10),
                                onClick = { onSelectItem(item) }
                            )
                        }
                    }
                }
            }
        }

        // Originals Wide Row (StreamPulse style)
        if (settings.showOriginals && shelves.originals.isNotEmpty()) {
            item(key = "originals") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "${settings.appTitle.uppercase()} · ${stringResource(R.string.section_originals)}"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(shelves.originals, key = { it.id }) { item ->
                            OriginalWideCard(
                                item = item,
                                isAdmin = isAdmin,
                                onClick = { onSelectItem(item) },
                                onQuickEditLink = { onQuickEditLink(item) }
                            )
                        }
                    }
                }
            }
        }

        // Full Catalog fallback row if items are in general section
        val generalItems = shelves.allPublished.filter { item ->
            item !in shelves.trending && item !in shelves.newReleases && item !in shelves.originals
        }
        if (generalItems.isNotEmpty()) {
            item(key = "general_catalog") {
                PortraitShelf(
                    title = stringResource(R.string.section_all_catalog),
                    items = generalItems,
                    isAdmin = isAdmin,
                    onSeeAll = onOpenExplore,
                    onSelectItem = onSelectItem,
                    onWatchItem = onWatchItem,
                    onQuickEditLink = onQuickEditLink
                )
            }
        }
    }
}

@Composable
private fun HeroCarousel(
    items: List<CatalogItem>,
    watchlist: Map<String, WatchlistEntry>,
    isAdmin: Boolean,
    onSelectItem: (CatalogItem) -> Unit,
    onWatchItem: (CatalogItem) -> Unit,
    onToggleBookmark: (CatalogItem) -> Unit,
    onQuickEditLink: (CatalogItem) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val extended = LocalCinePulseColors.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val item = items[page]
            val bookmarked = watchlist[item.id]?.bookmarked == true

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .clickable { onSelectItem(item) }
                    .testTag("hero_card_${item.id}")
            ) {
                CatalogImage(
                    item = item,
                    preferWide = true,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize()
                )

                // Layered horizontal + vertical obsidian scrims for strong legibility
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Color(0xE80A0D10),
                                0.6f to Color(0x990A0D10),
                                1.0f to Color(0x220A0D10)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x330A0D10),
                                0.45f to Color.Transparent,
                                1.0f to Color(0xF00A0D10)
                            )
                        )
                )

                // Admin quick-edit link pill in top-right
                if (isAdmin) {
                    Surface(
                        color = Color(0xCC0A0D10),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onQuickEditLink(item) }
                            .testTag("hero_quick_edit_${item.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = stringResource(R.string.cd_edit_link),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Editar link",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Foreground metadata & CTAs
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = if (item.mediaTypeEnum().wire == "series") "SERIE DESTACADA" else "PELÍCULA DESTACADA",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = item.title.uppercase(),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val meta = buildList {
                        add(item.year.toString())
                        if (item.genres.isNotEmpty()) add(item.genres.take(2).joinToString(" · "))
                        if (item.duration.isNotBlank()) add(item.duration)
                    }.joinToString("  •  ")

                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = Color(0xFFD5DCE4),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (item.synopsis.isNotBlank()) {
                        Text(
                            text = item.synopsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB5BFC9),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = extended.starGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f", item.rating),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        if (item.ageRating.isNotBlank()) {
                            Surface(
                                color = Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = item.ageRating,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (item.sourceHost.isNotBlank() && item.hasValidWatchLink()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = item.sourceHost,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onWatchItem(item) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_watch_button_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = item.watchLabel.ifBlank { stringResource(R.string.action_watch) }.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }

                        Surface(
                            color = Color(0x99192029),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleBookmark(item) }
                                .testTag("hero_mylist_button_${item.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Icon(
                                    imageVector = if (bookmarked) Icons.Filled.Check else Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = if (bookmarked) MaterialTheme.colorScheme.primary else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (bookmarked) {
                                        stringResource(R.string.action_my_list_added).uppercase()
                                    } else {
                                        stringResource(R.string.action_my_list_add).uppercase()
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sleek bar pagination indicator (StreamPulse/FlixStream style)
        if (items.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth()
            ) {
                repeat(items.size) { index ->
                    val selected = pagerState.currentPage == index
                    val color by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        label = "hero_indicator"
                    )
                    Box(
                        modifier = Modifier
                            .width(if (selected) 26.dp else 10.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(color)
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitShelf(
    title: String,
    items: List<CatalogItem>,
    isAdmin: Boolean,
    onSeeAll: () -> Unit,
    onSelectItem: (CatalogItem) -> Unit,
    onWatchItem: (CatalogItem) -> Unit,
    onQuickEditLink: (CatalogItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = title,
            actionLabel = "Ver todo",
            onActionClick = onSeeAll
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.id }) { item ->
                MediaCardPortrait(
                    item = item,
                    isAdmin = isAdmin,
                    onClick = { onSelectItem(item) },
                    onWatchClick = { onWatchItem(item) },
                    onQuickEditLink = { onQuickEditLink(item) }
                )
            }
        }
    }
}

@Composable
private fun EmptyCatalogState(
    isAdmin: Boolean,
    isBusy: Boolean,
    onCreateTitle: () -> Unit,
    onSeedSampleCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(28.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(
                        if (isAdmin) R.string.empty_catalog_admin_title else R.string.empty_catalog_user_title
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(
                        if (isAdmin) R.string.empty_catalog_admin_subtitle else R.string.empty_catalog_user_subtitle
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (isAdmin) {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onCreateTitle,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("empty_add_title_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_add_title))
                    }

                    OutlinedButton(
                        onClick = onSeedSampleCatalog,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("empty_seed_catalog_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(stringResource(R.string.action_seed_catalog))
                    }
                }
            }
        }
    }
}
