# Independent Now Playing layouts — v0.5.1

Each theme maps to a dedicated composable in `IndependentPlayers.kt`. `PlayerParts` shares playback commands and small UI components only. `PlayerLayoutCore.kt` contains duration, queue preview and tape counter helpers. Theme IDs and preferences are unchanged. The existing `ThemeArtwork` components provide artwork and mechanical visuals. At available width 650 dp or wider, two panels are placed side by side; smaller displays scroll vertically. Main navigation and other screens still use the app-wide theme.

| Theme | Arrangement |
| --- | --- |
| Rebel Classic | Artwork, metadata, spectrum, seek and transport; tools and status below |
| AMOLED Night | Artwork and centered metadata; minimal transport first, spectrum later |
| Vintage Hi-Fi | Spectrum/receiver cabinet and source panel; rectangular transport, separate audio controls |
| Cassette Deck | Animated cassette, elapsed-seconds counter, transport, tape label and monitor panels |
| Vinyl Lounge | Animated label/record face and seek, centered metadata and listening-room panel |
| Retro MP3 | Compact identity and elapsed-time LCD-inspired panel, physical-style transport, four upcoming items |
| Winamp Retro | Separate playback, spectrum/tools and eight-item upcoming playlist panels |
| Neon Synthwave | Gradient artwork, centered metadata, spectrum/transport and quick-control panels |
| Material Modern | Metadata first, artwork, rounded playback card, tools and format details |
| Studio Monitor | Spectrum and live decoder/buffer/underrun readout, track identity, separate transport and queue panels |
| Forest Calm | Framed artwork, centered identity, listen panel with transport above seek |
| Ocean Breeze | Wide wave-overlay artwork, playback and upcoming-tracks panels |
| Solarized Terminal | Console identity, quality, spectrum, transport, commands and eight-item queue panel |

All layouts retain close, queue, seek (for finite-duration tracks), shuffle, previous, play/pause, next, repeat, song options, favorites, EQ, lyrics, sleep, diagnostics and error retry. Existing audio restrictions for radio and album mode remain. Artwork/thumbnail swipe calls the same previous/next functions. Queue previews show storage order, not a guaranteed shuffle order. Album duration is the current song plus contiguous upcoming tracks with the same album title; unknown durations are labeled unknown.

## Limits

The screens are native Compose interpretations, not exact mockup reproductions. The receiver meter is spectrum-based and not calibrated stereo VU; the turntable tonearm is decorative, not an interactive seek control, and playback speed is unchanged. The tape counter represents elapsed seconds, not a physical tape counter. The desktop EQ panel links to the existing Audio Lab; it is not an inline ten-band editor. No new photorealistic assets, independent home navigation or crossfade. The audio engine and radio code remain unchanged.

## Device checks

For each of 13 themes: select in gallery, open Now Playing, verify artwork and all controls, swipe artwork, seek a finite track, open each tool, favorite a track and inspect queue, rotate device, check large text and narrow screens, verify radio/live playback seek is disabled and errors can be retried. For mechanical themes test playing/paused animation and motion disabled. Confirm playback continues on theme switch. Test with Android 8 and a current device, including Galaxy A16. These checks require a compiled APK; not yet performed.
