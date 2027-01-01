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

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.geometry.IntRect
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.ui.LocalUIKitViewHost
import cn.enaium.compencil.ui.UIKitViewHost
import cn.enaium.sdl.SDLWindow
import cn.enaium.sdl.nativePtr
import kotlinx.cinterop.CValue
import kotlinx.cinterop.interpretObjCPointer
import kotlinx.cinterop.rawValue
import platform.CoreGraphics.CGPoint
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectMake
import platform.Foundation.*
import platform.UIKit.*
import sdl3.SDL_GetPointerProperty
import sdl3.SDL_GetWindowProperties
import sdl3.SDL_PROP_WINDOW_UIKIT_WINDOW_POINTER

internal actual fun createSdlPlatformViewHost(window: SDLWindow): SdlPlatformViewHost? {
    val properties = SDL_GetWindowProperties(window.nativePtr)
    val pointer = SDL_GetPointerProperty(properties, SDL_PROP_WINDOW_UIKIT_WINDOW_POINTER, null) ?: return null
    val nativeWindow = interpretObjCPointer<platform.UIKit.UIWindow>(pointer.rawValue)
    val output = window.sizeInPixels
    val logical = window.size
    val fallback = platform.UIKit.UIScreen.mainScreen.scale.let { if (it > 0.0) it else 1.0 }
    val scale = if (logical.x > 0f && output.x > 0) output.x.toDouble() / logical.x else fallback
    return SdlUIKitPlatformViewHost(nativeWindow, scale)
}

private fun onMainThread(): Boolean = NSThread.isMainThread()

private fun postToMain(block: () -> Unit) {
    NSOperationQueue.mainQueue.addOperationWithBlock(block)
}

private class SdlUIKitPlatformViewHost(
    window: platform.UIKit.UIWindow,
    scale: Double,
) : SdlPlatformViewHost {
    private val overlay = UIKitViewOverlay({ window.rootViewController?.view }, scale)
    private val host = UIKitViewHostAdapter(overlay)

    override fun ProvideContent(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalUIKitViewHost provides host) {
            content()
        }
    }

    override fun sync() {
        overlay.ensureAttached()
    }

    override fun close() {
        overlay.close()
    }
}

/**
 * A transparent UIKit container above the SDL root view that owns native views
 * created through [UIKitViewHost].
 *
 * Touches that do not land on a native child pass through to the SDL surface.
 * Views are positioned in points from Compencil pixel bounds and reordered by
 * z-index; layout and lifecycle calls may arrive from any thread and are
 * marshalled onto the main thread.
 */
internal class UIKitViewOverlay(
    rootViewProvider: () -> platform.UIKit.UIView?,
    private val contentScale: Double,
) : platform.UIKit.UIView(
    rootViewProvider()?.bounds ?: CGRectMake(0.0, 0.0, 0.0, 0.0),
) {

    private class Entry(
        val view: platform.UIKit.UIView,
        var zIndex: Float,
        var release: ((platform.UIKit.UIView) -> Unit)?,
    )

    private val entries = linkedMapOf<Long, Entry>()
    private var closed = false
    private var rootProvider: (() -> platform.UIKit.UIView?)? = rootViewProvider

    init {
        autoresizingMask =
            platform.UIKit.UIViewAutoresizingFlexibleWidth or platform.UIKit.UIViewAutoresizingFlexibleHeight
        clipsToBounds = true
        isAccessibilityElement = false
        ensureAttached()
    }

    /**
     * Reattaches to the window's current root view if SDL replaced its
     * rendering view (for example after a GPU renderer recovery).
     */
    fun ensureAttached() {
        if (!onMainThread()) {
            postToMain { ensureAttached() }
            return
        }
        if (closed) return
        val root = rootProvider?.invoke() ?: return
        if (superview != root) {
            removeFromSuperview()
            setFrame(root.bounds)
            root.addSubview(this)
        }
    }

    override fun hitTest(point: CValue<CGPoint>, withEvent: platform.UIKit.UIEvent?): platform.UIKit.UIView? {
        val hit = super.hitTest(point, withEvent = withEvent)
        return if (hit === this) null else hit
    }

    fun attach(
        id: Long,
        view: platform.UIKit.UIView,
        bounds: IntRect,
        visible: Boolean,
        zIndex: Float,
        onRelease: ((platform.UIKit.UIView) -> Unit)?,
    ) {
        if (!onMainThread()) {
            postToMain { attach(id, view, bounds, visible, zIndex, onRelease) }
            return
        }
        if (closed) {
            invokeRelease(view, onRelease)
            return
        }
        if (entries.containsKey(id)) return
        applyFrame(view, bounds)
        applyVisibility(view, visible, bounds)
        addSubview(view)
        entries[id] = Entry(view, zIndex, onRelease)
        applyOrder()
    }

    fun update(
        id: Long,
        bounds: IntRect,
        visible: Boolean,
        zIndex: Float,
        onRelease: ((platform.UIKit.UIView) -> Unit)?,
    ) {
        if (!onMainThread()) {
            postToMain { update(id, bounds, visible, zIndex, onRelease) }
            return
        }
        val entry = entries[id] ?: return
        val orderChanged = entry.zIndex != zIndex
        entry.zIndex = zIndex
        entry.release = onRelease
        applyFrame(entry.view, bounds)
        applyVisibility(entry.view, visible, bounds)
        if (orderChanged) applyOrder()
    }

    fun detach(id: Long) {
        if (!onMainThread()) {
            postToMain { detach(id) }
            return
        }
        val entry = entries.remove(id) ?: return
        entry.view.removeFromSuperview()
        invokeRelease(entry)
    }

    fun close() {
        if (!onMainThread()) {
            postToMain { close() }
            return
        }
        if (closed) return
        closed = true
        val pending = entries.values.toList()
        entries.clear()
        for (entry in pending) {
            entry.view.removeFromSuperview()
            invokeRelease(entry)
        }
        removeFromSuperview()
        rootProvider = null
    }

    private fun applyFrame(view: platform.UIKit.UIView, bounds: IntRect) {
        val frame = CGRectMake(
            bounds.left / contentScale,
            bounds.top / contentScale,
            bounds.width / contentScale,
            bounds.height / contentScale,
        )
        view.setFrame(frame)
    }

    private fun applyVisibility(
        view: platform.UIKit.UIView,
        visible: Boolean,
        bounds: IntRect,
    ) {
        view.hidden = !visible || bounds.width <= 0 || bounds.height <= 0
    }

    private fun applyOrder() {
        for (entry in entries.values.sortedBy { it.zIndex }) {
            bringSubviewToFront(entry.view)
        }
    }

    private fun invokeRelease(entry: Entry) {
        val callback = entry.release
        entry.release = null
        invokeRelease(entry.view, callback)
    }

    private fun invokeRelease(
        view: platform.UIKit.UIView,
        callback: ((platform.UIKit.UIView) -> Unit)?,
    ) {
        if (callback == null) return
        try {
            callback.invoke(view)
        } catch (error: Throwable) {
            println("CompencilUIKitView release callback failed: $error")
        }
    }
}

private class UIKitViewHostAdapter(
    private val overlay: UIKitViewOverlay,
) : UIKitViewHost {
    override fun attach(
        id: Long,
        view: platform.UIKit.UIView,
        bounds: IntRect,
        visible: Boolean,
        zIndex: Float,
        onRelease: ((platform.UIKit.UIView) -> Unit)?,
    ) = overlay.attach(id, view, bounds, visible, zIndex, onRelease)

    override fun update(
        id: Long,
        bounds: IntRect,
        visible: Boolean,
        zIndex: Float,
        onRelease: ((platform.UIKit.UIView) -> Unit)?,
    ) = overlay.update(id, bounds, visible, zIndex, onRelease)

    override fun detach(id: Long) = overlay.detach(id)
}
