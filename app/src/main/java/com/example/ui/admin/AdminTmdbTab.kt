package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CatalogSection
import com.example.data.HOST_PRESETS
import com.example.data.MediaType
import com.example.data.TmdbBatchPreviewRow
import com.example.data.TmdbCandidate
import com.example.data.VisibilityState
import com.example.data.WatchMode
import com.example.data.isValidUrlOrBlank
import com.example.ui.theme.LocalCinePulseColors
import com.example.viewmodel.TmdbUiState
import java.util.Locale

private enum class TmdbImportMode(val label: String) {
    SINGLE("Búsqueda rápida"),
    BATCH("Importar en lote")
}

@Composable
fun AdminTmdbTab(
    tmdbState: TmdbUiState,
    defaultWatchMode: WatchMode,
    isBusy: Boolean,
    onSearch: (query: String, typeFilter: MediaType?) -> Unit,
    onLoadTrending: () -> Unit,
    onImportSingle: (
        candidate: TmdbCandidate,
        watchUrl: String,
        watchMode: WatchMode,
        watchLabel: String,
        sourceHost: String,
        section: CatalogSection,
        visibility: VisibilityState,
        featured: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onResolveBatch: (
        rawText: String,
        mode: WatchMode,
        host: String,
        section: CatalogSection,
        visibility: VisibilityState
    ) -> Unit,
    onToggleBatchRow: (Int) -> Unit,
    onClearBatch: () -> Unit,
    onCommitBatch: () -> Unit
) {
    var mode by remember { mutableStateOf(TmdbImportMode.SINGLE) }
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<MediaType?>(null) }
    var importingCandidate by remember { mutableStateOf<TmdbCandidate?>(null) }

    // Bulk import form state
    var batchText by remember { mutableStateOf("") }
    var batchMode by remember(defaultWatchMode) { mutableStateOf(defaultWatchMode) }
    var batchHost by remember { mutableStateOf("Cloudflare R2") }
    var batchSection by remember { mutableStateOf(CatalogSection.CATALOG) }
    var batchPublishImmediately by remember { mutableStateOf(false) }

    LaunchedEffect(tmdbState.isConfigured) {
        if (tmdbState.isConfigured && tmdbState.trendingResults.isEmpty()) {
            onLoadTrending()
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_tmdb_tab")
    ) {
        if (!tmdbState.isConfigured) {
            item(key = "tmdb_missing_key") {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Activa tu clave gratuita de TMDB",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "1. Crea una cuenta gratuita en themoviedb.org y entra en Ajustes → API.\n" +
                                "2. Copia tu clave (v3 API Key o Token v4 Bearer — ambos funcionan).\n" +
                                "3. Añádela en el panel Secrets de AI Studio con el nombre TMDB_API_KEY.\n" +
                                "4. Vuelve a compilar la app y podrás importar fichas e imágenes en 1 toque.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Single vs Batch mode selector
        item(key = "mode_selector") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TmdbImportMode.entries.forEach { m ->
                    val selected = mode == m
                    FilterChip(
                        selected = selected,
                        onClick = { mode = m },
                        leadingIcon = {
                            Icon(
                                imageVector = if (m == TmdbImportMode.SINGLE) Icons.Filled.Search else Icons.Filled.PlaylistAdd,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(m.label, style = MaterialTheme.typography.labelLarge) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tmdb_mode_${m.name.lowercase()}")
                    )
                }
            }
        }

        if (mode == TmdbImportMode.SINGLE) {
            item(key = "single_search_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Ej: Dune, Oppenheimer, The Bear...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = {
                                        searchQuery = ""
                                        onSearch("", typeFilter)
                                    }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Limpiar")
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { onSearch(searchQuery, typeFilter) }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tmdb_search_input")
                        )
                        Button(
                            onClick = { onSearch(searchQuery, typeFilter) },
                            enabled = tmdbState.isConfigured && !tmdbState.isSearching && searchQuery.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("tmdb_search_button")
                        ) {
                            if (tmdbState.isSearching) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text("Buscar")
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = typeFilter == null,
                            onClick = {
                                typeFilter = null
                                if (searchQuery.isNotBlank()) onSearch(searchQuery, null)
                            },
                            label = { Text("Todo") }
                        )
                        FilterChip(
                            selected = typeFilter == MediaType.MOVIE,
                            onClick = {
                                typeFilter = MediaType.MOVIE
                                if (searchQuery.isNotBlank()) onSearch(searchQuery, MediaType.MOVIE)
                            },
                            label = { Text("Películas") }
                        )
                        FilterChip(
                            selected = typeFilter == MediaType.SERIES,
                            onClick = {
                                typeFilter = MediaType.SERIES
                                if (searchQuery.isNotBlank()) onSearch(searchQuery, MediaType.SERIES)
                            },
                            label = { Text("Series") }
                        )
                    }
                }
            }

            tmdbState.error?.let { err ->
                item(key = "tmdb_error") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            val showingSearch = searchQuery.isNotBlank() || tmdbState.searchResults.isNotEmpty()
            val displayList = if (showingSearch) tmdbState.searchResults else tmdbState.trendingResults

            if (!showingSearch && displayList.isNotEmpty()) {
                item(key = "trending_label") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Whatshot,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "TENDENCIAS ESTA SEMANA EN TMDB",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            items(displayList, key = { "${it.mediaType.wire}_${it.tmdbId}" }) { candidate ->
                TmdbCandidateCard(
                    candidate = candidate,
                    onImportClick = { importingCandidate = candidate }
                )
            }
        } else {
            // BULK IMPORT MODE
            item(key = "batch_instructions") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "IMPORTACIÓN MASIVA (HASTA 80 POR LOTE)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Escribe una línea por título con formato «Título | URL». Si aún no tienes el enlace, escribe solo el título. Puedes añadir [serie] o [pelicula] al inicio para afinar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = batchText,
                            onValueChange = { batchText = it },
                            placeholder = {
                                Text(
                                    "Dune: Parte Dos | https://cdn.tu-bucket.r2.dev/dune2.m3u8\n" +
                                        "[serie] The Bear | https://cdn.tu-bucket.r2.dev/bear.m3u8\n" +
                                        "Interstellar"
                                )
                            },
                            minLines = 5,
                            maxLines = 10,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tmdb_batch_input")
                        )

                        Text(
                            text = "Sección destino y modo predeterminado",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CatalogSection.entries) { sec ->
                                FilterChip(
                                    selected = batchSection == sec,
                                    onClick = { batchSection = sec },
                                    label = { Text(sec.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(WatchMode.entries) { wm ->
                                FilterChip(
                                    selected = batchMode == wm,
                                    onClick = { batchMode = wm },
                                    label = { Text(wm.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(HOST_PRESETS.take(5)) { host ->
                                FilterChip(
                                    selected = batchHost == host,
                                    onClick = { batchHost = if (batchHost == host) "" else host },
                                    label = { Text(host, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        ToggleRow(
                            title = "Publicar inmediatamente",
                            subtitle = if (batchPublishImmediately) "Visibles al instante para usuarios"
                            else "Guardar como borradores para revisar primero",
                            checked = batchPublishImmediately,
                            onCheckedChange = { batchPublishImmediately = it }
                        )

                        Button(
                            onClick = {
                                onResolveBatch(
                                    batchText,
                                    batchMode,
                                    batchHost,
                                    batchSection,
                                    if (batchPublishImmediately) VisibilityState.PUBLISHED else VisibilityState.DRAFT
                                )
                            },
                            enabled = tmdbState.isConfigured && !tmdbState.isBatchResolving && !isBusy && batchText.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("tmdb_batch_resolve_button")
                        ) {
                            Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (tmdbState.isBatchResolving) {
                                    "Buscando ${tmdbState.batchProcessed}/${tmdbState.batchTotal}..."
                                } else {
                                    "Buscar fichas en TMDB"
                                }
                            )
                        }

                        if (tmdbState.isBatchResolving && tmdbState.batchTotal > 0) {
                            LinearProgressIndicator(
                                progress = { tmdbState.batchProcessed.toFloat() / tmdbState.batchTotal.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }

            if (tmdbState.batchRows.isNotEmpty()) {
                val selectedCount = tmdbState.batchRows.count { it.selected && it.resolvedItem != null }
                item(key = "batch_commit_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "VISTA PREVIA ($selectedCount seleccionados)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = onClearBatch, enabled = !tmdbState.isBatchResolving) {
                            Text("Limpiar")
                        }
                    }
                }

                items(tmdbState.batchRows, key = { it.rowId }) { row ->
                    BatchPreviewRowCard(
                        row = row,
                        onToggle = { onToggleBatchRow(row.rowId) }
                    )
                }

                item(key = "batch_commit_button") {
                    Button(
                        onClick = {
                            onCommitBatch()
                            batchText = ""
                        },
                        enabled = selectedCount > 0 && !tmdbState.isBatchResolving && !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("tmdb_batch_commit_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Filled.CloudDone, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Guardar $selectedCount títulos en el catálogo")
                        }
                    }
                }
            }
        }

        // Required TMDB API attribution notice
        item(key = "tmdb_attribution") {
            Text(
                text = "Este producto utiliza la API de TMDB, pero no está avalado ni certificado por TMDB.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
            )
        }
    }

    importingCandidate?.let { candidate ->
        TmdbQuickImportDialog(
            candidate = candidate,
            defaultWatchMode = defaultWatchMode,
            isBusy = isBusy,
            onDismiss = { importingCandidate = null },
            onConfirm = { url, wm, label, host, sec, vis, featured ->
                onImportSingle(candidate, url, wm, label, host, sec, vis, featured) {
                    importingCandidate = null
                }
            }
        )
    }
}

@Composable
private fun TmdbCandidateCard(
    candidate: TmdbCandidate,
    onImportClick: () -> Unit
) {
    val extended = LocalCinePulseColors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onImportClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            AsyncImage(
                model = candidate.posterUrl.ifBlank { null },
                placeholder = painterResource(R.drawable.img_poster_horizon_1796779337947),
                error = painterResource(R.drawable.img_poster_horizon_1796779337947),
                contentDescription = candidate.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(58.dp, 86.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = candidate.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${candidate.mediaType.label} · ${candidate.year}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = extended.starGold,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f", candidate.rating),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = extended.starGold
                    )
                }
                if (candidate.genres.isNotEmpty()) {
                    Text(
                        text = candidate.genres.take(3).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (candidate.synopsis.isNotBlank()) {
                    Text(
                        text = candidate.synopsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = onImportClick,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(40.dp)
                    .testTag("tmdb_import_btn_${candidate.tmdbId}")
            ) {
                Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Usar", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun BatchPreviewRowCard(
    row: TmdbBatchPreviewRow,
    onToggle: () -> Unit
) {
    val item = row.resolvedItem
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (item != null && row.selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else if (item == null) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Checkbox(
                checked = row.selected,
                onCheckedChange = { onToggle() },
                enabled = item != null
            )
            if (item != null) {
                AsyncImage(
                    model = item.posterUrl.ifBlank { null },
                    placeholder = painterResource(R.drawable.img_poster_ember_1796779336976),
                    error = painterResource(R.drawable.img_poster_ember_1796779336976),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp, 54.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item?.title ?: row.inputTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item != null) {
                    Text(
                        text = "${item.mediaTypeEnum().label} · ${item.year} · ★ ${item.rating}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (row.watchUrl.isNotBlank()) Icons.Filled.Link else Icons.Filled.LinkOff,
                            contentDescription = null,
                            tint = if (row.watchUrl.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = row.watchUrl.ifBlank { "Sin link aún (añádelo luego)" },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (row.watchUrl.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = row.error ?: "No encontrado",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            if (item != null) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun TmdbQuickImportDialog(
    candidate: TmdbCandidate,
    defaultWatchMode: WatchMode,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        watchUrl: String,
        watchMode: WatchMode,
        watchLabel: String,
        sourceHost: String,
        section: CatalogSection,
        visibility: VisibilityState,
        featured: Boolean
    ) -> Unit
) {
    var watchUrl by remember { mutableStateOf("") }
    var watchMode by remember { mutableStateOf(defaultWatchMode) }
    var watchLabel by remember {
        mutableStateOf(if (candidate.mediaType == MediaType.SERIES) "Ver T1 · E1" else "Ver ahora")
    }
    var sourceHost by remember { mutableStateOf("Cloudflare R2") }
    var section by remember { mutableStateOf(CatalogSection.NEW_RELEASES) }
    var publishNow by remember { mutableStateOf(true) }
    var featured by remember { mutableStateOf(false) }
    var urlError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AsyncImage(
                    model = candidate.posterUrl.ifBlank { null },
                    contentDescription = candidate.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp, 58.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
                Column {
                    Text(
                        text = "IMPORTAR DE TMDB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = candidate.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Sinopsis, géneros, duración, póster HD, fondo y tráiler se rellenan solos. Solo pega tu link:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = watchUrl,
                    onValueChange = { watchUrl = it; urlError = null },
                    label = { Text("Link del botón «Ver» (opcional ahora)") },
                    placeholder = { Text("https://cdn.tu-bucket.r2.dev/video.m3u8") },
                    isError = urlError != null,
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tmdb_dialog_url_input")
                )
                urlError?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = watchLabel,
                        onValueChange = { if (it.length <= 40) watchLabel = it },
                        label = { Text("Botón") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sourceHost,
                        onValueChange = { if (it.length <= 60) sourceHost = it },
                        label = { Text("Servidor") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Modo de reproducción", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WatchMode.entries) { wm ->
                        FilterChip(
                            selected = watchMode == wm,
                            onClick = { watchMode = wm },
                            label = { Text(wm.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Sección en Inicio", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CatalogSection.entries) { sec ->
                        FilterChip(
                            selected = section == sec,
                            onClick = { section = sec },
                            label = { Text(sec.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                ToggleRow("Destacar en Hero", featured, { featured = it })
                ToggleRow("Publicar ahora", publishNow, { publishNow = it })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanUrl = watchUrl.trim()
                    if (!isValidUrlOrBlank(cleanUrl, 2000)) {
                        urlError = "Debe empezar por https:// o http://"
                        return@Button
                    }
                    onConfirm(
                        cleanUrl,
                        watchMode,
                        watchLabel.trim().ifBlank { "Ver ahora" },
                        sourceHost.trim(),
                        section,
                        if (publishNow) VisibilityState.PUBLISHED else VisibilityState.DRAFT,
                        featured
                    )
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("tmdb_dialog_confirm_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Importar")
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Cancelar")
            }
        }
    )
}
