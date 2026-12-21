---
name: compose-runtime-review
description: Review Jetpack Compose code for runtime performance, deferred state reads, layout/measure thrash, animation fan-out, modifier node stability during transitions, blur/compositing budgets, and main-thread hygiene. Use when writing, modifying, or auditing Compose UI, animations, or ViewModel UI flows.
---

# Compose Runtime & Animation Review

Audit Compose UI, animations, and state pipelines for frame-time regressions, unnecessary recompositions, layout/measure thrash, and GPU overdraw before shipping.

## 1. Deferred State Reads (Composition vs Layout/Draw Phases)

- **Ban composition-phase animation & gesture reads** when the value only drives transforms, alpha, scale, translation, clipping, or drawing:
  - Flag `val x by animateFloatAsState(...)`, `animatable.value`, `LazyListState` scroll offsets, `PagerState` offsets, or drag floats read directly inside a `@Composable` body to feed modifiers or styling.
  - Pass state lambdas (`() -> Float`) or `State<T>` down and read `.value` inside `Modifier.graphicsLayer { ... }`, `Modifier.layout { ... }`, `Modifier.offset { IntOffset(...) }`, or `Modifier.drawBehind { ... }` / `Modifier.drawWithContent { ... }`.
- **Ban Dp-overload `Modifier.offset(x = ..., y = ...)` for animated or gesture values**:
  - Always use the lambda overload `Modifier.offset { IntOffset(xPx, yPx) }` so position updates skip composition and layout relayout.

## 2. No `BoxWithConstraints` Bloat

- **Ban `BoxWithConstraints`** inside reusable components, `LazyColumn`/`LazyRow` rows, animated containers, or full-screen `LazyColumn` wrappers — subcomposition breaks slot reuse and doubles measure work on every size/state invalidation.
- **Preferred replacements**:
  - Viewport / adaptive breakpoints: `LocalWindowInfo.current.containerSize` with `LocalDensity.current`.
  - Relative child sizing: `Modifier.layout { ... }` or `Modifier.onSizeChanged { ... }` (writing to deferred state read in layout/draw).
  - Size-dependent brushes, gradients, or paths: `Modifier.drawWithCache { ... }`.

## 3. Animation Fan-Out Budget

- **Hard ceiling of `< 3` independent `animate*AsState` calls per trigger**:
  - Flag `>= 3` `animate*AsState` calls driven by the same boolean, enum, or gesture state.
  - Consolidate into a single `Animatable` (interpolating multiple visual properties inside one `graphicsLayer {}` or `drawBehind {}` block) or a single `updateTransition` so animations stay phase-locked and avoid redundant coroutine/state allocations.

## 4. Modifier Node Stability During Transitions

- **Never mutate modifier topology mid-transition**:
  - Never toggle `bypassBackdrop = isTransitioning`, swap `RoundedCornerShape(...)` to `RectangleShape`, or conditionally attach/detach `.layerBackdrop(...)` while `SharedTransitionLayout`, `AnimatedContent`, or sheet morphs are active.
  - Keep the modifier chain structurally identical across idle and transitioning states; animate continuous GPU parameters (alpha, radius, scale, blur) instead. See `liquid-glass-hig` Rule 6.

## 5. Transform & Clipping Modifier Order

- **Drag/gesture transforms before `sharedBounds`**:
  - Apply interactive `offset { ... }` / `translationY` **before** `sharedBounds(...)` so shared-element geometry matches the visual surface without jitter or clipping mismatches.
- **Clip before clickable**:
  - Always place `.clip(shape)` **before** `.clickable(...)` so ripple and touch bounds conform to the rounded shape.
- **Prefer `Surface(onClick = ...)` over `Surface(...) + Modifier.clickable`**:
  - Use the clickable `Surface` overload so shape clipping, semantics, and ripple are ordered consistently without extra wrapper modifiers.

## 6. Single-Pass Blur & Compositing Budget

- **No double-blur**:
  - Never stack `Modifier.blur(...)` on top of a `LayerBackdrop` or content already blurred by `drawBackdrop`. Keep blurring to a single pass.
- **No `CompositingStrategy.Offscreen` on scrolling lists**:
  - Never apply `CompositingStrategy.Offscreen` to `LazyColumn`, `LazyRow`, or full-screen containers (it forces a full-viewport offscreen FBO allocation every scroll frame). Restrict `CompositingStrategy.Offscreen` to small, bounded leaf visuals that strictly require `BlendMode` masking.

## 7. Main-Thread Hygiene

- **Offload multi-table `combine`, sorting, and filtering**:
  - Apply `.flowOn(Dispatchers.Default)` on ViewModel/repository `combine` pipelines that join multiple streams, sort, filter, or rank results before emitting `UiState`.
- **Cache HTML stripping & text formatting**:
  - Never run `HtmlCompat.fromHtml` or regex stripping inline during recomposition of list rows. Precompute on `Dispatchers.Default` in the data/ViewModel layer or cache with `remember(rawHtml)`.
- **No eagerly composed closed `DropdownMenu` in list rows**:
  - Gate `DropdownMenu` / `LiquidGlassDropdownMenu` composition behind `if (menuExpanded)` so unopened rows do not allocate popup and menu subtrees during scroll.

## 8. Stability & Compiler Metrics

- Keep immutable domain types declared in `config/compose/stability.conf` (`com.brink.podcast.model.*`, `java.time.*`). Never add mutable types to `stability.conf`.
- Generate Compose compiler stability reports on demand when auditing skippability:
  ```bash
  ./gradlew :app:assembleDebug -PcomposeCompilerReports=true --no-daemon
  ```
  Inspect outputs in `app/build/compose_compiler/`.
