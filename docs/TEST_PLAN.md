# Device acceptance tests

Run on Galaxy A16 (primary) and optionally an emulator/tablet. Use a test Navidrome account and music library; avoid entering production credentials into CI.

| Test | Expected |
|---|---|
| Clean install | Connection wizard opens; no permissions beyond intended app requirements |
| Incorrect server/password | Safe error; no successful config persisted |
| LAN HTTP | Warning must be acknowledged; successful ping opens library |
| Remote HTTPS | Connects over cellular or VPN; invalid TLS cert rejected |
| Proxy subpath | Library, artwork and streaming use the same path |
| Empty library/search | Empty-state text, no crash |
| Artist/album/genre | Correct detail and tracks; back restores page |
| Large album and song lists | Load more appends; scroll remains usable |
| Search special characters | Query correctly encoded; matching results |
| Play album/song | Audio and title match selected track |
| Original FLAC/MP3 | Audio plays where supported; seeking works if server supports it |
| Capped bitrate | Request includes correct maxBitRate; verify server transcoding settings |
| Queue | Add, select, remove, skip, shuffle, repeat work |
| Background | Press Home, lock screen for 10 minutes; playback continues |
| System controls | Bluetooth/headset and lock-screen controls pause/resume/skip |
| Headphone removal | Playback pauses when Android sends noisy-audio event |
| Interruption | Phone call/other audio focus change handled appropriately |
| Network loss | Buffer/error visible; retry after network returns |
| Rotation | Library remains on same page; landscape player controls reachable |
| Theme | Dark/light choice survives relaunch |
| Restart | Saved login restored; queue persistence not expected after process death |
| Disconnect | Stops playback and removes saved credentials |
| Idle/large library | Measure memory and battery before setting performance guarantees |

If a test fails, record device/Android version, server version, endpoint type (LAN/remote), selected bitrate and a sanitized logcat excerpt. Do not include credential-bearing stream URLs or tokens.
