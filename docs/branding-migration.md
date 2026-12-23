# Pika Music Branding & Package IDs

This repository is **Pika Music** (`https://github.com/sauravverse1-ship-it/PikaMusic`), maintained by **Saurav Verse**.

- **Display App Name:** `Pika Music` (`@string/app_name`)
- **Gradle Root Project Name:** `PikaMusic` (`settings.gradle.kts`)
- **Standard Release Package ID:** `com.pikamusic.app` (`pikamusic-<version>.apk`)
- **Origin Island Release Package ID:** `com.tencent.qqmusic` (`pikamusic-<version>-origin-island.apk`, built with `-PcustomApplicationId=com.tencent.qqmusic`)
- **Official Icon:** `assets/pikamusic-icon.png`
- **Official Channel:** https://t.me/pikamusicgit

> Internal Kotlin package roots (`com.nexamusic.music`), Room schema namespaces, and native library names (`nexamusic_analysis`) are retained internally solely for database/upgrade compatibility and third-party add-on support.
