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

import cn.enaium.compencil.graphics.ImageBitmap
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class SourceTextureCacheTest {
    @Test fun mutablePixelBuffersRefreshAndUnusedTexturesAreRetired() {
        val image = ImageBitmap.filled(2, 1, -1)
        val released = ArrayList<ByteArray>()
        SourceTextureCache<ByteArray>().use { cache ->
            fun sample(): ByteArray = cache.get(image) { bitmap, owner ->
                bitmap.rgba().also { texture -> owner.releaseWith { released.add(texture) } }
            }
            cache.beginFrame()
            val initial = sample()
            cache.endFrame()
            cache.beginFrame()
            assertSame(initial, sample())
            cache.endFrame()
            // These edits keep IntArray.contentHashCode() unchanged.
            image.pixels[0] += 1
            image.pixels[1] -= 31
            cache.beginFrame()
            val updated = sample()
            assertNotSame(initial, updated)
            assertContentEquals(image.rgba(), updated)
            assertEquals(listOf(initial), released)
            cache.endFrame()
            cache.beginFrame()
            cache.endFrame()
            assertEquals(listOf(initial, updated), released)
        }
        assertEquals(2, released.size)
    }
}
