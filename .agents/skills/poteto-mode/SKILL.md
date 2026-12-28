---
name: poteto-mode
description: Project router skill for brink-podcast-android modeled on pstack. Use for non-trivial features, bug fixes, refactors, UI polish, or reviews in this repository.
disable-model-invocation: true
---
# Poteto mode

Route every non-trivial task in `brink-podcast-android` through a repeatable playbook, parallel subagents, and evidence-backed verification.

## First step on every task

1. Read `AGENTS.md`, `docs/feature-map.md`, and `.agents/pstack-models.md`.
2. Restate the user's goal, the smallest change that meets it, and the check that can pass or fail.
3. Match one playbook below and copy its steps into a checklist before editing code. If a step is skipped, keep it in the list with `skip: <reason>`.

## Playbooks

### Bug fix

1. Reproduce the failure first and capture the failing test, log, or Roborazzi output.
2. Trace the root cause across `docs/feature-map.md` and run `blast-radius` before editing.
3. Apply the smallest fix that removes the root cause.
4. Re-run the exact failing reproduction and confirm it passes.
5. Run `verify-brink` and report both the before and after evidence.

### Feature or UI change

1. Check `docs/feature-map.md` and `android-layered-arch` to confirm layer boundaries and `testTag` names.
2. For contested designs or ambiguous UX, run `interrogate` before writing code.
3. For Liquid Glass or Compose screens, load `liquid-glass-hig` and `compose-runtime-review`.
4. Implement with `tdd` for repositories, parsers, playback state, and ViewModels.
5. Run `verify-brink` to capture Roborazzi PNGs or GIFs and run a fresh-context `visual-design-review` subagent.
6. Run `thermo-nuclear-code-quality-review` on the diff before finalizing.

### Refactor or cleanup

1. Run `blast-radius` to list every affected route, ViewModel, and test.
2. Delete obsolete code before adding replacements.
3. Keep files under the 1,000-line ceiling in `AGENTS.md`.
4. Run `verify-brink` static, unit, and snapshot gates.

### Investigation

1. Keep the repo clean and make no edits.
2. Spawn parallel read-only subagents when checking two or more independent subsystems.
3. Report exact file paths, line numbers, and observed behavior.

## Routing rules

- Subagent kickoff: tell every spawned subagent to read `AGENTS.md` and its assigned skill first.
- Parallelism: fan out independent research, test authoring, or review tracks in parallel. Keep edits to the same file in one agent.
- Verification: a green build alone is not proof. Always run `verify-brink`.
- Prose: apply `unslop` to all summaries, PR notes, and reports.
