package com.example.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tracks",
    indices = [
        Index(value = ["category"]),
        Index(value = ["artist"]),
        Index(value = ["album"]),
        Index(value = ["audioUri"])
    ]
)
data class TrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String,
    val album: String,
    val category: String,
    val durationMs: Long,
    val fileName: String,
    val audioUri: String? = null,
    val coverUri: String? = null,
    val lyrics: String? = null,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val isPopular: Boolean = false,
    val dateAdded: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long? = null
) {
    val hasLocalAudio: Boolean
        get() = !audioUri.isNullOrBlank()
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val coverKey: String = "cover_nabi",
    val isFeatured: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trackId")]
)
data class PlaylistTrackCrossRef(
    val playlistId: Long,
    val trackId: Long,
    val position: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playback_history",
    foreignKeys = [
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trackId"), Index("playedAt")]
)
data class PlaybackHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: Long,
    val playedAt: Long = System.currentTimeMillis()
)

data class PlaylistWithCount(
    val id: Long,
    val name: String,
    val description: String,
    val coverKey: String,
    val isFeatured: Boolean,
    val createdAt: Long,
    @ColumnInfo(name = "trackCount") val trackCount: Int,
    @ColumnInfo(name = "playableCount") val playableCount: Int
)

data class HistoryWithTrack(
    val historyId: Long,
    val playedAt: Long,
    val trackId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val category: String,
    val durationMs: Long,
    val fileName: String,
    val audioUri: String?,
    val coverUri: String?,
    val lyrics: String?,
    val isFavorite: Boolean,
    val playCount: Int,
    val isPopular: Boolean,
    val dateAdded: Long,
    val lastPlayedAt: Long?
) {
    fun toTrackEntity(): TrackEntity = TrackEntity(
        id = trackId,
        title = title,
        artist = artist,
        album = album,
        category = category,
        durationMs = durationMs,
        fileName = fileName,
        audioUri = audioUri,
        coverUri = coverUri,
        lyrics = lyrics,
        isFavorite = isFavorite,
        playCount = playCount,
        isPopular = isPopular,
        dateAdded = dateAdded,
        lastPlayedAt = lastPlayedAt
    )
}
