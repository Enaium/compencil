# Benchmarks

## Material 3 scrolling stress benchmark

`benchmarks/material3-benchmark` is a Kotlin Multiplatform regression suite for
the Material 3 surface. It compiles for JVM, Kotlin/Native desktop
(`macosArm64`, `macosX64`, `linuxX64`, `linuxArm64`, `mingwX64`), and Android.
It composes real Material 3 pages inside `UiComposition`, drives a deterministic
auto-scroll session and dynamic workload, measures frame timing, and writes a
JSON report per scenario.

```bash
# JVM: short run of one scenario or every page
./gradlew :benchmarks:material3-benchmark:benchmark \
  -Pscenario=SC-001 -Pframes=300 -Pgate=true
./gradlew :benchmarks:material3-benchmark:benchmark \
  -Ppage=all -Pframes=60 -Pworkload=L1

# JVM: reference scenario duration (SC-011 is 60 minutes, SC-012 is 24 hours)
./gradlew :benchmarks:material3-benchmark:benchmark \
  -Pscenario=SC-001 -Pduration=300 -Poutput=build/benchmarks/material3

# JVM + Native shared engine/data/metrics/page tests
./gradlew :benchmarks:material3-benchmark:jvmTest \
  :benchmarks:material3-benchmark:macosArm64Test

# Link the host Native executable and run it with the same CLI
./gradlew :benchmarks:material3-benchmark:linkMaterialBenchmarkReleaseExecutableMacosArm64
./benchmarks/material3-benchmark/build/bin/macosArm64/materialBenchmarkReleaseExecutable/compencil-material3-benchmark-native.kexe \
  --page=SOCIAL_FEED --frames=300 --gate

# Android real-device instrumentation test (SC-001, 5s minimum warmup + 300 measured frames)
ANDROID_SERIAL=<device-serial> ./gradlew :benchmarks:material3-benchmark:connectedAndroidDeviceTest
```

For multiple real-device scenarios, install the built device-test APK and pass
instrumentation arguments:

```bash
./gradlew :benchmarks:material3-benchmark:assembleAndroidDeviceTest
adb -s <device-serial> install -r \
  benchmarks/material3-benchmark/build/outputs/apk/androidTest/material3-benchmark-androidTest.apk
adb -s <device-serial> shell am instrument -w \
  -e scenarios SC-001,SC-009,SC-010 -e warmup 30 -e frames 300 \
  cn.enaium.compencil.benchmarks.material3.test/androidx.test.runner.AndroidJUnitRunner
```

The device test runs `AndroidMaterialBenchmarkActivity` in a real SDL window on
the device, asserts renderer/surface/frame/composition/memory fields, logs
`CompencilBench` results, and writes reports under the app's internal
`files/material3-benchmark/` directory (readable with `adb exec-out run-as
cn.enaium.compencil.benchmarks.material3.test cat files/material3-benchmark/SC-001.json`).
Android requests Vulkan first and falls back to OpenGL ES and then software when
Vulkan is unavailable. `DisplayList` command counts are not exposed by the SDL
host, so real-device reports set `displayList.measured=false`; `cpuFrameTimeMs`
and `gpuFrameTimeMs` are `null` because the host callback exposes the frame
interval, not internal GPU/CPU work.

The suite implements the nine pages (`DASHBOARD`, `SOCIAL_FEED`,
`PRODUCT_CATALOG`, `MESSAGES`, `SETTINGS`, `COMPONENTS`, `NESTED_SCROLL`,
`EXTREME_STRESS`, `OVERLAYS`), scenarios `SC-001` through `SC-013`, and
workload levels `L0` through `L4` with `0/50/200/500/1000` animated components.
Data is generated once per run from a fixed seed, with stable keys, varied
content types, and a shared cached image set. `SC-011` and `SC-012` cycle
through all pages; `--rotation-seconds` controls the interval.

`SC-013` is the overlay stress scenario. `OVERLAYS` renders a 1,000-cell
scrolling trigger grid with four-action dropdown menus open on alternating
visible cells and three modal dialogs that rotate two open at a time on each
text-phase update. It exercises menu and dialog enter/exit animations together
with scrolling and dynamic workload.

The shared CLI runner is headless (`renderer: "JVM_HEADLESS"` or
`"NATIVE_HEADLESS"`): it measures state updates, recomposition, measure/layout,
and display-list generation. GPU submission and rasterization are not included,
so `gpuFrameTimeMs`, `nativePeakMb` (JVM/Native), and `gpuPeakMb` are `null`.
Per-frame samples feed average FPS, median/P90/P95/P99/P99.9/max frame time,
jank frames, dropped frames, deadline misses, composition counts, display-list
command counts, heap usage, and scroll activity. Android device runs additionally
sample native heap via `Debug.getNativeHeapAllocatedSize`. The P95 budget targets
follow the reference table: frame budget for L0/L1, `1.25x` for L2, `1.5x` for
L3, and completion-only for L4. Real-window runs add `min(12% of the P95 budget,
1ms)` timer-wake tolerance (reported as `toleranceMs`) because host frame
callbacks include scheduler wake jitter; headless deterministic budgets use
zero tolerance. The Android test warms up until both the warmup frame count and
a 5-second minimum duration are reached, and measures 300 frames by default.

The benchmark task accepts `-Pscenario=SC-001,SC-002`, `-Ppage=SOCIAL_FEED`,
`-Pframes=N`, `-Pduration=SECONDS`, `-Pwarmup=N`,
`-PrefreshRate=60|90|120|144|165|240`, `-Pworkload=L0..L4`,
`-Poutput=PATH`, `-Pgate=true`, and `-Ptrace=true`. The JVM entry point also
supports `--scroll-mode`, `--seed`, `--speed`, `--dark`, `--json`, `--list`, and
`--help`. Built-in scenarios keep the reference durations; the Gradle task
defaults to a short run unless `-Pframes`, `-Pduration`, or the CLI `--full`
flag is passed.

## Fluent 2 scrolling stress benchmark

`benchmarks/fluent-benchmark` mirrors the Material 3 suite for the Fluent 2
surface. It compiles for JVM, Kotlin/Native desktop (`macosArm64`, `macosX64`,
`linuxX64`, `linuxArm64`, `mingwX64`), and Android, and implements the same
nine pages, scenarios `SC-001` through `SC-013`, workload levels `L0` through
`L4`, deterministic auto-scroll engine, metrics, and JSON report contract with
Fluent 2 components (`Card`, `Button`, `TabList`, selection controls, fields,
progress, and so on).

```bash
# JVM: short run of one scenario or every page
./gradlew :benchmarks:fluent-benchmark:benchmark \
  -Pscenario=SC-001 -Pframes=300 -Pgate=true
./gradlew :benchmarks:fluent-benchmark:benchmark \
  -Ppage=all -Pframes=60 -Pworkload=L1

# JVM + Native shared engine/data/metrics/page tests
./gradlew :benchmarks:fluent-benchmark:jvmTest \
  :benchmarks:fluent-benchmark:macosArm64Test

# Link the host Native executable and run it with the same CLI
./gradlew :benchmarks:fluent-benchmark:linkFluentBenchmarkReleaseExecutableMacosArm64
./benchmarks/fluent-benchmark/build/bin/macosArm64/fluentBenchmarkReleaseExecutable/compencil-fluent-benchmark-native.kexe \
  --page=SOCIAL_FEED --frames=300 --gate

# Android real-device instrumentation test (SC-001, 5s minimum warmup + 300 measured frames)
ANDROID_SERIAL=<device-serial> ./gradlew :benchmarks:fluent-benchmark:connectedAndroidDeviceTest
```

For multiple real-device scenarios, install the built device-test APK and pass
instrumentation arguments:

```bash
./gradlew :benchmarks:fluent-benchmark:assembleAndroidDeviceTest
adb -s <device-serial> install -r \
  benchmarks/fluent-benchmark/build/outputs/apk/androidTest/fluent-benchmark-androidTest.apk
adb -s <device-serial> shell am instrument -w \
  -e scenarios SC-001,SC-006,SC-009 -e warmup 30 -e frames 300 \
  cn.enaium.compencil.benchmarks.fluent.test/androidx.test.runner.AndroidJUnitRunner
```

The device test runs `AndroidFluentBenchmarkActivity` in a real SDL window,
asserts renderer/surface/frame/composition/memory fields, logs `CompencilBench`
results, and writes reports under the app's internal `files/fluent-benchmark/`
directory (readable with `adb exec-out run-as
cn.enaium.compencil.benchmarks.fluent.test cat files/fluent-benchmark/SC-001.json`).
Renderer selection, warmup defaults, real-window timing tolerance, and the
display-list/GPU measurement limits match the Material 3 suite. On the
reference Android device, the default `SC-001` run passes 300 frames at
119.02 fps (p95 8.76 ms, 0 jank, 1 dropped frame) on Vulkan, and `SC-013`
(L1, 5-second warmup + 300 frames) passes at 119.27 fps (p95 8.67 ms,
1 jank, 4 dropped frames). Material 3 `SC-001` passes at 120.02 fps
(p95 8.50 ms, 0 jank, 1 dropped frame) and `SC-013` at 118.43 fps
(p95 8.59 ms, 2 jank, 7 dropped frames). Real-window tests use the
`min(12%, 1 ms)` P95 tolerance.

Cross-compiled `mingwX64` and native `linuxX64` release executables also passed
all 13 scenarios for both suites (300 measured frames, 30 warmup). On native
Arch Linux x64, `SC-013` measured 9133.2/9211.1 fps with p95 0.25/0.22 ms
(Material/Fluent); on Windows x64 it measured 5985.5/6435.2 fps with p95
0.27/0.24 ms. Native Linux also ran `benchmarks:compencil:windowFrames` with
checkerboard readback on Vulkan, OpenGL 4.6, and Software; see
[`PLATFORM_MATRIX.md`](../PLATFORM_MATRIX.md) for host, renderer, and native
test details.

## Multi-scenario Compencil vs GPUI suite

`python3 benchmarks/scenarios.py` builds the Kotlin/Native (default) or JVM
Compencil scenario executable and the equivalent GPUI 0.3.0 release binary, then
runs each scenario in its own process for both frameworks.

```bash
python3 benchmarks/scenarios.py --output benchmarks/apple-m5-scenarios.json
# Optional: --runtime jvm --scenarios layout,effects,text,shapes,lazy
# Optional: --backend Metal|Vulkan|OpenGl|OpenGlEs|Software --warmup 60 --samples 180
```

Each scenario exercises a different UI workload with matching geometry and
content in both frameworks:

| Scenario | Workload | What it stresses |
| --- | --- | --- |
| `layout` | 160 dashboard cards (10×16) with nested flex rows/columns, rounded backgrounds, borders, headers and chips; header width changes each frame | composition, flex layout, display-list/scene build, GPU submission |
| `effects` | 80 rounded cards with borders, shadows and conditional group alpha | layer/shadow rendering, alpha compositing, scene build |
| `text` | 80 cells (20×4) with two real-font labels per cell; changing phase text forces fresh shaping | text shaping/layout, text paint, display-list/scene build |
| `shapes` | 3,000 deterministic moving rounded rectangles/circles in a Canvas (same LCG and geometry in both) | dense vector draw submission, batching, scene build |
| `lazy` | 10,000-row virtualized list scrolled 4 logical pixels per frame; rounded rows, accent bars and one label per visible row | lazy virtualized composition/layout, visible-row painting, scrolling |

### Measurement contract

- Compencil records three phases on the UI thread:
  - `update`: state write, `sendFrame`, and recomposition.
  - `build`: `UiComposition.render` measure/layout and display-list build; the
    runner reports `update + build` as **Compencil front-end** (`frame - draw`).
  - `draw`: `DeviceFrame` conversion, vertex/parameter packing, atlas updates
    and SDL_GPU (`Metal` by default) `drawOffscreen` submission to a 2560×1600
    framebuffer.
- GPUI records state update and a manual `Window::draw` (view render, Taffy
  layout, prepaint, paint and scene construction). **`Window::draw` does not
  call `present()`**, so its Metal submission/rasterization is not part of that
  timing. The primary ratio therefore compares **Compencil front-end** against
  **GPUI scene build**; Compencil's SDL_GPU draw and total are reported
  separately. Both read back a 2560×1600 framebuffer after the measured loop.
- Presentation, vsync, scanout/photon latency, input latency, GPUI GPU
  submission/rasterization and per-frame GPU completion are excluded. One
  readback after all samples waits for submitted GPU work. The timing measures
  CPU/front-end work and, on the Compencil side separately, command submission,
  not GPU shader execution time.
- The runner prints median/p95/p99 and writes per-sample arrays to JSON. The
  current Apple M5 report is in `benchmarks/apple-m5-scenarios.json`.

### Latest Apple M5 run

Kotlin/Native 2.4.21 on Apple M5 with Metal, GPUI 0.3.0, 60 warmup samples and
180 measured samples:

| Scenario | Compencil front-end | GPUI scene | Front ratio | Compencil SDL_GPU draw | Compencil total |
| --- | ---: | ---: | ---: | ---: | ---: |
| `layout` | 0.433 ms | 0.710 ms | 0.61x | 0.342 ms | 0.821 ms |
| `effects` | 0.296 ms | 0.632 ms | 0.47x | 0.909 ms | 1.178 ms |
| `text` | 0.439 ms | 0.535 ms | 0.82x | 0.507 ms | 0.949 ms |
| `shapes` | 0.171 ms | 0.653 ms | 0.26x | 0.865 ms | 1.036 ms |
| `lazy` | 0.039 ms | 0.061 ms | 0.64x | 0.316 ms | 0.356 ms |

The front ratio is Compencil front-end divided by GPUI scene time; lower is
faster for Compencil. The GPUI manual draw path does not present, so its GPU
submission/rasterization is not in these numbers.

The existing focused benchmarks remain available: `compare.py` (layout only),
`window_frames.py` (real-window callback cadence), `bouncing_squares.py`
(5k/10k moving rectangles in a real window), and the `benchmarks:compencil`
`bouncingComponents` / `graphicsModifiers` tasks.

## Offscreen rendering benchmark

The offscreen benchmark lives in `benchmarks/compencil/src/sdlMain` and runs
on both JVM and desktop native targets. On the JVM:

```bash
./gradlew :benchmarks:compencil:offscreen \
  -Pwarmup=20 -Psamples=60 -Pwidth=640 -Pheight=360 \
  -PcpuWidth=320 -PcpuHeight=180
```

Native macOS arm64:

```bash
./gradlew :benchmarks:compencil:linkOffscreenReleaseExecutableMacosArm64
benchmarks/compencil/build/bin/macosArm64/offscreenReleaseExecutable/compencil-offscreen-native.kexe \
  --warmup=20 --samples=60 --width=640 --height=360 --cpu-width=320 --cpu-height=180
```

Both runners report:

- `frame-pool roundtrip`: latest-frame-wins publish/acquire/release cost with
  three custom-handle slots and no UI.
- `ui-display-list`: frame publish plus `UiComposition.render` display-list build
  for one `ExternalSurface`, asserting zero recompositions across frames.
- `cpu-fallback software-render`: CPU bitmap frame fill, publish, and
  `SoftwareRenderer` rasterization into a 320x180 surface (the aligned 1:1
  copy fast path).
- `opengl-zero-copy draw`: real hidden-window OpenGL 4.1/Metal test using
  `OpenGlOffscreenFramePool` and an `ExternalSurface` filling the surface. It
  validates the readback pixel and alpha, and reports clear/publish,
  producer/consumer fence synchronization, UI display-list, GPU submission,
  and full-frame timings. If
  OpenGL is unavailable the task prints why and continues; pass
  `-Pbackend=none` to skip it.

On an Apple M5 with OpenGL 4.1 Metal 91.7, Kotlin 2.4.21, a 640x360 request
creates a 1280x720 pixel hidden surface. A 20-warmup, 60-sample run produced:

| Workload | JVM median (p95) | Native median (p95) | Notes |
| --- | ---: | ---: | --- |
| Frame-pool roundtrip (640x360) | 5.1 us (12.1 us) | 0.292 us (0.334 us) | 3 buffers |
| UI display list + publish (640x360) | 28.5 us (37.1 us) | 1.50 us (3.08 us) | 0 recompositions |
| CPU fallback software render (320x180) | 82.7 us (155.6 us) | 70.3 us (80.3 us) | aligned 1:1 fast path |
| OpenGL zero-copy GPU submission (1280x720) | 1.321 ms (1.391 ms) | 1.331 ms (1.386 ms) | shared texture/FBO path |
| OpenGL zero-copy full frame (1280x720) | 1.403 ms (1.474 ms) | 1.352 ms (1.404 ms) | producer/consumer fences |

The benchmark runs producer and consumer back-to-back without display pacing.
Producer and consumer fences are handed off with `glWaitSync`, keeping the
host-side `opengl-acquire-wait` low (3.4 us JVM, 0.4 us Native here) while the
GPU stream performs the synchronization. The zero-copy path avoids the per-frame parameter texture
upload (once a display list's parameter table is unchanged) and the aligned
software fast path avoids bilinear sampling for exact 1:1 CPU frames.

## MVVM benchmark

`./gradlew :benchmarks:mvvm:benchmark` runs the JVM MVVM suite with the same
`-Pwarmup=20 -Psamples=100` defaults and fixed heap/SerialGC settings as the
other focused benchmarks. It prints per-scenario `median_ns`, `p95_ns`, and
mean timings for:

- cached `ViewModelProvider` lookup and ViewModel creation +
  `ViewModelStore.clear()`
- `SavedStateHandle` get/set throughput, mutable state-flow writes, and
  64-key save/restore with a nested provider
- `LifecycleRegistry` transition dispatch to 64 observers and `currentStateFlow`
- ViewModel-backed `UiComposition` state update, recomposition, and display-list
  build

Microbenchmarks run fixed operation batches and report nanoseconds per
operation; the composition scenario reports one state update + recomposition +
display-list build per sample. Each measured step asserts the observable result
(ViewModel identity or clear count, saved values, observer callback count,
recomposition and solid-rect output) so the benchmark fails rather than
reporting a no-op optimization.

## Performance regression gate

`./gradlew :benchmarks:compencil:performanceGate` runs a deterministic headless
JVM gate for 192 animated cards in a 1280x800 surface with a fixed heap and
Serial GC. On every measured iteration it asserts that the frame actually
recomposes, produces a 192-card solid display list, and changes the animated
palette while timing `sendFrame` and `render`. It fails when the median exceeds 16 ms or p95 exceeds
32 ms; override with `-PgateMedianMs` / `-PgateP95Ms`. The latest run (60 warmup
/ 180 samples) reports `median=0.110 ms`, `p95=0.365 ms`, `PASS`. This is a
CPU/front-end and display-list build gate; GPU submission, presentation, and
scanout are measured by the dedicated benchmark harnesses instead. The CI
`verify` job runs the gate alongside `jvmTest`, compiler tests, and `apiCheck`.

## Kotlin Multiplatform, native, and browser targets

`benchmarks:compencil` and `benchmarks:mvvm` are Kotlin Multiplatform projects
with a JVM target and desktop native targets (`macosArm64`, `macosX64`,
`linuxX64`, `linuxArm64`, `mingwX64`). `benchmarks:compencil` also has `js` and
`wasmJs` browser targets. Pure benchmark logic and the shared bouncing-squares
simulation/canvas live in `commonMain`; SDL desktop hosts live in `sdlMain`
(JVM + native), browser hosts live in `browserMain` (JS + WasmJS), and the
platform source sets contain thin entry points and text/file hooks. Desktop
runtimes expose layout, back-dispatch, performance-gate, offscreen,
bouncing-squares, bouncing-components, graphics-modifiers, window-frames,
scenarios, and the MVVM module benchmarks. JS/WasmJS browser distributions
currently expose the bouncing-squares benchmark through `platform-web`.
The existing Python scripts and JVM Gradle task names (`installDist`,
`installWindowFrames`, `performanceGate`, `backDispatch`, `scenarios`,
`bouncingSquares`, `bouncingComponents`, `graphicsModifiers`, `offscreen`,
`benchmark`) remain compatible.

Browser bouncing-squares coverage:

```bash
# Run in a browser development server (query parameters configure the run)
./gradlew :benchmarks:compencil:jsBrowserDevelopmentRun
./gradlew :benchmarks:compencil:wasmJsBrowserDevelopmentRun

# Build the production distributions
./gradlew :benchmarks:compencil:jsBrowserDistribution \
  :benchmarks:compencil:wasmJsBrowserDistribution

# Run the browser regression tests on both targets
./gradlew :benchmarks:compencil:jsBrowserTest \
  :benchmarks:compencil:wasmJsBrowserTest
```

Browser query parameters are `warmup` (default 30), `samples` (120), `count`
(5000), `backend` (`webgpu` default with WebGL2/software fallback, or
`webgl2`/`software`), and optional `width`/`height`. `WebApplicationHost` caps
the logical surface to the browser viewport (with a 320×240 minimum), and the
runner fits the square simulation to that resolved surface. The page prints
`configuration` (actual logical size), `renderer`, `framebuffer` (canvas pixel
size, including device-pixel ratio up to 2x), `platform`, `status`, and
per-sample `sample_ns`/`update_ns`/`paint_ns` lines to the console and to
`#benchmark-output`. The browser tests verify the simulation stays in bounds
with velocity reversal after edge collisions and that the browser host renders
and completes the sampled frames on both JS and WasmJS.

On Chrome 159 headless (Apple M5, 1280×800 viewport, production distributions)
the WebGL2 path produced:

| Platform | Count | Warmup / samples | FPS | Frame interval median / p95 / max | Paint median / p95 / max |
| --- | ---: | ---: | ---: | ---: | ---: |
| JS | 5,000 | 30 / 120 | 59.9 | 16.7 / 16.7 / 16.8 ms | 0.1 / 0.3 / 0.6 ms |
| WasmJS | 5,000 | 30 / 120 | 59.9 | 16.7 / 16.7 / 16.8 ms | 0.1 / 0.1 / 0.2 ms |
| JS | 10,000 | 20 / 60 | 59.9 | 16.7 / 16.7 / 16.8 ms | 0.3 / 0.3 / 0.5 ms |
| WasmJS | 10,000 | 20 / 60 | 59.9 | 16.7 / 16.7 / 16.7 ms | 0.1 / 0.2 / 0.2 ms |

Frame intervals are vsync-bounded at 60 Hz; `paint_ns` measures the canvas
display-list build, while `update_ns` stays at or below 0.1 ms median. With
`backend=software` and 5,000 squares (2 warmup / 10 samples), frame medians
were 316.7 ms (JS) and 100.0 ms (WasmJS), so software is a fallback rather than
the interactive path. Standard headless Chrome exposes no working `navigator.gpu`
adapter, so WebGPU benchmark execution is skipped by default. Running the same
`jsBrowserTest` with a GPU-enabled Chrome launcher
(`CHROME_BIN` wrapper adding `--enable-unsafe-webgpu --ignore-gpu-blocklist
--use-angle=metal`) exercised the real WebGPU renderer on Apple M5: 5,000
squares with 2 warmup / 5 samples reported `renderer=webgpu` with 16.6–16.7 ms
frame intervals and 0.2–0.3 ms `paint_ns`. The output now also includes
`frame`/`update`/`paint` median, p95, p99, and max summary lines.

## Stability soak and snapshot stress

```bash
./gradlew :benchmarks:compencil:soak -Pframes=300 -Pwarmup=30 -Pcount=5000
./gradlew :benchmarks:compencil:soakWindow -Pbackend=Metal -Pframes=300 -Pwarmup=30 -Pcount=5000
./gradlew :benchmarks:compencil:snapshotStress -Pthreads=16 -Piterations=200 -Pwarmup=10
```

`soak` runs the 5,000-square workload through the headless software reference;
`soakWindow` drives the same workload through a real SDL window and GPU
renderer, including presentation and swapchain rotation. Both report
heap/direct/resident memory before and after a warm-up boundary, retained
growth, frame and paint jitter percentiles, GC count/time, and the expected
`status=passed` line; `soakWindow` additionally reports renderer recoveries and
driver anomalies. `snapshotStress` runs concurrent mutable snapshots with
`SnapshotConflictResolvers.mergeCollections` over immutable list and map state,
verifies no lost updates or duplicates, and reports throughput.

Link and run the Kotlin/Native release benchmarks on macOS arm64:

```bash
./gradlew :benchmarks:compencil:linkLayoutReleaseExecutableMacosArm64 \
  :benchmarks:compencil:linkBackDispatchReleaseExecutableMacosArm64 \
  :benchmarks:compencil:linkPerformanceGateReleaseExecutableMacosArm64 \
  :benchmarks:compencil:linkOffscreenReleaseExecutableMacosArm64 \
  :benchmarks:compencil:linkBouncingSquaresReleaseExecutableMacosArm64 \
  :benchmarks:compencil:linkBouncingComponentsReleaseExecutableMacosArm64 \
  :benchmarks:compencil:linkGraphicsModifiersReleaseExecutableMacosArm64 \
  :benchmarks:compencil:linkScenariosReleaseExecutableMacosArm64 \
  :benchmarks:compencil:linkWindowFramesReleaseExecutableMacosArm64 \
  :benchmarks:mvvm:linkMvvmReleaseExecutableMacosArm64

benchmarks/compencil/build/bin/macosArm64/layoutReleaseExecutable/compencil-layout-native.kexe \
  16 12 24 20 256 101
./gradlew :benchmarks:compencil:runBackDispatchReleaseExecutableMacosArm64
./gradlew :benchmarks:compencil:runPerformanceGateReleaseExecutableMacosArm64
./gradlew :benchmarks:mvvm:runMvvmReleaseExecutableMacosArm64
```

Replace `MacosArm64` and `macosArm64` with the host target (`MacosX64`,
`macosX64`, `LinuxX64`, `linuxX64`, `LinuxArm64`, or `MingwX64`/`mingwX64`)
on other hosts. `layoutReleaseExecutable` takes six positional arguments:
`columns rows tile_width tile_height warmup samples`. The MVVM native executable
accepts the same optional `warmup` and `samples` positional arguments as the JVM
task. The window-frames executable takes
`<warmup> <samples> <captureDir> [--verify-only] [--backend=Auto|Vulkan|OpenGl|OpenGlEs|Metal|Software]`;
`Auto` is the default and `--verify-only` writes `capture0.rgba` and
`capture1.rgba` for pixel verification.

On an Apple M5 host (`macosArm64`, Kotlin/Native 2.4.21 release binaries), the
latest focused run reported:

| Benchmark | Native result |
| --- | ---: |
| Layout, 16×12 tiles, 101 samples | median 0.101 ms, p95 0.213 ms |
| Back dispatch, 1000 handlers, top consumer | 3.60 µs/op |
| Performance gate, 192 cards, 60 warmup / 180 samples | median 0.114 ms, p95 0.229 ms, PASS |
| Offscreen frame pool, 640×360 | see Offscreen rendering benchmark |
| Offscreen CPU fallback software render, 320×180 | see Offscreen rendering benchmark |
| Offscreen OpenGL zero-copy submission, 1280×720 | see Offscreen rendering benchmark |
| MVVM cached ViewModel lookup | median 124 ns |
| MVVM `SavedStateHandle` get/set | median 76 ns |
| MVVM ViewModel recompose + render | median 4.792 µs |

These focused microbenchmarks are single-run host measurements and are
separate from the real-window and GPU scenario results above.
