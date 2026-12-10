# v0.7.0 — Premium Listening Experience

- Dedicated themed radio player (compact/artwork-first variants), custom station artwork, favorites, recently tuned, 1,000-entry history, JSON station transfer, favorite launcher shortcuts, paused personal radio session restoration.
- Multiple genre selection, strict recent-track exclusion, optional artist spacing across upcoming queue and recorded station history, station EQ overrides.
- PCM-derived stereo RMS and peak levels, optional soft saturation limiter, adjustable fade duration, same-album fade suppression, speed control, manual output profiles, fullscreen spectrum variants.
- Transport controls on receiver/turntable, position-linked tonearm and differentiated cassette reel rotation; original 13 themes and all 10 logos retained. Custom accent and keep-awake preference.
- Three Android launcher widgets, small on-demand artwork and existing Media3 session controls.
- Full-library paginated smart evaluation, 500-result cap, match-all/match-any, local smart playlist folders, discovery and listening calendar/top charts; elapsed-play scrobble threshold.
- Gradle 8.14.8, AGP 8.10.1, Kotlin/Compose compiler 2.2.21; version code 9. CI retains HTTP 429 handling and adds build diagnostics artifact.
- Ten new standalone checks; new JUnit and mock API tests. Android compilation/device validation pending.
- Partial/deferred: true/smart crossfade, jingles, calibrated VU, automatic routing-based EQ, complete config backup, independently designed 13 radio layouts, photorealistic assets, notification customization. See documentation.

# v0.6.0 — Smart Music Library & Radio Branding

- Ten original transparent optimized station logo resources, category-based mapping, active radio and mini-player branding.
- Saved, refreshable smart playlist rules, advanced candidate filtering, play/shuffle and local recommendations.
- Account-separated SQLite listening events and period-based summaries, basic Rewind.
- Gradle 8.12.1 in CI and wrapper configuration; application version code 8.
- Four additional standalone and JUnit smart-library checks.
- No changes to DSP, theme layouts or Navidrome API client. Playback service adds an asynchronous listening-event write at the existing qualifying scrobble checkpoint.
- Full Android build and device validation pending.

# v0.5.2 — Visual Refinement

- Retained all thirteen independent Now Playing compositions and stable theme IDs.
- Added shared per-theme spacing and radius tokens, polished gradient panels, cover fallback art and detailed scalable Canvas equipment graphics.
- Refined transport controls, seek labels, action shortcuts, queue rows and navigation colors.
- Updated Home, Radio, Library, mini-player, queue, Audio Lab and theme gallery surfaces.
- Refined spectrum styling and sanitized non-finite or out-of-range meter input.
- Four new standalone checks and three JUnit tests for theme dimensions, progress and spectrum normalization.
- Version code 7, CI artifact RebelMusic-v0.5.2-debug. Existing build configuration and backend code retained.
- Android compilation and on-device visual review pending. No photorealistic equipment assets or new playback functionality.

# v0.5.1 — Independent Player Layouts

- Thirteen dedicated Compose Now Playing screen compositions selected by the existing PlayerFace enum.
- Receiver, cassette, vinyl, MP3, desktop, studio and terminal control panels; artwork-oriented layouts also have their own control ordering.
- Functional tape counter, clickable upcoming tracks, direct favorite action, quality/status panels, and queue/album duration estimates.
- Shared seek, transport, track menu, EQ, lyrics, timer and diagnostics actions; existing playback service and data layers unchanged.
- Width-adaptive layouts and scrolling; existing optional cassette/vinyl animation and spectrum setting retained.
- Three standalone regression checks and three JUnit tests for duration, queue indexing, and tape counter.
- Version code 6; CI artifact RebelMusic-v0.5.1-debug. Prior Maven mirror and retry settings unchanged.
- Full Android compilation and physical UI testing pending. No photorealistic cabinet redesign, calibrated stereo VU meters, interactive tonearm or speed control, or true overlapping crossfade.

# v0.5.0 — Visual Experience

- Centralized 13-theme catalog with stable IDs, app-wide Material color schemes, shape and typography variants, and legacy Dark/Light compatibility.
- Theme gallery, live selection, persistent preference and optional mechanical animation switch.
- Native cassette reels, vinyl label rotation, receiver/studio frames, LCD/desktop/terminal panels, neon borders, forest/ocean framing, compact and artwork-first player layouts.
- Theme-specific live spectrum styles, including segmented bars and an analog-style needle driven by spectrum magnitude (not calibrated VU).
- Desktop and terminal player views include a clickable Up Next preview. Shared controls, queue, radio, lyrics, diagnostics, EQ, sleep timer and playback service preserved.
- Version code 5 and CI artifact v0.5.0. Previous Maven mirror and retry fixes retained.
- Six new standalone theme checks and four JUnit theme tests.

Known limits: stylized native Compose interpretations, not exact photographic replicas of the concept images. Full Android build and device rendering not tested; no APK included. Crossfade and other prior deferred features remain deferred. Theme editing/import/export and independently customizable navigation are not implemented in this release.

# v0.4.0 — Radio & Music Discovery

- Native Radio navigation and station browser, including all-library, favorites, forgotten favorites, deep cuts, album, artist, genre and decade stations.
- Custom saved station rules, account-scoped local listening history, recent-track avoidance and queue deduplication.
- Background service refill with bounded sampling, cooldown, stale-session protection and queue trimming.
- Internet radio discovery and experimental direct progressive HTTP(S) playback with cache bypass.
- Updated version metadata and CI artifact name, retaining dependency mirror and HTTP 429 retry.
- Eight additional standalone checks and new JUnit / mock API tests.
- Direct playlist/HLS radio, optional jingles, and continuous-station restoration after process death are deferred. True overlapping crossfade remains deferred from v0.3.0. Android compile/device tests pending.

# Changelog

## 0.3.0 — Advanced Audio Experience

- Added PCM software equalizer and 16 factory presets, custom presets, preamp, bass/treble, stereo balance, mono, ReplayGain and DSP bypass.
- Added player entry points for spectrum, lyrics, audio settings, sleep and diagnostics. Added duration estimates, source metadata and decoder format reporting.
- Added configurable startup buffer presets, two-track Wi-Fi prefetch, cache-read counters and explicit MP3 fallback request.
- Retained v0.2.0 queue, connection, favorites, playlists, search, caching and theme features.
- Added Google-hosted Maven Central mirror, constrained Gradle workers, HTTP 429 retry script and expanded test suite.
- Deferred true overlapping crossfade. Gapless, PCM integration, timer boundaries and Android compilation require real Android verification.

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
