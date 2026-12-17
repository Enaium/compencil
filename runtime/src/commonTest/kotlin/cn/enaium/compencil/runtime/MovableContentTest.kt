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

package cn.enaium.compencil.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

private class RememberedCounter {
    var value: Int = 0
}

class MovableContentTest {

    @Test
    fun movableContentRetainsRememberedStateAcrossCallSites() {
        val composition = Composition()
        try {
            val branch = mutableIntStateOf(0)
            var current: RememberedCounter? = null
            composition.setContent {
                val content = movableContentOf<Int> { value ->
                    val counter = remember { RememberedCounter() }
                    counter.value = value
                    current = counter
                }
                if (branch.value == 0) {
                    key("movable-site-a") { content(1) }
                } else {
                    key("movable-site-b") { content(2) }
                }
            }
            val first = current!!
            assertEquals(1, first.value)

            branch.value = 1
            assertTrue(composition.recomposer.performRecompose())
            assertSame(first, current)
            assertEquals(2, current!!.value)
        } finally {
            composition.close()
        }
    }

    @Test
    fun movableContentDisposesEffectsWhenInvocationIsSkipped() {
        val composition = Composition()
        val show = mutableIntStateOf(1)
        var disposed = 0
        try {
            composition.setContent {
                val content = movableContentOf<Int> {
                    DisposableEffect(Unit) {
                        onDispose { disposed++ }
                    }
                }
                if (show.value == 1) content(1)
            }
            assertEquals(0, disposed)

            show.value = 0
            assertTrue(composition.recomposer.performRecompose())
            assertEquals(1, disposed)
        } finally {
            composition.close()
        }
        assertEquals(1, disposed)
    }

    @Test
    fun movableContentWithReceiverRetainsRememberedStateAcrossCallSites() {
        val composition = Composition()
        try {
            val branch = mutableIntStateOf(0)
            var current: RememberedCounter? = null
            var result = 0
            composition.setContent {
                val content = movableContentWithReceiverOf<String, Int> { value ->
                    val counter = remember { RememberedCounter() }
                    counter.value = this.length + value
                    current = counter
                    result = counter.value
                }
                when (branch.value) {
                    0 -> key("receiver-site-a") { "a".content(1) }
                    else -> key("receiver-site-b") { "ab".content(2) }
                }
            }
            val first = current!!
            assertEquals(2, first.value)
            assertEquals(2, result)

            branch.value = 1
            assertTrue(composition.recomposer.performRecompose())
            assertSame(first, current)
            assertEquals(4, current!!.value)
            assertEquals(4, result)
        } finally {
            composition.close()
        }
    }
}
