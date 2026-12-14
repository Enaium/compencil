/*
 * Copyright © 2025 The Android Open Source Project
 * Copyright © 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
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
