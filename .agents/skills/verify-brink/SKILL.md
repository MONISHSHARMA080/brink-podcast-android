---
name: verify-brink
description: Project-local verification skill for brink-podcast-android. Drives static gates, JVM tests, and emulator-free Roborazzi PNG or GIF verification plus fresh-context visual review.
disable-model-invocation: true
---
# Verify Brink

Prove that changes in `brink-podcast-android` work end to end without relying on an Android emulator.

## Doctor check

Run these checks first whenever the environment looks off or a Gradle run fails:

```bash
git status --short
java -version
./gradlew --version
```

Check whether an emulator or device is attached before deciding between Roborazzi and adb:

```bash
adb devices
```

If no device is listed, use Roborazzi for all UI and animation proof.

## Deterministic gates

Run the repo's verification script for the scope of your change:

```bash
bash scripts/verify-runtime.sh --static
bash scripts/verify-runtime.sh --unit
bash scripts/verify-runtime.sh --snapshots
```

Or run all three in one command:

```bash
bash scripts/verify-runtime.sh --all
```

When a physical device or emulator is attached, also run:

```bash
bash scripts/verify-runtime.sh --device
```

## Choosing the visual capture format

Consult `docs/feature-map.md` for canonical `testTag` values and screens, and use `app/src/test/kotlin/com/brink/podcast/ui/BrinkUiScreenshotTest.kt` to drive the UI under Robolectric and Roborazzi.

Pick the capture format that matches what changed:

- Static layouts, spacing, typography, contrast, or dark and light themes: record PNG snapshots with `./gradlew :app:recordRoborazziDebug --no-daemon`. Snapshots write to `app/build/outputs/roborazzi/snapshots`.
- Animations, shared-element transitions, pull-to-refresh, or gesture motion: capture an animated GIF with `captureRoboGif` or capture a multi-frame PNG sequence at explicit clock steps such as `0.15`, `0.50`, and `0.85` using `composeRule.mainClock.advanceTimeBy(...)`.
- Real device frame pacing or full-motion playback: capture `gfxinfo` and screen video via `adb` only when a device is attached.

## Fresh-context visual review

Never rubber-stamp your own screenshots from the implementing thread.

1. Spawn a fresh-context subagent with no prior chat history.
2. Pass it the exact rendered PNG, GIF, or frame-sequence paths from `app/build/outputs/roborazzi/snapshots` or `app/build/verification/`.
3. Instruct the subagent to load `.agents/skills/visual-design-review/SKILL.md` and report whether the feature works, any P0 or P1 visual defects, and concrete fixes.
4. Fix every verified P0 and P1 issue, re-record the affected snapshots or GIFs, and run another fresh-context review until it passes.

## Proof bar

Do not submit a green build alone as evidence. A complete verification report includes:

- The exact commands run and their exit status.
- The rendered PNG, GIF, or frame paths inspected.
- The fresh-context reviewer's verdict and any issues fixed across rounds.

## Cleanup

Leave proof artifacts in `app/build/outputs/roborazzi/snapshots` or `app/build/verification/` for review. Revert any temporary test scaffolding that is not meant to be committed, and update baseline snapshots only for intentional visual changes.
