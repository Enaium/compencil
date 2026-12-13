# Compencil

**A GPU-first, Compose-style declarative UI framework for Kotlin Multiplatform.**

Compencil is an independent UI toolkit — not a repackaging of Jetpack Compose. It
owns its declarative runtime, snapshot state, composition tree, layout system,
input dispatcher, display list, renderers, and design systems. SDL3 provides the
window and input substrate; ThorVG provides vector assets and real-font text.
There is no Skia dependency.

| Material Gallery | Fluent Gallery |
| --- | --- |
| ![Material 3 gallery](docs/images/material3.png) | ![Fluent 2 gallery](docs/images/fluent2.png) |

The Material Gallery covers Material 3 components, foundation layouts, and
animation. Filter by category or search for a Kotlin API such as
`OutlinedTextField` or `LazyHorizontalGrid` to open its interactive example.

The Fluent Gallery has its own component directory, interactive samples,
Kotlin API notes, and a reference for the active theme's colors, typography,
and spacing. Its layout follows the
[Fluent 2 component site](https://fluent2.microsoft.design/components/web/react).

## Status

The repository currently delivers a complete end-to-end vertical slice at
version `0.1.0`:

- Kotlin `2.4.21`, Gradle `9.9.3`.
- The SDL gallery runs on macOS and links for macOS arm64/x64, Linux arm64/x64,
  and Windows x64. Both production browser targets run in Chromium. WASI runs
  headless runtime and renderer tests. The platform matrix lists Android and
  Apple mobile coverage by target.
- The Kotlin 2.4.21 compiler plugin checks composable call contexts and groups
  calls by source location. Eligible scalar-input functions get restart scopes.
  The UI can skip unchanged siblings while retaining their emitted nodes.
- `rememberSaveable` restores fields by composition position or explicit key.
  `Composition` and `UiComposition` expose a registry for saving an entire tree.
- Retained UI tree, measure/place/draw passes, modifiers, pointer input, focus,
  keyboard input, text input, scrolling, nested scroll propagation, and a
  semantics tree.
- `LazyColumn`, `LazyRow`, `LazyVerticalGrid`, `LazyHorizontalGrid`,
  `LazyVerticalStaggeredGrid`, and `LazyHorizontalStaggeredGrid` use item
  intervals, stable keys, measured extents, direction-aware prefetch, and
  frame-clock flings. Grids support fixed and adaptive lanes and item spans.
  Keyed items retain their saveable state through eviction and grid regrouping.
- `FlowRow` and `FlowColumn` wrapping layouts for tags, chips, and toolbars.
- Window-scoped `BackDispatcher` and `BackHandler` with modal priority,
  composition-lifecycle cleanup, platform back bridges, and a reserved
  predictive-back event protocol. Escape and Android system back share it;
  browser history stays a separate platform concern.
- SDL desktops submit display lists through Vulkan or Metal device command
  buffers, desktop OpenGL, or GLES 3. Auto tries Vulkan first. The reference
  software renderer is also selectable.
- JS and browser Wasm share WebGPU, WebGL2, and Canvas 2D software presentation.
  Browser text uses installed fonts for shaping and fallback. Browser controls
  expose DOM accessibility and IME composition. Native Apple SDL windows expose
  AppKit or UIKit elements. See the platform matrix for runtime verification.
- Material 3 and Fluent 2 component bases, light and dark themes.
  Material 3 now includes `Surface`, `Scaffold`, `ListItem`, `Dialog`,
  `AlertDialog`, `Snackbar`, and a themed `SnackbarHostState` in addition to its
  inputs, cards, app bars, and navigation components.
- `updateTransition` coordinates float, integer, color, and dp properties.
  `Modifier.animateContentSize` animates the dimensions reported to the parent.
  The animation module also provides `AnimatedVisibility`, `Crossfade`,
  `animate*AsState`, and `AnimatableFloat`.
- Bitmap text everywhere, plus an injectable ThorVG real-font text engine with
  CJK coverage when the supplied font covers it.
- SVG/Lottie rendering through `thorvg-kmp`.

### Current coverage limits

- The compiler skips top-level `Unit` composables with immutable scalar inputs.
  Functions with richer inputs still run on their owning scope's recomposition.
- JVM and native desktop complex-script shaping use HarfBuzz; Android JVM exposes the same engine as an opt-in (`loadAndroidHarfBuzzTextEngine`) while keeping the platform text engine as default; iOS uses platform shaping. Color emoji are carried in a separate RGBA text layer and are no longer tinted by the label color.
- Platform services and native driver tests vary by host. The platform matrix
  records device readbacks, executable links, and platform accessibility coverage.

The `0.1.0` release verdict, remaining gates, and benchmark evidence are in
[`docs/RELEASE_QUALIFICATION.md`](docs/RELEASE_QUALIFICATION.md). Staging and
signing and Maven Central steps are in [`docs/RELEASING.md`](docs/RELEASING.md).
Gradle plugins are prepared for the official Gradle Plugin Portal under
`cn.enaium.compencil.compiler` and `cn.enaium.compencil.kmp`.

## Modules

| Module | Responsibility |
| --- | --- |
| `geometry` | `Dp`, `Sp`, `Color`, `Offset`, `Size`, `Rect`, `CornerRadius`, `Matrix`, density and layout direction |
| `runtime` | Snapshot state, composer/scope table, recomposer, effects, derived state, composition locals, frame clock |
| `compiler` | K2 IR lowering, composable diagnostics, and the `cn.enaium.compencil.compiler` Gradle plugin |
| `graphics` | Display list and commands, paths, brushes, images, text layout contracts |
| `renderer` | Renderer interface and software rasterizer |
| `ui` | Retained tree, layout policies, modifiers, drawing, input, focus, semantics, UI composition |
| `foundation` | Flow and virtualized layouts, spans, drag and wheel scrolling, flings, and icons |
| `animation` | Transition state, animated layout size, visibility, crossfades, easing and value animations |
| `material3` | Material 3 tokens, themes, and components |
| `fluent2` | Fluent 2 tokens, themes, and components |
| `platform` | Platform contracts and window configuration |
| `platform-sdl` | SDL3 window, input, accessibility, JNI host bridge, and Vulkan, OpenGL, GLES, Metal, and software presentation |
| `platform-web` | Browser input, accessibility, text, WebGPU, WebGL2, and software presentation for JS and Wasm |
| `thorvg` | ThorVG bridge for SVG, Lottie, and real-font text |
| `testing` | Shared test utilities |
| `samples:material` | Material 3 component gallery, foundation examples, and screenshot fixtures |
| `samples:fluent` | Fluent 2 component gallery, interactive examples, and style reference |

## Quick start

```kotlin
import cn.enaium.compencil.foundation.*
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.material3.*
import cn.enaium.compencil.runtime.*
import cn.enaium.compencil.ui.*

@Composable
fun App() {
    var count by remember { mutableStateOf(0) }
    MaterialTheme {
        Column(
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            verticalArrangement = VerticalArrangement.spacedBy(12.dp),
        ) {
            Text("Compencil", style = MaterialTheme.typography.headlineMedium)
            Text("Count: $count", style = MaterialTheme.typography.bodyLarge)
            Button(onClick = { count++ }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Increment")
            }
        }
    }
}
```

Use a stable item key for editable rows. The same key restores the draft when
the row returns to the viewport. To recreate a whole composition, pass
`SaveableStateRegistry(previous.saveableStateRegistry.performSave())` as the
new composition's `saveableStateRegistry`.

```kotlin
LazyColumn(Modifier.fillMaxSize()) {
    items(10_000, key = { it }) { index ->
        var draft by rememberSaveable { mutableStateOf("") }
        TextField(value = draft, onValueChange = { draft = it }, label = "Row $index")
    }
}
```

Launch the Material Gallery with its Kotlin Multiplatform JVM task.

```bash
./gradlew :samples:material:runJvm
```

Launch the dedicated Fluent 2 Gallery in its own SDL window.

```bash
./gradlew :samples:fluent:runJvm
```

Both macOS launchers supply `-XstartOnFirstThread` for SDL's Cocoa window.

The JVM and Kotlin/Native desktop galleries load the same system font through
`loadDesktopTextEngine()`. Both try Arial Unicode on macOS, DejaVu Sans on
Linux, and Arial on Windows before trying other installed faces. If none loads,
both use the bundled bitmap font. Applications can also supply their own bytes
to `ThorVgTextEngine` and provide it through `LocalTextEngine`.

For a native desktop executable:

```bash
./gradlew :samples:material:linkDebugExecutableMacosArm64 :samples:fluent:linkDebugExecutableMacosArm64
./samples/material/build/bin/macosArm64/debugExecutable/material.kexe
./samples/fluent/build/bin/macosArm64/debugExecutable/fluent.kexe
```

The same native entry point builds for `macosX64`, `linuxArm64`, `linuxX64`,
and `mingwX64`. The core libraries also target WASI for headless workloads.

Run a browser gallery by choosing its sample and Kotlin target.

```bash
./gradlew :samples:material:jsBrowserDevelopmentRun
./gradlew :samples:material:wasmJsBrowserDevelopmentRun
./gradlew :samples:fluent:jsBrowserDevelopmentRun
./gradlew :samples:fluent:wasmJsBrowserDevelopmentRun
```

## Building and testing

```bash
./gradlew jvmTest                                   # all JVM unit, layout, renderer and screenshot tests
./gradlew :compiler-contract:test                   # valid and invalid compiler fixtures, including retained UI replay
./gradlew :samples:material:compileKotlinJs :samples:fluent:compileKotlinJs
./gradlew :samples:material:compileKotlinWasmJs :samples:fluent:compileKotlinWasmJs
./gradlew :ui:compileKotlinMacosArm64               # Native compile check
./gradlew :thorvg:connectedAndroidDeviceTest        # Android HarfBuzz device test
./gradlew :samples:material:macosArm64Test          # macOS native gallery + HarfBuzz text test
./gradlew :platform-sdl:buildHostJni                # JVM host JNI library (CMake + JDK)
./gradlew :platform-sdl:buildAndroidJni             # Android JNI libraries (NDK + CMake)
```

The JVM gallery and tests package the host `compencil_jni` library from
`platform-sdl/native`; Android packages all four ABIs as `jniLibs`. The native
targets continue to use Kotlin/Native cinterop and do not depend on JNI or JNA.

JVM, Android JVM and native desktop text use
`cn.enaium.harfbuzz:harfbuzz-kmp:1.0.0-fixed.15.2.0` from Maven Central. No
manual `publishToMavenLocal` step is required.

The Material screenshot tests write images to `samples/material/build/screenshots/`.

## Platform and renderer status

See [PLATFORM_MATRIX.md](PLATFORM_MATRIX.md) for per-target verified status and
[ARCHITECTURE.md](ARCHITECTURE.md) for layering, threading, and rendering
details.

`SdlApplication.activeRendererName` identifies the selected desktop renderer.
The browser input canvas has a `data-compencil-renderer` attribute with the
active presentation backend. Both probes change with fallback.

## Performance

`python3 benchmarks/compare.py` builds Compencil/JVM and GPUI, validates the
same checkerboard geometry and colors, and times CPU layout. On one Apple M5
run with 192 rectangles and 101 retained samples, median times were 127.041 µs
for Compencil and 120.042 µs for GPUI. The timer ends before painting or
presentation. [Raw samples and environment](benchmarks/apple-m5-layout.json)

`python3 benchmarks/window_frames.py` runs the same scrolling checkerboard in
two finite Metal windows and measures intervals between animation callbacks.
The two hosts produced identical RGBA pixels at both scroll offsets. On a 60 Hz
Apple M5 display, 11 post-warmup intervals had medians of 16.693 ms for
Compencil and 16.638 ms for GPUI. P95 was 30.558 ms and 17.168 ms respectively.
The longer repeat ran while the display was asleep and yielded only pixel
captures. The timing samples measure callback cadence. Input-to-display latency
requires separate instrumentation. [Raw intervals and environment](benchmarks/apple-m5-window.json)

The earlier fixed-delay SDL loop recorded a median of 18.103 ms across 101
intervals. The two runs used different warmup and sample counts.
[Fixed-delay baseline](benchmarks/apple-m5-window-fixed-delay.json)

`python3 benchmarks/bouncing_squares.py` builds a Kotlin/Native release
executable and runs 5000 deterministically moving, edge-bouncing rectangles in
both frameworks. The Kotlin/Native path is the default; `--runtime jvm` keeps
the old JVM launcher available. With the display locked, the runner falls back
to render-only frames: update, display-list construction and GPU submission,
followed by one readback that waits for all measured submissions; presentation
and vsync are excluded. The runner switches to real window callback intervals
when the display is awake.

On an Apple M5 with the display awake, 1200-frame Kotlin/Native runs produced:

| Rectangles | Runtime | Median | P95 | P99 | Max | Canvas paint median |
| ---: | --- | ---: | ---: | ---: | ---: | ---: |
| 5,000 | Compencil Kotlin/Native | 16.666 ms | 16.851 ms | 17.319 ms | 40.829 ms | 0.325 ms |
| 5,000 | GPUI | 16.667 ms | 16.726 ms | 17.043 ms | 24.498 ms | 0.682 ms |
| 10,000 | Compencil Kotlin/Native | 16.666 ms | 16.924 ms | 17.823 ms | 33.055 ms | 0.411 ms |
| 10,000 | GPUI | 16.667 ms | 16.903 ms | 18.458 ms | 27.389 ms | 1.014 ms |

Both workloads stayed at 60 Hz. At 10,000 rectangles the Kotlin/Native runner
has a slightly better P99 and a slower single maximum than GPUI; at 5,000 GPUI
has a slightly better P99 and maximum. An earlier 5,000-frame Kotlin/Native run
recorded a single 66.49 ms maximum, so the tail varies between runs. The Canvas
paint path remains faster in Compencil. These are callback intervals, not
scanout or photon latency.
[Native 5k samples](benchmarks/apple-m5-bouncing-native-window.json) ·
[Native 10k samples](benchmarks/apple-m5-bouncing-native-10k-window.json)

The earlier JVM measurements remain in the repository for comparison; they are
not the default benchmark runtime.

### Vulkan backend

The Compencil benchmark can select a renderer with `--backend`. The following
10,000-rectangle result was recorded with the JVM path before the `sdl-kmp`
1.0.17 upgrade. Version 1.0.17 ships Vulkan-enabled macOS JNI and Kotlin/Native
artifacts: the published dependency now initializes `Vulkan (SDL_GPU)` without
a locally rebuilt JNI. This host uses the Homebrew Vulkan loader and MoltenVK
ICD. macOS K/N results above use Metal.

With the same 10,000 rectangles and 1200 real-window frames:

| Metric | Compencil Vulkan | GPUI Metal |
| --- | ---: | ---: |
| Median | 16.666 ms | 16.666 ms |
| P95 | 16.851 ms | 16.735 ms |
| P99 | 17.576 ms | 16.968 ms |
| Maximum | 23.034 ms | 22.578 ms |
| Canvas paint median | 0.181 ms | 1.376 ms |
| System GPU utilization | ~48% | ~32% |

Vulkan stays at 60 Hz but has higher GPU utilization than the Metal fast path,
which is expected from the MoltenVK translation layer. The 1.0.17 dependency no
longer requires the local JNI rebuild used for this historical sample.
[Vulkan real-window samples and environment](benchmarks/apple-m5-bouncing-vulkan-10k-window.json)

### Window and GPU scheduling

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
non-blending pipeline; their fragment cost dropped enough to take focused
system GPU utilization from about 48% to about 34-36%. Solid rounded fills and
text/image masks now use dedicated instance pipelines with analytic distance-field
clipping instead of the four-sample general shader. General paths support nested
arbitrary-path clips in the fragment shader, and `graphicsLayer` captures subtree
commands into an offscreen texture with an optional GPU blur pass. Gradients,
translucent rounded shapes and transformed content keep the general
parameter-table pipeline.
On the Android IME shell (Snapdragon 8s Gen 2, 1220x2542, Vulkan), SurfaceFlinger
recorded an 8.35 ms median present interval (about 120 Hz) immediately after launch
and a 16.71 ms median once the adaptive panel settled at 60 Hz. Before the
specialized pipelines the same screen ran at roughly 393 ms per frame (2.5 Hz).
`AndroidFrameBenchmarkActivity` on the same device (Vulkan, 1220x2542, 600
samples after 120 warm-up frames) recorded median frame intervals of 8.34 ms at
100 squares, 8.29 ms at 2,000, 11.23 ms at 3,000, 17.43 ms at 5,000 and
32.09 ms at 10,000. The 120 Hz cadence therefore holds through about 2,000
squares; heavier counts are frame-time bound rather than throttled by the
frame scheduler.
The GPU percentages were sampled through
`ioreg` `Device Utilization %`; they are system-wide (baseline was about 20-22%)
rather than per-process counters. Metal System Trace confirmed the reduction in
the target process's GPU interval time. Before the focus cap, Compencil stayed
at 60 Hz when unfocused while GPUI already dropped to 30 Hz. While minimized,
Compencil previously kept submitting frames and now stops after the next poll.
During the focused 10k run, system GPU memory in use ranged from roughly
0.3-0.7 GB for Compencil and 0.8-1.3 GB for GPUI, but those values include other
processes.

## Roadmap

1. Extend compiler stability inference to additional composable parameter types.
2. Extend native input-method and screen-reader coverage across operating systems.
3. Expand complex-script editing, font fallback, and per-device validation.
4. Stabilize the public API and publishing coordinates.

## Dependencies

- [sdl-kmp](https://github.com/Enaium/sdl-kmp) — SDL3 bindings for JVM, Native,
  Android, and Wasm.
- [thorvg-kmp](https://github.com/Enaium/thorvg-kmp) — ThorVG bindings for
  vector graphics and font/text rendering.

Both are confined to infrastructure modules; the runtime and UI layers do not
import SDL or ThorVG directly.

## License

MIT. Every Kotlin source file carries the full MIT notice starting at the
copyright line.
