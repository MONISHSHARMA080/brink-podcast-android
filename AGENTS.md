# AGENTS.md — Brink Podcast for Android

## 1. Mandatory Post-Feature Gates
Every change must pass these deterministic gates before finalizing:
1. **Guardrails & Static Analysis**: `bash scripts/verify-runtime.sh --static` (`scripts/check-ui-guardrails.sh`, `:app:detektDebug`, `:app:lintDebug`, `:app:assembleDebug`) — 0 compile errors, 0 Detekt findings (`config/detekt/detekt.yml`), 0 Android Lint errors, 0 architecture boundary violations, and 0 file-ceiling violations.
2. **Unit & Architecture Tests**: `bash scripts/verify-runtime.sh --unit` (`:app:testDebugUnitTest`) — must pass, including `ArchitectureBoundaryTest`. Add unit/property tests whenever modifying repositories, parsers, playback state, or ViewModels.
3. **Visual Regression & Runtime Verification**: Run `bash scripts/verify-runtime.sh --snapshots` (`:app:verifyRoborazziDebug`) whenever modifying UI or Liquid Glass components; use `bash scripts/verify-runtime.sh --device` when an emulator/device is attached to capture `gfxinfo` framestats and screenshots.
4. **Code Quality & Compose Runtime Review**: Keep files modular (~1,000-line ceiling), avoid duplicate controls, hardcoded theme hex colors outside `theme/` & `liquid/`, `BoxWithConstraints`, raw `delay()` in UI composables, and raw stdlib `runCatching` in `suspend`/coroutine code (use `com.brink.podcast.model.runSuspendCatching`).

## 2. Single-`:app` Layered Architecture (`com.brink.podcast`)
Exact `android/architecture-samples` (`todoapp`) layering inside `:app` (enforced by `scripts/check-ui-guardrails.sh` and `ArchitectureBoundaryTest`):
- `model/` — Pure Kotlin immutable domain models, `SuspendResult`, & `AppScope` (zero Android/Ktor deps).
- `data/source/local/` — Room entities, DAOs, database (export schemas; never use `fallbackToDestructiveMigration`).
- `data/source/network/` — Ktor 3 `HttpClient`, RSS parser, iTunes Directory source.
- `data/repository/` — Offline-first repositories & DataStore; Room + DataStore = Single Source of Truth (SSOT); always inject `@IoDispatcher`.
- `playback/` — Media3 `ExoPlayer` + `MediaSessionService` behind `PodcastPlaybackController`.
- `ui/designsystem/` (`theme/`, `liquid/`, `components/`) — Pure Compose UI + Liquid Glass chrome (zero imports from feature packages).
- `ui/{home,library,search,settings,nowplaying}/` — Screens + ViewModels exposing a single immutable `StateFlow<UiState>` (`WhileSubscribed(5_000)`).
- `navigation/`, `di/`, `ui/` — Navigation 3 `BrinkRoute`, Metro `AppGraph`, `BrinkAppShell`.
- **Feature Map**: Consult `docs/feature-map.md` for canonical routes, screens, modal sheets, state owners, and `testTag` conventions.
- **Hard Boundary Rule**: `ui.*` NEVER imports `data.source.*`, Room, Ktor, or Media3; `data.*` and `playback.*` NEVER import `ui.*` or Compose.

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

## 5. UI Non-Negotiables
- Preserve the existing `NowPlayingSheet` / `NowPlayingControls` player layout unless explicitly asked to redesign it.
- Keep existing test files intact in `app/src/test/` and update Roborazzi snapshots (`:app:recordRoborazziDebug`) only for intentional visual changes.
