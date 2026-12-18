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
