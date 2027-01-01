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
import kotlin.test.assertIs

class SnapshotMergeTest {

    @Test
    fun mergeCollectionsCombinesConcurrentMapEdits() {
        val state = mutableStateOf(mapOf("base" to 0))
        val first = Snapshot.takeMutableSnapshot(conflictResolver = SnapshotConflictResolvers.mergeCollections())
        val second = Snapshot.takeMutableSnapshot(conflictResolver = SnapshotConflictResolvers.mergeCollections())
        try {
            first.enter { state.value = state.value + ("a" to 1) }
            second.enter { state.value = state.value + ("b" to 2) }
            assertIs<SnapshotApplyResult.Success>(first.apply())
            assertIs<SnapshotApplyResult.Success>(second.apply())
            assertEquals(mapOf("base" to 0, "a" to 1, "b" to 2), state.value)
        } finally {
            first.close()
            second.close()
        }
    }

    @Test
    fun mergeCollectionsCombinesConcurrentListAppendsAndSetEdits() {
        val list = mutableStateOf(listOf("base"))
        val first = Snapshot.takeMutableSnapshot(conflictResolver = SnapshotConflictResolvers.mergeCollections())
        val second = Snapshot.takeMutableSnapshot(conflictResolver = SnapshotConflictResolvers.mergeCollections())
        try {
            first.enter { list.value = list.value + "a" }
            second.enter { list.value = list.value + "b" }
            assertIs<SnapshotApplyResult.Success>(first.apply())
            assertIs<SnapshotApplyResult.Success>(second.apply())
            assertEquals(listOf("base", "a", "b"), list.value)
        } finally {
            first.close()
            second.close()
        }

        val set = mutableStateOf(setOf("base"))
        val setFirst = Snapshot.takeMutableSnapshot(conflictResolver = SnapshotConflictResolvers.mergeCollections())
        val setSecond = Snapshot.takeMutableSnapshot(conflictResolver = SnapshotConflictResolvers.mergeCollections())
        try {
            setFirst.enter { set.value = set.value + "a" }
            setSecond.enter { set.value = set.value + "b" }
            assertIs<SnapshotApplyResult.Success>(setFirst.apply())
            assertIs<SnapshotApplyResult.Success>(setSecond.apply())
            assertEquals(setOf("base", "a", "b"), set.value)
        } finally {
            setFirst.close()
            setSecond.close()
        }
    }

    @Test
    fun keepCurrentAndAcceptProposedResolveScalarConflicts() {
        val state = mutableIntStateOf(0)
        val rejected = Snapshot.takeMutableSnapshot(conflictResolver = SnapshotConflictResolvers.keepCurrent())
        val accepted = Snapshot.takeMutableSnapshot(conflictResolver = SnapshotConflictResolvers.acceptProposed())
        try {
            rejected.enter { state.value = 1 }
            accepted.enter { state.value = 2 }
            assertIs<SnapshotApplyResult.Success>(rejected.apply())
            assertEquals(1, state.value)
            assertIs<SnapshotApplyResult.Success>(accepted.apply())
            assertEquals(2, state.value)
        } finally {
            rejected.close()
            accepted.close()
        }
    }

    @Test
    fun strictResolverStillFailsAtomically() {
        val a = mutableIntStateOf(0)
        val b = mutableIntStateOf(0)
        val snapshot = Snapshot.takeMutableSnapshot(conflictResolver = SnapshotConflictResolvers.strict())
        try {
            snapshot.enter {
                a.value = 1
                b.value = 2
            }
            b.value = 3
            assertIs<SnapshotApplyResult.Failure>(snapshot.apply())
            assertEquals(0, a.value)
            assertEquals(3, b.value)
        } finally {
            snapshot.close()
        }
    }
}
