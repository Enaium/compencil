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
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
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

package cn.enaium.compencil.samples.fluent

import cn.enaium.compencil.geometry.InsetsPx
import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.thorvg.ThorVgTextEngine
import cn.enaium.compencil.ui.LocalTextEngine
import cn.enaium.compencil.ui.WindowInsets
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile
import platform.UIKit.UIScreen
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.posix.memcpy
import sdl3.SDL_RunApp

private var pendingFontPath: String? = null

/** Entry point callable from the Material Xcode application. */
class FluentGalleryIosLauncher {
    fun run(fontPath: String?) {
        pendingFontPath = fontPath
        SDL_RunApp(0, null, galleryEntry, null)
    }
}

private fun sdlGalleryEntry(argc: Int, argv: CPointer<CPointerVar<ByteVar>>?): Int {
    runGallery(pendingFontPath)
    return 0
}

private val galleryEntry = staticCFunction(::sdlGalleryEntry)

private fun runGallery(fontPath: String?) {
    val engine = fontPath?.let(::loadFontEngine)
    val scale = UIScreen.mainScreen.scale.toFloat()
    val config = UIScreen.mainScreen.bounds.useContents {
        WindowConfig("Compencil · Fluent Gallery", size.width.toInt(), size.height.toInt())
    }
    try {
        val app = SdlApplication(contentDensity = scale)
        app.onRendererReady = { updateSafeInsets(app, scale) }
        app.run(config) {
            CompositionLocalProvider(LocalTextEngine provides (engine ?: BitmapTextEngine)) {
                FluentGalleryApp()
            }
        }
    } finally {
        engine?.close()
    }
}

private fun updateSafeInsets(app: SdlApplication, scale: Float) {
    val sceneWindows = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
    val windows = sceneWindows + UIApplication.sharedApplication.windows.filterIsInstance<UIWindow>()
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

private fun loadFontEngine(path: String): ThorVgTextEngine? {
    val data = NSData.dataWithContentsOfFile(path) ?: return null
    if (data.length == 0uL) return null
    val bytes = ByteArray(data.length.toInt())
    bytes.usePinned { pinned ->
        memcpy(pinned.addressOf(0), data.bytes, data.length)
    }
    return runCatching { ThorVgTextEngine(bytes, "compencil-fluentl-ios") }.getOrNull()
}
