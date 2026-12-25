# Fedora Music — Architecture

## Module structure (pragmatic, adapted to the actual Flow code)

Flow is a single `:app` module (plus `:benchmark`) with 2,844 Kotlin files in
`app/src/main`; its music and video systems share one shell, one database and
one settings store. Splitting Fedora Music into 17 Gradle modules on day one
would have created empty shells and slow builds without improving the code.
Fedora Music therefore uses **one `:app` module with clean package layers**,
which keeps the build fast and the boundaries explicit. Packages can be
promoted to modules later without changing their APIs.

```
app/src/main/java/com/fedoramusic/app/
  MainActivity.kt          Edge-to-edge activity, splash, theme host
  FedoraApplication.kt     Hilt application
  core/
    Providers.kt           Provider interfaces, LRC parser, formatting,
                           queue logic (pure, unit-tested)
  data/
    Entities.kt            Room entities (music-only schema v1)
    Daos.kt                Room DAOs
    FedoraDatabase.kt      Room database
    MusicRepository.kt     LocalMusicProvider + DownloadProvider +
                           LyricsProvider implementation
    SettingsStore.kt       DataStore preferences (theme, speed, history)
  player/
    PlaybackService.kt     MediaSessionService + single ExoPlayer
    PlayerController.kt    MediaController client, PlaybackState flow
  di/
    AppModule.kt           Hilt providers (database)
  ui/
    Theme.kt               Material 3 light/dark/OLED, original palette
    AppViewModel.kt        MVVM state and actions
    FedoraApp.kt           Navigation shell (rail on wide, bar on phones),
                           permission + file-picker launchers
    Screens.kt             Home, Search, Explore, Library, Detail,
                           Downloads, Settings
    PlayerUi.kt            Mini player, full player sheet, queue, lyrics, info
    Components.kt          Artwork, song rows, empty states
```

## Layers and data flow

- **UI (Compose Material 3)** observes `StateFlow`s from `AppViewModel` and
  `PlayerController`. Navigation Compose hosts Home/Search/Explore/Library/
  Downloads/Settings; album/artist/playlist/genre detail is a state-driven
  overlay with a back affordance. Layout adapts: navigation rail at
  ≥720dp width (tablets/foldables), bottom bar on phones.
- **ViewModel (MVVM)** owns library/settings/search state and forwards
  transport actions to the player. It never touches ExoPlayer directly.
- **Player** — one ExoPlayer lives in `PlaybackService`
  (`MediaSessionService`, foreground service type `mediaPlayback`). The UI
  connects once via `MediaController`; notification, lock-screen, Bluetooth
  and headphone controls all act on the same session. Audio attributes are
  `USAGE_MEDIA`/`CONTENT_TYPE_MUSIC` with audio-focus handling and
  pause-on-noisy (headphone unplug). The queue is mirrored to Room so it
  survives process death.
- **Data** — Room database `fedora-music.db`, schema v1, music-only entities:
  `SongEntity`, `ArtistEntity`, `AlbumEntity`, `PlaylistEntity`,
  `PlaylistSongEntity`, `LikedSongEntity`, `ListeningHistoryEntity`,
  `DownloadEntity`, `QueueEntity`, with foreign keys, cascade deletes and
  indices. DataStore (`fedora_music_preferences`) holds theme mode, default
  speed, search history and last-scan time. No destructive migration is
  configured; future schema changes need explicit migrations so playlists and
  favorites survive updates.
- **Providers** — clean seams for future authorized sources:
  `MusicCatalogProvider`, `MusicSearchProvider`, `MusicMetadataProvider`,
  `AudioPlaybackProvider`, `LyricsProvider`, `LocalMusicProvider`,
  `DownloadProvider`. The shipped implementation is local-library +
  authorized-download only. A future authorized catalog or self-hosted server
  implements these interfaces without touching the player or UI.

## Stack (versions match the audited Flow toolchain)

Kotlin 2.4.10, Jetpack Compose (BOM 2026.11.00 alpha, Material 3),
AndroidX Media3 1.11.0 (ExoPlayer + session), Room 2.8.4, DataStore 1.1.7,
Hilt 2.60.1 (KSP), Coil 3.5.0, Navigation Compose 2.10.0, Lifecycle 2.11.0,
Coroutines/Flow, AGP 9.5.1, Gradle 9.9.2, JDK 21, compileSdk/targetSdk 37,
minSdk 26.

## Privacy and permissions

No analytics, no tracking, no account, no hardcoded keys. Permissions are
limited to: `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE`
(≤ Android 12) for the local library, `POST_NOTIFICATIONS` for the playback
notification, `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK` for
background audio, `INTERNET`/`ACCESS_NETWORK_STATE` for authorized downloads
the user starts, and `WAKE_LOCK` for screen-off playback. Imported files use
Storage Access Framework grants; downloads live in app-private storage.
