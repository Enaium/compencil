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

package cn.enaium.compencil.thorvg

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TextBidiTest {
    @Test
    fun resolvesLatinAndArabicBaseDirections() {
        assertContentEquals(intArrayOf(0, 0, 0), resolveBidiLevels("abc", baseRtl = false))
        assertContentEquals(intArrayOf(2, 2, 2), resolveBidiLevels("abc", baseRtl = true))
        val arabic = "مرحبا"
        val ltrArabic = resolveBidiLevels(arabic, baseRtl = false)
        assertTrue(ltrArabic.all { it % 2 == 1 }, "Arabic in LTR must be odd level: ${ltrArabic.toList()}")
        val rtlArabic = resolveBidiLevels(arabic, baseRtl = true)
        assertTrue(rtlArabic.all { it == 1 }, "Arabic in RTL must be level 1: ${rtlArabic.toList()}")
    }

    @Test
    fun keepsNumbersDirectionalInRtlText() {
        val digits = resolveBidiLevels("123", baseRtl = true)
        assertTrue(digits.all { it == 2 }, "European digits in RTL must be level 2: ${digits.toList()}")
        val mixed = resolveBidiLevels("مرحبا 123", baseRtl = true)
        assertTrue(mixed.take(5).all { it == 1 }, "Arabic run must stay level 1: ${mixed.toList()}")
        assertTrue(mixed.takeLast(3).all { it == 2 }, "digits after Arabic must be level 2: ${mixed.toList()}")
    }

    @Test
    fun resolvesBracketsAndIsolateControls() {
        val bracketed = resolveBidiLevels("a (العربية) b", baseRtl = false)
        assertEquals(0, bracketed[0])
        val open = "a (العربية) b".indexOf('(')
        val close = "a (العربية) b".indexOf(')')
        assertTrue(bracketed[open] % 2 == 1, "brackets around Arabic should resolve RTL")
        assertEquals(bracketed[open], bracketed[close], "matching brackets must share direction")
        assertTrue((open + 1 until close).all { bracketed[it] % 2 == 1 }, "Arabic content stays RTL")

        val isolated = "\u2067مرحبا\u2069 abc"
        val levels = resolveBidiLevels(isolated, baseRtl = false)
        val arabicStart = "\u2067".length
        val arabicEnd = arabicStart + "مرحبا".length
        assertTrue(levels.copyOfRange(arabicStart, arabicEnd).all { it % 2 == 1 }, "RLI content must be RTL")
        assertTrue(levels.takeLast(3).all { it == 0 }, "LTR text after PDI must be level 0")
    }
}
