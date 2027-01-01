# Compencil Compatibility Matrix

**Reference:** Jetpack Compose 1.13-era public behavior, Material 3, Fluent UI
React v9. Compencil targets behavioral compatibility, not Compose ABI or Skia
rendering.

| Area | Implemented | Automated evidence | Known gaps |
| --- | --- | --- | --- |
| Runtime/composition | Snapshot state, mutable/read-only snapshots with conflict detection, snapshot collections, apply observers, `CompositionContext`, `ControlledComposition`, composition locals/maps, savers, `Recomposer` states, effects, derived state, restart scopes | `runtime` tests including `SnapshotThreadTest`, `RuntimeParityTest`, `SnapshotTest` | One recomposer driver per composition; cross-thread snapshot apply returns `Failure` rather than auto-resolving conflicts |
| MVVM / Lifecycle ViewModel | `ViewModel`, `ViewModelStore`, `ViewModelProvider` (public constructors and `NewInstanceFactory`), `CreationExtras`, `SavedStateHandle`/registry, `viewModelScope`, `viewModel()`/`viewModelFactory`, `AndroidViewModelFactory` and Android Application extras, `lifecycleScope`, `flowWithLifecycle`, `repeatOnLifecycle`, `collectAsStateWithLifecycle`, lifecycle Compose effects, per-entry Navigation ViewModel/SavedState decorator | `lifecycle-viewmodel` JVM tests, `LifecycleFlowTest`, `ViewModelComposeTest`, `ViewModelStoreProviderTest`, `NavDisplayTest` per-entry isolation/restoration, `SavedStateCodecTest`, Android Bundle transport compile, `SdlNativeMainDispatcherEngineTest`, Android/JVM/Native/Web compilation | `SavedStateHandle` flow synchronization, `saveable` Saver interop, serialization delegates, lifecycle state-flow/await helpers, drop-unless guards, `rememberLifecycleOwner`, per-entry Navigation lifecycles, HostDefault owner resolution, and automatic `SdlSavedStateStore` host capture are covered; non-JVM no-arg ViewModel creation requires an explicit factory and raw-value saveable delegates pass an explicit `Saver` |
| Compiler | K2 plugin for `@Composable`, restart scopes, stable scalar input matching, composable lambdas, read-only and non-restartable checks, conditional groups | `:compiler-contract:test` including top-level scalar restart/skip parity | Compose compiler IR ABI is intentionally not provided; source compilation uses the Compencil plugin |
| Geometry/layout/UI | `Dp`/`Sp`/`Color`/`Offset`/`Size`/`Rect`/`CornerRadius`/`Matrix`, density/direction, flex/grid/flow/lazy layouts, constraints, modifiers, retained tree, focus, pointer/keyboard/IME, scrolling, nested scroll, semantics, back dispatch, resources | `geometry`, `ui`, `foundation`, `compiler-contract` JVM tests | Some upstream convenience extensions/shape variants are not exhaustive; the bundled `Icons` set lives in foundation |
| Flow/lazy | `FlowRow` with overflow/approach alignment, `FlowColumn` item alignment, contextual flows, spans, `LazyColumn`/`LazyRow`, lazy grids with `GridCells.FixedSize`, staggered grids with `StaggeredGridCells`, pager with `PagerDefaults`/`PagerSnapDistance`/`PagerLayoutInfo`, sticky headers, public `LazyLayout`, indexed/array lazy item DSL, prefetch cache window, animated scroll/fling, scrollbar | `FlowTest`, `Lazy*Test`, `PagerTest`, `ScrollTest`, `ParityGapTest`, `FoundationComponentsTest` | No standalone full nested-scroll prefetch scheduler; policy remains a bounded cache window |
| Foundation components | `BasicText` with inline content and `TextAutoSize`, foundation `Canvas`/`Image` (painter, bitmap, vector, filter/clip options, `AnimatedImage`, `painterResource`/`imageResource`), `Icon` (vector, painter, bitmap), `isSystemInDarkTheme`, `BasicTooltipBox`/`BasicTooltipState`, `basicMarquee`, `ContextMenuArea`, selection containers with `SelectionState`/`TextSelectionColors`/`DisableSelection`, `LazyLayout`, `itemsIndexed`/array lazy DSL, `GridCells.FixedSize`, `StaggeredGridCells`, pager defaults/snap helpers, anchored-draggable defaults, `checkScrollableContainerConstraints` | `FoundationComponentsTest`, `FoundationImageAndHelpersTest`, `AnchoredDraggableAndOverflowTest`, `FlowTest`, `Lazy*Test`, `PagerTest` | Platform-specific Android external surfaces/magnifiers, overscroll factories, and experimental text context-menu provider internals remain outside the common component surface |
| Graphics/text | `Path`/`PathNode`/`PathParser`, `ImageVector`/`VectorPainter`, `ImageBitmap`, `Painter`, `Brush`, shaders, `ColorFilter`, `ImageFilter`, `BlendMode`, `PathEffect`, text engines, text layout queries, selection, inline content, HarfBuzz shaping/fallback | `graphics`, `thorvg`, `renderer` tests | Non-source-over per-draw blend modes use the software reference; color-font painting uses color masks and maps COLR composite modes onto display-list blend modes rather than full COLR/COLRv1 layer isolation semantics |
| Animation | `Animatable`, transitions, `AnimatedVisibility`, `AnimatedContent`, shared transitions, animated content size, `AnimatedImageVector`, crossfade, spring/keyframe/tween specs | `animation` tests and Material/Fluent motion tests | No guarantee of unlisted Compose experimental APIs; hardware animation timing depends on host frame clock |
| Material 3 | Buttons, chips, cards, text fields, selection controls, sliders, segmented buttons, app bars, navigation rail/bar/drawer/suite, tabs, menus, dropdowns/select, search bars, dialogs, sheets, snackbar, tooltips, carousel, date/date-range/time pickers, swipe-to-dismiss, pull-to-refresh, wavy/loading indicators, expressive tokens/shapes/motion | `material3` JVM/common tests; gallery configuration coverage; Android gallery evidence in platform matrix | Not a pixel-identical Material 3 conformance suite; exhaustive parameter parity remains open; bundled icons come from foundation |
| Fluent 2 | Button/compound/split/toggle/icon buttons, field/textarea/search, dropdown/combobox/tag picker/color picker, radio/checkbox/switch/slider/rating/spin button, menu/popover/dialog/teaching popover/toast/tooltip, accordion/breadcrumb/tabs/toolbar/nav/drawer, cards/message bar/avatar/persona/badge/progress/spinner/skeleton/carousel/table/tree/data grid | `fluent2` tests; Fluent gallery evidence in platform matrix | Fluent UI React has a larger optional component surface; compatibility is tracked at the implemented component level, not as a blanket guarantee |
| Platform hosts | SDL3 JVM/Native/Android/Android Native/iOS, Web JS/Wasm, multi-window sessions, clipboard, URI/haptic/view-configuration services, back/predictive back, IME composition, accessibility bridges, live resize, trackpad smoothing | `platform-sdl`, `platform-web` tests, accessibility snapshot codec test; Android/iOS/Windows/Linux evidence in `PLATFORM_MATRIX.md` | iOS-device/tvOS/watchOS hardware runtime remains unverified; Windows/Linux input injection has not been exercised, JVM desktop/Linux/Windows native accessibility bridges remain in-process, and Android Native TalkBack device verification is pending |
| Text/i18n | Locale-aware `LocalizedResources`/`ResourceLocale`, fallback chain, `stringResourceOrNull`, HarfBuzz/Android/system/browser text engines, CJK/Latin/emoji fallback, DOM and Wasm SDL composition | `ResourcesTest`, `platform-sdl:wasmJsBrowserTest`, `thorvg` HarfBuzz tests, `platform-web` browser tests | No platform resource-file codegen yet; applications install `LocalResources`/`FontResources` providers |
| Rendering acceptance | Software reference, SDL_GPU Vulkan/Metal, OpenGL/GLES, WebGPU/WebGL2, software blend fallback tests, real-window probes, headless performance gate, Material 3/Fluent 2 scrolling stress suites | `platform-sdl`/`platform-web` renderer tests; `benchmarks:compencil:performanceGate`; `benchmarks:compencil:jsBrowserTest`; `benchmarks:compencil:wasmJsBrowserTest`; `benchmarks/scenarios.py` evidence; `benchmarks:material3-benchmark`/`fluent-benchmark` JVM, native, and Android suites | GPU shader execution time and scanout/input latency are outside the current headless gate; long soak/GC/VRAM qualification is open; Software and fractional-scale Wayland OpenGL remain slower than SDL_GPU Vulkan on high-overdraw workloads |
| Offscreen / external frames | `ExternalFrame`/`OffscreenFrameInfo`/color metadata, `ExternalImageHandle` (OpenGL/CPU handles plus Vulkan/Metal/D3D11/Custom descriptors), `ExternalFrameLease`, `ExternalFrameSource`, `ExternalTextureSync`, triple-buffered latest-frame-wins `OffscreenFramePool`, `DrawCommand.DrawExternalFrame`, `DrawScope.drawExternalFrame`, `ExternalSurface` draw-only invalidation with `UiComposition.externalFrameDispatcher` (queued onto the UI thread by default), OpenGL texture/FBO pool with producer/consumer GL fence synchronization, context-recovery invalidation, and zero-copy renderer sampling, CPU bitmap fallback with aligned 1:1 software fast path | `OffscreenFramePoolTest`, `ExternalSurfaceTest`, `ExternalSurfaceThreadingTest`, `ExternalFrameDeviceTest`, `:benchmarks:compencil:offscreen` (including a real OpenGL FBO/texture readback check) | OpenGL pool requires RGBA8 storage and a shared GL context/share group; Vulkan/Metal/D3D11 handles are descriptors for future import, not implemented GPU sampling; YUV/HDR shader conversion and tone mapping are not implemented; SDL_GPU and Web renderers draw CPU handles only; non-CPU external handles are skipped by CPU-rasterization fallbacks (non-SrcOver blend modes, unsupported layer filters, and software/SDL_GPU/Web backends) rather than converted through readback |

## Koin 4.2.2 parity

`koinUtilities = 0.1.1` ports the Koin 4.2.2 API across eight artifacts.
`koin-core` is source-aligned with upstream; Compose, ViewModel, and
Navigation3 APIs intentionally stay in the `cn.enaium.compencil.koin.*`
namespace while core, annotation, coroutine, and test APIs use `org.koin.*`.

| Module | Implemented | Compencil-specific notes |
| --- | --- | --- |
| `koin-core` | Upstream 4.2.2 core: DSL, definitions, modules, scopes, resolution, parameters, qualifiers, properties, options, extensions, platform tools | Same `org.koin` packages with Compencil's KMP target actuals |
| `koin-core-annotations` | `@InjectedParam`, `@Provided` | Annotations only |
| `koin-annotations` | Definition/module/scope/application/model annotation set | Annotation classes only; upstream Koin compiler-plugin code generation is not bundled |
| `koin-core-coroutines` | `lazyModule`, `lazyModules`, `ModuleConfiguration`, `KoinCoroutinesEngine`, `awaitAllStartJobs`, `onKoinStarted`, `waitAllStartJobs`, JVM `runOnKoinStarted`/`waitKoinStart` | JVM/Android/Native support blocking waits; JS, wasmJs and wasmWasi expose suspend startup waits and reject blocking waits explicitly |
| `koin-compose` | `KoinApplication`, `KoinContext`, `KoinIsolatedContext`, `KoinApplicationPreview`, `koinInject`, `KoinScope`, `UnboundKoinScope`, `rememberKoinScope`, `rememberKoinModules`, `ComposeContextWrapper`, `CompositionKoinApplicationLoader`/`ModuleLoader`/`ScopeLoader`, `UnknownKoinContext`, `rememberKoinApplication`, `rememberKoinMPApplication` | `KoinApplication` is composition-owned and provides context through `LocalKoinContext`/wrappers rather than installing the global default; closed scope/context wrappers recover through their reset lambdas |
| `koin-compose-viewmodel` | `koinViewModel`, `resolveViewModel`, `getViewModelKey`, `lazyResolveViewModel`, `defaultExtras`, `emptyState`/`SavedState.toExtras`, `KoinParametersHolder`/`AndroidParametersHolder`, `KoinViewModelFactory`, `viewModel`/`viewModelOf` module and scope DSLs, `ScopeViewModel`, `viewModelScope()`, `viewModelScope {}`, `ViewModelScopeArchetype`, `ViewModelScopeAutoCloseable`, `buildViewModel` | Canonical ViewModel scope-factory behavior is implemented; core ViewModel helpers are hosted in this artifact rather than a separate `koin-core-viewmodel` artifact |
| `koin-compose-navigation3` | `EntryProvider`, `EntryProviderInstaller`, `koinEntryProvider`, `Module.navigation<T>`, `ScopeDSL.navigation<T>` | Integrates with Compencil Navigation3 `EntryProviderScope`/`NavEntry` |
| `koin-test` | `KoinTest`, `declare`, `declareMock`, `MockProvider`, `MockParameter`, `CheckModules` DSL, JVM `Verify`/`verify`, `ParameterTypeInjection`, module-configuration verification, JUnit 4 `KoinTestRule`/`AutoCloseKoinTest`/`ClosingKoinTest`/`MockProviderRule`, JUnit 5 `KoinTestExtension`/`AutoCloseKoinTest`/`ClosingKoinTest`/`MockProviderExtension` | JVM verification uses kotlin-reflect; common mock/check helpers are available on other targets; JUnit 4 and JUnit 5 extensions are hosted in the JVM variant of `koin-test` |

Not ported: Android/AndroidX-specific Koin modules (`koin-android*`),
`koin-ktor`, `koin-dagger-bridge`, and `koin-logger-slf4j` require ecosystems
outside this repository; `koin-compose-viewmodel-navigation` targets
AndroidX Navigation2, while Compencil provides Navigation3 integration through
`koin-compose-navigation3`. The upstream `koin-test-junit4` and
`koin-test-junit5` extensions are folded into `koin-test`'s JVM variant.

## Paging 3.5.3 parity

`pagingUtilities = 0.1.1` ports the AndroidX Paging 3.5.3 API across three
artifacts under the `cn.enaium.compencil.paging`/`.compose`/`.testing`
packages.

| Module | Implemented | Compencil-specific notes |
| --- | --- | --- |
| `paging-common` | Upstream 3.5.3 common core (`Pager`, `PagingSource`, `RemoteMediator`, `PagingData`, load states, transforms, `cachedIn`), JVM/Android Executor transform overloads (`map`, `flatMap`, `filter`, `insertSeparators`), and legacy Paging 2 compatibility (`DataSource`, `ItemKeyedDataSource`, `PageKeyedDataSource`, `PositionalDataSource`, `PagedList`/`Builder`/`Config`/`Callback`/`BoundaryCallback`, `Config`/`PagedList` factories, `Logger`, `asPagingSourceFactory`) | `PagingDataPresenter` and legacy `PagedList.Builder` default to `Dispatchers.Unconfined` so core Paging artifacts do not depend on a host Main dispatcher; callers can pass a dispatcher or executor explicitly (the Compose front end drains through `FrameUiDispatcher`, and SDL hosts may install a platform Main dispatcher). Legacy `DataSource` mapping keeps the `androidx.arch.core.util.Function` overloads in JVM/Android source sets via `androidx.arch.core:core-common` (Google Maven); consumers must enable `google()` in their repositories when resolving it. |
| `paging-compose` | `collectAsLazyPagingItems`, `LazyPagingItems`, `itemSnapshotList`, `LazyFoundationExtensions` `itemKey`/`itemContentType` | Presenter changes drain through `FrameUiDispatcher` during composition; targets the 3.5.3 API (newer androidx-main `ItemSnapshotList` helper overloads are not included) |
| `paging-testing` | `TestPager`, `SnapshotLoader`, `PagerFlowSnapshot`, `LoadErrorHandler`, `ErrorRecovery`, `StaticListPagingSource`/`asPagingSourceFactory` | Common atomic implementation shared across targets |

Not ported: `paging-runtime`/RecyclerView integration, RxJava adapters, and
Android-only LiveData/PagingDataAdapter surfaces require ecosystems outside
this repository. Legacy Paging 2 compatibility and Executor transforms are
available on JVM and Android source sets only, matching upstream.

## Coil 3.7 parity

`coilUtilities = 0.1.2` ports the Coil 3.7 API across the five existing
artifacts under the `cn.enaium.compencil.coil` package family.

| Module | Implemented | Compencil-specific notes |
| --- | --- | --- |
| `coil-core` | `ImageLoader` (execute/enqueue/shutdown/builders, defaults, cache policies, coroutine contexts, event listeners), `ImageRequest`/`Defined`/`Defaults` and builder overloads, `Options`, `Disposable` (`job`, `isDisposed`, `dispose`), `Extras` raw/default helpers, full `Uri` parser/builder, `EventListener`/`EventListener.Factory`, `Transformation`, `DecodeUtils`, `DecodeResult`/`FetchResult`/result data classes, `ComponentRegistry`, `MemoryCache`/`DiskCache` builders (percent sizing, cleanup context), `BlackholeDecoder`, and `ImageSource.Metadata` | `ImageSource` is an in-memory `ByteArray` source instead of Okio `Source`; disk paths are `String`; transformations use Compencil `ImageBitmap`; Skia/Android platform decoders and Okio `FileSystem`/`PathMapper`/`FileUriFetcher` APIs are not ported |
| `coil` | `SingletonImageLoader` with `@JvmStatic` `get`/`setSafe`/`setUnsafe`/`reset`, default-loader marker, post-default `setSafe` guard, context `Factory` fallback, and annotation-gated unsafe/reset APIs | Same singleton semantics as Coil 3.7; default loader creation uses `PlatformContext` fallback |
| `coil-compose` | `AsyncImage` (loader and singleton overloads), `SubcomposeAsyncImage`/`SubcomposeAsyncImageScope`/`SubcomposeAsyncImageContent`, `AsyncImagePainter` with `Input`/`input`/`state`/`restart`/`RememberObserver`, `rememberAsyncImagePainter` overloads, `AsyncImageModelEqualityDelegate` and `LocalAsyncImageModelEqualityDelegate`, `AsyncImagePreviewHandler` and `LocalAsyncImagePreviewHandler`, `ConstraintsSizeResolver`/`rememberConstraintsSizeResolver`, `DrawScopeSizeResolver`/`rememberDrawScopeSizeResolver`, `ImagePainter`/`asPainter`, `CrossfadePainter`, and Compose request extras (`useExistingImageAsPlaceholder`, `preferEndFirstIntrinsicSize`) | Uses Compencil `Painter`, `ImageBitmap`, `Box`, and `DrawScope`; intrinsic sizes use Compencil's density-based `Painter.intrinsicSize`; no AndroidX Compose or Android inspection-mode dependency |
| `coil-network-core` | `NetworkClient`, `NetworkFetcher`/factory, `NetworkRequest` data class (including hidden upstream compatibility constructor/copy), `NetworkHeaders`, `NetworkResponse`, `CacheStrategy`/`ReadResult`/`WriteResult`, `ConcurrentRequestStrategy`/`DeDupeConcurrentRequestStrategy`, `ConnectivityChecker`, `HttpException`, request extra helpers, and JVM field constants | `NetworkRequestBody`/`NetworkResponseBody` use `ByteArray` closures (`bytes()`) instead of Okio `BufferedSink`/`BufferedSource`; concrete HTTP transports are omitted and supplied by applications |
| `coil-network-cache-control` | HTTP `Cache-Control` request/response strategy and disk-cache integration | Matches the upstream strategy API; transport-independent |

Not ported: new network implementation artifacts (OkHttp/Ktor), Okio-backed
file-system and `SkiaImageDecoder` APIs, Android/Apple platform-specific
fetchers/decoders, and ServiceLoader-based component discovery. Compencil
adapts signatures to `ImageBitmap`, `ByteArray`, `String` disk paths, and
Compencil UI/Compose primitives.

## Navigation 3 parity

`navigationUtilities = 0.1.3` is compared against `androidx.navigation3`
**1.2.2** (latest stable, 2026-11-18). The 1.3.0-alpha line additionally adds
dynamic-feature modules, `predictivePopTransformSpec`, `removeAllResults`, and
`SceneInfo.title/url`; those are also not ported.

All Navigation 3 1.2.2 public areas are now ported to `cn.enaium.compencil.navigation.*`
under `navigationUtilities = 0.1.3`.

| Area | Implemented in 0.1.3 | Compencil-specific notes |
| --- | --- | --- |
| Runtime core | `NavKey`, `NavEntry`, `NavBackStack` backed by `SnapshotStateList` and `@Serializable`, `NavBackStackSerializer`, `rememberNavBackStack(configuration, ...)`, reflection-backed vararg `rememberNavBackStack` on JVM/Android, `rememberDecoratedNavEntries`, `NavEntryDecorator`, `entryProvider` DSL, metadata DSL, `SaveableStateHolderNavEntryDecorator` | Pending system uses Compencil `SavedStateConfiguration`; non-JVM vararg back stacks fall back to composition-only memory; extra `ViewModelStoreNavEntryDecorator` remains available |
| Runtime result API | `ResultEventBus`, `LocalResultEventBus`, `rememberResultEventBus`, `ResultEffect`, `ResultEventBusNavEntryDecorator`, `rememberResultEventBusNavEntryDecorator` | Results are not persisted across process death, matching upstream |
| Runtime deep links | `DeepLinkUri`, `DeepLinkRequest`/`RequestExtras` DSL, `DeepLinkMatcher` filters/results, `UriDeepLinkMatcher`, `StaticKeyDeepLinkMatcher`, `BackStackMatcher`, `WrappedMatchResult`, `DeepLinkSerializer`, `DeepLinkDecoder`, `NavKeySerializer`, Android `Intent` extras and action/mime filters | URI parsing uses the portable non-Android implementation on every target; Android Intent extras are stored as Compencil's portable `SavedState` map |
| Scenes and strategies | `Scene`, `OverlayScene`, `SceneState`, `rememberSceneState` (including `sharedTransitionScope`), `SceneStrategy` + deprecated `then`, `SceneDecoratorStrategy`, `SinglePaneSceneStrategy`, `DialogSceneStrategy` using Compencil UI `DialogProperties`, shared-entry and movable scene-setup decorators, back-stack-aware lifecycle decorator, `LocalNavAnimatedContentScope` | `NavigationEvent` core types live in `cn.enaium.compencil.navigation.event` because Compencil has no separate `navigationevent` artifact |
| NavDisplay and transitions | All `NavDisplay` overloads, transition metadata keys/helpers, default spec functions, `sizeTransform`, `sharedTransitionScope`, AnimatedContent scene transitions with target z-order, `NavDisplay(sceneState, navigationEventState, ...)`, metadata priority (scene entry > NavDisplay default), scene/overlay lifecycle owners | Default `NavDisplay` parameters use an immediate fade so existing synchronous hosts settle in one render; pass `defaultTransitionSpec()` / `defaultPopTransitionSpec()` explicitly for the 700 ms Navigation 3 default animation |
| Back and predictive back | `SceneInfo`, `rememberNavigationEventState`, `NavigationEventState`, `NavigationEventHandler`, `NavigationBackHandler`, `onBackCancelled`/`onBackCompleted`, gesture progress/swipe edge, multi-entry pop count, predictive metadata evaluation and progress-scaled preview | Platform forward gestures are not exposed by SDL/Web hosts; predictive preview applies the default-style progress transform |
| Verification | `navigation-runtime` and `navigation-ui` JVM tests, serialized back-stack round-trip, result bus, deep-link extraction/matching, transition metadata/animation, shared-transition decoration, movable content relocation, predictive gesture lifecycle, multi-entry pop, and existing Navigation lifecycle/ViewModel/SavedState tests | API dumps are checked with `apiCheck` |

## Conformance commands

```bash
./gradlew :runtime:jvmTest :compiler-contract:test :ui:jvmTest \
  :foundation:jvmTest :graphics:jvmTest :renderer:jvmTest \
  :animation:jvmTest :material3:jvmTest :fluent2:jvmTest \
  :lifecycle-viewmodel:jvmTest :utilities:navigation:navigation-ui:jvmTest \
  :platform-sdl:jvmTest :platform-sdl:wasmJsBrowserTest \
  :platform-web:wasmJsBrowserTest
./gradlew :benchmarks:compencil:performanceGate \
  :benchmarks:compencil:jsBrowserTest \
  :benchmarks:compencil:wasmJsBrowserTest
./gradlew :benchmarks:material3-benchmark:jvmTest \
  :benchmarks:fluent-benchmark:jvmTest \
  :benchmarks:material3-benchmark:macosArm64Test \
  :benchmarks:fluent-benchmark:macosArm64Test
```

API signatures are checked with `./gradlew apiCheck`; API dumps live in each
published module under `api/jvm/`.
