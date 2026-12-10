> Historical design notes from earlier releases. For current behavior and changed limits, see [PREMIUM_EXPERIENCE.md](PREMIUM_EXPERIENCE.md).

# Radio engine — v0.4.0

The radio subsystem uses the existing Media3 service rather than a second player or a new server. `RadioCore.kt` contains dependency-free filtering, ordering, deduplication and refill rules. `RadioRuntime.kt` supplies server sampling and account-scoped persistence. `MusicViewModel` creates a station session and initial queue; the service owns subsequent fetches. Each station session has a unique token embedded in music media items. A delayed result is discarded if the station changes, the queue clears, or playback pauses. Token metadata is preserved on bitrate/server rebuild. No Navidrome authentication data is saved to radio preferences.

## Selection

| Mode | Source / rule |
| --- | --- |
| Rebel FM | `getRandomSongs`, 80 candidates, up to 20 new tracks |
| Genre / decade | `getRandomSongs` with server-side genre/year constraints, then exact client metadata checks |
| Artist | `getArtist`, random sample of up to six albums, then `getAlbum`; exact artist-name filter |
| Favorites | `getStarred2` songs |
| Forgotten Favorites | Starred songs absent from bounded local history; no fallback to recently played favorites |
| Deep Cuts | Random sample, lower known server play counts first, missing counts last |
| Album | `getAlbumList2` random sample of eight albums, full disc/track order, no partial album if already queued |
| Custom | Optional genre, decade, artist name, rating threshold, starred-only and recent avoidance combined with AND |

The engine never scans the full library. A narrow custom rule may miss eligible tracks because it filters a random sample, especially exact artist-name rules. Explicit artist browsing is more reliable. Metadata missing from a song can prevent strict filters matching it. Ordinary stations prefer fresh tracks but may repeat after eligible fresh candidates are exhausted. Current/upcoming songs are excluded. Album mode preserves order but cannot guarantee all albums will be selected before repeats. Deep Cuts is not a global least-played ranking. History covers approximately 30-second local plays, at most 200 radio events plus the existing 200-track local history. Custom stations are local to this installation, not Navidrome playlists. Station names and rules persist per account. Artist/genre lists are filterable, with up to 100 visible matching results.

## Refill and recovery

Service checks every five seconds when active, refills when four or fewer tracks remain and playWhenReady is true, suppresses duplicate in-flight fetches, uses a 30-second cooldown on empty responses/errors, and discards results from replaced stations. It retains about forty played queue items once current index exceeds sixty. Small libraries or restrictive filters can exhaust candidates; a new station or broadened rule may be needed. Manual queue changes are allowed, shuffle/repeat controls in the app are disabled for active radio, and stop-radio preserves existing items. Queue restores paused using existing persistence; station session itself is intentionally not persisted. Process death requires tuning again. The initial station request is cancellable in the view model; background refills run in a service-scoped coroutine. Existing network retry, quality changes, sleep timers and audio DSP remain in place; exact interactions require instrumented and device testing.

## Internet stations

Uses `getInternetRadioStations` when implemented by the server. User selects a listed HTTP(S) direct stream. Progressive media with a compatible decoder is supported at source level; known playlist extensions are rejected. No HLS/DASH or playlist resolving, no ICY metadata guarantee. The media source factory routes a custom `internet:` key to an uncached upstream data source, so a live stream does not accumulate in the music cache. No Subsonic authentication token is added to the third-party URL. Streams can be unencrypted if the server supplies HTTP; prefer HTTPS. Live items are excluded from scrobbling, library mutations, song lyrics, quality rewriting and queue restore. Prior music queue may restore instead. Internet radio playback is experimental until the routing/decoder path is tested on a real device.

## API reference

- https://opensubsonic.github.io/docs/endpoints/
- https://www.subsonic.org/pages/api.jsp

## Deferred

Station jingles, live radio playlist resolution, persistent radio session restoration, advanced artist similarity and true overlapping crossfade. Android Auto and Chromecast are explicitly out of scope.
