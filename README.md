# Brink Podcast for Android

A local-first, Liquid Glass podcast player for Android inspired by [Brink](https://trybrink.app/) and built with Jetpack Compose, **Metro DI**, **Ktor 3**, **Room**, **Media3**, **Navigation 3**, and **`io.github.kyant0:backdrop`**.

## Highlights

- **Local-First Architecture**: Follows [Android's Official Layered Architecture](https://developer.android.com/topic/architecture) and [`architecture-samples`](https://github.com/android/architecture-samples/tree/main/app/src/main/java/com/example/android/architecture/blueprints/todoapp). Room + DataStore Preferences act as the Single Source of Truth (SSOT) — zero proprietary backend, zero telemetry.
- **Liquid Glass UI + Settings Glassiness Slider**: Powered by `io.github.kyant0:backdrop:2.0.2` (real-time AGSL optical lensing & refraction on Android 13+, graceful frosted fallback on API < 33). Adjust the continuous **Glassiness Slider (`0%–100%`)** in **Settings** with a live interactive preview card.
- **Standard Apple-Style Player**: Floating Liquid Glass mini-player docked above the bottom tab pill, morphing via shared-element transitions into an expandable full-screen `NowPlayingSheet` (with Artwork, Chapters, and Up Next stages, capsule scrubber, `-15s / +30s` skip, variable speed, sleep timer, and timestamped bookmarks).
- **Modern Android Stack**:
  - **DI**: [Metro](https://github.com/ZacSweers/metro) (`dev.zacsweers.metro`) + `metrox-viewmodel-compose`
  - **Networking**: Ktor 3 (OkHttp engine) + pure JVM-testable RSS 2.0 / iTunes XML parser + iTunes Directory search
  - **Storage**: Room (KSP) + DataStore Preferences + local audio file downloads & OPML import
  - **Playback**: AndroidX Media3 (`ExoPlayer` + `MediaSessionService`)
  - **Navigation & Media**: Jetpack Navigation 3 (`NavDisplay` + `@Serializable` `NavKey`) + Coil 3 (Ktor 3)
- **Engineering & Review Workflow**: Configured with [`pstack`](https://github.com/backnotprop/pstack) agent skills (`.agents/pstack-models.md`, `poteto-mode`, `interrogate`, `blast-radius`, `tdd`) and the mandatory **Thermo-Nuclear Code Quality Review** gate in `AGENTS.md`.

## Module Graph

```text
:app
 ├── :feature:library      (Brink-style Library, Podcast Detail, Episode Detail)
 ├── :feature:upnext       (Full-page Up Next queue)
 ├── :feature:search       (Local + iTunes Directory search, Add RSS URL, OPML import)
 ├── :feature:settings     (Live Glassiness preview + slider, Theme, Playback & Audio)
 ├── :feature:nowplaying   (Apple-style expandable NowPlayingSheet)
 ├── :core:designsystem    (LiquidGlassTokens, LiquidGlassSurface, LiquidBottomDock, LiquidMiniPlayer)
 ├── :core:playback        (Media3 ExoPlayer + MediaSessionService + PodcastPlaybackController)
 ├── :core:data            (Offline-first Repositories + DataStore + Download Manager)
 ├── :core:database        (Room Entities & DAOs)
 ├── :core:network         (Ktor 3 HttpClient + PodcastRssParser + iTunes Directory)
 └── :core:model           (Pure Kotlin domain models & AppScope)
```

## Contributing & Agent Rules

Read [`AGENTS.md`](./AGENTS.md) before making any change. Every commit and PR must pass both `pstack` verification and the Thermo-Nuclear Code Quality Review.
