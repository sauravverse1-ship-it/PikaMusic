<div align="center">
  <img src="assets/pikamusic-icon.png" width="220" alt="Pika Music icon">
  <h1>Pika Music</h1>
  <p><strong>Open-source Android YouTube Music &amp; offline audio player by Saurav Verse featuring a Liquid Glass interface, synced word-timed lyrics, Android Auto, and Spotify import.</strong></p>
  <p>
    <a href="https://sauravverse1-ship-it.github.io/PikaMusic/">
      <img src="https://img.shields.io/badge/Website-Pika%20Music-FA2D48?style=for-the-badge&logo=googlechrome&logoColor=white" alt="Pika Music Website">
    </a>
    <a href="https://github.com/sauravverse1-ship-it/PikaMusic/releases/latest">
      <img src="https://img.shields.io/github/v/release/sauravverse1-ship-it/PikaMusic?include_prereleases&display_name=tag&style=for-the-badge&logo=android&logoColor=white" alt="View the latest Pika Music release">
    </a>
    <a href="https://github.com/sauravverse1-ship-it/PikaMusic/releases">
      <img src="https://img.shields.io/github/downloads/sauravverse1-ship-it/PikaMusic/total?label=Downloads&style=for-the-badge&logo=github&logoColor=white" alt="Total Pika Music release asset downloads">
    </a>
    <a href="https://github.com/sauravverse1-ship-it/PikaDJ">
      <img src="https://img.shields.io/badge/Auto--DJ%20Edition-PikaDJ-38BDF8?style=for-the-badge&logo=discogs&logoColor=white" alt="PikaDJ Auto-DJ Edition">
    </a>
  </p>
</div>

**Pika Music** (`com.tencent.qqmusic` / APK releases on GitHub) brings music discovery, InnerTube YouTube Music playback, word-timed lyrics, offline caching, and your local/network library together in one Android app built with Kotlin, Jetpack Compose, Material 3, Media3, and Liquid Glass surfaces.

- **Official Website &amp; App Page:** [https://sauravverse1-ship-it.github.io/PikaMusic/](https://sauravverse1-ship-it.github.io/PikaMusic/)
- **Looking for Auto-DJ Party Mixing?** Try the companion app **[PikaDJ](https://github.com/sauravverse1-ship-it/PikaDJ)** with beat-matching, Hook-First remix playback, and a Dual-Deck DJ console.

## Features

### Playback

- Browse and stream music through Pika Music's InnerTube client.
- Keep listening in the background with notification, lock-screen, and Android Auto controls.
- Save music for offline listening and manage a local library.
- Build queues and playlists, set a sleep timer, change playback speed, and use the equalizer.
- Use crossfade, Automix, and DJ-style transitions.

### Lyrics and artwork

- Follow synchronized lyrics with word-level highlighting.
- Explore animated artwork and album-inspired colors.
- Browse lyrics from multiple providers, including an opt-in AMLL TTML Database source for word-timed lyrics (disabled by default; coverage varies by track).

### Library and integrations

- Browse local music and network shares, including SMB and WebDAV.
- Import playlists from Spotify.
- Connect Discord Rich Presence, Last.fm, music recognition, and Listen Together.

### Pika Music interface

- Frosted, refractive glass surfaces for menus, sheets, and floating controls.
- Cupertino-style controls built for Pika Music's interface and Android interaction patterns.
- Adaptive themes and layouts for phones and wider screens.

## Screenshots

<div align="center">
  <img src="screenshots/HomeUI.png" width="30%" alt="Pika Music Home screen">
  <img src="screenshots/AlbumUI.png" width="30%" alt="Pika Music Album screen">
  <img src="screenshots/PlayingUI.png" width="30%" alt="Pika Music Now Playing screen">
</div>

## Download Pika Music

**[View all Pika Music releases and download the latest APK](https://github.com/sauravverse1-ship-it/PikaMusic/releases)**

Open the Releases page, choose the newest version, and download the APK from its **Assets** section.

The download badge above shows the total number of release-asset downloads reported by GitHub. It counts downloads, not unique people.

Pika Music is intended to support Android 8.0 (API 26) and later. Install APKs only from sources you trust. Android may ask you to allow installation from the app you used to download an APK.

## Project structure

Pika Music is a Gradle multi-module Android project. Keep code in the module that owns the capability, and use its existing public APIs when another module needs it.

| Path | Responsibility |
| --- | --- |
| `app/` | Android application, screens, ViewModels, navigation, playback service, persistence, and app wiring. |
| `hig/` | Shared Cupertino-style controls, theme primitives, accessibility helpers, and glass utilities. |
| `innertube/` | InnerTube client and related models. |
| `lyrics/` | Lyrics providers, parsing, and lyrics support. |
| `canvas/` | Animated canvas and catalog features. |
| `artwork/` | Artwork loading, caching, and transitions. |
| `spotify/` | Spotify authentication and playlist import. |
| `integrations/` | Discord, Last.fm, music recognition, and related integrations. |
| `network-storage/` | SMB and WebDAV music sources. |
| `spine/` | Add-on module hosting and lifecycle. |
| `listen-together-server/` | Server component for Listen Together. |

The Android app uses Jetpack Compose for UI, Media3 for playback, Room for the local library, and DataStore for preferences. App modules are wired through the existing Hilt setup. Module names and available features may vary between Pika Music releases.

## Build locally

### Requirements

- JDK 21
- Android Studio with Android SDK 37 installed
- Android NDK for native components

Clone the repository, open it in Android Studio, and let Gradle sync. To build a debug APK or run unit tests from a terminal, use the tasks supported by the current checkout. For a Pika Music checkout, these may be:

```bash
./gradlew :app:assembleUniversalFossDebug
./gradlew :app:testUniversalFossDebugUnitTest
```

On Windows, use `gradlew.bat` with the same task names. Confirm that these tasks and build variants exist in the current repository before running them. The `Foss` build omits Google Play services; the `Gms` build includes Google Cast support if those variants are present.

## Contributing

Bug reports, fixes, and feature contributions are welcome. Please check the repository's contributing guide, code of conduct, and security policy if these files are available in the current checkout.

AI coding agents should follow any agent contribution instructions provided in the repository.

## Community and support

- [GitHub Discussions](https://github.com/sauravverse1-ship-it/PikaMusic/discussions)
- [Report an issue](https://github.com/sauravverse1-ship-it/PikaMusic/issues)
- **Support via UPI:** `Sauravverse@fam` ([Pay via UPI](upi://pay?pa=Sauravverse%40fam&pn=Saurav%20Verse&cu=INR) · `upi://pay?pa=Sauravverse%40fam&pn=Saurav%20Verse&cu=INR`)

## Star History

<a href="https://www.star-history.com/?repos=sauravverse1-ship-it%2FPikaMusic&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=sauravverse1-ship-it/PikaMusic&type=date&theme=dark&legend=top-left" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=sauravverse1-ship-it/PikaMusic&type=date&legend=top-left" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=sauravverse1-ship-it/PikaMusic&type=date&legend=top-left" />
 </picture>
</a>

## Legal

Pika Music is an independent project and is not affiliated with, endorsed by, or connected to YouTube, Google, or their affiliates. Some features may use unofficial third-party interfaces that can change or stop working. Users are responsible for following applicable laws and service terms.

Pika Music is intended to be distributed under the GNU General Public License v3.0, subject to the license and attribution files included in the repository. See `LICENSE` and `NOTICE` if present.

## Frequently Asked Questions

- **How do I download Pika Music APK for Android?** Visit the [Pika Music Releases page](https://github.com/sauravverse1-ship-it/PikaMusic/releases/latest) or [sauravverse1-ship-it.github.io/PikaMusic](https://sauravverse1-ship-it.github.io/PikaMusic/) to download the latest signed Android APK (Android 8.0+ / API 26+).
- **Does Pika Music support offline playback, synchronized lyrics, and Android Auto?** Yes. Pika Music caches songs for offline playback, supports multi-provider word-timed lyrics, Spotify playlist import, SMB/WebDAV storage, Last.fm scrobbling, and Android Auto.
- **How is Pika Music different from PikaDJ?** **Pika Music** focuses on everyday music listening, library management, and calm Liquid Glass playback, while **[PikaDJ](https://github.com/sauravverse1-ship-it/PikaDJ)** adds autonomous BPM/key Auto-DJ mixing, Hook-First chorus playback, a dual-deck DJ console, stems, and live FX.

---

Maintained by _**Saurav Verse**_
