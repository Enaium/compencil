# Platform Matrix

Compencil separates four levels of support so that a compiling target is never
mistaken for a working application target:

| Level | Meaning |
| --- | --- |
| **Compile** | Common sources compile for the target. |
| **Runtime** | The retained UI runtime, layout, and display-list generation run on the target. |
| **Window** | A host creates a window/surface and delivers input. |
| **GPU** | An accelerated renderer has been exercised on the target. |

## Verified on the development machine

The following were compiled or executed with Kotlin `2.4.21`, Gradle `9.9.3`, and
the pinned SDL-kmp/ThorVG-kmp artifacts. They are not published guarantees for
other machines.

| Target | Compile | Runtime | Window | GPU | Notes |
| --- | --- | --- | --- | --- | --- |
| `jvm` (macOS arm64) | Yes | Yes | Yes | Yes | Vulkan via MoltenVK, desktop OpenGL, GLES 3 via ANGLE, and Metal passed device readback and swap after resize. |
| `macosArm64` | Yes | Yes | Yes | Yes | Native device probes exercised the same four backends. AppKit exposed retained elements on an SDL Cocoa window. |
| `macosX64` | Yes | Rosetta | Rosetta | Metal, OpenGL | The x86-64 executables ran on Apple silicon. Cocoa accessibility, IME placement, GPU readback, resize and device recovery passed. Intel hardware remains untested. |
| `js` | Yes | Yes | Yes | Yes | The production gallery used WebGPU in Chromium. Pointer and text input updated the controls. Browser bouncing-squares tests and the production benchmark distribution ran under WebGL2 in ChromeHeadless. |
| `wasmJs` | Yes | Yes | Yes | Yes | The packaged Wasm gallery used WebGPU in Chromium and shared the DOM input and accessibility bridges. Browser bouncing-squares tests and the production benchmark distribution ran under WebGL2 in ChromeHeadless. |
| `wasmWasi` | Yes | Yes | Headless | CPU | Node executed the state restoration and software-renderer tests. |
| `android` | Yes | Yes | Yes | Partial | An API 36 480×900 emulator resized the SDL surface from 828 to 491 px above LatinIME; fixed and scroll-end fields stayed above the keyboard, Back and retapping the focused field reopened it, and LatinIME composition and single-line defaults matched Compose. On a physical Android 16 (SDK 36) device at 1220×2712 and 480 dpi, all eight JVM sample activities launched and rendered; search, IME Back, theme toggles, detail navigation, Back-stack/dialog handling, Koin counter/ViewModel state, Coil Next/Reload, and Paging refresh/placeholders/append-error/retry were exercised. Consecutive JVM and Native SDL activities in one package reuse the same process, live font-scale and rotation updates keep the activity alive, and `rememberSaveable` state restores after process death. Android instrumentation passed 5/5 on the default backend and 5/5 on OpenGL ES, and ThorVG HarfBuzz passed 2/2. The Vulkan `AndroidFrameBenchmarkActivity` reported for 5,000 squares median 8.335 ms / p95 8.675 ms / p99 10.538 ms and for 10,000 squares median 8.332 ms / p95 10.262 ms / p99 11.813 ms. The full backend probe matrix has not been repeated on that device. |
| `androidNativeArm32`, `androidNativeArm64`, `androidNativeX86`, `androidNativeX64` | Yes | Yes (arm64) | Yes (arm64) | Untested | Material, Fluent, tiny, navigation, Koin, Coil, Paging, and Text samples launched on the same physical Android 16 arm64 device; all eight sample builds export the accessibility JNI entries. Min SDK is 26 because `libmain.so` links `libaaudio.so`. Native rendering, search/IME Back, dark theme, drawer/detail Back, Koin increment/reset, Coil Next/Reload, Paging toggles/error/retry, system Back, live font-scale/rotation updates, and `rememberSaveable` process-death restoration were exercised. Sequential JVM/Native SDL activities in one package reuse the same process through the SDL allow-recreate metadata. Other Android Native ABIs compile but were not run; the SDL_GPU backend selected by Auto was not instrumented. |
| `linuxX64` | Yes | Yes | Yes | Yes | Cross-compiled ELF executables ran on a native Arch Linux x86-64 host (kernel 7.3.6, glibc 2.44; AMD Ryzen 7 8745H with NVIDIA RTX 4060 Laptop GPU driver 580.196.07 and AMD Radeon 780M, GNOME Wayland/Xwayland). All 16 native test modules passed (785 checks). Material 3 and Fluent 2 passed all 13 benchmark scenarios each (300 measured frames, 30 warmup; SC-013 9133.2/9211.1 fps, p95 0.25/0.22 ms). The performance gate (median 0.083 ms, p95 0.172 ms), layout, back-dispatch, offscreen, bouncing squares/components, graphics modifiers, scenarios, window-frames, and MVVM benchmarks passed. SDL_GPU Vulkan and OpenGL 4.6 (Mesa radeonsi) produced pixel-perfect 384×240 window-frames readbacks on X11, including both NVIDIA and radeon Vulkan ICDs; Software matched too. Wayland also rendered at 640×400 under fractional scaling; bouncing squares ran windowed at median 5.709 ms (Vulkan) and 6.254 ms (OpenGL). |
| `linuxArm64` | Yes | Untested | Untested | Untested | The SDL gallery links as an AArch64 ELF executable. Runtime and presentation require a Linux host. |
| `mingwX64` | Yes | Yes | Yes | Yes | All 16 native test modules passed (774 checks) on Windows x64. Layout, back-dispatch, performance gate, offscreen, bouncing squares/components, graphics modifiers, scenarios, window-frames, and MVVM benchmarks passed; Vulkan (SDL_GPU), OpenGL 3.3 (NVIDIA 572.83), and Software ran in headless and windowed modes. Window-frames readback matched the expected checkerboard in all three backends, and all eight sample windows rendered at their configured client sizes. The interactive session was locked, so synthetic pointer injection was not verifiable; window creation, sizing, and rendering were verified directly. On this host, the NVIDIA profile accelerated desktop OpenGL only when the executable basename was `offscreen.exe`, so OpenGL validation staged executables under that name. |
| `linuxArm32Hfp` | Partial | Untested | Unavailable | CPU library | Geometry, graphics, and the software renderer compile. The pinned coroutines and SDL artifacts omit this target. |
| `tvosX64`, `watchosArm32` | Core | Untested | Unavailable | CPU library | Material 3 and its core dependencies compile. The pinned SDL bindings omit these targets. |
| `iosSimulatorArm64` | Yes | Yes | Yes | Untested | A real SDL UIWindow on the iOS 27.2 simulator exposed UIKit accessibility elements, bounds, focus and activation. The Pinyin keyboard kept a focused bottom field fully visible above it; marked text and its commit reached the editor. |
| `iosArm64`, `iosX64` | Libraries | Untested | Untested | Untested | The SDL host and UIKit accessibility bridge compile for both targets. |
| `tvosArm64`, `tvosSimulatorArm64` | Libraries | Untested | Untested | Untested | UIKit accessibility compiles. The pinned SDL simulator binary requests CoreMotion, which the tvOS SDK omits at link time. |
| Other `watchos*` | Configured | Untested | Per host | Untested | Core target coverage depends on the artifacts available for each architecture. |

## Renderer support

| Renderer | Targets | Status |
| --- | --- | --- |
| `SoftwareRenderer` | All core targets | JVM screenshot tests and WASI runtime tests exercise the reference pixels. |
| `SdlDisplayListRenderer` | SDL | Existing SDL_Renderer adapter for callers supplying their own renderer. |
| WebGPU, WebGL2 | JS, browser Wasm | Independent production artifacts rendered pixels in Chromium with SwiftShader. Device loss fell back to WebGL2, then Canvas 2D on context loss. WebGL2 resumed after restoration. Fixed a reserved GLSL `sample` identifier and verified WebGL2 rendering in ChromeHeadless via browser tests and the bouncing-squares benchmark; headless Chrome exposes no `navigator.gpu`, so WebGPU benchmark execution is not measured there. |
| Vulkan and Metal command buffers | SDL JVM and Native | The Apple M5 probes verified draw, RGBA8 readback, resize and presentation through SDL_GPU. macOS Vulkan requires MoltenVK. On native Linux x64 (GNOME Wayland/Xwayland), SDL_GPU Vulkan created 384×240 X11 and 640×400 fractional-scale Wayland windows and produced matching window-frames readback on both the NVIDIA RTX 4060 and Mesa radeon ICDs. |
| Desktop OpenGL and GLES 3 | SDL JVM and Native | The same probes ran against desktop OpenGL and ANGLE GLES on macOS; on native Linux x64 under X11, window-frames and bouncing-squares ran on OpenGL 4.6 (Mesa radeonsi on Radeon 780M) with matching readback. GLES requires an available implementation. |

Auto prefers Metal on Apple platforms and Vulkan elsewhere, then tries desktop
OpenGL, GLES, Metal, and the CPU renderer. Set
`SdlRendererPreference.Software` to request the reference pixels. The device
probe opens an exact backend so a successful fallback cannot satisfy that test.
The desktop probes also inject renderer loss, recreate the device on the same
window, and verify readback again. The injected reset preserves UI focus and
composition effects. Real hardware failure was outside this test.

## Offscreen external frames

| Path | Status |
| --- | --- |
| OpenGL shared texture/FBO (`OpenGlOffscreenFramePool`) | Verified on macOS arm64 JVM and Native and on native Linux x64 through `:benchmarks:compencil:offscreen`: creates hidden-window OpenGL slots (4.1/Metal on macOS, 4.6 Mesa radeonsi on Linux), renders into an FBO, submits `ExternalSurface` drawing, validates readback pixels/alpha, and exercises per-slot GL fence synchronization. Requires RGBA8 storage and a shared GL context/share group. |
| CPU bitmap fallback | CPU `ExternalImageHandle` frames are covered by `OffscreenFramePoolTest`, `ExternalSurfaceTest`, `ExternalFrameDeviceTest`, and SDL software renderer refresh tests; the aligned 1:1 fast path is exercised by the CPU offscreen benchmark. |
| Vulkan/Metal/D3D11 handles | Typed descriptors only; backend texture import/sampling and YUV/HDR conversion are future work. |
| Browser external frames | Non-CPU handles are skipped on Web renderers; CPU handles use the normal web image path. |

## Text support

| Engine | Targets | Status |
| --- | --- | --- |
| `BitmapTextEngine` | all | Deterministic default; supports Latin glyphs from the bundled 8×8 table. |
| `ThorVgTextEngine` | JVM, Native, Wasm (ThorVG-kmp coverage) | Native and Wasm fallback; JVM keeps the class available for explicit selection. Applications can provide font bytes. |
| `HarfBuzzTextEngine` | JVM, Android JVM, Native desktop, Android Native | `cn.enaium.harfbuzz:harfbuzz-kmp` shaping, OpenType features and a platform face fallback chain; HarfBuzz draw outlines (TrueType and CFF) are rasterized into the shared coverage mask, and color emoji paint images become a separate RGBA layer. JVM, native desktop, and Android Native use `loadDesktopTextEngine()`; Android JVM can opt in through `loadAndroidHarfBuzzTextEngine()`, while `AndroidTextEngine` remains the default there. |
| Linux system fonts | Linux JVM and Native | Fontconfig (`fc-match`) resolves default sans/serif/monospace/cursive families; a lazy catalog scans standard, NixOS, XDG, and user font roots. Real weight/italic/mono/serif/cursive faces, CJK TTC faces selected by family name and locale, Noto script fallbacks (Arabic, Hebrew, Devanagari, Thai, Bengali, Tamil, and others), monochrome emoji fallback, and complex emoji clusters are covered. Locale-aware `loadDesktopTextEngine(locale)`/`loadDesktopHarfBuzzTextEngine(locale)` overloads and `HarfBuzzTextEngine.fontDiagnostics` expose configuration and missing-font warnings. Verified on Arch Linux WSL x86-64 through `LinuxSystemFontTest`, the Linux text showcase test, and the text sample render (CJK, real weights/italic/mono/serif, color emoji, complex emoji, bidi, and script fallbacks). |
| Browser system fonts | JS, browser Wasm | Canvas 2D shapes whole runs using the browser font stack and supplies glyph masks to all browser renderers. |
| IME composition | DOM, SDL Native, SDL JVM, SDL Wasm, iOS, Android | DOM composition events preserve provisional text until commit. Native and JVM SDL copy text from the raw event while it is valid. SDL Wasm installs DOM `compositionstart`/`compositionupdate`/`compositionend` capture listeners over SDL's hidden textarea and suppresses the duplicate SDL commit; `WasmPreeditBrowserTest` verifies the sequence in ChromeHeadless. iOS forwards UIKit marked text and cancellation; Android LatinIME provisional and committed edits matched Compose. |
| IME candidate placement | DOM, SDL Native, SDL JVM, iOS, Android | The browser anchors the editor to the laid-out caret. Native SDL and the bundled macOS JVM library passed candidate rectangle and cursor-offset readbacks. Mobile hosts place the whole decorated field inside the candidate rect when it fits, otherwise the caret. iOS and Android emulators kept fixed and scrollable bottom fields above the software keyboard. |

## Accessibility

DOM controls expose stable names, roles, checked state, collection attributes,
errors, focus and actions in both browser targets. SDL Wasm publishes the
retained semantics tree to a transparent DOM layer with ARIA roles, labels,
states, collection attributes, live regions and click/focus actions; the
`platform-sdl:wasmJsBrowserTest` verifies DOM publication and actions in
ChromeHeadless. Android JVM exposes virtual `AccessibilityNodeProvider` nodes,
including collection and text-editing actions. Android Native serializes the
semantics tree to an atomic snapshot file while accessibility is enabled;
`CompencilNativeActivity` polls it into the same virtual-node overlay and routes
actions back through `nativeAccessibilityAction` onto the SDL composition thread.
The snapshot codec has a JVM round-trip test and all eight samples export the JNI
entries, but TalkBack interaction on an Android Native device is not yet verified.
Native macOS uses AppKit and native iOS/tvOS use UIKit. AppKit automation and an
iOS simulator exercised actual native elements. JVM desktop, Linux, and Windows
(UI Automation) still use the in-process semantics tree; those hosts need native
UIA/AT-SPI bridges and hardware validation. VoiceOver/TalkBack interaction,
physical Apple mobile hardware, and Linux AT-SPI remain unverified.

## Verification commands

```bash
./gradlew jvmTest
./gradlew :platform-sdl:jvmTest --tests '*SdlDisplayListRendererTest*'
./gradlew :thorvg:jvmTest --tests '*ThorVgTextEngineTest*' --tests '*HarfBuzzTextEngineTest*'
./gradlew :thorvg:connectedAndroidDeviceTest
./gradlew :samples:material:macosArm64Test
./gradlew :samples:material:compileKotlinJs :samples:fluent:compileKotlinJs
./gradlew :samples:material:compileKotlinWasmJs :samples:fluent:compileKotlinWasmJs
./gradlew :samples:material:jsBrowserDevelopmentRun
./gradlew :samples:fluent:wasmJsBrowserDevelopmentRun
./gradlew :platform-sdl:compileKotlinMacosArm64
./gradlew :platform-sdl:compileKotlinMacosX64
./gradlew :platform-sdl:compileKotlinLinuxX64
./gradlew :platform-sdl:compileKotlinMingwX64
./gradlew :platform-sdl:compileKotlinIosSimulatorArm64
./gradlew :material3:compileAndroidMain
./gradlew :samples:material:linkDebugExecutableMacosArm64 :samples:fluent:linkDebugExecutableMacosArm64
./gradlew :samples:material:linkDebugExecutableMacosX64 :samples:fluent:linkDebugExecutableMacosX64
./gradlew :samples:material:linkDebugExecutableLinuxX64 :samples:fluent:linkDebugExecutableLinuxX64
./gradlew :benchmarks:material3-benchmark:linkMaterialBenchmarkReleaseExecutableLinuxX64 :benchmarks:fluent-benchmark:linkFluentBenchmarkReleaseExecutableLinuxX64
./gradlew :samples:material:linkDebugExecutableLinuxArm64 :samples:fluent:linkDebugExecutableLinuxArm64
./gradlew :samples:material:linkDebugExecutableMingwX64 :samples:fluent:linkDebugExecutableMingwX64
./gradlew :platform-sdl:wasmJsBrowserTest
./gradlew :platform-web:wasmJsBrowserTest
./gradlew :benchmarks:compencil:performanceGate
./gradlew :benchmarks:compencil:offscreen
./gradlew :benchmarks:compencil:jsBrowserTest :benchmarks:compencil:wasmJsBrowserTest
./gradlew :platform-sdl:deviceRendererProbe -PcompencilGpu=Vulkan
./gradlew :platform-sdl:linkDeviceRendererProbeDebugExecutableMacosX64
./platform-sdl/build/bin/macosX64/deviceRendererProbeDebugExecutable/deviceRendererProbe.kexe Metal
./gradlew :runtime:wasmWasiNodeTest --tests '*SaveableStateTest*'
./gradlew :renderer:wasmWasiNodeTest --tests '*SoftwareRendererTest*'
```

## Platform capability notes

- SDL3 owns desktop windows and input. The gallery links for macOS arm64/x64,
  Linux arm64/x64 and Windows x64. Browser hosts use `requestAnimationFrame`
  and DOM input events.
- Desktop density comes from the framebuffer-to-window size ratio. Web density
  follows `devicePixelRatio` up to 2. Android Native reads display density and
  user font scale from the Activity and updates the composition on configuration
  changes; this avoids SDL reporting a density of 1 on devices that return
  physical pixels as the logical window size. Its Activity also forwards system
  bar, IME, and cutout insets to the composition.
- **High DPI**. The SDL host maps logical pointer coordinates into framebuffer
  pixels. The web host resizes its backing buffer to the CSS viewport and DPR,
  capped at 2×. Chromium checks exercised desktop size and a 420×700 viewport at
  DPR 2.
- **Image decoding**. SDL hosts install the ThorVG decoder for SVG/PNG/JPEG/
  WebP/Lottie sources. The core Web host does not install a default
  `ImageDecoder`; browser applications must register one (Coil provides its own
  browser decoder) before decoding `ImageSource` values through core APIs.
- SDL and the browser deliver horizontal and vertical wheel input in framebuffer
  pixels. Each component bubbles along its own scroll axis. A standalone
  horizontal list also accepts a vertical mouse wheel.
- **Threading**: hosts run composition and input on the UI thread. SDL requires
  `-XstartOnFirstThread` on macOS for the JVM host. Snapshot apply detects
  conflicting writers atomically; `SnapshotThreadTest` exercises concurrent
  writers and verifies applied/version consistency.
- **Back phases**: Android JVM forwards predictive back via
  `OnBackAnimationCallback`; Android Native samples export the `nativeBackPhase`
  JNI entry and `CompencilNativeActivity` forwards start/progress/cancel/commit.
  Browser history back is handled by `WebApplicationHost`'s popstate guard;
  desktop Escape and ordinary Android back use `BackDispatcher`.
- **Rendering fallback contract**: non-source-over blend modes use the explicit
   software reference on all GPU backends; SDL and Web tests compare the Multiply
   result on that path. Supported GPU layers retain GPU composition, while
   unsupported large/anisotropic/Progressive filter trees use isolated CPU layer
   rendering. Browser WebGL2 tests and the bouncing-squares benchmark run in
   ChromeHeadless; WebGPU benchmark coverage remains open because headless
   Chrome exposes no `navigator.gpu`.
- The desktop galleries try the same installed TrueType faces on each OS and
  fall back to the bundled bitmap engine when no face can be loaded.
