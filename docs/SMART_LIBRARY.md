> Historical design notes from earlier releases. For current behavior and changed limits, see [PREMIUM_EXPERIENCE.md](PREMIUM_EXPERIENCE.md).

# Smart Music Library and radio branding

## Radio graphics
Ten transparent WebP images in `drawable-nodpi` are resized from the supplied original PNGs to 512×512. A single exhaustive `RadioKind` mapping avoids dynamic resource lookup. Artist, genre, decade and custom station variants inherit their category artwork. The internet radio category has its own resource. Radio cards and the active station display use the logo; the mini-player shows the station logo during personal or internet radio and track cover art otherwise. Full Now Playing preserves album art and all independent theme graphics. No external logo downloads are necessary.

## Smart playlists and advanced search
Open Explore from Home, Search or Playlists. Rules are local per configured server account. They combine text, genre, inclusive year range, minimum rating, starred status and suffix, with title/rating/play-count/year sort. Results are capped at 200 tracks. Candidate fetching uses up to five 100-track search or genre pages, up to 500 favorites, or five random samples of 100 for general rules. Results are deduplicated. Unknown play counts rank after known counts in least-played sorting. Saved rules re-evaluate when refreshed manually; they are not synchronized server playlists or guaranteed exhaustive across the library. Existing ordinary server playlists remain unchanged.

## Listening insights and recommendations
The existing approximately 30-second local scrobble checkpoint also records an account-keyed SQLite event asynchronously on the service IO executor. Stores retain up to 10,000 qualifying events per account. It is not total listening time, does not import prior server plays, and inherits existing same-track repeat/short-track counting limitations. Internet radio is excluded. Local statistics include plays, unique track IDs and top artists/albums/tracks for 7 days, 30 days, current year and all retained events. Rewind is the current-year summary, not a shareable slideshow. Recommendations rank sampled unplayed track IDs by familiar artist, starred status, ratings and low known play counts. They do not use an external AI service or global library indexing.

## Build
Gradle 8.12.1 replaces 8.11.1. No official wrapper JAR is included; CI provisions Gradle. The Kotlin 2.1.20 documentation lists Gradle through 8.12.1 but its documented AGP range ends at 8.7.2; existing AGP 8.9.2 is retained and the full combination requires CI validation. No dependency upgrade sweep or Gradle 9 migration was attempted. Maven mirror, rate-limit retry and caching remain in place. Android Auto and Chromecast remain excluded.
