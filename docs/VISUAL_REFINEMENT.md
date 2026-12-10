# Visual Refinement — v0.5.2

## Design system

`PolishCore.kt` maps all 13 faces to consistent spacing, insets and corner radii. `PolishedGraphics.kt` supplies reusable surface panels, abstract cover placeholders and resolution-independent equipment art. The existing theme IDs and stored preferences are unchanged. Artwork and transport elements use theme colors; artwork-led faces use softer shapes while equipment faces use tighter corners and framed display surfaces.

| Theme | Visual refinements |
|---|---|
| Rebel Classic | Artwork shadow, mint control strip, balanced metadata hierarchy |
| AMOLED Night | Retained black background, soft violet surfaces and cleaner controls |
| Vintage Hi-Fi | Layered brushed receiver housing, machined knob detailing and larger spectrum-driven analog meter |
| Cassette Deck | Paper label, dark tape window, detailed hubs, fasteners and rotating reel spokes |
| Vinyl Lounge | Shaded platter, forty-four groove rings, rotating label, metallic tonearm and base |
| Retro MP3 | Compact rounded instrument panels, monospaced readout, segmented spectrum |
| Winamp Retro | Coordinated desktop-style display and playlist panels, compact transport |
| Neon Synthwave | Cyan/magenta frame, rounded controls, gradient spectrum |
| Material Modern | Refined light color roles, larger corner radii, rounded transport panel |
| Studio Monitor | Instrument-style display panels and clearer diagnostic grouping |
| Forest Calm | Soft organic framing, rounded surfaces and green gradient spectrum |
| Ocean Breeze | Marine artwork treatment, wave accents, soft panels |
| Solarized Terminal | Tight console panels, monospaced text, amber/mint accents |

The visual work is native Compose and Canvas, not raster screenshots. Equipment knobs and tonearm are decorative. Cassette and vinyl motion obey the existing animation setting; receiver needle remains a spectrum magnitude representation rather than calibrated stereo VU. The Studio Monitor layout uses existing live diagnostics and segmented spectrum, not a new audio measurement system. Full device rendering has not been inspected. No separate photographic asset pack, independent navigation architecture, theme import/export or new audio engine is included.

## Device acceptance checklist

- Open the theme gallery and apply every theme while playing a track. Verify selection survives a restart.
- On each theme check seek, shuffle, repeat, next/previous, favorite, queue, lyrics, Audio Lab, sleep and diagnostics.
- Check cover art loading and fallback on a missing artwork track. Inspect cassette label alignment, record label centering and meter behavior.
- Test 320–360 dp portrait, landscape, wide screens and increased font sizes. Inspect clipping, scroll reachability and touch target sizing; adjust any issues found.
- Check Home, album and song lists, radio station actions, mini-player and full queue across light and dark styles.
- Verify animation off, paused and playing; spectrum Off/Line/Bars must still operate as previously. Check battery and frame timing on a physical device.
- Run existing streaming, recovery, radio and API test suite in GitHub Actions before installing the APK.
