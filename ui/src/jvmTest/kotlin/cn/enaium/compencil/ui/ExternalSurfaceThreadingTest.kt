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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.OffscreenFrameInfo
import cn.enaium.compencil.graphics.OffscreenFramePool
import cn.enaium.compencil.graphics.OffscreenFrameSize
import cn.enaium.compencil.renderer.SoftwareRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ExternalSurfaceThreadingTest {

    @Test
    fun backgroundPublishDrainsOnRenderThread() {
        val pool = OffscreenFramePool(size = OffscreenFrameSize(4, 4))
        val renderer = SoftwareRenderer(4, 4, Color.Transparent)
        val ui = UiComposition()
        try {
            ui.density = Density(1f, 1f)
            var compositions = 0
            val writer = assertNotNull(pool.acquireWriteFrame())
            (writer.handle as ExternalImageHandle.Cpu).image.pixels.fill(Color.Red.toArgb())
            writer.publish(OffscreenFrameInfo(OffscreenFrameSize(4, 4)))
            ui.setContent {
                compositions++
                ExternalSurface(pool, Modifier.size(4.dp))
            }
            renderer.render(ui.render(4, 4))
            assertEquals(Color.Red.toArgb(), renderer.pixels[0])
            val initialCompositions = compositions

            val producer = Thread {
                repeat(50) { index ->
                    val frameWriter = assertNotNull(pool.acquireWriteFrame())
                    val image = (frameWriter.handle as ExternalImageHandle.Cpu).image
                    image.pixels.fill(if (index == 49) Color.Green.toArgb() else Color.Blue.toArgb())
                    frameWriter.publish(OffscreenFrameInfo(OffscreenFrameSize(4, 4)))
                }
            }
            producer.start()
            producer.join()

            assertTrue(ui.hasFrameWork, "background frame publication must request frame work")
            val list = ui.render(4, 4)
            val command = list.commands.filterIsInstance<DrawCommand.DrawExternalFrame>().single()
            assertEquals(51L, command.frame.sequence)
            renderer.render(list)
            assertEquals(Color.Green.toArgb(), renderer.pixels[0])
            assertEquals(initialCompositions, compositions)
        } finally {
            ui.close()
            renderer.close()
            pool.close()
        }
    }
}
