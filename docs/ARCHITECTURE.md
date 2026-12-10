# Architecture

- `Core.kt`: platform-independent configuration, models, URL validation and Subsonic authentication utilities.
- `NavidromeApi.kt`: HTTP client, token-and-salt query construction, endpoint-specific parsers. Requests execute on Dispatchers.IO. API redirects are disabled so callers must configure the final server URL.
- `CredentialStore.kt`: application-private preferences and Android Keystore AES-GCM password encryption.
- `MusicViewModel.kt`: screen state, cancellable library requests, connection lifecycle, pagination, navigation, MediaController integration.
- `PlaybackService.kt`: ExoPlayer owned by a foreground MediaSessionService, independent of the activity. Handles audio focus and audio-becoming-noisy events. The UI controls the player through MediaController.
- `MainActivity.kt`: Compose theme and screens, navigation, album cards, library lists, player and queue.

## API contract

Subsonic v1.16.1 JSON: `ping`, `getAlbumList2`, `getArtists`, `getArtist`, `getAlbum`, `getGenres`, `getSongsByGenre`, `search3`, `getCoverArt`, `stream`. The URL builder encodes each parameter and retains reverse proxy base paths. Music metadata is loaded in pages where supported; audio streams directly into Media3, not into a full-track in-memory buffer. `format=raw` requests original files; capped bitrate requests defer to server policy. Other compatible servers are a best-effort target, not certified.

## Design choices

- Dark midnight palette with mint accent, plus light theme.
- Android 8.0+ minimum; SDK 35 target.
- No separate backend, analytics, sign-up, or subscription.
- Native Android audio pipeline instead of a WebView or custom decoder.
- Keystore credentials instead of plaintext config; local HTTP supported only after explicit user acknowledgement on save.
- No Room/database layer yet: a server-driven library minimizes first-release complexity. Room is a candidate for offline caching in v0.3.0.

## Documentation references

- https://www.navidrome.org/docs/developers/subsonic-api/
- https://developer.android.com/media/media3/session/background-playback
- https://developer.android.com/build/releases/agp-8-9-0-release-notes
