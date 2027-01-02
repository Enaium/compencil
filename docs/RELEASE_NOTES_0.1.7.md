# Compencil 0.1.7 Developer Preview

Compencil 0.1.7 follows the 0.1.6 preview and focuses on cross-platform
performance evidence, overlay animation smoothness, and SDL GPU startup and
rendering hot paths. It adds KMP Material 3 and Fluent 2 scrolling stress
benchmark suites, moves popup and control animations to the draw phase, extends
SDL GPU fast paths to uniform-scale transforms, and records native Linux and
Windows hardware verification.

## Highlights

- **Material 3 and Fluent 2 benchmark suites**: `benchmarks:material3-benchmark`
  and `benchmarks:fluent-benchmark` are new Kotlin Multiplatform modules for
  JVM, desktop native (macOS, Linux, Windows), and Android. Each implements nine
  pages (`DASHBOARD`, `SOCIAL_FEED`, `PRODUCT_CATALOG`, `MESSAGES`, `SETTINGS`,
  `COMPONENTS`, `NESTED_SCROLL`, `EXTREME_STRESS`, `OVERLAYS`), scenarios
  `SC-001` through `SC-013`, workload levels `L0` through `L4` with `0/50/200/500/1000`
  animated components, deterministic auto-scroll modes, seeded data, frame-time
  and composition metrics, JSON reports, and CLI gates. Android device tests run
  the same pages in a real SDL window and write reports through the
  instrumentation app. `SC-013` stresses dropdown menus and modal dialogs with
  enter/exit animations while scrolling.
- **Overlay and control animation**: popup scrims support a draw-phase
  `PopupProperties.scrimAlphaState`; `rememberPopupPositionProvider(State<Rect>)`
  and Material 3's `DropdownMenu(anchor: State<Rect>)` read moving anchors
  during popup measurement. Material 3 dialogs, menus, popup appear transitions,
  `IconButton` state layers and focus rings, and `DropdownMenuItem` feedback now
  read animation state in the draw phase. Fluent 2 buttons, tabs, selection
  controls, sliders, progress indicators, dialogs, menus, toasts, and flyouts
  follow the same draw-phase pattern, reducing per-frame recomposition while
  preserving their transitions. Popup portal entries also use stable saveable
  keys.
- **SDL GPU rendering and startup**: `DeviceFrame` keeps uniform-scale
  transforms on specialized fast paths for rounded clips, rounded rectangles,
  image/text masks, borders, and glyphs; nested capsule clips containing a
  circular clip stay on the fast path as well. The generic and layer SDL_GPU
  pipelines are now compiled lazily on first use instead of during window
  creation, and small icon paths are rasterized into coverage masks on first
  sighting instead of falling back to the general shader. On the Android 16 test
  device, debug sample startup to first SDL frame dropped from roughly 3.0–3.4 s
  to roughly 1.7–2.2 s.
- **Material 3 and Fluent 2 alignment**: Material `FilterChip` uses a single
  layout and draw pass for the standard rounded shape; `OutlinedTextField`
  builds one rounded border path with the animated label gap instead of sliced
  border copies; `TooltipBox` opens on hover after 500 ms and on touch long
  press for 1.5 s without becoming a focus stop. Android text output centers
  glyphs vertically inside requested line height. Android Auto renderer order
  is Vulkan, OpenGL ES, then software.
- **Runtime, layout, and compiler hot paths**: `Box`, `Row`, and `Column` content
  now defaults to scoped composition (`LocalInlineLayoutContent = false`) so
  unchanged subtrees can skip recomposition; hosts can opt into inline
  traversal. `onPlaced` dispatch visits only subtrees that contain callbacks and
  caches `LayoutCoordinates`; draw culling skips clipped backgrounds, shadows,
  borders, text, and clipped images; bounded painters avoid redundant image
  clips. Compiler stability inference covers `Insets`, `InsetsPx`, lazy and
  scroll states, grid-cell and flow-overflow placement types, and
  alignment/content-scale types.

## Verification

- **Android physical device**: the Material 3 and Fluent 2 instrumentation
  suites passed at 120 Hz; `SC-001` reported about 119–120 fps and `SC-013`
  reported about 118–119 fps on Vulkan. The native startup measurements above
  were taken from debug sample APKs on an Android 16 device.
- **Windows x64 native**: all 13 Material 3 and Fluent 2 scenarios passed for
  both suites; `SC-013` reported 5985.5/6435.2 fps with p95 0.27/0.24 ms, and
  the Compencil performance gate measured median 0.196 ms / p95 0.269 ms
  against 16 ms/32 ms budgets.
- **Linux x64 native**: all 16 native test modules passed (785 checks); both
  benchmark suites passed all 13 scenarios (`SC-013` 9133.2/9211.1 fps, p95
  0.25/0.22 ms); the performance gate measured median 0.083 ms / p95 0.172 ms;
  window-frames checkerboard readback matched on Vulkan, OpenGL 4.6, and
  Software, including both NVIDIA RTX 4060 and Mesa radeon Vulkan ICDs.
- **API and tests**: `ui` and `material3` API dumps record
  `PopupProperties.scrimAlphaState`, the state-backed popup position provider
  and Material dropdown menu overloads; JVM, native, and Android benchmark
  suites include tests for dataset, auto-scroll, metrics, dynamic workload,
  window runners, and CLI parsing.

## Artifacts

Core libraries and `cn.enaium.compencil:compencil-compiler` use `0.1.7`.
Utilities keep their independent versions (`navigationUtilities = 0.1.3`,
`koinUtilities = 0.1.1`, `coilUtilities = 0.1.2`, `pagingUtilities = 0.1.1`);
the Gradle plugin remains `0.1.1`. The `compencil-bom` continues to manage the
core library and compiler coordinates.

## Known limitations

This is still a developer preview. JVM desktop now projects the semantics tree
through the JDK Java Accessibility API, and native Linux/Windows publish the
snapshot/action file protocol through `NativeDesktopAccessibilityBridge`, but
the repository does not yet bundle complete AT-SPI/UIA adapters and hardware
screen-reader interaction has not been verified; Android Native TalkBack
interaction also remains unverified on a device. Hardware runtime coverage for
iOS devices, tvOS, and watchOS remains open, and Windows/Linux input injection
was limited by a locked test session. `SoftwareRenderer` is a deterministic CPU
reference and fallback; high-overdraw windowed workloads such as the
5,000-square benchmark are slow there by design, and OpenGL on fractional-scale
Wayland is slower than SDL_GPU Vulkan. Fixed-function per-draw blend modes now
run on SDL GPU, OpenGL, WebGL2, and WebGPU, and non-separable modes
(`Overlay`, `Darken`, `Lighten`, `ColorDodge`, `ColorBurn`, `HardLight`,
`SoftLight`, `Difference`, `Exclusion`, `Hue`, `Saturation`, `Color`,
`Luminosity`) run through isolated source layers plus premultiplied GPU blend
shaders on all four backends; the CPU reference remains the parity oracle and
fallback. SDL/OpenGL/WebGL2/WebGPU GPU blur covers anisotropic sigmas up to
32px on each axis with Repeat/Mirror wrapping and progressive blur with
uniform, multi-stop gradients, and deterministic grain; >32px sigma stays on
the CPU fallback. OpenGL and SDL_GPU (Vulkan/Metal) convert YUV/HDR
external frames in-shader (parity-checked against CPU in `deviceRendererProbe`),
while Web uses the CPU conversion path. Vulkan/D3D11 external handles remain descriptors pending backend import;
macOS Native reads Metal textures through a blit command buffer into the
portable bitmap path (`MetalExternalFrameTest`). Browser DOM media payloads are
uploaded directly to WebGL2/WebGPU textures when available, with CPU conversion
fallback; WebGPU texture handles without a DOM source still require an
application provider.
The bounded headless 5,000-square soak covers software heap/frame stability,
and the windowed `soakWindow` task adds real GPU presentation, retention,
direct/resident memory, GC, jitter, and renderer recovery metrics;
`:benchmarks:compencil:snapshotStress` covers multi-writer collection merges.
Driver-specific GPU-memory/VRAM qualification and signed Maven Central
publication from a separate consuming build remain release gates. Browser
benchmark output includes frame/update/paint summary percentiles; with a
GPU-enabled Chrome launcher the WebGPU path ran 5,000 squares at 16.6–16.7 ms
frame intervals on Apple M5. Native Linux/Windows dynamic
feature support is a portable resolver rather than Play Feature Delivery, and
Koin/resource code generation are explicit tools rather than automatic Gradle
plugins. OpenGL now batches generic instance draws up to 96 instances per call
using a 192-entry uniform table, reducing draw-call overhead on high-overdraw
paths including fractional-scale Wayland.
