# Compencil Development Guide

This file contains repository-internal context for contributors and coding
agents. The top-level `README.md` is intentionally limited to user-facing
documentation: overview, quick start, gallery commands, docs links, and license.

## Project constraints

- Kotlin `2.4.21`, Gradle `9.9.3`, JDK 21.
- Group and package namespace: `cn.enaium.compencil`.
- Supported library targets: JVM, Android, JS, Wasm, macOS arm64/x64, Linux
  arm64/x64, Windows x64, iOS/tvOS/watchOS, and Android Native.
- Window/input substrate: [sdl-kmp](https://github.com/Enaium/sdl-kmp).
- Vector/text rasterization: [thorvg-kmp](https://github.com/Enaium/thorvg-kmp).
- No Skia. SDL and ThorVG are confined to infrastructure modules; UI and
  runtime code must not import them directly.
- Core libraries use the MIT license. Ported utility sources keep their
  upstream Apache 2.0 copyright blocks and add the Compencil copyright line.
  README, comments, and repository documentation are in English.

## Repository map

| Module | Responsibility |
| --- | --- |
| `geometry` | `Dp`, `Sp`, `Color`, `Offset`, `Size`, `Rect`, `CornerRadius`, `Matrix`, density and layout direction |
| `runtime` | Snapshot state, composer/scope table, recomposer, effects, derived state, composition locals, frame clock |
| `lifecycle` | Lifecycle owners, states, events, observers, and `LocalLifecycleOwner` |
| `lifecycle-viewmodel` | ViewModel stores/providers, factories, `CreationExtras`, `SavedStateHandle`, `viewModelScope`, `lifecycleScope`/`flowWithLifecycle`, Android `AndroidViewModelFactory`, and compose `viewModel()` |
| `compiler` | K2 IR lowering, composable diagnostics, and the `cn.enaium.compencil.compiler` Gradle plugin |
| `graphics` | Display list and commands, paths, brushes, images, text layout contracts, offscreen frame/lease/sync API, and latest-frame-wins frame pool |
| `renderer` | Renderer interface and software rasterizer |
| `ui` | Retained tree, layout policies, modifiers, drawing, input, focus, semantics, UI composition, and `ExternalSurface` |
| `foundation` | Flow and virtualized layouts, spans, drag and wheel scrolling, flings, `BasicText`/`BasicTextField`, `Canvas`/`Image`/`AnimatedImage`, `Icon`/`Icons`, selection, tooltips, marquee, context menus, and resource helpers |
| `animation` | Transition state, animated layout size, visibility, crossfades, easing and value animations |
| `material3` | Material 3 tokens, themes, and components |
| `fluent2` | Fluent 2 tokens, themes, and components |
| `platform` | Platform contracts and window configuration |
| `platform-sdl` | SDL3 window, input, accessibility, JNI host bridge, Vulkan/OpenGL/GLES/Metal/software presentation, and OpenGL offscreen texture/FBO frame pool with fence synchronization |
| `platform-web` | Browser input, accessibility, text, WebGPU, WebGL2, and software presentation for JS and Wasm |
| `thorvg` | ThorVG bridge for SVG, Lottie, and real-font text |
| `testing` | Shared test utilities |
| `compencil-bom` | Maven platform/BOM managing versions of the published core libraries and compiler artifact |
| `utilities/navigation` | Navigation port: observable back stack, entry providers, scene strategies, saveable decorators, `NavDisplay`; JVM benchmark in `navigation-benchmark`; runnable KMP sample in `navigation-sample` |
| `utilities/koin` | Koin 4.2.2 port: core, annotations, coroutine lazy modules, composition context/injection/scopes/modules, `koinViewModel` and ViewModel scope factory/DSL, Navigation3 entry providers, and test helpers; JVM benchmark in `koin-benchmark`; runnable KMP sample in `koin-sample` |
| `utilities/coil` | Coil 3.7 port: request pipeline, `Extras`/`Uri`/`EventListener`/`DecodeUtils`/`Transformation`, fetchers, ThorVG/browser decoders, `AsyncImage`/`SubcomposeAsyncImage`/`AsyncImagePainter`, network API (`coil-network-core`), persistent `DiskCache` for JVM/Android/Native/Node.js, HTTP Cache-Control strategy (`coil-network-cache-control`), and a runnable KMP sample in `coil-sample` |
| `utilities/paging` | AndroidX Paging 3.5.3 port: `Pager`, `PagingSource`, `RemoteMediator`, transforms, load states, and JVM/Android legacy Paging 2 compatibility (`paging-common`), `LazyPagingItems` (`paging-compose`), test pager and snapshots (`paging-testing`), and a runnable KMP sample in `paging-sample` |
| `samples:material` | Material 3 component gallery, foundation examples, screenshot fixtures, and `material/android` (JVM and Native hosts) + `material/ios` apps |
| `samples:fluent` | Fluent 2 component gallery, interactive examples, style reference, and `fluent/android` (JVM and Native hosts) + `fluent/ios` apps |
| `samples:tiny` | Minimal Compose-style greeting example with `tiny/android` (JVM and Native hosts) and `tiny/ios` apps |
| `samples:webview` | Native view interop samples: Android JVM `AndroidView` + `WebView` (`webview/android`) and iOS `UIKitView` + `WKWebView` (`webview/ios`) |
| `samples:text` | Text rendering showcase covering sizes, weights, colors, decorations, alignment, wrapping, scripts, and Material typography tokens; `text/android` (JVM and Native hosts) + `text/ios` apps |
| `benchmarks:compencil` | KMP (JVM + desktop Native + JS/Wasm browser) layout, back-dispatch, performance-gate, offscreen external-frame, bouncing-square/component, graphics-modifier, real-window, and scenario benchmarks; browser runs bouncing-squares through `platform-web` |
| `benchmarks:mvvm` | KMP (JVM + Native) ViewModel, SavedStateHandle, Lifecycle, and ViewModel-backed composition benchmarks |
|`benchmarks:material3-benchmark`|Kotlin Multiplatform (JVM, Native desktop, Android) Material 3 scrolling stress suite: nine benchmark pages including an overlay stress page, deterministic auto-scroll engine, L0-L4 dynamic workload, `SC-001`-`SC-013` scenarios, frame-time/memory metrics, JSON reports, JVM/Native tests, and a real Android SDL device test |
|`benchmarks:fluent-benchmark`|Kotlin Multiplatform (JVM, Native desktop, Android) Fluent 2 scrolling stress suite: nine Fluent 2 benchmark pages including an overlay stress page, deterministic auto-scroll engine, L0-L4 dynamic workload, `SC-001`-`SC-013` scenarios, frame-time/memory metrics, JSON reports, JVM/Native tests, and a real Android SDL device test |
| `document` | VitePress 2 bilingual user guide (English default, Chinese at `/zh/`) |

The Navigation utility (`navigationUtilities = 0.1.3`) publishes
`cn.enaium.compencil:navigation-runtime` and
`cn.enaium.compencil:navigation-ui`. It ports the Navigation3 1.2.2 surface:
serialized back stacks, result-event bus, deep-link URI/matcher package,
scene strategies/decorators, shared and movable scene transitions,
`NavigationEvent`/predictive back, transition metadata, and all `NavDisplay`
overloads. See `docs/COMPATIBILITY.md` for Compencil-specific notes
(`SavedStateConfiguration` persistence, bundled navigation-event types, and
immediate default `NavDisplay` transitions versus explicit 700 ms defaults).
The Koin utility (`koinUtilities = 0.1.1`) publishes
`cn.enaium.compencil:koin-core`, `koin-core-annotations`, `koin-annotations`,
`koin-core-coroutines`, `koin-compose`, `koin-compose-viewmodel`,
`koin-compose-navigation3`, and `koin-test`. The core, annotation, coroutine
(`org.koin.*`), and test APIs keep upstream package names; the Compencil
Compose/ViewModel/Navigation3 bridges live under
`cn.enaium.compencil.koin.*`. The port covers Koin 4.2.2 core, Compose context
wrappers/loaders/scopes/modules, ViewModel definitions plus dedicated
ViewModel scopes (`viewModelScopeFactory`, `ScopeViewModel`), Navigation3
`navigation<T>`/`koinEntryProvider`, coroutine lazy modules, module
verification, and test/mock helpers plus the JUnit 4/5 test rules/extensions
on JVM (folded into `koin-test`). `koin-annotations` provides declaration
annotations; generated-code compiler-plugin integration from upstream Koin is
not bundled. AndroidX/Navigation2, Ktor, Dagger, SLF4J, and Android-specific
Koin modules are not ported because Compencil does not ship those ecosystems.
See `docs/COMPATIBILITY.md` for the module map and Compencil-specific behavior.
The Coil utility (`coilUtilities = 0.1.2`) publishes
`cn.enaium.compencil:coil-core`, `coil`, `coil-compose`,
`coil-network-core`, and `coil-network-cache-control`, with public APIs under
the `cn.enaium.compencil.coil` package family. Its 3.7 parity surface adds
`Extras`/`Uri`/`EventListener`/`Transformation`/`DecodeUtils`, request
factories and coroutine contexts, `BlackholeDecoder`, `AsyncImagePainter`
input/restart state, `SubcomposeAsyncImage` with `SubcomposeAsyncImageScope`,
`DrawScopeSizeResolver`, `rememberConstraintsSizeResolver`, async image model
equality and preview handlers, and Compose request extras
(`useExistingImageAsPlaceholder`, `preferEndFirstIntrinsicSize`).
Compencil keeps ByteArray-based `ImageSource` and network bodies, String disk
paths, and Compencil UI types instead of Okio/Skia/AndroidX Compose; concrete
HTTP transports remain application-provided. The Paging utility
(`pagingUtilities = 0.1.1`) publishes `cn.enaium.compencil:paging-common`,
`paging-compose`, and `paging-testing` with public APIs under
`cn.enaium.compencil.paging`/`.compose`/`.testing`. It ports the Paging 3.5.3
core, Compose front end, and testing helpers, and adds JVM/Android legacy
Paging 2 compatibility (`DataSource`, `ItemKeyedDataSource`,
`PageKeyedDataSource`, `PositionalDataSource`, `PagedList`, `Config`,
`Logger`, and `DataSource.Factory.asPagingSourceFactory()`) plus the
Executor-based `PagingDataTransforms` overloads. The legacy Java-compatible
mapping members use `androidx.arch.core.util.Function` from
`androidx.arch.core:core-common` on JVM/Android; consumers must configure the
Google Maven repository (`google()`) to resolve it. RecyclerView `paging-runtime`
and RxJava adapters remain omitted because Compencil does not ship those
ecosystems.
Utility modules use the core KMP convention plugin. Utility artifacts are
versioned independently from the core library through the type-safe catalog
entries `navigationUtilities`, `koinUtilities`, `coilUtilities`, and
`pagingUtilities`; the convention applies Maven publishing to every utility
library module. Koin 4.2.2 is ported to the full Compencil
target matrix, including `wasmWasi` and Android Native; WASI uses
a local single-thread lock/thread-local fallback and Android Native uses the
native stately-backed actuals. The Coil 3.7 port uses ThorVG on JVM,
Android, native and WasmJS, and the browser canvas API on JS; `wasmWasi`,
`tvosX64` and `watchosArm32` compile without a default raster decoder. Network
APIs, `NetworkFetcher`, `DiskCache`, and `CacheStrategy` are bundled, but
concrete HTTP transports (Ktor, OkHttp, etc.) are not; applications provide a
`NetworkClient`. Disk cache uses `kotlinx-io` on JVM, Android, every
Kotlin/Native target, and Node.js; WASM and browser JavaScript intentionally
return "unsupported" because they have no synchronous file-system contract.
Utility modules are excluded from the core release verifier and publication
commands.

Architecture, platform evidence, and decisions live in:

- [`ARCHITECTURE.md`](ARCHITECTURE.md)
- [`PLATFORM_MATRIX.md`](PLATFORM_MATRIX.md)
- [`docs/DECISIONS.md`](docs/DECISIONS.md)
- [`docs/RELEASE_QUALIFICATION.md`](docs/RELEASE_QUALIFICATION.md)
- [`docs/RELEASING.md`](docs/RELEASING.md)

## User documentation

The public guide lives in `document/` and uses VitePress 2
(`2.0.0-alpha.21`). English is the default locale; Chinese pages mirror the
English tree under `zh/`. Keep this guide user-facing: installation, API usage,
components, animation, across-platform guidance, and FAQ. Do not put release,
CI, benchmark-lab, or contributor build instructions in it; those belong here.
The canonical logo is `compencil.svg` at the repository root; keep
`document/public/compencil.svg` in sync for the VitePress favicon and hero.

```bash
cd document
npm install
npm run dev        # local preview
npm run build      # production build into .vitepress/dist
npm run preview    # serve the production build
```

## Build and test

```bash
./gradlew jvmTest                                   # all JVM unit, layout, renderer and screenshot tests
./gradlew :compiler-contract:test                   # valid and invalid compiler fixtures, including retained UI replay
./gradlew apiCheck                                  # binary API dumps for every library module
./gradlew :samples:material:compileKotlinJs :samples:fluent:compileKotlinJs
./gradlew :samples:material:compileKotlinWasmJs :samples:fluent:compileKotlinWasmJs
./gradlew :ui:compileKotlinMacosArm64               # Native compile check
./gradlew :thorvg:connectedAndroidDeviceTest        # Android HarfBuzz device test
./gradlew :samples:material:macosArm64Test          # macOS native gallery + HarfBuzz text test
./gradlew :platform-sdl:buildHostJni                # JVM host JNI library (CMake + JDK)
./gradlew :platform-sdl:buildAndroidJni             # Android JNI libraries (NDK + CMake)
./gradlew :utilities:navigation:navigation-benchmark:benchmark \
  -Pwarmup=20 -Psamples=100                         # Navigation composition benchmark
./gradlew :utilities:koin:koin-benchmark:benchmark \
  -Pwarmup=20 -Psamples=100                         # Koin resolution and composition benchmark
./gradlew :benchmarks:compencil:graphicsModifiers \
  -Pwarmup=120 -Psamples=600 -Pcount=64             # Animated graphics modifiers (-Pheadless=true for offscreen)
./gradlew :benchmarks:compencil:offscreen \
  -Pwarmup=20 -Psamples=60 -Pwidth=640 -Pheight=360 \
  -PcpuWidth=320 -PcpuHeight=180                    # Offscreen pool/CPU/OpenGL benchmark
./gradlew :benchmarks:compencil:jsBrowserTest \
  :benchmarks:compencil:wasmJsBrowserTest           # Browser bouncing-squares tests
./gradlew :benchmarks:mvvm:benchmark \
  -Pwarmup=20 -Psamples=100                         # ViewModel/SavedStateHandle/Lifecycle MVVM benchmark
./gradlew :benchmarks:material3-benchmark:benchmark \
  -Pscenario=SC-001 -Pframes=300 -Pgate=true        # Material 3 scrolling stress benchmark (JVM CLI)
./gradlew :benchmarks:material3-benchmark:jvmTest \
  :benchmarks:material3-benchmark:macosArm64Test     # Material 3 benchmark engine/page/CLI tests
ANDROID_SERIAL=<device-serial> ./gradlew :benchmarks:material3-benchmark:connectedAndroidDeviceTest \
                                                     # Material 3 real Android SDL device benchmark
./gradlew :benchmarks:fluent-benchmark:benchmark \
  -Pscenario=SC-001 -Pframes=300 -Pgate=true        # Fluent 2 scrolling stress benchmark (JVM CLI)
./gradlew :benchmarks:fluent-benchmark:jvmTest \
  :benchmarks:fluent-benchmark:macosArm64Test       # Fluent 2 benchmark engine/page/CLI tests
ANDROID_SERIAL=<device-serial> ./gradlew :benchmarks:fluent-benchmark:connectedAndroidDeviceTest \
                                                     # Fluent 2 real Android SDL device benchmark
./gradlew :benchmarks:compencil:linkLayoutReleaseExecutableMacosArm64 \
  :benchmarks:compencil:linkBackDispatchReleaseExecutableMacosArm64 \
  :benchmarks:compencil:linkPerformanceGateReleaseExecutableMacosArm64 \
  :benchmarks:compencil:linkOffscreenReleaseExecutableMacosArm64 \
  :benchmarks:compencil:linkScenariosReleaseExecutableMacosArm64 \
  :benchmarks:mvvm:linkMvvmReleaseExecutableMacosArm64
```

Release verifier:

```bash
./gradlew jvmTest :compiler-contract:test apiCheck \
  :benchmarks:compencil:performanceGate \
  :platform-web:wasmJsBrowserTest \
  :runtime:wasmWasiNodeTest :renderer:wasmWasiNodeTest
```

The JVM gallery and tests package the host `compencil_jni` library from
`platform-sdl/native`; Android packages all four ABIs as `jniLibs`. Native
targets use Kotlin/Native cinterop and do not depend on JNI or JNA.
`benchmarks:compencil` and `benchmarks:mvvm` are Kotlin Multiplatform modules
with a JVM target and `macosArm64`, `macosX64`, `linuxX64`, `linuxArm64`, and
`mingwX64` native targets. `benchmarks:material3-benchmark` and `benchmarks:fluent-benchmark` target the
JVM, desktop Native, and Android: their shared headless runners are available
as JVM and Native CLI executables, and `AndroidMaterialBenchmarkActivity` and
`AndroidFluentBenchmarkActivity` run the same page set on a real Android SDL
window under `connectedAndroidDeviceTest`. See `benchmarks/README.md` for
commands and the measurement contract. `benchmarks:compencil` also has JS and WasmJS
browser targets; the shared bouncing-squares simulation and canvas live in
`commonMain`, SDL windowed benchmarks live in shared `sdlMain` for JVM/native,
and the browser host lives in `browserMain` for JS/WasmJS. Desktop native
executables cover layout, back-dispatch, performance-gate, offscreen,
bouncing-squares, bouncing-components, graphics-modifiers, window-frames, and
scenarios; JS and WasmJS browser distributions provide the bouncing-squares
benchmark through `platform-web`. On a non-macOS host replace
`MacosArm64`/`macosArm64` with the host target in the link/run task names.

JVM, Android, and Kotlin/Native text use
`cn.enaium.harfbuzz:harfbuzz-kmp:1.0.0-fixed.15.2.0` from Maven Central. No
manual `publishToMavenLocal` step is required for normal builds. Android Native
loads one large CJK/Latin system face first and adds a Latin plus CJK fallback
only when needed; the color-emoji face stays lazy. Its Activity exports display
density, font scale, and window/IME/cutout insets before and during SDL.
The Material screenshot tests write images to
`samples/material/build/screenshots/`,
`utilities/koin/koin-sample/build/screenshots/`, and
`utilities/paging/paging-sample/build/screenshots/`.

Android Native sample APKs are built with the normal Android tasks
(`:samples:material:android:assembleDebug`, and the equivalent tasks for
`fluent`, `tiny`, `navigation-sample`, `koin-sample`, `coil-sample`, and
`paging-sample`). The four Android Native targets and the `libmain.so`
packaging are configured directly in each sample's build files; there is no custom Android Native Gradle
plugin. Each APK embeds `libmain.so` for all four Android ABIs, requires API 26,
and can be launched through
`cn.enaium.compencil.platform.sdl.CompencilNativeActivity`. The host forwards
system Back through the sample's JNI entry point into `SdlApplication` on a
worker thread with a timeout before falling back to Android's default behavior.
Use `bundleRelease` for distribution; the AAB splits the four native ABIs,
while debug APKs intentionally carry all four for adb testing.

## Runtime and UI notes

- The Kotlin 2.4.21 compiler plugin checks composable call contexts and groups
  calls by source location. Eligible scalar-input functions get restart scopes.
- `rememberSaveable` restores fields by composition position or explicit key.
  `Composition` and `UiComposition` expose a registry for saving an entire tree.
- The Paging Compose front end drains presenter changes through a frame-confined
  `FrameUiDispatcher`; direct `PagingDataPresenter` consumers must pass a context
  confined to their UI thread on hosts that do not provide `Dispatchers.Main`.
- On Linux, Windows and Android Native, `platform-sdl` installs an SDL-loop-backed
  `Dispatchers.Main` (`Main.immediate` executes inline on the loop thread) and
  pumps it from `SdlApplication` and `SdlWindowHost`. Apple native targets keep
  the Darwin main queue dispatcher.
- The UI tree owns measure/place/draw passes, modifiers, pointer input, focus,
  keyboard input, text input, scrolling, nested-scroll propagation, and a
  semantics tree.
- Lazy lists and grids use item intervals, stable keys, measured extents,
  direction-aware prefetch, and frame-clock flings. Keyed items retain saveable
  state through eviction and regrouping.
- `FlowRow` and `FlowColumn` provide wrapping layouts for tags, chips, and
  toolbars, including per-item cross-axis alignment.
- Back handling is window-scoped through `BackDispatcher`/`BackHandler`, with
  modal priority, composition cleanup, asynchronous delivery onto the SDL loop,
  and a `PredictiveBackHandler` event protocol. Android JVM forwards API 34
  predictive phases through `OnBackAnimationCallback`; Android Native samples
  export `nativeBack` and `nativeBackPhase` JNI entries and
  `CompencilNativeActivity` forwards start/progress/cancel/commit phases.
  `WebApplicationHost` installs a popstate guard so browser history back reaches
  the dispatcher before history exits; desktop Escape uses the same dispatcher.
- Android Native persists instance state across process death.
  `CompencilNativeActivity` writes a portable snapshot to the app cache and puts
  the bytes into the Activity Bundle; samples restore that snapshot before
  constructing `SdlApplication`. The snapshot combines
  `SavedStateRegistry` providers (including `SavedStateHandle`) with
  `rememberSaveable` fields, and `rememberSaveable` state is restored into the
  new composition.
- MVVM lifecycle: `viewModel()` resolves per `LocalViewModelStoreOwner`, which
  `UiComposition` also exposes through `LocalHostDefaultProvider`; the default
  Navigation `NavDisplay` entry decorators scope `ViewModelStore`,
  `SavedStateRegistry`, and an entry `LifecycleOwner` (capped by overlay and
  back-stack state) per `NavEntry.contentKey` and clear them on pop. Android
  hosts supply `APPLICATION_KEY` through `SdlApplicationActivity` and persist
  composition/ViewModel saved state through `onSaveInstanceState`;
  `SdlSavedStateStore` optionally automates desktop/native host capture. The
  lifecycle package includes nested `Lifecycle.State`/`Event`, `currentStateFlow`,
  await/drop-unless helpers, and `rememberLifecycleOwner`; `lifecycleScope`,
  `flowWithLifecycle`, `SavedStateHandle.saveable`, and serialization `saved`
  delegates are available from `lifecycle-viewmodel`.
- Accessibility fallback bridges retain the semantics tree; hosts with a native
  bridge publish it to Web DOM (JS/Wasm), SDL Wasm DOM, Android JVM virtual
  nodes, macOS AppKit, and iOS/tvOS UIKit. Android Native serializes its tree to
  a snapshot file consumed by `CompencilNativeActivity`'s virtual node overlay
  and routes actions back by node id. JVM desktop projects the tree through the
  JDK `javax.accessibility` API (`JvmAccessibilityBridge`); native Linux/Windows
  use `NativeDesktopAccessibilityBridge` to publish the same snapshot and poll
  action files (`COMPENCIL_ACCESSIBILITY_PATH`,
  `COMPENCIL_ACCESSIBILITY_ACTION_PATH`), leaving only the host AT-SPI/UIA
  adapter and hardware validation external.
- Mutable snapshots accept an optional `SnapshotConflictResolver`;
  `SnapshotConflictResolvers` provides strict, keep-current, accept-proposed,
  and collection-merging policies. Reads capture their base version under the
  snapshot write lock so concurrent writers cannot lose a committed update.
- Navigation includes portable dynamic-feature resolvers, `removeAllResults`,
  `SceneInfo.title`/`url`, `predictivePopTransformSpec`, and SDL/Web edge-swipe
  predictive back gestures. Resource codegen (`ResourceCodegen`) and Koin
  definition codegen (`KoinCodegen`) are explicit portable tools; Coil's browser
  and WASM `DiskCache` uses `KeyValueDiskCache` backed by `localStorage` or
  memory.
- The compiler instruments top-level `Unit` composables with immutable scalar
  inputs using restart scopes and input matching, so unchanged scalar inputs can
  skip recomposition. Sealed types whose subclasses are final/object and expose
  stable properties are inferred stable; richer inputs run on their owning
  scope's recomposition.
- Platform and native driver tests vary by host; `PLATFORM_MATRIX.md` is the
  source of truth for runtime, window, GPU, text, and accessibility evidence.

## Rendering and platform status

- SDL desktops submit display lists through Vulkan or Metal device command
  buffers, desktop OpenGL, or GLES 3. Auto prefers Metal on Apple platforms
  and Vulkan elsewhere. OpenGL batches generic instance draws up to 96 per
  call with a 192-vec4 uniform table. The reference software renderer is
  selectable.
- JS and browser Wasm share WebGPU, WebGL2, and Canvas 2D software presentation.
  Browser controls expose DOM accessibility and IME composition; SDL Wasm
  publishes a DOM accessibility layer and captures DOM composition events over
  its canvas. Native Apple SDL windows expose AppKit or UIKit elements.
- `SdlApplication.activeRendererName` identifies the selected desktop renderer.
  The browser input canvas exposes `data-compencil-renderer`.
- Windows x64 and Linux x64 now have native runtime, window, and GPU evidence
  (see `PLATFORM_MATRIX.md`); iOS-device, tvOS, and watchOS are compile-level
  only. Android JVM and Android Native have real-window evidence. The Material,
  Fluent, tiny, navigation, Koin, and Coil Android Native samples launched on an
  API 36 arm64 device at 480 dpi; system fonts, real density, live font scale,
  IME insets and focused-field scrolling, system Back, gallery rendering, and
  sample interactions were exercised, and all eight sample builds export the
  accessibility JNI entries. CJK and color-emoji fallbacks are configured but
  were not visually exercised. Android Native requires API 26. The exact
  SDL_GPU backend selected by Auto was not instrumented, so Android GPU claims
  remain in `PLATFORM_MATRIX.md`.

## CI and release engineering

GitHub Actions runs three manual/automatic workflows:

- `.github/workflows/docs.yml` builds the bilingual VitePress guide and deploys
  it to `gh-pages` on pushes that touch `document/` or the workflow.
- `.github/workflows/test.yml` (`Test`, manual `workflow_dispatch`) has a
  Linux `verify` job for `jvmTest`, `:compiler-contract:test`, `apiCheck`,
  `:benchmarks:compencil:performanceGate`,
  Android sample debug builds, JS/Wasm browser distributions, and targeted WASI
  checks. Its macOS `publish-local` job (currently on `macos-15-intel` while
  hosted arm64 capacity is constrained) compiles iOS/Linux/Windows sample
  targets, links macOS distributions, signs and publishes the core libraries
  and standalone compiler to Maven Local, and resolves a separate BOM consumer.
  Utilities are excluded with `ORG_GRADLE_PROJECT_compencilUtilities=false`.
- `.github/workflows/publish.yml` (`Publish`, manual `workflow_dispatch`) uploads
  and automatically releases the core library modules and
  `compencil-compiler` to Maven Central. It does not publish utilities, the
  Gradle plugin, samples, or benchmarks.

The workflows use the repository secrets `MAVEN_CENTRAL_USERNAME`,
`MAVEN_CENTRAL_PASSWORD`, `SIGNING_KEY`, `SIGNING_KEY_ID`, and
`SIGNING_PASSWORD`. Trigger them with `gh workflow run test.yml` and
`gh workflow run publish.yml` on `main` after the release-candidate tree is
pushed.

Run the release verifier locally before or without Actions:

```bash
./gradlew jvmTest :compiler-contract:test apiCheck \
  :benchmarks:compencil:performanceGate \
  :platform-web:wasmJsBrowserTest \
  :runtime:wasmWasiNodeTest :renderer:wasmWasiNodeTest
```

Manual publication fallback after local verification:

```bash
./gradlew publishToMavenCentral
./gradlew -p compiler publishToMavenCentral
```

Gradle Plugin Portal publication and utility publications are independent and
outside the Test/Publish workflows. Publish the compiler artifact first, then
the compiler Gradle plugin. Internal `kmp` and `publish` conventions live in
`buildSrc` and are not published:

```bash
./gradlew -p build-logic validatePlugins
./gradlew -p build-logic publishPlugins --validate-only
./gradlew -p build-logic publishPlugins
```

See [`docs/RELEASING.md`](docs/RELEASING.md) for signing, staging, and Central
Portal details. Never print signing keys, passwords, or tokens.

## Release status and remaining gates

Latest developer-preview release: **0.1.7** (not production-ready). The current
version catalog is core/compiler `0.1.7`, Gradle plugin `0.1.1`, utilities
`navigationUtilities = 0.1.3`, `koinUtilities = 0.1.1`,
`coilUtilities = 0.1.2`, and `pagingUtilities = 0.1.1`. The 0.1.7 status
addendum in `docs/RELEASE_QUALIFICATION.md` and the current release notes
(`docs/RELEASE_NOTES_0.1.7.md`) are the evidence base; the compatibility matrix
is [`docs/COMPATIBILITY.md`](docs/COMPATIBILITY.md). The 0.1.6 and earlier
qualification records and release notes remain historical evidence. The current
tree adds Material 3 and Fluent 2 scrolling stress benchmark suites, draw-phase
overlay and control animations with state-backed popup anchoring, SDL_GPU
uniform-scale fast paths and lazy pipeline startup, and native Linux x64 and
Windows x64 benchmark evidence.

Before a stable/production release:

1. Verify a signed Central upload from a separate consuming build.
2. Qualify cross-thread snapshot mutation and long-running stress behavior.
3. Measure the 5k offscreen render gap, long-running allocation, GC, and
   GPU-resource behavior against the release gate.
4. Complete Windows/Linux input-interaction validation and iOS-device/tvOS/watchOS hardware verification.
5. Keep the versioned Compose API/component compatibility matrix current.

Known gaps: complete Material/Fluent conformance and exhaustive parameter
parity; grid/staggered nested-scroll prefetch scheduling; bundled Linux AT-SPI
and Windows UIA adapters and hardware screen-reader validation; Windows/Linux
input injection and iOS-device/tvOS/watchOS hardware verification; full GPU
memory/VRAM soaks and fractional-scale Wayland OpenGL performance; release
provenance. Fixed-function per-draw blend modes run on SDL GPU, OpenGL, WebGL2,
and WebGPU; non-separable blend modes run through isolated source layers and
premultiplied GPU blend shaders on all four backends (software reference as
parity oracle/fallback); SDL/OpenGL/WebGL2/WebGPU run progressive blur with
multi-stop gradients and grain (anisotropic blur up to 32px per axis with
Repeat/Mirror wrapping; >32px stays on the CPU fallback). COLR paint groups
render as isolated layers
in the color-glyph rasterizer. Offscreen external frames use OpenGL
texture/FBO slots with per-slot fences on the GPU path; macOS Native decodes
Metal textures through a blit readback (`MetalExternalFrameTest`), while
Vulkan/D3D11 handles remain descriptors because SDL_GPU has no public
external-texture import. OpenGL and SDL_GPU (Vulkan/Metal) convert YUV/HDR external frames in-shader;
Web uses the CPU conversion path and `ExternalImageProvider`. Browser
DOM media uploads directly to WebGL2/WebGPU textures when a GPU backend is active. The bounded 5,000-square soak reports
heap/direct/resident memory, GC, and frame/paint jitter (`:benchmarks:compencil:soak`),
the real-window GPU soak adds renderer recovery and presentation stats
(`:benchmarks:compencil:soakWindow`), and `:benchmarks:compencil:snapshotStress`
exercises concurrent collection merges. Browser WebGPU benchmark execution
depends on the headless host's adapter availability and otherwise falls back to
WebGL2/software; a GPU-enabled Chrome launcher exercised 5,000 WebGPU squares at
16.6–16.7 ms intervals on Apple M5. Software/OpenGL fallback paths remain slower
than SDL_GPU Vulkan on high-overdraw workloads.

## Benchmarks

`python3 benchmarks/compare.py` builds Compencil/JVM and GPUI, validates the
same checkerboard geometry and colors, and times CPU layout. On one Apple M5
run with 192 rectangles and 101 retained samples, median times were 127.041 µs
for Compencil and 120.042 µs for GPUI. The timer ends before painting or
presentation. [Raw samples and environment](benchmarks/apple-m5-layout.json)

`python3 benchmarks/window_frames.py` runs the same scrolling checkerboard in
two finite Metal windows and measures animation callback intervals. On a 60 Hz
Apple M5 display, 11 post-warmup intervals had medians of 16.693 ms for
Compencil and 16.638 ms for GPUI. P95 was 30.558 ms and 17.168 ms respectively.
[Raw intervals and environment](benchmarks/apple-m5-window.json)

`python3 benchmarks/bouncing_squares.py` builds a Kotlin/Native release
executable and runs 5,000 deterministically moving, edge-bouncing rectangles in
both frameworks. On an Apple M5 with the display awake, 1,200-frame
Kotlin/Native runs produced:

| Rectangles | Runtime | Median | P95 | P99 | Max | Canvas paint median |
| ---: | --- | ---: | ---: | ---: | ---: | ---: |
| 5,000 | Compencil Kotlin/Native | 16.666 ms | 16.851 ms | 17.319 ms | 40.829 ms | 0.325 ms |
| 5,000 | GPUI | 16.667 ms | 16.726 ms | 17.043 ms | 24.498 ms | 0.682 ms |
| 10,000 | Compencil Kotlin/Native | 16.666 ms | 16.924 ms | 17.823 ms | 33.055 ms | 0.411 ms |
| 10,000 | GPUI | 16.667 ms | 16.903 ms | 18.458 ms | 27.389 ms | 1.014 ms |

Both workloads stayed at 60 Hz. These are callback intervals, not scanout or
photon latency. Full JVM/Vulkan/Metal artifacts and historical runs are under
`benchmarks/`.

`./gradlew :benchmarks:compencil:performanceGate` runs the headless
composition/render gate for 192 animated cards and fails when the median frame
exceeds 16 ms or p95 exceeds 32 ms; `-PgateMedianMs`/`-PgateP95Ms` override the
budgets. The gate verifies every simulated frame actually recomposes and
produces 192 solid-card commands before timing it. The compatible native gate
is `:benchmarks:compencil:runPerformanceGateReleaseExecutableMacosArm64` (or
the host target equivalent). See `benchmarks/README.md`
for the reported numbers and the measurement contract.

`python3 benchmarks/scenarios.py` runs the multi-scenario suite
(`layout`, `effects`, `text`, `shapes`, `lazy`) against equivalent GPUI 0.3.0
scenes and writes per-sample JSON plus median/p95/p99 comparisons. It compares
Compencil's front-end stage with GPUI's manual `Window::draw` scene build and
reports Compencil's SDL_GPU draw separately because GPUI's manual draw does not
present. On the latest Apple M5 run (60 warmup / 180 samples), Compencil's
front-end medians were 0.61x, 0.47x, 0.82x, 0.26x, and 0.64x of GPUI scene time
for `layout`, `effects`, `text`, `shapes`, and `lazy` respectively. See
`benchmarks/README.md` for the measurement contract and scenario definitions;
the current report is `benchmarks/apple-m5-scenarios.json`.

`./gradlew :benchmarks:compencil:offscreen` checks frame-pool, UI display-list,
CPU fallback, and OpenGL zero-copy external-frame paths on JVM and desktop
native; `jsBrowserTest`/`wasmJsBrowserTest` cover the browser bouncing-squares
host. On Chrome 159 headless with WebGL2, 5,000 and 10,000 squares ran at
60 Hz for both JS and WasmJS, while software fallback was substantially slower;
the browser query parameters, output fields, and measurements are documented
in `benchmarks/README.md`. Headless Chrome has no `navigator.gpu`, so WebGPU
benchmark execution remains unverified there.

## Window and GPU scheduling

`SdlApplication` raises a newly shown window, pauses frame production when the
window is hidden, minimized or fully occluded, and caps a visible but unfocused
window at 30 Hz. The cap is configurable through
`SdlApplication(..., unfocusedRefreshRate = ...)`.

On an Apple M5 with 10,000 rectangles:

| State | Compencil | GPUI |
| --- | --- | --- |
| Focused | 60 Hz, system GPU utilization ~34-36% | 60 Hz, ~32% |
| Visible, unfocused | 30 Hz (33.33 ms median) | 30 Hz (33.32 ms) |
| Minimized | frame production paused | frame callbacks paused |

Opaque solid rectangles are batched into an instance vertex buffer and use a
non-blending pipeline. Solid rounded fills and text/image masks use dedicated
instance pipelines with analytic distance-field clipping. General paths support
nested arbitrary-path clips in the fragment shader; `graphicsLayer` captures
subtree commands into an offscreen texture with an optional GPU blur pass.

Android IME benchmarks, Vulkan/Metal comparisons, and system GPU measurements
are retained in `README` history and under `benchmarks/`; treat them as
historical evidence unless re-run on the current commit.

## Dependencies and roadmap

- [sdl-kmp](https://github.com/Enaium/sdl-kmp): SDL3 bindings for JVM, Native,
  Android, and Wasm.
- [thorvg-kmp](https://github.com/Enaium/thorvg-kmp): ThorVG bindings for
  vector graphics and font/text rendering.

Roadmap:

1. Extend compiler stability inference to additional composable parameter types.
2. Extend native input-method and screen-reader coverage across operating systems.
3. Expand complex-script editing, font fallback, and per-device validation.
4. Stabilize the public API and publishing coordinates.
