# Compencil 0.1.5 Developer Preview

Compencil 0.1.5 follows the 0.1.4 preview. It expands Compose-style graphics,
pointer-gesture, platform-service, text, accessibility, lazy-layout, and
runtime behavior, and improves the Web/GPU rendering caches.

## Highlights

- **Graphics and renderer**: added `CutCornerShape`,
  `ImageFilter.Offset`/`ImageFilter.Chain`, cacheable immutable `Shader`
  implementations, bounded `ShaderBrush` shape caching on SDL and Web paths,
  GPU SourceIn tinted layers, and a larger Web filtered-layer cache. Updated
  graphics/renderer API dumps and regression tests.
- **Gestures**: added `awaitEachGesture`/`forEachGesture`, `awaitFirstDown`,
  `waitForUpOrCancellation`, `awaitDragOrCancellation`, and
  `drag`/`horizontalDrag`/`verticalDrag` pointer helpers.
- **Platform services**: added `UriHandler`/`LocalUriHandler`,
  `HapticFeedback`/`LocalHapticFeedback`, and `LocalViewConfiguration` with
  safe defaults; Web hosts install a `window.open` URI handler and pointer input
  consumes the composition's view configuration.
- **Text and assets**: added selection handles/toolbar and double-tap word
  selection, lazy resource-backed fonts through `FontResources`, animated
  Lottie playback through `AnimatedImage`, and HarfBuzz bidi/UAX-14 layout
  improvements. Core hosts use a lazy default text engine so content-provided
  `LocalTextEngine` values avoid constructing the fallback engine.
- **Accessibility**: collection/error/max-text-length semantics, Web ARIA
  attributes, collection attributes, and Android JVM virtual-node
  accessibility actions and events.
- **Foundation/runtime**: nested scroll and pager options, sticky lazy headers,
  deferred scroll requests, pixel animations, snapshot collections,
  `SnapshotStateSet`, snapshot apply observers, restart scopes for unstable
  composables, display-list reuse, and portable compiler/runtime compatibility
  for `restartCallWithInputMatching`.
- **Performance**: path-flatten/filtered-layer caches on Web, direct matrix
  bounds, tint-cache reuse, SDL path-encoding allocation reductions, and
  localized OpenGL backdrop blur work. The 0.1.5 graphics changes keep the
  existing benchmark artifacts as historical baselines; a fresh full benchmark
  matrix is still a release gate.

## Artifacts

Core libraries and `cn.enaium.compencil:compencil-compiler` use `0.1.5`.
Utilities remain independently versioned (`navigationUtilities = 0.1.2`,
`koinUtilities = 0.1.0`, `coilUtilities = 0.1.0`, `pagingUtilities = 0.1.0`);
the Gradle plugin remains `0.1.1`.

## Known limitations

This is still a developer preview. Per-draw/layer `BlendMode` and full GPU
layer-filter parity, the resource/inline-text/gesture-surface gaps, desktop and
Android Native accessibility bridges, core Web image decoding, Lazy prefetch
scheduling, snapshot multi-writer stress, and hardware/soak qualification remain
open. See [`RELEASE_QUALIFICATION.md`](RELEASE_QUALIFICATION.md) for the current
gates.
