# Music Player Lite fork (work in progress)

This fork keeps the original Android local-music player and adds an initial set of improvements:

- Search local songs, albums, and artists using multiple words, ignoring case and accents.
- Create, play, and delete mixed local/online playlists. Long-press a local song or use an online result’s menu to add it; open **Playlists** from the Library screen to play or remove tracks. Local tracks use MediaStore IDs and may no longer resolve if Android rebuilds the media library; online track metadata is stored on-device and streaming still requires a connection.
- Open the current local song’s lyrics from the player. LRCLIB provides line timestamps when available; tap a line to seek. Plain lyrics are shown without synchronization. Syllable-level sync is **not implemented**.
- **Online music** in the Songs overflow menu searches songs and artist channels directly via NewPipe Extractor. Choose a song to play in the native player or add it to the queue. A separate server is not required. The older external YouTube Music shortcut remains.
- A home screen with artwork-led Quick Picks from both saved online tracks and the local library, a local music shelf, a discovery fallback, mood search cards and saved-song controls. The player adds an artwork-tinted surface and the mini-player has a next-track button. Long-press a saved song to add it to the queue or remove it. Mood shortcuts are searches, not personalized recommendations; saved tracks are not downloaded.
- ArchiveTune-inspired Material-style navigation, rounded surfaces and media cards, with three main destinations (Home, Search and Library), warm light/dark palettes, and library shortcuts for artists, albums and settings. The app keeps its own identity and does not use ArchiveTune branding. A dedicated Search tab filters local songs by title, artist or album and can launch online search. Subtle custom transitions respect Android’s animation setting.
- Fixes to local library updates, queue ownership, media cursor handling, and the player’s initial time display.

## Build and status

Open `src/` in Android Studio with JDK 17, Android SDK Platform 35 and the matching Android build tools, then run the `app` configuration. Or from `src/`, run `./gradlew :app:assembleDebug`. Debug builds use the normal Android debug signing key; the original developer’s machine-specific keystore path has been removed. The original application ID remains unchanged, so this fork cannot necessarily be installed alongside the original app.

**Build status:** Android resources and Java compiled with SDK 35 and JDK 17. The debug APK build failed during NewPipe Extractor dexing (D8 record desugaring / global synthetics); no APK is included. Lint completed with 0 reported errors and 80 warnings after fixing five layout errors, but emitted Kotlin metadata-version incompatibility diagnostics for NewPipe; there are no unit tests in this project. Playback and UI have not been tested on a device or emulator. Online tracks are integrated into the shared native player and queue, but online playback, background behavior, and extractor availability are unverified. Lyrics are line-synchronized when available, not syllable-timed.

## Online playback and licensing

The app uses [NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor) v0.27.2, licensed GPL-3.0-or-later. The combined app is distributed under GPL-3.0-or-later; see `COPYING`. The original project's Unlicense is preserved in `LICENSE` and `src/LICENSE`. NewPipe is a third-party project; this fork is not affiliated with it.

Open **Songs → overflow menu → Online music** to search. Tap a result and select **Play now** or **Add to queue**. The shared player resolves an available progressive M4A stream when a track begins; the stream URL is not saved. Search, audio, and images connect to YouTube/Google. The native player is intended to provide the same queue, notification and background controls as local playback, but these have not been verified on a device. Online availability, seeking, stream formats, region restrictions, verification challenges, and upstream changes can prevent playback. Artist search currently searches YouTube channels and uses the selected name to find songs, not an artist profile page. Online tracks can be saved to on-device playlists as metadata; no audio is downloaded. Lyrics use LRCLIB and may not match video titles.

Google Play and service terms may restrict this type of client; review distribution and service policies independently.

## Privacy changes in this fork

When you open Lyrics, the app sends the current song title, artist, album, and duration to LRCLIB over HTTPS. Online search sends the entered query directly to YouTube/Google; thumbnails and audio also connect to YouTube/Google. Saved online track metadata and playlists remain on the device. The external YouTube Music shortcut sends your query to that service. The original privacy policy below predates these fork changes. Local playlists stay on the device.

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
