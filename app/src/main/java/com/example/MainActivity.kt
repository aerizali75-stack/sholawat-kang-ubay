package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.TrackEntity
import com.example.data.model.MainTab
import com.example.ui.SholawatViewModel
import com.example.ui.screens.AddToPlaylistDialog
import com.example.ui.screens.EditTrackDialog
import com.example.ui.screens.EqualizerDialog
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.FullscreenPlayerOverlay
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MiniPlayerBar
import com.example.ui.screens.OfflineGuideDialog
import com.example.ui.screens.PlaylistScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SleepTimerDialog
import com.example.ui.theme.SholawatProTheme

class MainActivity : ComponentActivity() {
    private val viewModel: SholawatViewModel by viewModels {
        val app = application as SholawatApplication
        SholawatViewModel.Factory(
            repository = app.repository,
            appPreferences = app.appPreferences,
            assetAudioScanner = app.assetAudioScanner,
            playerController = app.playerController
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        (application as SholawatApplication).playerController.connect()

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            SholawatProTheme(themeMode = prefs.themeMode) {
                SholawatProApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun SholawatProApp(viewModel: SholawatViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val filteredTracks by viewModel.filteredLibraryTracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()
    val popularTracks by viewModel.popularTracks.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayedTracks.collectAsStateWithLifecycle()
    val bundledAssetCount by viewModel.bundledAssetCount.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val history by viewModel.playbackHistory.collectAsStateWithLifecycle()

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedAlbumFilter by viewModel.selectedAlbumFilter.collectAsStateWithLifecycle()
    val showAlbums by viewModel.libraryShowAlbums.collectAsStateWithLifecycle()
    val isFullPlayerVisible by viewModel.isFullPlayerVisible.collectAsStateWithLifecycle()
    val selectedPlaylistId by viewModel.selectedPlaylistId.collectAsStateWithLifecycle()

    val activePlaylistTracks by remember(selectedPlaylistId) {
        if (selectedPlaylistId != null) {
            viewModel.observePlaylistTracks(selectedPlaylistId!!)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var trackForPlaylist by remember { mutableStateOf<TrackEntity?>(null) }
    var trackForEdit by remember { mutableStateOf<TrackEntity?>(null) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showEqualizerDialog by remember { mutableStateOf(false) }
    var showOfflineGuideDialog by remember { mutableStateOf(false) }

    // Request notification permission politely on Android 13+ for MediaStyle foreground controls
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(playerState.playbackError) {
        playerState.playbackError?.let { err ->
            snackbarHostState.showSnackbar(err)
            viewModel.clearPlaybackError()
        }
    }

    val miniPlayerExtraPadding = if (playerState.currentTrack != null) 72.dp else 0.dp

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                    AnimatedVisibility(
                        visible = playerState.currentTrack != null && !isFullPlayerVisible,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut()
                    ) {
                        MiniPlayerBar(
                            playerState = playerState,
                            showVisualizer = preferences.showVisualizer,
                            onOpenFullPlayer = { viewModel.setFullPlayerVisible(true) },
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onSkipNext = { viewModel.skipNext() }
                        )
                    }
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 6.dp
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val (selectedIcon, unselectedIcon) = when (tab) {
                                MainTab.BERANDA -> Icons.Rounded.Home to Icons.Outlined.Home
                                MainTab.KOLEKSI -> Icons.Rounded.LibraryMusic to Icons.Outlined.LibraryMusic
                                MainTab.PLAYLIST -> Icons.Rounded.QueueMusic to Icons.Outlined.QueueMusic
                                MainTab.FAVORIT -> Icons.Rounded.Favorite to Icons.Outlined.FavoriteBorder
                                MainTab.PENGATURAN -> Icons.Rounded.Settings to Icons.Outlined.Settings
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) selectedIcon else unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondary,
                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                    indicatorColor = MaterialTheme.colorScheme.secondary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "main_tab_content"
            ) { tab ->
                when (tab) {
                    MainTab.BERANDA -> HomeScreen(
                        allTracks = allTracks,
                        recentlyPlayed = recentlyPlayed,
                        popularTracks = popularTracks,
                        albums = albums,
                        currentTrackId = playerState.currentTrack?.id,
                        isPlaying = playerState.isPlaying,
                        sleepTimerRemainingSec = playerState.sleepTimerRemainingSec,
                        bottomPadding = miniPlayerExtraPadding,
                        onSearchClick = { viewModel.openLibraryWithCategory(null) },
                        onOpenAllLibrary = { viewModel.openLibraryWithCategory(null) },
                        onOpenHistory = { viewModel.selectTab(MainTab.FAVORIT) },
                        onAlbumClick = { viewModel.openLibraryWithAlbum(it) },
                        onTrackClick = { viewModel.playTrack(it, allTracks) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onAddToQueue = { viewModel.addTrackToQueue(it) },
                        onAddToPlaylist = { trackForPlaylist = it },
                        onEditTrack = { trackForEdit = it },
                        onSleepTimerClick = { showSleepTimerDialog = true }
                    )

                    MainTab.KOLEKSI -> LibraryScreen(
                        tracks = filteredTracks,
                        albums = albums,
                        totalBundledCount = bundledAssetCount,
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        selectedAlbumFilter = selectedAlbumFilter,
                        showAlbums = showAlbums,
                        sortOrder = preferences.sortOrder,
                        compactMode = preferences.compactMode,
                        currentTrackId = playerState.currentTrack?.id,
                        isPlaying = playerState.isPlaying,
                        bottomPadding = miniPlayerExtraPadding,
                        onSearchQueryChange = { viewModel.setSearchQuery(it) },
                        onSelectCategory = { viewModel.setSelectedCategory(it) },
                        onClearAlbumFilter = { viewModel.clearAlbumFilter() },
                        onToggleShowAlbums = { viewModel.setLibraryShowAlbums(it) },
                        onSelectSortOrder = { viewModel.setSortOrder(it) },
                        onPlayAllClick = { viewModel.playAllOrAlert(filteredTracks, shuffle = false) },
                        onShuffleAllClick = { viewModel.playAllOrAlert(filteredTracks, shuffle = true) },
                        onAlbumClick = { viewModel.openLibraryWithAlbum(it) },
                        onTrackClick = { viewModel.playTrack(it, filteredTracks) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onAddToQueue = { viewModel.addTrackToQueue(it) },
                        onAddToPlaylist = { trackForPlaylist = it },
                        onEditTrack = { trackForEdit = it }
                    )

                    MainTab.PLAYLIST -> PlaylistScreen(
                        playlists = playlists,
                        allTracks = allTracks,
                        selectedPlaylistId = selectedPlaylistId,
                        playlistTracks = activePlaylistTracks,
                        currentTrackId = playerState.currentTrack?.id,
                        isPlaying = playerState.isPlaying,
                        bottomPadding = miniPlayerExtraPadding,
                        onSelectPlaylist = { viewModel.openPlaylistDetail(it) },
                        onCreatePlaylist = { n, d, c -> viewModel.createPlaylist(n, d, c) },
                        onRenamePlaylist = { pl, n, d -> viewModel.renamePlaylist(pl, n, d) },
                        onDeletePlaylist = { viewModel.deletePlaylist(it) },
                        onAddTrackToPlaylist = { pId, tId, pName -> viewModel.addTrackToPlaylist(pId, tId, pName) },
                        onRemoveTrackFromPlaylist = { pId, tId -> viewModel.removeTrackFromPlaylist(pId, tId) },
                        onPlayAll = { list, shuf -> viewModel.playAllOrAlert(list, shuf) },
                        onTrackClick = { track, queue -> viewModel.playTrack(track, queue) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onAddToQueue = { viewModel.addTrackToQueue(it) },
                        onAddToPlaylistDialog = { trackForPlaylist = it },
                        onEditTrack = { trackForEdit = it }
                    )

                    MainTab.FAVORIT -> FavoritesScreen(
                        favorites = favoriteTracks,
                        history = history,
                        currentTrackId = playerState.currentTrack?.id,
                        isPlaying = playerState.isPlaying,
                        bottomPadding = miniPlayerExtraPadding,
                        onPlayAll = { list, shuf -> viewModel.playAllOrAlert(list, shuf) },
                        onClearHistory = { viewModel.clearHistory() },
                        onTrackClick = { track, queue -> viewModel.playTrack(track, queue) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onAddToQueue = { viewModel.addTrackToQueue(it) },
                        onAddToPlaylist = { trackForPlaylist = it },
                        onEditTrack = { trackForEdit = it }
                    )

                    MainTab.PENGATURAN -> SettingsScreen(
                        preferences = preferences,
                        bundledAssetCount = bundledAssetCount,
                        sleepTimerRemainingSec = playerState.sleepTimerRemainingSec,
                        equalizerSupported = playerState.equalizer.isSupported,
                        bottomPadding = miniPlayerExtraPadding,
                        onSelectTheme = { viewModel.setThemeMode(it) },
                        onToggleVisualizer = { viewModel.setShowVisualizer(it) },
                        onToggleCompactMode = { viewModel.setCompactMode(it) },
                        onToggleAutoPlayNext = { viewModel.setAutoPlayNext(it) },
                        onSelectRepeatMode = { viewModel.setRepeatMode(it) },
                        onOpenSleepTimer = { showSleepTimerDialog = true },
                        onOpenEqualizer = {
                            viewModel.refreshEqualizer()
                            showEqualizerDialog = true
                        },
                        onOpenOfflineGuide = { showOfflineGuideDialog = true }
                    )
                }
            }
        }

        // Fullscreen Player Overlay
        AnimatedVisibility(
            visible = isFullPlayerVisible && playerState.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            FullscreenPlayerOverlay(
                playerState = playerState,
                showVisualizer = preferences.showVisualizer,
                onDismiss = { viewModel.setFullPlayerVisible(false) },
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onSeekTo = { viewModel.seekTo(it) },
                onSkipNext = { viewModel.skipNext() },
                onSkipPrevious = { viewModel.skipPrevious() },
                onToggleShuffle = { viewModel.toggleShuffle() },
                onCycleRepeat = { viewModel.cycleRepeatMode() },
                onToggleFavorite = { playerState.currentTrack?.let { viewModel.toggleFavorite(it) } },
                onVolumeChange = { viewModel.setVolume(it) },
                onSkipToQueueIndex = { viewModel.skipToQueueIndex(it) },
                onRemoveFromQueue = { viewModel.removeFromQueue(it) },
                onOpenSleepTimer = { showSleepTimerDialog = true },
                onOpenEqualizer = {
                    viewModel.refreshEqualizer()
                    showEqualizerDialog = true
                },
                onEditLyrics = {
                    playerState.currentTrack?.let { trackForEdit = it }
                }
            )
        }
    }

    trackForPlaylist?.let { target ->
        AddToPlaylistDialog(
            track = target,
            playlists = playlists,
            onDismiss = { trackForPlaylist = null },
            onSelectPlaylist = { pl -> viewModel.addTrackToPlaylist(pl.id, target.id, pl.name) },
            onCreatePlaylistAndAdd = { name -> viewModel.createPlaylistAndAddTrack(name, target) }
        )
    }

    trackForEdit?.let { target ->
        EditTrackDialog(
            track = target,
            onDismiss = { trackForEdit = null },
            onSave = { title, artist, album, cat, lyrics ->
                viewModel.updateTrackDetails(target, title, artist, album, cat, lyrics)
            }
        )
    }

    if (showSleepTimerDialog) {
        SleepTimerDialog(
            remainingSec = playerState.sleepTimerRemainingSec,
            onDismiss = { showSleepTimerDialog = false },
            onSelectMinutes = { viewModel.setSleepTimer(it) }
        )
    }

    if (showEqualizerDialog) {
        EqualizerDialog(
            state = playerState.equalizer,
            onToggleEnabled = { viewModel.setEqualizerEnabled(it) },
            onBandLevelChange = { idx, level -> viewModel.setEqualizerBandLevel(idx, level) },
            onSelectPreset = { viewModel.useEqualizerPreset(it) },
            onRefresh = { viewModel.refreshEqualizer() },
            onDismiss = { showEqualizerDialog = false }
        )
    }

    if (showOfflineGuideDialog) {
        OfflineGuideDialog(onDismiss = { showOfflineGuideDialog = false })
    }
}
