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
- `LazyColumn`, `LazyRow`, `LazyVerticalGrid`, and `LazyHorizontalGrid` use item
  intervals, stable keys, measured extents, direction-aware prefetch, and
  frame-clock flings. Grids support fixed and adaptive lanes and item spans.
  Keyed items retain their saveable state through eviction and grid regrouping.
- `FlowRow` and `FlowColumn` wrapping layouts for tags, chips, and toolbars.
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
- Complex-script shaping and font fallback depend on the selected text engine.
- Platform services and native driver tests vary by host. The platform matrix
  records device readbacks, executable links, and platform accessibility coverage.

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
./gradlew :platform-sdl:buildHostJni                # JVM host JNI library (CMake + JDK)
./gradlew :platform-sdl:buildAndroidJni             # Android JNI libraries (NDK + CMake)
```

The JVM gallery and tests package the host `compencil_jni` library from
`platform-sdl/native`; Android packages all four ABIs as `jniLibs`. The native
targets continue to use Kotlin/Native cinterop and do not depend on JNI or JNA.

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

`python3 benchmarks/bouncing_squares.py` runs 5000 deterministically moving,
edge-bouncing rectangles in both frameworks. With the display locked, the
runner falls back to render-only frames: update, display-list or scene
construction and GPU submission, followed by one readback that waits for all
measured submissions; presentation and vsync are excluded. On Apple M5, 600
post-warmup frames had a median of 0.978 ms for Compencil (P95 1.063 ms) and
0.189 ms for GPUI (P95 0.198 ms). Both are well inside the 16.7 ms budget at
60 Hz, but this is not a presentation-cadence measurement. The runner switches
to real window callback intervals when the display is awake.
[Raw samples and environment](benchmarks/apple-m5-bouncing.json)

With the display awake, a 1200-frame real-window run at 60 Hz produced callback
interval medians of 16.666 ms for both frameworks. P95 was 16.759 ms for
Compencil and 16.754 ms for GPUI, P99 was 17.072 ms and 16.983 ms, and the
maximum was 24.551 ms and 19.792 ms. Median Canvas paint was 0.117 ms versus
0.621 ms. Both applications remain locked to the 60 Hz refresh cadence; the rare
24.5 ms and 19.8 ms intervals are single missed refreshes, each followed by a
catch-up interval rather than a sustained frame-rate drop.
[Real-window samples and environment](benchmarks/apple-m5-bouncing-window.json)

The same runner accepts `--count`: with 10,000 rectangles and 1200 real-window
frames, callback interval medians were 16.666 ms for both frameworks. P95 was
16.825 ms for Compencil and 16.809 ms for GPUI, P99 was 17.487 ms and 17.302 ms,
and the maximum was 22.806 ms and 25.957 ms. Median Canvas paint was 0.219 ms
versus 1.609 ms. Both remained at 60 Hz.
[10k real-window samples and environment](benchmarks/apple-m5-bouncing-10k-window.json)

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
system GPU utilization from about 48% to about 34-36%. Rounded, clipped, translucent
and image-backed content still uses the general parameter-table pipeline, so it
keeps edge filtering and blending. The GPU percentages were sampled through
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
