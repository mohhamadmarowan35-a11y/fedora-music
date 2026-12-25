# Fedora Music

A free, open-source, **music-only** Android player for your own music library
and downloads you are authorized to make. No account, no ads, no analytics,
no tracking.

Fedora Music is derived from the open-source [Flow](https://github.com/Flow-Tube/Flow)
project (audited at commit `45e9e64`, 2026-12-25) and is licensed under the
**GNU General Public License v3.0** — see [LICENSE](LICENSE) and
[NOTICE.md](NOTICE.md). It is **not** affiliated with Fedora Linux or Red Hat,
and it does not use the Fedora Linux logo.

## What it does

- **Local music player** — scans the device library (MediaStore) and imports
  audio files you pick (Storage Access Framework). MP3, FLAC, AAC, WAV, OGG,
  M4A and other formats Media3 supports. Metadata, album artwork, browse by
  artist / album / genre / era / folder of origin (source).
- **Player** — Media3/ExoPlayer with a persistent `MediaSessionService`:
  play/pause, next/previous, seek, shuffle, repeat one/all, queue
  (add/remove/reorder), playback speed (0.5×–2×), background playback,
  lock-screen and notification controls, Bluetooth/headphone controls,
  audio-focus handling, pause on headphone unplug.
- **Mini player + full player** — artwork, progress slider, queue tab,
  synchronized lyrics tab (attach an `.lrc` file; lines highlight and are
  tap-to-seek), song info tab.
- **Library** — liked songs, playlists (create/add/remove/delete), albums,
  artists, recently played, local and downloaded collections. Playlists,
  favorites, history and the queue persist in Room across restarts.
- **Home / Search / Explore** — recently played, your favourites (most
  played), albums, artists, collections, new in library; search across
  songs/artists/albums/playlists with filters and saved search history;
  explore by genre, era, artist and album. Everything is computed from your
  real library — no fake catalogue data.
- **Authorized downloads** — download audio you own or have permission to
  download (your own files, a self-hosted server, a source that explicitly
  permits it) from a direct link, with progress, storage usage and delete.
  Downloaded songs play offline.
- **Settings** — theme (system / light / dark / OLED black), default playback
  speed, local scanning, file import, cache clearing, about.

## What it deliberately does not do

- No video of any kind: no video player, feed, shorts, subscriptions, PiP,
  casting, SponsorBlock or DeArrow.
- No unauthorized YouTube (or other service) audio extraction, MP3
  conversion, downloading, offline caching, authentication/DRM bypass, or
  BotGuard/PO-token circumvention. Flow's InnerTube extraction stack was
  **not** carried over; see [MUSIC_MIGRATION_PLAN.md](MUSIC_MIGRATION_PLAN.md).
- No account, no analytics, no hidden tracking, no hardcoded API keys.

## Identity

- App name: **Fedora Music**
- Application ID / namespace: `com.fedoramusic.app`
- Version: 1.0.0 (versionCode 1)
- minSdk 26 (Android 8.0), compileSdk 37, targetSdk 37 (Android 17)

## Documentation

- [ARCHITECTURE.md](ARCHITECTURE.md) — module/package structure and design
- [MUSIC_MIGRATION_PLAN.md](MUSIC_MIGRATION_PLAN.md) — Flow audit and the
  component-by-component extraction/migration report
- [ANDROID_17_COMPATIBILITY.md](ANDROID_17_COMPATIBILITY.md) — Android 17
  checklist, verified vs untested
- [BUILD_INSTRUCTIONS.md](BUILD_INSTRUCTIONS.md) — build, run, sign, update
- [NOTICE.md](NOTICE.md) — attribution and third-party notices

## License

GPL-3.0. If you distribute Fedora Music or a derivative, you must provide the
corresponding source code under the same license.
