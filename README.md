# Music Player Lite fork (work in progress)

This fork keeps the original Android local-music player and adds an initial set of improvements:

- Search local songs, albums, and artists using multiple words, ignoring case and accents.
- Create, play, and delete local playlists. Long-press a song to add it; open **Playlists** from the Songs screen overflow menu to play or remove tracks. Playlists use MediaStore IDs; if Android rebuilds the media library, entries may no longer resolve.
- Open the current local song’s lyrics from the player. LRCLIB provides line timestamps when available; tap a line to seek. Plain lyrics are shown without synchronization. Syllable-level sync is **not implemented**.
- **Search YouTube Music** in the Songs overflow menu opens the YouTube Music app or website. Online playback is external, not integrated into this app, and does not share the local queue or lyrics.
- Fixes to local library updates, queue ownership, media cursor handling, and the player’s initial time display.

## Build and status

Open `src/` in Android Studio with JDK 17, Android SDK Platform 35 and the matching Android build tools, then run the `app` configuration. Or from `src/`, run `./gradlew :app:assembleDebug`. Debug builds use the normal Android debug signing key; the original developer’s machine-specific keystore path has been removed. The original application ID remains unchanged, so this fork cannot necessarily be installed alongside the original app.

**Not yet verified on a device:** this environment has no Android SDK or emulator. The debug build attempt timed out during Gradle setup, so no APK is included. In-app YouTube Music streaming, merged online/offline queues, and actual syllable-timed lyrics remain future work.

## Privacy changes in this fork

When you open Lyrics, the app sends the current song title, artist, album, and duration to LRCLIB over HTTPS. Choosing YouTube Music opens an external service and sends the entered search query. The original privacy policy below predates these fork changes. Local playlists stay on the device.

---

## Original project README

<p align="center">
  <img width="300" src="https://github.com/AP-Atul/music_player_lite/blob/main/assets/music_player_lite.gif" alt="app gif">
</p>

<p align="center">
  A elegant and light weight music player for android <br>
</p>

---

### Download

| Lite                                                                                                                                                                                               | Online                                                                                                                                                                                   |
|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------| ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| [Github release](https://github.com/AP-Atul/music_player_lite/releases/latest)                                                                                                                     | [Github release v0.3](https://github.com/AP-Atul/music_player_lite/releases/download/v0.3/mplite_online.apk)                                                                             |
| <a href="https://apt.izzysoft.de/fdroid/index/apk/com.atul.musicplayer"><img src="https://github.com/AP-Atul/music_player_lite/raw/main/assets/IzzyOnDroid.png" width="200px"></a>                 | <a href="https://apt.izzysoft.de/fdroid/index/apk/com.atul.musicplayeronline"><img src="https://github.com/AP-Atul/music_player_lite/raw/main/assets/IzzyOnDroid.png" width="200px"></a> |
 <a href="https://f-droid.org/packages/com.atul.musicplayer/"><img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" width="200px"></a>                                                    |
| <a href="https://play.google.com/store/apps/details?id=com.atul.musicplayer"><img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" width="200px"></a> |                                                                                                                                                                                          |

### Community
Join the community of discord!

<a href="https://discord.gg/6CQ6u64dca">
  <img src="https://img.shields.io/badge/Discord-5663ed?style=for-the-badge&logo=discord&logoColor=white" alt="Join discord community" width="150px"  />
</a>

### Features

- No Ads forever
- Listen to music
- Simple and modern design
- Blazing fast performance 
- Minimal battery usage
- Manage the queue and shuffle/ repeat mode
- Change the accent of the app
- Manage folders to exclude(hide)
- Automatic scanning of media files
- Browse/ Sort/ Search albums and artists
- Change between Dark and Light Modes
- Create playlists by long pressing on music (removed due to issues)
- Easily search songs by keywords
- Lock screen controls and play in the notification bar
- Headset controls
- Sleep timer

### Todo

- [ ] Add playlist feature (with proper db implementations)
- [ ] Improve playlist selection window
- [ ] Add feature to edit the filename (or include in tag editor?)
- [ ] Support API version 33 (multiple api changes to do)
- [ ] Blacklist files/songs?
- [ ] Fix equalizer and tag editor (not working good enough)
- [ ] Improve UI

### References

Highly motivated by [Music Player GO](https://github.com/enricocid/Music-Player-GO)

#### Any contribution is highly welcomed
