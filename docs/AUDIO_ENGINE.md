> Historical design notes from earlier releases. For current behavior and changed limits, see [PREMIUM_EXPERIENCE.md](PREMIUM_EXPERIENCE.md).

# Audio engine design and limitations

## Playback and DSP

The existing single ExoPlayer and MediaSessionService remain the playback authority. DefaultAudioSink is configured with a custom BaseAudioProcessor for 16-bit PCM. No microphone permission is required. The processor implements RBJ-style peaking biquads, ten nominal centers (31 Hz to 16 kHz), Q=1.4, bass and treble gain offsets on the outer bands, conservative digital headroom and final sample saturation, gain smoothing, stereo mono mix and balance. Bands above 45% of sample rate are omitted. DSP bypass does not promise bit-perfect audio: the sink is configured for PCM rather than float output, and Android can resample. Non-16-bit processor inputs pass through the sink's normal conversion path or bypass this processor. Presets and settings are stored locally. ReplayGain uses optional OpenSubsonic metadata, album gain falls back to track gain, and missing values use 0 dB. The UI labels the source and decoder format separately.

Media3's queue and decoder trimming provide best-effort gapless playback. There is **no overlapping crossfade**: a second decoder/session or a carefully tested PCM overlap engine is needed, and this release does not pretend fades are crossfade. Soft starts and ends use a service-side envelope; pausing manually is immediate. Album mode disables shuffle and end fades and resets repeat on activation. Timers use elapsed realtime; timed, current-song and contiguous queued album end modes are available. The end-of-song/album modes are best-effort near media transitions; a brief start of the next song is possible. Queue durations use provided durations in queue order, not predictions under repeat or shuffle. Older restored queues may lack duration and ReplayGain metadata. Timers are not restored across service process death.

## Lyrics and spectrum

Structured OpenSubsonic lyrics (line-level timestamps) are attempted first, then legacy getLyrics and LRC parsing. No lyrics are generated or downloaded from third parties. Word-level or multi-agent lyrics are not supported. The spectrum samples PCM and computes 16 Goertzel frequency bins (not a full-band FFT). Bars and line styles are available. Sampling is foreground-only, approximately 10 updates per second, and the UI refreshes only while the player is open.

## Cache, network, and diagnostics

The original bounded LRU cache remains. The next two tracks are prefetched up to 512 KiB each on unmetered Wi-Fi, except that shuffle only prefetches the immediate next track. A network or parsing/decoding error uses the existing bounded retry and local/remote failover path; decoding fallback explicitly requests MP3 at 192 kbps from the server. This requires server support and seek recovery is best effort. Actual transcoding cannot be proven by request parameters; the diagnostic screen labels requested quality and received decoder input, not an inferred bit-perfect signal path. The device list is connected outputs, not guaranteed active hardware route or Bluetooth codec. Cache read bytes are a session counter and can include prefetch; not a measured hit ratio. Network bytes include prefetch. Underruns are reported via Media3 analytics. Export shares a sanitized diagnostic summary without server URL, tokens, or credentials. Cache limits and buffer presets apply after service restart. No power/battery benchmark has been performed.

## Upstream API references
- Media3 1.6.1 source: https://github.com/androidx/media/tree/1.6.1
- OpenSubsonic lyrics: https://opensubsonic.github.io/docs/endpoints/getlyricsbysongid/
- ReplayGain: https://opensubsonic.github.io/docs/responses/replaygain/
