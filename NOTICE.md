# Notices and attribution

Fedora Music is free software licensed under the **GNU General Public
License v3.0** (see [LICENSE](LICENSE)).

## Flow

Fedora Music was created after auditing the open-source **Flow** Android app
(https://github.com/Flow-Tube/Flow, commit `45e9e64`, 2026-12-25), which is
also GPL-3.0. Fedora Music preserves Flow's music-system design (separate
music engine, MediaSession playback service, queue/lyrics/library model),
its toolchain and dependency versions, and its license. The
component-by-component mapping, including everything that was removed (all
video functionality and the InnerTube extraction stack), is documented in
[MUSIC_MIGRATION_PLAN.md](MUSIC_MIGRATION_PLAN.md). Thanks to the Flow
contributors.

## Trademarks

"Fedora" and the Fedora logo are trademarks of Red Hat, Inc. Fedora Music is
an independent personal project, is **not affiliated with Fedora Linux or
Red Hat**, and does not use the Fedora Linux logo. Verify trademark
permission before any public distribution under this name. "YouTube" is a
trademark of Google LLC; Fedora Music is not affiliated with YouTube and does
not extract or download YouTube content.

## Third-party libraries

Fedora Music builds on open-source libraries, each under its own license
(Apache License 2.0 unless noted): Kotlin, Jetpack Compose and Material 3,
AndroidX Media3 (ExoPlayer), Room, DataStore, Lifecycle, Navigation Compose,
Hilt/Dagger, Coil, kotlinx.coroutines, and the Android Gradle Plugin. Their
licenses are available from their respective projects and are included in the
built APK's dependency metadata where applicable.
