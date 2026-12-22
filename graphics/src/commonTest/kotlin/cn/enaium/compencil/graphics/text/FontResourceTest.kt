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

package cn.enaium.compencil.graphics.text

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertNull

class FontResourceTest {

    @Test
    fun fontResourceLoadsThroughInstalledLoaderAndCanResolveLazily() {
        val bytes = byteArrayOf(1, 2, 3, 4)
        val lazy = Font.resource("fonts/demo.ttf")
        assertNull(lazy.data)
        assertNull(FontResources.resolve(lazy.identity))
        FontResources.install { resource -> if (resource == "fonts/demo.ttf") bytes else null }
        try {
            assertContentEquals(bytes, FontResources.resolve(lazy.identity))
            assertContentEquals(bytes, Font.resource("fonts/demo.ttf").data)
            assertNull(FontResources.resolve(Font("unrelated").identity))
        } finally {
            FontResources.install(null)
        }
        assertNull(FontResources.resolve(lazy.identity))
    }
}
