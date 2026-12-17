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

package cn.enaium.compencil.thorvg

import cn.enaium.compencil.graphics.text.Font
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontWeight
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ThorVgFontRegistryTest {

    @AfterTest
    fun cleanup() {
        ThorVgFontRegistry.clear()
    }

    @Test
    fun registersResolvesAndUnregistersFaces() {
        assertTrue(ThorVgFontRegistry.registerFontData("mono-regular", byteArrayOf(1, 2), family = "monospace"))
        assertTrue(ThorVgFontRegistry.registerFontData("sans", byteArrayOf(3, 4), family = "sans-serif"))
        assertTrue(ThorVgFontRegistry.isRegistered("mono-regular"))
        assertTrue(ThorVgFontRegistry.registeredNames().containsAll(listOf("mono-regular", "sans")))
        val mono = ThorVgFontRegistry.resolve(FontFamily.Monospace)
        assertNotNull(mono)
        assertEquals("mono-regular", mono.name)
        assertTrue(ThorVgFontRegistry.resolve(FontFamily.Serif) == null)
        assertTrue(ThorVgFontRegistry.unregister("mono-regular"))
        assertNull(ThorVgFontRegistry.resolve(FontFamily.Monospace))
    }

    @Test
    fun customFamiliesPreferWeightAndStyleMatches() {
        ThorVgFontRegistry.registerFontData("face-regular", byteArrayOf(1), weight = FontWeight.Normal, style = FontStyle.Normal)
        ThorVgFontRegistry.registerFontData("face-bold", byteArrayOf(2), weight = FontWeight.Bold, style = FontStyle.Normal)
        ThorVgFontRegistry.registerFontData("face-italic", byteArrayOf(3), weight = FontWeight.Normal, style = FontStyle.Italic)
        val family = FontFamily.Custom(
            listOf(
                Font("face-regular"),
                Font("face-bold", FontWeight.Bold),
                Font("face-italic", style = FontStyle.Italic),
            ),
        )
        assertEquals(
            "face-bold",
            ThorVgFontRegistry.resolve(family, FontWeight.Bold, FontStyle.Normal)?.name,
        )
        assertEquals(
            "face-italic",
            ThorVgFontRegistry.resolve(family, FontWeight.Normal, FontStyle.Italic)?.name,
        )
        val direct = Font("inline", FontWeight.Normal, FontStyle.Normal, byteArrayOf(9))
        val inline = ThorVgFontRegistry.resolve(FontFamily(listOf(direct)))
        assertNotNull(inline)
        assertEquals("inline", inline.name)
        assertEquals(1, inline.data.size)
        assertEquals("face-bold", resolveFontFamily(family, FontWeight.Bold)?.name)
    }
}
