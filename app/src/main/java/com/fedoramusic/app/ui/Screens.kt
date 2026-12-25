package com.fedoramusic.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fedoramusic.app.core.Format
import com.fedoramusic.app.data.SongEntity
import com.fedoramusic.app.data.ThemeMode

sealed interface Detail {
    data class Playlist(val id: Long, val name: String) : Detail
    data class Album(val title: String, val artist: String) : Detail
    data class Artist(val name: String) : Detail
    data class Genre(val name: String) : Detail
    data object Liked : Detail
}

@Composable
private fun SongList(
    vm: AppViewModel,
    songs: List<SongEntity>,
    onCreatePlaylistWithSong: (SongEntity) -> Unit,
    onRemoveFromPlaylist: ((SongEntity) -> Unit)? = null,
) {
    val playback by vm.player.state.collectAsStateWithLifecycle()
    val likedIds by vm.likedIds.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    Column {
        songs.forEach { song ->
            SongRow(
                song = song,
                isCurrent = playback.currentSong?.id == song.id,
                isLiked = song.id in likedIds,
                playlists = playlists,
                onPlay = { vm.playSongInContext(songs, song) },
                onToggleLiked = { vm.toggleLiked(song) },
                onAddToQueue = { vm.player.addToQueue(song) },
                onAddToPlaylist = { vm.addToPlaylist(it.id, song) },
                onCreatePlaylistWithSong = { onCreatePlaylistWithSong(song) },
                onRemoveFromPlaylist = onRemoveFromPlaylist?.let { remove -> { remove(song) } },
            )
        }
    }
}

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onOpenDetail: (Detail) -> Unit,
    onRequestScan: () -> Unit,
    onRequestImport: () -> Unit,
    onCreatePlaylistWithSong: (SongEntity) -> Unit,
) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val recent by vm.recentlyPlayed.collectAsStateWithLifecycle()
    val mostPlayed by vm.mostPlayed.collectAsStateWithLifecycle()
    val newSongs by vm.recentlyAdded.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle()

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Fedora Music", style = MaterialTheme.typography.displaySmall)
                Text(
                    "Your music, on your device. No account needed.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onRequestScan, enabled = !scanning) {
                        if (scanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.width(18.dp).height(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (songs.isEmpty()) "Scan my music" else "Rescan library")
                    }
                    OutlinedButton(onClick = onRequestImport) { Text("Import files") }
                }
                if (songs.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { vm.playSongs(songs.shuffled()) }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Shuffle all ${songs.size} songs")
                    }
                }
            }
        }
        if (songs.isEmpty()) {
            item {
                EmptyState(
                    "No music yet",
                    "Tap “Scan my music” to find songs already on this phone, " +
                        "or import MP3, FLAC, AAC, WAV, OGG or M4A files.",
                )
            }
        }
        if (recent.isNotEmpty()) {
            item { SectionTitle("Recently played") }
            item { SongList(vm, recent.take(10), onCreatePlaylistWithSong) }
        }
        if (mostPlayed.isNotEmpty()) {
            item { SectionTitle("Your favourites") }
            item { SongList(vm, mostPlayed.take(10), onCreatePlaylistWithSong) }
        }
        if (albums.isNotEmpty()) {
            item { SectionTitle("Albums") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(albums.take(20), key = { it.key }) { album ->
                        Column(
                            modifier = Modifier
                                .width(140.dp)
                                .clickable { onOpenDetail(Detail.Album(album.title, album.artist)) },
                        ) {
                            Artwork(album.artworkUri, 140.dp)
                            Text(
                                album.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                            Text(
                                album.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        if (artists.isNotEmpty()) {
            item { SectionTitle("Artists") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(artists.take(20), key = { it.name }) { artist ->
                        Column(
                            modifier = Modifier
                                .width(120.dp)
                                .clickable { onOpenDetail(Detail.Artist(artist.name)) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Artwork(artist.artworkUri, 96.dp)
                            Text(
                                artist.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                            Text(
                                "${artist.songCount} songs",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (playlists.isNotEmpty()) {
            item { SectionTitle("Collections") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        Card(
                            modifier = Modifier
                                .width(180.dp)
                                .clickable { onOpenDetail(Detail.Playlist(playlist.id, playlist.name)) },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(playlist.name, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Playlist",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        if (newSongs.isNotEmpty()) {
            item { SectionTitle("New in your library") }
            item { SongList(vm, newSongs.take(15), onCreatePlaylistWithSong) }
        }
    }
}

@Composable
fun SearchScreen(
    vm: AppViewModel,
    onOpenDetail: (Detail) -> Unit,
    onCreatePlaylistWithSong: (SongEntity) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    val results by vm.searchResults.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()

    LaunchedEffect(query) {
        kotlinx.coroutines.delay(250)
        vm.search(query)
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Search", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Songs, artists, albums, playlists") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("All", "Songs", "Artists", "Albums", "Playlists")) { name ->
                        FilterChip(
                            selected = filter == name,
                            onClick = { filter = name },
                            label = { Text(name) },
                        )
                    }
                }
                if (query.isNotBlank()) {
                    TextButton(onClick = { vm.rememberSearch(query) }) {
                        Text("Save this search")
                    }
                }
            }
        }
        if (query.isBlank() && settings.searchHistory.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Recent searches", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { vm.clearSearchHistory() }) { Text("Clear") }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(settings.searchHistory) { past ->
                        FilterChip(
                            selected = false,
                            onClick = { query = past },
                            label = { Text(past) },
                        )
                    }
                }
            }
        }
        if (query.isNotBlank() && results.songs.isEmpty() && results.artists.isEmpty() &&
            results.albums.isEmpty()
        ) {
            item {
                EmptyState(
                    "Nothing found",
                    "No songs, artists or albums in your library match “$query”.",
                )
            }
        }
        if (filter == "All" || filter == "Songs") {
            if (results.songs.isNotEmpty()) {
                item { SectionTitle("Songs") }
                item { SongList(vm, results.songs, onCreatePlaylistWithSong) }
            }
        }
        if (filter == "All" || filter == "Artists") {
            if (results.artists.isNotEmpty()) {
                item { SectionTitle("Artists") }
                items(results.artists, key = { it.name }) { artist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDetail(Detail.Artist(artist.name)) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Artwork(artist.artworkUri, 52.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(artist.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${artist.songCount} songs • ${artist.albumCount} albums",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (filter == "All" || filter == "Albums") {
            if (results.albums.isNotEmpty()) {
                item { SectionTitle("Albums") }
                items(results.albums, key = { it.key }) { album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDetail(Detail.Album(album.title, album.artist)) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Artwork(album.artworkUri, 52.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(album.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${album.artist} • ${album.songCount} songs",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (filter == "All" || filter == "Playlists") {
            val playlists by vm.playlists.collectAsStateWithLifecycle()
            val matching = playlists.filter { it.name.contains(query, ignoreCase = true) }
            if (query.isNotBlank() && matching.isNotEmpty()) {
                item { SectionTitle("Playlists") }
                items(matching, key = { it.id }) { playlist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDetail(Detail.Playlist(playlist.id, playlist.name)) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun ExploreScreen(vm: AppViewModel, onOpenDetail: (Detail) -> Unit) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val genres = remember(songs) {
        songs.mapNotNull { it.genre?.takeIf { g -> g.isNotBlank() } }
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
    }
    val decades = remember(songs) {
        songs.filter { it.year > 0 }.groupBy { (it.year / 10) * 10 }
            .entries.sortedByDescending { it.key }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Explore", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Browse what is already in your library — by genre, artist, album and era.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (songs.isEmpty()) {
            item { EmptyState("Nothing to explore yet", "Scan or import music first, then explore it here.") }
        }
        if (genres.isNotEmpty()) {
            item { SectionTitle("Genres") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(genres) { (genre, count) ->
                        FilterChip(
                            selected = false,
                            onClick = { onOpenDetail(Detail.Genre(genre)) },
                            label = { Text("$genre ($count)") },
                        )
                    }
                }
            }
        }
        if (decades.isNotEmpty()) {
            item { SectionTitle("By era") }
            items(decades) { (decade, decadeSongs) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.playSongs(decadeSongs) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("${decade}s", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${decadeSongs.size} songs — tap to play",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (artists.isNotEmpty()) {
            item { SectionTitle("All artists") }
            items(artists, key = { it.name }) { artist ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDetail(Detail.Artist(artist.name)) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Artwork(artist.artworkUri, 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(artist.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${artist.songCount} songs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (albums.isNotEmpty()) {
            item { SectionTitle("All albums") }
            items(albums, key = { it.key }) { album ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDetail(Detail.Album(album.title, album.artist)) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Artwork(album.artworkUri, 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(album.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            album.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(
    vm: AppViewModel,
    onOpenDetail: (Detail) -> Unit,
    onRequestScan: () -> Unit,
    onRequestImport: () -> Unit,
    onCreatePlaylistWithSong: (SongEntity) -> Unit,
) {
    var tab by remember { mutableStateOf("Songs") }
    var showCreate by remember { mutableStateOf(false) }
    val songs by vm.songs.collectAsStateWithLifecycle()
    val liked by vm.likedSongs.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val recent by vm.recentlyPlayed.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Library", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { showCreate = true }) {
                Icon(Icons.Filled.Add, contentDescription = "New playlist")
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(listOf("Songs", "Liked", "Playlists", "Albums", "Artists", "Recent", "Local", "Downloaded")) { name ->
                FilterChip(selected = tab == name, onClick = { tab = name }, label = { Text(name) })
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            when (tab) {
                "Songs", "Local" -> {
                    val list = if (tab == "Local") {
                        songs.filter { it.source == "LOCAL" || it.source == "IMPORTED" }
                    } else {
                        songs
                    }
                    if (list.isEmpty()) {
                        item {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                EmptyState("No songs yet", "Scan this device or import audio files.")
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Button(onClick = onRequestScan) { Text("Scan my music") }
                                    OutlinedButton(onClick = onRequestImport) { Text("Import files") }
                                }
                            }
                        }
                    } else {
                        item {
                            TextButton(
                                onClick = { vm.playSongs(list) },
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Play all (${list.size})")
                            }
                        }
                        item { SongList(vm, list, onCreatePlaylistWithSong) }
                    }
                }
                "Liked" -> {
                    if (liked.isEmpty()) {
                        item { EmptyState("No liked songs", "Tap the heart on any song and it will live here.") }
                    } else {
                        item { SongList(vm, liked, onCreatePlaylistWithSong) }
                    }
                }
                "Playlists" -> {
                    if (playlists.isEmpty()) {
                        item { EmptyState("No playlists", "Tap + to create your first playlist.") }
                    }
                    items(playlists, key = { it.id }) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDetail(Detail.Playlist(playlist.id, playlist.name)) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Playlist",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { vm.deletePlaylist(playlist.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete playlist")
                            }
                        }
                    }
                }
                "Albums" -> {
                    item {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(150.dp),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.height((albums.size.coerceAtLeast(1) * 110).dp),
                        ) {
                            items(albums, key = { it.key }) { album ->
                                Column(
                                    modifier = Modifier.clickable {
                                        onOpenDetail(Detail.Album(album.title, album.artist))
                                    },
                                ) {
                                    Artwork(album.artworkUri, 150.dp)
                                    Text(
                                        album.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                    Text(
                                        album.artist,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
                "Artists" -> {
                    items(artists, key = { it.name }) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDetail(Detail.Artist(artist.name)) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Artwork(artist.artworkUri, 52.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(artist.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${artist.songCount} songs • ${artist.albumCount} albums",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                "Recent" -> {
                    if (recent.isEmpty()) {
                        item { EmptyState("Nothing played yet", "Songs you play will appear here.") }
                    } else {
                        item { SongList(vm, recent, onCreatePlaylistWithSong) }
                    }
                }
                "Downloaded" -> {
                    val list = songs.filter { it.source == "DOWNLOAD" }
                    if (list.isEmpty()) {
                        item {
                            EmptyState(
                                "No downloaded music",
                                "Authorized downloads you add will appear here and play offline.",
                            )
                        }
                    } else {
                        item { SongList(vm, list, onCreatePlaylistWithSong) }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreatePlaylistDialog(
            onDismiss = { showCreate = false },
            onCreate = { name ->
                vm.createPlaylist(name)
                showCreate = false
            },
        )
    }
}

@Composable
fun CreatePlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New playlist") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Playlist name") },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name) }, enabled = name.isNotBlank()) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun DetailScreen(
    vm: AppViewModel,
    detail: Detail,
    onCreatePlaylistWithSong: (SongEntity) -> Unit,
) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val liked by vm.likedSongs.collectAsStateWithLifecycle()
    val playlistSongs = if (detail is Detail.Playlist) {
        vm.playlistSongs(detail.id).collectAsStateWithLifecycle(initialValue = emptyList()).value
    } else {
        emptyList()
    }
    val (title, subtitle, list) = when (detail) {
        is Detail.Playlist -> Triple(detail.name, "Playlist", playlistSongs)
        is Detail.Album -> Triple(
            detail.title,
            detail.artist,
            songs.filter { it.album == detail.title && it.artist == detail.artist }
                .sortedWith(compareBy({ it.track }, { it.title })),
        )
        is Detail.Artist -> Triple(
            detail.name,
            "Artist",
            songs.filter { it.artist == detail.name }
                .sortedWith(compareBy({ it.album }, { it.track }, { it.title })),
        )
        is Detail.Genre -> Triple(
            detail.name,
            "Genre",
            songs.filter { it.genre == detail.name },
        )
        is Detail.Liked -> Triple("Liked songs", "Your favourites", liked)
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Artwork(list.firstOrNull()?.artworkUri, 160.dp)
                Spacer(Modifier.height(16.dp))
                Text(title, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "$subtitle • ${list.size} songs",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { vm.playSongs(list) }, enabled = list.isNotEmpty()) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Play")
                    }
                    OutlinedButton(
                        onClick = { vm.playSongs(list.shuffled()) },
                        enabled = list.isNotEmpty(),
                    ) { Text("Shuffle") }
                }
            }
        }
        if (list.isEmpty()) {
            item { EmptyState("No songs here", "Add songs from your library to see them here.") }
        } else {
            item {
                SongList(
                    vm = vm,
                    songs = list,
                    onCreatePlaylistWithSong = onCreatePlaylistWithSong,
                    onRemoveFromPlaylist = if (detail is Detail.Playlist) {
                        { song -> vm.removeFromPlaylist(detail.id, song) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

@Composable
fun DownloadsScreen(vm: AppViewModel) {
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var rightsConfirmed by remember { mutableStateOf(false) }
    val downloads by vm.downloads.collectAsStateWithLifecycle()
    val downloadedBytes by vm.downloadedBytes.collectAsStateWithLifecycle()

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Downloads", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Download audio you own or are allowed to download — your own files, " +
                        "a self-hosted server, or a source that explicitly permits it. " +
                        "Fedora Music does not download from YouTube or other services " +
                        "that do not permit it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Song title") },
                    singleLine = true,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Direct audio link (https://…)") },
                    singleLine = true,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 8.dp),
                ) {
                    Checkbox(checked = rightsConfirmed, onCheckedChange = { rightsConfirmed = it })
                    Text(
                        "I own this audio or have permission to download it",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Button(
                    onClick = {
                        vm.enqueueDownload(url, title)
                        url = ""
                        title = ""
                        rightsConfirmed = false
                    },
                    enabled = rightsConfirmed && url.startsWith("http") && title.isNotBlank(),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Download for offline")
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Downloaded music storage: ${Format.bytes(downloadedBytes)}",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        if (downloads.isEmpty()) {
            item { EmptyState("No downloads yet", "Authorized downloads will show their progress here.") }
        }
        items(downloads, key = { it.id }) { download ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(download.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                when (download.status) {
                                    "DONE" -> "Available offline • ${Format.bytes(download.downloadedBytes)}"
                                    "FAILED" -> "Failed: ${download.error ?: "unknown error"}"
                                    "DOWNLOADING" -> "Downloading… ${download.progressPercent}%"
                                    else -> "Waiting…"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { vm.deleteDownload(download.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete download")
                        }
                    }
                    if (download.status == "DOWNLOADING" || download.status == "QUEUED") {
                        Spacer(Modifier.height(8.dp))
                        if (download.totalBytes > 0) {
                            LinearProgressIndicator(
                                progress = { download.progressPercent / 100f },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    vm: AppViewModel,
    onRequestScan: () -> Unit,
    onRequestImport: () -> Unit,
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val songs by vm.songs.collectAsStateWithLifecycle()
    val downloadedBytes by vm.downloadedBytes.collectAsStateWithLifecycle()

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(16.dp))
                Text("Theme", style = MaterialTheme.typography.titleLarge)
                listOf(
                    ThemeMode.SYSTEM to "Follow system",
                    ThemeMode.LIGHT to "Light",
                    ThemeMode.DARK to "Dark",
                    ThemeMode.OLED to "OLED black",
                ).forEach { (mode, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.setThemeMode(mode) }
                            .padding(vertical = 4.dp),
                    ) {
                        RadioButton(
                            selected = settings.themeMode == mode,
                            onClick = { vm.setThemeMode(mode) },
                        )
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Default playback speed", style = MaterialTheme.typography.titleLarge)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    items(listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { speed ->
                        FilterChip(
                            selected = settings.defaultSpeed == speed,
                            onClick = { vm.setDefaultSpeed(speed) },
                            label = { Text("${speed}×") },
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text("Library", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${songs.size} songs in your library. " +
                        "Downloaded music uses ${Format.bytes(downloadedBytes)}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onRequestScan) { Text("Scan local music") }
                    OutlinedButton(onClick = onRequestImport) { Text("Import files") }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { vm.clearCache() }) { Text("Clear cache") }
                Spacer(Modifier.height(24.dp))
                Text("About Fedora Music", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Fedora Music 1.0.0 — a free, open-source, music-only player for your " +
                        "own library and authorized downloads. It works without an account, " +
                        "has no ads, no analytics and no tracking.\n\n" +
                        "Fedora Music is derived from the open-source Flow project and is " +
                        "licensed under the GNU General Public License v3.0. " +
                        "It is not affiliated with Fedora Linux or Red Hat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
