---
name: liquid-glass-hig
description: Implement iOS 26 Liquid Glass UI on Android using io.github.kyant0:backdrop with a continuous Settings Glassiness slider (0.0f..1.0f) and standard Apple mini-player + expandable Now Playing sheet.
---

# Liquid Glass HIG & Continuous Glassiness Rules

1. **Navigation & Transport Chrome Only**: Apply `LiquidGlassSurface` (`drawBackdrop`) exclusively to floating chrome (`LiquidBottomDock`, `LiquidMiniPlayer`, floating top-bar controls, sheets, popovers). Keep episode lists, show notes, transcripts, and settings rows on solid/tinted editorial surfaces.
2. **Continuous Glassiness (`0.0f..1.0f`)**: Every `LiquidGlassSurface` reads `LocalLiquidGlassLevel.current` via `LiquidGlassTokens.from(glassiness, isDark)` to interpolate blur radius (`0..18.dp`), refraction height (`0..18.dp`), refraction amount (`0..32.dp`), chromatic aberration (`>= 0.60f`), vibrancy (`>= 0.15f`), tint alpha, and specular rim width/intensity. Bypass `drawBackdrop` when `glassiness < 0.02f`.
3. **Never Stack Glass on Glass**: Floating controls share a single `LayerBackdrop` captured from the content layer beneath them.
4. **Standard Apple Player**: Use the Apple-style floating `LiquidMiniPlayer` above the floating tab dock, morphing via `SharedTransitionLayout` into the full-screen `NowPlayingSheet`. Do not use Brink's custom bottom player.
5. **Graceful API < 33 Fallback**: Below Android 13 (API 33), interpolate translucent surface alpha (clamped high enough for contrast) and specular rim highlight without invoking AGSL `drawBackdrop`.
6. **Transition & Shader Lifecycle Invariants**:
   - Never toggle `bypassBackdrop` (e.g., `bypassBackdrop = isTransitioning`) or swap a capsule/rounded shape to `RectangleShape` mid-transition during `SharedTransitionLayout` morphs — keep modifier node topology and shape type constant across the morph to avoid shader teardown, frame drops, and corner pops.
   - Keep the glass surface at its fixed lookahead size and scale it on the GPU via `scaleLookaheadSurfaceToFillBounds` (or `graphicsLayer` transforms) instead of re-measuring and reallocating shader buffers on every morph frame.
   - Never double-blur a `LayerBackdrop` (do not stack `Modifier.blur` on top of content or chrome already blurred by `drawBackdrop`).
   - Gate offscreen `layerBackdrop` capture when the backdrop is completely occluded (e.g., an expanded full-screen sheet covering the underlying content) or when `glassiness < 0.02f` / API < 33.
   - Keep gesture/drag offsets (`offset { ... }` / `translationY`) **before** `sharedBounds` in the modifier chain so interactive dismissal and shared-element handoffs track cleanly without clipping artifacts.
