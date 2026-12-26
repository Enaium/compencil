# Compencil Compatibility Matrix

**Reference:** Jetpack Compose 1.13-era public behavior, Material 3, Fluent UI
React v9. Compencil targets behavioral compatibility, not Compose ABI or Skia
rendering.

| Area | Implemented | Automated evidence | Known gaps |
| --- | --- | --- | --- |
| Runtime/composition | Snapshot state, mutable/read-only snapshots with conflict detection, snapshot collections, apply observers, `CompositionContext`, `ControlledComposition`, composition locals/maps, savers, `Recomposer` states, effects, derived state, restart scopes | `runtime` tests including `SnapshotThreadTest`, `RuntimeParityTest`, `SnapshotTest` | One recomposer driver per composition; cross-thread snapshot apply returns `Failure` rather than auto-resolving conflicts |
-| MVVM / Lifecycle ViewModel | `ViewModel`, `ViewModelStore`, `ViewModelProvider` (public constructors and `NewInstanceFactory`), `CreationExtras`, `SavedStateHandle`/registry, `viewModelScope`, `viewModel()`/`viewModelFactory`, `AndroidViewModelFactory` and Android Application extras, `lifecycleScope`, `flowWithLifecycle`, `repeatOnLifecycle`, `collectAsStateWithLifecycle`, lifecycle Compose effects, per-entry Navigation ViewModel/SavedState decorator | `lifecycle-viewmodel` JVM tests, `LifecycleFlowTest`, `ViewModelComposeTest`, `ViewModelStoreProviderTest`, `NavDisplayTest` per-entry isolation/restoration, `SavedStateCodecTest`, Android Bundle transport compile, `SdlNativeMainDispatcherEngineTest`, Android/JVM/Native/Web compilation | Portable `SavedStateCodec` for Native hosts covers primitive/collection values; Android JVM additionally transports Bundle Parcelable/Serializable values; non-JVM no-arg ViewModel creation requires an explicit factory; JVM desktop/Linux/Windows hosts must supply their own persistent state store |
| Compiler | K2 plugin for `@Composable`, restart scopes, stable scalar input matching, composable lambdas, read-only and non-restartable checks, conditional groups | `:compiler-contract:test` including top-level scalar restart/skip parity | Compose compiler IR ABI is intentionally not provided; source compilation uses the Compencil plugin |
| Geometry/layout/UI | `Dp`/`Sp`/`Color`/`Offset`/`Size`/`Rect`/`CornerRadius`/`Matrix`, density/direction, flex/grid/flow/lazy layouts, constraints, modifiers, retained tree, focus, pointer/keyboard/IME, scrolling, nested scroll, semantics, back dispatch, resources | `geometry`, `ui`, `foundation`, `compiler-contract` JVM tests | Some upstream convenience extensions/shape variants are not exhaustive; icons are deliberately outside the core libraries |
| Flow/lazy | `FlowRow` with overflow/approach alignment, `FlowColumn` item alignment, contextual flows, spans, `LazyColumn`/`LazyRow`, lazy grids, staggered grids, pager, sticky headers, prefetch cache window, animated scroll/fling, scrollbar | `FlowTest`, `Lazy*Test`, `PagerTest`, `ScrollTest`, `ParityGapTest` | No standalone full nested-scroll prefetch scheduler; policy remains a bounded cache window |
| Graphics/text | `Path`/`PathNode`/`PathParser`, `ImageVector`/`VectorPainter`, `ImageBitmap`, `Painter`, `Brush`, shaders, `ColorFilter`, `ImageFilter`, `BlendMode`, `PathEffect`, text engines, text layout queries, selection, inline content, HarfBuzz shaping/fallback | `graphics`, `thorvg`, `renderer` tests | Non-source-over per-draw blend modes use the software reference; color-font painting uses color masks rather than full COLR/COLRv1 layer semantics |
| Animation | `Animatable`, transitions, `AnimatedVisibility`, `AnimatedContent`, shared transitions, animated content size, `AnimatedImageVector`, crossfade, spring/keyframe/tween specs | `animation` tests and Material/Fluent motion tests | No guarantee of unlisted Compose experimental APIs; hardware animation timing depends on host frame clock |
| Material 3 | Buttons, chips, cards, text fields, selection controls, sliders, segmented buttons, app bars, navigation rail/bar/drawer/suite, tabs, menus, dropdowns/select, search bars, dialogs, sheets, snackbar, tooltips, carousel, date/date-range/time pickers, swipe-to-dismiss, pull-to-refresh, wavy/loading indicators, expressive tokens/shapes/motion | `material3` JVM/common tests; gallery configuration coverage; Android gallery evidence in platform matrix | Not a pixel-identical Material 3 conformance suite; exhaustive parameter parity remains open; icons are excluded |
| Fluent 2 | Button/compound/split/toggle/icon buttons, field/textarea/search, dropdown/combobox/tag picker/color picker, radio/checkbox/switch/slider/rating/spin button, menu/popover/dialog/teaching popover/toast/tooltip, accordion/breadcrumb/tabs/toolbar/nav/drawer, cards/message bar/avatar/persona/badge/progress/spinner/skeleton/carousel/table/tree/data grid | `fluent2` tests; Fluent gallery evidence in platform matrix | Fluent UI React has a larger optional component surface; compatibility is tracked at the implemented component level, not as a blanket guarantee |
| Platform hosts | SDL3 JVM/Native/Android/Android Native/iOS, Web JS/Wasm, multi-window sessions, clipboard, URI/haptic/view-configuration services, back/predictive back, IME composition, accessibility bridges, live resize, trackpad smoothing | `platform-sdl`, `platform-web` tests, accessibility snapshot codec test; Android/iOS/browser evidence in `PLATFORM_MATRIX.md` | Windows/Linux/iOS-device/tvOS/watchOS hardware runtime remains unverified; JVM desktop/Linux/Windows native accessibility bridges remain in-process; Android Native TalkBack device verification pending |
| Text/i18n | Locale-aware `LocalizedResources`/`ResourceLocale`, fallback chain, `stringResourceOrNull`, HarfBuzz/Android/system/browser text engines, CJK/Latin/emoji fallback, DOM and Wasm SDL composition | `ResourcesTest`, `platform-sdl:wasmJsBrowserTest`, `thorvg` HarfBuzz tests, `platform-web` browser tests | No platform resource-file codegen yet; applications install `LocalResources`/`FontResources` providers |
| Rendering acceptance | Software reference, SDL_GPU Vulkan/Metal, OpenGL/GLES, WebGPU/WebGL2, software blend fallback tests, real-window probes, headless performance gate | `platform-sdl`/`platform-web` renderer tests; `benchmarks:compencil:performanceGate`; `benchmarks/scenarios.py` evidence | GPU shader execution time and scanout/input latency are outside the current headless gate; long soak/GC/VRAM qualification is open |

## Conformance commands

```bash
 ./gradlew :runtime:jvmTest :compiler-contract:test :ui:jvmTest \
   :foundation:jvmTest :graphics:jvmTest :renderer:jvmTest \
   :animation:jvmTest :material3:jvmTest :fluent2:jvmTest \
   :lifecycle-viewmodel:jvmTest :utilities:navigation:navigation-ui:jvmTest \
   :platform-sdl:jvmTest :platform-sdl:wasmJsBrowserTest \
   :platform-web:wasmJsBrowserTest
./gradlew :benchmarks:compencil:performanceGate
```

API signatures are checked with `./gradlew apiCheck`; API dumps live in each
published module under `api/jvm/`.
