# Compencil 0.1.0 Release Qualification

**Status:** CONDITIONAL PASS for a developer-preview (`0.1.0`) release.
**Not approved:** production-ready / Compose-parity claim.

**Qualification base:** commit `5018736efe` plus the review fixes in this
working tree.
**Date:** 2026-12-13.
**Reference target:** Jetpack Compose public behavior where the API exists;
Compose is a behavioral reference, not an ABI source.

## Verdict

The release is a coherent end-to-end vertical slice: composition, retained UI
tree, layout, input, text, display lists, GPU and software renderers, Material 3
and Fluent 2 galleries, Android/iOS/web/desktop hosts, and a working K2 compiler
contract. The review found and fixed 20 correctness defects across runtime,
layout/RTL, graphics, and platform lifecycle. The remaining gaps are known
architecture and release-engineering work, not isolated regressions.

| Gate | Result | Reason |
| --- | --- | --- |
| A. Architecture & API | PASS | Public JVM API dumps are committed and checked; publications use com.vanniktech.maven.publish with staged signing and Central tasks. |
| B. Runtime | CONDITIONAL | Snapshots, read observers, composers and recomposer queues are thread-isolated; one driver per recomposer remains the contract. |
| C. UI & Layout | CONDITIONAL | Fixed six layout/RTL defects; not every Lazy/scroll API is implemented. |
| D. Graphics & Rendering | CONDITIONAL | Vector/image fixes, PathMeasure, PathOperation, BlendMode and bitmap filters are verified; arbitrary vector clips still use a CPU fallback and ImageFilter is not a GPU layer. |
| E. Platform & KMP | CONDITIONAL | JVM, Android, iOS simulator, web, and native targets compile; Windows/Linux runtime is not exercised on this machine. |
| F. Text & IME | CONDITIONAL | Android system text and IME are verified; desktop shaping still depends on ThorVG/system font behavior. |
| G. Components & Design Systems | CONDITIONAL | Galleries cover the implemented surface; this is not an exhaustive Material/Fluent conformance suite. |
| H. Stability & Release | CONDITIONAL | API check, Vanniktech staging publication, signing hooks, Central upload tasks, and Android CI builds exist; no signed Central upload or long-soak evidence yet. |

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

## Verification Evidence

### Tests

`./gradlew jvmTest :compiler-contract:test :platform-web:wasmJsBrowserTest
:runtime:wasmWasiNodeTest :renderer:wasmWasiNodeTest` passed after the final
edits: 86 suites, 360 tests, 0 failures, 0 errors.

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
- staged publications for every library target plus the compiler plugin.

### Builds

The following passed in this qualification:

- Android debug APK: `:samples:material-android:assembleDebug`,
  `:samples:fluent-android:assembleDebug`
- iOS simulator Kotlin: `:samples:material:compileKotlinIosSimulatorArm64`,
  `:samples:fluent:compileKotlinIosSimulatorArm64`
- JS and Wasm browser distributions for the Material gallery
- Kotlin/Native: macOS x64, Linux x64, MinGW x64, and Android Native arm64
  compilation for the SDL host and UI modules
- WASI node tests for runtime and software renderer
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

These are explicitly outside the 0.1.0 release gate:

- **Snapshot concurrency:** snapshots are thread-confined and background state
  writes invalidate the owning recomposer, but a recomposer still has one
  driver thread. Full Compose multi-version merge semantics and conflict
  retries under concurrent writers are not implemented.
- **Compose API coverage:** this is not a drop-in Compose compatibility layer.
  `BlendMode` and bitmap `ImageFilter` primitives exist, but ImageFilter is not
  yet a GraphicsLayer/GPU effect. Animated vectors, shared-element transitions,
  and the complete Material/Fluent component set remain missing.
- **Lazy layout:** visible-window composition and keyed state retention work,
  but there is no full item recycling/prefetch policy or staggered grid.
- **Vector clips:** arbitrary group clip paths use a CPU-rasterized fallback
  instead of a GPU stencil/mask path.
- **Text:** the deterministic bitmap engine is universal; desktop uses a system
  font rasterizer through ThorVG. Full HarfBuzz shaping and fallback parity are
  not qualified.
- **Platforms:** Android and macOS have real-window evidence; Windows, Linux,
  iOS device, tvOS, watchOS, and Android Native are compile-level only.
- **Release engineering:** staged publication, signing hooks, and an API
  baseline exist, but no signed Central upload, provenance attestation, or
  release-notes process has been exercised.
- **Benchmark lab:** the repository has focused layout/window benchmarks, not
  the full P50/P95/P99, input-latency, memory, GC, and soak matrix in the review
  plan.

## Release Decision

Ship `0.1.0` only as a developer preview. Promote it to production only after:

1. a signed Central upload is verified from a separate consuming build;
2. cross-thread state mutation is qualified against the remaining multi-writer
   snapshot semantics and long-running stress tests;
3. the 5k offscreen render gap and long-running allocation/GPU-resource behavior
   are measured against the release gate;
4. Windows/Linux/iOS device window and input paths are exercised on hardware;
5. the remaining Compose API and component conformance work has an explicit
   versioned compatibility matrix.
