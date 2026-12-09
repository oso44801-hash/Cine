package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

class CatalogRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Debes iniciar sesión con Google para acceder al catálogo." }
        return uid
    }

    fun isPrimaryAdminSession(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    suspend fun verifyIsAdmin(userId: String): Boolean {
        if (isPrimaryAdminSession()) return true
        if (userId.isBlank() || !VALID_ID_REGEX.matches(userId)) return false
        return try {
            val snap = db.collection("admins").document(userId).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$userId")
            false
        }
    }

    /**
     * Real-time catalog stream strictly aligned with firestore.rules:
     * - Regular users query ONLY whereEqualTo("visibility", "published").
     * - Primary verified admin receives both published & draft titles.
     */
    fun observeCatalog(includeDrafts: Boolean, sessionUid: String): Flow<List<CatalogItem>> = flow {
        val uid = requireUserId()
        check(uid == sessionUid) { "Sesión cambiada." }
        val query = if (includeDrafts && isPrimaryAdminSession()) {
            db.collection("catalog")
        } else {
            db.collection("catalog").whereEqualTo("visibility", VisibilityState.PUBLISHED.wire)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CatalogItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, "catalog", uid)
                    throw error
                }
        )
    }

    fun observeAppSettings(sessionUid: String): Flow<AppSettings> = flow {
        val uid = requireUserId()
        check(uid == sessionUid) { "Sesión cambiada." }
        val path = "settings/$APP_CONFIG_DOC_ID"
        emitAll(
            db.collection("settings").document(APP_CONFIG_DOC_ID)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            AppSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: AppSettings()
                    } else {
                        AppSettings()
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeWatchlist(userId: String): Flow<Map<String, WatchlistEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "No se permite leer la lista de otro usuario." }
        val path = "users/$userId/watchlist"
        emitAll(
            db.collection("users").document(userId).collection("watchlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchlistEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { it.id.ifBlank { it.catalogItemId } }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAdminRecords(sessionUid: String): Flow<List<AdminRecord>> = flow {
        val uid = requireUserId()
        check(uid == sessionUid) { "Sesión cambiada." }
        if (!isPrimaryAdminSession()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdminRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, "admins", uid)
                    throw error
                }
        )
    }

    // --- Admin-only Catalog Mutations ---

    private fun validateCatalogInput(item: CatalogItem) {
        val title = item.title.trim()
        require(title.isNotEmpty() && title.length <= 120) {
            "El título debe tener entre 1 y 120 caracteres."
        }
        require(item.synopsis.trim().length <= 1200) {
            "La sinopsis no puede superar 1200 caracteres."
        }
        require(item.year in 1900L..2100L) {
            "El año debe estar entre 1900 y 2100."
        }
        require(item.rating in 0.0..10.0) {
            "La valoración debe estar entre 0.0 y 10.0."
        }
        require(item.topRank in 0L..10L) {
            "El puesto Top 10 debe estar entre 0 y 10."
        }
        require(isValidUrlOrBlank(item.watchUrl, 2000)) {
            "El link de «Ver» debe empezar por https:// o http:// (máx. 2000 caracteres)."
        }
        require(isValidUrlOrBlank(item.trailerUrl, 2000)) {
            "El link del tráiler debe empezar por https:// o http://."
        }
        require(isValidUrlOrBlank(item.posterUrl, 1000)) {
            "La URL del póster debe empezar por https:// o http://."
        }
        require(isValidUrlOrBlank(item.backdropUrl, 1000)) {
            "La URL del fondo debe empezar por https:// o http://."
        }
    }

    suspend fun createCatalogItem(item: CatalogItem): Result<String> {
        var path = "catalog"
        return try {
            val uid = requireUserId()
            validateCatalogInput(item)
            val docRef = db.collection("catalog").document()
            path = docRef.path
            docRef.set(item.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createCatalogItemsBatch(items: List<CatalogItem>): Result<Int> {
        if (items.isEmpty()) return Result.success(0)
        return try {
            val uid = requireUserId()
            items.forEach { validateCatalogInput(it) }
            var saved = 0
            items.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { item ->
                    val ref = db.collection("catalog").document()
                    batch.set(ref, item.toCreateMap(uid))
                }
                batch.commit().await()
                saved += chunk.size
            }
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "catalog")
            Result.failure(e)
        }
    }

    suspend fun updateCatalogItem(item: CatalogItem): Result<Unit> {
        val path = "catalog/${item.id}"
        return try {
            requireUserId()
            require(item.id.isNotBlank() && VALID_ID_REGEX.matches(item.id)) {
                "ID de título inválido."
            }
            validateCatalogInput(item)
            db.collection("catalog").document(item.id)
                .update(item.toUpdateMap())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun quickUpdateWatchLink(
        itemId: String,
        watchUrl: String,
        watchMode: WatchMode,
        watchLabel: String,
        sourceHost: String
    ): Result<Unit> {
        val path = "catalog/$itemId"
        return try {
            requireUserId()
            require(itemId.isNotBlank() && VALID_ID_REGEX.matches(itemId)) { "ID inválido." }
            require(isValidUrlOrBlank(watchUrl, 2000)) {
                "El enlace debe empezar por https:// o http:// (máx. 2000 caracteres)."
            }
            val cleanLabel = watchLabel.trim().ifBlank { "Ver ahora" }.take(40)
            db.collection("catalog").document(itemId).update(
                mapOf(
                    "watchUrl" to watchUrl.trim().take(2000),
                    "watchMode" to watchMode.wire,
                    "watchLabel" to cleanLabel,
                    "sourceHost" to sourceHost.trim().take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleVisibility(item: CatalogItem): Result<Unit> {
        val path = "catalog/${item.id}"
        return try {
            requireUserId()
            require(item.id.isNotBlank() && VALID_ID_REGEX.matches(item.id)) { "ID inválido." }
            val next = if (item.visibilityEnum() == VisibilityState.PUBLISHED) {
                VisibilityState.DRAFT.wire
            } else {
                VisibilityState.PUBLISHED.wire
            }
            db.collection("catalog").document(item.id).update(
                mapOf(
                    "visibility" to next,
                    "featured" to item.featured,
                    "topRank" to item.topRank,
                    "section" to item.section,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCatalogItem(itemId: String): Result<Unit> {
        val path = "catalog/$itemId"
        return try {
            requireUserId()
            require(itemId.isNotBlank() && VALID_ID_REGEX.matches(itemId)) { "ID inválido." }
            db.collection("catalog").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedSampleCatalog(): Result<Int> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val items = SampleCatalogSeed.buildItems()
            var count = 0
            for ((docId, item) in items) {
                val ref = db.collection("catalog").document(docId)
                val existing = ref.get().await()
                if (!existing.exists()) {
                    batch.set(ref, item.toCreateMap(uid))
                    count++
                }
            }
            val configRef = db.collection("settings").document(APP_CONFIG_DOC_ID)
            if (!configRef.get().await().exists()) {
                batch.set(configRef, AppSettings().toCreateMap(uid))
            }
            if (count > 0) {
                batch.commit().await()
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "catalog")
            Result.failure(e)
        }
    }

    // --- Admin-only Global App Settings ---

    suspend fun saveAppSettings(settings: AppSettings): Result<Unit> {
        val path = "settings/$APP_CONFIG_DOC_ID"
        return try {
            val uid = requireUserId()
            val cleanTitle = settings.appTitle.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 40) {
                "El nombre de marca debe tener entre 1 y 40 caracteres."
            }
            val docRef = db.collection("settings").document(APP_CONFIG_DOC_ID)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(settings.toUpdateMap(uid)).await()
            } else {
                docRef.set(settings.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Admin-only Extra Admin Registry ---

    suspend fun addAdminRecord(targetUid: String, email: String): Result<Unit> {
        val cleanUid = targetUid.trim()
        val cleanEmail = email.trim()
        val path = "admins/$cleanUid"
        return try {
            val uid = requireUserId()
            require(cleanUid.length in 1..128 && VALID_ID_REGEX.matches(cleanUid)) {
                "El UID debe ser alfanumérico (sin espacios ni símbolos especiales)."
            }
            require(cleanEmail.length in 3..120 && cleanEmail.contains("@")) {
                "Introduce un correo electrónico válido."
            }
            db.collection("admins").document(cleanUid).set(
                mapOf(
                    "email" to cleanEmail,
                    "addedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAdminRecord(targetUid: String): Result<Unit> {
        val path = "admins/$targetUid"
        return try {
            requireUserId()
            require(targetUid.isNotBlank() && VALID_ID_REGEX.matches(targetUid)) { "UID inválido." }
            db.collection("admins").document(targetUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Strictly Private Per-User Watchlist & Progress ---

    suspend fun toggleBookmark(
        userId: String,
        itemId: String,
        episodeLabel: String,
        currentlyBookmarked: Boolean,
        hasExistingEntry: Boolean
    ): Result<Boolean> {
        val path = "users/$userId/watchlist/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "No se permite modificar la lista de otro usuario." }
            require(itemId.isNotBlank() && VALID_ID_REGEX.matches(itemId)) { "ID inválido." }
            val ref = db.collection("users").document(userId).collection("watchlist").document(itemId)
            val next = !currentlyBookmarked
            if (hasExistingEntry) {
                ref.update(
                    mapOf(
                        "bookmarked" to next,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "catalogItemId" to itemId,
                        "bookmarked" to next,
                        "progressPercent" to 0L,
                        "episodeLabel" to episodeLabel.trim().take(40),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(next)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWatchProgress(
        userId: String,
        itemId: String,
        progressPercent: Int,
        episodeLabel: String,
        hasExistingEntry: Boolean
    ): Result<Unit> {
        val path = "users/$userId/watchlist/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "No se permite modificar el progreso de otro usuario." }
            require(itemId.isNotBlank() && VALID_ID_REGEX.matches(itemId)) { "ID inválido." }
            val bounded = progressPercent.coerceIn(0, 100).toLong()
            val ref = db.collection("users").document(userId).collection("watchlist").document(itemId)
            if (hasExistingEntry) {
                ref.update(
                    mapOf(
                        "progressPercent" to bounded,
                        "episodeLabel" to episodeLabel.trim().take(40),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "catalogItemId" to itemId,
                        "bookmarked" to false,
                        "progressPercent" to bounded,
                        "episodeLabel" to episodeLabel.trim().take(40),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
