---
name: interrogate
description: "Use for \"interrogate\", \"adversarial review\", \"multi-model review\", \"challenge this\", \"stress test this code\", \"find blind spots\", or \"tear this apart\". Adversaries try to break a change or design, and only findings proven by a run survive."
disable-model-invocation: true
---

# Interrogate

Adversaries try to break a change or a design. Runtime findings survive only when a run proves them, and static Compose rendering/AGSL/transition invariant violations are reported separately with exact code citations. Report the findings. Do not apply fixes.

## Frame

The scope is what the user names. Otherwise it is the branch diff from its merge base with the base branch, through the working tree. Restate the intent clearly in your own words from the user's message, the commits, and the PR description. Ask the user when the intent is unclear.

## Fan out

Check `.agents/pstack-models.md` (`interrogate reviewers`) if present; otherwise use the inherited model. Spawn independent adversary subagents on the same scope and uncommitted changes. Give each adversary the scope, the restated intent, and this brief:

> Break this change. Prove each runtime finding with a run against the real code, such as a repro script or command output that shows the wrong behavior. For a design or plan, run a prototype or probe the current tree. Report each runtime finding with a title, the exact command, the output it printed, and the output the intent requires. Leave out unverified guesses, style nits, naming, and hypotheticals that require a future change to matter.
>
> **Static Compose / AGSL / Transition Invariant Exception:** Do **not** silently drop static violations of Compose rendering, AGSL `drawBackdrop` shader lifecycle, or `SharedTransitionLayout` transition invariants (see `compose-runtime-review` and `liquid-glass-hig` — e.g., mid-transition `bypassBackdrop` or `RectangleShape` swaps, double-blur on `LayerBackdrop`, `CompositingStrategy.Offscreen` on scrolling lists, composition-phase animation/gesture reads, or `BoxWithConstraints` inside list rows) even when no on-device GPU test harness exists. Report those explicitly under **Static Invariant Findings** with exact `file:line` citations and why they violate the invariant. No findings is a valid result.

## Verify

Verify each runtime finding by rerunning its command directly. Keep a runtime finding when the output reproduces the failure and the failure breaks the intent. Verify each static Compose/AGSL/transition invariant finding by reading the cited `file:line` and confirming the violation directly in the code. Drop anything that fails verification, and merge findings that share a root cause.

Adversaries find different failures, so the verdict keeps every verified finding across all adversaries, not a single adversary's list.

## Output

- **Intent**: the restatement.
- **Verified Runtime Findings**: for each verified runtime finding, the command, its output, how it breaks the intent, and the adversaries that found it. Say "no verified runtime findings" when none survive.
- **Static Invariant Findings (Compose / AGSL / Transitions)**: for each confirmed static rendering/shader/transition invariant violation that cannot be run without an on-device GPU harness, cite `file:line`, the violated rule (`compose-runtime-review` or `liquid-glass-hig`), and its concrete runtime impact. Never silently drop these.
- **Dropped**: for each adversary, the count of dropped findings and why.
