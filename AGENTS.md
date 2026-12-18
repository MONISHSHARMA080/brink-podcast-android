# AGENTS.md — Brink Podcast for Android

This file defines the non-negotiable architecture, modern stack, design, `pstack` engineering workflow, and code review standards for all human and AI contributors (including orchestrator and subagents) working on `brink-podcast-android`.

## 1. Mandatory Review Gates (Every Commit & Pull Request)

Every change MUST pass two review gates before finalizing or merging:

1. **Thermo-Nuclear Code Quality Review** (`.agents/skills/thermo-nuclear-code-quality-review/SKILL.md`):
   - Hunt for **"code judo"** structural simplifications that delete entire branches, helpers, modes, or layers rather than rearranging complexity.
   - **1,000-line file ceiling**: Never let a file exceed ~1,000 lines without a compelling structural reason.
   - **Zero spaghetti growth**: Reject ad-hoc `if` branches or scattered special cases; move branching into dedicated policy objects, sealed state machines, or modules.
   - **Clean design over "it works"**: Never rubber-stamp messy code.
   - **Canonical layering**: Never leak Ktor DTOs, Room entities, or Media3 internals into `:feature:*` or `:core:designsystem`.
2. **`pstack` Engineering & Verification Discipline** (`.agents/skills/poteto-mode/`, `.agents/skills/interrogate/`, `.agents/skills/blast-radius/`):
   - Follow `pstack` principles: *go deep before coding* (`model-the-domain`), *subtract before you add* (`principle-subtract-before-you-add`), *boundary discipline* (`principle-boundary-discipline`), *type-system discipline* (`principle-type-system-discipline`), and *prove it works* (`principle-prove-it-works`).
   - Run adversarial review (`/interrogate`) and check blast radius before shipping stacked PRs.
   - Keep PRs small, focused on one logical slice, stacked only on PRs they directly depend on, with Conventional Commit titles.

## 2. Android Official Layered Architecture

Follow [Android's Official App Architecture Guide](https://developer.android.com/topic/architecture) and [`android/architecture-samples` (`todoapp`)](https://github.com/android/architecture-samples/tree/main/app/src/main/java/com/example/android/architecture/blueprints/todoapp):

### Layers & Responsibilities
- **UI Layer (`:feature:*`, `:core:designsystem`)**:
  - Composables render immutable `UiState` and emit user events upward; they never mutate repositories or data sources directly.
  - `ViewModel` state holders expose a single immutable `StateFlow<UiState>` via `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialState)`. Never expose `MutableStateFlow` publicly.
  - Single-Activity (`MainActivity`), edge-to-edge (`enableEdgeToEdge()`), Navigation 3 (`NavDisplay` + `@Serializable` `NavKey` per-tab back stacks).
- **Domain Layer (Optional)**:
  - Add use-case classes *only* when encapsulating non-trivial business logic reused across multiple `ViewModel`s. Never create pass-through use cases.
- **Data Layer (`:core:data`, `:core:database`, `:core:network`)**:
  - **Offline-First / Local-First SSOT**: Local Room database (`:core:database`) and DataStore Preferences are the Single Source of Truth. Repositories expose `Flow`s directly from Room/DataStore. Network refreshes fetch RSS feeds via Ktor (`:core:network`), parse them at the boundary, and upsert into Room.
  - One Repository per domain data type (`PodcastRepository`, `EpisodeRepository`, `QueueRepository`, `SettingsRepository`).
  - **Main-Safety & Injectable Dispatchers**: Data-layer classes own their concurrency policy and inject `CoroutineDispatcher`s via Metro rather than hardcoding `Dispatchers.IO`.

### Module Dependency Rules
- `:app` → `:feature:*`, `:core:*` (wires Metro `@DependencyGraph`, `MainActivity`, `BrinkAppShell`).
- `:feature:*` → `:core:designsystem`, `:core:model`, `:core:data`, `:core:playback`. **Never** depend on another `:feature:*`, `:core:network`, or `:core:database`.
- `:core:designsystem` → `:core:model`, `io.github.kyant0:backdrop`. Pure UI, zero data/network dependencies.
- `:core:model` → Pure Kotlin immutable models. Zero Android framework dependencies.
- `:core:network` → Ktor 3 + RSS parser + iTunes Directory API. Never exposed to `:feature:*`.
- `:core:database` → Room entities & DAOs. Never exposed to `:feature:*`.
- `:core:data` → Repositories bridging `:core:database`, `:core:network`, and DataStore into `:core:model`.
- `:core:playback` → Media3 ExoPlayer + `MediaSessionService` behind `PodcastPlaybackController`.

## 3. Modern Android Tech Stack (Non-Negotiables)

- **Dependency Injection**: **Metro** (`dev.zacsweers.metro` + `metrox-viewmodel-compose`). Do **not** add Hilt, Dagger, or Koin. Use `@DependencyGraph(AppScope::class)`, `@SingleIn(AppScope::class)`, `@ContributesBinding`, `@ContributesIntoMap`, `@ViewModelKey`, `@Provides`, `@Inject`, and `metroViewModel()`.
- **Networking**: **Ktor 3** (`ktor-client-okhttp`, `ktor-client-content-negotiation`, `ktor-serialization-kotlinx-json`). Do **not** add Retrofit.
- **Liquid Glass**: **`io.github.kyant0:backdrop:2.0.2`** (`Kyant0/AndroidLiquidGlass`) for real-time AGSL optical lensing/refraction on Android 13+ with graceful frosted fallback on API < 33.
- **Local-First Storage**: **Room** (with KSP) for podcasts, episodes, queue, and bookmarks; **DataStore Preferences** for user settings (including the continuous `glassiness` slider `0.0f..1.0f`).
- **Audio Playback**: **Media3** (`media3-exoplayer`, `media3-session`) with full offline/local file and direct RSS stream playback.
- **Navigation & Images**: **Jetpack Navigation 3** + **Coil 3** (with `coil-network-ktor3`).
- **Zero Cloud Lock-in / Zero Analytics**: App is strictly local-first. Never add telemetry, Firebase Analytics, or proprietary backend requirements.

## 4. UI, Liquid Glass & Player Rules

1. **Standard Apple Player (NOT Brink's Bottom Player)**:
   - Use the **standard Apple Podcasts / Apple Music floating mini-player** sitting above the floating Liquid Glass tab dock, morphing via shared-element transitions into a full-screen expandable `NowPlayingSheet`.
   - Do **not** implement Brink's unique custom bottom player bar.
2. **Brink-Inspired Editorial Browsing**:
   - Clean editorial calm, artwork-derived ambient palettes, generous spacing, smart library filters (*All*, *In Progress*, *Downloaded*, *Unplayed*, *Starred*), full-page Up Next queue, Podcast/Episode detail with chapters & bookmarks, and direct RSS/OPML import.
3. **Liquid Glass Hierarchy & Settings Glassiness Slider**:
   - Apply real-time `drawBackdrop` shaders **only** to floating navigation/transport chrome (`LiquidBottomDock`, `LiquidMiniPlayer`, floating top-bar controls, sheets/popovers) — never on scrolling content lists or show notes.
   - All `LiquidGlassSurface` instances MUST read `LocalLiquidGlassLevel.current` (`0.0f..1.0f`, persisted in DataStore, adjustable live in **Settings -> Appearance -> Glassiness** with an interactive preview card) via `LiquidGlassTokens.from(glassiness, isDark)`.
   - At `glassiness < 0.02f`, bypass `drawBackdrop` completely for zero GPU overhead.

## 5. Installed Project Skills (`.agents/`)

- `.agents/pstack-models.md` — `pstack` per-role model & reasoning budget configuration.
- `.agents/skills/thermo-nuclear-code-quality-review/SKILL.md` — Mandatory structural code quality audit.
- `.agents/skills/android-layered-arch/SKILL.md` — Android Layered Architecture + Metro + Ktor + Room rules.
- `.agents/skills/liquid-glass-hig/SKILL.md` — Liquid Glass HIG + `LiquidGlassTokens` glassiness slider rules.
- `.agents/skills/poteto-mode/` & `.agents/skills/interrogate/` & `.agents/skills/blast-radius/` & `.agents/skills/tdd/` — `pstack` rigorous engineering playbooks and principles.
