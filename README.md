# RebelMusic v0.7.0 — Premium Listening Experience

Native Android streaming client for your own Navidrome server. Based on the actual v0.6.0 source. All 13 independent themes and 10 original radio logo resources remain present. No offline downloads, multi-server profiles, Android Auto, or Chromecast.

**Status:** source release; Android compilation and device validation are pending. Standalone Kotlin logic tests are not a substitute for the Android compiler or real playback testing.

## Build using GitHub Actions

1. Extract this ZIP and put the contents of the `RebelMusic_v0.7.0` folder in your repository root (not inside another project folder). Include hidden `.github`, `tools`, `app/src/main/res` and Gradle files.
2. Commit/push. Open Actions → **RebelMusic Android APK** → Run workflow.
3. CI installs Java 17, Gradle 8.14.8 and SDK 35, runs `:app:testDebugUnitTest`, then `:app:assembleDebug`.
4. On success, download `RebelMusic-v0.7.0-debug`, extract and install `app-debug.apk`. If installation rejects the signing key, the GitHub-hosted runner's debug key may differ from the installed build; do not uninstall until you understand what local settings will be lost. There is no complete app-data backup in this release.
5. For failures, expand the failed step and provide the first `e:` or `What went wrong:` error, not only the build summary.

Pinned build stack: Gradle 8.14.8, AGP 8.10.1, Kotlin/Compose compiler 2.2.21, Java 17, compile/target SDK 35, minimum 26. Media3 remains 1.6.1 to reduce playback API changes. Google-hosted Maven Central mirror and HTTP 429 retry remain enabled; `tools/gradle-ci.sh` retries only matching repository rate-limit failures. The Gradle lifecycle notice may still appear. No wrapper JAR/scripts are bundled; GitHub provisions Gradle explicitly. For local Android Studio use installed Gradle 8.14.8 or generate the official wrapper with `gradle wrapper --gradle-version 8.14.8`.

## Usage

- Connect to your existing Navidrome HTTP(S) endpoint (prefer HTTPS for remote streaming). No new server container required.
- Radio: favorite stations, recently tuned, custom logo upload, station JSON import/export, strict repeat exclusion and artist spacing, comma-separated genres and station EQ. Favorite stations can be pinned as launcher shortcuts. Tap the active station's Open radio player button or the radio mini-player for dedicated radio UI. The original independent music players remain accessible from its Music player button.
- Audio Lab: existing 10-band EQ plus soft limiter, playback speed, fade duration and manually selected output EQ profiles. A station preset overrides an output profile; when neither is selected, base Audio Lab settings apply. Stereo RMS/peak meters are visible in receiver/studio and fullscreen visualization screens when playing. Visualizer shortcut is in player tools.
- Android launcher: add RebelMusic Compact, Artwork or Quick Radio widgets through your launcher. Compact/artwork widgets use MediaController transport commands; Quick Radio opens the app to tune the selected favorite/default station. Artwork is best effort, fetched at small resolution only when an artwork widget exists; app icon fallback.
- Settings → Premium preferences: keep-screen-on, custom accent with contrast validation, export/restore four premium settings (fade, limiter, accent, screen-on). Existing settings/credentials remain in private app storage. Station definitions have a separate JSON export. Backups intentionally exclude passwords, tokens, media, history and imported images.
- Smart Music Library: all Navidrome search pages evaluated, up to 500 sorted results retained; choose all/any enabled rule, folder filter, album discovery and related artists (requires supported metadata). Listening calendar and top charts summarize local history.

## Validation

`bash tools/check-core.sh` with local Kotlin compiler runs standalone regression checks. CI runs JUnit and mock HTTP integration tests. See `docs/PREMIUM_EXPERIENCE.md` for feature details and limitations, `docs/VALIDATION.md` for verified checks, and `docs/TEST_PLAN.md` for device testing.

Not implemented: true overlapping crossfade, smart overlapping crossfade, station identification jingles, automatic active audio-route EQ selection, calibrated analog VU metering, full-app backup, and photorealistic asset pack. Existing Media3 lock-screen controls and notifications are retained; no new custom notification action layout. Live internet radio remains experimental; no HLS/playlist URL resolver. See the release matrix for partial features.
