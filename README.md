<p align="center">
  <img src="compencil.svg" width="96" height="96" alt="Compencil logo">
</p>

# Compencil

**A GPU-first, Compose-style declarative UI framework for Kotlin Multiplatform.**

[![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/runtime?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/runtime)

Compencil is an independent UI toolkit, not a repackaging of Jetpack Compose. It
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

The latest core libraries and compiler are **0.1.7** (developer preview); the
independent utilities are Navigation `0.1.3`, Koin `0.1.1`, Coil `0.1.2`, and
Paging `0.1.1`. Compencil delivers an end-to-end vertical slice: Composition
runtime, retained UI tree, layout, input, text, display lists, GPU and software
rendering, Material 3 and Fluent 2 galleries, a dedicated text showcase, and
desktop/mobile/web hosts. The current tree adds Material 3 and Fluent 2
scrolling stress benchmark suites, draw-phase popup, menu, dialog, and control
animations with state-backed popup anchoring, SDL_GPU uniform-scale fast paths
and lazy pipeline startup, and native Linux x64 and Windows x64 benchmark
evidence. Existing surface includes DOM accessibility and IME composition for
SDL Wasm, locale-aware resources, predictive-back phases on Android, live-resize
and trackpad fixes, expanded Foundation components (`Image`/`AnimatedImage`
options, `Icon` overloads, selection, tooltips, marquee, context menus),
offscreen external-frame rendering through `ExternalSurface` and
`OffscreenFramePool`, and Kotlin Multiplatform benchmarks including desktop
native and JS/Wasm browser targets. API and component parity with Jetpack
Compose is not complete; see the
[release notes](docs/RELEASE_NOTES_0.1.7.md),
[compatibility matrix](docs/COMPATIBILITY.md), and
[platform matrix](PLATFORM_MATRIX.md).

Supported library targets include JVM, Android, JS, Wasm, macOS, Linux, Windows,
iOS, tvOS, watchOS, and Android Native. Rendering backs onto SDL_GPU (Vulkan
first, then Metal/OpenGL/GLES), WebGPU/WebGL2 in the browser, or the portable
software rasterizer.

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
    MaterialTheme(colorScheme = lightColorScheme()) {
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

## Run the galleries

Launch the Material Gallery with its Kotlin Multiplatform JVM task:

```bash
./gradlew :samples:material:runJvm
```

Launch the dedicated Fluent 2 Gallery in its own SDL window:

```bash
./gradlew :samples:fluent:runJvm
```

The tiny sample is the minimal Compose-style greeting application. It shares
the same source across Android, JVM, JS, Wasm, native desktops, and iOS:

```bash
./gradlew :samples:tiny:runJvm
./gradlew :samples:tiny:jsBrowserDevelopmentRun
./gradlew :samples:tiny:wasmJsBrowserDevelopmentRun
./gradlew :samples:tiny:linkDebugExecutableMacosArm64
./gradlew :samples:tiny:android:assembleDebug
```

Both macOS launchers supply `-XstartOnFirstThread` for SDL's Cocoa window.

The text sample is a scrollable typography showcase for the shared text API:
sizes, weights, colors, decorations, alignment, wrapping, scripts, and the
Material 3 type scale. It targets the same platform matrix:

```bash
./gradlew :samples:text:runJvm
./gradlew :samples:text:jsBrowserDevelopmentRun
./gradlew :samples:text:wasmJsBrowserDevelopmentRun
./gradlew :samples:text:linkDebugExecutableMacosArm64
./gradlew :samples:text:android:assembleDebug
```

The Koin utility sample demonstrates constructor injection and ViewModel
resolution through Compencil. Utility projects live under `utilities/` and use
the `:utilities` Gradle path prefix.

```bash
./gradlew :utilities:koin:koin-sample:jvmRun
./gradlew :utilities:koin:koin-sample:jsBrowserDevelopmentRun
./gradlew :utilities:koin:koin-sample:wasmJsBrowserDevelopmentRun
./gradlew :utilities:koin:koin-sample:android:assembleDebug
```

The Coil utility exposes its public API under the
`cn.enaium.compencil.coil` package family. It includes `coil-network-core`
with `NetworkClient`, `NetworkFetcher`, HTTP request extras and
`CacheStrategy`; concrete transports are supplied by the application.
`coil-network-cache-control` adds HTTP `Cache-Control` handling. `DiskCache`
persists encoded responses with an LRU index on JVM, Android, Kotlin/Native
and Node.js; WASM and browser JavaScript are intentionally unsupported.
The request pipeline includes `Extras`, `Uri`, `EventListener`,
`Transformation`, and `DecodeUtils`; `coil-compose` includes `AsyncImage`,
`SubcomposeAsyncImage`, `AsyncImagePainter`, model-equality and preview
handlers, and `ConstraintsSizeResolver`/`DrawScopeSizeResolver`. Compencil
uses in-memory `ByteArray` image sources and network bodies and Compencil UI
types instead of Okio, Skia, and AndroidX Compose dependencies. Configure it
with a directory and size:

```kotlin
val loader = ImageLoader.Builder(context)
    .diskCache("/path/to/coil-cache", maxSizeBytes = 100L * 1024 * 1024)
    .networkFetcher { client }
    .build()
```

The sample exercises the ported request pipeline and `AsyncImage` with an
in-memory bitmap and a base64 PNG data URI:

```bash
./gradlew :utilities:coil:coil-sample:jvmRun
./gradlew :utilities:coil:coil-sample:jsBrowserDevelopmentRun
./gradlew :utilities:coil:coil-sample:wasmJsBrowserDevelopmentRun
./gradlew :utilities:coil:coil-sample:android:assembleDebug
```

The Paging utility ports AndroidX Paging 3.5.3 core, Compose integration,
testing utilities, JVM/Android Executor transforms, and legacy Paging 2
compatibility. `Pager`, `PagingSource`, `RemoteMediator`, transforms,
`collectAsLazyPagingItems`, `LazyPagingItems`, `TestPager`, static test sources,
snapshot helpers, and legacy `DataSource`/`PagedList` APIs live in the
`cn.enaium.compencil.paging` namespace. JVM/Android legacy mapping pulls
`androidx.arch.core:core-common` from Google Maven, so configure `google()` in
your repositories if necessary. The sample loads 500 generated items with
placeholders, refresh, retry and append states:

```bash
./gradlew :utilities:paging:paging-sample:jvmRun
./gradlew :utilities:paging:paging-sample:jsBrowserDevelopmentRun
./gradlew :utilities:paging:paging-sample:wasmJsBrowserDevelopmentRun
./gradlew :utilities:paging:paging-sample:android:assembleDebug
```

For a native desktop executable:

```bash
./gradlew :samples:material:linkDebugExecutableMacosArm64 \
  :samples:fluent:linkDebugExecutableMacosArm64 \
  :utilities:paging:paging-sample:linkDebugExecutableMacosArm64
./samples/material/build/bin/macosArm64/debugExecutable/material.kexe
./samples/fluent/build/bin/macosArm64/debugExecutable/fluent.kexe
./utilities/paging/paging-sample/build/bin/macosArm64/debugExecutable/paging-sample.kexe
```

Run a browser gallery by choosing its sample and Kotlin target:

```bash
./gradlew :samples:material:jsBrowserDevelopmentRun
./gradlew :samples:material:wasmJsBrowserDevelopmentRun
./gradlew :samples:fluent:jsBrowserDevelopmentRun
./gradlew :samples:fluent:wasmJsBrowserDevelopmentRun
```

### Android Native

Every sample APK contains both the Android JVM host and an Android Native
host with `libmain.so` for all four Android ABIs. Android Native requires
API 26 or newer because the linked SDL audio driver depends on AAudio. Build
the APKs with the regular Android tasks:

```bash
./gradlew :samples:material:android:assembleDebug \
  :samples:fluent:android:assembleDebug \
  :samples:tiny:android:assembleDebug \
  :samples:text:android:assembleDebug \
  :utilities:navigation:navigation-sample:android:assembleDebug \
  :utilities:koin:koin-sample:android:assembleDebug \
  :utilities:coil:coil-sample:android:assembleDebug \
  :utilities:paging:paging-sample:android:assembleDebug
```

The two hosts are exposed as separate launcher entries
(`Compencil <sample>` and `Compencil <sample> Native`). Launch the native host
explicitly with `CompencilNativeActivity`, for example:

```bash
adb install -r samples/material/android/build/outputs/apk/debug/android-debug.apk
adb shell am start -n cn.enaium.compencil.samples.material.android/cn.enaium.compencil.platform.sdl.CompencilNativeActivity
```

The Android Native host reads framework density and font scale from the
Activity, keeps them updated across configuration changes, publishes IME and
cutout insets to the composition, and forwards system Back through an
asynchronous JNI bridge before finishing. System fonts load one CJK/Latin
primary face plus a lazy color-emoji face instead of reading every installed
font. The sample build files configure the four Android Native targets and
package `libmain.so` directly; no custom Gradle plugin is required. Debug APKs
carry all four ABIs for adb testing; use `bundleRelease` (Android App Bundle)
for distribution so the store can split native libraries per ABI.

## Documentation

- [User guide](https://compencil.enaium.cn)
- [Utilities guide](document/guide/utilities.md)
- [Release notes](docs/RELEASE_NOTES_0.1.7.md)
- [Compatibility matrix](docs/COMPATIBILITY.md)
- [Platform matrix](PLATFORM_MATRIX.md)
- [Architecture](ARCHITECTURE.md)
- [Development and release guide](AGENTS.md)

## License

The core libraries are MIT. Ported Navigation, Koin, Coil and Paging utilities
retain the upstream Apache 2.0 copyright blocks, with the Compencil copyright
line added.
