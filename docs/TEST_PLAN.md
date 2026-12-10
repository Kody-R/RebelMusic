# Release acceptance checklist

## Automated
- `bash tools/check-core.sh`: dependency-free core checks.
- `gradle :app:testDebugUnitTest`: core JUnit + MockWebServer tests (auth, query encoding, album/song/genre parsing, errors, playlist CRUD, duplicates, ratings, decade/multidisc metadata, cache roundtrip).
- `gradle :app:assembleDebug`: required build gate. Inspect GitHub artifacts.

## Device / server
1. Upgrade existing v0.1.0 install if signing key matches; verify stored credentials and theme. Otherwise fresh install and reconnect.
2. Connect to local Navidrome, then HTTPS remote. Try wrong password, wrong path, offline startup, invalid TLS. Verify no secret is logged.
3. Browse artists, albums, songs, genres and decades. Search quickly and page through large results. Verify multi-disc ordering and loaded-track filters.
4. Create, rename and delete a test playlist. Add duplicate songs, remove the correct index, and check externally modified playlist rejection. Compare favorites and ratings in the web UI.
5. Play MP3, FLAC, AAC and other available media in raw and transcoded quality. Seek, shuffle, repeat, enqueue, play next, move/remove tracks, clear queue, swipe artwork, test artwork errors and landscape.
6. Lock screen, use Bluetooth/headset controls, unplug headphones, take a phone call, background/foreground and test uninterrupted playback. Verify notification and audio focus.
7. Kill the app/service, reopen, verify queue and position restore paused. Verify no old account queue is restored after changing server/user.
8. Interrupt Wi-Fi during playback and reconnect; test alternate URL and retry limit, manual retry and pause cancellation. Test a transcoded stream with no range support. Change Wi-Fi/cellular quality, verify next tracks request expected cap.
9. Verify cache grows, evicts at limit, respects new limit after service restart; prefetch only on unmetered Wi-Fi; compare playback with cache and without; verify metadata fallback label and TTL.
10. Listen 30+ seconds and verify history; compare server frequent/recent albums. Test actual server rating support. Test a 1-hour background session and a large-library scroll; record memory/battery usage, not just subjective impressions.
11. Confirm no Android Auto/Chromecast features. File bugs with reproducible steps and first failing build or player error.

## v0.3.0 additional tests

1. CI unit tests and assembleDebug must pass before distributing APK. Run `bash tools/check-core.sh` with local Kotlin for pure JVM checks.
2. On Galaxy A16 or another Android 8+ device, compare DSP bypass and Flat at matched volumes. Test each preset, extreme gains, stereo left/right and mono; test 44.1/48/96 kHz inputs. Verify no clipping, audible artifacts or crashes with volume at a safe listening level.
3. Test playback with original MP3/FLAC, server transcoding, Wi-Fi/cellular handoff, offline retry, recovery, queue restore and headset removal. Check cache limits and two-track prefetching.
4. Verify contiguous live album tracks for gaps; note codec, server transcoding, sample rate and device. Do not treat crossfade as supported.
5. Confirm track and album ReplayGain with known tagged and untagged tracks. Verify actual decoded format and underrun counters. Check exported diagnostics contain no credentials.
6. Confirm synchronized/static/no-lyrics cases, foreground spectrum and screen-off sampling behavior. Test timed and end-of-track/album sleep, repeat/shuffle, queue edits, and Bluetooth/lockscreen control. Test volume recovery after timer cancellation.
7. Check portrait/landscape EQ and sleep screens, accessibility, background battery and memory during 4h playback.

## v0.4.0 radio device matrix (pending)

1. Tune Rebel FM and verify automatic refill with screen off / app backgrounded for at least 40 songs. Verify no duplicate upcoming track and queue trimming. Test a small library and an empty genre.
2. Tune genre/decade/artist stations, compare each selected song against Navidrome metadata. Test missing year, genre, playCount, favorites, multi-disc album ordering and strict custom filters.
3. Start another station or regular album during a refill, clear the queue, pause, change network and disconnect. Confirm stale results cannot append to the replacement queue. Verify timers pause normally. Reopen UI and check station status.
4. Create/edit/delete custom rules and restart process. Confirm account-specific station/history persistence and paused queue restoration without radio auto-tuning. Verify history threshold and account changes.
5. Connect to a configured direct HTTP(S) internet station; verify playback, background controls, retry, no song scrobble, no cache growth from live bytes, no live restore and rejection of playlist URLs. Confirm unsupported server returns a clear notice.
6. Repeat all v0.3.0 audio, lyrics, timer, recovery, artwork, playlist, and streaming regression tests. Validate both Wi-Fi and cellular, actual A16 resource use and Android API compatibility.

## v0.5.0 theme regression checklist (device execution pending)

- Fresh install defaults to Rebel Classic; upgrading an existing Dark/Light preference maps to Rebel Classic/Material Modern.
- Select all 13 gallery cards and verify selection survives process death; repeat while streaming and confirm no queue or playback interruption.
- Check Home, Library, Search, Playlists, Radio, Audio Lab, lyrics, diagnostics, sleep timer, queue, and settings in each theme.
- Verify contrast including error/disabled states, long track names, Android enlarged font and portrait/landscape layouts on a Galaxy A16 or equivalent.
- Check real track artwork and missing artwork; pause/resume cassette and vinyl motion, disable motion, navigate away and turn screen off.
- Test spectrum Bars/Line/Off, receiver needle response, seek/swipe, all transport buttons, and desktop/terminal upcoming queue selection.
- Run previous streaming, authentication, DSP, network recovery and radio tests; monitor CPU/battery with animation and spectrum enabled/disabled.

## v0.5.1 Independent player layouts

Run the per-theme device checklist in `PLAYER_LAYOUTS.md`. Verify previous/next swipe, queue, seek, favorite, all four tool routes and live radio behavior on all faces. Check rotation, large font size, narrow and wide layouts. Test animated cassette/vinyl with motion disabled, paused and playing.

## v0.5.2 visual refinement

Follow `VISUAL_REFINEMENT.md` for all-theme acceptance checks. Regression checks cover theme dimension mapping, progress bounds and non-finite spectrum data. Screenshot comparisons and device performance tests are manual and remain pending.

## v0.6.0 checks on device
- Visit Radio under light/dark and retro themes; confirm all station logos are legible, transparent and correctly mapped; tune a station, switch to normal playback, and test internet radio logo.
- Open Smart Music Library from Home, Search and Playlists; create/edit/delete a local rule, refresh, test combined filters, play and shuffle; test network loss.
- Let a song play through the existing qualifying checkpoint, refresh stats, compare period results and account isolation. Restart app and verify rule/event persistence. Check recommendation exclusions and empty results.
- Run Gradle 8.12.1 CI and all unit/API tests; confirm install and playback with existing credentials/settings.

## v0.7.0 release gates

- Run GitHub CI from clean checkout, confirm new Gradle/AGP/Kotlin combination resolves and all JUnit/mock HTTP tests pass; install APK. Validate upgrade/signing, credentials and old theme settings.
- Tune custom station, upload large/invalid/transparent images, replace logo, verify default fallback. Test favorite/unfavorite, launcher shortcut, station JSON export/import, invalid import and account isolation. Tune station, pause, kill process, reopen, verify paused restoration and refill after resume. Stop radio and verify no reactivation. Test strict repetition with small pool, multiple genres and whole-album order.
- Verify custom radio player, switch music player/queue/lyrics/audio tools, all 13 themes, portrait/landscape, accessibility and dark/light contrast. Test accent invalid and valid values, keep awake, mechanical animation toggle. Verify record arm tracks progress and control buttons act on actual queue.
- Use known stereo sine test tracks and silence; compare RMS and peaks, mono handling, limiter bypass, EQ override hierarchy, speed, track transitions and album fade behavior. Check timers and audio focus. No claim of calibrated VU or overlapping crossfade.
- Add/remove each launcher widget; test transport with screen off, app not open, paused restored queue, artwork fallback and refresh, favorite Quick Radio and pin shortcuts. Verify no unexpected app autostart or credentials in widget data.
- Scan a library with >500 candidates; verify matches beyond first 500, both rule modes, folder filter and cancel. Test empty or non-advancing server page; verify error rather than looping. Verify related artist endpoint unsupported case, random album discovery, chart and daily counts.
- Test pause/resume/seek/repeat scrobbling and network loss. Verify no new regression in radio and normal playback, cache, battery, background service and media notifications. Test malformed backup and import, confirm no credentials exported.
