# Compencil Release Qualification

## 0.1.7 Developer Preview Status

**Status:** CONDITIONAL PASS for a developer-preview (`0.1.7`) release.
**Not approved:** production-ready / Compose-parity claim.
**Date:** 2026-12-31.
**Reference target:** Jetpack Compose public behavior where the API exists;
Compose is a behavioral reference, not an ABI source.
Current core/compiler version: `0.1.7`; utilities remain at
`navigationUtilities = 0.1.3`, `koinUtilities = 0.1.1`,
`coilUtilities = 0.1.2`, and `pagingUtilities = 0.1.1`.

This addendum records the benchmark, overlay animation, SDL GPU startup and
rendering, and cross-platform verification work since 0.1.6. The 0.1.6, 0.1.5,
and 0.1.1 addenda remain historical evidence.

### 0.1.7 verification evidence

- Material 3 and Fluent 2 benchmark suites: `benchmarks:material3-benchmark` and
  `benchmarks:fluent-benchmark` compile for JVM, macOS/Linux/Windows desktop
  native, and Android. Both cover nine pages, `SC-001`–`SC-013`, `L0`–`L4`
  workloads, deterministic auto-scroll, JSON reports, CLI gates, JVM/native
  tests, and real Android SDL device instrumentation. JVM and native benchmark
  tests and Android device-test compilation passed. On a physical 120 Hz
  Android 16 device, both suites passed with `SC-001` near 119–120 fps and
  `SC-013` near 118–119 fps on Vulkan. Cross-compiled release executables
  passed all 13 scenarios on Windows x64 (native) and native Arch Linux x64;
  native Linux `SC-013` measured 9133.2/9211.1 fps (Material/Fluent) with p95
  0.25/0.22 ms, and Windows x64 measured 5985.5/6435.2 fps with p95
  0.27/0.24 ms. See `benchmarks/README.md` and `PLATFORM_MATRIX.md`.
- Overlay animation and APIs: popup scrims accept
  `PopupProperties.scrimAlphaState`; state-backed anchors are available through
  `rememberPopupPositionProvider(State<Rect>)` and Material
  `DropdownMenu(anchor: State<Rect>)`; popup portal entries use stable saveable
  keys. Material popup/dialog/menu/button state layers and Fluent 2 overlay and
  control animations read `State` in the draw phase. API dumps
  `ui/api/jvm/ui.api` and `material3/api/jvm/material3.api` were updated;
  `UiLayoutTest`, `TooltipTest`, Material/Fluent JVM tests, and the benchmark
  overlay stress scenario cover the changes.
- SDL GPU startup and rendering: the generic and layer SDL_GPU pipelines are
  compiled lazily on first use, small icon paths rasterize on first sighting,
  nested capsule clips containing circular clips stay on the fast path, and
  uniform-scale transforms use specialized rounded-clip, rounded-rect,
  text/image-mask, border, and glyph paths. Debug sample startup to first SDL
  frame on the Android 16 test device improved from roughly 3.0–3.4 s to
  1.7–2.2 s. `:platform-sdl:jvmTest`, Android compile checks, and native
  `_release` benchmark runs passed; native Linux window-frames readback matched
  the checkerboard on Vulkan, OpenGL 4.6, and Software, including both NVIDIA
  RTX 4060 and Mesa radeon Vulkan ICDs.
- Components, runtime, and compiler: Material `FilterChip`, outlined text field
  border path, progress indicators, and `TooltipBox` hover/long-press behavior
  were updated; Fluent 2 draw-phase animation reads reduce recomposition;
   Android text line-height centering and Android Auto renderer ordering
   (`Vulkan`, `OpenGL ES`, `Software`) were updated. Non-separable per-draw
   blend modes (`Overlay`, `Darken`, `Lighten`, `ColorDodge`, `ColorBurn`,
   `HardLight`, `SoftLight`, `Difference`, `Exclusion`, `Hue`, `Saturation`,
   `Color`, `Luminosity`) run through isolated source layers and a GPU blend
   shader on SDL GPU (Vulkan/Metal), OpenGL/GLES, WebGL2, and WebGPU; parity
   against `compositeBlend`/`SoftwareRenderer` passed for all 13 modes in
   `deviceRendererProbe`, the Web GPU browser tests (WebGL2 and WebGPU), and
   overlapping/layer cases. `LocalInlineLayoutContent`
  defaults to scoped content, `onPlaced` dispatch skips callback-free subtrees
  and caches coordinates, and draw culling avoids clipped backgrounds, shadows,
  borders, text, and bounded images. Compiler stability inference adds
  `Insets`/`InsetsPx`, lazy/scroll states, grid/flow placement types, and
  alignment/content-scale types. The corresponding `ui`, `foundation`,
  `material3`, `fluent2`, `animation`, `runtime`, and benchmark tests passed;
  `PLATFORM_MATRIX.md` records 785 passing checks across 16 native test modules
  on native Linux x64.
- Release verification: `./gradlew jvmTest :compiler-contract:test apiCheck`
  passed for the 0.1.7 tree; non-published benchmark modules are excluded from
  API validation through the root `apiValidation` ignore list.
- Release automation: GitHub Actions `Test` run
  [52966314399](https://github.com/Enaium/compencil/actions/runs/52966314399)
  passed both `Verify JVM, compiler, Android, and browser` and
  `Sign and publish to Maven Local` on `3524804a00`. Manual `Publish` run
  [52973734405](https://github.com/Enaium/compencil/actions/runs/52973734405)
  uploaded and automatically released the core bundle (deployment
  `036572a8-f002-4c64-8d8e-b4b80418ef19`) and `compencil-compiler` bundle
  (deployment `a3e2e7cf-24d2-4bfa-8664-dc8cb29e7396`) through the Sonatype
  Central Portal. Core and compiler artifacts are `0.1.7`; utility versions remain
  unchanged from 0.1.6.

### 0.1.7 remaining gates

- Verify Maven Central synchronization of all 18 core coordinates,
  `compencil-compiler`, signatures, and separate consumer resolution after
  Central Portal propagation.
- Complete hardware input-interaction validation on Windows and Linux; exercise
  iOS-device, tvOS, and watchOS hardware runtime paths. Linux x64 and Windows x64
  now have native window/GPU benchmark evidence in `PLATFORM_MATRIX.md`.
- Bundle and hardware-validate complete Linux AT-SPI and Windows UIA adapters
  over the new native desktop snapshot/action bridge, and verify Android Native
  TalkBack interaction on a device (JVM desktop now exposes the JDK Java
  Accessibility tree with tests).
- Extend the bounded 5,000-square soak with driver-specific GPU VRAM measurement
  and long-duration hardware qualification. The headless and real-window GPU
  soaks (`:benchmarks:compencil:soak`, `:benchmarks:compencil:soakWindow`) now
  report heap/direct/resident memory, GC counts/time, frame and paint
  median/p95/p99/max, and renderer recovery counts; multi-writer snapshot stress
  runs through `:benchmarks:compencil:snapshotStress`. Keep the
  Software/OpenGL fractional-scale fallback caveats current.
- Continue Material 3/Fluent 2 parameter and pixel conformance work, including
  hardware fractional-scale Wayland OpenGL measurements and Vulkan/D3D11
  external-texture import. Non-separable blend shaders, multi-stop/grain and Web
  gradient ProgressiveBlur, GPU layers up to 32px sigma on
  SDL/OpenGL/WebGL2/WebGPU, Metal native readback, Web DOM media upload, and
  OpenGL/SDL_GPU YUV/HDR shader conversion are implemented and tested.

## 0.1.6 Developer Preview Status

**Status:** CONDITIONAL PASS for a developer-preview (`0.1.6`) release.
**Not approved:** production-ready / Compose-parity claim.
**Date:** 2026-12-26 (current tree update and release publication: 2026-12-29).
**Reference target:** Jetpack Compose public behavior where the API exists;
Compose is a behavioral reference, not an ABI source.
Historical core/compiler version: `0.1.6`; utilities: `navigationUtilities = 0.1.3`,
`koinUtilities = 0.1.1`, `coilUtilities = 0.1.2`, `pagingUtilities = 0.1.1`.

This addendum records the post-0.1.5 stabilization work. The 0.1.5 addendum and
the 0.1.1 qualification record below are retained as historical evidence.

### 0.1.6 verification evidence

- Accessibility: SDL Wasm DOM accessibility projection and actions pass in
  ChromeHeadless (`:platform-sdl:wasmJsBrowserTest`); Web DOM tests and browser
  `popstate` back dispatch pass (`:platform-web:wasmJsBrowserTest`). Android
  Native now publishes an atomic semantics snapshot while accessibility is
  enabled, and `CompencilNativeActivity` feeds the virtual-node overlay and
  routes actions back through JNI. The snapshot codec has a JVM round-trip and
  malformed-input test (`AccessibilitySnapshotTest`); all eight Android Native
  samples export the JNI entries. JVM desktop, Linux, and Windows native
  accessibility systems remain in-process and are tracked as a remaining gap.
- Text/IME/localization: SDL Wasm composition events pass
  `WasmPreeditBrowserTest`; `ResourcesTest` covers exact-language, fallback,
  missing-key and locale-selection behavior; Android Native/JVM text engines
  retain CJK, weight, italic, fallback, bidi, line-breaking and emoji coverage.
- Rendering/performance: `DisplayList.requiresSoftwareBlend()` and the explicit
  software reference are covered by `DeviceFrameFastPathTest` and
  `WebLayerClipBrowserTest`; `:benchmarks:compencil:performanceGate` passed with
  `median=0.110 ms`, `p95=0.365 ms` against 16 ms/32 ms budgets.
- Runtime/compiler: `SnapshotThreadTest` exercises concurrent snapshot writers
  and verifies applied-count/version consistency; `CompilerParityTest` verifies
  top-level scalar `Unit` composables restart on input change and skip unchanged
  input.
- Back/platform: Android Native predictive back phases and browser history back
  are covered by the JNI forwarders, `CompencilNativeActivity`, `WebHostBrowserTest`,
  and `:platform-sdl:compileKotlinAndroidNativeArm64`/`compileAndroidMain`.
  The performance gate also runs in `.github/workflows/test.yml`'s `verify`
  job.
- Components: `FlowTest` covers `FlowRow.itemVerticalAlignment` and
  `FlowColumn.itemHorizontalAlignment`; `MaterialContainerGestureTest` covers
  `PullToRefreshBox` state, distanceFraction, custom indicator and content
  alignment. The versioned matrix is in `docs/COMPATIBILITY.md`.
- Koin: `koinUtilities = 0.1.1` adds the complete ported Koin 4.2.2 API surface:
  Compose context wrappers/loaders/scopes/modules, ViewModel scope factory and
  `ScopeViewModel`, Navigation3 entry providers, lazy-module coroutines,
  declaration annotations, test/mock/verification helpers, and JUnit 4/5
  test rules/extensions. JVM tests cover loaders, module unload flags, scope
  closure, ViewModel scopes, Navigation3 entries, lazy startup, checkModules
  lifecycle, and verification; API dumps and cross-platform compilation cover
  the new modules.
- Paging: `pagingUtilities = 0.1.1` adds JVM/Android Executor transforms and
  legacy Paging 2 compatibility (`DataSource` subclasses, `PagedList`, `Config`,
  `Logger`, `asPagingSourceFactory`). JVM tests cover legacy page/item/positional
  sources, mapping, `PagedList` builders, Executor transforms, and separator
  overloads; API dumps and cross-platform compilation cover the added sources.
- Coil: `coilUtilities = 0.1.2` completes the ported Coil 3.7 API surface:
  `Extras`, full `Uri` parsing/building, `EventListener`, `Transformation`,
  `DecodeUtils`, `BlackholeDecoder`, request/coroutine contexts, network/core
  and Cache-Control APIs, `SubcomposeAsyncImage`, `AsyncImagePainter` state,
  size resolvers, and model-equality/preview handlers. Compencil keeps
  `ByteArray` image/network bodies and `String` disk paths; API dumps, JVM
  tests, and cross-platform compilation cover the published modules.
- Foundation and offscreen rendering: foundation `Image` options and resource
  helpers, `ImageBitmap`/`Painter` `Icon` overloads, `isSystemInDarkTheme`,
  and `checkScrollableContainerConstraints` are covered by
  `FoundationImageAndHelpersTest` and `FoundationComponentsTest`. The external
  frame pipeline is covered by `OffscreenFramePoolTest`, `ExternalSurfaceTest`,
  `ExternalSurfaceThreadingTest`, `ExternalFrameDeviceTest`, and
  `:benchmarks:compencil:offscreen` (including a real OpenGL FBO/texture readback
  and fence path); CPU fallback refresh is covered by `SdlDisplayListRendererTest`
  and the software renderer image tests.
- Benchmarks and browser hosts: `benchmarks:compencil` shares simulation,
  scenarios, offscreen, and bouncing-squares code from `commonMain` across JVM,
  desktop native, JS, and WasmJS targets. `:benchmarks:compencil:jsBrowserTest`
  and `:benchmarks:compencil:wasmJsBrowserTest` pass, and WebGL2 browser
  verification in ChromeHeadless passes after fixing the reserved GLSL `sample`
  identifier. Browser bouncing-squares runs with viewport-aware sizing and
  host cleanup; WebGPU browser benchmark coverage remains unavailable in
  headless Chrome because `navigator.gpu` is absent.
- Documentation: README, AGENTS, PLATFORM_MATRIX, DECISIONS, the English/Chinese
  guides, release notes, compatibility matrix and benchmark guide were updated
  for this revision.
- Release publication: local signed `publishToMavenCentral` runs on
  `a96cadbc49` automatically released the core bundle (deployment
  `9df78eff-b03d-4a12-b595-e30fced41318`), the standalone compiler bundle
  (deployment `4cc94671-c113-4f12-bac5-59bac7bdd0a7`), and the combined utility
  bundle (deployment `533d1489-36c6-45ca-b8f9-266a7e8c50d2`) through the
  Sonatype Central Portal. All 18 core publication coordinates (including
  `compencil-bom`), `compencil-compiler`, and all 18 utility modules at
  Navigation `0.1.3`, Koin `0.1.1`, Coil `0.1.2`, and Paging `0.1.1` were
  verified as HTTP 200 on `repo1.maven.org`, with sample `.pom.asc`/`.module.asc`
  signatures; `runtime` and `compencil-compiler` metadata report
  `<release>0.1.6</release>`.

### 0.1.6 remaining gates

- Native accessibility systems for JVM desktop (Cocoa/Windows/Linux), Linux
  AT-SPI, and Windows UIA remain unimplemented; Android Native TalkBack device
  interaction is not yet exercised. SDL3 provides no cross-platform
  accessibility API, so these require platform bridges and hardware validation.
- Android Native samples need device runtime verification of the new
  accessibility JNI entries; Windows/Linux/iOS-device/tvOS/watchOS hardware
  runtime evidence remains open.
- Long-soak GC/GPU-memory qualification and signed Central publication from a
  separate consuming build remain production gates.
- Exact Material 3/Fluent 2 parameter and pixel conformance is tracked in
  `docs/COMPATIBILITY.md`; the bundled `Icons` set lives in foundation.
- Offscreen external frames use OpenGL texture/FBO slots with per-slot fences;
  Vulkan/Metal/D3D11 handles are descriptors for future backend import,
  YUV/HDR shader conversion is not implemented, and non-CPU handles are skipped
  by CPU-rasterization fallbacks.

## 0.1.5 Developer Preview Status

**Status:** CONDITIONAL PASS for a developer-preview (`0.1.5`) release.
**Not approved:** production-ready / Compose-parity claim.
**Date:** 2026-12-24.
**Reference target:** Jetpack Compose public behavior where the API exists;
Compose is a behavioral reference, not an ABI source.

This addendum records the cumulative 0.1.2–0.1.5 developer-preview state. The
0.1.1 qualification record below is retained as historical evidence and must
not be read as a complete 0.1.5 audit.

### 0.1.5 verification evidence

- Graphics/renderer block: `:graphics:jvmTest`, `:renderer:jvmTest`,
  `:platform-sdl:jvmTest`, and graphics/renderer `apiCheck` passed.
- Gesture/platform service block: full `:ui:jvmTest`, `:platform-sdl:jvmTest`,
  `:platform-web:wasmJsBrowserTest`, and UI/platform API checks passed.
- Web/SDL compile checks passed for JavaScript, WasmJS, JVM, and the touched
  native hosts; targeted tests cover CutCornerShape, ImageFilter offset/chain,
  ShaderBrush cache hits, gesture helpers, URI/haptic/view-configuration locals,
  Web accessibility attributes, Android accessibility, and Android backdrop GPU
  blur.
- Final verification after the recomposition-order fix: `./gradlew jvmTest
  apiCheck` passed, including the new `MaterialTextFieldCursorTest` coverage
  for value/state fields, IME compose/commit, and mid-string editing.
- Final 0.1.5 review verification: `./gradlew jvmTest apiCheck` passed after the
  HarfBuzz, Tint, Pager, state-text-field, TimeInput, SwipeToDismissBox,
  bring-into-view, Web cache, and GPU readback fixes. Targeted
  `:ui:jvmTest :material3:jvmTest :foundation:jvmTest :graphics:jvmTest
  :platform-sdl:jvmTest :thorvg:jvmTest` reran successfully, and Material
  JS/Wasm plus `platform-web` WasmJS compile checks passed.
- Android device evidence during 0.1.5: on a physical 120 Hz device
  (1220x2712), Material and Fluent JVM/Native gallery swipes measured ~8.35 ms
  median frame cadence; repeated background/foreground transitions restored the
  galleries with touch input working and kept the GPU renderer path after the
  Android surface-resume fix.
- Release automation: GitHub Actions `Test` run
  [51392847367](https://github.com/Enaium/compencil/actions/runs/51392847367)
  passed both `Verify JVM, compiler, Android, and browser` and
  `Sign and publish to Maven Local` on `3086cc7042`. The manual `Publish` run
  [51403942329](https://github.com/Enaium/compencil/actions/runs/51403942329)
  uploaded and automatically released the core bundle (deployment
  `e7e31f2c-3e5e-4258-85a6-b4a5136e1372`) and `compencil-compiler` bundle
  (deployment `86c13562-e25d-4f2c-986b-483ff8d2ea68`) through the Sonatype
  Central Portal. All 18 core publication coordinates (including
  `compencil-bom`) plus `compencil-compiler` at `0.1.5`, with sample
  `.module.asc`/`.pom.asc` signatures, were verified as HTTP 200 on
  `repo1.maven.org`; `runtime` metadata reports `<release>0.1.5</release>`.
- Multi-scenario benchmark: `python3 benchmarks/scenarios.py --output
  benchmarks/apple-m5-scenarios.json` passed on Apple M5 (Kotlin/Native 2.4.21,
  Metal, GPUI 0.3.0, 60 warmup / 180 samples). Compencil front-end / GPUI scene
  medians were layout 0.61x, effects 0.47x, text 0.82x, shapes 0.26x, and lazy
  0.64x. Compencil SDL_GPU draw is reported separately; GPUI manual draw does
  not call `present()`, so its GPU submission/rasterization is outside the
  comparison.
- Utility artifacts: Coil was bumped to `0.1.1` after its compiled API surface
  changed against the 0.1.5 core. Navigation was bumped to `0.1.3` for the
  Navigation3 1.2.2 parity port and per-entry lifecycle/ViewModel/SavedState
  work; Koin and Paging remained `0.1.0` through 0.1.5 and their library sources
  did not change after the initial utility release. Both were later bumped to
  `0.1.1` in the 0.1.6 addendum as their API ports were completed.
- Documentation: English and Chinese VitePress guides cover rich text/font
  resources, selection, animated images/vectors, shapes/shaders/filters,
  gesture helpers, platform services, keyboard shortcuts/clipboard, nested
  scroll, pager/sticky-header APIs, animation specs, and snapshot collections.

### 0.1.5 remaining gates and gaps

- Snapshot multi-writer stress/merge behavior is still not production-qualified.
- Per-draw and `graphicsLayer` `BlendMode` are not wired through DrawScope/GPU
  backends; SDL GPU layers support only equal-axis blur ≤2.5 px and
  `ColorFilter.Tint(SrcIn)` on the GPU path. `ColorMatrix`, large/anisotropic
  blur, `ProgressiveBlur`, and `ImageFilter.Offset/Chain` use isolated CPU
  layer fallbacks.
- Resource APIs (`stringResource`, `painterResource`, `LocalResources`),
  inline rich-text content, automatic link activation, `anchoredDraggable`,
  `dragAndDrop`, and scrollbar APIs remain outside this preview.
- Accessibility bridges exist for Android JVM, macOS, iOS/tvOS, and Web DOM;
  JVM desktop, Linux, Windows, Android Native, and SDL Wasm hosts do not yet
  expose native accessibility trees.
- Core Web hosts do not install a default `ImageDecoder`; applications must
  provide one. Lazy prefetch remains a bounded cache-window policy without a
  separate scheduler or nested-scroll prefetch strategy.
- Color-font painting and the extended Material/Fluent conformance matrix,
  long-soak/GPU memory qualification, and hardware coverage on all desktop and
  mobile targets remain open.

---

## 0.1.1 Release Qualification (historical)

**Status:** CONDITIONAL PASS for a developer-preview (`0.1.1`) release.
**Not approved:** production-ready / Compose-parity claim.

**Qualification base:** release-prep tree after `4496c08` (type-safe projects and
utilities layout) plus the 0.1.1 documentation and review fixes.
**Date:** 2026-12-15.
**Reference target:** Jetpack Compose public behavior where the API exists;
Compose is a behavioral reference, not an ABI source.

## Verdict

The release is a coherent end-to-end vertical slice: composition, retained UI
tree, layout, input, text, display lists, GPU and software renderers, Material 3
and Fluent 2 galleries, Android/iOS/web/desktop hosts, a working K2 compiler
contract, and independently versioned utility libraries. The 0.1.1 review fixed
correctness defects across runtime, layout, text, graphics, platform lifecycle,
and release publication. The remaining gaps are known architecture and
release-engineering work, not isolated regressions.

| Gate | Result | Reason |
| --- | --- | --- |
| A. Architecture & API | PASS | Public JVM API dumps are committed and checked; publications use com.vanniktech.maven.publish with staged signing and Central tasks. |
| B. Runtime | CONDITIONAL | Snapshots, read observers, composers and recomposer queues are thread-isolated; one driver per recomposer remains the contract. |
| C. UI & Layout | CONDITIONAL | Fixed layout/RTL defects; lazy containers use bounded prefetch and an explicit keyed node pool, but nested-scroll prefetch remains incomplete. |
| D. Graphics & Rendering | CONDITIONAL | Path clips and GraphicsLayer offscreen filters are display-list primitives; Vulkan/Metal validate GPU path-clip and blur shaders, with software fallback for other backends. |
| E. Platform & KMP | CONDITIONAL | JVM, Android, iOS simulator, web, and native targets compile; Windows/Linux runtime is not exercised on this machine. |
| F. Text & IME | CONDITIONAL | JVM and native desktop use cn.enaium.harfbuzz HarfBuzz shaping with desktop face fallback; Android JVM has an opt-in HarfBuzz engine and keeps AndroidTextEngine as its platform default; iOS uses platform shaping, while native ThorVG remains an explicit fallback. |
| G. Components & Design Systems | CONDITIONAL | Galleries cover the implemented surface; this is not an exhaustive Material/Fluent conformance suite. |
| H. Stability & Release | CONDITIONAL | API check, Vanniktech staging publication, signing hooks, and Central upload tasks exist. A local signed publication to Maven Local resolves a separate consumer; no signed Central upload or long-soak evidence yet. |

## Fixed Release Blockers

### Runtime and composition

1. `snapshotFlow` installed its write observer after emission, losing writes
   performed by `onEach`/collectors. The observer is now installed before the
   read and emission phases, with an explicit write set for same-cycle writes.
2. `derivedStateOf` cached committed values inside mutable snapshots. Snapshot
   reads now calculate transaction-local values without polluting the global
   cache.
3. Nested mutable snapshots did not read through their parent and applied
   directly to global state. Snapshot records now chain through parents; nested
   applies merge into the enclosing snapshot.
4. Provided `null` composition-local values fell back to the default. Presence
   is now detected by key, not by a null sentinel.
5. Snapshot observer dispatch could throw or skip observers when a callback
   closed another handle; dispatch is now mutation-safe. Mutable-snapshot read
   observers also fire for state reads.
6. `DisposableEffect` executed its effect during composition. Startup is now
   deferred until after the composition pass, while disposal remains immediate
   and key changes cancel stale starts.
7. Unkeyed UI reconciliation recreated a following sibling when a conditional
   node was inserted before it. Reconciliation retains mismatched nodes for
   later calls and reuses same-tag unkeyed siblings where possible.

### Layout, Lazy, and RTL

8. `Column` measured every unweighted child against the full height, allowing
   overflow past a fixed column. Children now receive only the remaining main
   axis space, matching `Row`.
9. `SizeElement` measured its child at the requested size before clamping to
   parent constraints, so drawing and hit bounds disagreed. The target is now
   clamped before measurement.
10. `LazyColumn(horizontalAlignment)` was ignored because every item wrapper
    filled the cross axis. Wrappers no longer force full width; the policy
    aligns narrow items inside the demanded cross size.
11. `Modifier.padding(start/end)` always used physical left/right. Logical
    padding now swaps under RTL and places content accordingly.
12. Horizontal scrolling always showed the LTR edge at offset zero and used
    the LTR drag direction. Placement, wheel input, and drag velocity now
    respect RTL.
13. Lazy horizontal lists and grids placed virtualized items from the physical
    left under RTL. Main-axis positions are now mirrored for all-fit and
    virtualized paths consistently.

### Graphics

14. Painters with no intrinsic size (color, brush, custom painters) produced an
    empty destination rectangle. They now fill their laid-out bounds, while
    intrinsic painters retain `ContentScale` behavior.
15. Draw-scope brushes were not translated with the node origin, and vector
    painters baked the target offset into their matrix. Gradient, radial, sweep,
    and background brushes now use the same local coordinate space as geometry.
16. The Material sample's rounded vector clip constructed only a top-left
    radius. It now uses a uniform 18 px corner radius.

### Platform

17. Idle windows did not request a frame after resize, expose, DPI, restore, or
    renderer-reset events. The SDL loop now invalidates the UI and requests
    renderer recovery frames before the `hasFrameWork` gate.
18. The SDL_GPU present path submitted a command buffer a second time after the
    first submission failed, when SDL had already taken ownership. Submission
    failure now closes only buffers that were never submitted.
19. The UI thread could dereference a renderer while the background render
    thread was recovering it. The active backend name is published through a
    volatile string instead.
20. Web pointer release outside the canvas was never delivered, leaving drags
    captured. Window-level `pointerup`/`pointercancel` handlers now dispatch the
    release.

CI also builds both Android galleries in the JVM job; previously CI only ran
JVM tests and compiled web/native sources.

### Post-review release work

21. `Snapshot.current`, active composer/locals, and the composition read
    observer are now thread-local. State commits are serialized, observer sets
    are copy-on-write, and recomposer queues/frame-clock awaiters are lock
    protected. Composition scopes subscribe to writes during their pass and
    re-run if a dependency is written before its new read set is published.
22. Added `PathMeasure` with contour length, position, tangent, segment
    extraction, and `nextContour`.
23. SDL_GPU now batches all consecutive specialized draws into one submission
    and grows reusable vertex buffers to the encoded size. The 5k-rectangle
    offscreen Metal case dropped from 0.978 ms to 0.471 ms median.
24. Added `com.vanniktech.maven.publish` staging, source/javadoc artifacts,
    optional in-memory signing, Central upload tasks, and a shared root staging
    repository. The standalone compiler plugin publishes `compencil-compiler`
    into the same repository. Release instructions live in `docs/RELEASING.md`.
25. Added committed binary API dumps for every library module and wired
    `apiCheck` into CI. Samples, benchmarks, and the compiler contract are
    intentionally excluded.
26. Expanded `BlendMode` from five values to the full Compose-style enum with
    Porter-Duff, separable and non-separable blending, and added ImageBitmap
    blur/color `ImageFilter` primitives.
27. Added `PathOperation` and `Path.op` for Difference, Intersect, Union, Xor
    and ReverseDifference. The implementation flattens curves and emits a
    NonZero trapezoid decomposition, preserving overlapping edges and holes.
28. Added `LazyVerticalStaggeredGrid` and `LazyHorizontalStaggeredGrid` with
    shortest-lane packing, adaptive or fixed lanes, a bounded prefetch window,
    keyed item state retention, fling/drag scrolling and viewport layout info.
    `BitmapPainter` now accepts an `ImageFilter` and caches the filtered bitmap.
29. Added arbitrary-path clipping to the display list. The SDL GPU/OpenGL
    fragment shader evaluates nested path clips with NonZero/EvenOdd rules;
    the software renderer and SDL/Web fallbacks use the same command.
30. Added `Modifier.graphicsLayer(alpha, filter)`: subtree commands are captured
    in an offscreen layer, filtered, alpha-composited and then drawn through the
    host renderer. SDL GPU replaces CPU blur with a GPU blur pipeline on
    Vulkan/Metal. A bounded `UiNodePool` recycles detached keyed lazy item nodes.
31. Added a shared `HarfBuzzTextEngine` backed by
    `cn.enaium.harfbuzz:harfbuzz-kmp:1.0.0-fixed.15.2.0` from Maven Central. It
    shapes through HarfBuzz, resolves a desktop face fallback chain, extracts
    glyph outlines through HarfBuzz's draw API, rasterizes the shared coverage
    mask and caches layouts. `loadDesktopTextEngine()` selects it on JVM and
    native desktops; Android keeps a platform default and exposes an opt-in
    loader.
32. Fixed HarfBuzz glyph placement: advances and offsets are stored in pixels
    once, so desktop text no longer collapses at the left edge, and glyphs
    without outlines (spaces) still advance the pen.
33. Added `TextLayout.colorMask` and a display-list color-image pass. Android,
    iOS and browser text engines split colored emoji from the tinted coverage
    mask; desktop HarfBuzz lazily loads the system emoji font and rasterizes
    its HarfBuzz paint images through ThorVG.

34. Added window-scoped `BackDispatcher`/`BackHandler` with modal priority,
    composition cleanup, Escape routing, Android `OnBackInvokedDispatcher`
    integration, an asynchronous SDL-loop bridge, and a predictive-back event
    model. Material and Fluent galleries return from component detail pages on
    back; a second Android back reaches the Activity default.
35. Replaced push/PR CI with two manual workflows: `Test` runs the release
    verifier and signed Maven Local/consumer publication test; `Publish`
    uploads library and compiler artifacts to Maven Central. Both use the five
    repository signing/Central secrets from the local Gradle configuration.
    Gradle Plugin Portal publication is outside CI.

## 0.1.1 Review Fixes

- Build and release: `apiValidation` ignores utility projects only when they
  are included, so `-PcompencilUtilities=false` configures. The internal
  `cn.enaium.compencil.publish` convention in `buildSrc` now publishes
  `thorvg`, `platform-sdl`, and `platform-web`; these were missing from the
  core publication set even though published modules depended on them. Internal
  `kmp` and `publish` conventions were moved to `buildSrc` so only the compiler
  plugin is published to the Gradle Plugin Portal.
- Text: output-transformed text fields map the raw caret through the display
  mapping, preserve node-owned selection after edits, and use the transformed
  buffer selection. HarfBuzz honors font variations, synthetic weight/slant,
  letter spacing, `maxLines`, ellipsis, RTL start/end alignment and absolute
  source offsets, and computes line height before the first paragraph.
- Graphics: the web clip rectangle uses `Rect(right, bottom)` semantics and
  follows the active transform/radius; the software renderer transforms
  rectangle clips; the linear wavy progress indicator clips its animated wave
  to its bounds; ThorVG pictures are released after canvas drawing.
- Platform: SDL GPU presentation and device recovery run on the window thread;
  host-thread saved-state capture is marshalled through the event loop and
  pending requests are flushed on shutdown.
- Utilities: `SinglePaneScene.entries` contains only the rendered entry;
  overlay removal keeps content composed through `onRemove`; decorator cleanup
  checks the live back stack at disposal; `KoinScope` remembers its definition;
  Coil propagates the disk cache key into success results.
- Documentation: bilingual utility guides, release notes, VitePress navigation,
  and 0.1.1 version references were updated.

## Verification Evidence

### Tests

`./gradlew jvmTest :compiler-contract:test :platform-web:wasmJsBrowserTest
:runtime:wasmWasiNodeTest :renderer:wasmWasiNodeTest` passed after the final
edits. Manual Test workflow run
[49117906348](https://github.com/Enaium/compencil/actions/runs/49117906348)
passed on the final tree: JVM and compiler verification, both Android
galleries, browser distributions and headless WASI checks all succeeded, and
the signed Maven Local publication plus separate consumer resolution
succeeded. The full JVM/native test suite and Android device suites passed with 0
failures after the final edits. The affected text suites cover HarfBuzz shaping,
fallback, CFF, glyph advance, color emoji, and Android/Unix/macOS rendering.
The release-prep back-handling changes add 15 dispatcher/composition tests;
gallery tests cover details returning to their catalogs. A local signed
`publishToMavenLocal` run produced 316 POMs and 1,748 `.asc` files, and a
separate consumer resolved the published `ui` module.

### 0.1.1 verification (2026-12-15)

The 0.1.1 release-prep tree passed:

- `./gradlew jvmTest :compiler-contract:test apiCheck
  :platform-web:wasmJsBrowserTest :runtime:wasmWasiNodeTest
  :renderer:wasmWasiNodeTest`
- `./gradlew apiDump` followed by `apiCheck`, including the utility API baselines
- `./gradlew apiCheck -PcompencilUtilities=false` plus the three Android sample
  debug builds
- targeted `:ui:jvmTest` text-field tests, `:foundation:jvmTest` lazy tests,
  `:thorvg:jvmTest` HarfBuzz wrapping/RTL/offset tests, and
  navigation/Koin/Coil JVM tests
- `npm run build` for the VitePress site

The new regression coverage includes:

- nested snapshot read/merge, snapshot-local derived state, mutable-snapshot
  read observers, observer removal during dispatch, and snapshotFlow writes
  from its own emission;
- null composition locals and deferred `DisposableEffect` startup/disposal;
- unkeyed sibling insertion/removal state retention;
- `Column` remaining-height measurement, `SizeElement` drawing bounds, RTL
  start padding, RTL horizontal scrolling;
- LazyColumn end alignment and RTL LazyRow placement;
- zero-intrinsic painters and gradient path coordinates;
- thread-local mutable snapshots and read observers, with a second thread
  verifying isolation;
- `PathMeasure` length, position, tangent, segment extraction, and contour
  advance;
- full BlendMode enum values, blend math, and ImageBitmap blur/color filters;
- PathOperation union/intersection/difference/xor geometry and even-odd holes;
- staggered-grid lane packing, virtualization, scrolling, adaptive lanes and
  cross/main-axis spacing;
- arbitrary path clips and GraphicsLayer filters in the software renderer and
  Vulkan/Metal device probes, including GPU blur;
- keyed lazy-node recycling;
- HarfBuzz Latin/Arabic/CJK shaping and desktop face fallback;
- `BitmapPainter` image-filter application through the software renderer;
- staged publications for every library target plus the compiler plugin.

### Builds

The following passed in this qualification:

- Android debug APK: `:samples:material:android:assembleDebug`,
  `:samples:fluent:android:assembleDebug`, `:samples:tiny:android:assembleDebug`
- iOS simulator Kotlin: `:samples:material:compileKotlinIosSimulatorArm64`,
  `:samples:fluent:compileKotlinIosSimulatorArm64`,
  `:samples:tiny:compileKotlinIosSimulatorArm64`
- JS and Wasm browser distributions for the Material, Fluent and tiny samples
- The all-platform tiny greeting: initial button-only state, greeting hidden
  until the button is clicked, greeting rendered below the button, and a
  non-black Material surface including the window corners
- Kotlin/Native: macOS x64, Linux x64, MinGW x64, and Android Native arm64
  compilation for the SDL host and UI modules
- WASI node tests for runtime and software renderer
- `deviceRendererProbe --args Vulkan` and `--args Metal`: pixel readback,
  arbitrary path clips, GraphicsLayer color filtering and GPU blur
- `publishAllPublicationsToStagingRepository` for all library modules and the
  compiler plugin staging publication through `com.vanniktech.maven.publish`
- `./gradlew apiDump` followed by `./gradlew apiCheck`

### Manual surfaces

- Android physical device (SDK 36): Material gallery installed and launched;
  header, search, category chips, cards, and system bars render correctly.
- Web Wasm gallery: loaded in a browser; Material home and card grid rendered
  correctly after the layout and brush changes.
- Existing JVM screenshot tests continue to render both galleries and produce
  no golden mismatch in the JVM test gate.

## Performance Baseline

These numbers are from the recorded Apple M5 benchmark artifacts in
`benchmarks/`. The 5k offscreen case was re-run after specialized SDL_GPU
batching; the other rows are the pre-review baseline and have not been re-run.
The new 5k run is stored in `benchmarks/apple-m5-bouncing-batched.json`.

| Workload | Compencil | GPUI | Result |
| --- | --- | --- | --- |
| 192-rect layout, median | 127.0 us | 120.0 us | Comparable; Compencil p95 193.7 us vs 175.6 us |
| 5k bouncing offscreen, Metal | 0.471 ms median / 0.557 ms p95 | 0.189 ms / 0.198 ms | 2.1x better than the previous 0.978 ms; still slower than GPUI |
| 10k bouncing real window, Metal | 16.666 ms median / 16.825 ms p95 | 16.666 ms / 16.808 ms | Both vsync-bound; comparable frame cadence |
| 10k bouncing real window, Vulkan | 16.666 ms / 16.851 ms | 16.666 ms / 16.735 ms | Comparable frame cadence; Compencil slightly higher p95 |
| 10k native macOS, Metal | 16.666 ms / 16.924 ms | 16.667 ms / 16.903 ms | Comparable frame cadence |

The remaining 5k offscreen gap is a real optimization target. The real-window
numbers are dominated by the 60 Hz presentation cadence and do not prove
equivalent render cost.

## Known Limitations

These are explicitly outside the 0.1.1 release gate:

- **Snapshot concurrency:** snapshots are thread-confined and background state
  writes invalidate the owning recomposer, but a recomposer still has one
  driver thread. Full Compose multi-version merge semantics and conflict
  retries under concurrent writers are not implemented.
- **Compose API coverage:** this is not a drop-in Compose compatibility layer.
  `BlendMode`, bitmap `ImageFilter` primitives, `BitmapPainter` filtering,
  GraphicsLayer offscreen filtering and a Vulkan/Metal GPU blur pipeline exist.
  Color-filter execution and non-SDL-GPU backends still use CPU layer paths;
  animated vectors, shared-element transitions, and the complete Material/Fluent
  component set remain missing.
- **Lazy layout:** visible-window composition, staggered packing, keyed state
  retention and a bounded keyed-node pool work with a prefetch window; nested-
  scroll prefetch is still not a full policy.
- **Vector clips:** path clips are evaluated by the GPU fragment shader on SDL
  GPU/OpenGL; SDL_Renderer and Web GPU frames fall back to the software
  display-list renderer for path clips.
- **Text:** the deterministic bitmap engine is universal; JVM and native
  desktop use HarfBuzz shaping with an explicit desktop face fallback chain.
  Android JVM can opt into the same engine through
  `loadAndroidHarfBuzzTextEngine()`, while `AndroidTextEngine` remains the
  default for platform weight/italic/fallback; iOS uses platform shaping.
  HarfBuzz draw outlines cover TrueType and CFF faces; color-font painting
  remains a gap.
- **Platforms:** Android and macOS have real-window evidence; Windows, Linux,
  iOS device, tvOS, and watchOS are compile-level only. Android Native samples
  have physical-device runtime, window, font, density, live font-scale, IME
  inset, focused-field scrolling, input, and Back evidence; the exact SDL_GPU
  backend selected by Auto remains uninstrumented.
- **Release engineering:** staged publication, signing hooks, and an API
  baseline exist, but no signed Central upload, provenance attestation, or
  release-notes process has been exercised.
- **Benchmark lab:** the repository has focused layout/window benchmarks, not
  the full P50/P95/P99, input-latency, memory, GC, and soak matrix in the review
  plan.

## Release Decision

Ship `0.1.1` only as a developer preview. Promote it to production only after:

1. a signed Central upload is verified from a separate consuming build;
2. cross-thread state mutation is qualified against the remaining multi-writer
   snapshot semantics and long-running stress tests;
3. the 5k offscreen render gap and long-running allocation/GPU-resource behavior
   are measured against the release gate;
4. Windows/Linux/iOS device window and input paths are exercised on hardware;
5. the remaining Compose API and component conformance work has an explicit
   versioned compatibility matrix.
