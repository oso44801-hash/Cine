package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminRecord
import com.example.data.AppSettings
import com.example.data.CatalogItem
import com.example.data.CatalogRepository
import com.example.data.CatalogSection
import com.example.data.MediaType
import com.example.data.SortOption
import com.example.data.TmdbBatchPreviewRow
import com.example.data.TmdbCandidate
import com.example.data.TmdbService
import com.example.data.VisibilityState
import com.example.data.WatchMode
import com.example.data.WatchlistEntry
import com.example.data.friendlyFirestoreMessage
import com.example.data.isValidUrlOrBlank
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface CatalogUiState {
    data object Loading : CatalogUiState
    data class Success(val items: List<CatalogItem>) : CatalogUiState
    data class Error(val message: String) : CatalogUiState
}

data class FilterState(
    val query: String = "",
    val mediaType: MediaType? = null,
    val selectedGenres: Set<String> = emptySet(),
    val minRating: Float = 0f,
    val sortOption: SortOption = SortOption.RECENT
)

data class ContinueWatchingItem(
    val item: CatalogItem,
    val entry: WatchlistEntry
)

data class HomeShelfData(
    val heroItems: List<CatalogItem> = emptyList(),
    val continueWatching: List<ContinueWatchingItem> = emptyList(),
    val trending: List<CatalogItem> = emptyList(),
    val newReleases: List<CatalogItem> = emptyList(),
    val topTen: List<CatalogItem> = emptyList(),
    val originals: List<CatalogItem> = emptyList(),
    val allPublished: List<CatalogItem> = emptyList()
)

data class TmdbUiState(
    val isConfigured: Boolean = false,
    val isSearching: Boolean = false,
    val isResolvingDetail: Boolean = false,
    val isBatchResolving: Boolean = false,
    val batchProcessed: Int = 0,
    val batchTotal: Int = 0,
    val searchResults: List<TmdbCandidate> = emptyList(),
    val trendingResults: List<TmdbCandidate> = emptyList(),
    val batchRows: List<TmdbBatchPreviewRow> = emptyList(),
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class CinePulseViewModel(
    private val repository: CatalogRepository,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String,
    val userPhotoUrl: String?,
    private val tmdbService: TmdbService = TmdbService()
) : ViewModel() {

    private val _isPrimaryAdmin = repository.isPrimaryAdminSession()
    val isPrimaryAdmin: Boolean = _isPrimaryAdmin

    private val _isAdmin = MutableStateFlow(_isPrimaryAdmin)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _retryTrigger = MutableStateFlow(0)

    private val _filterState = MutableStateFlow(FilterState())
    val filterState: StateFlow<FilterState> = _filterState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _tmdbState = MutableStateFlow(
        TmdbUiState(isConfigured = tmdbService.isConfigured())
    )
    val tmdbState: StateFlow<TmdbUiState> = _tmdbState.asStateFlow()

    private val _feedbackEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<String> = _feedbackEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            val verified = repository.verifyIsAdmin(currentUserId)
            _isAdmin.value = verified
        }
    }

    val catalogState: StateFlow<CatalogUiState> = _retryTrigger
        .flatMapLatest {
            repository.observeCatalog(
                includeDrafts = _isPrimaryAdmin,
                sessionUid = currentUserId
            )
                .map<List<CatalogItem>, CatalogUiState> { items ->
                    val sorted = items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    CatalogUiState.Success(sorted)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing catalog", firestoreError ?: error)
                    emit(
                        CatalogUiState.Error(
                            friendlyFirestoreMessage(error, "No se pudo cargar el catálogo.")
                        )
                    )
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = CatalogUiState.Loading
        )

    val appSettings: StateFlow<AppSettings> = _retryTrigger
        .flatMapLatest {
            repository.observeAppSettings(currentUserId)
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing settings", firestoreError ?: error)
                    emit(AppSettings())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = AppSettings()
        )

    val watchlist: StateFlow<Map<String, WatchlistEntry>> = _retryTrigger
        .flatMapLatest {
            repository.observeWatchlist(currentUserId)
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing watchlist", firestoreError ?: error)
                    emit(emptyMap())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyMap()
        )

    val adminRecords: StateFlow<List<AdminRecord>> = _retryTrigger
        .flatMapLatest {
            repository.observeAdminRecords(currentUserId)
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing admins", firestoreError ?: error)
                    emit(emptyList())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val homeShelves: StateFlow<HomeShelfData> = combine(catalogState, watchlist) { state, listMap ->
        val allItems = (state as? CatalogUiState.Success)?.items.orEmpty()
        val published = allItems.filter { it.visibilityEnum() == VisibilityState.PUBLISHED }
        val hero = published.filter { it.featured }.ifEmpty { published.take(3) }
        val continueList = published.mapNotNull { item ->
            val entry = listMap[item.id]
            if (entry != null && entry.progressPercent in 1L..99L) {
                ContinueWatchingItem(item, entry)
            } else null
        }.sortedByDescending { it.entry.updatedAt ?: Timestamp(0, 0) }

        val trending = published.filter { it.sectionEnum() == CatalogSection.TRENDING }
        val newReleases = published.filter { it.sectionEnum() == CatalogSection.NEW_RELEASES }
        val topTen = published.filter { it.topRank in 1L..10L }.sortedBy { it.topRank }
        val originals = published.filter { it.sectionEnum() == CatalogSection.ORIGINALS }

        HomeShelfData(
            heroItems = hero,
            continueWatching = continueList,
            trending = trending,
            newReleases = newReleases,
            topTen = topTen,
            originals = originals,
            allPublished = published
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = HomeShelfData()
    )

    val filteredCatalog: StateFlow<List<CatalogItem>> = combine(catalogState, filterState) { state, filter ->
        val items = (state as? CatalogUiState.Success)?.items.orEmpty()
            .filter { it.visibilityEnum() == VisibilityState.PUBLISHED }

        val q = filter.query.trim().lowercase()
        val matched = items.filter { item ->
            val matchesQuery = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.synopsis.lowercase().contains(q) ||
                item.genres.any { it.lowercase().contains(q) }
            val matchesType = filter.mediaType == null || item.mediaTypeEnum() == filter.mediaType
            val matchesGenres = filter.selectedGenres.isEmpty() ||
                filter.selectedGenres.any { g -> item.genres.contains(g) }
            val matchesRating = item.rating >= filter.minRating.toDouble()
            matchesQuery && matchesType && matchesGenres && matchesRating
        }

        when (filter.sortOption) {
            SortOption.RECENT -> matched.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            SortOption.RATING -> matched.sortedByDescending { it.rating }
            SortOption.YEAR -> matched.sortedByDescending { it.year }
            SortOption.TITLE -> matched.sortedBy { it.title.lowercase() }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    val bookmarkedItems: StateFlow<List<CatalogItem>> = combine(catalogState, watchlist) { state, listMap ->
        val published = (state as? CatalogUiState.Success)?.items.orEmpty()
            .filter { it.visibilityEnum() == VisibilityState.PUBLISHED }
        published.filter { listMap[it.id]?.bookmarked == true }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    fun retry() {
        _retryTrigger.update { it + 1 }
    }

    // --- Filter Mutations ---
    fun setSearchQuery(query: String) = _filterState.update { it.copy(query = query) }
    fun setMediaTypeFilter(type: MediaType?) = _filterState.update { it.copy(mediaType = type) }
    fun toggleGenreFilter(genre: String) = _filterState.update { state ->
        val next = if (genre in state.selectedGenres) {
            state.selectedGenres - genre
        } else {
            state.selectedGenres + genre
        }
        state.copy(selectedGenres = next)
    }
    fun setMinRating(rating: Float) = _filterState.update { it.copy(minRating = rating) }
    fun setSortOption(option: SortOption) = _filterState.update { it.copy(sortOption = option) }
    fun clearFilters() {
        _filterState.value = FilterState()
    }

    // --- Private Per-User Watchlist / Progress ---
    fun toggleBookmark(item: CatalogItem) {
        if (item.id.isBlank()) return
        val existing = watchlist.value[item.id]
        viewModelScope.launch {
            val result = repository.toggleBookmark(
                userId = currentUserId,
                itemId = item.id,
                episodeLabel = item.seasonInfo,
                currentlyBookmarked = existing?.bookmarked == true,
                hasExistingEntry = existing != null
            )
            result.onSuccess { added ->
                _feedbackEvents.tryEmit(
                    if (added) "Añadido a Mi Lista" else "Eliminado de Mi Lista"
                )
            }.onFailure { err ->
                _feedbackEvents.tryEmit(
                    friendlyFirestoreMessage(err, "No se pudo actualizar Mi Lista.")
                )
            }
        }
    }

    fun recordWatchProgress(item: CatalogItem, progressPercent: Int) {
        if (item.id.isBlank()) return
        val existing = watchlist.value[item.id]
        viewModelScope.launch {
            repository.updateWatchProgress(
                userId = currentUserId,
                itemId = item.id,
                progressPercent = progressPercent,
                episodeLabel = item.seasonInfo,
                hasExistingEntry = existing != null
            )
        }
    }

    // --- Admin-only Operations (also enforced server-side in firestore.rules) ---
    fun saveCatalogItem(item: CatalogItem, onSuccess: () -> Unit = {}) {
        if (!_isAdmin.value) {
            _feedbackEvents.tryEmit("Solo el administrador puede editar el catálogo.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (item.id.isBlank()) {
                repository.createCatalogItem(item).map { }
            } else {
                repository.updateCatalogItem(item)
            }
            _isBusy.value = false
            result.onSuccess {
                _feedbackEvents.tryEmit(
                    if (item.id.isBlank()) "Título creado correctamente" else "Cambios guardados"
                )
                onSuccess()
            }.onFailure { err ->
                _feedbackEvents.tryEmit(
                    friendlyFirestoreMessage(err, "No se pudo guardar el título.")
                )
            }
        }
    }

    fun quickSaveWatchLink(
        itemId: String,
        watchUrl: String,
        watchMode: WatchMode,
        watchLabel: String,
        sourceHost: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!_isAdmin.value) {
            _feedbackEvents.tryEmit("Solo el administrador puede modificar enlaces.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.quickUpdateWatchLink(
                itemId = itemId,
                watchUrl = watchUrl,
                watchMode = watchMode,
                watchLabel = watchLabel,
                sourceHost = sourceHost
            )
            _isBusy.value = false
            result.onSuccess {
                _feedbackEvents.tryEmit("Enlace del botón «Ver» actualizado")
                onSuccess()
            }.onFailure { err ->
                _feedbackEvents.tryEmit(
                    friendlyFirestoreMessage(err, "No se pudo actualizar el enlace.")
                )
            }
        }
    }

    fun toggleVisibility(item: CatalogItem) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val result = repository.toggleVisibility(item)
            result.onSuccess {
                val msg = if (item.visibilityEnum() == VisibilityState.PUBLISHED) {
                    "Movido a borrador (oculto para usuarios)"
                } else {
                    "Publicado para todos los usuarios"
                }
                _feedbackEvents.tryEmit(msg)
            }.onFailure { err ->
                _feedbackEvents.tryEmit(
                    friendlyFirestoreMessage(err, "No se pudo cambiar la visibilidad.")
                )
            }
        }
    }

    fun deleteCatalogItem(itemId: String, onSuccess: () -> Unit = {}) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteCatalogItem(itemId)
            _isBusy.value = false
            result.onSuccess {
                _feedbackEvents.tryEmit("Título eliminado")
                onSuccess()
            }.onFailure { err ->
                _feedbackEvents.tryEmit(
                    friendlyFirestoreMessage(err, "No se pudo eliminar el título.")
                )
            }
        }
    }

    fun seedSampleCatalog() {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.seedSampleCatalog()
            _isBusy.value = false
            result.onSuccess { count ->
                _feedbackEvents.tryEmit(
                    if (count > 0) "Se cargaron $count títulos de ejemplo"
                    else "Los títulos de ejemplo ya existen en el catálogo"
                )
            }.onFailure { err ->
                _feedbackEvents.tryEmit(
                    friendlyFirestoreMessage(err, "No se pudieron cargar los ejemplos.")
                )
            }
        }
    }

    fun saveAppSettings(settings: AppSettings) {
        if (!_isAdmin.value) {
            _feedbackEvents.tryEmit("Solo el administrador puede cambiar la configuración.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveAppSettings(settings)
            _isBusy.value = false
            result.onSuccess {
                _feedbackEvents.tryEmit("Configuración global actualizada")
            }.onFailure { err ->
                _feedbackEvents.tryEmit(
                    friendlyFirestoreMessage(err, "No se pudo guardar la configuración.")
                )
            }
        }
    }

    fun addAdmin(targetUid: String, email: String, onSuccess: () -> Unit = {}) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addAdminRecord(targetUid, email)
            _isBusy.value = false
            result.onSuccess {
                _feedbackEvents.tryEmit("Administrador añadido")
                onSuccess()
            }.onFailure { err ->
                _feedbackEvents.tryEmit(
                    friendlyFirestoreMessage(err, "No se pudo añadir el administrador.")
                )
            }
        }
    }

    fun removeAdmin(targetUid: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.removeAdminRecord(targetUid)
            _isBusy.value = false
            result.onSuccess {
                _feedbackEvents.tryEmit("Permiso de administrador revocado")
            }.onFailure { err ->
                _feedbackEvents.tryEmit(
                    friendlyFirestoreMessage(err, "No se pudo revocar el permiso.")
                )
            }
        }
    }

    // --- Admin-only TMDB Search, Autocomplete & Bulk Import ---

    fun searchTmdb(query: String, typeFilter: MediaType? = null) {
        if (!_isAdmin.value) return
        if (!tmdbService.isConfigured()) {
            _tmdbState.update { it.copy(isConfigured = false, error = TmdbService.MISSING_KEY_MESSAGE) }
            return
        }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _tmdbState.update { it.copy(searchResults = emptyList(), error = null) }
            return
        }
        viewModelScope.launch {
            _tmdbState.update { it.copy(isSearching = true, error = null) }
            val result = tmdbService.search(trimmed, typeFilter)
            result.onSuccess { list ->
                _tmdbState.update {
                    it.copy(
                        isSearching = false,
                        searchResults = list,
                        error = if (list.isEmpty()) "No se encontraron resultados en TMDB para «$trimmed»." else null
                    )
                }
            }.onFailure { err ->
                _tmdbState.update {
                    it.copy(isSearching = false, error = err.message ?: "Error al buscar en TMDB.")
                }
            }
        }
    }

    fun loadTmdbTrending() {
        if (!_isAdmin.value || !tmdbService.isConfigured()) return
        if (_tmdbState.value.trendingResults.isNotEmpty()) return
        viewModelScope.launch {
            _tmdbState.update { it.copy(isSearching = true, error = null) }
            tmdbService.fetchTrending()
                .onSuccess { list ->
                    _tmdbState.update { it.copy(isSearching = false, trendingResults = list) }
                }
                .onFailure { err ->
                    _tmdbState.update { it.copy(isSearching = false, error = err.message) }
                }
        }
    }

    fun resolveTmdbCandidateForEditor(
        candidate: TmdbCandidate,
        onResolved: (CatalogItem) -> Unit
    ) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _tmdbState.update { it.copy(isResolvingDetail = true, error = null) }
            val result = tmdbService.buildCatalogItem(candidate = candidate)
            _tmdbState.update { it.copy(isResolvingDetail = false) }
            result.onSuccess { item ->
                onResolved(item)
                _feedbackEvents.tryEmit("Ficha autocompletada desde TMDB")
            }.onFailure { err ->
                _feedbackEvents.tryEmit(err.message ?: "No se pudieron obtener los detalles.")
            }
        }
    }

    fun importSingleTmdb(
        candidate: TmdbCandidate,
        watchUrl: String,
        watchMode: WatchMode,
        watchLabel: String,
        sourceHost: String,
        section: CatalogSection,
        visibility: VisibilityState,
        featured: Boolean,
        onSuccess: () -> Unit
    ) {
        if (!_isAdmin.value) return
        if (!isValidUrlOrBlank(watchUrl, 2000)) {
            _feedbackEvents.tryEmit("La URL del botón «Ver» debe empezar por https:// o http://.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val built = tmdbService.buildCatalogItem(
                candidate = candidate,
                watchUrl = watchUrl,
                watchMode = watchMode,
                watchLabel = watchLabel,
                sourceHost = sourceHost,
                section = section,
                visibility = visibility
            )
            val item = built.getOrElse { err ->
                _isBusy.value = false
                _feedbackEvents.tryEmit(err.message ?: "No se pudo importar desde TMDB.")
                return@launch
            }.copy(featured = featured)

            val saved = repository.createCatalogItem(item)
            _isBusy.value = false
            saved.onSuccess {
                _feedbackEvents.tryEmit("«${item.title}» importado al catálogo")
                onSuccess()
            }.onFailure { err ->
                _feedbackEvents.tryEmit(
                    friendlyFirestoreMessage(err, "No se pudo guardar el título importado.")
                )
            }
        }
    }

    fun resolveTmdbBatch(
        rawText: String,
        defaultMode: WatchMode,
        defaultHost: String,
        defaultSection: CatalogSection,
        defaultVisibility: VisibilityState
    ) {
        if (!_isAdmin.value) return
        if (!tmdbService.isConfigured()) {
            _tmdbState.update { it.copy(isConfigured = false, error = TmdbService.MISSING_KEY_MESSAGE) }
            return
        }
        val lines = TmdbService.parseBulkLines(rawText)
        if (lines.isEmpty()) {
            _feedbackEvents.tryEmit("Pega al menos un título (opcionalmente seguido de | URL).")
            return
        }
        viewModelScope.launch {
            _tmdbState.update {
                it.copy(
                    isBatchResolving = true,
                    batchProcessed = 0,
                    batchTotal = lines.size,
                    batchRows = emptyList(),
                    error = null
                )
            }
            val builtRows = mutableListOf<TmdbBatchPreviewRow>()
            lines.forEachIndexed { index, line ->
                val urlValid = isValidUrlOrBlank(line.watchUrl, 2000)
                val row = if (!urlValid) {
                    TmdbBatchPreviewRow(
                        rowId = index,
                        inputTitle = line.rawTitle,
                        watchUrl = line.watchUrl,
                        resolvedItem = null,
                        selected = false,
                        error = "Enlace inválido (debe empezar por https:// o http://)"
                    )
                } else {
                    val searchRes = tmdbService.search(line.rawTitle, line.preferredType)
                    val match = searchRes.getOrNull()?.firstOrNull()
                    if (match == null) {
                        TmdbBatchPreviewRow(
                            rowId = index,
                            inputTitle = line.rawTitle,
                            watchUrl = line.watchUrl,
                            resolvedItem = null,
                            selected = false,
                            error = searchRes.exceptionOrNull()?.message ?: "No encontrado en TMDB"
                        )
                    } else {
                        val defaultLabel = if (match.mediaType == MediaType.SERIES) "Ver T1 · E1" else "Ver ahora"
                        val detailRes = tmdbService.buildCatalogItem(
                            candidate = match,
                            watchUrl = line.watchUrl,
                            watchMode = defaultMode,
                            watchLabel = defaultLabel,
                            sourceHost = defaultHost,
                            section = defaultSection,
                            visibility = defaultVisibility
                        )
                        val item = detailRes.getOrNull()
                        TmdbBatchPreviewRow(
                            rowId = index,
                            inputTitle = line.rawTitle,
                            watchUrl = line.watchUrl,
                            resolvedItem = item,
                            selected = item != null,
                            error = detailRes.exceptionOrNull()?.message
                        )
                    }
                }
                builtRows.add(row)
                _tmdbState.update {
                    it.copy(
                        batchProcessed = index + 1,
                        batchRows = builtRows.toList()
                    )
                }
            }
            _tmdbState.update { it.copy(isBatchResolving = false) }
            val okCount = builtRows.count { it.resolvedItem != null }
            _feedbackEvents.tryEmit("TMDB completado: $okCount de ${lines.size} encontrados")
        }
    }

    fun toggleBatchRow(rowId: Int) {
        _tmdbState.update { state ->
            state.copy(
                batchRows = state.batchRows.map { row ->
                    if (row.rowId == rowId && row.resolvedItem != null) {
                        row.copy(selected = !row.selected)
                    } else row
                }
            )
        }
    }

    fun clearBatchPreview() {
        _tmdbState.update {
            it.copy(batchRows = emptyList(), batchProcessed = 0, batchTotal = 0, error = null)
        }
    }

    fun commitTmdbBatch(onSuccess: () -> Unit = {}) {
        if (!_isAdmin.value) return
        val toSave = _tmdbState.value.batchRows
            .filter { it.selected && it.resolvedItem != null }
            .mapNotNull { it.resolvedItem }
        if (toSave.isEmpty()) {
            _feedbackEvents.tryEmit("Selecciona al menos un título válido para importar.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createCatalogItemsBatch(toSave)
            _isBusy.value = false
            result.onSuccess { count ->
                _tmdbState.update { it.copy(batchRows = emptyList(), batchProcessed = 0, batchTotal = 0) }
                _feedbackEvents.tryEmit("¡$count títulos importados a Firestore!")
                onSuccess()
            }.onFailure { err ->
                _feedbackEvents.tryEmit(
                    friendlyFirestoreMessage(err, "Error al guardar el lote en Firestore.")
                )
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "CinePulseVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
