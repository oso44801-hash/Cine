package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.AccentPreset
import com.example.data.CatalogItem
import com.example.data.CatalogRepository
import com.example.data.WatchMode
import com.example.ui.admin.AdminPanelScreen
import com.example.ui.admin.CatalogItemEditorSheet
import com.example.ui.admin.QuickWatchLinkSheet
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.ActivePlayback
import com.example.ui.screens.DetailSheet
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InAppPlayerScreen
import com.example.ui.screens.MyListScreen
import com.example.ui.screens.openExternalUrl
import com.example.ui.theme.CinePulseTheme
import com.example.viewmodel.CatalogUiState
import com.example.viewmodel.CinePulseViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            AppRoot()
        }
    }
}

private enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    EXPLORE("explore", R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore),
    MY_LIST("my_list", R.string.nav_my_list, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
    ADMIN("admin", R.string.nav_admin, Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
}

@Composable
private fun AppRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        CinePulseTheme(accentPreset = AccentPreset.EMERALD) {
            AuthScreen(onAuthSuccess = { /* AuthStateListener updates reactively */ })
        }
    } else {
        key(user.uid) {
            AuthenticatedShell(
                uid = user.uid,
                email = user.email.orEmpty(),
                displayName = user.displayName.orEmpty(),
                photoUrl = user.photoUrl?.toString()
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    uid: String,
    email: String,
    displayName: String,
    photoUrl: String?
) {
    val viewModel: CinePulseViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CinePulseViewModel(
                    repository = CatalogRepository(db),
                    currentUserId = uid,
                    userEmail = email,
                    userDisplayName = displayName,
                    userPhotoUrl = photoUrl
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
    val homeShelves by viewModel.homeShelves.collectAsStateWithLifecycle()
    val filteredCatalog by viewModel.filteredCatalog.collectAsStateWithLifecycle()
    val bookmarkedItems by viewModel.bookmarkedItems.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
    val settings by viewModel.appSettings.collectAsStateWithLifecycle()
    val adminRecords by viewModel.adminRecords.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val tmdbState by viewModel.tmdbState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var quickLinkItem by remember { mutableStateOf<CatalogItem?>(null) }
    var editingItem by remember { mutableStateOf<CatalogItem?>(null) }
    var showCreateEditor by remember { mutableStateOf(false) }
    var missingLinkItem by remember { mutableStateOf<CatalogItem?>(null) }
    var activePlayback by remember { mutableStateOf<ActivePlayback?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }

    // If admin status drops, bounce off Admin tab immediately
    LaunchedEffect(isAdmin) {
        if (!isAdmin && activeTab == AppTab.ADMIN) {
            activeTab = AppTab.HOME
        }
    }

    LaunchedEffect(Unit) {
        viewModel.feedbackEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val allItems = (catalogState as? CatalogUiState.Success)?.items.orEmpty()
    val selectedItem = remember(selectedItemId, allItems) {
        selectedItemId?.let { id -> allItems.firstOrNull { it.id == id } }
    }

    val launchWatch: (CatalogItem) -> Unit = { item ->
        if (!item.hasValidWatchLink()) {
            missingLinkItem = item
        } else {
            val mode = item.watchModeEnum()
            val currentPct = watchlist[item.id]?.progressPercent ?: 0L
            if (currentPct == 0L) {
                viewModel.recordWatchProgress(item, 10)
            }
            if (mode == WatchMode.EXTERNAL) {
                val opened = openExternalUrl(context, item.watchUrl)
                if (!opened) {
                    scope.launch {
                        snackbarHostState.showSnackbar("No se encontró una app para abrir este enlace.")
                    }
                }
            } else {
                selectedItemId = null
                activePlayback = ActivePlayback(item = item, url = item.watchUrl, mode = mode)
            }
        }
    }

    val launchTrailer: (CatalogItem) -> Unit = { item ->
        if (item.hasValidTrailerLink()) {
            val opened = openExternalUrl(context, item.trailerUrl)
            if (!opened) {
                activePlayback = ActivePlayback(
                    item = item,
                    url = item.trailerUrl,
                    mode = WatchMode.WEBVIEW,
                    titleOverride = "Tráiler · ${item.title}"
                )
            }
        }
    }

    val tabs = remember(isAdmin) {
        if (isAdmin) AppTab.entries else listOf(AppTab.HOME, AppTab.EXPLORE, AppTab.MY_LIST)
    }

    BackHandler(enabled = activeTab != AppTab.HOME && activePlayback == null) {
        activeTab = AppTab.HOME
    }

    CinePulseTheme(accentPreset = settings.accentPresetEnum()) {
        // Fullscreen in-app video/webview player overlay
        val playback = activePlayback
        if (playback != null) {
            InAppPlayerScreen(
                playback = playback,
                onClose = { pct ->
                    if (pct != null && playback.titleOverride == null) {
                        viewModel.recordWatchProgress(playback.item, pct)
                    }
                    activePlayback = null
                }
            )
            return@CinePulseTheme
        }

        // Maintenance mode screen for non-admin end users
        if (settings.maintenanceMode && !isAdmin) {
            MaintenanceScreen(
                appTitle = settings.appTitle,
                message = settings.maintenanceMessage,
                onSignOut = { signOutUser(credentialManager, scope) }
            )
            return@CinePulseTheme
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        Image(
                            painter = painterResource(id = R.drawable.ic_cinepulse_mark),
                            contentDescription = stringResource(R.string.cd_brand_logo),
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.height(20.dp))
                        tabs.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_item_${tab.route}")
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        CinePulseTopBar(
                            appTitle = settings.appTitle,
                            isAdmin = isAdmin,
                            photoUrl = photoUrl,
                            displayName = displayName,
                            showLogo = !useRail,
                            onSearchClick = { activeTab = AppTab.EXPLORE },
                            onAccountClick = { showAccountDialog = true }
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets.navigationBars,
                                tonalElevation = 4.dp
                            ) {
                                tabs.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_item_${tab.route}")
                                    )
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        if (isAdmin && activeTab != AppTab.ADMIN) {
                            FloatingActionButton(
                                onClick = { showCreateEditor = true },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("fab_add_title")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.action_add_title)
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (activeTab) {
                            AppTab.HOME -> HomeScreen(
                                catalogState = catalogState,
                                shelves = homeShelves,
                                settings = settings,
                                watchlist = watchlist,
                                userDisplayName = displayName,
                                isAdmin = isAdmin,
                                isBusy = isBusy,
                                onSelectItem = { selectedItemId = it.id },
                                onWatchItem = launchWatch,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onQuickEditLink = { if (isAdmin) quickLinkItem = it },
                                onOpenExplore = { activeTab = AppTab.EXPLORE },
                                onOpenCreateTitle = { showCreateEditor = true },
                                onSeedSampleCatalog = viewModel::seedSampleCatalog,
                                onRetry = viewModel::retry
                            )

                            AppTab.EXPLORE -> ExploreScreen(
                                items = filteredCatalog,
                                filterState = filterState,
                                watchlist = watchlist,
                                isAdmin = isAdmin,
                                onQueryChange = viewModel::setSearchQuery,
                                onMediaTypeChange = viewModel::setMediaTypeFilter,
                                onToggleGenre = viewModel::toggleGenreFilter,
                                onMinRatingChange = viewModel::setMinRating,
                                onSortChange = viewModel::setSortOption,
                                onClearFilters = viewModel::clearFilters,
                                onSelectItem = { selectedItemId = it.id },
                                onWatchItem = launchWatch,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onQuickEditLink = { if (isAdmin) quickLinkItem = it }
                            )

                            AppTab.MY_LIST -> MyListScreen(
                                bookmarkedItems = bookmarkedItems,
                                continueWatching = homeShelves.continueWatching,
                                isAdmin = isAdmin,
                                onSelectItem = { selectedItemId = it.id },
                                onWatchItem = launchWatch,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onQuickEditLink = { if (isAdmin) quickLinkItem = it }
                            )

                            AppTab.ADMIN -> if (isAdmin) {
                                AdminPanelScreen(
                                    allItems = allItems,
                                    settings = settings,
                                    adminRecords = adminRecords,
                                    isPrimaryAdmin = viewModel.isPrimaryAdmin,
                                    isBusy = isBusy,
                                    onCreateTitle = { showCreateEditor = true },
                                    onSeedSampleCatalog = viewModel::seedSampleCatalog,
                                    onQuickEditLink = { quickLinkItem = it },
                                    onEditTitle = { editingItem = it },
                                    onToggleVisibility = viewModel::toggleVisibility,
                                    onDeleteTitle = { item ->
                                        viewModel.deleteCatalogItem(item.id)
                                    },
                                    onSaveSettings = viewModel::saveAppSettings,
                                    onAddAdmin = { targetUid, targetEmail ->
                                        viewModel.addAdmin(targetUid, targetEmail)
                                    },
                                    onRemoveAdmin = viewModel::removeAdmin,
                                    onNotify = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    tmdbState = tmdbState,
                                    onTmdbSearch = viewModel::searchTmdb,
                                    onTmdbLoadTrending = viewModel::loadTmdbTrending,
                                    onTmdbImportSingle = viewModel::importSingleTmdb,
                                    onTmdbResolveBatch = viewModel::resolveTmdbBatch,
                                    onTmdbToggleBatchRow = viewModel::toggleBatchRow,
                                    onTmdbClearBatch = viewModel::clearBatchPreview,
                                    onTmdbCommitBatch = { viewModel.commitTmdbBatch() }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Detail Bottom Sheet
        selectedItem?.let { item ->
            DetailSheet(
                item = item,
                watchlistEntry = watchlist[item.id],
                isAdmin = isAdmin,
                onDismiss = { selectedItemId = null },
                onWatchClick = launchWatch,
                onTrailerClick = launchTrailer,
                onToggleBookmark = viewModel::toggleBookmark,
                onUpdateProgress = viewModel::recordWatchProgress,
                onQuickEditLink = {
                    if (isAdmin) {
                        quickLinkItem = it
                    }
                },
                onEditFull = {
                    if (isAdmin) {
                        editingItem = it
                    }
                },
                onToggleVisibility = viewModel::toggleVisibility,
                onDeleteItem = { target ->
                    viewModel.deleteCatalogItem(target.id) {
                        selectedItemId = null
                    }
                }
            )
        }

        // Admin Quick Watch Link Editor Sheet
        if (isAdmin) {
            quickLinkItem?.let { target ->
                QuickWatchLinkSheet(
                    item = target,
                    isBusy = isBusy,
                    onDismiss = { quickLinkItem = null },
                    onSave = { url, mode, label, host ->
                        viewModel.quickSaveWatchLink(
                            itemId = target.id,
                            watchUrl = url,
                            watchMode = mode,
                            watchLabel = label,
                            sourceHost = host
                        ) {
                            quickLinkItem = null
                        }
                    }
                )
            }

            if (showCreateEditor || editingItem != null) {
                CatalogItemEditorSheet(
                    initialItem = editingItem,
                    defaultWatchMode = settings.defaultWatchModeEnum(),
                    isBusy = isBusy,
                    tmdbState = tmdbState,
                    onTmdbSearch = viewModel::searchTmdb,
                    onTmdbPickCandidate = viewModel::resolveTmdbCandidateForEditor,
                    onDismiss = {
                        showCreateEditor = false
                        editingItem = null
                    },
                    onSave = { updated ->
                        viewModel.saveCatalogItem(updated) {
                            showCreateEditor = false
                            editingItem = null
                        }
                    }
                )
            }
        }

        // Missing link friendly dialog (with instant edit button ONLY for Admin)
        missingLinkItem?.let { item ->
            AlertDialog(
                onDismissRequest = { missingLinkItem = null },
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.LinkOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = { Text(stringResource(R.string.no_link_title)) },
                text = {
                    Text(
                        stringResource(
                            if (isAdmin) R.string.no_link_admin_msg else R.string.no_link_user_msg
                        )
                    )
                },
                confirmButton = {
                    if (isAdmin) {
                        Button(
                            onClick = {
                                val target = item
                                missingLinkItem = null
                                quickLinkItem = target
                            }
                        ) {
                            Text("Añadir link ahora")
                        }
                    } else {
                        Button(onClick = { missingLinkItem = null }) {
                            Text("Entendido")
                        }
                    }
                },
                dismissButton = if (isAdmin) {
                    {
                        TextButton(onClick = { missingLinkItem = null }) {
                            Text(stringResource(R.string.action_close))
                        }
                    }
                } else null
            )
        }

        // Account & Permissions Dialog
        if (showAccountDialog) {
            AccountDialog(
                uid = uid,
                email = email,
                displayName = displayName,
                isAdmin = isAdmin,
                onCopyUid = {
                    scope.launch { snackbarHostState.showSnackbar("UID copiado al portapapeles") }
                },
                onDismiss = { showAccountDialog = false },
                onSignOut = {
                    showAccountDialog = false
                    signOutUser(credentialManager, scope)
                }
            )
        }
    }
}

@Composable
private fun CinePulseTopBar(
    appTitle: String,
    isAdmin: Boolean,
    photoUrl: String?,
    displayName: String,
    showLogo: Boolean,
    onSearchClick: () -> Unit,
    onAccountClick: () -> Unit
) {
    val cleanTitle = appTitle.trim().ifBlank { "CINEPULSE" }.uppercase()
    val splitIndex = if (cleanTitle.length >= 6) cleanTitle.length / 2 else cleanTitle.length

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (showLogo) {
            Image(
                painter = painterResource(id = R.drawable.ic_cinepulse_mark),
                contentDescription = stringResource(R.string.cd_brand_logo),
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(Modifier.width(10.dp))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = cleanTitle.substring(0, splitIndex),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            if (splitIndex < cleanTitle.length) {
                Text(
                    text = cleanTitle.substring(splitIndex),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                color = if (isAdmin) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(50),
                border = BorderStroke(
                    0.8.dp,
                    if (isAdmin) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outline
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = if (isAdmin) Icons.Filled.VerifiedUser else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = if (isAdmin) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = stringResource(if (isAdmin) R.string.badge_admin else R.string.badge_read_only),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isAdmin) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        IconButton(
            onClick = onSearchClick,
            modifier = Modifier
                .size(48.dp)
                .testTag("topbar_search_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = stringResource(R.string.cd_search),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onAccountClick)
                .testTag("topbar_account_button")
        ) {
            if (!photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = stringResource(R.string.cd_account),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val initial = displayName.firstOrNull()?.uppercaseChar()?.toString()
                        if (initial != null) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = stringResource(R.string.cd_account),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountDialog(
    uid: String,
    email: String,
    displayName: String,
    isAdmin: Boolean,
    onCopyUid: () -> Unit,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit
) {
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isAdmin) Icons.Filled.VerifiedUser else Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(if (isAdmin) "Cuenta Administrador" else "Cuenta Solo Lectura")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (displayName.isNotBlank()) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = if (isAdmin) {
                            "Tienes permisos completos para crear, editar y eliminar títulos, modificar los enlaces del botón «Ver» y ajustar la configuración global."
                        } else {
                            "Acceso en modo lectura. Puedes ver el catálogo, reproducir los enlaces habilitados y guardar tu propia «Mi Lista» privada."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            clipboard.setText(AnnotatedString(uid))
                            onCopyUid()
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tu UID", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(uid, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar UID", modifier = Modifier.size(16.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSignOut,
                modifier = Modifier.testTag("account_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_sign_out))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
private fun MaintenanceScreen(
    appTitle: String,
    message: String,
    onSignOut: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(28.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Build,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = appTitle.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.maintenance_title),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = message.ifBlank { "Estamos actualizando el catálogo. Vuelve en unos minutos." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = onSignOut) {
                    Text(stringResource(R.string.action_sign_out))
                }
            }
        }
    }
}
