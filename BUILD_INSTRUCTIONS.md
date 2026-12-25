# Fedora Music — Build Instructions

## Requirements (all free)

- JDK 21 (e.g. Eclipse Temurin 21)
- Android SDK with platform **android-37** (37.0 or 37.1) and build-tools 37
- Android Studio (current) **or** the Gradle wrapper in this repo
  (Gradle 9.9.2, AGP 9.5.1, Kotlin 2.4.10)

No accounts, payments or API keys are needed to build or run Fedora Music.

## Open in Android Studio

1. Open Android Studio → **Open** → select the `fedora-music` folder.
2. Let Gradle sync finish (it downloads dependencies from Google Maven and
   Maven Central).
3. Create/select a device or emulator (Android 8.0 / API 26 or newer;
   API 37 to test Android 17 behaviour).
4. Run the `app` configuration.

## Build from the command line

```bash
cd fedora-music
export JAVA_HOME=/path/to/jdk21
export ANDROID_HOME=/path/to/android-sdk
./gradlew :app:assembleDebug        # debug APK
./gradlew :app:testDebugUnitTest    # unit tests
```

Debug APK output:
`app/build/outputs/apk/debug/app-debug.apk`
(package `com.fedoramusic.app`, label "Fedora Music").

Install on a connected phone:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Note for the Muse build environment

In Md's Muse workspace the toolchain lives under `~/workspace/tools/`
(Temurin JDK 21, Android SDK with platforms 37.0/37.1, build-tools 37.0.0,
Gradle 9.9.2). The sandbox network policy currently blocks the loopback TCP
connection the Gradle daemon uses, so Gradle builds fail with
"Could not connect to the Gradle daemon / Peer did not prove it holds the
expected connection token". To unblock: Muse **Settings → Permissions →
Direct network protocols → switch `other_tcp` from Deny to Ask**, then approve
the connection when the build runs. After that,
`~/workspace/fedora-music-work/build-fedora.sh :app:assembleDebug` builds the
APK (the script wires the local toolchain and proxy from the environment;
it stores no secrets).

## Signed release build

No release keystore is bundled (never commit one). To create a signed
release:

1. Generate a keystore once and keep it safe and private:
   `keytool -genkeypair -v -keystore fedora-music.keystore -alias fedora -keyalg RSA -keysize 2048 -validity 10000`
2. Add signing config reading passwords from `local.properties` or CI
   secrets (not from git), pointing at that keystore.
3. Build: `./gradlew :app:assembleRelease` (minify + resource shrinking are
   already enabled) or `:app:bundleRelease` for an AAB.
4. Verify: `apksigner verify --print-certs app/build/outputs/apk/release/*.apk`

Losing the keystore means future updates cannot install over existing
installs — back it up somewhere private.

## Updating the app

- Bump `versionCode` (and `versionName`) in `app/build.gradle.kts` for every
  release; keep the same `applicationId` and signing key so updates install
  in place and keep user data (playlists, favorites, history).
- If the Room schema changes, bump the database version and ship an explicit
  migration — do not use destructive migration, or users lose playlists.
- Because Fedora Music is GPL-3.0, publish the corresponding source for every
  distributed build.

## Project layout

See [ARCHITECTURE.md](ARCHITECTURE.md). Source is a single `:app` module with
layered packages (`core`, `data`, `player`, `di`, `ui`).
