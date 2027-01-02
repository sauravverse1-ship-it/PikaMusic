<div align="center">
  <img src="https://raw.githubusercontent.com/sauravverse1-ship-it/PikaMusic/main/icon.png" width="180" alt="Pika Music icon">
  <h1>🎵 Pika Music ✨</h1>
  <p><strong>The All-in-One Open-Source Android Music Player, 12-Preset DSP Audio Lab &amp; Pro Dual-Deck DJ Remix Studio — crafted in Liquid Glass UI.</strong></p>
  <p>
    <a href="https://t.me/pikamusicgit">
      <img src="https://img.shields.io/badge/Telegram-Pika%20Music-26A5E4?style=for-the-badge&logo=telegram&logoColor=white" alt="Pika Music Telegram">
    </a>
    <a href="https://github.com/sauravverse1-ship-it/PikaMusic/releases/latest">
      <img src="https://img.shields.io/github/v/release/sauravverse1-ship-it/PikaMusic?include_prereleases&display_name=tag&style=for-the-badge&color=0A84FF&logo=android&logoColor=white" alt="Latest Release">
    </a>
    <a href="https://github.com/sauravverse1-ship-it/PikaMusic/releases">
      <img src="https://img.shields.io/github/downloads/sauravverse1-ship-it/PikaMusic/total?label=Downloads&style=for-the-badge&color=30D158&logo=github&logoColor=white" alt="Total Downloads">
    </a>
    <a href="https://github.com/sauravverse1-ship-it/PikaMusic/actions">
      <img src="https://img.shields.io/github/actions/workflow/status/sauravverse1-ship-it/PikaMusic/build.yml?style=for-the-badge&label=Build&logo=githubactions&logoColor=white" alt="Build Status">
    </a>
    <a href="https://github.com/sauravverse1-ship-it/PikaMusic/blob/main/LICENSE">
      <img src="https://img.shields.io/badge/License-GPL--3.0-1C1C1E?style=for-the-badge" alt="GPL-3.0 License">
    </a>
  </p>
  <p>
    <a href="upi://pay?pa=Sauravverse%40fam&pn=Saurav%20Verse&cu=INR">
      <img src="https://img.shields.io/badge/💖_Support_via_UPI-Sauravverse%40fam-FF2D55?style=for-the-badge" alt="Support via UPI">
    </a>
  </p>
  <p>
    <a href="upi://pay?pa=Sauravverse%40fam&pn=Saurav%20Verse&cu=INR">
      <img src="assets/upi-qr.jpg" width="210" alt="Scan to pay Sauravverse@fam with any UPI app">
    </a>
  </p>
  <p>
    <sub><b>Enjoying Pika Music?</b> Every tip helps keep this repo free, ad-free &amp; open-source — and fuels regular updates, new themes, bug fixes, and faster app builds.</sub>
  </p>
  <p>
    <sub>Built with <b>Kotlin</b> • <b>Jetpack Compose</b> • <b>Media3</b> • <b>Material 3</b> • <b>Cupertino Liquid Glass (<code>hig/</code>)</b> • <b>Android 8.0+ (API 26+)</b></sub>
  </p>
</div>

---

> **Pure Everyday Player by Default. Full Pro DJ Studio on Tap.**
> **Pika Music** combines YouTube Music InnerTube streaming, offline libraries, word-timed lyrics, a **12-preset real-time DSP Sound Effects engine**, and a complete **Dual-Deck DJ Remix Console** inside one sleek Liquid Glass Android app. **DJ Remix Mode starts `OFF` by default** so new installs feel like a calm, crisp music player — flip it `ON` anytime from Home, Now Playing, or Settings!

---

## 📑 Quick Navigation

- [✨ Complete Feature Showcase](#-complete-feature-showcase)
  - [🎧 Core Playback & Streaming](#-core-playback--streaming)
  - [🎛️ Pro Dual-Deck DJ Remix Console](#️-pro-dual-deck-dj-remix-console)
  - [🪝 Hook-First Auto-DJ & Harmonic Mixing](#-hook-first-auto-dj--harmonic-mixing)
  - [🌈 12 Real-Time Sound Effects (DSP)](#-12-real-time-sound-effects-dsp)
  - [🎚️ Parametric Equalizer & Audio Engine](#️-parametric-equalizer--audio-engine)
  - [📜 Lyrics, Animated Canvas & Visuals](#-lyrics-animated-canvas--visuals)
  - [🧊 Liquid Glass UI & Customization](#-liquid-glass-ui--customization)
  - [🔗 Library, Cloud & Social Integrations](#-library-cloud--social-integrations)
- [📱 Screenshots](#-screenshots)
- [📦 Download & Choose Your Package](#-download--choose-your-package)
- [🏗️ Architecture & Modules](#️-architecture--modules)
- [🛠️ Build Locally](#️-build-locally)
- [🤝 Community, Support & Legal](#-community-support--legal)
- [❓ Frequently Asked Questions](#-frequently-asked-questions)

---

## ✨ Complete Feature Showcase

### 🎧 Core Playback & Streaming
- 🔎 **InnerTube YouTube Music Client** — Fast browse, home feeds, moods, albums, playlists, search suggestions, and seamless radio auto-queue.
- 📥 **Offline Downloads & Smart Caching** — Save tracks for offline listening with configurable cache limits (`AudioCache`) and `ChunkedDataSource` streaming reliability.
- 🚗 **Background, Lock-Screen & Android Auto** — Full `MediaSession` controls, notifications, persistent queues, sleep timer, and skip-silence support (normal & instant mode).
- ⚡ **Adaptive Playback Controls** — Independent playback speed tuning, repeat/shuffle memory, lossless stall watchdog, and **Bit-Perfect Mode** (bypasses all PCM DSP when active).
- 🎧 **Audio Device & Cast Support** — Built-in audio output device picker and Google Cast support (`gms` builds).

---

### 🎛️ Pro Dual-Deck DJ Remix Console
> 🔌 **Instant Toggle Control:** **DJ Remix Mode** starts **`OFF`** by default for clean full-song listening. Toggle it **`ON`** anytime from the **Home** chip, **Now Playing** pill/3-dot menu, **DJ Console**, or **Settings → Song Transitions**.

- 💿 **Dual Independent Decks (`Deck A` & `Deck B`)** — Load any track from Queue, Search, or Up Next with synchronized waveform previews and live **Beat Phase Alignment** bars.
- 🎚️ **Interactive Vinyl Jog Wheel** — Touch-scrubbing, pitch bending, **Slip Mode**, backspin inertia, and one-tap **BPM Sync**.
- 🔁 **Beat Loops, Roll / Stutter & 8 Hot Cues** — Snap loops (`1/2`, `1`, `2`, `4`, `8` beats), momentary beat rolls (`1/8` → `1B`), and **8 persistent Hot Cue slots** per track.
- 🎤 **Vocal Suppression & 3-Band EQ Kills** — Instant vocal/instrumental isolation (`VocalSuppressionAudioProcessor`), per-deck `KILL LOW` / `KILL MID` / `KILL HIGH` switches, and high/low-pass DJ filters.
- 🔀 **Crossfader Curves** — Choose between **`SMOOTH`**, **`EQ PWR`** (Equal Power), and **`CUT`** (Fast Scratch) mixing curves.
- ⚡ **Live Performance FX & 8-Pad Sampler** — Beat-synced **Reverb Bloom**, **Delay**, **Echo Freeze**, **Tape Stop**, **Flanger**, **Bitcrush**, plus a low-latency **8-Pad DJ Sampler** (`DjSamplerSynth`).
- 🔴 **Stereo Mix Recorder** — Record live dual-deck mixes with soft-clip limiting (`DjMixRecorderAudioProcessor`), browse Mix History, and share directly from the console.

---

### 🪝 Hook-First Auto-DJ & Harmonic Mixing
- 🚀 **Smart Hook / Chorus Entry (`HookWindowPlanner`)** — Skips slow intros and jumps straight into each song's chorus, drop, or sustained energy peak across multi-track playlists.
- ⏱️ **Configurable Hook Duration** — Switch between **`45s`**, **`65s`** *(default)*, **`85s`**, **`105s`**, or **`Full Song`** inside the DJ Console or **Settings → Song Transitions**.
- 📊 **Live Seekbar Highlight & Countdown** — Every seekbar style highlights the active `[start .. end]` hook window with a live timer badge.
- 🎼 **Harmonic Camelot Mixing & AI DJ Set Builder** — Build curated party playlists inside **AI DJ Set** and auto-order your queue by compatible **BPM + Camelot musical key** (`AUTO-SORT`).
- 🤝 **Beat & Phrase Crossfading (`CrossfadeController`)** — Tiered autonomous transitions (`BEATMATCHED`, `DJ_ASSISTED`, `PLAIN_CROSSFADE`) with tempo stretch/recovery and vocal-clash filtering.

---

### 🌈 12 Real-Time Sound Effects (DSP)
Powered by a custom, zero-allocation PCM16 audio processor (**`AudioEffectStyleProcessor`**) accessible from **two places**:
- ⋮ **Now Playing → 3-Dot Menu → Sound Effects** *(right below **DJ Remix Console**)*
- 🎚️ **Equalizer → Audio Effects** *(wrapping `FlowRow` grid — all 12 chips visible at once!)*

| Emoji | Effect | What It Does |
| :---: | :--- | :--- |
| 🎵 | **Normal** | Clean, untouched original studio mix |
| 🌀 | **8D Audio** | 360° rotating binaural surround with Haas ITD + **adjustable rotation speed slider (`0.5×–2.5×`)** |
| 🌙 | **Slowed + Reverb** | Dreamy `0.85×` tempo/pitch paired with lush stereo Schroeder hall reverb |
| 📻 | **Radio Style** | Vintage `300Hz–3.4kHz` FM broadcast bandpass with warm drive |
| 🔊 | **Bass Boost** | Deep `115Hz` sub-bass club punch with soft-clip headroom protection |
| 📀 | **Lo-Fi Vinyl** | Warm `5.2kHz` tape roll-off, gentle saturation & subtle vinyl crackle |
| 🏟️ | **Concert Hall** | Wide stereo imaging with rich arena reflections & spatial depth |
| ⚡ | **Nightcore** | High-energy `1.20×` sped-up tempo/pitch with airy high-end crispness |
| 📼 | **Vaporwave** | Nostalgic `0.80×` retro tape slowdown with modulated stereo chorus |
| 🌐 | **3D Surround** | Ultra-wide mid/side stereo stage with natural room air |
| 🌊 | **Underwater** | Deep `450Hz` 2-pole submerged low-pass wash with muted reflections |
| 📞 | **Phone Call** | Tight `520Hz–2.4kHz` retro telephone / lo-fi mic filter |

> 🛡️ **Rock-Solid Track-to-Track Persistence:** Selected effects and speed/pitch stay locked across auto-transitions and crossfades (`CrossfadeController` + `onMediaItemTransition`). Hardware audio offload is automatically bypassed whenever a Sound Effect is active so effects never silently drop on the next song!

---

### 🎚️ Parametric Equalizer & Audio Engine
- 🎛️ **Simple & Advanced EQ Modes** — Sculpt frequencies cleanly with `AxionEqScreen` parametric bands, preamp gain, custom profile import/save, and quick system EQ access.
- 🌌 **Spatial Audio Widener** — Dedicated stereo crossfeed & widening toggle (`SpatialAudioProcessor`).
- 🎤 **Live Vocal Suppression** — Continuous center-channel reduction slider for instant karaoke mixes.
- 💎 **Bit-Perfect Bypass** — Automatically suspends EQ, Spatial Audio, Vocal Suppression, and Sound Effects when Bit-Perfect mode is enabled so decoded samples reach your DAC untouched.

---

### 📜 Lyrics, Animated Canvas & Visuals
- ✨ **Word-Timed Synchronized Lyrics** — Smooth syllable/word-level highlighting across multiple providers, including an opt-in **AMLL TTML Database** source *(off by default; coverage varies by track)*.
- 🎬 **Animated Canvas Artwork** — Fullscreen motion artwork loops and dynamic **album-art-derived color palettes** across the player and chrome.
- 📤 **Share Lyrics Cards** — Generate clean lyric shares right from the Now Playing 3-dot menu.

---

### 🧊 Liquid Glass UI & Customization
- 🪟 **Refractive Glass Surfaces (`hig/`)** — Frosted menus, floating tab bar, bouncy Cupertino switches, and translucent sheets built natively in Jetpack Compose.
- 🎨 **Flexible Player & Seekbar Styles** — Choose **Player V2**, classic player, DIY player theming, and **`DEFAULT` / `WAVY` / `SLIM` / `WAVEFORM`** seekbars.
- 📱 **Adaptive Layouts** — Tuned for compact phones, tall screens, tablets, and landscape viewing.

---

### 🔗 Library, Cloud & Social Integrations
- 📂 **Local & Network Storage (`network-storage/`)** — Play on-device music plus **SMB** and **WebDAV** network shares.
- 💚 **Spotify Playlist Import (`spotify/`)** — Bring your Spotify playlists straight into Pika Music.
- 💬 **Discord Rich Presence & Scrobbling (`integrations/`)** — Live Discord RPC, **Last.fm**, **ListenBrainz**, and built-in **song recognition**.
- 🎉 **Listen Together (`listen-together-server/`)** — Synced real-time listening rooms with friends.
- 🔄 **Package-Aware In-App Updater (`NexaMusicUpdater`)** — Updates from inside Settings automatically detect your installed package ID and grab the exact matching APK!

---

## 📱 Screenshots

<div align="center">
  <img src="screenshots/banner.jpg" width="100%" alt="Pika Music — Your player. Your DJ studio.">
</div>

<table>
  <tr><td align="center" width="33%"><a href="screenshots/pika-music-bmw-m-edition-poster.png"><img src="screenshots/pika-music-bmw-m-edition-poster.png" width="300" alt="Pika Music BMW M Edition Poster"></a><br><b>BMW M Edition</b></td><td align="center" width="33%"><a href="screenshots/pika-music-ronin-blade-poster.png"><img src="screenshots/pika-music-ronin-blade-poster.png" width="300" alt="Pika Music Ronin Blade Poster"></a><br><b>Ronin Blade</b></td><td align="center" width="33%"><a href="screenshots/pika-music-comic-edition-poster.png"><img src="screenshots/pika-music-comic-edition-poster.png" width="300" alt="Pika Music Comic Edition Poster"></a><br><b>Comic Edition</b></td></tr><tr><td align="center" width="33%"><a href="screenshots/01-home.jpg"><img src="screenshots/01-home.jpg" width="300" alt="Pika Music Home"></a><br><b>Home</b></td><td align="center" width="33%"><a href="screenshots/02-player-lyrics.jpg"><img src="screenshots/02-player-lyrics.jpg" width="300" alt="Pika Music Player & Lyrics"></a><br><b>Player & Lyrics</b></td><td align="center" width="33%"><a href="screenshots/03-library.jpg"><img src="screenshots/03-library.jpg" width="300" alt="Pika Music Library"></a><br><b>Library</b></td></tr>
  <tr><td align="center" width="33%"><a href="screenshots/04-settings.jpg"><img src="screenshots/04-settings.jpg" width="300" alt="Pika Music Settings"></a><br><b>Settings</b></td><td align="center" width="33%"><a href="screenshots/05-themes.jpg"><img src="screenshots/05-themes.jpg" width="300" alt="Pika Music Themes"></a><br><b>Themes</b></td><td align="center" width="33%"><a href="screenshots/06-dj.jpg"><img src="screenshots/06-dj.jpg" width="300" alt="Pika Music DJ Console"></a><br><b>DJ Console</b></td></tr>
  <tr><td align="center" width="33%"><a href="screenshots/07-effects.jpg"><img src="screenshots/07-effects.jpg" width="300" alt="Pika Music Sound Effects"></a><br><b>Sound Effects</b></td><td align="center" width="33%"><a href="screenshots/08-explore-search.jpg"><img src="screenshots/08-explore-search.jpg" width="300" alt="Pika Music Explore & Search"></a><br><b>Explore & Search</b></td><td align="center" width="33%"><a href="screenshots/09-download.jpg"><img src="screenshots/09-download.jpg" width="300" alt="Pika Music Download"></a><br><b>Download</b></td></tr>
</table>

---

## 📦 Download & Choose Your Package

Every GitHub Release bundles **both APKs in a single release** so you can pick the package that fits your device:

| APK Variant | Package ID | Best For |
| :--- | :--- | :--- |
| **`pikamusic-<ver>.apk`** | `com.pikamusic.app` | ✨ Default standalone **Pika Music** install |
| **`pikamusic-<ver>-origin-island.apk`** | `com.tencent.qqmusic` | 🏝️ **OriginOS Island** live-activity support & seamless updates for existing installs |

- **[⬇️ Download the Latest Pika Music Release](https://github.com/sauravverse1-ship-it/PikaMusic/releases/latest)**
- **[📚 Browse All Releases](https://github.com/sauravverse1-ship-it/PikaMusic/releases)**
- **[📣 Join Pika Music on Telegram](https://t.me/pikamusicgit)**

> **Compatibility:** Android **8.0 (API 26)** or newer • `arm64-v8a` & `x86_64` Universal GMS builds • In-app updater automatically preserves your chosen package (`com.pikamusic.app` ↔ standard, `com.tencent.qqmusic` ↔ Origin Island).

---

## 🏗️ Architecture & Modules

Pika Music is a modular Kotlin + Jetpack Compose + Media3 Android project wired with Hilt, Room, and DataStore:

| Module | Responsibility |
| :--- | :--- |
| `app/` | UI screens, ViewModels, Media3 `MusicService`, `DjEngine`, `DjRemixDeckController`, `AudioEffectStyleProcessor`, `HookWindowPlanner`, updater & Room/DataStore persistence |
| `hig/` | Cupertino-inspired controls, theme tokens, accessibility helpers & Liquid Glass surfaces |
| `innertube/` | YouTube Music InnerTube client, search, browse & stream resolution models |
| `lyrics/` | Multi-provider synchronized lyrics & TTML/LRC parsers |
| `canvas/` | Animated canvas artwork & catalog support |
| `artwork/` | Album art loading, caching, color extraction & smooth transitions |
| `spotify/` | Spotify authentication & playlist importer |
| `integrations/` | Discord Rich Presence, Last.fm, ListenBrainz & music recognition |
| `network-storage/` | SMB & WebDAV remote audio sources |
| `spine/` | Add-on module hosting & lifecycle management |
| `listen-together-server/` | Real-time party room server for Listen Together |

---

## 🛠️ Build Locally

### Requirements
- **JDK 21**
- **Android Studio** with **Android SDK 37** & **Android NDK `27.0.12077973`**

```bash
# Run Hook & Transition unit tests
./gradlew :app:testUniversalGmsDebugUnitTest \
  --tests "com.nexamusic.music.playback.HookWindowPlannerTest" \
  --tests "com.nexamusic.music.data.settings.TransitionWindowTest" \
  --tests "com.nexamusic.music.playback.smart.SectionEntryTest"

# Build standard Pika Music APK (com.pikamusic.app)
./gradlew :app:assembleUniversalGmsRelease

# Build Origin Island APK (com.tencent.qqmusic)
./gradlew :app:assembleUniversalGmsRelease -PcustomApplicationId=com.tencent.qqmusic
```

> On Windows, replace `./gradlew` with `gradlew.bat`.

---

## 🤝 Community, Support & Legal

- 📣 [Telegram Channel](https://t.me/pikamusicgit)
- 💬 [GitHub Discussions](https://github.com/sauravverse1-ship-it/PikaMusic/discussions)
- 🐛 [Report an Issue](https://github.com/sauravverse1-ship-it/PikaMusic/issues)
- 🎧 Companion Auto-DJ Repo: [PikaDJ](https://github.com/sauravverse1-ship-it/PikaDJ)
- 💖 **Support via UPI:** `Sauravverse@fam` ([Pay via UPI](upi://pay?pa=Sauravverse%40fam&pn=Saurav%20Verse&cu=INR))

### Star History

<a href="https://www.star-history.com/?repos=sauravverse1-ship-it%2FPikaMusic&type=date&legend=top-left">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=sauravverse1-ship-it/PikaMusic&type=date&theme=dark&legend=top-left" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=sauravverse1-ship-it/PikaMusic&type=date&legend=top-left" />
    <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=sauravverse1-ship-it/PikaMusic&type=date&legend=top-left" />
  </picture>
</a>

### Legal & License
Pika Music is an independent open-source project and is not affiliated with, endorsed by, or connected to YouTube, Google, or their affiliates. Distributed under the **GNU General Public License v3.0** — see [`LICENSE`](LICENSE) and `NOTICE` where included.

### 💖 Support via UPI
Support ongoing development directly via UPI: **`Sauravverse@fam`** — [Pay via UPI](upi://pay?pa=Sauravverse%40fam&pn=Saurav%20Verse&cu=INR)

<p align="center">
  <a href="upi://pay?pa=Sauravverse%40fam&pn=Saurav%20Verse&cu=INR">
    <img src="assets/upi-qr.jpg" width="280" alt="Scan to pay Sauravverse@fam with any UPI app">
  </a>
</p>

> **Help keep Pika Music alive & accessible ❤️**
> Pika Music is completely **free, ad-free, and open-source** — built and maintained by one developer in their spare time. If this app saves you money or makes your music sound better, consider chipping in via UPI. Even a small contribution helps cover maintenance, bug fixes, new themes, and continued releases so the repo stays open and accessible to everyone.

---

## ❓ Frequently Asked Questions

- **Is DJ Remix Mode forced ON for everyone?** No — it starts **`OFF`** by default on fresh installs so everyday playback is clean and unaltered. Flip it **`ON`** anytime from Home, Now Playing, or Settings.
- **Where are the 12 Sound Effects located?** Right inside **Now Playing → 3-Dot Menu → Sound Effects** *(below DJ Remix Console)* **and** inside **Equalizer → Audio Effects** (with all 12 chips visible at once).
- **Which APK should I install?** Choose `pikamusic-<ver>.apk` (`com.pikamusic.app`) for a clean standalone install, or `pikamusic-<ver>-origin-island.apk` (`com.tencent.qqmusic`) for **OriginOS Island** live-activity support and existing installs.
- **Will in-app updates keep my chosen package?** Yes! `NexaMusicUpdater` automatically downloads the exact APK matching your installed package ID.

---

<div align="center">
  <sub>Crafted &amp; maintained with ❤️ by <b><i>Saurav Verse</i></b></sub>
</div>
