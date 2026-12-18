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

import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathFillType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class PathMaskCacheTest {

    @Test
    fun simplePathBecomesMaskOnSecondSighting() {
        val cache = PathMaskCache()
        val path = Path()
            .moveTo(1f, 1f)
            .lineTo(9f, 1f)
            .lineTo(9f, 9f)
            .lineTo(1f, 9f)
            .close()

        assertNull(cache.get(path, PathFillType.NonZero, Matrix.Identity))
        val mask = assertNotNull(cache.get(path, PathFillType.NonZero, Matrix.Identity))
        assertSame(mask, cache.get(path, PathFillType.NonZero, Matrix.Identity))
        assertEquals(Rect(0f, 0f, 10f, 10f), mask.rect)
    }

    @Test
    fun largePathStaysOnGpuInsteadOfUsingADownscaledMask() {
        val cache = PathMaskCache()
        val path = Path().addRect(Rect(0f, 0f, 400f, 120f))

        assertNull(cache.get(path, PathFillType.NonZero, Matrix.Identity))
        assertNull(cache.get(path, PathFillType.NonZero, Matrix.Identity))
    }
}
