---
name: visual-design-review
description: Run a fresh-context visual design review for UI and animation changes using rendered Roborazzi PNGs, GIFs, or multi-frame sequences. Use after any Compose UI or Liquid Glass change and whenever verify-brink spawns a visual reviewer.
---
# Visual design review

Verify rendered Roborazzi PNGs, GIFs, or multi-frame sequences from a fresh context before finalizing UI changes. Never review from code alone.

## Steps

1. Record fresh captures with `./gradlew :app:recordRoborazziDebug --no-daemon` for static UI, or capture a GIF or multi-frame PNG sequence at animation timestamps for transitions and motion.
2. Inspect every changed PNG, GIF, or frame sequence in `app/build/outputs/roborazzi/snapshots/` and `app/build/verification/`.
3. Check visual hierarchy, spacing, typography, dark and light theme contrast, Liquid Glass rim and frost clarity, clipping or overlap, and whether a first-time user can tell what is happening immediately.
4. Report what works, every P0 broken or clipped defect, and every P1 visual mismatch or polish fix.
5. Fix all verified P0 and P1 issues, re-record the affected captures, and run a new fresh-context review round until it passes.
