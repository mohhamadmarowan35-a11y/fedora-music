package com.fedoramusic.app.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.fedoramusic.app.data.SongEntity
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlaybackState(
    val queue: List<SongEntity> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val speed: Float = 1.0f,
    val error: String? = null,
) {
    val currentSong: SongEntity? get() = queue.getOrNull(currentIndex)
}

/**
 * UI-side handle on the playback service. Connects once with a
 * MediaController; all queue/transport operations go through it so the
 * notification, lock screen and in-app controls always agree.
 */
@Singleton
class PlayerController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var pendingQueue: Pair<List<SongEntity>, Int>? = null
    private var lastMarkedSongId: String? = null

    var onSongStarted: ((SongEntity) -> Unit)? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            refresh()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val song = _state.value.queue.getOrNull(controller?.currentMediaItemIndex ?: -1)
            if (song != null && song.id != lastMarkedSongId) {
                lastMarkedSongId = song.id
                onSongStarted?.invoke(song)
            }
            refresh()
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _state.value = _state.value.copy(
                error = error.message ?: "Playback failed for this file",
                isPlaying = false,
            )
        }
    }

    fun connect() {
        if (controller != null || controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { mc ->
                    controller = mc
                    mc.addListener(listener)
                    pendingQueue?.let { (songs, index) ->
                        pendingQueue = null
                        playQueue(songs, index)
                    }
                    refresh()
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun songToMediaItem(song: SongEntity): MediaItem =
        MediaItem.Builder()
            .setMediaId(song.id)
            .setUri(Uri.parse(song.uriString))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(song.artworkUri?.let { Uri.parse(it) })
                    .setGenre(song.genre)
                    .setRecordingYear(if (song.year > 0) song.year else null)
                    .setTrackNumber(if (song.track > 0) song.track else null)
                    .setIsPlayable(true)
                    .setIsBrowsable(false)
                    .build(),
            )
            .build()

    fun playQueue(songs: List<SongEntity>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        val mc = controller
        if (mc == null) {
            pendingQueue = songs to startIndex
            _state.value = _state.value.copy(queue = songs, currentIndex = startIndex)
            connect()
            return
        }
        _state.value = _state.value.copy(queue = songs, error = null)
        mc.setMediaItems(
            songs.map { songToMediaItem(it) },
            startIndex.coerceIn(0, songs.lastIndex),
            0L,
        )
        mc.prepare()
        mc.play()
        refresh()
    }

    fun restoreQueue(songs: List<SongEntity>) {
        if (songs.isEmpty() || _state.value.queue.isNotEmpty()) return
        val mc = controller ?: run {
            pendingQueue = null
            _state.value = _state.value.copy(queue = songs, currentIndex = 0)
            connect()
            return
        }
        _state.value = _state.value.copy(queue = songs)
        mc.setMediaItems(songs.map { songToMediaItem(it) }, 0, 0L)
        mc.prepare()
        refresh()
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) mc.pause() else {
            if (mc.playbackState == Player.STATE_ENDED) mc.seekTo(0)
            mc.play()
        }
        refresh()
    }

    fun next() {
        controller?.seekToNextMediaItem()
        refresh()
    }

    fun previous() {
        val mc = controller ?: return
        if (mc.currentPosition > 3000) mc.seekTo(0) else mc.seekToPreviousMediaItem()
        refresh()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        refresh()
    }

    fun playAt(index: Int) {
        val mc = controller ?: return
        if (index in _state.value.queue.indices) {
            mc.seekToDefaultPosition(index)
            mc.play()
            refresh()
        }
    }

    fun addToQueue(song: SongEntity) {
        val mc = controller ?: return
        val newQueue = _state.value.queue + song
        _state.value = _state.value.copy(queue = newQueue)
        mc.addMediaItem(songToMediaItem(song))
        if (mc.mediaItemCount == 1) mc.prepare()
        refresh()
    }

    fun removeFromQueue(index: Int) {
        val mc = controller ?: return
        if (index !in _state.value.queue.indices) return
        _state.value = _state.value.copy(
            queue = _state.value.queue.filterIndexed { i, _ -> i != index },
        )
        mc.removeMediaItem(index)
        refresh()
    }

    fun moveInQueue(from: Int, to: Int) {
        val mc = controller ?: return
        val queue = _state.value.queue
        if (from !in queue.indices || to !in queue.indices || from == to) return
        val copy = queue.toMutableList()
        copy.add(to, copy.removeAt(from))
        _state.value = _state.value.copy(queue = copy)
        mc.moveMediaItem(from, to)
        refresh()
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        mc.shuffleModeEnabled = !mc.shuffleModeEnabled
        refresh()
    }

    fun cycleRepeat() {
        val mc = controller ?: return
        mc.repeatMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        refresh()
    }

    fun setSpeed(speed: Float) {
        controller?.playbackParameters = PlaybackParameters(speed.coerceIn(0.5f, 2.0f))
        refresh()
    }

    fun refresh() {
        val mc = controller ?: return
        val current = _state.value
        _state.value = current.copy(
            currentIndex = if (mc.mediaItemCount > 0) mc.currentMediaItemIndex else current.currentIndex,
            isPlaying = mc.isPlaying,
            positionMs = mc.currentPosition.coerceAtLeast(0L),
            durationMs = mc.duration.takeIf { it > 0 } ?: current.currentSong?.durationMs ?: 0L,
            shuffle = mc.shuffleModeEnabled,
            repeatMode = mc.repeatMode,
            speed = mc.playbackParameters.speed,
        )
    }
}
