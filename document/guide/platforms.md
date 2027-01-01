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

### Native Android views

On Android JVM, `AndroidView` embeds an `android.view.View` through a
per-activity `FrameLayout` overlay above the SDL surface. The factory, update,
and release callbacks run on the Android main thread. Compencil synchronizes the
view's pixel bounds, visibility, and z-order during layout and scrolling; native
views receive their own touches and keyboard input while touches outside them
continue to the Compencil surface.

```kotlin
import android.webkit.WebView
import android.webkit.WebViewClient
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.AndroidView
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height

@Composable
fun EmbeddedWebView(url: String) {
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                webViewClient = WebViewClient()
                tag = url
                loadUrl(url)
            }
        },
        modifier = Modifier.fillMaxWidth().height(320.dp),
        update = { webView ->
            if (webView.tag != url) {
                webView.tag = url
                webView.loadUrl(url)
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.webViewClient = WebViewClient()
            webView.destroy()
        },
    )
}
```

The native view sits above Compencil drawing: Compencil popups and dialogs
cannot cover it, only root rectangular visibility and translation/scroll
synchronization are applied, and ancestor clips, non-rectangular clips, or
draw-time transforms and opacity are not mirrored. Android Native hosts do not
expose `AndroidView`. The runnable example lives in `samples/webview`; custom
Android hosts provide their overlay through `LocalAndroidViewHost`.

## iOS and native platforms

Native SDL hosts create AppKit or UIKit windows on Apple platforms. iOS uses
platform text shaping and UIKit accessibility elements. The same composition
code can run on macOS, Linux, and Windows native targets.

### Native UIKit views

On iOS and tvOS, `UIKitView` embeds a `UIView` through a transparent UIKit
overlay above the SDL root view. `SdlApplication` installs the per-window host
and provides it through `LocalUIKitViewHost`. The factory, update, and release
callbacks run on the main thread. Compencil synchronizes the native view's
frame, visibility, and z-order during layout and scrolling; the host passes
touches outside native views through to the SDL surface, while native views
receive their own touches and keyboard input.

```kotlin
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UIKitView
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration

private class WebViewRequestTracker {
    var lastUrl: String? = null
}

@Composable
fun EmbeddedWKWebView(url: String) {
    val requests = remember { WebViewRequestTracker() }
    UIKitView(
        factory = {
            WKWebView(
                frame = CGRectMake(0.0, 0.0, 0.0, 0.0),
                configuration = WKWebViewConfiguration(),
            )
        },
        modifier = Modifier.fillMaxWidth().height(320.dp),
        update = { webView ->
            if (requests.lastUrl != url) {
                val nsUrl = NSURL.URLWithString(url) ?: return@UIKitView
                requests.lastUrl = url
                webView.loadRequest(NSURLRequest(nsUrl))
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.navigationDelegate = null
            webView.UIDelegate = null
        },
    )
}
```

The native view sits above Compencil drawing: Compencil popups and dialogs
cannot cover it, only root rectangular visibility and frame/scroll updates are
applied, and ancestor clips, non-rectangular clips, draw-time transforms, or
opacity are not mirrored. The host does not arbitrate cooperative gestures
with Compencil scrolling; native views own touches inside their bounds. Custom
UIKit hosts provide their overlay through `LocalUIKitViewHost`. The runnable
WKWebView example lives in `samples/webview` (`samples/webview/ios` for Xcode).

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
