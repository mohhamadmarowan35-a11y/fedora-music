package com.fedoramusic.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fedoramusic.app.data.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class Destination(val route: String, val label: String, val icon: ImageVector)

private val destinations = listOf(
    Destination("home", "Home", Icons.Filled.Home),
    Destination("search", "Search", Icons.Filled.Search),
    Destination("explore", "Explore", Icons.Filled.Explore),
    Destination("library", "Library", Icons.Filled.LibraryMusic),
    Destination("downloads", "Downloads", Icons.Filled.Download),
    Destination("settings", "Settings", Icons.Filled.Settings),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FedoraApp(vm: AppViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "home"
    val snackbar = remember { SnackbarHostState() }
    val message by vm.message.collectAsStateWithLifecycle()
    val playback by vm.player.state.collectAsStateWithLifecycle()
    var detail by remember { mutableStateOf<Detail?>(null) }
    var playerExpanded by remember { mutableStateOf(false) }
    var playlistSong by remember { mutableStateOf<SongEntity?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var lyricsSong by remember { mutableStateOf<SongEntity?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        vm.clearMessage()
    }
    LaunchedEffect(playback.error) {
        val error = playback.error ?: return@LaunchedEffect
        snackbar.showSnackbar(error)
    }

    val audioPermission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val scanPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants[audioPermission] == true) {
            vm.scanLibrary()
        } else {
            scope.launch {
                snackbar.showSnackbar(
                    "Audio permission denied — you can still import files manually.",
                )
            }
        }
    }
    fun requestScan() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(context, audioPermission) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            needed += audioPermission
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }
        if (needed.isEmpty()) vm.scanLibrary()
        else scanPermissionLauncher.launch(needed.toTypedArray())
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris: List<Uri> ->
        vm.importFiles(uris.map { it.toString() })
    }
    val lyricsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        val song = lyricsSong
        if (uri != null && song != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
                    }.getOrNull()
                }
                if (text != null) vm.attachLyrics(song, text)
                else snackbar.showSnackbar("Could not read that lyrics file")
            }
        }
        lyricsSong = null
    }

    fun navigate(route: String) {
        detail = null
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= 720.dp
        Row(modifier = Modifier.fillMaxSize()) {
            if (wide) {
                NavigationRail {
                    destinations.forEach { dest ->
                        NavigationRailItem(
                            selected = currentRoute == dest.route && detail == null,
                            onClick = { navigate(dest.route) },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                        )
                    }
                }
            }
            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = {
                    if (detail != null) {
                        TopAppBar(
                            title = { Text("Fedora Music") },
                            navigationIcon = {
                                IconButton(onClick = { detail = null }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                    )
                                }
                            },
                        )
                    }
                },
                bottomBar = {
                    Column {
                        if (playback.currentSong != null) {
                            MiniPlayer(vm = vm, onExpand = { playerExpanded = true })
                        }
                        if (!wide) {
                            NavigationBar {
                                destinations.forEach { dest ->
                                    NavigationBarItem(
                                        selected = currentRoute == dest.route && detail == null,
                                        onClick = { navigate(dest.route) },
                                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                                        label = { Text(dest.label) },
                                    )
                                }
                            }
                        }
                    }
                },
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    val currentDetail = detail
                    if (currentDetail != null) {
                        DetailScreen(
                            vm = vm,
                            detail = currentDetail,
                            onCreatePlaylistWithSong = { song ->
                                playlistSong = song
                                showCreatePlaylist = true
                            },
                        )
                    } else {
                        NavHost(navController = navController, startDestination = "home") {
                            composable("home") {
                                HomeScreen(
                                    vm = vm,
                                    onOpenDetail = { detail = it },
                                    onRequestScan = { requestScan() },
                                    onRequestImport = {
                                        importLauncher.launch(arrayOf("audio/*"))
                                    },
                                    onCreatePlaylistWithSong = { song ->
                                        playlistSong = song
                                        showCreatePlaylist = true
                                    },
                                )
                            }
                            composable("search") {
                                SearchScreen(
                                    vm = vm,
                                    onOpenDetail = { detail = it },
                                    onCreatePlaylistWithSong = { song ->
                                        playlistSong = song
                                        showCreatePlaylist = true
                                    },
                                )
                            }
                            composable("explore") {
                                ExploreScreen(vm = vm, onOpenDetail = { detail = it })
                            }
                            composable("library") {
                                LibraryScreen(
                                    vm = vm,
                                    onOpenDetail = { detail = it },
                                    onRequestScan = { requestScan() },
                                    onRequestImport = {
                                        importLauncher.launch(arrayOf("audio/*"))
                                    },
                                    onCreatePlaylistWithSong = { song ->
                                        playlistSong = song
                                        showCreatePlaylist = true
                                    },
                                )
                            }
                            composable("downloads") { DownloadsScreen(vm = vm) }
                            composable("settings") {
                                SettingsScreen(
                                    vm = vm,
                                    onRequestScan = { requestScan() },
                                    onRequestImport = {
                                        importLauncher.launch(arrayOf("audio/*"))
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (playerExpanded && playback.currentSong != null) {
        FullPlayerSheet(
            vm = vm,
            onDismiss = { playerExpanded = false },
            onAttachLyrics = { song ->
                lyricsSong = song
                lyricsLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
            },
        )
    }

    if (showCreatePlaylist) {
        CreatePlaylistDialog(
            onDismiss = {
                showCreatePlaylist = false
                playlistSong = null
            },
            onCreate = { name ->
                vm.createPlaylist(name, playlistSong)
                showCreatePlaylist = false
                playlistSong = null
            },
        )
    }
}
