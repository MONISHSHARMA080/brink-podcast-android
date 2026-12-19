---
name: visual-design-review
description: Run a screenshot-based visual design review for UI changes using Roborazzi snapshots against design references. Use after any Compose UI change or before shipping visual updates.
---
# Visual Design Review

Verify rendered Roborazzi screenshots against design references before pushing UI changes.

## Steps

1. Record fresh snapshots with `./gradlew :app:recordRoborazziDebug --no-daemon`.
2. Inspect every changed screen PNG in `app/src/test/snapshots/` side by side with the design references.
3. Check hierarchy, spacing, typography, contrast, Liquid Glass rim/frost clarity, and clipping across dark and light themes.
4. Fix all P0 (broken/clipped) and P1 (visual mismatch/polish) issues, re-record, and re-inspect until PASS.
