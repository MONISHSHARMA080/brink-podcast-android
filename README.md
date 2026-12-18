# Brink Podcast for Android

A local-first, Liquid Glass podcast player for Android inspired by [Brink](https://trybrink.app/) and built with Jetpack Compose, **Metro DI**, **Ktor 3**, **Room**, **Media3**, **Navigation 3**, and **`io.github.kyant0:backdrop`**.

## Highlights

- **Local-First Layered Architecture**: Single `:app` module organized with strict layered packages matching [`android/architecture-samples`](https://github.com/android/architecture-samples/tree/main/app/src/main/java/com/example/android/architecture/blueprints/todoapp). Room + DataStore Preferences act as the Single Source of Truth (SSOT) — zero proprietary backend, zero telemetry.
- **Liquid Glass UI + Settings Glassiness Slider**: Powered by `io.github.kyant0:backdrop:2.0.2` (real-time AGSL optical lensing & refraction on Android 13+, graceful frosted fallback on API < 33). Adjust the continuous **Glassiness Slider (`0%–100%`)** in **Settings** with a live interactive preview card.
- **Standard Apple-Style Player**: Floating Liquid Glass mini-player docked above the bottom tab pill, morphing via shared-element transitions into an expandable full-screen `NowPlayingSheet` (Artwork, Chapters, and Up Next stages, capsule scrubber, `-15s / +30s` skip, variable speed, sleep timer, and timestamped bookmarks).
- **Modern Android Stack**:
  - **DI**: [Metro](https://github.com/ZacSweers/metro) (`dev.zacsweers.metro`) + `metrox-viewmodel-compose`
  - **Networking**: Ktor 3 (OkHttp engine) + RSS 2.0 / iTunes XML parser + iTunes Directory search
  - **Storage**: Room (KSP) + DataStore Preferences + local audio file downloads & OPML import
  - **Playback**: AndroidX Media3 (`ExoPlayer` + `MediaSessionService`)
  - **Navigation & Media**: Jetpack Navigation 3 (`NavDisplay` + `@Serializable` `NavKey`) + Coil 3 (Ktor 3)
  - **Static Analysis**: Detekt (`dev.detekt`) with Compose-friendly rules in `config/detekt/detekt.yml`

## Package Structure (`:app`)

```text
app/src/main/kotlin/com/brink/podcast/
 ├── model/                     Pure Kotlin domain models & AppScope
 ├── data/
 │   ├── source/local/          Room Entities, DAOs, BrinkDatabase
 │   ├── source/network/        Ktor 3 HttpClient, PodcastRssParser, iTunes Directory
 │   └── repository/            Offline-first Repositories, DataStore, SampleSeedData
 ├── playback/                  Media3 ExoPlayer + MediaSessionService + Controller
 ├── ui/
 │   ├── designsystem/          BrinkTheme, LiquidGlassTokens, LiquidChrome, ArtworkImage
 │   ├── library/               Library, Podcast Detail, Episode Detail
 │   ├── upnext/                Full-page Up Next queue
 │   ├── search/                Local + iTunes Directory search, Add RSS URL, OPML import
 │   ├── settings/              Live Glassiness preview + slider, Theme, Playback & Audio
 │   ├── nowplaying/            Apple-style expandable NowPlayingSheet & popovers
 │   └── BrinkAppShell.kt       Top-level scaffold, floating dock & mini-player
 ├── navigation/                Navigation 3 BrinkRoute keys
 └── di/                        Metro AppGraph
```

## Build & Verify

```bash
./gradlew assembleDebug detekt --no-daemon
```

## Contributing & Agent Rules

Read [`AGENTS.md`](./AGENTS.md) before making any change. Every change must pass `./gradlew assembleDebug detekt --no-daemon`, `thermo-nuclear-code-quality-review`, and `pstack` verification.
