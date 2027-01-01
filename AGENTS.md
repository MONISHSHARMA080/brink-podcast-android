# AGENTS.md - Brink Podcast for Android

Brink is a local-first, iOS-inspired Liquid Glass Android podcast player with direct RSS feed import, no cloud lock-in, and PostHog analytics (event instrumentation to be expanded as features mature).

## Non-Obvious Stack & Constraints
- **DI**: Metro (`dev.zacsweers.metro`, `metrox-viewmodel-compose`). Never Hilt, Dagger, or Koin.
- **Networking & Images**: Ktor 3 (OkHttp) and Coil 3. Never Retrofit.
- **Storage, Playback & Nav**: Room v1 with exported schema (`1.json`, no migrations, never `fallbackToDestructiveMigration`), Proto DataStore, Media3 (`ExoPlayer` + `MediaSessionService`), Navigation 3.
- **Coroutine Safety**: Never use raw stdlib `runCatching` in `suspend` or coroutine code; use `com.brink.podcast.model.runSuspendCatching`.
- **UI Invariants**: Keep the existing floating Apple Podcasts mini-player morph and `NowPlayingSheet` / `NowPlayingControls` layout unless explicitly asked to redesign them.

## Verification Gates (What "Done" Means)
1. **Static & Guardrails**: `bash scripts/verify-runtime.sh --static` (UI guardrails, Detekt, Android Lint, `assembleDebug`). Must pass with zero findings.
2. **Unit & Architecture Tests**: `bash scripts/verify-runtime.sh --unit` (`:app:testDebugUnitTest`, including `ArchitectureBoundaryTest`).
3. **Visual Verification**: For any UI, animation, or Liquid Glass change, run `verify-brink` to capture Roborazzi PNGs, GIFs, or video frames (or `bash scripts/verify-runtime.sh --device` when a device/emulator is attached), then spawn a fresh-context `visual-design-review` subagent to inspect the rendered output. Update Roborazzi baselines (`:app:recordRoborazziDebug`) only for intentional visual changes.

## Progressive Disclosure
- **Feature Map**: `docs/feature-map.md` (routes, screens, modal sheets, state owners, `testTag`s).
- **Project Skills**: `.agents/skills/` (use `poteto-mode` as the default router for non-trivial tasks, `liquid-glass-hig` for Liquid Glass/shader work, and `verify-brink` for runtime/visual verification).
