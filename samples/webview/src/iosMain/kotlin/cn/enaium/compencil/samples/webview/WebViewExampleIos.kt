/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package cn.enaium.compencil.samples.webview

import cn.enaium.compencil.geometry.InsetsPx
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.AppleTextEngine
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.LocalTextEngine
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UIKitView
import cn.enaium.compencil.ui.WindowInsets
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSTimer
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObjectProtocol
import sdl3.SDL_RunApp

/** Entry point callable from the WebViewSample Xcode application. */
class WebViewExampleIosLauncher {
    fun run() {
        SDL_RunApp(0, null, webViewEntry, null)
    }
}

private fun sdlWebViewEntry(argc: Int, argv: CPointer<CPointerVar<ByteVar>>?): Int {
    runWebViewExample()
    return 0
}

private val webViewEntry = staticCFunction(::sdlWebViewEntry)

private fun runWebViewExample() {
    val engine = AppleTextEngine()
    val scale = platform.UIKit.UIScreen.mainScreen.scale.toFloat()
    val config = platform.UIKit.UIScreen.mainScreen.bounds.useContents {
        WindowConfig("Compencil WKWebView", size.width.toInt(), size.height.toInt())
    }
    val app = SdlApplication(contentDensity = scale)
    app.onRendererReady = { updateSafeInsets(app, scale) }
    val observers = observeSafeAreaChanges(app, scale)
    try {
        app.run(config) {
            CompositionLocalProvider(LocalTextEngine provides engine) {
                WebViewExample("UIKitView + WKWebView") { url, modifier ->
                    IosEmbeddedWebView(url, modifier)
                }
            }
        }
    } finally {
        val center = NSNotificationCenter.defaultCenter
        observers.forEach { observer -> center.removeObserver(observer) }
    }
}

private fun observeSafeAreaChanges(app: SdlApplication, scale: Float): List<NSObjectProtocol> {
    val center = NSNotificationCenter.defaultCenter
    val names = listOfNotNull(
        platform.UIKit.UIDeviceOrientationDidChangeNotification,
        platform.UIKit.UIApplicationDidChangeStatusBarOrientationNotification,
    )
    return names.map { name ->
        center.addObserverForName(name, null, NSOperationQueue.mainQueue) {
            updateSafeInsets(app, scale)
            NSTimer.scheduledTimerWithTimeInterval(0.1, repeats = false) { _ ->
                updateSafeInsets(app, scale)
            }
        }
    }
}

private fun updateSafeInsets(app: SdlApplication, scale: Float) {
    val sceneWindows = platform.UIKit.UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<platform.UIKit.UIWindowScene>()
        .flatMap { scene -> scene.windows.filterIsInstance<platform.UIKit.UIWindow>() }
    val windows = sceneWindows +
        platform.UIKit.UIApplication.sharedApplication.windows.filterIsInstance<platform.UIKit.UIWindow>()
    val window = windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull() ?: return
    val insets = window.safeAreaInsets.useContents {
        WindowInsets(
            systemBars = InsetsPx(
                left = left.toFloat() * scale,
                top = top.toFloat() * scale,
                right = right.toFloat() * scale,
                bottom = bottom.toFloat() * scale,
            ),
        )
    }
    app.updateWindowInsets(insets)
}

private class WebViewRequestTracker {
    var lastUrl: String? = null
}

/**
 * Minimal [UIKitView] wrapper around [WKWebView].
 *
 * The URL is only loaded when it changes, so recompositions that only touch
 * surrounding Compencil UI do not reload the page. [WKWebView] is released with
 * [UIKitView]'s release callback when the view leaves the composition or the
 * host window closes.
 */
@Composable
fun IosEmbeddedWebView(
    url: String,
    modifier: Modifier = Modifier,
) {
    val requests = remember { WebViewRequestTracker() }
    UIKitView(
        factory = {
            WKWebView(
                frame = CGRectMake(0.0, 0.0, 0.0, 0.0),
                configuration = WKWebViewConfiguration(),
            )
        },
        modifier = modifier,
        update = { webView ->
            val target = url.trim().ifEmpty { "about:blank" }
            if (requests.lastUrl != target) {
                val nsUrl = NSURL.URLWithString(target) ?: return@UIKitView
                requests.lastUrl = target
                webView.loadRequest(NSURLRequest(nsUrl))
            }
        },
        onRelease = { webView ->
            requests.lastUrl = null
            webView.stopLoading()
            webView.navigationDelegate = null
            webView.UIDelegate = null
        },
    )
}
