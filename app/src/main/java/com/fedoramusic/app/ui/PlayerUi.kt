package com.fedoramusic.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.fedoramusic.app.core.Format
import com.fedoramusic.app.core.LrcParser
import com.fedoramusic.app.data.SongEntity

@Composable
fun MiniPlayer(vm: AppViewModel, onExpand: () -> Unit) {
    val playback by vm.player.state.collectAsStateWithLifecycle()
    val song = playback.currentSong ?: return
    Surface(
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onExpand() },
    ) {
        Column {
            val progress = if (playback.durationMs > 0) {
                (playback.positionMs.toFloat() / playback.durationMs).coerceIn(0f, 1f)
            } else {
                0f
            }
            androidx.compose.material3.LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(3.dp),
            )
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(song.artworkUri, 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        song.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { vm.player.previous() }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous")
                }
                IconButton(onClick = { vm.player.togglePlayPause() }) {
                    Icon(
                        if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(34.dp),
                    )
                }
                IconButton(onClick = { vm.player.next() }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullPlayerSheet(
    vm: AppViewModel,
    onDismiss: () -> Unit,
    onAttachLyrics: (SongEntity) -> Unit,
) {
    val playback by vm.player.state.collectAsStateWithLifecycle()
    val likedIds by vm.likedIds.collectAsStateWithLifecycle()
    val song = playback.currentSong
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableIntStateOf(0) }
    var scrubbing by remember { mutableStateOf<Float?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        if (song == null) {
            EmptyState("Nothing playing", "Pick a song from your library to start listening.")
            return@ModalBottomSheet
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val artworkSize = (maxWidth * 0.78f).coerceAtMost(340.dp)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Artwork(song.artworkUri, artworkSize)
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        song.title,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${song.artist} • ${song.album}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { vm.toggleLiked(song) }) {
                    val liked = song.id in likedIds
                    Icon(
                        if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (liked) "Remove from liked" else "Like",
                        tint = if (liked) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            if (playback.error != null) {
                Text(
                    playback.error!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            val duration = playback.durationMs.coerceAtLeast(1L)
            val sliderValue = scrubbing ?: (playback.positionMs.toFloat() / duration)
                .coerceIn(0f, 1f)
            Slider(
                value = sliderValue,
                onValueChange = { scrubbing = it },
                onValueChangeFinished = {
                    scrubbing?.let { vm.player.seekTo((it * duration).toLong()) }
                    scrubbing = null
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    Format.duration(
                        scrubbing?.let { (it * duration).toLong() } ?: playback.positionMs,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    Format.duration(playback.durationMs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { vm.player.toggleShuffle() }) {
                    Icon(
                        Icons.Filled.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playback.shuffle) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(onClick = { vm.player.previous() }) {
                    Icon(
                        Icons.Filled.SkipPrevious,
                        contentDescription = "Previous",
                        modifier = Modifier.size(40.dp),
                    )
                }
                IconButton(
                    onClick = { vm.player.togglePlayPause() },
                    modifier = Modifier.size(76.dp),
                ) {
                    Icon(
                        if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = { vm.player.next() }) {
                    Icon(
                        Icons.Filled.SkipNext,
                        contentDescription = "Next",
                        modifier = Modifier.size(40.dp),
                    )
                }
                IconButton(onClick = { vm.player.cycleRepeat() }) {
                    Icon(
                        if (playback.repeatMode == Player.REPEAT_MODE_ONE) {
                            Icons.Filled.RepeatOne
                        } else {
                            Icons.Filled.Repeat
                        },
                        contentDescription = "Repeat",
                        tint = if (playback.repeatMode != Player.REPEAT_MODE_OFF) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { _, speed ->
                    FilterChip(
                        selected = playback.speed == speed,
                        onClick = { vm.player.setSpeed(speed) },
                        label = { Text("${speed}×") },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Queue") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Lyrics") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Info") })
            }
            when (tab) {
                0 -> QueueTab(vm)
                1 -> LyricsTab(vm, song, onAttachLyrics)
                else -> InfoTab(song)
            }
        }
    }
}

@Composable
private fun QueueTab(vm: AppViewModel) {
    val playback by vm.player.state.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.fillMaxWidth().height(300.dp),
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        itemsIndexed(playback.queue, key = { index, song -> "$index-${song.id}" }) { index, song ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { vm.player.playAt(index) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(song.artworkUri, 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        song.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (index == playback.currentIndex) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { vm.player.moveInQueue(index, index - 1) },
                    enabled = index > 0,
                ) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move up")
                }
                IconButton(
                    onClick = { vm.player.moveInQueue(index, index + 1) },
                    enabled = index < playback.queue.lastIndex,
                ) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move down")
                }
                IconButton(onClick = { vm.player.removeFromQueue(index) }) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove from queue")
                }
            }
        }
    }
}

@Composable
private fun LyricsTab(vm: AppViewModel, song: SongEntity, onAttachLyrics: (SongEntity) -> Unit) {
    val playback by vm.player.state.collectAsStateWithLifecycle()
    val songs by vm.songs.collectAsStateWithLifecycle()
    val freshSong = songs.firstOrNull { it.id == song.id } ?: song
    val lines = remember(freshSong.lyrics) { LrcParser.parse(freshSong.lyrics) }
    val active = LrcParser.activeIndex(lines, playback.positionMs)
    val listState = rememberLazyListState()

    LaunchedEffect(active) {
        if (active >= 0) {
            runCatching { listState.animateScrollToItem(active) }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (lines.isEmpty()) {
            Text(
                "No lyrics attached to this song yet. Attach an .lrc file from your " +
                    "device and Fedora Music will highlight each line as it plays.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp),
            )
            TextButton(onClick = { onAttachLyrics(song) }) { Text("Attach lyrics (.lrc)") }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().height(300.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
            ) {
                itemsIndexed(lines) { index, line ->
                    Text(
                        text = line.text.ifBlank { "♪" },
                        style = if (index == active) {
                            MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },
                        color = if (index == active) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.player.seekTo(line.timeMs) }
                            .padding(vertical = 6.dp),
                    )
                }
            }
            TextButton(onClick = { onAttachLyrics(song) }) { Text("Replace lyrics") }
        }
    }
}

@Composable
private fun InfoTab(song: SongEntity) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        InfoRow("Title", song.title)
        InfoRow("Artist", song.artist)
        InfoRow("Album", song.album)
        if (song.genre != null) InfoRow("Genre", song.genre)
        if (song.year > 0) InfoRow("Year", song.year.toString())
        if (song.track > 0) InfoRow("Track", song.track.toString())
        InfoRow("Duration", Format.duration(song.durationMs))
        InfoRow(
            "Source",
            when (song.source) {
                "LOCAL" -> "On this device"
                "IMPORTED" -> "Imported file"
                "DOWNLOAD" -> "Authorized download (offline)"
                else -> song.source
            },
        )
        if (song.sizeBytes > 0) InfoRow("File size", Format.bytes(song.sizeBytes))
        if (song.playCount > 0) InfoRow("Times played", song.playCount.toString())
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(120.dp),
        )
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
