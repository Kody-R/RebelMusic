# RebelMusic v0.6.0 — Smart Music Library & Radio Branding

## New in v0.6.0

The Radio screen now uses ten original station logos, packaged as transparent 512 × 512 WebP resources. Decade presets share the Decade Radio badge; artist, genre, custom and direct internet stations use their category badge. Active radio and the mini-player also use the station logo. All 13 independent themes remain intact.

Open **Smart Music Library → Explore** on Home, Search or Playlists. Create local smart rules, combine title/artist/album, genre, year, rating, favorite and format filters, refresh results, and play or shuffle the mix. Recommendations prioritize familiar artists among sampled unplayed tracks. Listening insights summarize qualifying local plays since this release (7 days, 30 days, this year, or all retained history), with a basic Rewind report. No external recommendation service is needed. See `docs/SMART_LIBRARY.md` for limits.

Gradle 8.12.1 replaces 8.11.1 in CI and wrapper properties; Kotlin, AGP and Media3 remain pinned. The Gradle warning may persist because 8.12.1 is not the newest release. Full Android compilation and runtime checks are pending.


## New in v0.5.2

All thirteen independent players retain their layouts and functionality, with refined Material color roles, panel shapes, spacing, typography, transport controls, artwork frames, equipment graphics and themed queue previews. Native Canvas equipment artwork includes layered metallic surfaces, detailed screw heads and knobs, cassette tape reels and a turntable with record grooves. Home, Radio, Library, queue, mini-player and Audio Lab now use coordinated surface treatments. Missing covers display original generated vector art. Open the theme gallery as before to switch styles. See `docs/VISUAL_REFINEMENT.md` for details. Full Android compilation and physical-device visual checks are pending.

## Previous release: v0.5.1

The 13 existing themes now dispatch to independent Now Playing compositions, rather than a single artwork-and-controls stack. Each screen places shared functional controls in its own order and panels. The theme catalog and preferences remain compatible with v0.5.0. No playback service, DSP, radio, or server API changes are included. See `docs/PLAYER_LAYOUTS.md` for the theme-by-theme design, limitations, and validation plan. All screens scroll vertically and use a two-column arrangement at 650 dp of available width. This is a native source release; Android compilation and device testing are pending.


13 native themes: tap the palette icon on the library toolbar, or open Settings > Appearance > Visual themes. Tap a preview to apply immediately; use the Back button to return to browsing. The existing audio session is not restarted. Mechanical animations can be disabled in the gallery. Existing Dark/Light preferences resolve to Rebel Classic/Material Modern. See [theme architecture](docs/VISUAL_THEMES.md).

## Previous release: Radio & Music Discovery

Native Android / Navidrome source preview based on v0.3.0. Same application ID, Android 8.0+, target SDK 35. No additional server or subscription. Android Auto and Chromecast are excluded.

## Radio quick start

Open **Radio** in the bottom navigation bar. Choose Rebel FM, Favorites FM, Forgotten Favorites, Deep Cuts, Album Radio, or a decade preset. Browse artist, genre and decade stations using the filters. **New** creates a local custom station with optional genre, decade, exact artist name, minimum rating and starred-only rules. Tap **Play** to replace the queue with the station. Stop radio to stop replenishment while retaining the queue. Ordinary album/song playback stops the station. Use the mini-player to access Now Playing, Audio Lab, lyrics and the queue. Settings are now in the top-right toolbar.

The service replenishes the queue when at most four tracks remain, including when the UI is closed. Album Radio queues a complete album in disc/track order. Radio history and custom stations persist per server account; the normal queue restores paused after process death, but continuous radio must be tuned again. History represents locally observed plays (approximately 30 seconds of playback), not all server listening activity. Empty or exhausted station samples are retried with a 30-second cooldown. See `docs/RADIO_ENGINE.md` for the exact rules and limitations.

Server internet stations can be played directly when they point to a compatible HTTP(S) audio stream (e.g. MP3, AAC, Ogg). Playlist URLs and HLS/DASH are not supported. Live streams bypass the normal song cache, are not scrobbled, and are not restored after process death. No station jingles are included yet.

## Build and test

Upload the contents of the extracted project (including hidden `.github` and `tools`) to the repository root. Run **RebelMusic Android APK**. Download `RebelMusic-v0.6.0-debug` after successful CI. Existing Maven Central mirror, Gradle 8.12.1, AGP 8.9.2, JDK 17, SDK 35, two workers and HTTP 429 retry policy are retained. Run `bash tools/check-core.sh` with a local Kotlin compiler for standalone core checks. Full Android compilation and actual Navidrome/device tests remain pending. No official wrapper JAR is bundled; CI installs Gradle explicitly. See `docs/VALIDATION.md` and `docs/TEST_PLAN.md`.

---

## Retained v0.3.0 audio and original setup reference

# RebelMusic v0.3.0 — Advanced Audio Experience

Native Android streaming for Navidrome. This is a source preview built on the complete v0.2.0 source tree, **not a verified APK**. Read `docs/AUDIO_ENGINE.md` and `docs/VALIDATION.md` for implementation status and limits.

## New in v0.3.0

From Now Playing, open **EQ**, **Lyrics**, **Sleep** or **Signal path**. Audio Lab offers 16 presets, custom presets, 10 peaking bands, preamp, bass/treble, ReplayGain (when provided), mono, stereo balance, clipping headroom and DSP bypass. DSP defaults off. The 16-bit PCM path does not guarantee bit-perfect or high-resolution output. Soft start/end fades are distinct from crossfade: true overlapping crossfade is deliberately deferred. Media3 gapless transitions remain best effort. Buffer preset and cache size changes apply after service restart. Spectrum is calculated from PCM and only sampled when the player UI is visible in the foreground. The sleep timer is in-memory and not restored after process death.

## Build

Extract the project; commit all files including `.github/` and `tools/` to GitHub. Run **RebelMusic Android APK**. Artifact: `RebelMusic-v0.6.0-debug`. CI provisions JDK 17, Gradle 8.12.1 and SDK 35, runs unit/API tests before APK assembly. Both plugin and dependency repositories prioritize the Google-hosted Central mirror; workers limited to two. The CI helper retries only when logs show HTTP 429, up to three attempts. No secrets needed for debug builds. No Android Auto or Chromecast. The official wrapper JAR is not bundled; use installed Gradle or CI.

Original v0.2.0 setup and usage reference (version labels updated):

# RebelMusic v0.3.0 — Advanced Audio Experience

Native Kotlin / Jetpack Compose Android streaming client for Navidrome and compatible Subsonic servers. No extra server, Android Auto, Chromecast, or account service. Based on the original v0.1.0 project; same application ID (`com.rebelmusic.app`), min SDK 26, compile/target SDK 35. Existing Keystore-backed server credentials and theme settings are retained. Version code 4.

## Build the APK (recommended)

1. Extract this ZIP and upload the contents of `RebelMusic_v0.5.1` to your repository root. Include `.github/workflows/android.yml`, `app`, `gradle`, and both Gradle Kotlin build files. Do not nest the project inside a second folder in the repository.
2. If upgrading an existing repo, replace the old source files and old workflow; keep the `.git` directory. Commit and push.
3. Go to Actions > RebelMusic Android APK > Run workflow. GitHub-hosted Ubuntu 24.04 provisions JDK 17 and Gradle 8.12.1, then finds SDK Manager from Android SDK's command-line tools (not just PATH). Tests run before APK compilation. The workflow prints Java/Gradle versions and full stack traces.
4. Download `RebelMusic-v0.6.0-debug` from the successful run's Artifacts. Extract the APK and install it on your device. Android requires permission to install from your chosen file manager. The debug signing key on a fresh CI runner may differ from your prior APK; if Android refuses an update, back up any needed settings before uninstalling/reinstalling. No GitHub secrets needed.

**Build status:** The project has not been compiled with the Android SDK here. Standalone Kotlin checks and grammar checks passed; GitHub Actions is the first full build gate. See `docs/VALIDATION.md`.

### Local Android Studio / CLI

Open the extracted project folder. Use JDK 17, SDK 35, build-tools 35.0.0, and Gradle 8.12.1. Android Studio should use that installed Gradle distribution. This source ZIP retains wrapper properties but does not include a wrapper JAR or scripts. To build from a terminal with Gradle installed on PATH:

```sh
gradle --version
gradle :app:testDebugUnitTest :app:assembleDebug --stacktrace
```

Generate the official wrapper locally if desired: `gradle wrapper --gradle-version 8.12.1`. The APK is at `app/build/outputs/apk/debug/app-debug.apk`. Never commit a real server password or private signing key.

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
