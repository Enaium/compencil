# Compencil 0.1.6 Developer Preview

Compencil 0.1.6 follows the 0.1.5 preview and closes the stabilization work
that remained after the 0.1.5 gallery and benchmark work: web/SDL accessibility
and IME composition, localized resources, platform back phases, renderer
fallback parity and performance acceptance, runtime concurrency verification,
compiler restart coverage, component API alignment, expanded Foundation and
offscreen rendering APIs, Coil 3.7 completion, and synchronized
documentation.

## Highlights

- **Accessibility**: SDL Wasm now publishes the retained semantics tree to a
  transparent DOM accessibility layer (roles, labels, states, collection
  attributes, live regions, focus and click actions) instead of remaining
  in-process only. `WasmAccessibilityBrowserTest` exercises the DOM projection and
  action dispatch in ChromeHeadless. Android Native serializes the semantics
  tree to an atomic snapshot while accessibility is enabled and feeds the same
  virtual-node overlay used by Android JVM; actions route by node id through a
  JNI entry back onto the SDL composition thread. `AccessibilityAction` also
  covers `InsertTextAtCursor`, `Copy`, `Paste`, `Cut`, `SelectAll`, and
  `ImeAction`.
- **IME and fonts**: SDL Wasm forwards DOM `compositionstart`,
  `compositionupdate`, and `compositionend` phases and suppresses the duplicate
  committed SDL text event. Browser and native composition paths share the same
  `TextEditEvent` contract. Android JVM keeps its platform text engine with
  Typeface weight, italic, fallback, bidi, line-breaking, and color-emoji masks;
  desktop JVM/Native use HarfBuzz shaping with system-font fallback and color
  emoji layers.
- **Localized resources**: `ResourceLocale`, `MapResources`,
  `LocalizedResources`, `localizedResources`, and `stringResourceOrNull`
  provide BCP-47-style locale resolution with exact-region, language,
  fallback-locale, and fallback-provider ordering.
- **Platform input and back**: browser history `popstate` is wired through
  `WebApplicationHost` so `BackHandler` consumes browser back before history
  exits; Android JVM uses `OnBackAnimationCallback`; Android Native samples now
  export `nativeBackPhase` and `CompencilNativeActivity` forwards API 34
  predictive start/progress/cancel/commit phases to `SdlApplication`.
- **Rendering consistency and performance acceptance**:
  `DisplayList.requiresSoftwareBlend()` routes non-source-over blend modes to the
  explicit software reference on every GPU backend; new SDL and Web browser
  tests verify identical Multiply pixels on that path. The new
  `:benchmarks:compencil:performanceGate` headless gate asserts on each
  iteration that the animated frame actually recomposes and builds 192 cards
  while timing composition + frame send + render against 16 ms median / 32 ms
  p95 budgets, and runs in the CI verify job.
- **Runtime and compiler**: concurrent snapshot writers either apply atomically
  or return `SnapshotApplyResult.Failure`; a multi-threaded stress test verifies
  applied-count/version consistency. Top-level `Unit` composables with scalar
  parameters get input-matching restart scopes and skip unchanged inputs; a
  compiler-contract test verifies both skip and restart.
- **MVVM and Lifecycle ViewModel**: `ViewModelProvider` now exposes public
  constructors, `NewInstanceFactory`, and a compatibility `Factory.create`
  overload. Android adds `AndroidViewModelFactory`, `APPLICATION_KEY`, and an
  application-aware `SavedStateViewModelFactory(application)` entry point.
  `SdlApplicationActivity` restores and saves composition/ViewModel state
  through `onSaveInstanceState` using an Android Bundle transport that preserves
  `Parcelable`/`Serializable` values, while Android Native keeps the portable
  `SavedStateCodec`. `lifecycleScope` and `flowWithLifecycle` are available;
  `collectAsStateWithLifecycle` and lifecycle Compose effects now require a
  `LifecycleOwner`. Navigation's default `NavDisplay` entry decorators include
  `rememberViewModelStoreNavEntryDecorator()`, giving each back-stack entry an
  isolated `ViewModelStore` and `SavedStateRegistry` cleared on pop.
  `NavDisplay` now also provides an entry-scoped `LifecycleOwner` capped by
  scene/overlay state (active RESUMED, covered/background STARTED or CREATED,
  popped DESTROYED). `SavedStateHandle` synchronizes direct
  `getMutableStateFlow` writes, adds `saveable` Saver interop, and provides
  JSON-backed `saved` serialization delegates. Lifecycle adds
  `currentStateFlow`, `currentStateAsState`, `withStateAtLeast`/`withCreated`/
  `withStarted`/`withResumed`, drop-unless guards, `rememberLifecycleOwner`,
  a non-null `LocalLifecycleOwner`, and aligned effect scopes. `UiComposition`
  resolves `LocalViewModelStoreOwner` through `LocalHostDefaultProvider`;
  `SdlApplication` can automatically restore/save composition state through an
  `SdlSavedStateStore`, and Android JVM caches the last composition state on
  stop so timeout fallbacks do not lose `rememberSaveable` values.
- **Koin 4.2.2**: Koin `0.1.1` completes the ported API surface. `koin-compose`
  adds `ComposeContextWrapper`, context/scope/module loaders, closed-scope
  recovery, and deprecated compatibility locals. `koin-compose-viewmodel` adds
  dedicated ViewModel scopes (`viewModelScopeFactory`, `viewModelScope`,
  `ScopeViewModel`), ViewModel factories/parameters/extras helpers, and
  plugin-style definition builders. `koin-compose-navigation3` adds
  `Module.navigation<T>`, `ScopeDSL.navigation<T>`, and `koinEntryProvider`.
  `koin-core-coroutines` adds lazy modules and startup waits (JVM/Android/Native
  blocking waits; JS/Wasm suspend waits); `koin-annotations` and
  `koin-core-annotations` provide the declaration annotations; `koin-test` adds
  mocks, module checks, verification, and JUnit 4/5 test rules/extensions.
  Compose/ViewModel public APIs remain under `cn.enaium.compencil.koin.*`;
  core/test/annotation APIs keep `org.koin.*`.
- **Paging 3.5.3**: Paging `0.1.1` completes the JVM/Android API surface with
  Executor-based `PagingDataTransforms` (`map`, `flatMap`, `filter`,
  `insertSeparators`) and legacy Paging 2 compatibility (`DataSource` and its
  item/page/positional subclasses, `PagedList`/`Builder`/`Config`/`Callback`/
  `BoundaryCallback`, `Logger`, and `DataSource.Factory.asPagingSourceFactory()`).
  Common Paging 3, Compose, and testing APIs remain aligned with 3.5.3; the
  Compose front end continues to drain through `FrameUiDispatcher`.
- **Coil 3.7**: Coil `0.1.2` completes the ported Coil 3.7 API surface.
  `coil-core` adds `Extras`, a full `Uri` parser/builder, `EventListener`,
  `Transformation`, `DecodeUtils`, `BlackholeDecoder`, cache builders, and
  request factories/coroutine contexts; `coil-compose` adds
  `SubcomposeAsyncImageScope`, `AsyncImagePainter` input/restart state,
  `DrawScopeSizeResolver`, equality/preview delegates, and request extras.
  Public signatures use Compencil `ImageBitmap`, `ByteArray` sources and
  bodies, and `String` disk paths.
- **Components and API**: `FlowRow` adds `itemVerticalAlignment`, `FlowColumn`
  adds `itemHorizontalAlignment`, and `PullToRefreshBox` accepts a remembered
  `PullToRefreshState`, content alignment, and an indicator slot with
  `PullToRefreshDefaults.Indicator` and state distance fraction. The versioned
  compatibility matrix lives in [`COMPATIBILITY.md`](COMPATIBILITY.md).
- **Foundation and offscreen rendering**: Foundation `Image` is split into a
  dedicated API with `filterQuality`, `clipToBounds`, `AnimatedImage`,
  `painterResource`, and `imageResource`; `Icon` gains `Painter`/`ImageBitmap`
  overloads; `isSystemInDarkTheme` and `checkScrollableContainerConstraints`
  are available; `BasicTextField` forwards `placeholder`, `cursorColor`, and
  `textColor`. `ExternalFrame`/`ExternalFrameLease`/`ExternalFrameSource` and
  `ExternalSurface` render GPU-texture or CPU-bitmap frames without per-frame
  composition; `OffscreenFramePool` provides triple-buffered
  latest-frame-wins slots, and `OpenGlOffscreenFramePool` supplies shared
  texture/FBO slots with per-slot GL fence synchronization and zero-copy
  OpenGL renderer sampling.
- **Benchmarks**: `benchmarks:compencil` shares its implementation in
  `commonMain` across JVM, desktop native, and JS/WasmJS targets. The
  bouncing-squares benchmark runs in browsers through `platform-web` with
  WebGPU/WebGL2/software selection and viewport-aware sizing; the WebGL2 shader
  fixes the reserved GLSL identifier found by browser verification. Native
  executables cover layout, back dispatch, performance gate, offscreen frames,
  bouncing squares/components, graphics modifiers, window frames, and scenarios.

## Artifacts

Core libraries and `cn.enaium.compencil:compencil-compiler` use `0.1.6`.
Utilities keep their independent versions (`navigationUtilities = 0.1.3`,
`koinUtilities = 0.1.1`, `coilUtilities = 0.1.2`, `pagingUtilities = 0.1.1`);
the Gradle plugin remains `0.1.1`. Navigation `0.1.3` carries the full
Navigation3 1.2.2 port (serialized back stacks, result bus, deep links, scene
decorators, animated/shared transitions, predictive-back `NavigationEvent`
state, transition metadata, and all `NavDisplay` overloads) plus the per-entry
lifecycle/ViewModel/SavedState integration. Koin `0.1.1` carries the completed
Koin 4.2.2 API port across core, coroutines, annotations, Compose, ViewModel,
Navigation3, and test modules. Paging `0.1.1` adds JVM/Android Executor
transforms and legacy Paging 2 compatibility to its 3.5.3 port. Coil `0.1.2`
adds the complete Coil 3.7 pipeline, network/cache-control APIs, and Compose
image/painter surface. Compencil-specific notes are recorded in
[`COMPATIBILITY.md`](COMPATIBILITY.md).

## Known limitations

This is still a developer preview. System accessibility integration is
implemented for Web DOM, SDL Wasm DOM, Android JVM, Android Native, macOS
AppKit, and iOS/tvOS UIKit; Android Native device TalkBack interaction remains
to be exercised. JVM desktop (Cocoa/Windows/Linux) and Linux/Windows Native
still expose only the in-process semantics tree because SDL3 has no
cross-platform accessibility API; native UIA and AT-SPI bridges require
platform-specific integration and hardware validation. Per-draw blend
modes outside source-over still use the documented software reference, and
large/anisotropic/Progressive layers use isolated CPU layer fallbacks. Hardware
runtime coverage for Windows, Linux, iOS devices, tvOS, and watchOS and
long-soak/GPU-memory qualification remain open. Non-JVM no-arg ViewModel
creation still requires an explicit factory, and JVM desktop/Linux/Windows
hosts may supply an `SdlSavedStateStore` to `SdlApplication` or persist
`saveSavedState()` manually. Offscreen external frames use OpenGL shared
texture/FBO slots with fences; Vulkan/Metal/D3D11 handles are descriptors for
future backend import, and YUV/HDR shader conversion is not implemented.
SDL_GPU and Web renderers draw CPU external handles; non-CPU handles are
skipped by CPU-rasterization fallbacks. Browser WebGL2 benchmark paths are
verified in ChromeHeadless, while WebGPU benchmark execution remains untested
there because headless Chrome exposes no `navigator.gpu`. See
[`RELEASE_QUALIFICATION.md`](RELEASE_QUALIFICATION.md) and
[`COMPATIBILITY.md`](COMPATIBILITY.md).
