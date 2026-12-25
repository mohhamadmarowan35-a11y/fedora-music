package com.fedoramusic.app.data

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Fedora Music database, schema version 1.
 *
 * This is a fresh, music-only schema (songs/artists/albums/playlists/liked/
 * history/downloads/queue). It intentionally does not reuse Flow's mixed
 * music+video schema v36, so no video entities exist here. Future schema
 * changes must ship explicit Room migrations; destructive migration is not
 * used, so playlists and favorites survive app updates.
 */
@Database(
    entities = [
        SongEntity::class,
        ArtistEntity::class,
        AlbumEntity::class,
        PlaylistEntity::class,
        PlaylistSongEntity::class,
        LikedSongEntity::class,
        ListeningHistoryEntity::class,
        DownloadEntity::class,
        QueueEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class FedoraDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun artistDao(): ArtistDao
    abstract fun albumDao(): AlbumDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun likedDao(): LikedDao
    abstract fun historyDao(): HistoryDao
    abstract fun downloadDao(): DownloadDao
    abstract fun queueDao(): QueueDao
}
