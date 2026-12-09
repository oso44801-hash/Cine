package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val PRIMARY_ADMIN_EMAIL = "sptifi944@gmail.com"
const val APP_CONFIG_DOC_ID = "app_config"

val AVAILABLE_GENRES = listOf(
    "Acción",
    "Aventura",
    "Animación",
    "Ciencia Ficción",
    "Comedia",
    "Crimen",
    "Documental",
    "Drama",
    "Fantasía",
    "Misterio",
    "Suspense",
    "Terror"
)

val HOST_PRESETS = listOf(
    "Cloudflare R2",
    "HLS Stream (.m3u8)",
    "MP4 Directo",
    "Archive.org",
    "YouTube Oculto",
    "Vimeo",
    "Reproductor Externo"
)

enum class MediaType(val wire: String, val label: String) {
    MOVIE("movie", "Película"),
    SERIES("series", "Serie");

    companion object {
        fun fromWire(raw: String?): MediaType =
            entries.firstOrNull { it.wire == raw } ?: MOVIE
    }
}

enum class CatalogSection(val wire: String, val label: String) {
    TRENDING("trending", "Tendencias"),
    NEW_RELEASES("new_releases", "Estrenos"),
    ORIGINALS("originals", "Originales"),
    CATALOG("catalog", "Catálogo general");

    companion object {
        fun fromWire(raw: String?): CatalogSection =
            entries.firstOrNull { it.wire == raw } ?: CATALOG
    }
}

enum class VisibilityState(val wire: String, val label: String) {
    PUBLISHED("published", "Publicado"),
    DRAFT("draft", "Borrador");

    companion object {
        fun fromWire(raw: String?): VisibilityState =
            entries.firstOrNull { it.wire == raw } ?: PUBLISHED
    }
}

enum class WatchMode(val wire: String, val label: String, val description: String) {
    STREAM("stream", "Reproductor nativo", "Reproduce MP4 o HLS (.m3u8) dentro de la app"),
    WEBVIEW("webview", "Embebido (Web)", "Abre enlaces iframe/YouTube/reproductor web en la app"),
    EXTERNAL("external", "Reproductor externo", "Abre el link en navegador, VLC o MX Player");

    companion object {
        fun fromWire(raw: String?): WatchMode =
            entries.firstOrNull { it.wire == raw } ?: EXTERNAL
    }
}

enum class ArtworkKey(val wire: String, val label: String) {
    COSMOS("cosmos", "Puente Estelar"),
    VANGUARD("vanguard", "Metrópolis Nocturna"),
    EMBER("ember", "Ciudad de Cenizas"),
    HORIZON("horizon", "Monolito Eclipse");

    companion object {
        fun fromWire(raw: String?): ArtworkKey =
            entries.firstOrNull { it.wire == raw } ?: COSMOS
    }
}

enum class AccentPreset(val wire: String, val label: String) {
    EMERALD("emerald", "Esmeralda"),
    CRIMSON("crimson", "Carmesí"),
    AMBER("amber", "Ámbar");

    companion object {
        fun fromWire(raw: String?): AccentPreset =
            entries.firstOrNull { it.wire == raw } ?: EMERALD
    }
}

enum class SortOption(val label: String) {
    RECENT("Recientes"),
    RATING("Mejor nota"),
    YEAR("Año"),
    TITLE("A-Z")
}

@Keep
@IgnoreExtraProperties
data class CatalogItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val synopsis: String = "",
    val mediaType: String = MediaType.MOVIE.wire,
    val year: Long = 2025L,
    val duration: String = "",
    val ageRating: String = "PG-13",
    val rating: Double = 8.0,
    val genres: List<String> = emptyList(),
    val section: String = CatalogSection.TRENDING.wire,
    val featured: Boolean = false,
    val topRank: Long = 0L,
    val visibility: String = VisibilityState.PUBLISHED.wire,
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val artworkKey: String = ArtworkKey.COSMOS.wire,
    val watchUrl: String = "",
    val watchMode: String = WatchMode.STREAM.wire,
    val watchLabel: String = "Ver ahora",
    val trailerUrl: String = "",
    val seasonInfo: String = "",
    val sourceHost: String = "",
    val ownerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun mediaTypeEnum(): MediaType = MediaType.fromWire(mediaType)
    fun sectionEnum(): CatalogSection = CatalogSection.fromWire(section)
    fun visibilityEnum(): VisibilityState = VisibilityState.fromWire(visibility)
    fun watchModeEnum(): WatchMode = WatchMode.fromWire(watchMode)
    fun artworkEnum(): ArtworkKey = ArtworkKey.fromWire(artworkKey)
    fun hasValidWatchLink(): Boolean = isSafeHttpUrl(watchUrl)
    fun hasValidTrailerLink(): Boolean = isSafeHttpUrl(trailerUrl)

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "title" to title.trim().take(120),
        "synopsis" to synopsis.trim().take(1200),
        "mediaType" to MediaType.fromWire(mediaType).wire,
        "year" to year.coerceIn(1900L, 2100L),
        "duration" to duration.trim().take(40),
        "ageRating" to ageRating.trim().take(16),
        "rating" to rating.coerceIn(0.0, 10.0),
        "genres" to genres.map { it.trim().take(32) }.filter { it.isNotEmpty() }.distinct().take(6),
        "section" to CatalogSection.fromWire(section).wire,
        "featured" to featured,
        "topRank" to topRank.coerceIn(0L, 10L),
        "visibility" to VisibilityState.fromWire(visibility).wire,
        "posterUrl" to posterUrl.trim().take(1000),
        "backdropUrl" to backdropUrl.trim().take(1000),
        "artworkKey" to ArtworkKey.fromWire(artworkKey).wire,
        "watchUrl" to watchUrl.trim().take(2000),
        "watchMode" to WatchMode.fromWire(watchMode).wire,
        "watchLabel" to watchLabel.trim().ifBlank { "Ver ahora" }.take(40),
        "trailerUrl" to trailerUrl.trim().take(2000),
        "seasonInfo" to seasonInfo.trim().take(60),
        "sourceHost" to sourceHost.trim().take(60),
        "ownerId" to ownerUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "title" to title.trim().take(120),
        "synopsis" to synopsis.trim().take(1200),
        "mediaType" to MediaType.fromWire(mediaType).wire,
        "year" to year.coerceIn(1900L, 2100L),
        "duration" to duration.trim().take(40),
        "ageRating" to ageRating.trim().take(16),
        "rating" to rating.coerceIn(0.0, 10.0),
        "genres" to genres.map { it.trim().take(32) }.filter { it.isNotEmpty() }.distinct().take(6),
        "section" to CatalogSection.fromWire(section).wire,
        "featured" to featured,
        "topRank" to topRank.coerceIn(0L, 10L),
        "visibility" to VisibilityState.fromWire(visibility).wire,
        "posterUrl" to posterUrl.trim().take(1000),
        "backdropUrl" to backdropUrl.trim().take(1000),
        "artworkKey" to ArtworkKey.fromWire(artworkKey).wire,
        "watchUrl" to watchUrl.trim().take(2000),
        "watchMode" to WatchMode.fromWire(watchMode).wire,
        "watchLabel" to watchLabel.trim().ifBlank { "Ver ahora" }.take(40),
        "trailerUrl" to trailerUrl.trim().take(2000),
        "seasonInfo" to seasonInfo.trim().take(60),
        "sourceHost" to sourceHost.trim().take(60),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = APP_CONFIG_DOC_ID,
    val appTitle: String = "CINEPULSE",
    val heroSubtitle: String = "Catálogo curado en alta definición",
    val announcementBanner: String = "",
    val accentTheme: String = AccentPreset.EMERALD.wire,
    val defaultWatchMode: String = WatchMode.STREAM.wire,
    val showTopTen: Boolean = true,
    val showContinueWatching: Boolean = true,
    val showOriginals: Boolean = true,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Estamos actualizando los enlaces de streaming. Vuelve en unos minutos.",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun accentPresetEnum(): AccentPreset = AccentPreset.fromWire(accentTheme)
    fun defaultWatchModeEnum(): WatchMode = WatchMode.fromWire(defaultWatchMode)

    fun toCreateMap(adminUid: String): Map<String, Any> = mapOf(
        "appTitle" to appTitle.trim().ifBlank { "CINEPULSE" }.take(40),
        "heroSubtitle" to heroSubtitle.trim().take(160),
        "announcementBanner" to announcementBanner.trim().take(200),
        "accentTheme" to AccentPreset.fromWire(accentTheme).wire,
        "defaultWatchMode" to WatchMode.fromWire(defaultWatchMode).wire,
        "showTopTen" to showTopTen,
        "showContinueWatching" to showContinueWatching,
        "showOriginals" to showOriginals,
        "maintenanceMode" to maintenanceMode,
        "maintenanceMessage" to maintenanceMessage.trim().take(240),
        "updatedBy" to adminUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(adminUid: String): Map<String, Any> = mapOf(
        "appTitle" to appTitle.trim().ifBlank { "CINEPULSE" }.take(40),
        "heroSubtitle" to heroSubtitle.trim().take(160),
        "announcementBanner" to announcementBanner.trim().take(200),
        "accentTheme" to AccentPreset.fromWire(accentTheme).wire,
        "defaultWatchMode" to WatchMode.fromWire(defaultWatchMode).wire,
        "showTopTen" to showTopTen,
        "showContinueWatching" to showContinueWatching,
        "showOriginals" to showOriginals,
        "maintenanceMode" to maintenanceMode,
        "maintenanceMessage" to maintenanceMessage.trim().take(240),
        "updatedBy" to adminUid,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class WatchlistEntry(
    @DocumentId val id: String = "",
    val catalogItemId: String = "",
    val bookmarked: Boolean = false,
    val progressPercent: Long = 0L,
    val episodeLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val email: String = "",
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun isSafeHttpUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return false
    return trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("http://", ignoreCase = true)
}

fun isValidUrlOrBlank(raw: String, maxLen: Int): Boolean {
    val trimmed = raw.trim()
    if (trimmed.length > maxLen) return false
    return trimmed.isEmpty() || isSafeHttpUrl(trimmed)
}

/**
 * Curated sample catalog using open public streaming test assets (Blender Foundation / Mux HLS)
 * that the Administrator can optionally seed into Firestore with one tap to preview the layout
 * and replace with their own streaming links.
 */
object SampleCatalogSeed {
    fun buildItems(): List<Pair<String, CatalogItem>> = listOf(
        "despertar_cosmico" to CatalogItem(
            title = "Despertar Cósmico",
            synopsis = "Cuando una señal ancestral despierta en la órbita de un planeta anillado, la tripulación de la fragata Orión afronta el mayor dilema en la historia de la humanidad.",
            mediaType = MediaType.MOVIE.wire,
            year = 2026L,
            duration = "2h 14m",
            ageRating = "+13",
            rating = 8.9,
            genres = listOf("Ciencia Ficción", "Acción", "Aventura"),
            section = CatalogSection.TRENDING.wire,
            featured = true,
            topRank = 1L,
            visibility = VisibilityState.PUBLISHED.wire,
            artworkKey = ArtworkKey.COSMOS.wire,
            watchUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            watchMode = WatchMode.STREAM.wire,
            watchLabel = "Ver ahora",
            sourceHost = "HLS Stream (.m3u8)"
        ),
        "la_vanguardia" to CatalogItem(
            title = "La Vanguardia",
            synopsis = "Una crisis global amenaza con apagar las comunicaciones de toda Europa. Una unidad táctica encubierta dispone de doce horas bajo la lluvia para frenar el colapso.",
            mediaType = MediaType.SERIES.wire,
            year = 2025L,
            duration = "2 Temporadas",
            ageRating = "+16",
            rating = 8.7,
            genres = listOf("Acción", "Suspense", "Drama"),
            section = CatalogSection.TRENDING.wire,
            featured = true,
            topRank = 2L,
            visibility = VisibilityState.PUBLISHED.wire,
            artworkKey = ArtworkKey.VANGUARD.wire,
            watchUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            watchMode = WatchMode.STREAM.wire,
            watchLabel = "Ver T2 · E1",
            seasonInfo = "T2 · E1",
            sourceHost = "MP4 Directo"
        ),
        "ciudad_cenizas" to CatalogItem(
            title = "Ciudad de Cenizas",
            synopsis = "Un mensajero solitario cruza las fortalezas volcánicas de Obsidia cargando el último mapa capaz de salvar a los pueblos del valle.",
            mediaType = MediaType.MOVIE.wire,
            year = 2026L,
            duration = "2h 06m",
            ageRating = "+13",
            rating = 8.5,
            genres = listOf("Fantasía", "Aventura", "Drama"),
            section = CatalogSection.NEW_RELEASES.wire,
            featured = true,
            topRank = 3L,
            visibility = VisibilityState.PUBLISHED.wire,
            artworkKey = ArtworkKey.EMBER.wire,
            watchUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
            watchMode = WatchMode.STREAM.wire,
            watchLabel = "Ver ahora",
            sourceHost = "MP4 Directo"
        ),
        "mas_alla_horizonte" to CatalogItem(
            title = "Más Allá del Horizonte",
            synopsis = "Bajo un eclipse permanente, un monolito emerge en mitad del océano norte. Una oceanógrafa descubre que sus frecuencias responden al pensamiento humano.",
            mediaType = MediaType.SERIES.wire,
            year = 2026L,
            duration = "1 Temporada",
            ageRating = "+13",
            rating = 9.1,
            genres = listOf("Ciencia Ficción", "Misterio", "Suspense"),
            section = CatalogSection.ORIGINALS.wire,
            featured = false,
            topRank = 4L,
            visibility = VisibilityState.PUBLISHED.wire,
            artworkKey = ArtworkKey.HORIZON.wire,
            watchUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            watchMode = WatchMode.STREAM.wire,
            watchLabel = "Ver T1 · E1",
            seasonInfo = "T1 · E1",
            sourceHost = "HLS Stream (.m3u8)"
        ),
        "ecos_del_tiempo" to CatalogItem(
            title = "Ecos del Tiempo",
            synopsis = "Dos físicos cuánticos abren una ventana temporal de siete minutos que les permite escuchar transmisiones del futuro, alterando sus propias vidas.",
            mediaType = MediaType.SERIES.wire,
            year = 2024L,
            duration = "3 Temporadas",
            ageRating = "+13",
            rating = 8.3,
            genres = listOf("Ciencia Ficción", "Drama"),
            section = CatalogSection.TRENDING.wire,
            featured = false,
            topRank = 5L,
            visibility = VisibilityState.PUBLISHED.wire,
            artworkKey = ArtworkKey.COSMOS.wire,
            watchUrl = "",
            watchMode = WatchMode.EXTERNAL.wire,
            watchLabel = "Ver episodio",
            seasonInfo = "T3 · E4",
            sourceHost = "Pendiente de enlace"
        ),
        "codigo_sombra" to CatalogItem(
            title = "Código Sombra",
            synopsis = "En la madrugada de la capital, una analista de ciberseguridad intercepta un archivo cifrado que apunta directamente a la cúpula de su agencia.",
            mediaType = MediaType.MOVIE.wire,
            year = 2025L,
            duration = "1h 52m",
            ageRating = "+16",
            rating = 7.9,
            genres = listOf("Crimen", "Suspense", "Acción"),
            section = CatalogSection.NEW_RELEASES.wire,
            featured = false,
            topRank = 6L,
            visibility = VisibilityState.PUBLISHED.wire,
            artworkKey = ArtworkKey.VANGUARD.wire,
            watchUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            watchMode = WatchMode.STREAM.wire,
            watchLabel = "Ver ahora",
            sourceHost = "MP4 Directo"
        ),
        "cronicas_de_brasa" to CatalogItem(
            title = "Crónicas de Brasa",
            synopsis = "Documental cinematográfico sobre expediciones volcánicas extremas y la vida secreta que florece junto a la lava.",
            mediaType = MediaType.MOVIE.wire,
            year = 2025L,
            duration = "1h 28m",
            ageRating = "TP",
            rating = 8.4,
            genres = listOf("Documental", "Aventura"),
            section = CatalogSection.ORIGINALS.wire,
            featured = false,
            topRank = 0L,
            visibility = VisibilityState.PUBLISHED.wire,
            artworkKey = ArtworkKey.EMBER.wire,
            watchUrl = "",
            watchMode = WatchMode.EXTERNAL.wire,
            watchLabel = "Ver documental",
            sourceHost = "Cloudflare R2"
        ),
        "aurora_abismal" to CatalogItem(
            title = "Aurora Abismal",
            synopsis = "Borrador exclusivo visible solo para el administrador antes de publicar el enlace definitivo.",
            mediaType = MediaType.MOVIE.wire,
            year = 2026L,
            duration = "2h 01m",
            ageRating = "+16",
            rating = 8.2,
            genres = listOf("Misterio", "Terror"),
            section = CatalogSection.NEW_RELEASES.wire,
            featured = false,
            topRank = 0L,
            visibility = VisibilityState.DRAFT.wire,
            artworkKey = ArtworkKey.HORIZON.wire,
            watchUrl = "",
            watchMode = WatchMode.STREAM.wire,
            watchLabel = "Ver ahora",
            sourceHost = "Pendiente de enlace"
        )
    )
}
