# RebelMusic v0.2.0 — Personal Music Experience

Native Kotlin / Jetpack Compose Android streaming client for Navidrome and compatible Subsonic servers. No extra server, Android Auto, Chromecast, or account service. Based on the original v0.1.0 project; same application ID (`com.rebelmusic.app`), min SDK 26, compile/target SDK 35. Existing Keystore-backed server credentials and theme settings are retained. Version code 2.

## Build the APK (recommended)

1. Extract this ZIP and upload the contents of `RebelMusic_v0.2.0` to your repository root. Include `.github/workflows/android.yml`, `app`, `gradle`, and both Gradle Kotlin build files. Do not nest the project inside a second folder in the repository.
2. If upgrading an existing repo, replace the old source files and old workflow; keep the `.git` directory. Commit and push.
3. Go to Actions > RebelMusic Android APK > Run workflow. GitHub-hosted Ubuntu 24.04 provisions JDK 17 and Gradle 8.11.1, then finds SDK Manager from Android SDK's command-line tools (not just PATH). Tests run before APK compilation. The workflow prints Java/Gradle versions and full stack traces.
4. Download `RebelMusic-v0.2.0-debug` from the successful run's Artifacts. Extract the APK and install it on your device. Android requires permission to install from your chosen file manager. The debug signing key on a fresh CI runner may differ from your prior APK; if Android refuses an update, back up any needed settings before uninstalling/reinstalling. No GitHub secrets needed.

**Build status:** The project has not been compiled with the Android SDK here. Standalone Kotlin checks and grammar checks passed; GitHub Actions is the first full build gate. See `docs/VALIDATION.md`.

### Local Android Studio / CLI

Open the extracted project folder. Use JDK 17, SDK 35, build-tools 35.0.0, and Gradle 8.11.1. Android Studio should use that installed Gradle distribution. This source ZIP retains wrapper properties but does not include a wrapper JAR or scripts. To build from a terminal with Gradle installed on PATH:

```sh
gradle --version
gradle :app:testDebugUnitTest :app:assembleDebug --stacktrace
```

Generate the official wrapper locally if desired: `gradle wrapper --gradle-version 8.11.1`. The APK is at `app/build/outputs/apk/debug/app-debug.apk`. Never commit a real server password or private signing key.

## Connect

- Local URL example: `http://192.168.1.100:4533` (acknowledge cleartext only on a trusted network).
- Optional remote URL example: `https://music.example.com` (valid TLS certificate). The two addresses must point to the SAME Navidrome library and user account. Do not put credentials in URLs. Automatic remote fallback only accepts HTTPS remote URLs; local HTTP requires the connection screen acknowledgment.
- Enter your normal Navidrome username/password. The app uses Subsonic salted token authentication; passwords are encrypted at rest with Android Keystore. Choose Wi-Fi and cellular quality, then connect. Original requests the raw source; capped quality requests server transcoding. Actual format depends on server transcoding configuration.

## Use the app

- Home: recently added, recently played, and most played albums; quick Favorites/Playlists buttons and recent-track history. Enable/disable the three album sections in Settings.
- Library: albums, artists, songs, genres, favorites, decade ranges; album sorting and filter/sort loaded tracks. Album tracks are ordered by disc and track. Use Load more for paginated lists. Search debounces input by 350 ms.
- Playlists: create, browse, rename, delete; use a track's three-dot menu to add to a playlist or remove from the current one. Removal checks the current server entry first. Server ownership rules apply. Playlist track reordering is not included.
- Favorites and ratings: use track menus and album/artist detail actions. Track and album ratings support 0 (clear) to 5. Server implementations may reject unsupported album rating operations; errors are shown rather than fabricated locally.
- Now Playing: album-art-derived background, swipe artwork left/right to skip, source codec/bitrate and requested quality, track actions, queue. Queue: play next, append, move up/down, remove, clear, select; shuffle and repeat.
- Mini-player: stays visible while browsing and shows playback progress. System playback controls, background playback, audio focus and noisy-headphone handling are retained.
- Recovery: service retries I/O playback errors up to four times with backoff; attempts alternate URL when configured. Pausing cancels pending retries. If retries exhaust, use Retry in the player. Tracks and position are saved periodically and on changes; restoration is paused (press Play to resume). Original position is best effort for streams without seek/range support.
- Streaming: LRU cache 64–2048 MiB; changed limit takes effect after playback service restart. Prefetches up to 512 KiB of the next track on unmetered Wi-Fi. Cache eviction is automatic; this is not an offline-download manager. Network quality applies when constructing queues, restoring, retrying, and refreshing noncurrent items on network changes. A currently playing track is not forcibly interrupted just to change bitrate.
- Diagnostics: player state, retry count, audio HTTP bytes, rolling transfer rate (not audio codec bitrate), cache space. Counters reset when the process restarts. These do not include all metadata/artwork traffic.
- Recent tracks: local account-scoped history of up to 200 distinct tracks observed playing for about 30 seconds; sends a best-effort Subsonic scrobble. Recent/frequent album rails are server-provided. Short tracks and offline scrobbles are not guaranteed to appear.

## Security and troubleshooting

Remote HTTP is discouraged; prefer HTTPS. Stream URLs contain salted tokens and should never be copied into public logs. Cached audio and metadata are private application files, not separately encrypted. Clearing Android app storage removes them and credentials. Disconnect stops playback and forgets credentials; cache entries may remain until evicted or app storage is cleared. Do not use a shared or untrusted device for private libraries.

If GitHub fails with exit 127, open the exact failed step. The workflow now checks Gradle and SDK Manager separately. If dependencies or Kotlin compilation fail, copy the complete first error and stack trace. If playback fails, verify the Navidrome URL, account, server transcoder, certificate and connectivity; try Original or a lower cap.

## Validation and known limits

See `docs/TEST_PLAN.md` and `docs/VALIDATION.md`. This is a source-level implementation, not a device-certified build. Full seamless failover, transcoded stream seeking, server-specific album ratings, background recovery, and battery/memory improvements need physical-device testing. No Android Auto or Chromecast integration, no offline download manager. Large libraries use paging and lazy UI; track filtering applies to loaded data, not every song on the server. Cached responses expire after seven days and are bounded to 32 MiB. API mutation requests are not automatically replayed to avoid duplicate changes.
