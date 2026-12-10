> Historical design notes from earlier releases. For current behavior and changed limits, see [PREMIUM_EXPERIENCE.md](PREMIUM_EXPERIENCE.md).

# Architecture

`Core.kt`: models, authentication and URL helpers, account cache scope, quality and retry policy. `CredentialStore.kt`: existing Android Keystore encrypted credentials, streaming quality/cache and home preferences. `NavidromeApi.kt`: Subsonic REST calls, read-only fallback, playlist operations, favorites and ratings, metadata cache. `MetadataCache.kt`: hashed account/endpoint request keys, bounded disk storage and TTL. `PlaybackService.kt`: Media3 session, ExoPlayer, cache data source, prefetch, retry, queue snapshot/restore, diagnostics and history. `MusicViewModel.kt`: library paging/navigation, server mutations and media controller. `MainActivity.kt`: Compose screens and settings.

The service owns the playback lifecycle independent of the UI. Queue snapshots store identifiers and metadata, not authentication URLs. Restore regenerates stream/artwork URLs with current credentials. Audio cache keys include account, requested quality and track ID. Metadata keys include account and query parameters; mutation invalidates the metadata cache. Reads may fail over or return cached data; writes never automatically replay. Both endpoint addresses must be for the same server/account.

Limitations: cache is not an offline catalog; configured size is applied when the service is created. Retry/failover is best effort, not guaranteed seamless. Source and requested bitrate are explicitly distinguished; transfer counters measure network bytes. API and player behavior are not yet validated against a real server.

## v0.3.0 extensions
`AudioCore.kt` is the dependency-free DSP math/preset/lyrics layer. `AudioRuntime.kt` contains PCM integration and persisted audio settings. `AudioScreens.kt` contains the Compose audio controls, timer, spectrum, lyrics and diagnostics. The existing playback service owns the player and timing. Details and limitations: `AUDIO_ENGINE.md`.
