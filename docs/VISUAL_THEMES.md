# RebelMusic visual theme system

## Theme catalog

| ID | Name | Now Playing treatment |
|---|---|---|
| rebel | Rebel Classic | Mint/midnight artwork-led, dynamic artwork tint |
| amoled | AMOLED Night | Pure black, violet, large artwork |
| hifi | Vintage Hi-Fi | Brushed receiver face, amber controls, spectrum-driven analog needle |
| cassette | Cassette Deck | Tape housing and animated reels |
| vinyl | Vinyl Lounge | Record grooves and rotating artwork label |
| mp3 | Retro MP3 | Compact green LCD-style panel, monospaced readout |
| winamp | Winamp Retro | Desktop-style panel, compact controls, segmented spectrum and queue preview |
| neon | Neon Synthwave | Cyan/magenta gradient frame and alternating spectrum colors |
| material | Material Modern | Light blue Material 3 palette, soft shapes and dynamic artwork tint |
| studio | Studio Monitor | Graphite equipment panel, orange segmented spectrum |
| forest | Forest Calm | Green rounded artwork frame |
| ocean | Ocean Breeze | Marine palette and wave overlay |
| terminal | Solarized Terminal | Monospaced console, amber/mint palette, segmented spectrum and queue preview |

All twelve themes on the original comparison board plus Solarized Terminal from the separate mockup are included. They share a native Compose navigation and player-control framework; their colors, typography, shapes, player artwork treatment and compact/standard layout vary. Forest Calm, Ocean Breeze, AMOLED and Rebel Classic are intentionally artwork-centered variants, not separate navigation architectures. The original concept boards are design references rather than pixel-exact screenshots. Winamp Retro is an original retro-inspired design, not a reproduction of proprietary assets.

## Usage

1. Connect to Navidrome as before.
2. Tap the palette icon on the main toolbar or use Settings > Appearance > Visual themes.
3. Select a theme. It is applied immediately and stored in the existing private preferences.
4. Disable Mechanical animations in the gallery if desired. This affects cassette/vinyl animation, not audio processing. Visualizer Off remains available in Audio Lab.
5. Back returns to the library. Apply connection changes before entering the gallery from connection settings; unsaved form edits are not retained.

## Implementation

`ThemeCore.kt` contains dependency-free definitions and contrast checks. `VisualThemes.kt` binds the catalog to Material 3 color schemes, shapes and typography, and implements the gallery and Canvas player faces. `MainActivity.kt` consumes the current theme and preserves the existing control callbacks. `AudioScreens.kt` renders spectrum samples from the existing PCM processor in theme-specific styles. `MusicViewModel.kt` and `CredentialStore.kt` persist preferences separately from audio and server credentials. No changes were made to PlaybackService, the radio queue engine, API client or DSP implementation.

The receiver needle is a visual representation of maximum spectrum-bin magnitude, not a calibrated VU or peak meter. Vinyl rotation animates the album label, and cassette motion animates reels; decorative motion is enabled only while the relevant player is visible and playing. The actual appearance depends on Android display scaling and font settings. Line/Off spectrum choices continue to override themed bar displays. No microphone access or external assets are required by these themes.

## Deferred

Custom theme creation, import/export, independent layout editors, photorealistic cabinet artwork, exact mockup reproduction, independently skinned home navigation, true overlapping crossfade, and previously deferred radio session restoration/jingles remain outside this release. Direct internet radio remains experimental; prior HLS/playlist URL restrictions still apply.

## v0.5.1 update

Independent Now Playing screen compositions replace the shared player stack described above. See `PLAYER_LAYOUTS.md` for current layout behavior. Existing palette and artwork code remains in place.
