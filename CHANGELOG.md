# Changelog

## v0.2.0 — Personal Music Experience
- Built on v0.1.0, same application ID and encrypted credential store.
- Added service-level playback retries, queue/position persistence, Wi-Fi next-track prefetch, audio LRU cache and playback diagnostics.
- Added playlists, favorites, ratings, local recent-track history and server scrobbling; recent/frequent album rails, genre/decade browsing, multi-disc ordering, loaded-track filters and debounced search.
- Added bounded persistent metadata response cache, endpoint fallback for read requests, separate Wi-Fi/cellular quality and refreshed upcoming queue quality.
- Added home section toggles, dynamic artwork colors, artwork swipes, track action menus, queue reordering, and player quality indicators.
- Updated CI to provision Gradle directly, locate sdkmanager explicitly, use newer action versions, and run API/unit tests before APK assembly.
- Added regression checks and documentation. Android Auto and Chromecast excluded.
- Android SDK compilation and device testing not performed locally.

## v0.1.0 — Core Music Streaming
- Initial native Kotlin/Compose app, Navidrome connection, library, search, Media3 player, background playback, queue and themes.
