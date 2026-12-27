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

import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.ExternalFrame
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.OffscreenFrameInfo
import cn.enaium.compencil.graphics.OffscreenFrameSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExternalFrameDeviceTest {

    private fun frame(block: DisplayListBuilder.() -> Unit): DeviceFrame = DeviceFrame(
        list = DisplayListBuilder().apply(block).build(),
        width = 200,
        height = 200,
        table = ParameterTable(),
        enableFastRects = true,
        enableGpuLayers = true,
    )

    @Test
    fun openGlExternalFrameEncodesAsZeroCopyTextureDraw() {
        val info = OffscreenFrameInfo(OffscreenFrameSize(320, 180))
        val external = ExternalFrame(
            info,
            ExternalImageHandle.OpenGl(textureId = 17, framebufferId = 23),
            sequence = 4,
        )
        val device = frame {
            drawExternalFrame(external, Rect(10f, 20f, 170f, 110f))
        }
        val draw = device.draws.single()
        assertNotNull(draw.external)
        assertEquals(17, (draw.external?.handle as ExternalImageHandle.OpenGl).textureId)
        assertNull(draw.image)
        assertNull(draw.imageFast)
        assertTrue(draw.record > 0)
    }

    @Test
    fun cpuExternalFrameFallsBackToImagePathWithoutCopying() {
        val bitmap = ImageBitmap.filled(4, 4, 0xFF00FF00.toInt())
        val external = ExternalFrame(
            OffscreenFrameInfo(OffscreenFrameSize(4, 4)),
            ExternalImageHandle.Cpu(bitmap),
        )
        val device = frame {
            drawExternalFrame(external, Rect(0f, 0f, 40f, 40f))
        }
        val fast = assertNotNull(device.draws.single().imageFast)
        assertEquals(bitmap, fast.image)
        assertNull(device.draws.single().external)
    }
}
