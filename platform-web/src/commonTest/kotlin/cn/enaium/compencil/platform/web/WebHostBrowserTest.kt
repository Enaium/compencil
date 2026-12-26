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

package cn.enaium.compencil.platform.web

import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.ImageDecoders
import cn.enaium.compencil.graphics.ImageSource
import cn.enaium.compencil.graphics.loadImageBitmap
import cn.enaium.compencil.graphics.decode
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.ui.BackHandler
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.fillMaxSize
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.math.max
import kotlin.math.min
import kotlin.test.assertTrue
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLCanvasElement
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.test.runTest
import org.w3c.dom.events.Event
import kotlin.coroutines.resume

@OptIn(ExperimentalEncodingApi::class)
class WebHostBrowserTest {
    @Test
    fun hostOpensUpdatesAndClosesIndependentWindows() {
        val body = requireNotNull(document.body)
        val before = body.querySelectorAll("canvas:not([aria-hidden])").length
        val host = WebApplicationHost(WebRenderBackend.Software)
        try {
            host.run(WindowConfig("First", 96, 64)) {
                Box(Modifier.fillMaxSize()) { Text("First window") }
            }
            assertEquals(1, host.windows.size)
            val first = host.windows.single()
            assertTrue(first.isOpen)
            assertEquals("First", first.config.title)
            val second = host.openWindow(WindowConfig("Second", 120, 80)) {
                Box(Modifier.fillMaxSize()) { Text("Second window") }
            }
            assertEquals(2, host.windows.size)
            assertTrue(host.windows.any { it === first } && host.windows.any { it === second })
            assertTrue(second.id != first.id)
            assertEquals(before + 2, body.querySelectorAll("canvas:not([aria-hidden])").length)

            second.updateConfig(WindowConfig("Updated", 160, 90))
            assertEquals("Updated", second.config.title)
            assertEquals(160, second.config.width)
            second.setContent { Box(Modifier.fillMaxSize()) { Text("Replaced") } }

            second.close()
            assertFalse(second.isOpen)
            assertEquals(1, host.windows.size)
            assertEquals(first, host.windows.single())
            assertEquals(before + 1, body.querySelectorAll("canvas:not([aria-hidden])").length)

            second.close()
            host.closeAll()
            assertFalse(first.isOpen)
            assertTrue(host.windows.isEmpty())
            assertEquals(before, body.querySelectorAll("canvas:not([aria-hidden])").length)
        } finally {
            host.closeAll()
        }
        assertNotNull(body)
        assertTrue(ImageDecoders.all().any { it === BrowserImageDecoder })
    }

    @Test
    fun fillViewportCanvasTracksBrowserViewport() {
        val host = WebApplicationHost(WebRenderBackend.Software, fillViewport = true)
        try {
            host.run(WindowConfig("Fill", 96, 64)) {
                Box(Modifier.fillMaxSize()) {}
            }
            val surface = requireNotNull(document.body?.lastElementChild)
            val canvas = requireNotNull(surface.querySelector("canvas") as? HTMLCanvasElement)
            fun assertViewport() {
                val expectedWidth = max(1, window.innerWidth)
                val expectedHeight = max(1, window.innerHeight)
                assertEquals("${expectedWidth}px", canvas.style.width)
                assertEquals("${expectedHeight}px", canvas.style.height)
                val dpr = min(window.devicePixelRatio.takeIf { it > 0.0 } ?: 1.0, 2.0)
                assertEquals(max(1, (expectedWidth * dpr).toInt()), canvas.width)
                assertEquals(max(1, (expectedHeight * dpr).toInt()), canvas.height)
                val rect = canvas.getBoundingClientRect()
                assertEquals(expectedWidth.toDouble(), rect.width)
                assertEquals(expectedHeight.toDouble(), rect.height)
            }
            assertViewport()
            host.windows.single().updateConfig(WindowConfig("Fill Updated", 300, 200))
            assertEquals("Fill Updated", host.windows.single().config.title)
            assertEquals(300, host.windows.single().config.width)
            assertViewport()
            window.dispatchEvent(Event("resize"))
            assertViewport()
        } finally {
            host.closeAll()
        }
    }

    @Test
    fun browserPopStateDispatchesBackBeforeHistoryExits() = runTest {
        val host = WebApplicationHost(WebRenderBackend.Software)
        var backs = 0
        try {
            host.run(WindowConfig("Back", 96, 64)) {
                BackHandler { backs++ }
                Box(Modifier.fillMaxSize()) {}
            }
            suspendCancellableCoroutine<Unit> { continuation ->
                window.requestAnimationFrame { continuation.resume(Unit) }
            }
            window.dispatchEvent(Event("popstate"))
            assertEquals(1, backs)
            assertEquals(1, host.windows.size)
            assertEquals("Back", host.windows.single().config.title)
        } finally {
            host.closeAll()
        }
    }

    @Test
    fun defaultBrowserDecoderDecodesAsynchronouslyAndDocumentsSyncLimitation() = runTest {
        val host = WebApplicationHost(WebRenderBackend.Software)
        try {
            val source = ImageSource.png(twoPixelPng())
            assertEquals(BrowserImageDecoder, ImageDecoders.lookup(source))
            assertTrue(BrowserImageDecoder.supports(source))
            assertFailsWith<UnsupportedOperationException> { source.decode() }
            val bitmap = source.loadImageBitmap()
            assertEquals(2, bitmap.width)
            assertEquals(1, bitmap.height)
            assertEquals(0xFFFF0000.toInt(), bitmap.pixel(0, 0))
            assertEquals(0xFF0000FF.toInt(), bitmap.pixel(1, 0))

            val scaled = source.loadImageBitmap(width = 4, height = 2)
            assertEquals(4, scaled.width)
            assertEquals(2, scaled.height)
        } finally {
            host.closeAll()
        }
    }

    private fun twoPixelPng(): ByteArray =
        Base64.decode("iVBORw0KGgoAAAANSUhEUgAAAAIAAAABCAYAAAD0In+KAAAADklEQVR4nGP4z8AAQv8BD/kD/YURmXYAAAAASUVORK5CYII=")
}
