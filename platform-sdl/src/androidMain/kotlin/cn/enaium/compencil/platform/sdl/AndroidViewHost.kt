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

package cn.enaium.compencil.platform.sdl

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RelativeLayout
import cn.enaium.compencil.geometry.IntRect
import cn.enaium.compencil.ui.AndroidViewHost

/**
 * FrameLayout overlay above the SDL surface that owns all native Android views
 * created through [AndroidViewHost].
 *
 * The overlay is transparent and does not consume touches outside its child
 * views, so the SDL surface keeps receiving input elsewhere. Views are
 * positioned with translation after a single layout pass and updated in place
 * during Compencil scrolling.
 */
internal class AndroidViewOverlay(context: Context) :
    FrameLayout(context),
    AndroidViewHost {

    private class Entry(
        val view: View,
        var release: ((View) -> Unit)?,
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private val entries = HashMap<Long, Entry>()
    private var closed = false

    override val androidContext: Context
        get() = context

    init {
        setWillNotDraw(true)
        clipChildren = true
        clipToPadding = false
        isClickable = false
        isFocusable = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun attach(
        id: Long,
        view: View,
        bounds: IntRect,
        visible: Boolean,
        zIndex: Float,
        onRelease: ((View) -> Unit)?,
    ) {
        if (!onMainThread()) {
            mainHandler.post { attach(id, view, bounds, visible, zIndex, onRelease) }
            return
        }
        if (closed) {
            invokeRelease(view, onRelease)
            return
        }
        if (entries.containsKey(id)) return
        val params = LayoutParams(bounds.width.coerceAtLeast(0), bounds.height.coerceAtLeast(0))
        params.gravity = Gravity.TOP or Gravity.LEFT
        view.layoutParams = params
        view.translationX = bounds.left.toFloat()
        view.translationY = bounds.top.toFloat()
        view.visibility = if (visible && bounds.width > 0 && bounds.height > 0) View.VISIBLE else View.GONE
        view.z = zIndex
        addView(view)
        entries[id] = Entry(view, onRelease)
    }

    override fun update(
        id: Long,
        bounds: IntRect,
        visible: Boolean,
        zIndex: Float,
        onRelease: ((View) -> Unit)?,
    ) {
        if (!onMainThread()) {
            mainHandler.post { update(id, bounds, visible, zIndex, onRelease) }
            return
        }
        val entry = entries[id] ?: return
        entry.release = onRelease
        val view = entry.view
        val width = bounds.width.coerceAtLeast(0)
        val height = bounds.height.coerceAtLeast(0)
        val params = view.layoutParams as? LayoutParams
        if (params != null && (params.width != width || params.height != height)) {
            params.width = width
            params.height = height
            view.layoutParams = params
        }
        view.translationX = bounds.left.toFloat()
        view.translationY = bounds.top.toFloat()
        val visibility = if (visible && width > 0 && height > 0) View.VISIBLE else View.GONE
        if (view.visibility != visibility) view.visibility = visibility
        if (view.z != zIndex) view.z = zIndex
    }

    override fun detach(id: Long) {
        if (!onMainThread()) {
            mainHandler.post { detach(id) }
            return
        }
        val entry = entries.remove(id) ?: return
        removeView(entry.view)
        invokeRelease(entry)
    }

    /** Removes every attached view and invokes its release callback exactly once. */
    fun releaseAll() {
        if (!onMainThread()) {
            mainHandler.post { releaseAll() }
            return
        }
        if (closed) return
        closed = true
        if (entries.isEmpty()) return
        val pending = entries.values.toList()
        entries.clear()
        for (entry in pending) {
            removeView(entry.view)
            invokeRelease(entry)
        }
    }

    private fun invokeRelease(entry: Entry) {
        val callback = entry.release
        entry.release = null
        invokeRelease(entry.view, callback)
    }

    private fun invokeRelease(view: View, callback: ((View) -> Unit)?) {
        if (callback == null) return
        try {
            callback.invoke(view)
        } catch (error: Throwable) {
            Log.e(TAG, "AndroidView release callback failed", error)
        }
    }

    private fun onMainThread(): Boolean = Looper.myLooper() == Looper.getMainLooper()

    private companion object {
        const val TAG = "CompencilAndroidView"
    }
}

/** Installs and removes the per-activity native view overlay. */
internal object AndroidViewHostInstaller {
    fun install(activity: Activity, parent: ViewGroup): AndroidViewOverlay {
        val overlay = AndroidViewOverlay(activity)
        val params = if (parent is RelativeLayout) {
            RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        } else {
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
        parent.addView(overlay, params)
        return overlay
    }

    fun uninstall(parent: ViewGroup?, overlay: AndroidViewOverlay) {
        overlay.releaseAll()
        parent?.removeView(overlay)
    }
}
