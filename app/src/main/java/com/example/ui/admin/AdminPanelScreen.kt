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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccentPreset
import com.example.data.AdminRecord
import com.example.data.AppSettings
import com.example.data.CatalogItem
import com.example.data.CatalogSection
import com.example.data.MediaType
import com.example.data.PRIMARY_ADMIN_EMAIL
import com.example.data.TmdbCandidate
import com.example.data.VisibilityState
import com.example.data.WatchMode
import com.example.ui.components.CatalogImage
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalCinePulseColors
import com.example.viewmodel.TmdbUiState

private enum class AdminSubTab(val label: String, val icon: ImageVector) {
    CATALOG("Catálogo", Icons.Filled.VideoLibrary),
    TMDB("TMDB", Icons.Filled.AutoFixHigh),
    SETTINGS("Ajustes", Icons.Filled.Settings),
    HOSTING("Nube Gratis", Icons.Filled.CloudQueue),
    ACCESS("Accesos", Icons.Filled.Security)
}

private enum class CatalogAdminFilter(val label: String) {
    ALL("Todos"),
    PUBLISHED("Publicados"),
    DRAFTS("Borradores"),
    NO_LINK("Sin link")
}

@Composable
fun AdminPanelScreen(
    allItems: List<CatalogItem>,
    settings: AppSettings,
    adminRecords: List<AdminRecord>,
    isPrimaryAdmin: Boolean,
    isBusy: Boolean,
    onCreateTitle: () -> Unit,
    onSeedSampleCatalog: () -> Unit,
    onQuickEditLink: (CatalogItem) -> Unit,
    onEditTitle: (CatalogItem) -> Unit,
    onToggleVisibility: (CatalogItem) -> Unit,
    onDeleteTitle: (CatalogItem) -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onAddAdmin: (uid: String, email: String) -> Unit,
    onRemoveAdmin: (uid: String) -> Unit,
    onNotify: (String) -> Unit,
    tmdbState: TmdbUiState,
    onTmdbSearch: (query: String, typeFilter: MediaType?) -> Unit,
    onTmdbLoadTrending: () -> Unit,
    onTmdbImportSingle: (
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
    onTmdbResolveBatch: (
        rawText: String,
        mode: WatchMode,
        host: String,
        section: CatalogSection,
        visibility: VisibilityState
    ) -> Unit,
    onTmdbToggleBatchRow: (Int) -> Unit,
    onTmdbClearBatch: () -> Unit,
    onTmdbCommitBatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(AdminSubTab.CATALOG) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_panel_screen")
    ) {
        // Admin sub-navigation chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AdminSubTab.entries) { tab ->
                val selected = activeTab == tab
                FilterChip(
                    selected = selected,
                    onClick = { activeTab = tab },
                    leadingIcon = {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (activeTab) {
            AdminSubTab.CATALOG -> AdminCatalogTab(
                items = allItems,
                isBusy = isBusy,
                onCreateTitle = onCreateTitle,
                onSeedSampleCatalog = onSeedSampleCatalog,
                onQuickEditLink = onQuickEditLink,
                onEditTitle = onEditTitle,
                onToggleVisibility = onToggleVisibility,
                onDeleteTitle = onDeleteTitle
            )
            AdminSubTab.TMDB -> AdminTmdbTab(
                tmdbState = tmdbState,
                defaultWatchMode = settings.defaultWatchModeEnum(),
                isBusy = isBusy,
                onSearch = onTmdbSearch,
                onLoadTrending = onTmdbLoadTrending,
                onImportSingle = onTmdbImportSingle,
                onResolveBatch = onTmdbResolveBatch,
                onToggleBatchRow = onTmdbToggleBatchRow,
                onClearBatch = onTmdbClearBatch,
                onCommitBatch = onTmdbCommitBatch
            )
            AdminSubTab.SETTINGS -> AdminSettingsTab(
                settings = settings,
                isBusy = isBusy,
                onSaveSettings = onSaveSettings
            )
            AdminSubTab.HOSTING -> AdminHostingGuideTab(onNotify = onNotify)
            AdminSubTab.ACCESS -> AdminAccessTab(
                adminRecords = adminRecords,
                isPrimaryAdmin = isPrimaryAdmin,
                isBusy = isBusy,
                onAddAdmin = onAddAdmin,
                onRemoveAdmin = onRemoveAdmin
            )
        }
    }
}

@Composable
private fun AdminCatalogTab(
    items: List<CatalogItem>,
    isBusy: Boolean,
    onCreateTitle: () -> Unit,
    onSeedSampleCatalog: () -> Unit,
    onQuickEditLink: (CatalogItem) -> Unit,
    onEditTitle: (CatalogItem) -> Unit,
    onToggleVisibility: (CatalogItem) -> Unit,
    onDeleteTitle: (CatalogItem) -> Unit
) {
    var filter by remember { mutableStateOf(CatalogAdminFilter.ALL) }
    val extended = LocalCinePulseColors.current

    val publishedCount = items.count { it.visibilityEnum() == VisibilityState.PUBLISHED }
    val draftCount = items.count { it.visibilityEnum() == VisibilityState.DRAFT }
    val missingLinkCount = items.count { !it.hasValidWatchLink() }

    val visibleItems = when (filter) {
        CatalogAdminFilter.ALL -> items
        CatalogAdminFilter.PUBLISHED -> items.filter { it.visibilityEnum() == VisibilityState.PUBLISHED }
        CatalogAdminFilter.DRAFTS -> items.filter { it.visibilityEnum() == VisibilityState.DRAFT }
        CatalogAdminFilter.NO_LINK -> items.filter { !it.hasValidWatchLink() }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "stats_row") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AdminStatCard("Publicados", publishedCount.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                AdminStatCard("Borradores", draftCount.toString(), extended.warning, Modifier.weight(1f))
                AdminStatCard("Sin link", missingLinkCount.toString(), MaterialTheme.colorScheme.error, Modifier.weight(1f))
            }
        }

        item(key = "quick_actions") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onCreateTitle,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_add_title_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nuevo título")
                }
                OutlinedButton(
                    onClick = onSeedSampleCatalog,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_seed_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ejemplos")
                }
            }
        }

        item(key = "filter_row") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CatalogAdminFilter.entries) { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        if (visibleItems.isEmpty()) {
            item(key = "admin_empty") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No hay títulos en esta vista. Pulsa «Nuevo título» o «Ejemplos» para empezar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(visibleItems, key = { it.id }) { item ->
                val hasLink = item.hasValidWatchLink()
                val isPub = item.visibilityEnum() == VisibilityState.PUBLISHED

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CatalogImage(
                                item = item,
                                preferWide = false,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .size(54.dp, 76.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        color = if (isPub) MaterialTheme.colorScheme.primaryContainer else extended.warning.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = if (isPub) "Público" else "Borrador",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isPub) MaterialTheme.colorScheme.primary else extended.warning,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${item.mediaTypeEnum().label} · ${item.year} · ${item.sectionEnum().label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (hasLink) Icons.Filled.Link else Icons.Filled.LinkOff,
                                        contentDescription = null,
                                        tint = if (hasLink) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (hasLink) item.watchUrl else "Sin enlace en botón «Ver»",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasLink) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { onQuickEditLink(item) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("admin_row_link_${item.id}")
                            ) {
                                Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (hasLink) "Cambiar link" else "Añadir link", style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(
                                onClick = { onEditTitle(item) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_edit_title))
                            }
                            IconButton(
                                onClick = { onToggleVisibility(item) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPub) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (isPub) "Ocultar" else "Publicar"
                                )
                            }
                            IconButton(
                                onClick = { onDeleteTitle(item) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdminSettingsTab(
    settings: AppSettings,
    isBusy: Boolean,
    onSaveSettings: (AppSettings) -> Unit
) {
    var appTitle by remember(settings.appTitle) { mutableStateOf(settings.appTitle) }
    var heroSubtitle by remember(settings.heroSubtitle) { mutableStateOf(settings.heroSubtitle) }
    var announcement by remember(settings.announcementBanner) { mutableStateOf(settings.announcementBanner) }
    var accent by remember(settings.accentTheme) { mutableStateOf(settings.accentPresetEnum()) }
    var defaultMode by remember(settings.defaultWatchMode) { mutableStateOf(settings.defaultWatchModeEnum()) }
    var showTopTen by remember(settings.showTopTen) { mutableStateOf(settings.showTopTen) }
    var showContinue by remember(settings.showContinueWatching) { mutableStateOf(settings.showContinueWatching) }
    var showOriginals by remember(settings.showOriginals) { mutableStateOf(settings.showOriginals) }
    var maintenanceMode by remember(settings.maintenanceMode) { mutableStateOf(settings.maintenanceMode) }
    var maintenanceMsg by remember(settings.maintenanceMessage) { mutableStateOf(settings.maintenanceMessage) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "IDENTIDAD Y TEMA GLOBAL",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        item {
            OutlinedTextField(
                value = appTitle,
                onValueChange = { if (it.length <= 40) appTitle = it },
                label = { Text("Nombre de la plataforma") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_title_input")
            )
        }
        item {
            OutlinedTextField(
                value = heroSubtitle,
                onValueChange = { if (it.length <= 160) heroSubtitle = it },
                label = { Text("Subtítulo descriptivo") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = announcement,
                onValueChange = { if (it.length <= 200) announcement = it },
                label = { Text("Banner de aviso (vacío = oculto)") },
                placeholder = { Text("Ej: ¡Nuevos estrenos disponibles este viernes!") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Text(
                text = "Paleta de acento (sincronizada para todos los usuarios)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AccentPreset.entries.forEach { preset ->
                    val swatch = when (preset) {
                        AccentPreset.EMERALD -> EmeraldPrimary
                        AccentPreset.CRIMSON -> CrimsonPrimary
                        AccentPreset.AMBER -> AmberPrimary
                    }
                    val selected = accent == preset
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) swatch else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { accent = preset }
                            .testTag("accent_preset_${preset.wire}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(vertical = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                            )
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) swatch else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
        item {
            Text(
                text = "Modo predeterminado al crear nuevos títulos",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WatchMode.entries) { mode ->
                    FilterChip(
                        selected = defaultMode == mode,
                        onClick = { defaultMode = mode },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
        item {
            Text(
                text = "SECCIONES VISIBLES EN INICIO",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        item { ToggleRow("Mostrar fila «Top 10»", showTopTen, { showTopTen = it }) }
        item { ToggleRow("Mostrar fila «Seguir viendo»", showContinue, { showContinue = it }) }
        item { ToggleRow("Mostrar fila «Originales»", showOriginals, { showOriginals = it }) }
        item {
            ToggleRow(
                title = "Modo mantenimiento",
                subtitle = "Bloquea la vista a usuarios finales; tú sigues teniendo acceso completo",
                checked = maintenanceMode,
                onCheckedChange = { maintenanceMode = it }
            )
        }
        if (maintenanceMode) {
            item {
                OutlinedTextField(
                    value = maintenanceMsg,
                    onValueChange = { if (it.length <= 240) maintenanceMsg = it },
                    label = { Text("Mensaje de mantenimiento") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item {
            Button(
                onClick = {
                    onSaveSettings(
                        settings.copy(
                            appTitle = appTitle.trim().ifBlank { "CINEPULSE" },
                            heroSubtitle = heroSubtitle.trim(),
                            announcementBanner = announcement.trim(),
                            accentTheme = accent.wire,
                            defaultWatchMode = defaultMode.wire,
                            showTopTen = showTopTen,
                            showContinueWatching = showContinue,
                            showOriginals = showOriginals,
                            maintenanceMode = maintenanceMode,
                            maintenanceMessage = maintenanceMsg.trim()
                        )
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("settings_save_button")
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
                    Text("Guardar configuración global")
                }
            }
        }
    }
}

@Composable
private fun AdminHostingGuideTab(onNotify: (String) -> Unit) {
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Nota realista sobre escalabilidad: ningún servicio en la nube ofrece vídeo ilimitado gratis sin cuotas. Esta app separa los metadatos (Firebase Firestore, muy ligero) del archivo de vídeo para que puedas elegir el proveedor gratuito o de bajo coste que mejor escale.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        val options = listOf(
            HostingOption(
                title = "Cloudflare R2 + API S3 (Mejor para HLS/MP4)",
                badge = "0 € tráfico de salida",
                pros = "10 GB gratis/mes y SIN cargos por ancho de banda (egress). Permite servir vídeos .mp4 o segmentos HLS (.m3u8) vía dominio público con caché CDN global y API compatible con S3.",
                limit = "Requiere tarjeta para activar R2; superar 10 GB cuesta ~$0.015/GB al mes. Operaciones clase B gratuitas hasta 10M/mes.",
                recommendedMode = "Reproductor nativo",
                sampleUrl = "https://pub-TU_BUCKET.r2.dev/pelicula/index.m3u8"
            ),
            HostingOption(
                title = "YouTube Oculto / Vimeo (Cero servidor)",
                badge = "Escalado masivo gratis",
                pros = "Soporta millones de reproducciones simultáneas sin pagar ancho de banda ni servidor de transcodificación. Ideal para contenido propio o con licencia.",
                limit = "Sujeto a términos de uso y copyright de la plataforma. Usa el enlace embed en modo Web o enlace normal en modo Externo.",
                recommendedMode = "Embebido (Web) o Externo",
                sampleUrl = "https://www.youtube.com/embed/VIDEO_ID"
            ),
            HostingOption(
                title = "Internet Archive (Archive.org)",
                badge = "100% gratuito",
                pros = "Alojamiento gratuito sin coste de salida y enlace directo MP4/HLS para contenido de dominio público, Creative Commons o educativo.",
                limit = "Todo archivo subido es público y debe cumplir licencias abiertas. Velocidad variable en picos altos.",
                recommendedMode = "Reproductor nativo",
                sampleUrl = "https://archive.org/download/ID_ITEM/video.mp4"
            ),
            HostingOption(
                title = "Tu propio servidor HLS (FFmpeg / Nginx / Tunnel)",
                badge = "Control total",
                pros = "Divide tus archivos con FFmpeg en HLS (.m3u8 + .ts) y publícalos detrás de Cloudflare Tunnel sin exponer tu IP doméstica.",
                limit = "Limitado por el ancho de banda de subida de tu servidor o conexión.",
                recommendedMode = "Reproductor nativo",
                sampleUrl = "https://stream.tudominio.com/hls/titulo.m3u8"
            )
        )

        items(options) { opt ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = opt.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = opt.badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = opt.pros,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Límites: ${opt.limit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Modo recomendado: ${opt.recommendedMode}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                clipboard.setText(AnnotatedString(opt.sampleUrl))
                                onNotify("Plantilla de URL copiada")
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = opt.sampleUrl,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copiar ejemplo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class HostingOption(
    val title: String,
    val badge: String,
    val pros: String,
    val limit: String,
    val recommendedMode: String,
    val sampleUrl: String
)

@Composable
private fun AdminAccessTab(
    adminRecords: List<AdminRecord>,
    isPrimaryAdmin: Boolean,
    isBusy: Boolean,
    onAddAdmin: (uid: String, email: String) -> Unit,
    onRemoveAdmin: (uid: String) -> Unit
) {
    var newUid by remember { mutableStateOf("") }
    var newEmail by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "ADMINISTRADOR PRINCIPAL",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = PRIMARY_ADMIN_EMAIL,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Verificado en servidor por reglas de Firestore (email_verified = true). Ningún otro usuario puede editar catálogo ni ajustes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (isPrimaryAdmin) {
            item {
                Text(
                    text = "DELEGAR OTRO ADMINISTRADOR (OPCIONAL)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "Cada usuario puede copiar su UID desde el icono de cuenta. Añádelo solo si confías plenamente en esa persona.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = newUid,
                            onValueChange = { newUid = it },
                            label = { Text("UID de Firebase Auth") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newEmail,
                            onValueChange = { newEmail = it },
                            label = { Text("Correo de referencia") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (newUid.isNotBlank() && newEmail.isNotBlank()) {
                                    onAddAdmin(newUid.trim(), newEmail.trim())
                                    newUid = ""
                                    newEmail = ""
                                }
                            },
                            enabled = !isBusy && newUid.isNotBlank() && newEmail.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Autorizar administrador")
                        }
                    }
                }
            }

            if (adminRecords.isNotEmpty()) {
                item {
                    Text(
                        text = "ADMINISTRADORES DELEGADOS (${adminRecords.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(adminRecords, key = { it.id }) { rec ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.email, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "UID: ${rec.id}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onRemoveAdmin(rec.id) }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Revocar permiso",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
