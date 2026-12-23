# Compencil 0.1.5 Developer Preview

Compencil 0.1.5 follows the 0.1.4 preview. It expands Compose-style graphics,
pointer-gesture, platform-service, text, accessibility, lazy-layout, and
runtime behavior, and improves the Web/GPU rendering caches.

## Highlights

- **Graphics and renderer**: added `CutCornerShape`,
  `ImageFilter.Offset`/`ImageFilter.Chain`, cacheable immutable `Shader`
  implementations, bounded `ShaderBrush` shape caching on SDL and Web paths,
  GPU SourceIn tinted layers, and a larger Web filtered-layer cache. Added
  `ImageBitmap.seal()`/`isSealed` so immutable bitmaps can share uploaded atlas
  snapshots without per-frame pixel comparison. Updated graphics/renderer API
  dumps and regression tests.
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
- **Performance and benchmarks**: added the multi-scenario Compencil vs GPUI
  0.3.0 suite covering `layout`, `effects`, `text`, `shapes`, and `lazy`. On
  Apple M5, Compencil front-end medians were 0.61x, 0.47x, 0.82x, 0.26x, and
  0.64x of GPUI scene-build time respectively; SDL_GPU draw is reported
  separately in `benchmarks/apple-m5-scenarios.json` because the GPUI manual
  draw path does not present. GPU text now renders from cached per-glyph masks,
  HarfBuzz adds ASCII shaping/coverage/metrics/glyph-cache fast paths with
  bounded caches, and atlases upload incrementally. GPU layers and blur passes
  share one command buffer, parameter tables are pooled, and frame-state
  containers allocate lazily. UI layout benefits from removing per-node
  density/dependency tracking, inline `Box`/`Row`/`Column` composition with a
  scoped opt-out for `NavDisplay`, cached modifier flags/layout policies/shape
  outlines, and cheaper composition-local and modifier-chain lookups.
  Android gallery hot paths batch rounded/border GPU primitives, fast-encode
  text glyph runs, build analytic diagonal-line masks, normalize/cache drawn
  line paths, and cache lazy-grid measurement work; Fluent gallery thumbnails
  are pre-rendered off the UI thread and published on the frame clock.
- **Fixes**: invalidated recomposition scopes now run in creation order so a
  parent updates captured lambda parameters before a child recomposes. This
  keeps Material value-based and state-based text field carets at the end (or
  any mid-string position) across input, IME composition, and recomposition.
  State-based Material and UI text fields synchronize selection, composition,
  and mid-string edits; `TimeInput` preserves two-digit minute drafts.
  `SwipeToDismissBox` resets its settled state after dismissal or a cancelled
  drag, remembered dismiss callbacks no longer reset the state, and pre-placement
  `bringIntoView` requests are deferred until placement. Additional 0.1.5
  review fixes cover HarfBuzz ellipsis reshaping, `Tint(SrcIn)` alpha parity,
  Pager main-axis `contentPadding`, value-based Web filtered/path cache keys,
  Android touch decoding/dispatch, GPU renderer preservation across Android
  background/foreground surface recreation, and offscreen `readPixels` replay
  after direct window rendering. `NavDisplay` keeps its own recomposition scope
  while inline layout primitives are enabled by default.

## Artifacts

Core libraries and `cn.enaium.compencil:compencil-compiler` use `0.1.5`.
Utilities remain independently versioned (`navigationUtilities = 0.1.2`,
`koinUtilities = 0.1.0`, `coilUtilities = 0.1.1`,
`pagingUtilities = 0.1.0`); the Gradle plugin remains `0.1.1`. Coil's patch
bump refreshes its compiled API surface against the 0.1.5 core. Koin and
Paging have no library source changes since 0.1.0.

## Known limitations

This is still a developer preview. Per-draw/layer `BlendMode` and full GPU
layer-filter parity, the resource/inline-text/gesture-surface gaps, desktop and
Android Native accessibility bridges, core Web image decoding, Lazy prefetch
scheduling, snapshot multi-writer stress, and hardware/soak qualification remain
open. The multi-scenario benchmark compares front-end scene construction and
reports Compencil SDL_GPU submission separately; GPUI present/rasterization,
vsync, and GPU completion remain outside the timing contract. See
[`RELEASE_QUALIFICATION.md`](RELEASE_QUALIFICATION.md) for the current gates.
