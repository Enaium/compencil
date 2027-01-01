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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PredictiveBackGestureTest {

    @Test
    fun leftEdgeSwipeStartsProgressesAndCommits() {
        val events = ArrayList<String>()
        val detector = predictiveDetector(events)
        assertTrue(detector.pointerDown(1, x = 5f, y = 100f, width = 400f))
        assertTrue(detector.pointerMove(1, x = 30f, y = 102f))
        assertTrue(detector.isActive)
        assertTrue(detector.pointerMove(1, x = 240f, y = 104f))
        assertTrue(detector.pointerUp(1, x = 240f, y = 104f))
        assertFalse(detector.isTracking)
        assertEquals("start:Left:0.0", events.first())
        assertTrue(events.contains("progress:Left:1.0"))
        assertEquals("commit:Left:1.0", events.last())
    }

    @Test
    fun rightEdgeSwipeCancelsBelowThreshold() {
        val events = ArrayList<String>()
        val detector = predictiveDetector(events)
        assertTrue(detector.pointerDown(2, x = 395f, y = 50f, width = 400f))
        assertTrue(detector.pointerMove(2, x = 330f, y = 51f))
        assertTrue(detector.pointerUp(2, x = 330f, y = 51f))
        assertTrue(events.once("cancel"))
        assertEquals("start:Right:0.0", events.first())
        assertEquals("cancel", events.last())
    }

    @Test
    fun nonEdgePressAndVerticalMovementAreIgnored() {
        val events = ArrayList<String>()
        val detector = predictiveDetector(events)
        assertFalse(detector.pointerDown(3, x = 200f, y = 100f, width = 400f))
        assertFalse(detector.isTracking)
        assertTrue(detector.pointerDown(4, x = 4f, y = 100f, width = 400f))
        assertFalse(detector.pointerMove(4, x = 4f, y = 180f))
        assertFalse(detector.pointerUp(4, x = 4f, y = 180f))
        assertTrue(events.isEmpty())
    }

    @Test
    fun rejectingStartFallsBackToNormalPointerSequence() {
        val events = ArrayList<String>()
        val detector = PredictiveBackGestureDetector(
            onStart = { false },
            onProgress = { events += "progress" },
            onCancel = { events += "cancel" },
            onCommit = { events += "commit" },
        )
        assertTrue(detector.pointerDown(5, x = 5f, y = 20f, width = 400f))
        assertFalse(detector.pointerMove(5, x = 60f, y = 20f))
        assertFalse(detector.pointerUp(5, x = 60f, y = 20f))
        assertTrue(events.isEmpty())
    }

    @Test
    fun cancelAndMismatchedPointerResetTracking() {
        val events = ArrayList<String>()
        val detector = predictiveDetector(events)
        assertTrue(detector.pointerDown(6, x = 2f, y = 20f, width = 400f))
        assertTrue(detector.pointerMove(6, x = 80f, y = 20f))
        assertFalse(detector.pointerUp(7, x = 80f, y = 20f))
        detector.pointerCancel(7)
        assertTrue(detector.isActive)
        detector.pointerCancel(6)
        assertFalse(detector.isTracking)
        assertEquals("start:Left:0.0", events.first())
        assertTrue(events.any { it.startsWith("progress:Left:") })
        assertEquals("cancel", events.last())
    }

    private fun predictiveDetector(events: MutableList<String>): PredictiveBackGestureDetector =
        PredictiveBackGestureDetector(
            onStart = { event ->
                events += "start:${event.edge}:${event.progress}"
                true
            },
            onProgress = { event -> events += "progress:${event.edge}:${event.progress}" },
            onCancel = { events += "cancel" },
            onCommit = { event -> events += "commit:${event.edge}:${event.progress}" },
        )

    private fun List<String>.once(value: String): Boolean = count { it == value } == 1
}
