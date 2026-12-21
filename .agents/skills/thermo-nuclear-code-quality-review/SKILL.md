---
name: thermo-nuclear-code-quality-review
description: Run an extremely strict maintainability review for abstraction quality, giant files, and spaghetti-condition growth. Use for a thermo-nuclear code quality review, thermonuclear review, deep code quality audit, or especially harsh maintainability review.
---

# Thermo-Nuclear Code Quality Review

Use this skill for an unusually strict review focused on implementation quality, maintainability, abstraction quality, and codebase health. Above all, push to be ambitious about code structure. Do not merely identify local cleanup opportunities.

**In this repository, this review is MANDATORY after every commit and before/during every Pull Request.**

## Core Prompt

Perform a deep code quality audit of the current branch's changes. Rethink how to structure and implement the changes to meaningfully improve code quality without impacting behavior. Work to improve abstractions, modularity, reduce spaghetti code, and improve succinctness and legibility. Be ambitious—if there is a clear path to improving the implementation that involves restructuring some of the codebase, go for it. Be extremely thorough and rigorous. Measure twice, cut once.

## Explicit Review Rules

1. **Be ambitious about structural simplification.**
   - Do not stop at "this could be a bit cleaner."
   - Look for opportunities to reframe the change so whole branches, helpers, modes, conditionals, or layers disappear entirely.
   - Prefer the solution that makes the code feel inevitable in hindsight. Look for the "code judo" move that uses the existing architecture more effectively.
   - If you see a path to delete complexity rather than rearrange it, push hard for that path.

2. **Enforce the 1,000-line file ceiling.**
   - Do not let a PR push a file from under 1,000 lines to over 1,000 lines without a very strong reason.
   - Treat this as a strong code-quality smell by default. Prefer extracting helpers, subcomponents, modules, or local abstractions instead of letting a file sprawl past 1,000 lines.
   - Only waive this if there is a compelling structural reason and the resulting file is still clearly organized.

3. **Zero tolerance for random spaghetti growth.**
   - Be highly suspicious of new ad-hoc conditionals, scattered special cases, or one-off branches inserted into unrelated flows.
   - Treat "weird if statements in random places" as a design problem, not a stylistic nit.
   - Push logic into a dedicated abstraction, helper, state machine, policy object, or separate module instead of tangling an existing path.

4. **Bias toward cleaning the design, not just accepting working code.**
   - If behavior can stay the same while structure becomes meaningfully cleaner, push for the cleaner version.
   - Do not rubber-stamp "it works" implementations that leave the codebase messier.
   - Strongly prefer simplifications that remove moving pieces altogether over refactors that merely spread the same complexity around.

5. **Compose Runtime & Transition Smell (pair with `compose-runtime-review` and `liquid-glass-hig`).**
   - Structural cleanliness is not enough if Compose UI churns composition, layout, or GPU shaders every frame.
   - Audit every UI change against `compose-runtime-review` and `liquid-glass-hig` Rule 6: reject composition-phase reads of animation/scroll/drag state, `BoxWithConstraints` inside reusable components/list rows/full-screen `LazyColumn` wrappers, `>= 3` `animate*AsState` fan-outs on one trigger, mid-transition `bypassBackdrop`/shape swaps, double-blurs on `LayerBackdrop`, `CompositingStrategy.Offscreen` on scrolling lists, uncached HTML parsing in rows, eagerly composed closed `DropdownMenu`s in rows, and main-thread `combine`/sort/filter pipelines missing `.flowOn(Dispatchers.Default)`.

## What to Flag Aggressively

- Complicated implementations where a cleaner reframing deletes whole categories of complexity.
- Refactors that move code around without reducing the number of concepts a reader must hold in their head.
- Module boundary violations (e.g., UI importing Ktor DTOs, Room entities, or Media3 internals directly).
- Composable functions mixing business logic, state mutations, and complex rendering in one giant block.
- Compose runtime and Liquid Glass transition smells caught by `compose-runtime-review` or `liquid-glass-hig` (deferred-read violations, `BoxWithConstraints` bloat, animation fan-out, shader/modifier node thrash during `SharedTransitionLayout` morphs, double-blur, offscreen FBO on `LazyColumn`).

## Review Tone

Be direct, serious, and demanding about quality. Do not be rude, but do not soften major maintainability issues into mild suggestions. If the code is making the codebase messier, say so clearly. If the implementation missed an opportunity for a dramatic simplification, say that clearly too.
