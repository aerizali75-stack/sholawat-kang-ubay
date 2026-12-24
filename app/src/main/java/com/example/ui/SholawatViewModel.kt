package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AssetAudioScanner
import com.example.audio.PlayerController
import com.example.audio.PlayerUiState
import com.example.data.db.HistoryWithTrack
import com.example.data.db.PlaylistWithCount
import com.example.data.db.TrackEntity
import com.example.data.model.AlbumSummary
import com.example.data.model.MainTab
import com.example.data.model.PlaybackRepeatMode
import com.example.data.model.SortOrder
import com.example.data.model.TrackCategory
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.data.repository.SholawatRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SholawatViewModel(
    private val repository: SholawatRepository,
    private val appPreferences: AppPreferences,
    private val assetAudioScanner: AssetAudioScanner,
    private val playerController: PlayerController
) : ViewModel() {

    val playerState: StateFlow<PlayerUiState> = playerController.state

    val preferences: StateFlow<UserPreferences> = appPreferences.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val allTracks: StateFlow<List<TrackEntity>> = repository.allTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteTracks: StateFlow<List<TrackEntity>> = repository.favoriteTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val popularTracks: StateFlow<List<TrackEntity>> = repository.popularTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayedTracks: StateFlow<List<TrackEntity>> = repository.recentlyPlayedTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bundledAssetCount: StateFlow<Int> = repository.bundledAssetCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val playlists: StateFlow<List<PlaylistWithCount>> = repository.playlistsWithCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbackHistory: StateFlow<List<HistoryWithTrack>> = repository.playbackHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentTab = MutableStateFlow(MainTab.BERANDA)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<TrackCategory?>(null)
    val selectedCategory: StateFlow<TrackCategory?> = _selectedCategory.asStateFlow()

    private val _selectedAlbumFilter = MutableStateFlow<String?>(null)
    val selectedAlbumFilter: StateFlow<String?> = _selectedAlbumFilter.asStateFlow()

    private val _libraryShowAlbums = MutableStateFlow(false)
    val libraryShowAlbums: StateFlow<Boolean> = _libraryShowAlbums.asStateFlow()

    private val _isFullPlayerVisible = MutableStateFlow(false)
    val isFullPlayerVisible: StateFlow<Boolean> = _isFullPlayerVisible.asStateFlow()

    private val _selectedPlaylistId = MutableStateFlow<Long?>(null)
    val selectedPlaylistId: StateFlow<Long?> = _selectedPlaylistId.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val filteredLibraryTracks: StateFlow<List<TrackEntity>> = combine(
        allTracks,
        searchQuery,
        selectedCategory,
        selectedAlbumFilter,
        preferences
    ) { tracks, query, category, album, prefs ->
        val trimmed = query.trim().lowercase()
        val filtered = tracks.filter { track ->
            val matchesCat = category == null || track.category.equals(category.name, ignoreCase = true)
            val matchesAlbum = album == null || track.album.equals(album, ignoreCase = true)
            val matchesQuery = trimmed.isEmpty() ||
                track.title.lowercase().contains(trimmed) ||
                track.artist.lowercase().contains(trimmed) ||
                track.album.lowercase().contains(trimmed) ||
                TrackCategory.fromKey(track.category).displayName.lowercase().contains(trimmed)
            matchesCat && matchesAlbum && matchesQuery
        }
        when (prefs.sortOrder) {
            SortOrder.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
            SortOrder.TITLE_DESC -> filtered.sortedByDescending { it.title.lowercase() }
            SortOrder.ARTIST_ASC -> filtered.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
            SortOrder.DURATION_DESC -> filtered.sortedByDescending { it.durationMs }
            SortOrder.RECENT_ADDED -> filtered.sortedByDescending { it.dateAdded }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<AlbumSummary>> = allTracks.combine(searchQuery) { tracks, query ->
        val q = query.trim().lowercase()
        tracks
            .groupBy { it.album }
            .map { (albumName, items) ->
                val first = items.first()
                AlbumSummary(
                    name = albumName,
                    artist = first.artist,
                    category = first.category,
                    coverUri = items.firstOrNull { !it.coverUri.isNullOrBlank() }?.coverUri,
                    trackCount = items.size,
                    playableCount = items.count { it.hasLocalAudio }
                )
            }
            .filter {
                q.isEmpty() || it.name.lowercase().contains(q) || it.artist.lowercase().contains(q)
            }
            .sortedWith(
                compareBy(
                    { it.name.lowercase().replace(Regex("\\d+"), "").trim() },
                    { Regex("\\d+").find(it.name)?.value?.toIntOrNull() ?: Int.MAX_VALUE },
                    { it.name.lowercase() }
                )
            )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        playerController.onTrackStarted = { track ->
            viewModelScope.launch {
                repository.recordPlayback(track.id)
            }
        }
        viewModelScope.launch {
            val bundled = assetAudioScanner.scanBundledTracks()
            repository.syncBundledAssets(bundled)
            val prefs = preferences.value
            playerController.setVolume(prefs.playerVolume)
            playerController.setShuffleEnabled(prefs.shuffleEnabled)
            playerController.setRepeatMode(prefs.repeatMode)
        }
        viewModelScope.launch {
            appPreferences.preferences.collect { prefs ->
                if (playerController.state.value.volume != prefs.playerVolume &&
                    playerController.state.value.sleepTimerRemainingSec == 0
                ) {
                    playerController.setVolume(prefs.playerVolume)
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _currentTab.value = tab
    }

    fun openLibraryWithCategory(category: TrackCategory?) {
        _selectedCategory.value = category
        _selectedAlbumFilter.value = null
        _libraryShowAlbums.value = false
        _currentTab.value = MainTab.KOLEKSI
    }

    fun openLibraryWithAlbum(albumName: String) {
        _selectedAlbumFilter.value = albumName
        _selectedCategory.value = null
        _libraryShowAlbums.value = false
        _currentTab.value = MainTab.KOLEKSI
    }

    fun clearAlbumFilter() {
        _selectedAlbumFilter.value = null
    }

    fun setLibraryShowAlbums(showAlbums: Boolean) {
        _libraryShowAlbums.value = showAlbums
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: TrackCategory?) {
        _selectedCategory.value = category
        _selectedAlbumFilter.value = null
    }

    fun setFullPlayerVisible(visible: Boolean) {
        _isFullPlayerVisible.value = visible
        if (visible) {
            playerController.fetchAudioSessionAndAttachEqualizer()
        }
    }

    fun openPlaylistDetail(playlistId: Long?) {
        _selectedPlaylistId.value = playlistId
        if (playlistId != null) {
            _currentTab.value = MainTab.PLAYLIST
        }
    }

    fun observePlaylistTracks(playlistId: Long) = repository.observeTracksInPlaylist(playlistId)

    fun playTrack(track: TrackEntity, contextQueue: List<TrackEntity> = allTracks.value) {
        if (!track.hasLocalAudio) return
        val playable = contextQueue.filter { it.hasLocalAudio }
        playerController.playQueue(playable.ifEmpty { listOf(track) }, track)
    }

    fun playAllOrAlert(tracks: List<TrackEntity>, shuffle: Boolean = false) {
        val playable = tracks.filter { it.hasLocalAudio }
        if (playable.isEmpty()) {
            emitMessage("Belum ada lagu MP3 di folder app/src/main/assets/mp3/")
            return
        }
        val ordered = if (shuffle) playable.shuffled() else playable
        if (shuffle) {
            setShuffleEnabled(true)
        }
        playerController.playQueue(ordered, ordered.first())
    }

    fun togglePlayPause() {
        if (playerState.value.currentTrack == null) {
            playAllOrAlert(allTracks.value, shuffle = false)
        } else {
            playerController.togglePlayPause()
        }
    }

    fun seekTo(ms: Long) = playerController.seekTo(ms)

    fun skipNext() = playerController.skipNext()

    fun skipPrevious() = playerController.skipPrevious()

    fun addTrackToQueue(track: TrackEntity) {
        if (!track.hasLocalAudio) return
        playerController.addTrackToQueue(track)
        emitMessage("\"${track.title}\" ditambahkan ke antrean")
    }

    fun removeFromQueue(index: Int) = playerController.removeFromQueue(index)

    fun skipToQueueIndex(index: Int) = playerController.skipToQueueIndex(index)

    fun toggleShuffle() {
        val next = !playerState.value.shuffleEnabled
        setShuffleEnabled(next)
    }

    private fun setShuffleEnabled(enabled: Boolean) {
        playerController.setShuffleEnabled(enabled)
        viewModelScope.launch { appPreferences.setShuffleEnabled(enabled) }
    }

    fun cycleRepeatMode() {
        val next = when (playerState.value.repeatMode) {
            PlaybackRepeatMode.OFF -> PlaybackRepeatMode.ALL
            PlaybackRepeatMode.ALL -> PlaybackRepeatMode.ONE
            PlaybackRepeatMode.ONE -> PlaybackRepeatMode.OFF
        }
        playerController.setRepeatMode(next)
        viewModelScope.launch { appPreferences.setRepeatMode(next) }
        emitMessage("Mode ulang: ${next.label}")
    }

    fun setRepeatMode(mode: PlaybackRepeatMode) {
        playerController.setRepeatMode(mode)
        viewModelScope.launch { appPreferences.setRepeatMode(mode) }
    }

    fun setVolume(volume: Float) {
        playerController.setVolume(volume)
        viewModelScope.launch { appPreferences.setPlayerVolume(volume) }
    }

    fun setSleepTimer(minutes: Int) {
        playerController.setSleepTimer(minutes)
        if (minutes > 0) {
            emitMessage("Timer tidur aktif: $minutes menit")
        } else {
            emitMessage("Timer tidur dimatikan")
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) = playerController.setEqualizerEnabled(enabled)
    fun setEqualizerBandLevel(bandIndex: Short, levelMb: Short) =
        playerController.setEqualizerBandLevel(bandIndex, levelMb)
    fun useEqualizerPreset(index: Int) = playerController.useEqualizerPreset(index)
    fun refreshEqualizer() = playerController.fetchAudioSessionAndAttachEqualizer()

    fun toggleFavorite(track: TrackEntity) {
        viewModelScope.launch {
            val nextFav = !track.isFavorite
            repository.toggleFavorite(track)
            playerController.syncTrackMetadata(track.copy(isFavorite = nextFav))
            emitMessage(if (nextFav) "Ditambahkan ke Favorit" else "Dihapus dari Favorit")
        }
    }

    fun updateTrackDetails(
        track: TrackEntity,
        title: String,
        artist: String,
        album: String,
        category: TrackCategory,
        lyrics: String
    ) {
        viewModelScope.launch {
            val updated = track.copy(
                title = title.trim().ifBlank { track.title },
                artist = artist.trim().ifBlank { track.artist },
                album = album.trim().ifBlank { track.album },
                category = category.name,
                lyrics = lyrics.trim().ifBlank { null }
            )
            repository.updateTrack(updated)
            playerController.syncTrackMetadata(updated)
            emitMessage("Info lagu diperbarui")
        }
    }

    fun createPlaylist(name: String, description: String, coverKey: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repository.createPlaylist(name, description, coverKey)
            _selectedPlaylistId.value = newId
            emitMessage("Playlist \"${name.trim()}\" dibuat")
        }
    }

    fun createPlaylistAndAddTrack(name: String, track: TrackEntity) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            val newId = repository.createPlaylist(trimmed, "", "cover_nabi")
            repository.addTrackToPlaylist(newId, track.id)
            emitMessage("Playlist \"$trimmed\" dibuat & \"${track.title}\" ditambahkan")
        }
    }

    fun renamePlaylist(playlist: PlaylistWithCount, newName: String, newDesc: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renamePlaylist(playlist, newName, newDesc)
            emitMessage("Playlist diperbarui")
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            if (_selectedPlaylistId.value == playlistId) {
                _selectedPlaylistId.value = null
            }
            emitMessage("Playlist dihapus")
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long, playlistName: String) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId)
            emitMessage("Ditambahkan ke \"$playlistName\"")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
            emitMessage("Lagu dikeluarkan dari playlist")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            emitMessage("Riwayat pemutaran dibersihkan")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { appPreferences.setThemeMode(mode) }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { appPreferences.setSortOrder(order) }
    }

    fun setShowVisualizer(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setShowVisualizer(enabled) }
    }

    fun setCompactMode(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setCompactMode(enabled) }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setAutoPlayNext(enabled) }
    }

    fun rescanBundledAssets() {
        viewModelScope.launch {
            val bundled = assetAudioScanner.scanBundledTracks()
            val synced = repository.syncBundledAssets(bundled)
            val msg = when {
                bundled.isEmpty() -> "Belum ada file MP3 di app/src/main/assets/mp3/"
                synced > 0 -> "$synced file MP3 bawaan baru dimuat dari assets/mp3/"
                else -> "Seluruh ${bundled.size} file MP3 bawaan sudah sinkron"
            }
            emitMessage(msg)
        }
    }

    fun clearPlaybackError() = playerController.clearError()

    fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    class Factory(
        private val repository: SholawatRepository,
        private val appPreferences: AppPreferences,
        private val assetAudioScanner: AssetAudioScanner,
        private val playerController: PlayerController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SholawatViewModel(
                repository,
                appPreferences,
                assetAudioScanner,
                playerController
            ) as T
        }
    }
}
