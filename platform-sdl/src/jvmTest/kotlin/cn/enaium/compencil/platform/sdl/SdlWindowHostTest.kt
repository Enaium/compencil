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

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.platform.AccessibilityAction
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SdlWindowHostTest {
    @Test
    fun hostOpensDispatchesToAndClosesIndependentWindows() {
        val host = SdlWindowHost(SdlRendererPreference.Software)
        var secondClicks = 0
        var secondId = -1L
        var secondOpen = false
        var closed = false
        var failure: Throwable? = null
        host.run(WindowConfig("Primary", 96, 64)) {
            Box(Modifier.fillMaxSize()) {}
            LaunchedEffect(Unit) {
                try {
                    val second = host.openWindow(WindowConfig("Secondary", 80, 56)) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .semantics { testTag = "secondary" }
                                .clickable { secondClicks++ },
                        ) {}
                    }
                    secondId = second.id
                    var frames = 0
                    while (host.accessibilityTree(second.id)?.root == null && frames++ < 60) {
                        withFrameNanos { }
                    }
                    val tree = assertNotNull(host.accessibilityTree(second.id))
                    val node = assertNotNull(tree.findNodeByTestTag("secondary"))
                    assertTrue(tree.performAction(node.id, AccessibilityAction.Click))
                    withFrameNanos { }
                    withFrameNanos { }
                    secondOpen = second.isOpen
                    second.close()
                    withFrameNanos { }
                    closed = !second.isOpen
                } catch (error: Throwable) {
                    failure = error
                } finally {
                    host.requestExit()
                }
            }
        }
        assertNull(failure)
        assertTrue(secondId > 0)
        assertTrue(secondOpen)
        assertTrue(closed)
        assertEquals(1, secondClicks)
        assertTrue(host.windows.isEmpty())
    }

    @Test
    fun openingAndClosingAWindowOutsideRunCreatesAndRemovesIt() {
        val host = SdlWindowHost(SdlRendererPreference.Software)
        val session = host.openWindow(WindowConfig("Queued", 64, 48)) {
            Box(Modifier.size(10.dp)) {}
        }
        assertTrue(session.isOpen)
        assertEquals(listOf<Long>(session.id), host.windows.map { it.id })
        session.updateConfig(WindowConfig("Updated", 72, 56))
        assertEquals("Updated", session.config.title)
        session.setContent { Box(Modifier.size(12.dp)) {} }
        session.close()
        assertEquals(false, session.isOpen)
        assertTrue(host.windows.isEmpty())
    }
}
