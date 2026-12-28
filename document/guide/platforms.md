---
title: Windows and platforms
description: Run Compencil on desktop, mobile, and the web.
---

# Windows and platforms

Compencil separates the UI composition from the window host. A host creates a
surface, publishes window state, forwards input, and drives frames.

## Desktop with SDL

```kotlin
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication

fun main() {
    SdlApplication().run(
        WindowConfig(
            title = "My Compencil app",
            width = 960,
            height = 640,
        ),
    ) {
        App()
    }
}
```

`SdlApplication` selects a renderer, creates the window, forwards pointer and
keyboard events, and presents frames. Kotlin/Native desktop executables run on
the main thread; JVM hosts on macOS need `-XstartOnFirstThread`.

## Browser

The browser host mounts the same composition into a page, forwards DOM pointer
and composition events, and presents through WebGPU, WebGL2, or Canvas 2D. The
sample modules include JS and Wasm browser targets. For full-page applications,
`WebApplicationHost(fillViewport = true)` sizes the canvas to the browser
viewport and updates it on window resize; the bundled browser samples use this
mode.

Browser back history and Escape reach the window back dispatcher. The browser
host installs a history guard so an enabled `BackHandler` or modal receives
`popstate` before history exits. SDL Wasm also mirrors the semantics tree into
a transparent DOM accessibility layer and captures DOM IME composition events
over the SDL canvas.

## Android

Use `SdlApplicationActivity` as the activity base and provide the window
configuration and composable content. The activity forwards size, insets, IME,
and system back events, including API 34 predictive back phases. The IME owns
its dismissal before the UI back chain runs. Android JVM exposes a virtual
accessibility node provider; Android Native samples bridge their semantics
snapshot through `CompencilNativeActivity`'s virtual node overlay.
On background/foreground transitions the host keeps the composition alive and
preserves the selected GPU renderer while SDL recreates the window surface; the
first resumed frame waits for that surface before presenting.

## iOS and native platforms

Native SDL hosts create AppKit or UIKit windows on Apple platforms. iOS uses
platform text shaping and UIKit accessibility elements. The same composition
code can run on macOS, Linux, and Windows native targets.

## Rendering and effects

SDL_GPU (Vulkan/Metal), OpenGL/GLES, WebGL2, and WebGPU render `graphicsLayer`,
alpha groups, and blur layers into offscreen textures with correct premultiplied
compositing. Arbitrary path clips are evaluated in GPU clip chains on the SDL
GPU and web backends; the software rasterizer remains the reference and
fallback. Supported GPU blur layers use normalized filters and non-blur layer filters are
isolated to per-layer CPU fallbacks. Procedural `Brush.Shader` currently falls
back to the CPU frame renderer on GPU backends.

External video, camera, WebView, or GPU renderer output can be embedded with
`ExternalSurface`; see [Text, images, and icons](/guide/text-graphics) for the
frame-pool and OpenGL zero-copy path. Frame notifications redraw without
recomposing the surface caller.

## Composition host

If you are embedding Compencil in a custom host, create a `UiComposition`,
provide platform state (density, insets, window size, appearance, text engine),
send input events, and call `sendFrame` and `render` once per frame. See the
platform API and the repository samples for a complete host implementation.

## Platform status

Targets and verified device coverage vary. Check the repository platform matrix
for the current evidence rather than assuming that a target that compiles also
has verified GPU presentation or accessibility.
