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

package cn.enaium.compencil.lifecycle.viewmodel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CreationExtrasTest {

    private val nameKey = CreationExtras.Key<String>()
    private val countKey = CreationExtras.Key<Int>()

    @Test
    fun keyFactoryBuildsTypedKeys() {
        val extras = CreationExtras {
            this[nameKey] = "value"
            this[countKey] = 3
        }

        assertEquals("value", extras[nameKey])
        assertEquals(3, extras[countKey])
        assertTrue(nameKey in extras)
    }

    @Test
    fun plusAndPlusAssignMergeValues() {
        val first = CreationExtras { this[nameKey] = "first" }
        val second = CreationExtras { this[countKey] = 2 }
        val merged = first + second

        assertEquals("first", merged[nameKey])
        assertEquals(2, merged[countKey])

        merged += CreationExtras { this[nameKey] = "replaced" }
        assertEquals("replaced", merged[nameKey])
    }

    @Test
    fun absentAndEmptyExtrasAreEqual() {
        val extras = CreationExtras {}
        assertEquals(CreationExtras.Empty, extras)
        assertFalse(nameKey in extras)

        val nonEmpty = CreationExtras { this[countKey] = 1 }
        assertNotEquals(CreationExtras.Empty, nonEmpty)
    }
}
