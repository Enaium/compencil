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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.IntRect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.LocalUIKitViewHost
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UIKitView
import cn.enaium.compencil.ui.UIKitViewHost
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.size
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.UIKit.*
import kotlin.test.*

class UIKitViewTest {
    @Test
    fun overlaySyncsFramesVisibilityOrderAndHitTesting() {
        val root = UIView(frame = CGRectMake(0.0, 0.0, 300.0, 200.0))
        val overlay = UIKitViewOverlay({ root }, 3.0)
        val first = UIView(frame = CGRectMake(0.0, 0.0, 1.0, 1.0))
        val second = UIView(frame = CGRectMake(0.0, 0.0, 1.0, 1.0))
        var releases = 0

        overlay.attach(1, first, IntRect(30, 60, 120, 180), true, 0f) { releases++ }
        first.frame.useContents {
            assertEquals(10.0, origin.x)
            assertEquals(20.0, origin.y)
            assertEquals(30.0, size.width)
            assertEquals(40.0, size.height)
        }
        assertFalse(first.hidden)
        assertTrue(overlay.subviews.contains(first))

        overlay.attach(2, second, IntRect(0, 0, 60, 60), true, 1f) { releases++ }
        assertEquals(second, overlay.subviews.lastOrNull())

        overlay.update(1, IntRect(60, 30, 180, 120), true, 2f) { releases++ }
        first.frame.useContents {
            assertEquals(20.0, origin.x)
            assertEquals(10.0, origin.y)
            assertEquals(40.0, size.width)
            assertEquals(30.0, size.height)
        }
        assertEquals(first, overlay.subviews.lastOrNull())
        assertNull(overlay.hitTest(CGPointMake(290.0, 190.0), withEvent = null))
        assertEquals(first, overlay.hitTest(CGPointMake(25.0, 15.0), withEvent = null))

        overlay.update(1, IntRect(60, 30, 180, 120), false, 2f) { releases++ }
        assertTrue(first.hidden)

        overlay.detach(2)
        assertEquals(1, releases)
        assertFalse(overlay.subviews.contains(second))

        overlay.close()
        assertEquals(2, releases)
        assertNull(overlay.superview)

        var lateRelease = 0
        overlay.attach(3, UIView(frame = CGRectMake(0.0, 0.0, 1.0, 1.0)), IntRect(0, 0, 30, 30), true, 0f) {
            lateRelease++
        }
        assertEquals(1, lateRelease)
    }

    @Test
    fun overlayReattachesWhenRootViewIsReplaced() {
        var root = UIView(frame = CGRectMake(0.0, 0.0, 300.0, 200.0))
        val overlay = UIKitViewOverlay({ root }, 3.0)
        val native = UIView(frame = CGRectMake(0.0, 0.0, 1.0, 1.0))
        overlay.attach(1, native, IntRect(30, 60, 120, 180), true, 0f, null)
        assertTrue(root == overlay.superview)

        val replacement = UIView(frame = CGRectMake(0.0, 0.0, 600.0, 400.0))
        root = replacement
        overlay.ensureAttached()
        assertTrue(replacement == overlay.superview)
        assertTrue(replacement.subviews.contains(overlay))
        assertTrue(overlay.subviews.contains(native))
        overlay.frame.useContents {
            assertEquals(600.0, size.width)
            assertEquals(400.0, size.height)
        }

        overlay.close()
        assertNull(overlay.superview)
    }

    @Test
    fun compositionAttachesUpdatesAndReleasesNativeView() {
        val show = mutableStateOf(true)
        val host = RecordingUIKitViewHost()
        val nativeView = UIView(frame = CGRectMake(0.0, 0.0, 1.0, 1.0))
        var updates = 0
        var releases = 0

        UiComposition().use { ui ->
            ui.density = Density(3f, 1f)
            ui.setContent {
                CompositionLocalProvider(LocalUIKitViewHost provides host) {
                    Box(Modifier.size(200.dp)) {
                        if (show.value) {
                            UIKitView(
                                factory = { nativeView },
                                modifier = Modifier.size(100.dp),
                                update = { updates++ },
                                onRelease = { releases++ },
                            )
                        }
                    }
                }
            }
            ui.render(600, 600)
            val attached = host.entries.values.single()
            assertEquals(IntRect(0, 0, 300, 300), attached.bounds)
            assertTrue(attached.visible)
            assertTrue(updates >= 1)

            show.value = false
            ui.render(600, 600)
            assertTrue(host.entries.isEmpty())
            assertEquals(1, releases)
        }
    }

    private class RecordingEntry(
        val view: UIView,
        var bounds: IntRect,
        var visible: Boolean,
        var zIndex: Float,
        var release: ((UIView) -> Unit)?,
    )

    private class RecordingUIKitViewHost : UIKitViewHost {
        val entries = linkedMapOf<Long, RecordingEntry>()

        override fun attach(
            id: Long,
            view: UIView,
            bounds: IntRect,
            visible: Boolean,
            zIndex: Float,
            onRelease: ((UIView) -> Unit)?,
        ) {
            entries[id] = RecordingEntry(view, bounds, visible, zIndex, onRelease)
        }

        override fun update(
            id: Long,
            bounds: IntRect,
            visible: Boolean,
            zIndex: Float,
            onRelease: ((UIView) -> Unit)?,
        ) {
            val entry = entries[id] ?: return
            entry.bounds = bounds
            entry.visible = visible
            entry.zIndex = zIndex
            entry.release = onRelease
        }

        override fun detach(id: Long) {
            val entry = entries.remove(id) ?: return
            val callback = entry.release
            entry.release = null
            callback?.invoke(entry.view)
        }
    }
}
