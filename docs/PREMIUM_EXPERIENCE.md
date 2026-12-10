# v0.7.0 implementation and scope

The existing single Media3 player remains the source of truth for audio and controls. No second playback engine was introduced. All source features below are unverified on Android until CI and device testing complete.

| Requested feature | Source status / limitation |
|---|---|
| Dedicated Radio Now Playing | Implemented for personal stations; music player remains available. Internet radio still uses the existing music player. |
| Station-specific branding / artwork | Original ten resources + custom image uploads (8 MB source limit, sampled to max approximately 1024px). |
| Favorite stations / recent stations | Persisted per server account; recently tuned capped at 20. |
| Expanded station history | 1,000 qualifying recorded songs, dated labels, recent history by station name. Not a complete playback log. |
| Automatic radio session restoration | Queue token and station definition saved in existing queue preferences; restored paused after process restart. Not internet streams; crash before checkpoint can lose newest state. |
| Artist/song repetition prevention | Custom artist spacing, optional strict exclusion of known recent tracks; insufficient pool can exhaust station. Whole-album stations intentionally preserve album sequence. Default recent preference may relax. |
| Multiple genres | Comma-separated exact matches; up to eight genre requests per batch. |
| Station EQ | Built-in preset override while matching station token is playing. |
| Station jingles | Deferred: no synthetic/recorded IDs inserted into stream queue. |
| Station import/export | User-selected JSON document, validated, new custom IDs merged without overwriting existing IDs. Does not include logos/favorite records. |
| True and smart crossfade | Deferred. Soft fades do not overlap. |
| Gapless improvement | Same-album end fades suppressed; existing Media3 continuous queue retained. Actual gaplessness depends on source/decoder and remains untested. |
| Stereo VU / peak meters | Digital RMS (dBFS) and peak per processed PCM buffer, foreground only; not calibrated analog VU, no true-peak oversampling, mono duplicated, first two channels of multichannel. |
| ReplayGain | Existing track/album normalization preserved, gain and EQ override integration retained; no new peak-tag or loudness analysis. |
| Output EQ presets | Four manually selected profiles; not automatic route detection. |
| Clipping limiter | Optional soft saturation curve on processed 16-bit PCM. Not lookahead limiter or bit-perfect output. |
| Playback speed | MediaController speed 0.5–2x; not persisted or guaranteed on every decoder. |
| Audio fades | 250–5000 ms setting, service tick envelope; same-album suppression. Not sample-accurate start/stop automation. |
| Premium retro visuals | Existing native Canvas equipment improved; position-linked tonearm and different cassette reel speeds. No photorealistic graphics. |
| Interactive equipment controls | Real previous/pause/next and speed controls in receiver/turntable panels. Decorative knobs remain noninteractive. |
| Expanded/fullscreen visualization | Columns, mirror and radial styles, with stereo meters; foreground only. |
| Custom accents | User hex or preset, applied only if contrast checks pass for active theme; invalid combinations use original palette. |
| Theme-specific radio layouts | Active theme styling plus compact vs artwork-first composition. Not 13 independently authored radio screens. |
| Three home-screen widgets | Compact/artwork/Quick Radio registered; media controller actions; artwork best effort; Quick Radio launches app. Requires launcher/device validation. |
| Favorite station shortcuts | Android pin-shortcut request; launcher approval/support required. |
| Enhanced media notifications / lock screen | Existing Media3 session retained, no newly customized notification UI or verified system artwork improvement. |
| Configuration backup/restore | Four premium preference fields only, separate station JSON. No credentials, full settings, logo files or history backup. |
| Keep-screen-on | Activity flag while foreground playback active. |
| Full-library smart playlist evaluation | Empty-query `search3` pages of 100 until last page, non-progress detection, cancellation between requests, 500 retained sorted matches. Deduplication tracks song IDs in memory. No permanent metadata index. Requires server support. |
| AND/OR rules | Match all/any enabled fields; year range treated as one condition. No nested Boolean rule tree. |
| Playlist folders | Local smart playlist folder labels and filter, not Navidrome server playlist folders. |
| Related artists | `getArtistInfo2`, exact artist-name search; server metadata availability required. |
| Album discovery | Bounded random album sample filtered against local qualifying history. |
| Listening calendar / Rewind | Daily counts, top-chart progress bars, selected periods; last 31 active dates displayed, local history retained up to 10,000 events. Not animated annual story. |
| Scrobbling | Monotonic elapsed playing time, 50% track duration capped at 4 minutes (unknown duration 30 sec), reset on transitions. 5-second check; short tracks and abrupt app termination can be missed; no durable retry queue. |
| Gradle/dependency modernization | Gradle 8.14.8, AGP 8.10.1, Kotlin/Compose compiler 2.2.21, compilerOptions DSL. Media3/other runtime libraries deliberately retained. Not yet built. |
| Preserve themes / logos | 13 stable IDs and all 10 original resource files retained. |
| Tests / CI / docs | Standalone core checks, new JUnit and MockWebServer tests, existing CI unit-test gate and Maven mirror retained; diagnostics artifact added. |

No offline download manager, multi-server profiles, Android Auto or Chromecast. The pre-existing audio cache is retained only as streaming cache. No external AI or telemetry service.
