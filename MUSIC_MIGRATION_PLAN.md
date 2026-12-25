# Fedora Music — Music Extraction & Migration Report

Source audited: **Flow** (`github.com/Flow-Tube/Flow`), commit
`45e9e64a2be9f3eca65df759ab7e2f4b67d3c5af` (2026-12-25), cloned locally for
audit. Md explicitly approved building Fedora Music from Flow code on
2026-12-25. Fedora Music is GPL-3.0, like Flow.

## 1. What the audit found

- Single `:app` module + `:benchmark`; package `io.github.aedev.flow`;
  version 3.0.5; minSdk 26; compileSdk 37 (minor 1); targetSdk 36;
  AGP 9.5.1, Kotlin 2.4.10, Media3 1.11.0, Compose Material 3, Hilt, Room,
  DataStore, Coil; flavors `github` (updater) and `foss`.
- `app/src/main`: 3,159 files, 2,844 Kotlin. Top packages: `ui` 1,398,
  `data` 622, `player` 299, `innertube` 166, `sync2` 105, `utils` 60,
  `widget` 52, `service` 25.
- **Music and video engines are separate**: music is
  `player/EnhancedMusicPlayerManager.kt` (MediaController client) →
  `service/Media3MusicService.kt` (MediaLibraryService, own ExoPlayer).
  Video is `player/EnhancedPlayerManager.kt` + `GlobalPlayerState` +
  `service/VideoPlayerService.kt`. Music screens/manager/service contain zero
  references to the video manager/state (grep-verified during audit).
- **But the shell is shared**: `MainActivity`, `FlowApp`, `FlowNavigation`,
  player overlays, the Room database (v36, 24 mixed music+video entities,
  15 DAOs), the central DataStore preferences, library/downloads/history/
  playlist screens and `ui/components/shared` (197 files) all mix music and
  video.
- **Online music depends on extraction**: `Media3MusicService` imports
  `YouTube`, `YouTubeMusicService`, `YouTubeHttpDataSource` and
  `WebPoTokenSession`. Flow's extraction stack is its own InnerTube client
  (`innertube/` 166 files), `player/stream`, `player/resolver`,
  `player/datasource`, `player/sabr`, cipher/signature solvers
  (`utils/cipher` + JS assets) and PO-token/BotGuard handling
  (`utils/potoken` + `assets/po_token.html`). There is no NewPipeExtractor
  dependency; "NewPipe" appears only for import/export compatibility.
- Video-only surface: video player UI (~251 files), home feed, shorts,
  subscriptions, channel/categories, PiP helper, SponsorBlock (58 referencing
  files), DeArrow (20), TV activity + `ui/tv`, video downloader
  (`data/video` 85 files; download tables shared with music), DLNA casting
  (also used by music), Discord presence, device sync (`sync2`), app lock,
  widgets, in-app updater.
- Manifest: 22 permissions, 4 activities + 34 aliases, 5 services,
  16 receivers, 2 providers, YouTube/Piped deep links, `READ_MEDIA_VIDEO`,
  `SYSTEM_ALERT_WINDOW`, Leanback/TV.
- Tests: 1,487 files under `app/src/test`, mirroring main packages.

## 2. Migration decision (and why)

Two routes were considered:

1. **Fork-and-strip Flow in place** — rename the package across ~2,800 files,
   excise video in stages, and remove the InnerTube extraction stack that
   online music playback depends on. After removing extraction, the fork's
   remaining working feature set is local playback — but it would still carry
   the shared shell, mixed database/settings, sync, Discord, widgets, updater
   and thousands of files of dead or disabled code, with a long tail of
   compile errors to burn down on a low-RAM build machine.
2. **Clean independent implementation on Flow's exact toolchain/stack** —
   preserve the *music system design* (separate music engine, MediaSession
   service, queue/lyrics/library model), reuse Flow's verified dependency
   versions and build configuration approach, keep GPL-3.0 and attribution,
   and implement the music-only feature set directly with no video or
   extraction code at all.

Route 2 was taken. It is the honest trade-off: **Fedora Music does not contain
copied Flow source files**; it is a derivative in design, stack and license,
built after a full audit of Flow's music system. The component mapping below
shows, for every music component, the Flow original, what Fedora Music
implements instead, and what was removed. Nothing in Fedora Music depends on
unauthorized extraction, and there is no video code to leak back in.

## 3. Component-by-component mapping

| # | Flow original | Fedora Music implementation | Modifications / removed dependencies |
|---|---|---|---|
| 1 | `service/Media3MusicService.kt` (MediaLibraryService + ExoPlayer, InnerTube-backed stream resolution) | `player/PlaybackService.kt` — `MediaSessionService`, one ExoPlayer, media notification, session activity | Stream resolution removed entirely; player only plays local/imported/authorized-download URIs. No `YouTube*`, no PO-token session. |
| 2 | `player/EnhancedMusicPlayerManager.kt` (MediaController client, 1Hz state, queue) | `player/PlayerController.kt` — MediaController client, `PlaybackState` StateFlow, queue add/remove/reorder, shuffle/repeat/speed | Simplified to the music transport surface; state polling 500ms in ViewModel; queue persisted to Room. |
| 3 | Music queue UI (`ui/components/musicplayer/queue`, 10 files) | Queue tab in full player (`ui/PlayerUi.kt`) with move up/down, remove, tap-to-play | Reorder via buttons (accessible) instead of drag. |
| 4 | Mini player (9 files) / full player (43 files) | `MiniPlayer` + `FullPlayerSheet` in `ui/PlayerUi.kt`: artwork, slider, transport, shuffle/repeat, speed chips, queue/lyrics/info tabs | Original Material 3 design, original palette; no Flow branding, no ambient blur surfaces. |
| 5 | Lyrics (38 data files, many online providers) + lyrics UI (38 files) | `LyricsProvider` seam + LRC parser (`core/Providers.kt`), attach `.lrc` per song, synchronized highlighting, tap-to-seek | Online lyrics providers not carried over (terms/availability); local synced lyrics only. |
| 6 | Local media (25 files) | `MusicRepository.scanDeviceLibrary()` (MediaStore) + `importFiles()` (SAF) with metadata/artwork extraction | Scoped-storage compliant; `READ_MEDIA_AUDIO` on Android 13+. |
| 7 | Downloads (shared music/video tables, tag writers) | `DownloadProvider` + authorized-download manager in `MusicRepository`: direct-link download, progress in Room, storage usage, delete | Video downloads gone; YouTube downloading impossible by design; user must confirm rights in UI. |
| 8 | Room v36, 24 mixed entities / 15 DAOs | Music-only schema v1: Song/Artist/Album/Playlist/PlaylistSong/LikedSong/ListeningHistory/Download/Queue + DAOs | All video entities removed; fresh schema (no Flow data migration); FKs + cascade deletes; explicit-migration policy. |
| 9 | DataStore `flow_preferences` + ~15 stores (mixed) | One DataStore: theme, default speed, search history, last scan | Video/settings clutter removed. |
| 10 | Music search/home/library screens (InnerTube catalogue) | Home/Search/Explore/Library computed from the real local library (recent, most-played, albums, artists, genres, eras, collections) | No online catalogue; no fake trending data presented as real. Provider interfaces ready for an authorized catalog/self-hosted server. |
| 11 | Playlists/favorites/history (mixed screens) | Library tabs + playlist detail, liked songs, listening history, play counts | Persist in Room; survive restart. |
| 12 | Music settings | Settings screen: theme incl. OLED, default speed, scan/import, cache, about | Video settings removed. |
| 13 | Background playback, notification, lock screen | MediaSession + `mediaPlayback` foreground service + notification permission flow | Same platform mechanisms Flow used, reimplemented cleanly. |
| 14 | Hilt DI, Coil artwork, Navigation Compose | Same stack and versions as Flow | — |
| 15 | Widgets, Discord, device sync, app lock, updater, DLNA casting | **Not carried over** | Out of scope for a focused music player; documented here rather than silently dropped. Casting was DLNA-only in Flow (Chromecast was a stub). |

## 4. Removed entirely (verified by grep in Fedora Music source)

Video player/feed/shorts/subscriptions/history/downloads, resolution
selection, chapters, subtitles, PiP, casting, SponsorBlock, DeArrow, TV,
YouTube/Piped deep links, InnerTube client, stream resolver, SABR, cipher/
signature solvers, PO-token/BotGuard handling, visitor-data minting, Discord,
device sync, updater. A grep for
`youtube|innertube|newpipe|piped|sponsorblock|dearrow|shorts|video|cast|potoken|botguard`
over `app/src/main` returns only three explanatory comments/UI strings stating
these are **not** supported. No Flow package name, application ID or branding
appears anywhere in the app.

## 5. Legal limitations applied

- No unauthorized YouTube audio extraction, MP3 conversion, downloading or
  offline caching; no auth/DRM bypass; no BotGuard/PO-token circumvention;
  no unauthorized background playback of third-party content.
- Because Flow's online music catalogue/playback relied on that extraction
  stack, Fedora Music ships **without an online catalogue**. Music comes from
  the device library, imported files, and downloads the user confirms they
  are authorized to make. The provider interfaces
  (`MusicCatalogProvider`, `MusicSearchProvider`, `MusicMetadataProvider`,
  `AudioPlaybackProvider`, `LyricsProvider`, `LocalMusicProvider`,
  `DownloadProvider`) are the seam for a future authorized provider or
  self-hosted server.
- GPL-3.0 preserved (LICENSE copied from Flow); attribution in NOTICE.md.
  Fedora Music must not be presented as proprietary/closed-source.
- Original icon and palette; no Fedora Linux logo, no implied Red Hat
  affiliation. The name "Fedora" is also a Red Hat trademark — before public
  distribution, trademark permission should be verified; this build is for
  personal use.

## 6. Identity changes

Name Fedora Music; `applicationId`/`namespace` `com.fedoramusic.app`; original
adaptive icon (amber quaver + teal sound bars on indigo); splash screen;
original Material 3 palette (indigo/teal/amber) with light/dark/OLED themes;
new navigation (Home/Search/Explore/Library/Downloads/Settings); version
1.0.0; release build type with minify/shrink and documented signing steps.
