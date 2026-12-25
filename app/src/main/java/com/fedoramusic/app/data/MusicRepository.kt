package com.fedoramusic.app.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.fedoramusic.app.core.DownloadProvider
import com.fedoramusic.app.core.LocalMusicProvider
import com.fedoramusic.app.core.LyricsProvider
import com.fedoramusic.app.core.MusicMetadataProvider
import com.fedoramusic.app.core.SongSource
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Single repository behind the provider interfaces. All catalog data comes
 * from the device library, user-imported files, or downloads the user
 * explicitly authorized. There is no third-party streaming catalog and no
 * audio extraction of any kind.
 */
@Singleton
class MusicRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: FedoraDatabase,
) : LocalMusicProvider, DownloadProvider, LyricsProvider, MusicMetadataProvider {

    override val providerId: String = "fedora-local"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val songs: Flow<List<SongEntity>> = db.songDao().allSongs()
    val artists: Flow<List<ArtistEntity>> = db.artistDao().allArtists()
    val albums: Flow<List<AlbumEntity>> = db.albumDao().allAlbums()
    val playlists: Flow<List<PlaylistEntity>> = db.playlistDao().allPlaylists()
    val likedSongs: Flow<List<SongEntity>> = db.likedDao().likedSongs()
    val likedIds: Flow<List<String>> = db.likedDao().likedIds()
    val recentlyPlayed: Flow<List<SongEntity>> = db.songDao().recentlyPlayed()
    val mostPlayed: Flow<List<SongEntity>> = db.songDao().mostPlayed()
    val recentlyAdded: Flow<List<SongEntity>> = db.songDao().recentlyAdded()
    val downloads: Flow<List<DownloadEntity>> = db.downloadDao().allDownloads()
    val downloadedBytes: Flow<Long> = db.songDao().downloadedBytes()

    override fun albums(): Flow<List<AlbumEntity>> = albums
    override fun artists(): Flow<List<ArtistEntity>> = artists
    override suspend fun searchSongs(query: String) = db.songDao().search(query.trim())
    override suspend fun searchArtists(query: String) = db.artistDao().search(query.trim())
    override suspend fun searchAlbums(query: String) = db.albumDao().search(query.trim())
    override fun playableUri(song: SongEntity): String? = song.uriString
    override suspend fun lyricsFor(song: SongEntity): String? =
        db.songDao().song(song.id)?.lyrics ?: song.lyrics

    override suspend fun metadataFor(song: SongEntity): SongEntity = song

    fun playlistSongs(playlistId: Long): Flow<List<SongEntity>> =
        db.playlistDao().songsInPlaylist(playlistId)

    suspend fun createPlaylist(name: String): Long =
        db.playlistDao().insert(PlaylistEntity(name = name.trim().ifBlank { "Playlist" }))

    suspend fun deletePlaylist(id: Long) = db.playlistDao().delete(id)

    suspend fun addToPlaylist(playlistId: Long, songId: String) {
        val pos = db.playlistDao().nextPosition(playlistId)
        db.playlistDao().addSong(PlaylistSongEntity(playlistId, songId, pos))
    }

    suspend fun removeFromPlaylist(playlistId: Long, songId: String) =
        db.playlistDao().removeSong(playlistId, songId)

    suspend fun setLiked(songId: String, liked: Boolean) {
        if (liked) db.likedDao().like(LikedSongEntity(songId))
        else db.likedDao().unlike(songId)
    }

    suspend fun markPlayed(songId: String) {
        db.songDao().markPlayed(songId, System.currentTimeMillis())
        db.historyDao().insert(ListeningHistoryEntity(songId = songId))
    }

    suspend fun setLyrics(songId: String, lyrics: String?) =
        db.songDao().setLyrics(songId, lyrics)

    suspend fun saveQueue(songIds: List<String>) {
        db.queueDao().clear()
        db.queueDao().insertAll(songIds.mapIndexed { i, id -> QueueEntity(i, id) })
    }

    suspend fun savedQueue(): List<SongEntity> {
        val ids = db.queueDao().queue().map { it.songId }
        if (ids.isEmpty()) return emptyList()
        val byId = db.songDao().songsByIds(ids).associateBy { it.id }
        return ids.mapNotNull { byId[it] }
    }

    // ------------------------------------------------------------------ scan

    override suspend fun scanDeviceLibrary(): Int = withContext(Dispatchers.IO) {
        val found = mutableListOf<SongEntity>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.ARTIST_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.GENRE,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR " +
            "${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%'"
        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val artistIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val genreCol = cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val albumId = cursor.getLong(albumIdCol)
                val uri = ContentUris.withAppendedId(collection, id)
                val existing = db.songDao().song("local-$id")
                found += SongEntity(
                    id = "local-$id",
                    title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown title",
                    artist = cleanName(cursor.getString(artistCol), "Unknown artist"),
                    album = cleanName(cursor.getString(albumCol), "Unknown album"),
                    albumId = albumId,
                    artistId = cursor.getLong(artistIdCol),
                    durationMs = cursor.getLong(durCol),
                    uriString = uri.toString(),
                    artworkUri = if (albumId > 0) {
                        "content://media/external/audio/albumart/$albumId"
                    } else {
                        null
                    },
                    genre = if (genreCol >= 0) cursor.getString(genreCol) else null,
                    year = cursor.getInt(yearCol),
                    track = cursor.getInt(trackCol),
                    source = SongSource.LOCAL.name,
                    sizeBytes = cursor.getLong(sizeCol),
                    dateAddedMs = cursor.getLong(addedCol) * 1000,
                    playCount = existing?.playCount ?: 0,
                    lastPlayedMs = existing?.lastPlayedMs ?: 0L,
                    lyrics = existing?.lyrics,
                )
            }
        }
        if (found.isNotEmpty()) {
            db.songDao().upsertAll(found)
            db.songDao().pruneMissingLocal(found.map { it.id })
            rebuildArtistsAndAlbums()
        }
        found.size
    }

    override suspend fun importFiles(uriStrings: List<String>): Int =
        withContext(Dispatchers.IO) {
            var imported = 0
            for (uriString in uriStrings) {
                val uri = Uri.parse(uriString)
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                val song = readMetadata(uri, SongSource.IMPORTED) ?: continue
                db.songDao().upsert(song)
                imported++
            }
            if (imported > 0) rebuildArtistsAndAlbums()
            imported
        }

    private fun readMetadata(uri: Uri, source: SongSource, file: File? = null): SongEntity? {
        val retriever = MediaMetadataRetriever()
        return try {
            if (file != null) retriever.setDataSource(file.absolutePath)
            else retriever.setDataSource(context, uri)
            fun meta(key: Int) = retriever.extractMetadata(key)?.takeIf { it.isNotBlank() }
            val displayName = file?.name ?: queryDisplayName(uri)
            val title = meta(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?: displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                ?: "Unknown title"
            SongEntity(
                id = "${source.name.lowercase()}-${uriStringHash(uri.toString())}",
                title = title,
                artist = cleanName(meta(MediaMetadataRetriever.METADATA_KEY_ARTIST), "Unknown artist"),
                album = cleanName(meta(MediaMetadataRetriever.METADATA_KEY_ALBUM), "Unknown album"),
                durationMs = meta(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                uriString = uri.toString(),
                genre = meta(MediaMetadataRetriever.METADATA_KEY_GENRE),
                year = meta(MediaMetadataRetriever.METADATA_KEY_YEAR)?.take(4)?.toIntOrNull() ?: 0,
                track = meta(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                    ?.substringBefore('/')?.toIntOrNull() ?: 0,
                source = source.name,
                filePath = file?.absolutePath,
                sizeBytes = file?.length() ?: querySize(uri),
                dateAddedMs = System.currentTimeMillis(),
            )
        } catch (e: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull()

    private fun querySize(uri: Uri): Long = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else 0L } ?: 0L
    }.getOrDefault(0L)

    private fun cleanName(value: String?, fallback: String): String {
        val v = value?.trim()
        return if (v.isNullOrBlank() || v == "<unknown>") fallback else v
    }

    private fun uriStringHash(value: String): String =
        value.hashCode().toUInt().toString(16)

    private suspend fun rebuildArtistsAndAlbums() {
        val all = db.songDao().allSongsOnce()
        val artists = all.groupBy { it.artist }.map { (name, songs) ->
            ArtistEntity(
                name = name,
                songCount = songs.size,
                albumCount = songs.map { it.album }.distinct().size,
                artworkUri = songs.firstNotNullOfOrNull { it.artworkUri },
            )
        }
        val albums = all.groupBy { "${it.album} ${it.artist}" }.map { (key, songs) ->
            AlbumEntity(
                key = key,
                title = songs.first().album,
                artist = songs.first().artist,
                year = songs.maxOf { it.year },
                songCount = songs.size,
                artworkUri = songs.firstNotNullOfOrNull { it.artworkUri },
            )
        }
        db.artistDao().clear()
        db.albumDao().clear()
        if (artists.isNotEmpty()) db.artistDao().upsertAll(artists)
        if (albums.isNotEmpty()) db.albumDao().upsertAll(albums)
    }

    // ------------------------------------------------------------- downloads

    override suspend fun enqueueAuthorizedDownload(url: String, title: String): Long {
        val id = db.downloadDao().insert(
            DownloadEntity(url = url.trim(), title = title.trim().ifBlank { "Download" }),
        )
        scope.launch { runDownload(id) }
        return id
    }

    private suspend fun runDownload(id: Long) {
        var row = db.downloadDao().byId(id) ?: return
        val dir = File(context.filesDir, "downloads").apply { mkdirs() }
        val ext = row.url.substringBefore('?').substringAfterLast('.', "mp3")
            .lowercase().takeIf { it in setOf("mp3", "flac", "aac", "wav", "ogg", "m4a", "opus") }
            ?: "mp3"
        val file = File(dir, "download-$id.$ext")
        try {
            row = row.copy(status = "DOWNLOADING", filePath = file.absolutePath, error = null)
            db.downloadDao().update(row)
            val connection = (URL(row.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "FedoraMusic/1.0 (authorized download)")
            }
            connection.connect()
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("Server returned HTTP ${connection.responseCode}")
            }
            val total = connection.contentLengthLong
            var downloaded = 0L
            var lastUpdate = 0L
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastUpdate > 500) {
                            lastUpdate = now
                            db.downloadDao().update(
                                row.copy(
                                    downloadedBytes = downloaded,
                                    totalBytes = if (total > 0) total else 0L,
                                    progressPercent = if (total > 0) {
                                        ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                                    } else {
                                        0
                                    },
                                ),
                            )
                        }
                    }
                }
            }
            val song = readMetadata(Uri.fromFile(file), SongSource.DOWNLOAD, file)
                ?.copy(title = row.title.ifBlank { file.name })
            if (song != null) {
                db.songDao().upsert(song)
                rebuildArtistsAndAlbums()
            }
            db.downloadDao().update(
                row.copy(
                    status = "DONE",
                    songId = song?.id,
                    progressPercent = 100,
                    downloadedBytes = downloaded,
                    totalBytes = if (total > 0) total else downloaded,
                    filePath = file.absolutePath,
                ),
            )
        } catch (e: Exception) {
            runCatching { if (file.exists() && file.length() == 0L) file.delete() }
            db.downloadDao().update(
                row.copy(status = "FAILED", error = e.message ?: "Download failed"),
            )
        }
    }

    override suspend fun deleteDownload(downloadId: Long) {
        val row = db.downloadDao().byId(downloadId) ?: return
        row.filePath?.let { path -> runCatching { File(path).delete() } }
        row.songId?.let { db.songDao().delete(it) }
        db.downloadDao().delete(downloadId)
        rebuildArtistsAndAlbums()
    }

    suspend fun clearCache(): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        context.cacheDir.walkBottomUp().forEach { file ->
            if (file.isFile) {
                freed += file.length()
                runCatching { file.delete() }
            }
        }
        freed
    }
}
