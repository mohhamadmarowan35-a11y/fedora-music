package com.fedoramusic.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {
    @Query("SELECT * FROM songs ORDER BY title COLLATE NOCASE ASC")
    fun allSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs ORDER BY title COLLATE NOCASE ASC")
    suspend fun allSongsOnce(): List<SongEntity>

    @Query("SELECT * FROM songs WHERE id = :id")
    suspend fun song(id: String): SongEntity?

    @Query("SELECT * FROM songs WHERE id IN (:ids)")
    suspend fun songsByIds(ids: List<String>): List<SongEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(songs: List<SongEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(song: SongEntity)

    @Update
    suspend fun update(song: SongEntity)

    @Query("DELETE FROM songs WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM songs WHERE source = 'LOCAL' AND id NOT IN (:keepIds)")
    suspend fun pruneMissingLocal(keepIds: List<String>)

    @Query(
        "SELECT * FROM songs WHERE title LIKE '%' || :q || '%' OR artist LIKE '%' || :q || '%' " +
            "OR album LIKE '%' || :q || '%' ORDER BY title COLLATE NOCASE ASC LIMIT 200",
    )
    suspend fun search(q: String): List<SongEntity>

    @Query("SELECT * FROM songs WHERE lastPlayedMs > 0 ORDER BY lastPlayedMs DESC LIMIT 50")
    fun recentlyPlayed(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE playCount > 0 ORDER BY playCount DESC, lastPlayedMs DESC LIMIT 50")
    fun mostPlayed(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs ORDER BY dateAddedMs DESC LIMIT 50")
    fun recentlyAdded(): Flow<List<SongEntity>>

    @Query("UPDATE songs SET playCount = playCount + 1, lastPlayedMs = :now WHERE id = :id")
    suspend fun markPlayed(id: String, now: Long)

    @Query("UPDATE songs SET lyrics = :lyrics WHERE id = :id")
    suspend fun setLyrics(id: String, lyrics: String?)

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM songs WHERE source = 'DOWNLOAD'")
    fun downloadedBytes(): Flow<Long>
}

@Dao
interface ArtistDao {
    @Query("SELECT * FROM artists ORDER BY name COLLATE NOCASE ASC")
    fun allArtists(): Flow<List<ArtistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(artists: List<ArtistEntity>)

    @Query("DELETE FROM artists")
    suspend fun clear()

    @Query("SELECT * FROM artists WHERE name LIKE '%' || :q || '%' ORDER BY name COLLATE NOCASE ASC")
    suspend fun search(q: String): List<ArtistEntity>
}

@Dao
interface AlbumDao {
    @Query("SELECT * FROM albums ORDER BY title COLLATE NOCASE ASC")
    fun allAlbums(): Flow<List<AlbumEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(albums: List<AlbumEntity>)

    @Query("DELETE FROM albums")
    suspend fun clear()

    @Query("SELECT * FROM albums WHERE title LIKE '%' || :q || '%' OR artist LIKE '%' || :q || '%' ORDER BY title COLLATE NOCASE ASC")
    suspend fun search(q: String): List<AlbumEntity>
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdMs DESC")
    fun allPlaylists(): Flow<List<PlaylistEntity>>

    @Insert
    suspend fun insert(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addSong(item: PlaylistSongEntity)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSong(playlistId: Long, songId: String)

    @Query(
        "SELECT s.* FROM songs s INNER JOIN playlist_songs ps ON ps.songId = s.id " +
            "WHERE ps.playlistId = :playlistId ORDER BY ps.position ASC, ps.addedMs ASC",
    )
    fun songsInPlaylist(playlistId: Long): Flow<List<SongEntity>>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun nextPosition(playlistId: Long): Int

    @Query("SELECT COUNT(*) FROM playlist_songs WHERE playlistId = :playlistId")
    fun countInPlaylist(playlistId: Long): Flow<Int>
}

@Dao
interface LikedDao {
    @Query(
        "SELECT s.* FROM songs s INNER JOIN liked_songs l ON l.songId = s.id ORDER BY l.likedMs DESC",
    )
    fun likedSongs(): Flow<List<SongEntity>>

    @Query("SELECT songId FROM liked_songs")
    fun likedIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun like(item: LikedSongEntity)

    @Query("DELETE FROM liked_songs WHERE songId = :songId")
    suspend fun unlike(songId: String)
}

@Dao
interface HistoryDao {
    @Insert
    suspend fun insert(item: ListeningHistoryEntity)

    @Query(
        "SELECT s.* FROM listening_history h INNER JOIN songs s ON s.id = h.songId " +
            "ORDER BY h.playedMs DESC LIMIT 100",
    )
    fun historySongs(): Flow<List<SongEntity>>

    @Query("DELETE FROM listening_history")
    suspend fun clear()
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdMs DESC")
    fun allDownloads(): Flow<List<DownloadEntity>>

    @Insert
    suspend fun insert(item: DownloadEntity): Long

    @Update
    suspend fun update(item: DownloadEntity)

    @Query("SELECT * FROM downloads WHERE id = :id")
    suspend fun byId(id: Long): DownloadEntity?

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface QueueDao {
    @Query("SELECT * FROM queue_items ORDER BY position ASC")
    suspend fun queue(): List<QueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<QueueEntity>)

    @Query("DELETE FROM queue_items")
    suspend fun clear()
}
