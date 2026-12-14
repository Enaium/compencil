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

package cn.enaium.compencil.navigation.runtime

import cn.enaium.compencil.runtime.Snapshot
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NavBackStackTest {

    private data object Home : NavKey
    private data class Detail(val id: Int) : NavKey

    @Test
    fun listContractTracksMutations() {
        val stack = NavBackStack<NavKey>(Home)
        stack.add(Detail(1))
        assertEquals(2, stack.size)
        assertEquals(Detail(1), stack.last())
        assertEquals(listOf(Home, Detail(1)), stack)
        assertEquals(Home, stack.removeAt(0))
        assertContentEquals(listOf(Detail(1)), stack.toList())
        stack.clear()
        assertTrue(stack.isEmpty())
    }

    @Test
    fun structuralChangesNotifySnapshotObservers() {
        val stack = NavBackStack<NavKey>(Home)
        var writes = 0
        val observer = Snapshot.observe(writeObserver = { writes++ })
        try {
            stack.add(Detail(1))
            stack[0] = Detail(2)
            stack.removeLast()
            assertTrue(writes >= 3)
        } finally {
            observer.close()
        }
    }

    @Test
    fun removalOperationsReportTheirResult() {
        val stack = NavBackStack<NavKey>(Home, Detail(1), Detail(2))
        assertTrue(stack.removeAll { it is Detail && it.id == 1 })
        assertEquals(listOf(Home, Detail(2)), stack.toList())
        assertTrue(stack.retainAll(listOf(Home)))
        assertEquals(listOf(Home), stack.toList())
        assertTrue(!stack.removeAll(emptyList()))
    }
}
