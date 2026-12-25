package com.fedoramusic.app.core

import com.fedoramusic.app.data.AlbumEntity
import com.fedoramusic.app.data.ArtistEntity
import com.fedoramusic.app.data.SongEntity
import kotlinx.coroutines.flow.Flow

/**
 * Provider seams for Fedora Music.
 *
 * Fedora Music ships with two working providers: the on-device library
 * ([LocalMusicProvider]) and user-authorized downloads ([DownloadProvider]).
 * Catalog/search/metadata providers exist so an *authorized* third-party
 * service or a self-hosted music server can be connected later without
 * rewriting the player. No provider in this app extracts audio from
 * YouTube or any other service that does not permit it.
 */
interface MusicCatalogProvider {
    val providerId: String
    fun albums(): Flow<List<AlbumEntity>>
    fun artists(): Flow<List<ArtistEntity>>
}

interface MusicSearchProvider {
    val providerId: String
    suspend fun searchSongs(query: String): List<SongEntity>
    suspend fun searchArtists(query: String): List<ArtistEntity>
    suspend fun searchAlbums(query: String): List<AlbumEntity>
}

interface MusicMetadataProvider {
    val providerId: String
    suspend fun metadataFor(song: SongEntity): SongEntity
}

interface AudioPlaybackProvider {
    val providerId: String
    /** Returns a playable URI string for [song], or null if unavailable. */
    fun playableUri(song: SongEntity): String?
}

interface LyricsProvider {
    val providerId: String
    /** Raw LRC/plain lyrics for [song], or null when none are attached. */
    suspend fun lyricsFor(song: SongEntity): String?
}

interface LocalMusicProvider : MusicCatalogProvider, MusicSearchProvider, AudioPlaybackProvider {
    /** Scan the device media store; returns the number of songs found. */
    suspend fun scanDeviceLibrary(): Int
    /** Import user-picked audio files (Storage Access Framework URIs). */
    suspend fun importFiles(uriStrings: List<String>): Int
}

interface DownloadProvider {
    val providerId: String
    /**
     * Download audio the user is authorized to download (their own files,
     * a self-hosted server, or a source that explicitly permits it).
     * Returns the download row id.
     */
    suspend fun enqueueAuthorizedDownload(url: String, title: String): Long
    suspend fun deleteDownload(downloadId: Long)
}

enum class SongSource { LOCAL, IMPORTED, DOWNLOAD }

data class LyricLine(val timeMs: Long, val text: String)

/** Minimal LRC parser: `[mm:ss.xx] text` lines, plain lines kept at 0. */
object LrcParser {
    private val stamp = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    fun parse(raw: String?): List<LyricLine> {
        if (raw.isNullOrBlank()) return emptyList()
        val lines = mutableListOf<LyricLine>()
        for (line in raw.lineSequence()) {
            val matches = stamp.findAll(line).toList()
            val text = line.replace(stamp, "").trim()
            if (matches.isEmpty()) {
                if (text.isNotEmpty() && !text.startsWith("[")) lines += LyricLine(0L, text)
            } else {
                for (m in matches) {
                    val min = m.groupValues[1].toLongOrNull() ?: 0L
                    val sec = m.groupValues[2].toLongOrNull() ?: 0L
                    val fracRaw = m.groupValues[3]
                    val frac = when (fracRaw.length) {
                        0 -> 0L
                        1 -> (fracRaw.toLongOrNull() ?: 0L) * 100
                        2 -> (fracRaw.toLongOrNull() ?: 0L) * 10
                        else -> fracRaw.take(3).toLongOrNull() ?: 0L
                    }
                    lines += LyricLine(min * 60_000 + sec * 1_000 + frac, text)
                }
            }
        }
        return lines.sortedBy { it.timeMs }
    }

    fun activeIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var idx = -1
        for (i in lines.indices) {
            if (lines[i].timeMs <= positionMs) idx = i else break
        }
        return idx
    }
}

object Format {
    fun duration(ms: Long): String {
        if (ms <= 0) return "0:00"
        val totalSec = ms / 1000
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    fun bytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = listOf("KB", "MB", "GB", "TB")
        var value = bytes / 1024.0
        var unit = 0
        while (value >= 1024 && unit < units.lastIndex) {
            value /= 1024.0
            unit++
        }
        return "%.1f %s".format(value, units[unit])
    }
}

/** Queue helpers kept pure so they are unit-testable. */
object QueueLogic {
    fun <T> move(list: List<T>, from: Int, to: Int): List<T> {
        if (from !in list.indices || to !in list.indices || from == to) return list
        val copy = list.toMutableList()
        val item = copy.removeAt(from)
        copy.add(to, item)
        return copy
    }

    fun <T> removeAt(list: List<T>, index: Int): List<T> =
        if (index in list.indices) list.filterIndexed { i, _ -> i != index } else list
}
