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

import cn.enaium.compencil.graphics.text.AnnotatedString
import kotlin.test.Test
import kotlin.test.assertEquals

class PasswordTransformationTest {

    @Test
    fun masksCharactersAndMapsOffsets() {
        val result = PasswordVisualTransformation().filter(AnnotatedString("abc"))
        assertEquals("\u2022\u2022\u2022", result.text.text)
        assertEquals(0, result.offsetMapping.originalToTransformed(0))
        assertEquals(2, result.offsetMapping.originalToTransformed(2))
        assertEquals(3, result.offsetMapping.originalToTransformed(99))
        assertEquals(2, result.offsetMapping.transformedToOriginal(2))
        assertEquals(3, result.offsetMapping.transformedToOriginal(99))
    }

    @Test
    fun customMaskIsSupported() {
        val result = PasswordVisualTransformation('*').filter(AnnotatedString("hello"))
        assertEquals("*****", result.text.text)
    }
}
