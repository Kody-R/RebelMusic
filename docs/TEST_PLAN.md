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
