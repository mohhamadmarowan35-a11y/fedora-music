# Fedora Music — Android 17 (API 37) Compatibility

## Build configuration

- `compileSdk = 37`, `targetSdk = 37`, `minSdk = 26` (Flow's minimum,
  preserved). No silent downgrade: the project config targets API 37.
- AGP 9.5.1, Gradle 9.9.2, Kotlin 2.4.10, JDK 21 — the same toolchain
  generation Flow itself uses (Flow: compileSdk 37 minor 1, targetSdk 36;
  Fedora Music raises targetSdk to 37).
- Android SDK platform `android-37.0` and `android-37.1` and build-tools
  37.0.0 were installed from Google's repository in the build environment,
  so API 37 compilation is genuinely available there.

## Checklist — implemented in code

- [x] compileSdk 37 / targetSdk 37 / minSdk 26
- [x] Media playback foreground service: `FOREGROUND_SERVICE` +
      `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, service declares
      `foregroundServiceType="mediaPlayback"`
- [x] `MediaSessionService` + `MediaSession` with session activity;
      lock-screen, notification, Bluetooth and headphone controls come from
      the platform media session
- [x] Notification permission (`POST_NOTIFICATIONS`) requested at runtime on
      Android 13+ alongside the audio permission
- [x] Granular media permission `READ_MEDIA_AUDIO` (Android 13+);
      `READ_EXTERNAL_STORAGE` capped at `maxSdkVersion=32`
- [x] Scoped storage: MediaStore queries + Storage Access Framework imports
      with persistable URI grants; downloads in app-private storage
- [x] Audio focus: ExoPlayer `handleAudioFocus=true` with
      `USAGE_MEDIA`/`CONTENT_TYPE_MUSIC`; pause on becoming noisy
      (headphone unplug)
- [x] Edge-to-edge UI (`enableEdgeToEdge`) with transparent system bars
- [x] Predictive back: `enableOnBackInvokedCallback="true"` on the activity
- [x] Splash screen via AndroidX core-splashscreen + window splash theme
- [x] Adaptive layout: navigation rail ≥720dp (tablets/foldables), bottom
      bar on phones; artwork sizing is constraint-based
- [x] No obsolete APIs; core library desugaring enabled for `java.time` etc.
      on minSdk 26
- [x] Backup/data-extraction rules declared; downloaded audio excluded from
      backup
- [x] Wake mode for screen-off playback; service stops when the task is
      removed and nothing is playing (battery-friendly)

## Verified in this environment

- SDK platform 37.0/37.1 + build-tools 37.0.0 installed and `aapt` runs.
- Kotlin sources pass a standalone Kotlin 2.4.10 compiler parse/type-check
  pass against `android.jar` (API 37): remaining diagnostics are unresolved
  AndroidX references expected without the Gradle dependency graph; no
  syntax errors.
- **Gradle assemble/test could not run in this environment**: the sandbox's
  network policy blocks the loopback TCP connection the Gradle daemon needs
  ("Other TCP connections is turned off"). See BUILD_INSTRUCTIONS.md for the
  one setting that unblocks it, then `./gradlew :app:assembleDebug` and
  `:app:testDebugUnitTest` are the verification commands. Until that run,
  treat the APK build as **not yet verified** — this document does not claim
  otherwise.

## Not tested (no emulator/device available here)

- [ ] Android version matrix: 8 (minSdk), 12, 13, 14, 15, 16, 17 devices
- [ ] Background/screen-off playback on a real device
- [ ] Notification and lock-screen controls on Android 17
- [ ] Bluetooth headphone controls and audio-focus interruptions (calls)
- [ ] Tablet and foldable layouts, posture changes
- [ ] Permission denial flows, storage permission revocation mid-scan
- [ ] Download interruption/resume behaviour on flaky networks
- [ ] Database migration (schema v1; first future migration must be tested)
- [ ] Battery behaviour over long listening sessions

Md's phone test is the first real-device verification; see the delivery
report for the suggested test order.
