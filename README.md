# RebelMusic v0.1.0

Native Android music streaming client for Navidrome and compatible Subsonic/OpenSubsonic servers. No additional server container is required. Written in Kotlin with Jetpack Compose, Material 3, Media3 ExoPlayer, OkHttp, and Coil.

## Quick start: build your APK on GitHub

1. Extract this ZIP. Open the `RebelMusic_v0.1.0` folder, which contains `settings.gradle.kts`, `app/` and `.github/`.
2. Create an empty GitHub repository, or use your existing empty RebelMusic repository. Upload **the contents** of this folder to the root (include the hidden `.github` directory). With Git installed:

   ```bash
   git init
   git add .
   git commit -m "RebelMusic v0.1.0"
   git branch -M main
   git remote add origin https://github.com/YOUR_USERNAME/YOUR_REPO.git
   git push -u origin main
   ```

3. Open the repository's **Actions** tab, select **RebelMusic Android APK**, then **Run workflow** (or open the run triggered by your push).
4. Once the workflow succeeds, open its Artifacts section, download `RebelMusic-v0.1.0-debug`, and extract `app-debug.apk`.
5. Transfer the APK to your Galaxy A16 or other Android device. Tap it in Files and authorize installation from that source if prompted. Disable that permission afterward if desired.

The workflow uses JDK 17, Gradle 8.11.1, Android SDK 35, runs the unit tests, and generates a debug APK. It needs no GitHub secrets. A debug APK is signed with a debug key; different CI machines may use different keys, so future builds can require uninstalling the prior debug build unless a persistent signing key is configured. Uninstalling erases local app settings. For a long-lived deployment, use a private persistent release signing key in a later release.

## Connect to Navidrome

- Verify Navidrome is running. Open its web UI from the phone's browser first.
- Launch RebelMusic. Enter a local server URL, such as `http://192.168.1.100:4533` (replace with your actual server address and port). Use your Navidrome account credentials, not your CasaOS login unless they happen to be the same.
- Optionally enter an HTTPS remote address, e.g. `https://music.example.com`. A reverse-proxy subpath such as `https://example.com/music` is supported. Do not append `/rest` or `/rest/ping.view`.
- Choose local or remote using the switch. The first version does not automatically switch networks. Original quality requests untranscoded audio; capped quality requests a maximum bitrate, with actual transcoding controlled by the server.
- If using cleartext HTTP on your trusted LAN, acknowledge the warning. Use trusted HTTPS for remote access. Never expose Navidrome to the public internet over HTTP. Self-signed or otherwise untrusted certificates are not bypassed.
- Tap **Connect to server**. The application tests `ping`, saves the successful configuration, and opens the home screen.

### Navidrome on CasaOS

Use the host IP and Navidrome's published port (often 4533; verify in the CasaOS application settings). Do not use `localhost` from the phone: it refers to the phone itself. A `.local` name may not resolve reliably on every Android/network setup; the LAN IP is the simplest first test. For remote access, configure a valid HTTPS reverse proxy or private VPN and use its reachable address. Ensure the proxy forwards the original path and query string and supports long-lived audio streaming/range requests. No server-side code changes are required for a normal Navidrome installation.

## Features

- Connection wizard and settings: local/remote URLs, test-and-save, quality selection, encrypted saved password, disconnect.
- Home: recently added albums and recently played albums reported by the server.
- Library: artists, albums, tracks and genres; album and artist details; album sort modes; paged albums and songs; search.
- Player: album artwork, mini-player, play/pause, next/previous, scrubbing, shuffle, repeat, queue management, add-to-queue, buffering and retry feedback.
- Media3 foreground media service, audio focus, headphone-disconnect handling, background audio, system notification and media-session controls (Bluetooth/lock screen subject to device testing).
- Persistent dark/light appearance; portrait and landscape player; adaptive album grid.

## Local development

Install Android Studio with SDK platform 35/build-tools 35.0.0 and JDK 17. Open this project root. The pinned build versions are AGP 8.9.2, Kotlin 2.1.20, Gradle 8.11.1. Use a local Gradle 8.11.1 installation or generate an official wrapper using that installation:

```sh
gradle wrapper --gradle-version 8.11.1 --distribution-type bin
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Windows PowerShell (after wrapper generation): ` .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug `.

**Wrapper note:** `gradle/wrapper/gradle-wrapper.properties` is included for configuration only. The official wrapper JAR and launchers could not be generated in the source-generation environment; use the commands above or the CI workflow, which provisions the pinned Gradle version independently. Do not download wrapper JARs from untrusted sites. Android Studio can also select a local Gradle distribution from its Gradle settings.

Install via Android Studio's Run button or `adb install -r app/build/outputs/apk/debug/app-debug.apk` (matching signing key required for an update).

## Tests and verification status

- `tools/check-core.sh` (Kotlin CLI/JDK): six checks, all passed during source generation.
- Kotlin PSI parser: all Kotlin and Gradle Kotlin source files checked for syntax; see `docs/VALIDATION.md`.
- Eleven JUnit tests are included (six core, five HTTP/JSON tests using MockWebServer); the GitHub workflow runs these before generating the APK.
- Full Android compilation, instrumented playback, and connection to a real Navidrome instance have not been tested here. No APK is supplied in this ZIP. See `docs/TEST_PLAN.md` for device acceptance tests.

## Current boundaries

This is an initial source release. Saved credentials and appearance persist, but queue and browsing state are not persisted across service/process termination. Playback can continue with the activity closed while the service is running. Search returns up to 30 matching artists/albums per request with song pagination; artist lists are fetched from the server as a single response. No offline downloads, playlist editing, favorites sync, scrobbling, lyrics, equalizer, Android Auto, Chromecast, or automatic server switching yet. Recently played albums reflect existing Navidrome history; this version does not submit play counts/scrobbles. Format support depends on Android decoding and Navidrome transcoding. The app is not an official Navidrome client.

## Security

The password is encrypted with AES-GCM using an Android Keystore key. Subsonic-compatible requests carry a salted MD5 authentication token instead of the plaintext password. Treat tokens and generated stream/artwork URLs as credentials: do not log or share them. HTTP offers no transport confidentiality. Authentication tokens can appear in server/proxy access logs; configure those logs appropriately. TLS certificate checking is not disabled. Device backup is disabled in the manifest. The app does not request external file access.

See [architecture](docs/ARCHITECTURE.md), [test plan](docs/TEST_PLAN.md), [validation](docs/VALIDATION.md), and [changelog](CHANGELOG.md).
