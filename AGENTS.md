# AGENTS.md - Brink Podcast for Android

## 1. Mandatory Post-Feature Gates
Every change must pass these deterministic gates before finalizing:
1. **Guardrails & Static Analysis**: `bash scripts/verify-runtime.sh --static` (`scripts/check-ui-guardrails.sh`, `:app:detektDebug`, `:app:lintDebug`, `:app:assembleDebug`). Zero compile errors, zero Detekt findings (`config/detekt/detekt.yml`), zero Android Lint errors, zero architecture boundary violations, and zero file-ceiling violations.
2. **Unit & Architecture Tests**: `bash scripts/verify-runtime.sh --unit` (`:app:testDebugUnitTest`). Must pass, including `ArchitectureBoundaryTest`. Add unit or property tests whenever modifying repositories, parsers, playback state, or ViewModels.
3. **Visual Regression & Runtime Verification**: Run the `verify-brink` skill for every UI, animation, or Liquid Glass change. When no Android emulator or device is attached, use Roborazzi to capture PNG snapshots for static UI or GIFs and multi-frame sequences for animations, then spawn a fresh-context subagent running `visual-design-review` to inspect the rendered media. Run `bash scripts/verify-runtime.sh --device` when a device or emulator is attached.
4. **Code Quality & Compose Runtime Review**: Keep files modular around the 1,000-line ceiling. Avoid duplicate controls, hardcoded theme hex colors outside `theme/` and `liquid/`, `BoxWithConstraints`, raw `delay()` in UI composables, and raw stdlib `runCatching` in `suspend` or coroutine code. Use `com.brink.podcast.model.runSuspendCatching` instead.

## 2. Single-`:app` Layered Architecture (`com.brink.podcast`)
Exact `android/architecture-samples` (`todoapp`) layering inside `:app`, enforced by `scripts/check-ui-guardrails.sh` and `ArchitectureBoundaryTest`:
- `model/`: Pure Kotlin immutable domain models, `SuspendResult`, and `AppScope` with zero Android or Ktor dependencies.
- `data/source/local/`: Room entities, DAOs, and database. Export schemas and never use `fallbackToDestructiveMigration`.
- `data/source/network/`: Ktor 3 `HttpClient`, RSS parser, and iTunes Directory source.
- `data/repository/`: Offline-first repositories and DataStore. Room plus DataStore is the Single Source of Truth. Always inject `@IoDispatcher`.
- `playback/`: Media3 `ExoPlayer` and `MediaSessionService` behind `PodcastPlaybackController`.
- `analytics/`: Product analytics and experiment tracking (PostHog).
- `ui/designsystem/` (`theme/`, `liquid/`, `components/`): Pure Compose UI and Liquid Glass chrome with zero imports from feature packages.
- `ui/{home,library,search,settings,nowplaying}/`: Screens and ViewModels exposing a single immutable `StateFlow<UiState>` using `WhileSubscribed(5_000)`.
- `navigation/`, `di/`, `ui/`: Navigation 3 `BrinkRoute`, Metro `AppGraph`, and `BrinkAppShell`.
- **Feature Map**: Consult `docs/feature-map.md` for canonical routes, screens, modal sheets, state owners, and `testTag` conventions.
- **Hard Boundary Rule**: `ui.*` never imports `data.source.*`, Room, Ktor, or Media3. `data.*` and `playback.*` never import `ui.*` or Compose.

## 3. Tech Stack & Product Non-Negotiables
- **DI**: Metro (`dev.zacsweers.metro` and `metrox-viewmodel-compose`). No Hilt, Dagger, or Koin.
- **Networking & Images**: Ktor 3 with OkHttp and Coil 3 (`coil-network-ktor3`). No Retrofit.
- **Storage & Playback**: Room with KSP, DataStore Preferences, Media3 (`ExoPlayer` and `MediaSessionService`), and Navigation 3.
- **Local-First & Analytics**: Zero cloud lock-in and direct RSS feed import. Product analytics and experiment tracking use PostHog (`analytics/`), with full event instrumentation to be set up as features mature.
- **UI & Liquid Glass**: `io.github.kyant0:backdrop` via `LocalLiquidGlassLevel` and Settings Glassiness slider `0.0f..1.0f`. Bypass `drawBackdrop` below `0.02f`, floating chrome only. Standard Apple Podcasts floating mini-player morphing into expandable `NowPlayingSheet`. Preserve transition and shader lifecycle invariants: never toggle `bypassBackdrop` or swap to `RectangleShape` mid-transition, never double-blur a `LayerBackdrop`, and gate offscreen backdrop capture when occluded or below `0.02f` or below API 33.
- **Edge-to-Edge & Adaptive UI**: Always account for `WindowInsets` for status bars and navigation bars, and use width-adaptive layouts rather than hardcoded column counts or device-specific padding constants.

## 4. Project Skills (`.agents/skills/`)
Load and follow as applicable. See `.agents/pstack-models.md` for model budgets:
- `poteto-mode` (default router skill for non-trivial tasks)
- `verify-brink` (deterministic gates, emulator-free Roborazzi PNG/GIF capture, and fresh-context visual review)
- `android-layered-arch`
- `liquid-glass-hig`
- `compose-runtime-review`
- `thermo-nuclear-code-quality-review`
- `visual-design-review`
- `tdd`
- `interrogate`
- `blast-radius`

## 5. UI Non-Negotiables
- Preserve the existing `NowPlayingSheet` and `NowPlayingControls` player layout unless explicitly asked to redesign it.
- Keep existing test files intact in `app/src/test/` and update Roborazzi snapshots (`:app:recordRoborazziDebug`) only for intentional visual changes.
