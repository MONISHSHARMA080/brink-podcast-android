# AGENTS.md — Brink Podcast for Android

## 1. Mandatory Post-Feature Gates
Every change must pass all four gates before finalizing:
1. **Build & Static Analysis**: `./gradlew assembleDebug detekt --no-daemon` — 0 compile errors, 0 Detekt findings (`config/detekt/detekt.yml`).
2. **Visual Review (`visual-design-review`)**: Record fresh Roborazzi snapshots (`:app:recordRoborazziDebug`), visually inspect every changed screen PNG against Brink design references (dark & light), and fix all P0/P1 layout, typography, spacing, contrast, or Liquid Glass issues until PASS.
3. **Code Quality Review**: Run `thermo-nuclear-code-quality-review` (simplify structurally, ~1,000-line file ceiling, zero ad-hoc branching).
4. **`pstack` Verification**: Run `interrogate` and `blast-radius` before shipping; keep commits/PRs small and single-slice.

## 2. Single-`:app` Layered Architecture (`com.brink.podcast`)
Exact `android/architecture-samples` (`todoapp`) layering inside `:app`:
- `model/` — Pure Kotlin immutable domain models & `AppScope` (zero Android framework deps).
- `data/source/local/` — Room entities, DAOs, database.
- `data/source/network/` — Ktor 3 `HttpClient`, RSS parser, iTunes Directory source.
- `data/repository/` — Offline-first repositories & DataStore; Room + DataStore = Single Source of Truth (SSOT); always inject `@IoDispatcher`.
- `playback/` — Media3 `ExoPlayer` + `MediaSessionService` behind `PodcastPlaybackController`.
- `ui/designsystem/` (`theme/`, `liquid/`, `components/`) — Pure Compose UI + Liquid Glass chrome.
- `ui/{library,upnext,search,settings,nowplaying}/` — Screens + ViewModels exposing a single immutable `StateFlow<UiState>` (`WhileSubscribed(5_000)`).
- `navigation/`, `di/`, `ui/` — Navigation 3 `BrinkRoute`, Metro `AppGraph`, `BrinkAppShell`.
- **Hard Boundary Rule**: `ui.*` NEVER imports `data.source.*` or Media3 internals.

## 3. Tech Stack & Product Non-Negotiables
- **DI**: Metro (`dev.zacsweers.metro` + `metrox-viewmodel-compose`). No Hilt, Dagger, or Koin.
- **Networking & Images**: Ktor 3 (OkHttp) + Coil 3 (`coil-network-ktor3`). No Retrofit.
- **Storage & Playback**: Room (KSP) + DataStore Preferences + Media3 (`ExoPlayer` + `MediaSessionService`) + Navigation 3.
- **Local-First**: Zero cloud lock-in, zero analytics/telemetry, direct RSS & OPML import.
- **UI & Liquid Glass**: `io.github.kyant0:backdrop` (`LocalLiquidGlassLevel` via Settings **Glassiness** slider `0.0f..1.0f`, bypass `drawBackdrop` below `0.02f`, floating chrome only). Standard Apple Podcasts floating mini-player morphing into expandable `NowPlayingSheet` (never Brink's custom bottom player).

## 4. Project Skills (`.agents/skills/`)
Load and follow as applicable (see `.agents/pstack-models.md` for model budgets):
- `visual-design-review`
- `android-layered-arch`
- `liquid-glass-hig`
- `thermo-nuclear-code-quality-review`
- `poteto-mode`
- `interrogate`
- `blast-radius`
- `tdd`
- `setup-pstack`
- `principle-model-the-domain`
- `principle-subtract-before-you-add`
- `principle-boundary-discipline`
- `principle-type-system-discipline`
- `principle-prove-it-works`

## 5. Visual Review Rule
- Every UI change must run the `visual-design-review` skill: record `:app:recordRoborazziDebug`, inspect the updated PNGs in `app/src/test/snapshots/` against references, and iterate on all P0/P1 visual gaps until PASS.
- Never approve UI changes from code alone; verify dark and light legibility, spacing, typography, and Liquid Glass surfaces on rendered snapshots.
- Preserve the existing `NowPlayingSheet` / `NowPlayingControls` player layout (never redesign it into Brink's custom player).
