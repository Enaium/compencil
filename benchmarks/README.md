# Benchmarks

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
the interactive path. Headless Chrome exposes no `navigator.gpu`, so WebGPU
benchmark execution is not covered by this run; the renderer name is reported
from the canvas `data-compencil-renderer` attribute.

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
