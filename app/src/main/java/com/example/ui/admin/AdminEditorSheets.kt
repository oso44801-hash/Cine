package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AVAILABLE_GENRES
import com.example.data.ArtworkKey
import com.example.data.CatalogItem
import com.example.data.CatalogSection
import com.example.data.HOST_PRESETS
import com.example.data.MediaType
import com.example.data.TmdbCandidate
import com.example.data.VisibilityState
import com.example.data.WatchMode
import com.example.data.isValidUrlOrBlank
import com.example.ui.components.resolveBundledArtwork
import com.example.viewmodel.TmdbUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickWatchLinkSheet(
    item: CatalogItem,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (watchUrl: String, watchMode: WatchMode, watchLabel: String, sourceHost: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var watchUrl by remember(item.id) { mutableStateOf(item.watchUrl) }
    var watchLabel by remember(item.id) { mutableStateOf(item.watchLabel.ifBlank { "Ver ahora" }) }
    var watchMode by remember(item.id) { mutableStateOf(item.watchModeEnum()) }
    var sourceHost by remember(item.id) { mutableStateOf(item.sourceHost) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("quick_watch_link_sheet")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "EDITAR BOTÓN «VER»",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
                }
            }

            OutlinedTextField(
                value = watchUrl,
                onValueChange = {
                    watchUrl = it
                    validationError = null
                },
                label = { Text("URL de streaming o reproductor") },
                placeholder = { Text("https://tu-cdn.r2.dev/pelicula.m3u8") },
                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                supportingText = {
                    Text("Acepta enlaces .m3u8 (HLS), .mp4, Cloudflare R2, Archive.org, YouTube, Vimeo o tu propio reproductor web.")
                },
                isError = validationError != null,
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_link_url_input")
            )

            OutlinedTextField(
                value = watchLabel,
                onValueChange = { if (it.length <= 40) watchLabel = it },
                label = { Text("Texto del botón (máx. 40)") },
                placeholder = { Text("Ver ahora / Ver T1 · E1") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_link_label_input")
            )

            Text(
                text = "Modo de reproducción",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WatchMode.entries.forEach { mode ->
                    val selected = watchMode == mode
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { watchMode = mode }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { watchMode = mode }
                            )
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Etiqueta de servidor / fuente (opcional)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HOST_PRESETS) { host ->
                    val selected = sourceHost == host
                    FilterChip(
                        selected = selected,
                        onClick = { sourceHost = if (selected) "" else host },
                        label = { Text(host, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val trimmed = watchUrl.trim()
                    if (!isValidUrlOrBlank(trimmed, 2000)) {
                        validationError = "Introduce una URL válida que empiece por https:// o http:// (o déjala vacía)."
                        return@Button
                    }
                    onSave(
                        trimmed,
                        watchMode,
                        watchLabel.trim().ifBlank { "Ver ahora" },
                        sourceHost.trim()
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("quick_link_save_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar enlace")
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CatalogItemEditorSheet(
    initialItem: CatalogItem?,
    defaultWatchMode: WatchMode,
    isBusy: Boolean,
    tmdbState: TmdbUiState,
    onTmdbSearch: (String, MediaType?) -> Unit,
    onTmdbPickCandidate: (TmdbCandidate, (CatalogItem) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (CatalogItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val base = initialItem ?: CatalogItem(watchMode = defaultWatchMode.wire)

    var title by remember(base.id) { mutableStateOf(base.title) }
    var synopsis by remember(base.id) { mutableStateOf(base.synopsis) }
    var mediaType by remember(base.id) { mutableStateOf(base.mediaTypeEnum()) }
    var yearText by remember(base.id) { mutableStateOf(base.year.toString()) }
    var duration by remember(base.id) { mutableStateOf(base.duration) }
    var ageRating by remember(base.id) { mutableStateOf(base.ageRating) }
    var ratingText by remember(base.id) { mutableStateOf(base.rating.toString()) }
    var seasonInfo by remember(base.id) { mutableStateOf(base.seasonInfo) }
    var selectedGenres by remember(base.id) { mutableStateOf(base.genres.toSet()) }
    var section by remember(base.id) { mutableStateOf(base.sectionEnum()) }
    var featured by remember(base.id) { mutableStateOf(base.featured) }
    var topRank by remember(base.id) { mutableStateOf(base.topRank.toInt()) }
    var isPublished by remember(base.id) { mutableStateOf(base.visibilityEnum() == VisibilityState.PUBLISHED) }
    var artworkKey by remember(base.id) { mutableStateOf(base.artworkEnum()) }
    var posterUrl by remember(base.id) { mutableStateOf(base.posterUrl) }
    var backdropUrl by remember(base.id) { mutableStateOf(base.backdropUrl) }
    var watchUrl by remember(base.id) { mutableStateOf(base.watchUrl) }
    var watchMode by remember(base.id) { mutableStateOf(base.watchModeEnum()) }
    var watchLabel by remember(base.id) { mutableStateOf(base.watchLabel.ifBlank { "Ver ahora" }) }
    var sourceHost by remember(base.id) { mutableStateOf(base.sourceHost) }
    var trailerUrl by remember(base.id) { mutableStateOf(base.trailerUrl) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("catalog_item_editor_sheet")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (initialItem == null) "NUEVO TÍTULO" else "EDITAR FICHA",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
                }
            }

            EditorTmdbAutocompleteCard(
                initialQuery = title,
                currentMediaType = mediaType,
                tmdbState = tmdbState,
                onSearch = onTmdbSearch,
                onPickCandidate = { candidate ->
                    onTmdbPickCandidate(candidate) { resolved ->
                        title = resolved.title
                        synopsis = resolved.synopsis
                        mediaType = resolved.mediaTypeEnum()
                        yearText = resolved.year.toString()
                        duration = resolved.duration
                        ageRating = resolved.ageRating
                        ratingText = String.format(Locale.US, "%.1f", resolved.rating)
                        selectedGenres = resolved.genres.filter { it in AVAILABLE_GENRES }.take(6).toSet()
                        posterUrl = resolved.posterUrl
                        backdropUrl = resolved.backdropUrl
                        if (resolved.trailerUrl.isNotBlank()) {
                            trailerUrl = resolved.trailerUrl
                        }
                        if (resolved.seasonInfo.isNotBlank()) {
                            seasonInfo = resolved.seasonInfo
                        }
                        if (watchLabel.isBlank() || watchLabel == "Ver ahora" || watchLabel == "Ver T1 · E1") {
                            watchLabel = if (resolved.mediaTypeEnum() == MediaType.SERIES) "Ver T1 · E1" else "Ver ahora"
                        }
                        errorMsg = null
                    }
                }
            )

            // Basic Info
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it; errorMsg = null },
                label = { Text("Título *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MediaType.entries.forEach { type ->
                    FilterChip(
                        selected = mediaType == type,
                        onClick = { mediaType = type },
                        label = { Text(type.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = synopsis,
                onValueChange = { if (it.length <= 1200) synopsis = it },
                label = { Text("Sinopsis") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = yearText,
                    onValueChange = { if (it.length <= 4) yearText = it.filter(Char::isDigit) },
                    label = { Text("Año") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ratingText,
                    onValueChange = { if (it.length <= 4) ratingText = it },
                    label = { Text("Nota (0-10)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ageRating,
                    onValueChange = { if (it.length <= 16) ageRating = it },
                    label = { Text("Edad") },
                    placeholder = { Text("+13") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.9f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = duration,
                    onValueChange = { if (it.length <= 40) duration = it },
                    label = { Text(if (mediaType == MediaType.SERIES) "Temporadas" else "Duración") },
                    placeholder = { Text(if (mediaType == MediaType.SERIES) "2 Temporadas" else "2h 10m") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                if (mediaType == MediaType.SERIES) {
                    OutlinedTextField(
                        value = seasonInfo,
                        onValueChange = { if (it.length <= 60) seasonInfo = it },
                        label = { Text("Episodio actual") },
                        placeholder = { Text("T1 · E1") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Streaming Link Section
            Text(
                text = "ENLACE DEL BOTÓN «VER»",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = watchUrl,
                onValueChange = { watchUrl = it; errorMsg = null },
                label = { Text("URL del stream / reproductor") },
                placeholder = { Text("https://cdn.tudominio.com/video.m3u8") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_watch_url_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = watchLabel,
                    onValueChange = { if (it.length <= 40) watchLabel = it },
                    label = { Text("Texto botón") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sourceHost,
                    onValueChange = { if (it.length <= 60) sourceHost = it },
                    label = { Text("Servidor / Host") },
                    placeholder = { Text("Cloudflare R2") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WatchMode.entries) { mode ->
                    FilterChip(
                        selected = watchMode == mode,
                        onClick = { watchMode = mode },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = trailerUrl,
                onValueChange = { trailerUrl = it; errorMsg = null },
                label = { Text("URL tráiler (opcional)") },
                placeholder = { Text("https://youtu.be/...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Artwork preset + optional remote URLs
            Text(
                text = "PORTADA E IMÁGENES",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ArtworkKey.entries) { key ->
                    val selected = artworkKey == key
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(86.dp)
                            .clickable { artworkKey = key }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(86.dp, 60.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(10.dp)
                                )
                        ) {
                            Image(
                                painter = painterResource(resolveBundledArtwork(key, true)),
                                contentDescription = key.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (selected) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(18.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = key.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            OutlinedTextField(
                value = posterUrl,
                onValueChange = { posterUrl = it },
                label = { Text("URL póster HTTPS (opcional, sustituye predet.)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = backdropUrl,
                onValueChange = { backdropUrl = it },
                label = { Text("URL fondo panorámico HTTPS (opcional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Genres (max 6)
            Text(
                text = "GÉNEROS (${selectedGenres.size}/6)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AVAILABLE_GENRES.forEach { genre ->
                    val active = genre in selectedGenres
                    FilterChip(
                        selected = active,
                        onClick = {
                            selectedGenres = when {
                                active -> selectedGenres - genre
                                selectedGenres.size < 6 -> selectedGenres + genre
                                else -> selectedGenres
                            }
                        },
                        label = { Text(genre, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            // Placement & Visibility
            Text(
                text = "UBICACIÓN Y VISIBILIDAD",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CatalogSection.entries) { sec ->
                    FilterChip(
                        selected = section == sec,
                        onClick = { section = sec },
                        label = { Text(sec.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            Text(
                text = "Puesto en Top 10 (0 = fuera del ranking): ${if (topRank == 0) "Sin puesto" else "#$topRank"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items((0..10).toList()) { rank ->
                    FilterChip(
                        selected = topRank == rank,
                        onClick = { topRank = rank },
                        label = { Text(if (rank == 0) "No" else "#$rank") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            ToggleRow(
                title = "Destacar en carrusel principal (Hero)",
                checked = featured,
                onCheckedChange = { featured = it }
            )
            ToggleRow(
                title = "Publicado (visible para usuarios finales)",
                subtitle = if (isPublished) "Todos los usuarios lo ven en solo lectura" else "Borrador visible solo para ti",
                checked = isPublished,
                onCheckedChange = { isPublished = it }
            )

            errorMsg?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val parsedYear = yearText.toLongOrNull()
                    val parsedRating = ratingText.replace(',', '.').toDoubleOrNull()
                    when {
                        cleanTitle.isEmpty() -> errorMsg = "El título es obligatorio."
                        parsedYear == null || parsedYear !in 1900L..2100L -> errorMsg = "Año válido entre 1900 y 2100."
                        parsedRating == null || parsedRating !in 0.0..10.0 -> errorMsg = "Nota válida entre 0.0 y 10.0."
                        !isValidUrlOrBlank(watchUrl, 2000) -> errorMsg = "La URL de «Ver» debe empezar por https:// o http://."
                        !isValidUrlOrBlank(trailerUrl, 2000) -> errorMsg = "La URL del tráiler debe empezar por https:// o http://."
                        !isValidUrlOrBlank(posterUrl, 1000) -> errorMsg = "La URL del póster debe empezar por https:// o http://."
                        !isValidUrlOrBlank(backdropUrl, 1000) -> errorMsg = "La URL del fondo debe empezar por https:// o http://."
                        else -> {
                            onSave(
                                base.copy(
                                    title = cleanTitle,
                                    synopsis = synopsis.trim(),
                                    mediaType = mediaType.wire,
                                    year = parsedYear,
                                    duration = duration.trim(),
                                    ageRating = ageRating.trim(),
                                    rating = parsedRating,
                                    genres = selectedGenres.toList(),
                                    section = section.wire,
                                    featured = featured,
                                    topRank = topRank.toLong(),
                                    visibility = if (isPublished) VisibilityState.PUBLISHED.wire else VisibilityState.DRAFT.wire,
                                    posterUrl = posterUrl.trim(),
                                    backdropUrl = backdropUrl.trim(),
                                    artworkKey = artworkKey.wire,
                                    watchUrl = watchUrl.trim(),
                                    watchMode = watchMode.wire,
                                    watchLabel = watchLabel.trim().ifBlank { "Ver ahora" },
                                    trailerUrl = trailerUrl.trim(),
                                    seasonInfo = seasonInfo.trim(),
                                    sourceHost = sourceHost.trim()
                                )
                            )
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("editor_save_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (initialItem == null) "Crear título" else "Guardar cambios")
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun EditorTmdbAutocompleteCard(
    initialQuery: String,
    currentMediaType: MediaType,
    tmdbState: TmdbUiState,
    onSearch: (String, MediaType?) -> Unit,
    onPickCandidate: (TmdbCandidate) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf(initialQuery) }
    var filterByType by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("editor_tmdb_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (!expanded && query.isBlank() && initialQuery.isNotBlank()) {
                            query = initialQuery
                        }
                        expanded = !expanded
                    }
                    .testTag("editor_tmdb_toggle")
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoFixHigh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Autocompletar desde TMDB",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (tmdbState.isConfigured) {
                            "Rellena sinopsis, póster, nota y tráiler; conserva tu enlace «Ver»."
                        } else {
                            "Añade TMDB_API_KEY en el panel Secrets de AI Studio para activar."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (tmdbState.isResolvingDetail) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else if (tmdbState.isConfigured) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Ocultar TMDB" else "Mostrar TMDB",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (expanded && tmdbState.isConfigured) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Ej: Interstellar, Breaking Bad…") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                onSearch(query, if (filterByType) currentMediaType else null)
                            }
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_tmdb_query_input")
                    )
                    Button(
                        onClick = {
                            onSearch(query, if (filterByType) currentMediaType else null)
                        },
                        enabled = query.isNotBlank() && !tmdbState.isSearching,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("editor_tmdb_search_button")
                    ) {
                        if (tmdbState.isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Filled.Search, contentDescription = "Buscar en TMDB")
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !filterByType,
                        onClick = { filterByType = false },
                        label = { Text("Todo", style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = filterByType,
                        onClick = { filterByType = true },
                        label = {
                            Text(
                                "Solo ${currentMediaType.label}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }

                tmdbState.error?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (tmdbState.searchResults.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(
                            tmdbState.searchResults.take(10),
                            key = { "${it.mediaType.wire}_${it.tmdbId}" }
                        ) { candidate ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .width(210.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !tmdbState.isResolvingDetail) {
                                        onPickCandidate(candidate)
                                        expanded = false
                                    }
                                    .testTag("editor_tmdb_pick_${candidate.tmdbId}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    AsyncImage(
                                        model = candidate.posterUrl.ifBlank { null },
                                        contentDescription = candidate.title,
                                        placeholder = painterResource(R.drawable.img_poster_horizon_1796779337947),
                                        error = painterResource(R.drawable.img_poster_horizon_1796779337947),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(40.dp, 58.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = candidate.title,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${candidate.mediaType.label} · ${candidate.year}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (candidate.rating > 0.0) {
                                                Spacer(Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Filled.Star,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = String.format(Locale.US, "%.1f", candidate.rating),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
