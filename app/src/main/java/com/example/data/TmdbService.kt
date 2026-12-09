package com.example.data

import android.util.Log
import androidx.annotation.Keep
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private const val TMDB_BASE_URL = "https://api.themoviedb.org/3/"
private const val TMDB_POSTER_BASE = "https://image.tmdb.org/t/p/w500"
private const val TMDB_BACKDROP_BASE = "https://image.tmdb.org/t/p/w1280"
private const val TMDB_PLACEHOLDER = "MY_TMDB_API_KEY"
private const val TMDB_TAG = "TmdbService"

@Keep
data class TmdbSearchResponse(
    val results: List<TmdbSearchDto> = emptyList()
)

@Keep
data class TmdbSearchDto(
    val id: Int = 0,
    @Json(name = "media_type") val mediaType: String? = null,
    val title: String? = null,
    val name: String? = null,
    val overview: String? = null,
    @Json(name = "release_date") val releaseDate: String? = null,
    @Json(name = "first_air_date") val firstAirDate: String? = null,
    @Json(name = "vote_average") val voteAverage: Double? = null,
    @Json(name = "poster_path") val posterPath: String? = null,
    @Json(name = "backdrop_path") val backdropPath: String? = null,
    @Json(name = "genre_ids") val genreIds: List<Int>? = null,
    val adult: Boolean? = null
)

@Keep
data class TmdbGenreDto(
    val id: Int = 0,
    val name: String = ""
)

@Keep
data class TmdbVideoDto(
    val key: String = "",
    val site: String = "",
    val type: String = ""
)

@Keep
data class TmdbVideosWrapper(
    val results: List<TmdbVideoDto> = emptyList()
)

@Keep
data class TmdbMovieDetailDto(
    val id: Int = 0,
    val title: String? = null,
    val overview: String? = null,
    val runtime: Int? = null,
    @Json(name = "release_date") val releaseDate: String? = null,
    @Json(name = "vote_average") val voteAverage: Double? = null,
    @Json(name = "poster_path") val posterPath: String? = null,
    @Json(name = "backdrop_path") val backdropPath: String? = null,
    val genres: List<TmdbGenreDto>? = null,
    val adult: Boolean? = null,
    val videos: TmdbVideosWrapper? = null
)

@Keep
data class TmdbTvDetailDto(
    val id: Int = 0,
    val name: String? = null,
    val overview: String? = null,
    @Json(name = "number_of_seasons") val numberOfSeasons: Int? = null,
    @Json(name = "first_air_date") val firstAirDate: String? = null,
    @Json(name = "vote_average") val voteAverage: Double? = null,
    @Json(name = "poster_path") val posterPath: String? = null,
    @Json(name = "backdrop_path") val backdropPath: String? = null,
    val genres: List<TmdbGenreDto>? = null,
    val adult: Boolean? = null,
    val videos: TmdbVideosWrapper? = null
)

private interface TmdbApi {
    @GET("search/multi")
    suspend fun searchMulti(
        @Query("query") query: String,
        @Query("language") language: String = "es-ES",
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("page") page: Int = 1
    ): TmdbSearchResponse

    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("language") language: String = "es-ES",
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("page") page: Int = 1
    ): TmdbSearchResponse

    @GET("search/tv")
    suspend fun searchTv(
        @Query("query") query: String,
        @Query("language") language: String = "es-ES",
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("page") page: Int = 1
    ): TmdbSearchResponse

    @GET("movie/{id}")
    suspend fun getMovieDetail(
        @Path("id") id: Int,
        @Query("language") language: String = "es-ES",
        @Query("append_to_response") append: String = "videos"
    ): TmdbMovieDetailDto

    @GET("tv/{id}")
    suspend fun getTvDetail(
        @Path("id") id: Int,
        @Query("language") language: String = "es-ES",
        @Query("append_to_response") append: String = "videos"
    ): TmdbTvDetailDto

    @GET("trending/all/week")
    suspend fun getTrendingWeek(
        @Query("language") language: String = "es-ES"
    ): TmdbSearchResponse
}

/**
 * Normalized search candidate returned by TMDB ready to preview or enrich into a CatalogItem.
 */
data class TmdbCandidate(
    val tmdbId: Int,
    val title: String,
    val synopsis: String,
    val mediaType: MediaType,
    val year: Long,
    val rating: Double,
    val genres: List<String>,
    val posterUrl: String,
    val backdropUrl: String,
    val ageRating: String
)

data class BatchLineInput(
    val rawTitle: String,
    val watchUrl: String,
    val preferredType: MediaType? = null
)

data class TmdbBatchPreviewRow(
    val rowId: Int,
    val inputTitle: String,
    val watchUrl: String,
    val resolvedItem: CatalogItem?,
    val selected: Boolean,
    val error: String? = null
)

class TmdbService(
    private val apiKey: String = BuildConfig.TMDB_API_KEY.trim()
) {
    fun isConfigured(): Boolean =
        apiKey.isNotBlank() && apiKey != TMDB_PLACEHOLDER

    private val api: TmdbApi by lazy {
        val isBearerToken = apiKey.startsWith("eyJ")
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val updated = if (isBearerToken) {
                    original.newBuilder()
                        .header("Authorization", "Bearer $apiKey")
                        .header("Accept", "application/json")
                        .build()
                } else {
                    val newUrl = original.url.newBuilder()
                        .addQueryParameter("api_key", apiKey)
                        .build()
                    original.newBuilder()
                        .url(newUrl)
                        .header("Accept", "application/json")
                        .build()
                }
                chain.proceed(updated)
            }
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        Retrofit.Builder()
            .baseUrl(TMDB_BASE_URL)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TmdbApi::class.java)
    }

    suspend fun search(query: String, typeFilter: MediaType? = null): Result<List<TmdbCandidate>> {
        if (!isConfigured()) {
            return Result.failure(IllegalStateException(MISSING_KEY_MESSAGE))
        }
        val clean = query.trim()
        if (clean.isEmpty()) return Result.success(emptyList())

        return withContext(Dispatchers.IO) {
            try {
                val response = when (typeFilter) {
                    MediaType.MOVIE -> api.searchMovies(clean)
                    MediaType.SERIES -> api.searchTv(clean)
                    null -> api.searchMulti(clean)
                }
                val candidates = response.results.mapNotNull { dto ->
                    dto.toCandidate(typeFilter)
                }
                Result.success(candidates)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TMDB_TAG, "TMDB search failed", e)
                Result.failure(Exception(mapTmdbError(e)))
            }
        }
    }

    suspend fun fetchTrending(): Result<List<TmdbCandidate>> {
        if (!isConfigured()) {
            return Result.failure(IllegalStateException(MISSING_KEY_MESSAGE))
        }
        return withContext(Dispatchers.IO) {
            try {
                val response = api.getTrendingWeek()
                Result.success(response.results.mapNotNull { it.toCandidate(null) }.take(12))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TMDB_TAG, "TMDB trending failed", e)
                Result.failure(Exception(mapTmdbError(e)))
            }
        }
    }

    /**
     * Fetches full details (runtime / seasons, Spanish genres, official YouTube trailer)
     * and converts a TMDB candidate into a Firestore-ready CatalogItem.
     */
    suspend fun buildCatalogItem(
        candidate: TmdbCandidate,
        watchUrl: String = "",
        watchMode: WatchMode = WatchMode.STREAM,
        watchLabel: String = "Ver ahora",
        sourceHost: String = "",
        section: CatalogSection = CatalogSection.CATALOG,
        visibility: VisibilityState = VisibilityState.PUBLISHED
    ): Result<CatalogItem> {
        if (!isConfigured()) {
            return Result.failure(IllegalStateException(MISSING_KEY_MESSAGE))
        }
        return withContext(Dispatchers.IO) {
            try {
                val item = when (candidate.mediaType) {
                    MediaType.MOVIE -> {
                        val d = api.getMovieDetail(candidate.tmdbId)
                        val genres = mapGenres(d.genres?.map { it.name }.orEmpty())
                            .ifEmpty { candidate.genres }
                        val duration = formatRuntime(d.runtime)
                        val trailer = pickYoutubeTrailer(d.videos?.results)
                        CatalogItem(
                            title = (d.title?.takeIf { it.isNotBlank() } ?: candidate.title).take(120),
                            synopsis = (d.overview?.takeIf { it.isNotBlank() } ?: candidate.synopsis).take(1200),
                            mediaType = MediaType.MOVIE.wire,
                            year = parseYear(d.releaseDate) ?: candidate.year,
                            duration = duration,
                            ageRating = if (d.adult == true) "+18" else candidate.ageRating,
                            rating = roundRating(d.voteAverage ?: candidate.rating),
                            genres = genres.take(6),
                            section = section.wire,
                            featured = false,
                            topRank = 0L,
                            visibility = visibility.wire,
                            posterUrl = d.posterPath?.let { "$TMDB_POSTER_BASE$it" } ?: candidate.posterUrl,
                            backdropUrl = d.backdropPath?.let { "$TMDB_BACKDROP_BASE$it" } ?: candidate.backdropUrl,
                            artworkKey = ArtworkKey.COSMOS.wire,
                            watchUrl = watchUrl.trim().take(2000),
                            watchMode = watchMode.wire,
                            watchLabel = watchLabel.trim().ifBlank { "Ver ahora" }.take(40),
                            trailerUrl = trailer,
                            seasonInfo = "",
                            sourceHost = sourceHost.trim().take(60)
                        )
                    }

                    MediaType.SERIES -> {
                        val d = api.getTvDetail(candidate.tmdbId)
                        val genres = mapGenres(d.genres?.map { it.name }.orEmpty())
                            .ifEmpty { candidate.genres }
                        val seasons = d.numberOfSeasons ?: 0
                        val duration = when {
                            seasons == 1 -> "1 Temporada"
                            seasons > 1 -> "$seasons Temporadas"
                            else -> ""
                        }
                        val trailer = pickYoutubeTrailer(d.videos?.results)
                        CatalogItem(
                            title = (d.name?.takeIf { it.isNotBlank() } ?: candidate.title).take(120),
                            synopsis = (d.overview?.takeIf { it.isNotBlank() } ?: candidate.synopsis).take(1200),
                            mediaType = MediaType.SERIES.wire,
                            year = parseYear(d.firstAirDate) ?: candidate.year,
                            duration = duration,
                            ageRating = if (d.adult == true) "+18" else candidate.ageRating,
                            rating = roundRating(d.voteAverage ?: candidate.rating),
                            genres = genres.take(6),
                            section = section.wire,
                            featured = false,
                            topRank = 0L,
                            visibility = visibility.wire,
                            posterUrl = d.posterPath?.let { "$TMDB_POSTER_BASE$it" } ?: candidate.posterUrl,
                            backdropUrl = d.backdropPath?.let { "$TMDB_BACKDROP_BASE$it" } ?: candidate.backdropUrl,
                            artworkKey = ArtworkKey.VANGUARD.wire,
                            watchUrl = watchUrl.trim().take(2000),
                            watchMode = watchMode.wire,
                            watchLabel = watchLabel.trim().ifBlank { "Ver T1 · E1" }.take(40),
                            trailerUrl = trailer,
                            seasonInfo = if (seasons > 0) "T1 · E1" else "",
                            sourceHost = sourceHost.trim().take(60)
                        )
                    }
                }
                Result.success(item)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TMDB_TAG, "TMDB detail fetch failed, falling back to search metadata", e)
                // Fall back to search candidate metadata so import still works
                Result.success(
                    CatalogItem(
                        title = candidate.title.take(120),
                        synopsis = candidate.synopsis.take(1200),
                        mediaType = candidate.mediaType.wire,
                        year = candidate.year,
                        duration = "",
                        ageRating = candidate.ageRating,
                        rating = candidate.rating,
                        genres = candidate.genres.take(6),
                        section = section.wire,
                        visibility = visibility.wire,
                        posterUrl = candidate.posterUrl,
                        backdropUrl = candidate.backdropUrl,
                        artworkKey = ArtworkKey.COSMOS.wire,
                        watchUrl = watchUrl.trim().take(2000),
                        watchMode = watchMode.wire,
                        watchLabel = watchLabel.trim().ifBlank { "Ver ahora" }.take(40),
                        sourceHost = sourceHost.trim().take(60)
                    )
                )
            }
        }
    }

    private fun TmdbSearchDto.toCandidate(forcedType: MediaType?): TmdbCandidate? {
        val resolvedType = forcedType ?: when (mediaType) {
            "movie" -> MediaType.MOVIE
            "tv" -> MediaType.SERIES
            else -> return null
        }
        val resolvedTitle = (if (resolvedType == MediaType.MOVIE) title else name)?.trim().orEmpty()
        if (resolvedTitle.isEmpty()) return null
        val dateStr = if (resolvedType == MediaType.MOVIE) releaseDate else firstAirDate
        return TmdbCandidate(
            tmdbId = id,
            title = resolvedTitle,
            synopsis = overview?.trim().orEmpty(),
            mediaType = resolvedType,
            year = parseYear(dateStr) ?: 2025L,
            rating = roundRating(voteAverage ?: 0.0),
            genres = mapGenreIds(genreIds.orEmpty()),
            posterUrl = posterPath?.let { "$TMDB_POSTER_BASE$it" }.orEmpty(),
            backdropUrl = backdropPath?.let { "$TMDB_BACKDROP_BASE$it" }.orEmpty(),
            ageRating = if (adult == true) "+18" else "+13"
        )
    }

    private fun mapTmdbError(e: Exception): String = when {
        e is HttpException && e.code() == 401 ->
            "Clave TMDB inválida (401). Verifica TMDB_API_KEY en el panel Secrets de AI Studio."
        e is HttpException && e.code() == 429 ->
            "Límite temporal de peticiones de TMDB alcanzado. Espera unos segundos y reintenta."
        else -> "No se pudo conectar con TMDB: ${e.localizedMessage ?: "error de red"}"
    }

    companion object {
        const val MISSING_KEY_MESSAGE =
            "Configura TMDB_API_KEY en el panel Secrets de AI Studio para activar el autocompletado de TMDB."

        /**
         * Parses bulk lines written by the admin:
         *  - "Dune: Parte Dos | https://cdn.r2.dev/dune2.m3u8"
         *  - "The Bear ; https://cdn.r2.dev/bear.mp4"
         *  - "Oppenheimer, https://..."
         *  - "Interstellar" (title only, link can be added later)
         *  - Optional prefix "[serie]" or "[pelicula]" to disambiguate
         */
        fun parseBulkLines(rawText: String): List<BatchLineInput> {
            return rawText.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .take(80)
                .mapNotNull { line ->
                    val sepIndex = listOf("|", ";", "\t").firstNotNullOfOrNull { sep ->
                        line.indexOf(sep).takeIf { it > 0 }
                    } ?: run {
                        val httpIdx = line.indexOf(",http", ignoreCase = true)
                            .takeIf { it > 0 }
                            ?: line.indexOf(", http", ignoreCase = true).takeIf { it > 0 }
                        httpIdx
                    }

                    val rawLeft: String
                    val url: String
                    if (sepIndex != null) {
                        rawLeft = line.substring(0, sepIndex).trim()
                        url = line.substring(sepIndex + 1).trim()
                    } else {
                        rawLeft = line
                        url = ""
                    }

                    val (type, cleanTitle) = when {
                        rawLeft.startsWith("[serie]", ignoreCase = true) ->
                            MediaType.SERIES to rawLeft.drop(7).trim()
                        rawLeft.startsWith("[tv]", ignoreCase = true) ->
                            MediaType.SERIES to rawLeft.drop(4).trim()
                        rawLeft.startsWith("[pelicula]", ignoreCase = true) ->
                            MediaType.MOVIE to rawLeft.drop(10).trim()
                        rawLeft.startsWith("[cine]", ignoreCase = true) ->
                            MediaType.MOVIE to rawLeft.drop(6).trim()
                        else -> null to rawLeft
                    }
                    if (cleanTitle.isEmpty()) null
                    else BatchLineInput(rawTitle = cleanTitle, watchUrl = url, preferredType = type)
                }
                .toList()
        }

        private fun parseYear(date: String?): Long? =
            date?.take(4)?.toLongOrNull()?.coerceIn(1900L, 2100L)

        private fun roundRating(raw: Double): Double =
            ((raw.coerceIn(0.0, 10.0) * 10.0).roundToInt() / 10.0)

        private fun formatRuntime(minutes: Int?): String {
            if (minutes == null || minutes <= 0) return ""
            val h = minutes / 60
            val m = minutes % 60
            return when {
                h > 0 && m > 0 -> "${h}h ${m}m"
                h > 0 -> "${h}h"
                else -> "${m}m"
            }
        }

        private fun pickYoutubeTrailer(videos: List<TmdbVideoDto>?): String {
            val match = videos.orEmpty().firstOrNull {
                it.site.equals("YouTube", ignoreCase = true) &&
                    it.type.equals("Trailer", ignoreCase = true) &&
                    it.key.isNotBlank()
            } ?: videos.orEmpty().firstOrNull {
                it.site.equals("YouTube", ignoreCase = true) && it.key.isNotBlank()
            }
            return match?.let { "https://www.youtube.com/watch?v=${it.key}" }.orEmpty()
        }

        private fun mapGenreIds(ids: List<Int>): List<String> = ids.mapNotNull { id ->
            when (id) {
                28, 10759 -> "Acción"
                12 -> "Aventura"
                16 -> "Animación"
                878, 10765 -> "Ciencia Ficción"
                35 -> "Comedia"
                80 -> "Crimen"
                99 -> "Documental"
                18, 10766 -> "Drama"
                14 -> "Fantasía"
                9648 -> "Misterio"
                53 -> "Suspense"
                27 -> "Terror"
                else -> null
            }
        }.distinct().take(6)

        private fun mapGenres(names: List<String>): List<String> = names.mapNotNull { raw ->
            val lower = raw.lowercase()
            when {
                "acción" in lower || "action" in lower -> "Acción"
                "aventura" in lower || "adventure" in lower -> "Aventura"
                "animación" in lower || "animation" in lower -> "Animación"
                "ciencia ficción" in lower || "sci-fi" in lower -> "Ciencia Ficción"
                "comedia" in lower || "comedy" in lower -> "Comedia"
                "crimen" in lower || "crime" in lower -> "Crimen"
                "documental" in lower || "documentary" in lower -> "Documental"
                "drama" in lower -> "Drama"
                "fantasía" in lower || "fantasy" in lower -> "Fantasía"
                "misterio" in lower || "mystery" in lower -> "Misterio"
                "suspense" in lower || "thriller" in lower -> "Suspense"
                "terror" in lower || "horror" in lower -> "Terror"
                else -> raw.trim().take(32).takeIf { it.isNotEmpty() }
            }
        }.distinct().take(6)
    }
}
