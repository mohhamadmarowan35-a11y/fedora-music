package com.fedoramusic.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "songs", indices = [Index("artist"), Index("album"), Index("source")])
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long = 0L,
    val artistId: Long = 0L,
    val durationMs: Long = 0L,
    val uriString: String,
    val artworkUri: String? = null,
    val genre: String? = null,
    val year: Int = 0,
    val track: Int = 0,
    /** LOCAL, IMPORTED or DOWNLOAD — see SongSource. */
    val source: String = "LOCAL",
    val filePath: String? = null,
    val sizeBytes: Long = 0L,
    val dateAddedMs: Long = 0L,
    val playCount: Int = 0,
    val lastPlayedMs: Long = 0L,
    val lyrics: String? = null,
)

@Entity(tableName = "artists")
data class ArtistEntity(
    @PrimaryKey val name: String,
    val songCount: Int = 0,
    val albumCount: Int = 0,
    val artworkUri: String? = null,
)

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey val key: String,
    val title: String,
    val artist: String,
    val year: Int = 0,
    val songCount: Int = 0,
    val artworkUri: String? = null,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdMs: Long = System.currentTimeMillis(),
    val description: String = "",
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("playlistId"), Index("songId")],
)
data class PlaylistSongEntity(
    val playlistId: Long,
    val songId: String,
    val position: Int = 0,
    val addedMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "liked_songs",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("songId")],
)
data class LikedSongEntity(
    @PrimaryKey val songId: String,
    val likedMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "listening_history",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("songId"), Index("playedMs")],
)
data class ListeningHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val songId: String,
    val playedMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "downloads", indices = [Index("status")])
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val songId: String? = null,
    val url: String,
    val title: String,
    /** QUEUED, DOWNLOADING, DONE, FAILED */
    val status: String = "QUEUED",
    val progressPercent: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val filePath: String? = null,
    val error: String? = null,
    val createdMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "queue_items",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("songId")],
)
data class QueueEntity(
    @PrimaryKey val position: Int,
    val songId: String,
)
