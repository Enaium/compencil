# Compencil 0.1.2 Developer Preview

Compencil 0.1.2 is a developer-preview release that follows 0.1.1. It focuses on
text rendering quality, a dedicated typography showcase, animation/lifecycle
correctness, and sample platform coverage.

## Highlights

- Added the cross-platform `samples:text` typography showcase covering font
  sizes, weights, styles, colors, alignment, wrapping, scripts, emoji, and the
  full Material 3 type scale.
- Replaced point-sampled path rasterization with scanline coverage in the
  software renderer, improving small text edges and thin glyph stems.
- Fixed HarfBuzz synthetic weight, italic, and variation handling on desktop
  text outlines and invalidated cached outlines when style state changes.
- Fixed mixed-text color emoji advances by configuring the color face for the
  active text size.
- Expanded HarfBuzz text masks to include descenders that extend below tight
  explicit line heights, preventing clipped large typography.
- Fixed `AnimatedContent` transition specifications and
  `MutableTransitionState` idle state updates.
- Fixed reentrant lifecycle state transitions, stateful Material `Slider`
  customization and observability, `DialogProperties` dismissal switches, and
  saved-state value validation.
- Added release CI coverage for `samples:text`, and made the tiny/text iOS
  projects build Debug/Release device and universal simulator frameworks.

## Artifacts

Core libraries and `cn.enaium.compencil:compencil-compiler` use the `0.1.2`
version. Utility artifacts remain independently versioned:

- Navigation: `navigationUtilities = 0.1.0`
- Koin: `koinUtilities = 0.1.0`
- Coil: `coilUtilities = 0.1.0`
- Paging: `pagingUtilities = 0.1.0`

The Gradle plugin remains independently versioned at
`compencilGradlePlugin = 0.1.1`; its compiler artifact follows the core
`compencil` version.

## Known limitations

This remains a developer preview, not a production-ready Compose replacement.
The snapshot concurrency, Compose API coverage, lazy prefetch, vector-clipping
fallback, text shaping, platform hardware coverage, and long-soak limitations
recorded in [`RELEASE_QUALIFICATION.md`](RELEASE_QUALIFICATION.md) still apply.
