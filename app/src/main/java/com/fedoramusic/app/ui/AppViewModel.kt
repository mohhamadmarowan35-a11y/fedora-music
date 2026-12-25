package com.fedoramusic.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fedoramusic.app.core.Format
import com.fedoramusic.app.data.AlbumEntity
import com.fedoramusic.app.data.ArtistEntity
import com.fedoramusic.app.data.MusicRepository
import com.fedoramusic.app.data.SettingsStore
import com.fedoramusic.app.data.SongEntity
import com.fedoramusic.app.data.ThemeMode
import com.fedoramusic.app.player.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SearchResults(
    val songs: List<SongEntity> = emptyList(),
    val artists: List<ArtistEntity> = emptyList(),
    val albums: List<AlbumEntity> = emptyList(),
)

@HiltViewModel
class AppViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val settingsStore: SettingsStore,
    val player: PlayerController,
) : ViewModel() {

    val songs = repository.songs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val artists = repository.artists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val albums = repository.albums.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val playlists = repository.playlists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val likedSongs = repository.likedSongs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val likedIds = repository.likedIds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recentlyPlayed = repository.recentlyPlayed.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val mostPlayed = repository.mostPlayed.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recentlyAdded = repository.recentlyAdded.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val downloads = repository.downloads.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val downloadedBytes = repository.downloadedBytes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
    val settings = settingsStore.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        com.fedoramusic.app.data.AppSettings(),
    )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _searchResults = MutableStateFlow(SearchResults())
    val searchResults: StateFlow<SearchResults> = _searchResults.asStateFlow()

    init {
        player.onSongStarted = { song ->
            viewModelScope.launch {
                repository.markPlayed(song.id)
                repository.saveQueue(player.state.value.queue.map { it.id })
            }
        }
        player.connect()
        viewModelScope.launch {
            val saved = repository.savedQueue()
            if (saved.isNotEmpty()) player.restoreQueue(saved)
        }
        viewModelScope.launch {
            while (isActive) {
                player.refresh()
                delay(500)
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    fun scanLibrary() {
        if (_scanning.value) return
        viewModelScope.launch {
            _scanning.value = true
            try {
                val count = repository.scanDeviceLibrary()
                settingsStore.setLastScan(System.currentTimeMillis())
                _message.value = if (count > 0) {
                    "Found $count songs on this device"
                } else {
                    "No music found. Check the audio permission, or import files instead."
                }
            } catch (e: Exception) {
                _message.value = "Scan failed: ${e.message ?: "unknown error"}"
            } finally {
                _scanning.value = false
            }
        }
    }

    fun importFiles(uriStrings: List<String>) {
        if (uriStrings.isEmpty()) return
        viewModelScope.launch {
            val count = repository.importFiles(uriStrings)
            _message.value = "Imported $count file(s) into your library"
        }
    }

    fun playSongs(songs: List<SongEntity>, startIndex: Int = 0) {
        player.playQueue(songs, startIndex)
        player.setSpeed(settings.value.defaultSpeed)
        viewModelScope.launch { repository.saveQueue(songs.map { it.id }) }
    }

    fun playSongInContext(context: List<SongEntity>, song: SongEntity) {
        val index = context.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        playSongs(context.ifEmpty { listOf(song) }, index)
    }

    fun toggleLiked(song: SongEntity) {
        val liked = song.id in likedIds.value
        viewModelScope.launch { repository.setLiked(song.id, !liked) }
    }

    fun createPlaylist(name: String, firstSong: SongEntity? = null) {
        viewModelScope.launch {
            val id = repository.createPlaylist(name)
            if (firstSong != null) repository.addToPlaylist(id, firstSong.id)
            _message.value = "Playlist created"
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { repository.deletePlaylist(id) }
    }

    fun addToPlaylist(playlistId: Long, song: SongEntity) {
        viewModelScope.launch {
            repository.addToPlaylist(playlistId, song.id)
            _message.value = "Added to playlist"
        }
    }

    fun removeFromPlaylist(playlistId: Long, song: SongEntity) {
        viewModelScope.launch { repository.removeFromPlaylist(playlistId, song.id) }
    }

    fun playlistSongs(playlistId: Long) = repository.playlistSongs(playlistId)

    fun search(query: String) {
        viewModelScope.launch {
            if (query.isBlank()) {
                _searchResults.value = SearchResults()
                return@launch
            }
            _searchResults.value = SearchResults(
                songs = repository.searchSongs(query),
                artists = repository.searchArtists(query),
                albums = repository.searchAlbums(query),
            )
        }
    }

    fun rememberSearch(query: String) {
        viewModelScope.launch { settingsStore.addSearchHistory(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { settingsStore.clearSearchHistory() }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setDefaultSpeed(speed: Float) {
        viewModelScope.launch { settingsStore.setDefaultSpeed(speed) }
        player.setSpeed(speed)
    }

    fun enqueueDownload(url: String, title: String) {
        viewModelScope.launch {
            repository.enqueueAuthorizedDownload(url, title)
            _message.value = "Download started"
        }
    }

    fun deleteDownload(id: Long) {
        viewModelScope.launch {
            repository.deleteDownload(id)
            _message.value = "Download deleted"
        }
    }

    fun attachLyrics(song: SongEntity, lyricsText: String) {
        viewModelScope.launch {
            repository.setLyrics(song.id, lyricsText)
            _message.value = "Lyrics attached to ${song.title}"
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            val freed = repository.clearCache()
            _message.value = "Cache cleared (${Format.bytes(freed)})"
        }
    }
}
