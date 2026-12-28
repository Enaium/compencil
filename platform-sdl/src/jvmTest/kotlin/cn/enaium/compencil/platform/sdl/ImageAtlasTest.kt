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

import cn.enaium.compencil.graphics.ImageBitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ImageAtlasTest {
    @Test
    fun overflowImageRequestsRebuildInsteadOfBeingSkipped() {
        val small = ImageBitmap(480, 270)
        val large = ImageBitmap(1536, 1004)
        val atlas = ImageAtlas(null, ImageAtlas.ATLAS_MAX_WIDTH, 512, ImageAtlas.ATLAS_PADDING)
        assertTrue(atlas.extend(listOf(small), allowSkipOverflow = false))
        assertTrue(atlas.contains(small))
        assertFalse(atlas.extend(listOf(large), allowSkipOverflow = false))
        assertFalse(atlas.contains(large))
        assertTrue(atlas.extend(listOf(large), allowSkipOverflow = true))
        // A skipped image is handled by a source texture, never sampled from the atlas with raw UVs.
        assertTrue(atlas.isHandled(large))
        assertFalse(atlas.contains(large))
    }

    @Test
    fun sealingAfterCacheNoLongerHidesPixelMutation() {
        val image = ImageBitmap.filled(2, 2, 0xFFFF0000.toInt())
        val atlas = ImageAtlas(null, 64, 64, ImageAtlas.ATLAS_PADDING)
        assertTrue(atlas.extend(listOf(image), allowSkipOverflow = false))
        assertTrue(atlas.contains(image))
        image.pixels[0] = 0xFF0000FF.toInt()
        image.seal()
        atlas.beginFrame()
        assertFalse(atlas.contains(image))
    }

    @Test
    fun premultipliedImageIsUploadedAsStraightAlpha() {
        val image = ImageBitmap.filled(1, 1, 0x80FF0000.toInt()).toPremultiplied()
        val atlas = ImageAtlas(null, 32, 32, ImageAtlas.ATLAS_PADDING)
        assertTrue(atlas.extend(listOf(image), allowSkipOverflow = false))
        val upload = assertNotNull(atlas.takeUpload())
        val x = ImageAtlas.ATLAS_PADDING
        val y = ImageAtlas.ATLAS_PADDING
        val offset = ((y - upload.y) * upload.width + (x - upload.x)) * 4
        assertEquals(255, upload.bytes[offset].toInt() and 0xFF)
        assertEquals(0, upload.bytes[offset + 1].toInt() and 0xFF)
        assertEquals(0, upload.bytes[offset + 2].toInt() and 0xFF)
        assertEquals(128, upload.bytes[offset + 3].toInt() and 0xFF)
    }
}
