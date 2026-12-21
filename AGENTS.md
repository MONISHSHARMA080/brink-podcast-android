# AGENTS.md — Brink Podcast for Android

## 1. Mandatory Post-Feature Gates
Every change must pass these gates before finalizing:
1. **Build, Guardrails & Static Analysis**: `scripts/check-ui-guardrails.sh` and `./gradlew :app:detekt :app:lintDebug :app:assembleDebug --no-daemon` — 0 compile errors, 0 Detekt findings (`config/detekt/detekt.yml`), 0 Android Lint errors, and 0 file-ceiling violations.
2. **Code Quality & Compose Runtime Review**: Keep files modular (~1,000-line ceiling), avoid duplicate controls, hardcoded theme hex colors, single-use wrapper bloat, eager lists inside `LazyColumn`, and Compose/transition runtime smells (`compose-runtime-review`, `liquid-glass-hig`, `thermo-nuclear-code-quality-review`).
3. **Testing Policy**: Do **not** write or run unit tests or Roborazzi screenshot tests automatically (locally or in CI) unless the user explicitly asks. Keep existing test files intact in `app/src/test/` without deleting them.

## 2. Single-`:app` Layered Architecture (`com.brink.podcast`)
Exact `android/architecture-samples` (`todoapp`) layering inside `:app`:
- `model/` — Pure Kotlin immutable domain models & `AppScope` (zero Android framework deps).
- `data/source/local/` — Room entities, DAOs, database.
- `data/source/network/` — Ktor 3 `HttpClient`, RSS parser, iTunes Directory source.
- `data/repository/` — Offline-first repositories & DataStore; Room + DataStore = Single Source of Truth (SSOT); always inject `@IoDispatcher`.
- `playback/` — Media3 `ExoPlayer` + `MediaSessionService` behind `PodcastPlaybackController`.
- `ui/designsystem/` (`theme/`, `liquid/`, `components/`) — Pure Compose UI + Liquid Glass chrome.
- `ui/{home,library,search,settings,nowplaying}/` — Screens + ViewModels exposing a single immutable `StateFlow<UiState>` (`WhileSubscribed(5_000)`).
- `navigation/`, `di/`, `ui/` — Navigation 3 `BrinkRoute`, Metro `AppGraph`, `BrinkAppShell`.
- **Hard Boundary Rule**: `ui.*` NEVER imports `data.source.*` or Media3 internals.

## 3. Tech Stack & Product Non-Negotiables
- **DI**: Metro (`dev.zacsweers.metro` + `metrox-viewmodel-compose`). No Hilt, Dagger, or Koin.
- **Networking & Images**: Ktor 3 (OkHttp) + Coil 3 (`coil-network-ktor3`). No Retrofit.
- **Storage & Playback**: Room (KSP) + DataStore Preferences + Media3 (`ExoPlayer` + `MediaSessionService`) + Navigation 3.
- **Local-First**: Zero cloud lock-in, zero analytics/telemetry, direct RSS feed import.
- **UI & Liquid Glass**: `io.github.kyant0:backdrop` (`LocalLiquidGlassLevel` via Settings **Glassiness** slider `0.0f..1.0f`, bypass `drawBackdrop` below `0.02f`, floating chrome only). Standard Apple Podcasts floating mini-player morphing into expandable `NowPlayingSheet`. Preserve transition/shader lifecycle invariants: never toggle `bypassBackdrop` or swap to `RectangleShape` mid-transition, never double-blur a `LayerBackdrop`, and gate offscreen backdrop capture when occluded or `< 0.02f` / API < 33.
- **Edge-to-Edge & Adaptive UI**: Always account for `WindowInsets` (status bars & navigation bars) and use width-adaptive layouts rather than hardcoded column counts or device-specific padding constants.

## 4. Project Skills (`.agents/skills/`)
Load and follow as applicable (see `.agents/pstack-models.md` for model budgets):
- `android-layered-arch`
- `liquid-glass-hig`
- `compose-runtime-review`
- `thermo-nuclear-code-quality-review`
- `visual-design-review`
- `tdd`
- `interrogate`
- `blast-radius`

## 5. UI & Testing Rules
- Preserve the existing `NowPlayingSheet` / `NowPlayingControls` player layout unless explicitly asked to redesign it.
- Only write or run unit tests and Roborazzi screenshot tests (`:app:recordRoborazziDebug` / `:app:verifyRoborazziDebug`) when explicitly requested by the user.
