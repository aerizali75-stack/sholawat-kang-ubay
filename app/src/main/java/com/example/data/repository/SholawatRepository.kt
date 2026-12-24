package com.example.data.repository

import com.example.audio.BundledAssetTrack
import com.example.data.db.HistoryDao
import com.example.data.db.HistoryWithTrack
import com.example.data.db.PlaybackHistoryEntity
import com.example.data.db.PlaylistDao
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistTrackCrossRef
import com.example.data.db.PlaylistWithCount
import com.example.data.db.TrackDao
import com.example.data.db.TrackEntity
import com.example.data.prefs.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Repository offline yang menjaga agar daftar lagu di aplikasi
 * HANYA berasal dari file MP3 bawaan developer di folder `app/src/main/assets/mp3/`.
 */
class SholawatRepository(
    private val trackDao: TrackDao,
    private val playlistDao: PlaylistDao,
    private val historyDao: HistoryDao,
    private val appPreferences: AppPreferences
) {
    val allTracks: Flow<List<TrackEntity>> = trackDao.observeAllTracks()
    val favoriteTracks: Flow<List<TrackEntity>> = trackDao.observeFavoriteTracks()
    val popularTracks: Flow<List<TrackEntity>> = trackDao.observePopularTracks()
    val recentlyPlayedTracks: Flow<List<TrackEntity>> = trackDao.observeRecentlyPlayedTracks()
    val playableCount: Flow<Int> = trackDao.observePlayableCount()
    val bundledAssetCount: Flow<Int> = trackDao.observeBundledAssetCount()
    val playlistsWithCount: Flow<List<PlaylistWithCount>> = playlistDao.observePlaylistsWithCount()
    val playbackHistory: Flow<List<HistoryWithTrack>> = historyDao.observeHistory()

    fun observeTracksInPlaylist(playlistId: Long): Flow<List<TrackEntity>> {
        return playlistDao.observeTracksInPlaylist(playlistId)
    }

    /**
     * Menyelaraskan database Room secara ketat dengan isi folder `app/src/main/assets/mp3/`:
     * - Menghapus semua lagu yang bukan `asset:///` atau sudah tidak ada di `assets/mp3/`.
     * - Mempertahankan favorit, playCount, lastPlayedAt, playlist, & lirik kustom pengguna untuk lagu yang tetap ada.
     * - Menambahkan lagu baru yang diletakkan developer di `assets/mp3/`.
     */
    suspend fun syncBundledAssets(bundledTracks: List<BundledAssetTrack>): Int =
        withContext(Dispatchers.IO) {
            val validUris = bundledTracks.map { it.audioUri }.toSet()
            val existingTracks = trackDao.getAllTracksOnce()

            val staleIds = existingTracks
                .filter { it.audioUri.isNullOrBlank() || !it.audioUri.startsWith("asset:///") || it.audioUri !in validUris }
                .map { it.id }

            if (staleIds.isNotEmpty()) {
                trackDao.deleteTracksByIds(staleIds)
            }

            val existingByUri = existingTracks
                .filter { !it.audioUri.isNullOrBlank() && it.audioUri in validUris }
                .associateBy { it.audioUri!! }

            var addedOrUpdated = 0
            for (asset in bundledTracks) {
                val current = existingByUri[asset.audioUri]
                if (current == null) {
                    trackDao.insertTrack(asset.toTrackEntity())
                    addedOrUpdated++
                } else {
                    val coverToKeep = if (asset.coverUri != null && asset.coverUri.startsWith("/")) {
                        asset.coverUri
                    } else {
                        current.coverUri ?: asset.coverUri
                    }
                    val durationToKeep = if (asset.durationMs > 0L) asset.durationMs else current.durationMs
                    val lyricsToKeep = current.lyrics ?: asset.lyrics
                    if (current.durationMs != durationToKeep || current.coverUri != coverToKeep || current.lyrics != lyricsToKeep) {
                        trackDao.updateTrack(
                            current.copy(
                                durationMs = durationToKeep,
                                coverUri = coverToKeep,
                                lyrics = lyricsToKeep
                            )
                        )
                    }
                }
            }
            addedOrUpdated
        }

    suspend fun updateTrack(track: TrackEntity) = trackDao.updateTrack(track)

    suspend fun toggleFavorite(track: TrackEntity) {
        trackDao.setFavorite(track.id, !track.isFavorite)
    }

    suspend fun recordPlayback(trackId: Long) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        trackDao.incrementPlayCount(trackId, now)
        historyDao.insertHistory(PlaybackHistoryEntity(trackId = trackId, playedAt = now))
        appPreferences.setLastTrackId(trackId)
    }

    suspend fun clearHistory() = historyDao.clearHistory()

    suspend fun createPlaylist(name: String, description: String, coverKey: String): Long {
        return playlistDao.insertPlaylist(
            PlaylistEntity(name = name.trim(), description = description.trim(), coverKey = coverKey)
        )
    }

    suspend fun renamePlaylist(playlist: PlaylistWithCount, newName: String, newDesc: String) {
        playlistDao.updatePlaylist(
            PlaylistEntity(
                id = playlist.id,
                name = newName.trim(),
                description = newDesc.trim(),
                coverKey = playlist.coverKey,
                isFeatured = playlist.isFeatured,
                createdAt = playlist.createdAt
            )
        )
    }

    suspend fun deletePlaylist(playlistId: Long) = playlistDao.deletePlaylistById(playlistId)

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        playlistDao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        playlistDao.removeTrackFromPlaylist(playlistId, trackId)
    }
}
